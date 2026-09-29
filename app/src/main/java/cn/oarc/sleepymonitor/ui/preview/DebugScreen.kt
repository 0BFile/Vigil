package cn.oarc.sleepymonitor.ui.preview

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import cn.oarc.sleepymonitor.camera.CameraItem
import cn.oarc.sleepymonitor.camera.CameraManager
import cn.oarc.sleepymonitor.camera.ManagerRecorder
import cn.oarc.sleepymonitor.camera.RecordState
import cn.oarc.sleepymonitor.rule.ThermalMonitor
import cn.oarc.sleepymonitor.service.MonitorStateBus
import cn.oarc.sleepymonitor.ui.i18n.I18n
import cn.oarc.sleepymonitor.utils.RecordEventLogger
import cn.oarc.sleepymonitor.utils.RuntimeStats
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 调试模式页（按 dev-describe「调试模式 MainActivity - Debug」设计）：
 * 横屏 = 左侧视频 + 右侧竖排面板；竖屏 = 上方视频 + 下方横排面板。
 * 面板自上而下：日期/时间/状态(固定高度) → 录制·综合·监测 三段药丸 + 录制状态与时长
 * → 压力/权限提示 → 坐标 · FPS · SoC 温度 · 网络/蓝牙/电量。
 * 结束录制或监测只停止对应功能，**保持调试模式**；点 debug 图标才退出。
 */
@Composable
fun DebugScreen(
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val isLandscape = config.screenWidthDp > config.screenHeightDp

    val cameraManager = remember { CameraManager(context) }
    val recorder = remember { ManagerRecorder(cameraManager) }
    val recordState by recorder.state.collectAsState()
    val recording = recordState is RecordState.Recording
    val monitoring by MonitorStateBus.monitoring.collectAsState()

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var selectedCameraId by remember { mutableStateOf<String?>(null) }
    var cameraItems by remember { mutableStateOf<List<CameraItem>>(emptyList()) }
    var torchOn by remember { mutableIntStateOf(0) } // 0 off 1 on 2 auto
    var recordSeconds by remember { mutableLongStateOf(0L) }
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val context2 = context

    DisposableEffect(Unit) {
        onDispose {
            runCatching { if (recorder.state.value is RecordState.Recording) recorder.stop() }
            runCatching { MonitorStateBus.stop() }
            runCatching { cameraManager.setFrameListener(null) }
            runCatching { cameraManager.release() }
        }
    }

    // 绑定预览（复用主预览的 CameraManager，保证录制/闪光灯/切换摄像头可用）
    var pvRef by remember { mutableStateOf<PreviewView?>(null) }
    val bindCamera: (PreviewView) -> Unit = { pv ->
        val id = selectedCameraId
        if (id.isNullOrEmpty()) cameraManager.bindPreview(pv, lifecycleOwner)
        else cameraManager.bindCameraById(id, pv, lifecycleOwner)
        // 切换摄像头后恢复闪光灯
        if (torchOn == 1) cameraManager.setTorch(true)
    }

    LaunchedEffect(Unit) {
        val pv = PreviewView(context2).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
        pvRef = pv
        previewView = pv
        // 分析流仅做帧率统计，让 FPS 面板显示真实数值
        cameraManager.setFrameListener(
            object : androidx.camera.core.ImageAnalysis.Analyzer {
                override fun analyze(proxy: androidx.camera.core.ImageProxy) {
                    RuntimeStats.onAnalyzedFrame()
                    proxy.close()
                }
            },
        )
        cameraItems = withContext(kotlinx.coroutines.Dispatchers.IO) {
            cameraManager.getCameraItems()
        }
        runCatching { bindCamera(pv) }
        if (!RecordEventLogger.isActive()) {
            runCatching { RecordEventLogger.start(context2, cacheOnly = true) }
        }
    }

    // 秒级刷新
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            tick = System.currentTimeMillis()
            if (recorder.state.value is RecordState.Recording) recordSeconds++
        }
    }

    // 录制/监测时长
    LaunchedEffect(recording) { if (!recording) recordSeconds = 0L }

    val exitDebug: () -> Unit = {
        runCatching { if (recorder.state.value is RecordState.Recording) recorder.stop() }
        runCatching { MonitorStateBus.stop() }
        onExit()
    }

    val toggleRecord: () -> Unit = {
        if (recorder.state.value is RecordState.Recording) {
            recorder.stop()
        } else {
            runCatching {
                val dir = "debug"
                recorder.start(
                    cn.oarc.sleepymonitor.camera.RecordRequest(
                        fileName = "debug_" + System.currentTimeMillis(),
                        relativeDir = dir,
                        withAudio = false,
                        useMediaStore = true,
                    ),
                )
                RecordEventLogger.event("sys", I18n.t("调试模式：开始调试录制"))
            }
        }
        Unit
    }
    val toggleMonitor: () -> Unit = {
        if (MonitorStateBus.monitoring.value) {
            MonitorStateBus.stop()
            RecordEventLogger.event("sys", I18n.t("调试模式：停止监测"))
        } else {
            MonitorStateBus.start()
            RecordEventLogger.event("sys", I18n.t("调试模式：开始监测"))
        }
        Unit
    }
    val stopAllAndKeepDebug: () -> Unit = {
        if (recorder.state.value is RecordState.Recording) recorder.stop()
        if (MonitorStateBus.monitoring.value) MonitorStateBus.stop()
        RecordEventLogger.event("sys", I18n.t("调试模式：结束录制与监测"))
        Unit
    }

    val cycleCamera: () -> Unit = {
        val items = cameraItems
        if (items.isNotEmpty()) {
            val idx = items.indexOfFirst { it.cameraId == selectedCameraId }
            val next = items[(idx + 1 + items.size) % items.size]
            selectedCameraId = next.cameraId
            pvRef?.let { pv -> runCatching { bindCamera(pv) } }
            RecordEventLogger.event("sys", I18n.t("调试模式：切换摄像头") + " " + next.cameraId)
        }
    }

    val panel: @Composable (Modifier) -> Unit = { m ->
        DebugInfoPanel(
            modifier = m,
            isLandscape = isLandscape,
            recording = recording,
            monitoring = monitoring,
            recordSeconds = recordSeconds,
            now = tick,
            onToggleRecord = toggleRecord,
            onStartBoth = {
                if (MonitorStateBus.monitoring.value.not()) MonitorStateBus.start()
                toggleRecord()
            },
            onToggleMonitor = toggleMonitor,
            onStopAll = stopAllAndKeepDebug,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (isLandscape) {
            // 横屏：左视频(4:3) + 右面板
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(220.dp)
                    .align(Alignment.CenterStart),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF2A2A2A))
                            .clickable { exitDebug() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.BugReport,
                            contentDescription = I18n.t("退出调试模式"),
                            tint = Color(0xFF66BB6A),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = {
                        (context as? android.app.Activity)?.requestedOrientation =
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }) {
                        Icon(
                            Icons.Filled.ScreenRotation,
                            contentDescription = I18n.t("屏幕旋转至竖屏"),
                            tint = Color.White,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .padding(horizontal = 8.dp),
                ) {
                    CameraPreviewSurface(previewView, Modifier.fillMaxSize())
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FlashToggle(
                        mode = torchOn,
                        onChange = { m ->
                            torchOn = m
                            cameraManager.setTorch(m == 1)
                        },
                    )
                    IconButton(onClick = { cycleCamera() }) {
                        Icon(
                            Icons.Filled.Cameraswitch,
                            contentDescription = I18n.t("切换摄像头"),
                            tint = Color.White,
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxHeight()) {
                panel(
                    Modifier
                        .align(Alignment.CenterEnd)
                        .width(300.dp)
                        .fillMaxHeight(),
                )
            }
        } else {
            // 竖屏：上视频(3:4) + 下面板
            Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(96.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    FlashToggle(
                        mode = torchOn,
                        onChange = { m ->
                            torchOn = m
                            cameraManager.setTorch(m == 1)
                        },
                    )
                    IconButton(onClick = { cycleCamera() }) {
                        Icon(
                            Icons.Filled.Cameraswitch,
                            contentDescription = I18n.t("切换摄像头"),
                            tint = Color.White,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp),
                ) {
                    CameraPreviewSurface(previewView, Modifier.fillMaxSize())
                }
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(96.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .align(Alignment.CenterHorizontally)
                            .size(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF2A2A2A))
                            .clickable { exitDebug() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.BugReport,
                            contentDescription = I18n.t("退出调试模式"),
                            tint = Color(0xFF66BB6A),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    IconButton(onClick = {
                        (context as? android.app.Activity)?.requestedOrientation =
                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                    }) {
                        Icon(
                            Icons.Filled.ScreenRotation,
                            contentDescription = I18n.t("屏幕旋转至横屏"),
                            tint = Color.White,
                        )
                    }
                }
            }
            panel(
                Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
            }
        }
    }
}

@Composable
private fun CameraPreviewSurface(previewView: PreviewView?, modifier: Modifier = Modifier) {
    if (previewView == null) {
        Box(modifier.background(Color(0xFF111111)))
        return
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}

@Composable
private fun FlashToggle(mode: Int, onChange: (Int) -> Unit) {
    IconButton(onClick = { onChange((mode + 1) % 3) }) {
        Icon(
            imageVector = if (mode == 0) Icons.Filled.FlashlightOff else Icons.Filled.FlashlightOn,
            contentDescription = I18n.t("闪光灯"),
            tint = if (mode == 0) Color.White else Color(0xFFFFC107),
        )
    }
}

/** 调试信息面板：日期/时间/状态 + 三段药丸 + 提示 + 指标行（FPS/温度/网络/蓝牙/电量/坐标） */
@Composable
private fun DebugInfoPanel(
    modifier: Modifier,
    isLandscape: Boolean,
    recording: Boolean,
    monitoring: Boolean,
    recordSeconds: Long,
    now: Long,
    onToggleRecord: () -> Unit,
    onStartBoth: () -> Unit,
    onToggleMonitor: () -> Unit,
    onStopAll: () -> Unit,
) {
    val context = LocalContext.current
    val battery = rememberBatteryLevel()
    val coords = rememberCoordinates { }
    val thermal = RuntimeStats.thermal
    val fps = RuntimeStats.analysisFps
    val missing = missingPermissions(context).size
    val isWifi = rememberLocalWifi()
    val bluetoothOn = rememberLocalBluetooth()
    val charging = rememberLocalCharging()

    Column(
        modifier = modifier
            .background(Color(0xFF0D0D0D))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 顶部：日期 / 时间 / 状态（固定高度，避免跳动）
        Column(
            modifier = Modifier.height(if (isLandscape) 92.dp else 78.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date(now)),
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 18.sp,
            )
            Text(
                text = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(now)),
                color = Color.White,
                fontSize = 15.sp,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusDot(I18n.t("录制"), recording, Color(0xFFE5484D))
                StatusDot(I18n.t("监测"), monitoring, Color(0xFF66BB6A))
                StatusDot(I18n.t("空闲"), !recording && !monitoring, Color(0xFF9E9E9E))
            }
        }
        Spacer(Modifier.height(6.dp))

        // 中部：药丸
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF1F1F1F))
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PillCircle(
                icon = if (recording) Icons.Filled.Stop else Icons.Filled.Videocam,
                tint = if (recording) Color(0xFFE5484D) else Color.White,
                desc = if (recording) I18n.t("仅停止录制") else I18n.t("仅开始录制"),
                onClick = onToggleRecord,
            )
            PillCircle(
                icon = Icons.Filled.PlayArrow,
                tint = Color.White,
                primary = true,
                desc = I18n.t("录制+监测综合开关"),
                onClick = onStartBoth,
            )
            PillCircle(
                icon = if (monitoring) Icons.Filled.Stop else Icons.Filled.MonitorHeart,
                tint = if (monitoring) Color(0xFF66BB6A) else Color.White,
                desc = if (monitoring) I18n.t("仅停止监测") else I18n.t("仅开始监测"),
                onClick = onToggleMonitor,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = if (recording) {
                I18n.t("正在录制") + " " + String.format(Locale.US, "%02d:%02d", recordSeconds / 60, recordSeconds % 60)
            } else {
                I18n.t("未在录制")
            },
            color = if (recording) Color(0xFFE5484D) else Color(0xFFBDBDBD),
            fontSize = 13.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (recording) Color(0x33E5484D) else Color(0x1FBDBDBD))
                .padding(horizontal = 12.dp, vertical = 3.dp),
        )
        Text(
            text = I18n.t("结束录制与监测"),
            color = Color(0xFF90CAF9),
            fontSize = 12.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { onStopAll() }
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )

        Spacer(Modifier.weight(1f))

        // 提示
        if (thermal?.highTemperature == true) {
            WarnChip(I18n.t("负载过重"), Color(0xFFFF9800))
        }
        if (missing > 0) {
            WarnChip(I18n.t("缺少权限") + " $missing", Color(0xFFFF9800))
        }

        // 指标行
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (coords.isNotBlank()) {
                Text(coords, color = Color(0xFFBDBDBD), fontSize = 11.sp, lineHeight = 14.sp)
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
        }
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
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatusDot(label: String, on: Boolean, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (on) color else Color(0xFF555555)),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = label,
            color = if (on) Color.White else Color(0xFF777777),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun PillCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    desc: String,
    onClick: () -> Unit,
    primary: Boolean = false,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(50))
            .background(if (primary) Color(0xFF2F6FED) else Color(0xFF2C2C2C))
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun WarnChip(text: String, color: Color) {
    Text(
        text = "! " + text,
        color = color,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.18f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
private fun MetricCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = Color(0xFF8C8C8C), fontSize = 10.sp, textAlign = TextAlign.Center)
        Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
                val bm = context.getSystemService(android.bluetooth.BluetoothManager::class.java)
                val adapter = bm?.adapter
                adapter != null && hasPermission(context, android.Manifest.permission.BLUETOOTH_CONNECT) &&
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
                val status = context.registerReceiver(
                    null,
                    android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED),
                )
                val plugged = status?.getIntExtra(android.os.BatteryManager.EXTRA_PLUGGED, 0) ?: 0
                plugged != 0
            }.getOrDefault(false)
            kotlinx.coroutines.delay(5000)
        }
    }
    return charging
}
