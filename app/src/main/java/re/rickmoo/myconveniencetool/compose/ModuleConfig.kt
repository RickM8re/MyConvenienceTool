package re.rickmoo.myconveniencetool.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import io.github.libxposed.service.XposedService

const val PREFS_GROUP = "module_config"
const val KEY_AOSP_INSTALLER_ENABLED = "aosp_installer_enabled"
const val KEY_THIRD_PARTY_LAUNCHER_ENABLED = "third_party_launcher_enabled"

@Composable
fun ModuleConfigScreen(xposedService: XposedService?, modifier: Modifier = Modifier) {
    val isConnected = xposedService != null

    // 从 RemotePreferences 读取配置（带异常保护）
    val prefs = if (isConnected) {
        try { xposedService.getRemotePreferences(PREFS_GROUP) } catch (_: Exception) { null }
    } else null

    var aospInstallerEnabled by remember(prefs) {
        mutableStateOf(prefs?.getBoolean(KEY_AOSP_INSTALLER_ENABLED, true) ?: true)
    }
    var thirdPartyLauncherEnabled by remember(prefs) {
        mutableStateOf(prefs?.getBoolean(KEY_THIRD_PARTY_LAUNCHER_ENABLED, true) ?: true)
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!isConnected) {
            Text(
                text = "未连接 Xposed Service，无法修改配置",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        ModuleCard(
            title = "AOSP Installer",
            description = "模拟 CTS 环境，允许 AOSP 风格安装",
            icon = Icons.Default.InstallMobile,
            checked = aospInstallerEnabled,
            enabled = isConnected,
            onCheckedChange = { newValue ->
                aospInstallerEnabled = newValue
                prefs?.edit { putBoolean(KEY_AOSP_INSTALLER_ENABLED, newValue) }
            }
        )

        ModuleCard(
            title = "第三方桌面",
            description = "解除默认桌面限制，允许选择第三方 Launcher",
            icon = Icons.AutoMirrored.Filled.Launch,
            checked = thirdPartyLauncherEnabled,
            enabled = isConnected,
            onCheckedChange = { newValue ->
                thirdPartyLauncherEnabled = newValue
                prefs?.edit { putBoolean(KEY_THIRD_PARTY_LAUNCHER_ENABLED, newValue) }
            }
        )
    }
}

@Composable
private fun ModuleCard(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = onCheckedChange
            )
        }
    }
}