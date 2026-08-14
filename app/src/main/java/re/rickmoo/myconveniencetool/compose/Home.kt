package re.rickmoo.myconveniencetool.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.libxposed.service.XposedService

// 柔和的绿色/红色背景
private val ConnectedBg = Color(0xFFDFF5E3)     // 淡绿
private val DisconnectedBg = Color(0xFFFCE4E4)   // 淡红
private val ConnectedDot = Color(0xFF66BB6A)     // 柔绿
private val DisconnectedDot = Color(0xFFEF9A9A)  // 柔红

@Composable
fun HomeScreen(xposedService: XposedService?, modifier: Modifier = Modifier) {
    val isConnected = xposedService != null

    // 安全读取服务信息
    val frameworkName = if (isConnected) {
        try { xposedService.frameworkName } catch (_: Exception) { "Unknown" }
    } else null
    val frameworkVersion = if (isConnected) {
        try { xposedService.frameworkVersion } catch (_: Exception) { "Unknown" }
    } else null
    val apiVersion = if (isConnected) {
        try { xposedService.apiVersion } catch (_: Exception) { 0 }
    } else null
    val scope = if (isConnected) {
        try { xposedService.scope } catch (_: Exception) { emptyList() }
    } else null

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 卡片1：连接状态
        ConnectionStatusCard(isConnected = isConnected)

        // 卡片2：框架详情（仅已连接时显示）
        if (isConnected && frameworkName != null) {
            FrameworkDetailCard(
                frameworkName = frameworkName,
                frameworkVersion = frameworkVersion,
                apiVersion = apiVersion,
                scope = scope
            )
        }
    }
}

@Composable
private fun ConnectionStatusCard(isConnected: Boolean, modifier: Modifier = Modifier) {
    val bgColor = if (isConnected) ConnectedBg else DisconnectedBg
    val dotColor = if (isConnected) ConnectedDot else DisconnectedDot

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = bgColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Xposed Service",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isConnected) "已连接" else "未连接",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Icon(
                imageVector = if (isConnected) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = dotColor,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun FrameworkDetailCard(
    frameworkName: String,
    frameworkVersion: String?,
    apiVersion: Int?,
    scope: List<String>?,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "框架信息",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            InfoRow(label = "框架", value = "$frameworkName $frameworkVersion")
            if (apiVersion != null) {
                InfoRow(label = "API 版本", value = apiVersion.toString())
            }
            if (!scope.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "作用域",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                val displayScope = if (scope.size <= 3) {
                    scope
                } else {
                    scope.take(3) + "等 ${scope.size} 个"
                }
                displayScope.forEach { pkg ->
                    Text(
                        text = "• $pkg",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 4.dp, top = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}