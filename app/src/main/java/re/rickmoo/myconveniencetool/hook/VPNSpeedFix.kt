package re.rickmoo.myconveniencetool.hook

import android.annotation.SuppressLint
import android.net.TrafficStats
import android.os.Handler
import android.os.Message
import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import re.rickmoo.myconveniencetool.compose.PREFS_GROUP
import re.rickmoo.myconveniencetool.compose.VPN_SPEED_FIX_ENABLED
import re.rickmoo.myconveniencetool.compose.VPN_SPEED_FIX_EXCLUDE_INTERFACES
import re.rickmoo.myconveniencetool.compose.VPN_SPEED_FIX_REFRESH_MS
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "VPNSpeedFixHooker"

@SuppressLint("PrivateApi")
class VPNSpeedFixHooker : XposedModule() {

    private val hookedHandlerClasses = ConcurrentHashMap.newKeySet<Class<*>>()

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (param.packageName != "com.android.systemui") return

        try {
            val remotePreferences = getRemotePreferences(PREFS_GROUP)
            val enabled = remotePreferences.getBoolean(VPN_SPEED_FIX_ENABLED, true)
            if (!enabled) {
                Log.i(TAG, "VPNSpeedFixHooker is disabled, skipping hook")
                return
            }

            val excludeInterface =
                remotePreferences.getStringSet(VPN_SPEED_FIX_EXCLUDE_INTERFACES, emptySet()) ?: emptySet()

            // 兼容 Long / Int 读取，防止 ClassCastException 导致后续 Hook 静默中断
            val refreshRate =
                remotePreferences.getLong(VPN_SPEED_FIX_REFRESH_MS, 2000L)

            Log.i(TAG, "Init hook: refreshRate=${refreshRate}ms, exclude=$excludeInterface")

            val classLoader = param.classLoader
            val controllerClass = classLoader.loadClass(
                "com.android.systemui.statusbar.policy.NetworkSpeedController"
            )
            val mBgHandlerField = controllerClass.getDeclaredField("mBgHandler").apply { isAccessible = true }

            // Hook 构造函数以动态获取 mBgHandler 的真实匿名内部类，避免硬编码 $5 失效
            for (constructor in controllerClass.declaredConstructors) {
                hook(constructor).intercept { chain ->
                    val result = chain.proceed()
                    val controller = chain.thisObject
                    val bgHandler = mBgHandlerField.get(controller)
                    if (bgHandler != null && hookedHandlerClasses.add(bgHandler.javaClass)) {
                        Log.i(TAG, "Found real mBgHandler class: ${bgHandler.javaClass.name}")
                        hookBgHandler(bgHandler.javaClass, controllerClass, excludeInterface, refreshRate)
                    }
                    result
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to initialize VPNSpeedFixHooker", t)
        }
    }

    private fun hookBgHandler(
        targetClass: Class<*>,
        controllerClass: Class<*>,
        excludeInterface: Collection<String>,
        refreshRate: Long
    ) {
        // 1. 预先反射并缓存需要的 Field
        val this0Field = targetClass.declaredFields.firstOrNull { it.type == controllerClass }?.apply {
            isAccessible = true
        } ?: targetClass.getDeclaredField("this$0").apply { isAccessible = true }

        val mHandlerField = controllerClass.getDeclaredField("mHandler").apply { isAccessible = true }
        val mBgHandlerField = controllerClass.getDeclaredField("mBgHandler").apply { isAccessible = true }
        val mLastTimeField = controllerClass.getDeclaredField("mLastTime").apply { isAccessible = true }
        val mTotalBytesField = controllerClass.getDeclaredField("mTotalBytes").apply { isAccessible = true }
        val mIsStatusBarHiddenField =
            controllerClass.getDeclaredField("mIsStatusBarHidden").apply { isAccessible = true }
        val mLastDiffSpeedField = runCatching {
            controllerClass.getDeclaredField("mLastDiffSpeed").apply { isAccessible = true }
        }.getOrNull()
        val mHistoryField = runCatching {
            controllerClass.getDeclaredField("mHistory").apply { isAccessible = true }
        }.getOrNull()
        val mHistoryIndexField = runCatching {
            controllerClass.getDeclaredField("mHistoryIndex").apply { isAccessible = true }
        }.getOrNull()
        val ssdfField = runCatching {
            controllerClass.getDeclaredField("SSDF").apply { isAccessible = true }
        }.getOrNull()

        val handleMessageMethod = targetClass.getDeclaredMethod("handleMessage", Message::class.java)
        val delayMillis = refreshRate.coerceAtLeast(500L)

        hook(handleMessageMethod).intercept { chain ->
            val message = chain.getArg(0) as? Message ?: return@intercept chain.proceed()

            if (message.what != 200001) {
                return@intercept chain.proceed()
            }

            val handlerInstance = chain.thisObject ?: return@intercept chain.proceed()
            val controller = this0Field.get(handlerInstance) ?: return@intercept chain.proceed()

            val mainHandler = mHandlerField.get(controller) as Handler
            val bgHandler = mBgHandlerField.get(controller) as Handler

            val now = System.currentTimeMillis()

            var totalBytes = TrafficStats.getTotalTxBytes() + TrafficStats.getTotalRxBytes() -
                    TrafficStats.getTxBytes("lo") - TrafficStats.getRxBytes("lo")
            for (iface in excludeInterface) {
                val tx = TrafficStats.getTxBytes(iface)
                val rx = TrafficStats.getRxBytes(iface)
                if (tx > 0) totalBytes -= tx
                if (rx > 0) totalBytes -= rx
            }

            val lastTime = mLastTimeField.getLong(controller)
            val lastTotalBytes = mTotalBytesField.getLong(controller)

            var speed = 0L
            if (lastTime != 0L && now > lastTime) {
                if (lastTotalBytes != 0L && totalBytes > lastTotalBytes) {
                    speed = ((totalBytes - lastTotalBytes) * 1000L) / (now - lastTime)
                }
            }

            mLastDiffSpeedField?.set(controller, "time=$now-$lastTime, bytes= $totalBytes-$lastTotalBytes")
            mLastTimeField.setLong(controller, now)
            mTotalBytesField.setLong(controller, totalBytes)

            val uiMsg = mainHandler.obtainMessage(100004, java.lang.Long.valueOf(speed))
            uiMsg.sendToTarget()

            val isStatusBarHidden = mIsStatusBarHiddenField.getBoolean(controller)
            if (!isStatusBarHidden) {
                bgHandler.removeMessages(200001)
                bgHandler.sendEmptyMessageDelayed(200001, delayMillis)
            }

            if (speed >= 10L && mHistoryField != null && mHistoryIndexField != null && ssdfField != null) {
                @Suppress("UNCHECKED_CAST")
                val history = mHistoryField.get(controller) as? Array<String?>
                val historyIndex = mHistoryIndexField.getInt(controller)
                val ssdf = ssdfField.get(null) as? SimpleDateFormat
                if (history != null && ssdf != null) {
                    history[historyIndex] = "${ssdf.format(Date(now))}: $speed"
                    mHistoryIndexField.setInt(controller, (historyIndex + 1) % history.size)
                }
            }

            null
        }
    }
}