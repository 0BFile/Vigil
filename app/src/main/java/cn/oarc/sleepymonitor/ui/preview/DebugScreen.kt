package cn.oarc.sleepymonitor.ui.preview

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.ui.i18n.I18n
import cn.oarc.sleepymonitor.utils.RuntimeStats
import java.util.Locale

/**
 * 调试模式附加指标：负载提示 + 坐标 · FPS · SoC 温度 · 网络/蓝牙/电量。
 *
 * 调试页的其余部分（日期/时间/状态、录制·综合·监测控制簇、权限提示）直接复用标准
 * 预览的 [RightPanel]，因此控制区组件大小与位置和普通预览完全一致。
 */
@Composable
internal fun DebugMetrics(
    recording: Boolean,
    monitoring: Boolean,
) {
    val context = LocalContext.current
    val battery = rememberBatteryLevel()
    val coords = rememberCoordinates { }
    // FPS / 温度是普通 volatile 变量，需要每秒重绘一次才能刷新显示
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            tick++
        }
    }
    val thermal = androidx.compose.runtime.key(tick) { RuntimeStats.thermal }
    val fps = androidx.compose.runtime.key(tick) { RuntimeStats.analysisFps }
    val isWifi = rememberLocalWifi()
    val bluetoothOn = rememberLocalBluetooth()
    val charging = rememberLocalCharging()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (thermal?.highTemperature == true) {
            WarnChip(I18n.t("负载过重"), Color(0xFFFF9800))
        }
        if (coords.isNotBlank()) {
            Text(
                text = coords,
                color = pvFg(0.6f),
                fontSize = 12.sp,
                lineHeight = 15.sp,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MetricCell(I18n.t("FPS"), String.format(Locale.US, "%.0f", fps))
            MetricCell(
                I18n.t("SoC温度"),
                if (thermal != null && thermal.lastCelsius > 0) {
                    String.format(Locale.US, "%.0f°C", thermal.lastCelsius)
                } else {
                    "--"
                },
            )
            MetricIconCell(
                icon = if (isWifi) Icons.Filled.Wifi else Icons.Filled.SignalCellularAlt,
                tint = if (isWifi) Color(0xFF4FC3F7) else Color(0xFF9E9E9E),
                value = if (isWifi) "WiFi" else I18n.t("数据"),
            )
            MetricIconCell(
                icon = Icons.Filled.Bluetooth,
                tint = if (bluetoothOn) Color(0xFF4FC3F7) else Color(0xFF555555),
                value = if (bluetoothOn) I18n.t("开") else I18n.t("关"),
            )
            MetricIconCell(
                icon = if (charging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryFull,
                tint = if (charging) Color(0xFF66BB6A) else Color(0xFF9E9E9E),
                value = "$battery%",
            )
        }
        if (recording || monitoring) {
            Text(
                text = I18n.t("调试模式：录制与监测进行中，点“终止”结束后保持调试模式"),
                color = pvFg(0.5f),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WarnChip(text: String, tint: Color) {
    Box(
        modifier = Modifier
            .padding(vertical = 2.dp)
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text, color = tint, fontSize = 12.sp)
    }
}

@Composable
private fun MetricCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = pvFg(0.55f), fontSize = 10.sp, textAlign = TextAlign.Center)
        Text(value, color = pvFg(), fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun MetricIconCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(value, color = pvFg(), fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// 网络类型每 5 秒轮询一次，避免高频查询
@Composable
private fun rememberLocalWifi(): Boolean {
    val context = LocalContext.current
    var wifi by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            wifi = isNetworkWifi(context)
            kotlinx.coroutines.delay(5000)
        }
    }
    return wifi
}

// 蓝牙开关状态
@Composable
private fun rememberLocalBluetooth(): Boolean {
    val context = LocalContext.current
    var on by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            on = runCatching {
                val adapter = context.getSystemService(android.bluetooth.BluetoothManager::class.java)?.adapter
                adapter != null &&
                    hasPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) &&
                    adapter.isEnabled
            }.getOrDefault(false)
            kotlinx.coroutines.delay(5000)
        }
    }
    return on
}

// 是否正在充电
@Composable
private fun rememberLocalCharging(): Boolean {
    val context = LocalContext.current
    var charging by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            charging = runCatching {
                val status = context.registerReceiver(null, BatteryStatusFilter)
                (status?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
            }.getOrDefault(false)
            kotlinx.coroutines.delay(5000)
        }
    }
    return charging
}

private val BatteryStatusFilter =
    android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED)
