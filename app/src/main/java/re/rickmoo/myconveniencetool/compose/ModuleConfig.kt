package re.rickmoo.myconveniencetool.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import io.github.libxposed.service.XposedService
import java.net.NetworkInterface

const val PREFS_GROUP = "module_config"
const val KEY_AOSP_INSTALLER_ENABLED = "aosp_installer_enabled"
const val KEY_THIRD_PARTY_LAUNCHER_ENABLED = "third_party_launcher_enabled"
const val VPN_SPEED_FIX_ENABLED = "vpn_speed_fix_enabled"
const val VPN_SPEED_FIX_EXCLUDE_INTERFACES = "vpn_speed_fix_exclude_interfaces"
const val VPN_SPEED_FIX_REFRESH_MS = "vpn_speed_fix_refresh_ms"

private const val DEFAULT_VPN_SPEED_FIX_REFRESH_MS = 1000L

@Composable
fun ModuleConfigScreen(xposedService: XposedService?, modifier: Modifier = Modifier) {
    val isConnected = xposedService != null

    // 从 RemotePreferences 读取配置（带异常保护）
    val prefs = if (isConnected) {
        try {
            xposedService.getRemotePreferences(PREFS_GROUP)
        } catch (_: Exception) {
            null
        }
    } else null

    var aospInstallerEnabled by remember(prefs) {
        mutableStateOf(prefs?.getBoolean(KEY_AOSP_INSTALLER_ENABLED, true) ?: true)
    }
    var thirdPartyLauncherEnabled by remember(prefs) {
        mutableStateOf(prefs?.getBoolean(KEY_THIRD_PARTY_LAUNCHER_ENABLED, true) ?: true)
    }
    var vpnSpeedFixEnabled by remember(prefs) {
        mutableStateOf(prefs?.getBoolean(VPN_SPEED_FIX_ENABLED, true) ?: true)
    }
    var vpnSpeedFixInterfaces by remember(prefs) {
        mutableStateOf(
            prefs?.getStringSet(VPN_SPEED_FIX_EXCLUDE_INTERFACES, emptySet())?.toSet() ?: emptySet()
        )
    }
    var vpnSpeedFixRefreshText by remember(prefs) {
        val value = prefs?.getLong(VPN_SPEED_FIX_REFRESH_MS, DEFAULT_VPN_SPEED_FIX_REFRESH_MS)
            ?: DEFAULT_VPN_SPEED_FIX_REFRESH_MS
        mutableStateOf(value.toString())
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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

        ModuleCard(
            title = "VPN Network Speed Fix",
            description = "解决开启vpn的情况下小米设备的网速显示不准的问题，设置完成后重启SystemUI, 流量统计刷新时间最低为1秒",
            icon = Icons.Default.Speed,
            checked = vpnSpeedFixEnabled,
            enabled = isConnected,
            onCheckedChange = { newValue ->
                vpnSpeedFixEnabled = newValue
                prefs?.edit { putBoolean(VPN_SPEED_FIX_ENABLED, newValue) }
            }
        ) {
            // 选项一：多选要排除的网卡接口（不计入网速统计）
            OptionBox(title = "排除网卡接口") {
                val availableInterfaces = rememberAvailableNetInterfaces(vpnSpeedFixInterfaces)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableInterfaces.forEach { iface ->
                        val selected = iface in vpnSpeedFixInterfaces
                        FilterChip(
                            selected = selected,
                            enabled = isConnected,
                            onClick = {
                                vpnSpeedFixInterfaces = if (selected) {
                                    vpnSpeedFixInterfaces - iface
                                } else {
                                    vpnSpeedFixInterfaces + iface
                                }
                                prefs?.edit {
                                    putStringSet(
                                        VPN_SPEED_FIX_EXCLUDE_INTERFACES,
                                        vpnSpeedFixInterfaces
                                    )
                                }
                            },
                            label = { Text(iface) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 选项二：网速刷新频率
            OptionBox(title = "网速刷新频率") {
                OutlinedTextField(
                    value = vpnSpeedFixRefreshText,
                    onValueChange = { newValue ->
                        // 仅允许数字，避免非法输入写入配置
                        val filtered = newValue.filter { it.isDigit() }.take(7)
                        vpnSpeedFixRefreshText = filtered
                        filtered.toLongOrNull()?.let { ms ->
                            if (ms > 0) prefs?.edit { putLong(VPN_SPEED_FIX_REFRESH_MS, ms) }
                        }
                    },
                    enabled = isConnected,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("刷新间隔") },
                    suffix = { Text("ms") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = { Text("> 1000 ms") }
                )
            }
        }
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
    modifier: Modifier = Modifier,
    // 开启后在卡片内展开的子选项
    expandedContent: (@Composable () -> Unit)? = null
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
        // 开关开启时在卡片内展开子选项
        AnimatedVisibility(
            visible = checked && expandedContent != null,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(220)
            ) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(180)
            ) + fadeOut(animationSpec = tween(180))
        ) {
            Column {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Column(modifier = Modifier.padding(16.dp)) {
                    expandedContent?.invoke()
                }
            }
        }
    }
}

/** 开关下方弹出的选项框 */
@Composable
private fun OptionBox(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

/**
 * 可选网卡接口。
 *
 * 注意：[NetworkInterface.getNetworkInterfaces] 的结果必须真正接住，不能只求值就丢弃。
 */
@Composable
private fun rememberAvailableNetInterfaces(selected: Set<String>): List<String> {
    val enumerated = remember {
        try {
            NetworkInterface.getNetworkInterfaces()
                ?.toList()
                ?.mapNotNull { it.name }
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }
    return (selected + enumerated)
        .distinct()
        .filter { it != "lo" }
        .sorted()
}