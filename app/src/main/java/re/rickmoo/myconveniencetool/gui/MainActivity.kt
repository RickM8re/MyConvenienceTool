package re.rickmoo.myconveniencetool.gui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import io.github.libxposed.service.XposedService
import io.github.libxposed.service.XposedServiceHelper
import re.rickmoo.myconveniencetool.compose.HomeScreen
import re.rickmoo.myconveniencetool.compose.ModuleConfigScreen
import re.rickmoo.myconveniencetool.gui.ui.theme.MyConvenienceToolTheme

class MainActivity : ComponentActivity() {
    private val mXposedService = mutableStateOf<XposedService?>(null)
    private val serviceListener = object : XposedServiceHelper.OnServiceListener {
        override fun onServiceBind(service: XposedService) {
            mXposedService.value = service
        }

        // 框架服务意外断开/死亡时触发
        override fun onServiceDied(service: XposedService) {
            mXposedService.value = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        XposedServiceHelper.registerListener(serviceListener)
        enableEdgeToEdge()
        setContent {
            MyConvenienceToolTheme {
                MyConvenienceToolApp(mXposedService.value)
            }
        }
    }
}

@PreviewScreenSizes
@Composable
fun MyConvenienceToolApp(xposedService: XposedService? = null) {
    var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.HOME) }

    NavigationSuiteScaffold(
        navigationSuiteItems = {
            AppDestinations.entries.forEach {
                item(
                    icon = {
                        Icon(
                            it.icon,
                            contentDescription = it.label
                        )
                    },
                    label = { Text(it.label) },
                    selected = it == currentDestination,
                    onClick = { currentDestination = it }
                )
            }
        }
    ) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            when (currentDestination) {
                AppDestinations.HOME -> HomeScreen(
                    xposedService = xposedService,
                    modifier = Modifier.padding(innerPadding)
                )

                AppDestinations.MODULE_CONFIG -> ModuleConfigScreen(
                    xposedService = xposedService,
                    modifier = Modifier.padding(innerPadding)
                )

                else -> PlaceholderScreen(
                    label = currentDestination.label,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
fun PlaceholderScreen(label: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, style = MaterialTheme.typography.headlineMedium)
    }
}

enum class AppDestinations(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", Icons.Default.Home),
    MODULE_CONFIG("Settings", Icons.Default.Settings),
    PROFILE("About", Icons.Default.Star),
}