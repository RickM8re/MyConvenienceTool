package re.rickmoo.myconveniencetool.hook

import android.annotation.SuppressLint
import android.util.Log
import io.github.libxposed.api.XposedInterface
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.SystemServerStartingParam
import re.rickmoo.myconveniencetool.compose.KEY_AOSP_INSTALLER_ENABLED
import re.rickmoo.myconveniencetool.compose.PREFS_GROUP
import java.lang.reflect.Method


@SuppressLint("PrivateApi")
class AospInstaller : XposedModule() {

    override fun onSystemServerStarting(param: SystemServerStartingParam) {
        val enabled = try {
            getRemotePreferences(PREFS_GROUP).getBoolean(KEY_AOSP_INSTALLER_ENABLED, true)
        } catch (_: Exception) {
            true
        }
        if (!enabled) {
            Log.i(TAG, "AospInstaller is disabled, skipping hooks")
            return
        }

        try {
            hookPackageManagerServiceImpl(param.classLoader)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to hook PackageManagerServiceImpl", t)
        }
        try {
            hookIsCTS(param.classLoader)
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to hook isCTS", t)
        }
    }

    @Throws(ClassNotFoundException::class)
    private fun hookPackageManagerServiceImpl(classLoader: ClassLoader) {
        val packageManagerServiceImpl = classLoader.loadClass("com.android.server.pm.PackageManagerServiceImpl")
        val methods: Array<out Method> = packageManagerServiceImpl.declaredMethods
        for (method in methods) {
            val name = method.name
            if ("hookChooseBestActivity" == name ||
                "updateDefaultPkgInstallerLocked" == name ||
                "assertValidApkAndInstaller" == name
            ) {
                Log.d(TAG, "hooking method $name")

                // 2. Pass an instance of the hooker instead of the Class.
                // hook() now returns a HookBuilder (you may need to append .build() depending on your exact snapshot version)
                hook(method).intercept { chain: XposedInterface.Chain? ->
                    fakeCTS = true
                    try {
                        return@intercept chain!!.proceed() // Equivalent to the original method execution
                    } finally {
                        // Using finally ensures that fakeCTS is disabled even if an exception gets thrown.
                        fakeCTS = false
                    }
                }
                deoptimize(method)
            }
        }
    }

    @Throws(NoSuchMethodException::class, ClassNotFoundException::class)
    private fun hookIsCTS(classLoader: ClassLoader) {
        val packageManagerServiceImpl = classLoader.loadClass("com.android.server.pm.PackageManagerServiceImpl")
        val isCTSMethod = packageManagerServiceImpl.getDeclaredMethod("isCTS")
        hook(isCTSMethod).intercept { chain: XposedInterface.Chain? ->
            if (fakeCTS) {
                return@intercept true
            }
            chain!!.proceed()
        }
    }

    companion object {
        private const val TAG = "AospInstaller"

        var fakeCTS: Boolean = false
    }
}