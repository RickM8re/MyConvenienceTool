package re.rickmoo.myconveniencetool.hook

import android.annotation.SuppressLint
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface

private const val TAG = "Hooker"

@SuppressLint("PrivateApi")
class ThirdPartyLauncherHooker : XposedModule() {


    override fun onPackageReady(param: XposedModuleInterface.PackageReadyParam) {
        if (param.packageName == "com.android.settings") {
            val classLoader = param.classLoader
            val defaultHomeSettings =
                classLoader.loadClass($$"com.android.settings.applications.DefaultHomeSettings$DefaultHomeSettingsFragment")
            try {
                val shouldBlockThirdDesktop =
                    defaultHomeSettings.getDeclaredMethod("shouldBlockThirdDesktop", String::class.java)
                hook(shouldBlockThirdDesktop).intercept { return@intercept false }
                log(PRIORITY_HIGHEST, TAG, "Hook success")
            } catch (e: Exception) {
                log(PRIORITY_HIGHEST, TAG, "get method error", e)
            }
        }
    }
}