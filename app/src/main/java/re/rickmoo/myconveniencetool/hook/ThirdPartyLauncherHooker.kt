package re.rickmoo.myconveniencetool.hook

import android.annotation.SuppressLint
import android.util.Log
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface
import re.rickmoo.myconveniencetool.compose.KEY_THIRD_PARTY_LAUNCHER_ENABLED
import re.rickmoo.myconveniencetool.compose.PREFS_GROUP

private const val TAG = "Hooker"

@SuppressLint("PrivateApi")
class ThirdPartyLauncherHooker : XposedModule() {

    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (param.packageName != "com.android.settings") return

        val enabled = try {
            getRemotePreferences(PREFS_GROUP).getBoolean(KEY_THIRD_PARTY_LAUNCHER_ENABLED, true)
        } catch (_: Exception) {
            true
        }
        if (!enabled) {
            Log.i(TAG, "ThirdPartyLauncherHooker is disabled, skipping hook")
            return
        }

        val classLoader = param.classLoader
        val defaultHomeSettings =
            classLoader.loadClass($$"com.android.settings.applications.DefaultHomeSettings$DefaultHomeSettingsFragment")
        try {
            val shouldBlockThirdDesktop =
                defaultHomeSettings.getDeclaredMethod("shouldBlockThirdDesktop", String::class.java)
            hook(shouldBlockThirdDesktop).intercept { return@intercept false }
            Log.d(TAG, "Hook success")
        } catch (e: Exception) {
            Log.e(TAG, "get method error", e)
        }
    }
}