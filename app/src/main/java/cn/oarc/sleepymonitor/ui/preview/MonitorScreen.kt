package cn.oarc.sleepymonitor.ui.preview

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.location.LocationManager
import android.os.BatteryManager
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.camera.core.CameraSelector
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import cn.oarc.sleepymonitor.ui.theme.awayFromCutoutPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.FlipCameraAndroid
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import cn.oarc.sleepymonitor.camera.CameraItem
import cn.oarc.sleepymonitor.camera.CameraManager
import cn.oarc.sleepymonitor.camera.ManagerRecorder
import cn.oarc.sleepymonitor.camera.RecordRequest
import cn.oarc.sleepymonitor.camera.RecordState
import cn.oarc.sleepymonitor.service.MonitorStateBus
import cn.oarc.sleepymonitor.camera.FrameAnalyzer
import cn.oarc.sleepymonitor.rule.AlertEngine
import cn.oarc.sleepymonitor.sensor.AudioMonitor
import cn.oarc.sleepymonitor.sensor.AccelMonitor
import cn.oarc.sleepymonitor.utils.EventSink
import cn.oarc.sleepymonitor.utils.FileHelper
import cn.oarc.sleepymonitor.utils.RecordEventLogger
import cn.oarc.sleepymonitor.utils.AudioOnlyRecorder
import cn.oarc.sleepymonitor.utils.SmbUploader
import cn.oarc.sleepymonitor.ui.biometric.awaitBiometric
import cn.oarc.sleepymonitor.ui.biometric.canUseBiometric
import cn.oarc.sleepymonitor.ui.biometric.startBiometricPrompt
import cn.oarc.sleepymonitor.ui.history.HistoryDetailScreen
import cn.oarc.sleepymonitor.ui.history.HistoryScreen
import cn.oarc.sleepymonitor.ui.settings.SettingsScreen
import cn.oarc.sleepymonitor.ui.settings.SettingsGroupScreen
import cn.oarc.sleepymonitor.ui.settings.SettingsSubScreen
import cn.oarc.sleepymonitor.ui.theme.SleepyMonitorTheme
import cn.oarc.sleepymonitor.ui.i18n.LocalStrings
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.data.AppSettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val REQUIRED_PERMISSIONS = arrayOf(
    Manifest.permission.CAMERA,
    Manifest.permission.RECORD_AUDIO,
    Manifest.permission.READ_MEDIA_VIDEO,
    Manifest.permission.READ_MEDIA_AUDIO,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

private val dateFormat = SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

private const val ROUTE_PREVIEW = "preview"
private const val ROUTE_HISTORY = "history"
private const val ROUTE_SETTINGS = "settings"
private const val ROUTE_SETTINGS_GROUP = "settings/group/{groupId}"
private const val ROUTE_SETTINGS_SUB = "settings/sub/{subId}"
private const val ROUTE_SETTINGS_HELP = "settings/help"
private const val ROUTE_AREA_EDITOR = "monitor-area"
private const val ROUTE_DEBUG = "debug"
private const val ROUTE_DETAIL = "detail/{itemId}"

private const val TORCH_OFF = 0
private const val TORCH_ON = 1
private const val TORCH_AUTO = 2
private const val TORCH_LIGHT_ON_LUX = 15f
private const val TORCH_LIGHT_OFF_LUX = 45f

private const val LOC_TAG = "SM-LOC"

private var locLogFile: java.io.File? = null
private val locLogLock = Any()

private fun locLog(context: Context, message: String, error: Throwable? = null) {
    synchronized(locLogLock) {
        runCatching {
            val f = locLogFile ?: java.io.File(
                context.externalCacheDir,
                SimpleDateFormat("yyyyMMdd-HHmmss", Locale.getDefault()).format(Date()) + ".log",
            ).also { locLogFile = it }
            val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
            val line = buildString {
                append(ts).append("  ").append(message)
                if (error != null) {
                    append('\n').append(Log.getStackTraceString(error))
                }
                append('\n')
            }
            f.appendText(line)
            Log.e(LOC_TAG, message, error)
        }
    }
}

private val CONTROL: Dp = 39.dp
private val CUTOUT_BUFFER: Dp = 39.dp
private val LONG_SIDE_MARGIN: Dp = 39.dp
private val PILL_UNIT: Dp = 68.dp
private val SIDE_COLUMN_WIDTH: Dp = 51.dp

sealed interface AppScreen {
    data object Preview : AppScreen
    data object History : AppScreen
    data object Settings : AppScreen
    data object AreaEditor : AppScreen
    data object Debug : AppScreen
    data class Detail(val itemId: Long) : AppScreen
}

private fun navRouteOf(s: AppScreen): String = when (s) {
    is AppScreen.Detail -> "d:" + s.itemId.toString()
    AppScreen.History -> "h"
    AppScreen.Settings -> "s"
    AppScreen.AreaEditor -> "a"
    AppScreen.Debug -> "g"
    else -> "p"
}

private fun navRouteParse(r: String): AppScreen = when {
    r == "h" -> AppScreen.History
    r == "s" -> AppScreen.Settings
    r == "a" -> AppScreen.AreaEditor
    r.startsWith("d:") -> runCatching {
        AppScreen.Detail(r.substringAfter(':').toLong())
    }.getOrDefault(AppScreen.Preview)
    else -> AppScreen.Preview
}

private fun routeOf(s: AppScreen): String = when (s) {
    AppScreen.Preview -> ROUTE_PREVIEW
    AppScreen.History -> ROUTE_HISTORY
    AppScreen.Settings -> ROUTE_SETTINGS
    AppScreen.AreaEditor -> ROUTE_AREA_EDITOR
    AppScreen.Debug -> ROUTE_DEBUG
    is AppScreen.Detail -> "detail/${s.itemId}"
}

internal var lastNavRoute: String = "p"

object RecordingHooks {
    var isActive: (() -> Boolean)? = null
    var stopAll: (() -> Unit)? = null
    var pauseForBackground: (() -> Unit)? = null
    var leaveBehavior: String? = null
}

val LocalScreenTorch = androidx.compose.runtime.compositionLocalOf { false }

@androidx.compose.runtime.Composable
private fun pvBg(): Color =
    if (LocalScreenTorch.current) Color(0xFFFFFFFF) else Color.Black

@androidx.compose.runtime.Composable
internal fun pvFg(alpha: Float = 1f): Color =
    if (LocalScreenTorch.current) Color(0xFF141414).copy(alpha = alpha) else Color.White.copy(alpha = alpha)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraManager = remember { CameraManager(context) }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FIT_CENTER } }

    var cameraGranted by remember {
        mutableStateOf(hasPermission(context, Manifest.permission.CAMERA))
    }
    var missingCount by remember { mutableStateOf(missingPermissions(context).size) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        cameraGranted = result[Manifest.permission.CAMERA] == true
        missingCount = missingPermissions(context).size
    }

    val recorder = remember { ManagerRecorder(cameraManager) }
    val recordState by recorder.state.collectAsState()
    val recording = recordState is RecordState.Recording
    val monitoring by MonitorStateBus.monitoring.collectAsState()
    var recordSeconds by remember { mutableLongStateOf(0L) }
    // 录制会话（即使当前抽帧为 0 不写视频，也保持会话/计时/侦测）
    var recordSession by remember { mutableStateOf(false) }
    // 本会话是否已经写出过视频分片（用于只在第一段写 FPS 行）
    var recordedParts by remember { mutableIntStateOf(0) }
    // 是否刚因抽帧为 0 暂停了实际录像（恢复时补一条 SPLIT）
    var detectOnlyPause by remember { mutableStateOf(false) }
    // 视频因锁屏/后台暂时停止；恢复前台后需要续录
    var resumeVideoAfterFallback by remember { mutableStateOf(false) }
    // 录制被相机中断后的 2 秒重试状态
    var videoRetryActive by remember { mutableStateOf(false) }
    // 录制会话起点：分片续录时保持不变，用于计时连续累加
    val sessionStartAt = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    var torchMode by remember { mutableIntStateOf(TORCH_OFF) }
    // 手电切换会造成画面剧烈变化，短暂豁免运动触发，避免自动开关灯形成告警循环
    val torchMotionExemptUntil = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    var overlayOn by remember { mutableStateOf(false) }
    var cameraItems by remember { mutableStateOf<List<CameraItem>>(emptyList()) }
    var selectedCameraId by remember { mutableStateOf<String?>(null) }
    // 后摄镜头倍率（0.5x/1x/2x/3x），切换镜头后保持
    var rearZoom by rememberSaveable { mutableFloatStateOf(1f) }

    val activeCamItem = cameraItems.firstOrNull { it.cameraId == selectedCameraId }
    val isFrontCamera = activeCamItem?.lensFacing == CameraSelector.LENS_FACING_FRONT
    val screenTorch = isFrontCamera && torchMode == TORCH_ON
    DisposableEffect(screenTorch) {
        val act = context as? Activity
        val lp = act?.window?.attributes
        if (act != null && lp != null) {
            if (screenTorch) {
                lp.screenBrightness = 0.9f
                act.window.attributes = lp
            } else {
                lp.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                act.window.attributes = lp
            }
        }
        onDispose {
            if (screenTorch && act != null) {
                val lp2 = act.window.attributes
                lp2.screenBrightness = android.view.WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                act.window.attributes = lp2
            }
        }
    }

    val started = recordSession || monitoring

    DisposableEffect(Unit) {
        onDispose { cameraManager.release() }
    }

    val appSettings by remember {
        SettingsRepository(context.applicationContext)
    }.settings.collectAsState(initial = AppSettings())
    val settingsRepo = remember { SettingsRepository(context.applicationContext) }
    val triggerUntil = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    // 已应用到相机会话的抽帧值（触发窗口切换时用于判断是否需要重建）
    val appliedSkipRef = remember { java.util.concurrent.atomic.AtomicInteger(-1) }
    // 当前片段开始时间（用于避免刚开始录制就切换帧率）
    val segmentStartAtRef = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    val recordQualitySetting =
        if (appSettings.recordResolution == "same") appSettings.resolution else appSettings.recordResolution
    cameraManager.preferredQuality = recordQualitySetting
    LaunchedEffect(appSettings.watermark) {
        // 仅在模式实际变化时重绑，避免启动时多余重绑
        if (cameraManager.watermarkMode != appSettings.watermark) {
            cameraManager.setWatermarkMode(appSettings.watermark)
            if (cameraGranted && !recording) {
                val qid = selectedCameraId
                if (qid != null) {
                    cameraManager.bindCameraById(qid, previewView, lifecycleOwner)
                } else {
                    cameraManager.bindPreview(previewView, lifecycleOwner)
                }
            }
        }
    }
    LaunchedEffect(recordQualitySetting, appSettings.frameSkipNormal, appSettings.frameSkipTrigger) {
        // 质量档位 / 录制抽帧变更需重绑才生效（录制中不重绑）
        val skipNow = if (appSettings.triggerFpsSwitch &&
            System.currentTimeMillis() < triggerUntil.get()
        ) {
            appSettings.frameSkipTrigger
        } else {
            appSettings.frameSkipNormal
        }
        appliedSkipRef.set(skipNow)
        cameraManager.setRecordFrameSkip(skipNow)
        if (cameraGranted && !recording) {
            val qid = selectedCameraId
            if (qid != null) {
                cameraManager.bindCameraById(qid, previewView, lifecycleOwner)
            } else {
                cameraManager.bindPreview(previewView, lifecycleOwner)
            }
        }
    }
    LaunchedEffect(appSettings.monitorResolution) {
        val v = appSettings.monitorResolution
        if (cameraManager.monitorResolution != v) {
            cameraManager.monitorResolution = v
            if (cameraGranted && !recording) {
                val qid = selectedCameraId
                if (qid != null) {
                    cameraManager.bindCameraById(qid, previewView, lifecycleOwner)
                } else {
                    cameraManager.bindPreview(previewView, lifecycleOwner)
                }
            }
        }
    }
    LaunchedEffect(appSettings.locationIntervalMin) {
        RecordEventLogger.setLocationInterval(appSettings.locationIntervalMin)
    }
    val overlayEnabled = appSettings.overlayMode != "off"
    val latestSettings by androidx.compose.runtime.rememberUpdatedState(appSettings)

    LaunchedEffect(cameraGranted) {
        if (!cameraGranted) return@LaunchedEffect
        val items = withContext(Dispatchers.IO) { cameraManager.getCameraItems() }
        cameraItems = items
        if (selectedCameraId == null) {
            // 依据「默认摄像头」选择初始镜头
            val wantFront = appSettings.defaultCamera == "front"
            val want = if (wantFront) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
            selectedCameraId = items.firstOrNull { it.lensFacing == want }?.cameraId
                ?: items.firstOrNull { it.lensFacing == CameraSelector.LENS_FACING_BACK }?.cameraId
                ?: items.firstOrNull()?.cameraId
            val id = selectedCameraId
            if (id != null) {
                cameraManager.bindCameraById(id, previewView, lifecycleOwner)
            } else {
                cameraManager.bindPreview(previewView, lifecycleOwner)
            }
        }
    }

    LaunchedEffect(recordSession) {
        if (recordSession) {
            while (true) {
                val start = sessionStartAt.get()
                recordSeconds = if (start > 0L) {
                    ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(0L)
                } else {
                    recordSeconds + 1L
                }
                delay(500L)
            }
        } else if (sessionStartAt.get() == 0L) {
            // 真正结束才归零；分片切换期间 sessionStartAt 仍保留
            recordSeconds = 0L
        }
    }

    val lockBehavior = appSettings.lockBehavior

    // 告警动作执行器的宿主钩子
    DisposableEffect(Unit) {
        val mainActivity = context as? Activity
        cn.oarc.sleepymonitor.rule.ActionExecutors.stopVideoRecording = {
            if (recorder.state.value is RecordState.Recording) recorder.stop()
        }
        cn.oarc.sleepymonitor.rule.ActionExecutors.applyBrightness = { level ->
            val act = mainActivity
            if (act != null) {
                val lp = act.window.attributes
                lp.screenBrightness = (level.coerceIn(1, 100)) / 100f
                act.window.attributes = lp
            }
        }
        cn.oarc.sleepymonitor.rule.ActionExecutors.requestSmsPermission = {
            permissionLauncher.launch(arrayOf(Manifest.permission.SEND_SMS))
            false
        }
        cn.oarc.sleepymonitor.rule.ActionExecutors.requestCallPermission = {
            permissionLauncher.launch(arrayOf(Manifest.permission.CALL_PHONE))
            false
        }
        onDispose {
            cn.oarc.sleepymonitor.rule.ActionExecutors.stopVideoRecording = null
            cn.oarc.sleepymonitor.rule.ActionExecutors.applyBrightness = null
            cn.oarc.sleepymonitor.rule.ActionExecutors.requestSmsPermission = null
            cn.oarc.sleepymonitor.rule.ActionExecutors.requestCallPermission = null
        }
    }

    val appScope = androidx.compose.runtime.rememberCoroutineScope()
    val fireRef = remember {
        arrayOfNulls<(String, String, Long, Map<String, Any?>) -> Unit>(1)
    }
    val alertEngineRef = remember { arrayOfNulls<AlertEngine>(1) }
    // 监测/录制开始结束等非检测类触发的派发入口
    val alertDispatchRef = remember {
        arrayOfNulls<(String, String) -> Unit>(1)
    }
    val notifyAlert: (String, String) -> Unit = { type, label ->
        alertDispatchRef[0]?.invoke(type, label)
    }
    val systemTriggers = remember {
        cn.oarc.sleepymonitor.rule.SystemTriggerMonitor(context) { type, label, extras ->
            appScope.launch { fireRef[0]?.invoke(type, label, 0L, extras) }
        }
    }
    val thermalMonitor = remember { cn.oarc.sleepymonitor.rule.ThermalMonitor(context) }
    DisposableEffect(Unit) {
        thermalMonitor.start()
        cn.oarc.sleepymonitor.utils.RuntimeStats.thermal = thermalMonitor
        onDispose {
            thermalMonitor.stop()
            cn.oarc.sleepymonitor.utils.RuntimeStats.thermal = null
        }
    }
    DisposableEffect(appSettings.highTempReduce) {
        thermalMonitor.reduceEnabled = appSettings.highTempReduce
        onDispose { }
    }
    // 触摸/按键输入触发
    DisposableEffect(Unit) {
        cn.oarc.sleepymonitor.rule.ActionExecutors.notifyUserInput = { src ->
            systemTriggers.notifyUserInput(src)
        }
        onDispose { cn.oarc.sleepymonitor.rule.ActionExecutors.notifyUserInput = null }
    }
    val sysTriggerActive = recordSession || monitoring
    DisposableEffect(
        appSettings.pingEnabled, appSettings.pingHost, appSettings.pingIntervalSec,
        appSettings.pingFailCount, appSettings.batteryLowPercent, appSettings.batteryHighPercent,
        appSettings.mappingCards, appSettings.alarmMode,
    ) {
        val targets = ArrayList<cn.oarc.sleepymonitor.rule.SystemTriggerMonitor.PingTarget>()
        if (appSettings.alarmMode != "map" &&
            appSettings.pingEnabled && appSettings.pingHost.isNotBlank()
        ) {
            targets.add(
                cn.oarc.sleepymonitor.rule.SystemTriggerMonitor.PingTarget(
                    key = "global",
                    host = appSettings.pingHost,
                    intervalSec = appSettings.pingIntervalSec,
                    failCount = appSettings.pingFailCount,
                ),
            )
        }
        if (appSettings.alarmMode == "map") {
            val cards = cn.oarc.sleepymonitor.data.MappingCard.decodeCached(appSettings.mappingCards)
            for (card in cards) {
                if (!card.enabled) continue
                for (id in listOf("ping_lost", "ping_online")) {
                    if (id !in card.triggerIds) continue
                    val host = card.param("trigger", id, "host").trim()
                    if (host.isBlank()) continue
                    targets.add(
                        cn.oarc.sleepymonitor.rule.SystemTriggerMonitor.PingTarget(
                            key = "card:${card.id}:$id",
                            host = host,
                            intervalSec = card.param("trigger", id, "interval")
                                .toIntOrNull() ?: appSettings.pingIntervalSec,
                            failCount = card.param("trigger", id, "fails")
                                .toIntOrNull() ?: appSettings.pingFailCount,
                        ),
                    )
                }
            }
        }
        systemTriggers.updateConfig(
            cn.oarc.sleepymonitor.rule.SystemTriggerMonitor.Config(
                pingTargets = targets,
                batteryLowPercent = appSettings.batteryLowPercent,
                batteryHighPercent = appSettings.batteryHighPercent,
            ),
        )
        onDispose { }
    }
    DisposableEffect(sysTriggerActive) {
        if (sysTriggerActive) systemTriggers.start() else systemTriggers.stop()
        onDispose { systemTriggers.stop() }
    }
    val partStartAt = remember { java.util.concurrent.atomic.AtomicLong(0L) }
    val partIndex = remember { java.util.concurrent.atomic.AtomicInteger(1) }
    val sessionStampRef = remember { java.util.concurrent.atomic.AtomicReference<String?>(null) }
    val lastNameRef = remember { java.util.concurrent.atomic.AtomicReference<String>("") }
    var segmentRestart by remember { mutableStateOf(false) }
    var recordDurationFired by remember { mutableStateOf(false) }

    fun beginSession() {
        val now = System.currentTimeMillis()
        sessionStartAt.set(now)
        partStartAt.set(now)
        partIndex.set(1)
        recordedParts = 0
        detectOnlyPause = false
        resumeVideoAfterFallback = false
        videoRetryActive = false
        sessionStampRef.set(FileHelper.sessionStamp(now))
    }

    /** 当前抽帧值对应的实际录制帧率（上限为用户设置的最大帧率）。 */
    fun currentFps(skip: Int): Int =
        if (skip <= 0) 0
        else minOf(latestSettings.fpsMax.coerceIn(1, 60), (30 / skip.coerceAtLeast(1)).coerceIn(1, 30))

    fun startRecordingNow() {
        val s = latestSettings
        val firstSegment = sessionStartAt.get() == 0L
        if (firstSegment) beginSession()
        FileHelper.nomediaWanted = s.hideGallery
        // 录制抽帧：触发窗口内用 frameSkipTrigger，否则用 frameSkipNormal（值越大帧率越低）
        val inTriggerWindow = System.currentTimeMillis() < triggerUntil.get()
        val skipNow = (if (segmentRestart && s.triggerFpsSwitch && appliedSkipRef.get() > 0) {
            appliedSkipRef.get()
        } else if (s.triggerFpsSwitch && inTriggerWindow) {
            s.frameSkipTrigger
        } else {
            s.frameSkipNormal
        }).coerceAtLeast(0)
        android.util.Log.i(
            "SM_FPS",
            "start recording skip=$skipNow normal=${s.frameSkipNormal} " +
                "trigger=${s.frameSkipTrigger} switch=${s.triggerFpsSwitch} window=$inTriggerWindow",
        )
        appliedSkipRef.set(skipNow)
        cameraManager.setRecordFrameSkip(skipNow)
        cameraManager.setRestartPending(false)
        if (skipNow <= 0) {
            // 抽帧 0：这段不存视频、不开音频，只保持会话与侦测
            segmentStartAtRef.set(0L)
            android.util.Log.i("SM_FPS", "detect only (skip=0)")
            return
        }
        // 从「仅侦测」恢复：补一条 SPLIT，保证日志中的帧率段与视频分片一一对应
        if (detectOnlyPause && recordedParts > 0) {
            RecordEventLogger.split(
                if (inTriggerWindow) I18n.t("触发切帧率") else I18n.t("恢复非触发帧率"),
                currentFps(skipNow),
            )
        }
        detectOnlyPause = false
        val partNow = System.currentTimeMillis()
        segmentStartAtRef.set(partNow)
        partStartAt.set(partNow)
        val stamp = sessionStampRef.get()
        val sub = if (s.folderPerStart) stamp else null
        val audioPerm = hasPermission(context, Manifest.permission.RECORD_AUDIO)
        if (!s.storeVideo) {
            // 不保存视频：仅按需保留隐式收音
            if (s.audioEnabled && s.storeAudio && audioPerm && !AudioOnlyRecorder.isActive) {
                if (AudioOnlyRecorder.start(context, s.audioSampleRate)) {
                    RecordEventLogger.event("sys", I18n.t("仅录音开始"))
                }
            }
            return
        }
        val target = FileHelper.videoTarget(context, s.videoStoragePath, sub)
        FileHelper.ensureNoMedia(context, target, sub)
        val length = if (s.segmentMinutes > 0) s.segmentMinutes else s.maxRecordMinutes
        val baseName = FileHelper.recordFileName(
            s.namingPattern, sessionStartAt.get(), length, partIndex.get(), "mp4",
        )
        val name = if (partIndex.get() > 1 && !s.namingPattern.contains('p')) {
            baseName + "_p${partIndex.get()}"
        } else {
            baseName
        }
        lastNameRef.set("$name.mp4")
        val withAudio = s.audioEnabled && s.storeAudio && audioPerm && !s.separateAV
        if (s.separateAV && s.audioEnabled && s.storeAudio && audioPerm && !AudioOnlyRecorder.isActive) {
            if (AudioOnlyRecorder.start(context, s.audioSampleRate)) {
                RecordEventLogger.event("sys", I18n.t("分离录音开始"))
            }
        }
        if (recordedParts == 0) RecordEventLogger.fps(currentFps(skipNow))
        recorder.start(
            RecordRequest(
                fileName = name,
                relativeDir = target.relativeDir,
                withAudio = withAudio,
                useMediaStore = target.useMediaStore,
                outputFilePath = target.fileDir?.absolutePath,
                treeUri = target.treeUri,
                sessionStamp = sub,
            )
        )
        if (recorder.state.value is RecordState.Recording) recordedParts++
    }

    // 触发窗口变化时切换抽帧：录制中会结束当前片段并以新帧率接续（有最小片段保护）；
    // 目标抽帧为 0 时暂停写视频、仅保留侦测，恢复非 0 后继续录制。
    fun applyTriggerFps() {
        val s = latestSettings
        // 该功能会结束当前片段，默认关闭
        if (!s.triggerFpsSwitch) return
        val inTrigger = System.currentTimeMillis() < triggerUntil.get()
        val target = (if (inTrigger) s.frameSkipTrigger else s.frameSkipNormal)
            .coerceAtLeast(0)
        val rs = recorder.state.value

        if (rs !is RecordState.Recording) {
            if (target <= 0) {
                // 已经处于「仅侦测」：只同步抽帧值，不启动录像
                if (appliedSkipRef.get() != 0) {
                    appliedSkipRef.set(0)
                    cameraManager.setRecordFrameSkip(0)
                }
                return
            }
            // 分片/暂停的 Finalize 尚未完成：交给 Finished 分支按最新抽帧续录
            if (segmentRestart) return
            if (recordSession && sessionStartAt.get() > 0L) {
                // 从「仅侦测」恢复录制；SPLIT 由 startRecordingNow 按需补写
                appliedSkipRef.set(target)
                cameraManager.setRecordFrameSkip(target)
                cameraManager.setRestartPending(false)
                startRecordingNow()
            }
            return
        }

        if (target == appliedSkipRef.get()) return
        // 刚开录的片段不切，避免频繁切片；延迟后按最新窗口重新计算
        val age = System.currentTimeMillis() - segmentStartAtRef.get()
        if (age < 1000L) {
            appScope.launch {
                delay(1000L - age + 50L)
                if (recordSession) applyTriggerFps()
            }
            return
        }
        val reason = when {
            target <= 0 -> I18n.t("暂停录制（仅侦测）")
            inTrigger -> I18n.t("触发切帧率")
            else -> I18n.t("恢复非触发帧率")
        }
        RecordEventLogger.split(reason, currentFps(target))
        appliedSkipRef.set(target)
        cameraManager.setRecordFrameSkip(target)
        if (target <= 0) {
            // 暂停后恢复空闲预览帧率；恢复录制时再重建固定帧率会话
            detectOnlyPause = true
            cameraManager.setRestartPending(false)
        } else {
            cameraManager.setRestartPending(true)
        }
        segmentRestart = true
        recorder.stop()
    }

    // 录像被中断后，解锁且回到前台时每 2 秒重试一次
    LaunchedEffect(videoRetryActive, recordSession) {
        while (videoRetryActive && recordSession) {
            delay(2000L)
            if (!videoRetryActive || !recordSession) break
            if (recorder.state.value is RecordState.Recording) {
                videoRetryActive = false
                break
            }
            val pm = context.getSystemService(android.content.Context.POWER_SERVICE)
                as? android.os.PowerManager
            val kg = context.getSystemService(android.content.Context.KEYGUARD_SERVICE)
                as? android.app.KeyguardManager
            if (pm?.isInteractive != true || kg?.isKeyguardLocked == true) continue
            val owner = context as? androidx.lifecycle.LifecycleOwner
            if (owner != null &&
                !owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            ) {
                continue
            }
            val s = latestSettings
            val inTrigger = System.currentTimeMillis() < triggerUntil.get()
            val skipNow = (if (segmentRestart && s.triggerFpsSwitch && appliedSkipRef.get() > 0) {
                appliedSkipRef.get()
            } else if (s.triggerFpsSwitch && inTrigger) {
                s.frameSkipTrigger
            } else {
                s.frameSkipNormal
            }).coerceAtLeast(0)
            if (skipNow <= 0) {
                // 当前设置本身是仅侦测，不需要重试视频
                videoRetryActive = false
                break
            }
            runCatching { startRecordingNow() }
            if (recorder.state.value is RecordState.Recording) {
                videoRetryActive = false
                RecordEventLogger.event("sys", I18n.t("录制恢复"))
                cn.oarc.sleepymonitor.utils.RuntimeStats.noteEvent("sys", I18n.t("录制恢复"), 0)
            }
        }
    }

    // 分片监视：按时长/大小切段，按最长录制时间停止
    LaunchedEffect(recording) {
        val bytesJob = launch {
            while (true) {
                cn.oarc.sleepymonitor.utils.RuntimeStats.recordBytes = cameraManager.recordBytes.value
                kotlinx.coroutines.delay(1000)
            }
        }
        try {
        if (!recording) return@LaunchedEffect
        val s = latestSettings
        val limitBytes = s.splitSizeMb.coerceAtLeast(1).toLong() * 1024L * 1024L
        while (true) {
            kotlinx.coroutines.delay(1000)
            if (recorder.state.value !is RecordState.Recording) break
            val now = System.currentTimeMillis()
            val partElapsed = now - partStartAt.get()
            val totalElapsed = now - sessionStartAt.get()
            val durationSplit = s.segmentMinutes > 0 && partElapsed >= s.segmentMinutes * 60_000L
            val sizeSplit = cameraManager.recordBytes.value >= limitBytes
            val maxHit = s.maxRecordMinutes > 0 && totalElapsed >= s.maxRecordMinutes * 60_000L
            if (s.recordDurationMin > 0) {
                if (totalElapsed >= s.recordDurationMin * 60_000L) {
                    if (!recordDurationFired) {
                        recordDurationFired = true
                        systemTriggers.notifyRecordDurationReached(s.recordDurationMin)
                    }
                } else {
                    recordDurationFired = false
                }
            }
            if (maxHit) {
                segmentRestart = false
                notifyAlert("record_stop", I18n.t("录制结束"))
                RecordEventLogger.event("sys", I18n.t("达到最长录制时间"))
                recorder.stop()
                break
            }
            if (durationSplit || sizeSplit) {
                segmentRestart = true
                RecordEventLogger.split(
                    if (sizeSplit) I18n.t("达到分片大小") else I18n.t("达到分片时长"),
                    currentFps(appliedSkipRef.get()),
                )
                RecordEventLogger.event(
                    "sys",
                    (if (sizeSplit) I18n.t("达到分片大小") else I18n.t("达到分片时长")) +
                        " p" + partIndex.get(),
                )
                recorder.stop()
                break
            }
        }
        } finally {
            bytesJob.cancel()
        }
    }

    LaunchedEffect(recordState) {
        when (val rs = recordState) {
            is RecordState.Finished -> {
                val s = latestSettings
                if (s.loopGb > 0) {
                    val t = FileHelper.videoTarget(context, s.videoStoragePath, null)
                    FileHelper.pruneToLimit(context, t, s.loopGb.toLong() * 1024L * 1024L * 1024L)
                }
                if (s.smbEnabled && s.smbPath.isNotBlank() && rs.uri != null) {
                    SmbUploader.enqueue(
                        context,
                        SmbUploader.Config(s.smbPath, s.smbUser, s.smbPassword, s.smbDomain),
                        rs.uri,
                        lastNameRef.get().ifBlank { "rec_" + System.currentTimeMillis() + ".mp4" },
                        if (s.folderPerStart) sessionStampRef.get() else null,
                    ) { ok -> if (!ok) Log.w("SM_SMB", "upload failed: ${SmbUploader.lastError}") }
                }
                if (resumeVideoAfterFallback && recordSession) {
                    // 锁屏/后台切到隐式收音：保留录制会话，解锁后继续为新的视频分片
                    // 分片序号已在切到隐式收音时递增，避免快速解锁时覆盖上一段
                } else if (segmentRestart && recordSession) {
                    segmentRestart = false
                    partIndex.incrementAndGet()
                    partStartAt.set(System.currentTimeMillis())
                    startRecordingNow()
                } else {
                    segmentRestart = false
                    sessionStartAt.set(0L)
                    recordSession = false
                    detectOnlyPause = false
                    resumeVideoAfterFallback = false
                    Toast.makeText(
                        context,
                        cn.oarc.sleepymonitor.ui.i18n.stringsFor(appSettings.language).savedTo,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            is RecordState.Failed -> {
                if (recordSession) {
                    // 相机被占用/源中断：保留录制会话，解锁且前台时按 2 秒重试
                    if (!videoRetryActive) {
                        videoRetryActive = true
                        segmentRestart = false
                        RecordEventLogger.event(
                            "sys",
                            I18n.t("相机源被中断") + "：" + rs.message,
                        )
                        cn.oarc.sleepymonitor.utils.RuntimeStats.noteEvent(
                            "sys",
                            I18n.t("相机源被中断"),
                            0,
                        )
                        if (recordedParts > 0) {
                            RecordEventLogger.split(I18n.t("相机源被中断"), 0)
                            detectOnlyPause = true
                            partIndex.incrementAndGet()
                        }
                        cameraManager.setRestartPending(false)
                    }
                } else {
                    sessionStartAt.set(0L)
                    detectOnlyPause = false
                    resumeVideoAfterFallback = false
                    videoRetryActive = false
                    segmentRestart = false
                }
            }
            else -> {}
        }
    }


    var audioFallback by remember { mutableStateOf(false) }

    fun segmentToAudioFallback(reason: String) {
        val recordingNow = recorder.state.value is RecordState.Recording
        val active = recordSession || recordingNow ||
            cn.oarc.sleepymonitor.service.MonitorStateBus.monitoring.value ||
            AudioOnlyRecorder.isActive
        // 空闲时（未录制、未监测）不要启动隐式收音，否则回前台会被恢复成完整录像
        if (!active) return
        if (recordingNow) {
            RecordEventLogger.event("sys", I18n.t("切至隐式收音") + "($reason)")
            // 空档按 0fps 分片记入日志；恢复后由 startRecordingNow 补一条续录 SPLIT
            RecordEventLogger.split(reason, 0)
            detectOnlyPause = true
            resumeVideoAfterFallback = true
            segmentRestart = false
            partIndex.incrementAndGet()
            cameraManager.setRestartPending(false)
            recorder.stop()
        }
        if (!AudioOnlyRecorder.isActive && latestSettings.audioEnabled &&
            hasPermission(context, Manifest.permission.RECORD_AUDIO)
        ) {
            if (AudioOnlyRecorder.start(context, latestSettings.audioSampleRate)) {
                audioFallback = true
                RecordEventLogger.event("sys", I18n.t("隐式收音开始"))
            }
        }
    }

    fun endAudioFallbackAndResumeFull() {
        // 仅在前台恢复时续录；解锁但 App 仍在后台时保留隐式收音，等用户回到 App 再恢复
        val owner = context as? androidx.lifecycle.LifecycleOwner
        if (owner != null &&
            !owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        ) {
            return
        }
        val hadAudio = audioFallback || AudioOnlyRecorder.isActive
        if (!hadAudio && !resumeVideoAfterFallback) return
        if (AudioOnlyRecorder.isActive) {
            AudioOnlyRecorder.stopAndPublish(context, latestSettings.audioStoragePath)
            RecordEventLogger.event("sys", I18n.t("隐式收音结束"))
        }
        audioFallback = false
        val shouldResumeVideo = resumeVideoAfterFallback
        resumeVideoAfterFallback = false
        if (shouldResumeVideo && recordSession && latestSettings.cameraEnabled &&
            hasPermission(context, Manifest.permission.CAMERA) &&
            recorder.state.value !is RecordState.Recording
        ) {
            runCatching { startRecordingNow() }
                .onFailure { Log.w("SM_LOCK", "resume full failed", it) }
        }
    }

    DisposableEffect(Unit) {
        RecordingHooks.isActive = {
            recordSession ||
                recorder.state.value is RecordState.Recording ||
                cn.oarc.sleepymonitor.service.MonitorStateBus.monitoring.value ||
                AudioOnlyRecorder.isActive
        }
        RecordingHooks.stopAll = {
            recordSession = false
            detectOnlyPause = false
            resumeVideoAfterFallback = false
            videoRetryActive = false
            segmentRestart = false
            sessionStartAt.set(0L)
            recordSeconds = 0L
            if (recorder.state.value is RecordState.Recording) recorder.stop()
            cn.oarc.sleepymonitor.service.MonitorStateBus.stop()
            AudioOnlyRecorder.stopAndPublish(context, latestSettings.audioStoragePath)
            audioFallback = false
            overlayOn = false
            RecordEventLogger.end()
        }
        RecordingHooks.pauseForBackground = {
            segmentToAudioFallback(I18n.t("离开App"))
        }
        onDispose {
            RecordingHooks.isActive = null
            RecordingHooks.stopAll = null
            RecordingHooks.pauseForBackground = null
            RecordingHooks.leaveBehavior = null
        }
    }
    LaunchedEffect(appSettings.leaveBehavior) {
        RecordingHooks.leaveBehavior = appSettings.leaveBehavior
    }

    val permLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(permLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                val camNow = hasPermission(context, Manifest.permission.CAMERA)
                if (camNow != cameraGranted) cameraGranted = camNow
                missingCount = missingPermissions(context).size
                // 从后台返回：若状态卡在「录制中」但实际已停止，立即纠正
                cameraManager.reconcileRecordState()
                if (audioFallback || AudioOnlyRecorder.isActive || resumeVideoAfterFallback) {
                    endAudioFallbackAndResumeFull()
                }
            }
        }
        permLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { permLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(lockBehavior, appSettings.overlayMode) {
        var resumePending = false
        val filter = android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_SCREEN_OFF)
            addAction(android.content.Intent.ACTION_USER_PRESENT)
        }
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: android.content.Intent?) {
                val action = intent?.action ?: return
                val s = latestSettings
                Log.d("SM_LOCK", "action=$action lock=${s.lockBehavior} overlay=${s.overlayMode} leave=${s.leaveBehavior}")
                when (action) {
                    android.content.Intent.ACTION_SCREEN_OFF -> {
                        if (RecordEventLogger.isActive()) {
                            RecordEventLogger.event("sys", I18n.t("系统锁定"))
                        }
                        cn.oarc.sleepymonitor.utils.RuntimeStats.noteEvent("sys", I18n.t("系统锁定"), 0)
                        val recordingNow = recorder.state.value is RecordState.Recording
                        val monitoringNow = cn.oarc.sleepymonitor.service.MonitorStateBus.monitoring.value
                        if (s.overlayMode == "screen_off_exit" && overlayOn) {
                            overlayOn = false
                            (ctx as? Activity)?.finishAffinity()
                        }
                        when (s.lockBehavior) {
                            "save_exit" -> {
                                if (recordingNow) {
                                    notifyAlert("record_stop", I18n.t("录制结束"))
                                    RecordEventLogger.event("sys", I18n.t("锁屏保存"))
                                    recorder.stop()
                                }
                                AudioOnlyRecorder.stopAndPublish(context, latestSettings.audioStoragePath)
                                audioFallback = false
                                if (monitoringNow) {
                                    notifyAlert("monitor_end", I18n.t("监测结束"))
                                    MonitorStateBus.stop()
                                }
                                recordSession = false
                                detectOnlyPause = false
                                resumeVideoAfterFallback = false
                                sessionStartAt.set(0L)
                                recordSeconds = 0L
                                overlayOn = false
                                RecordEventLogger.end()
                                (ctx as? Activity)?.finishAffinity()
                            }
                            "stop_only" -> {
                                if (recordingNow) {
                                    notifyAlert("record_stop", I18n.t("录制结束"))
                                    RecordEventLogger.event("sys", I18n.t("锁屏保存"))
                                    recorder.stop()
                                }
                                AudioOnlyRecorder.stopAndPublish(context, latestSettings.audioStoragePath)
                                audioFallback = false
                                if (monitoringNow) {
                                    notifyAlert("monitor_end", I18n.t("监测结束"))
                                    MonitorStateBus.stop()
                                }
                                recordSession = false
                                detectOnlyPause = false
                                resumeVideoAfterFallback = false
                                sessionStartAt.set(0L)
                                recordSeconds = 0L
                                overlayOn = false
                                RecordEventLogger.end()
                            }
                            "keep" -> {
                                resumePending = recordSession || recordingNow || audioFallback ||
                                    resumeVideoAfterFallback
                                segmentToAudioFallback(I18n.t("锁屏保持"))
                            }
                            else -> {
                                resumePending = recordSession || recordingNow || audioFallback ||
                                    resumeVideoAfterFallback
                                segmentToAudioFallback(I18n.t("锁屏后台"))
                                (ctx as? Activity)?.moveTaskToBack(true)
                            }
                        }
                    }
                    android.content.Intent.ACTION_USER_PRESENT -> {
                        if (RecordEventLogger.isActive()) {
                            RecordEventLogger.event("sys", I18n.t("系统解锁"))
                        }
                        cn.oarc.sleepymonitor.utils.RuntimeStats.noteEvent("sys", I18n.t("系统解锁"), 0)
                        if (resumePending || audioFallback || resumeVideoAfterFallback) {
                            endAudioFallbackAndResumeFull()
                        }
                        resumePending = false
                    }
                }
            }
        }
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.onFailure { Log.w("SM_LOCK", "register failed", it) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val powerPrompt = appSettings.powerPrompt
    DisposableEffect(powerPrompt) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: android.content.Intent?) {
                if (intent?.action != android.content.Intent.ACTION_POWER_CONNECTED) return
                val s = latestSettings
                val startedNow = recorder.state.value is RecordState.Recording ||
                    cn.oarc.sleepymonitor.service.MonitorStateBus.monitoring.value
                when (s.powerPrompt) {
                    "app_start" -> Toast.makeText(
                        ctx, I18n.t("检测到接入电源，如无需监测请及时结束"),
                        Toast.LENGTH_SHORT,
                    ).show()
                    "start" -> if (startedNow) Toast.makeText(
                        ctx, I18n.t("监测进行中且已接入电源，可放心长时间运行"),
                        Toast.LENGTH_SHORT,
                    ).show()
                    else -> Unit
                }
            }
        }
        runCatching {
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                receiver,
                android.content.IntentFilter(android.content.Intent.ACTION_POWER_CONNECTED),
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.onFailure { Log.w("SM_POWER", "register failed", it) }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val disabledHardware = listOfNotNull(
        I18n.t("摄像头").takeIf { !appSettings.cameraEnabled },
        I18n.t("麦克风").takeIf { !appSettings.audioEnabled },
    ).joinToString("、")

    val onToggleRecord = {
        if (recordSession) {
            recordSession = false
            detectOnlyPause = false
            resumeVideoAfterFallback = false
            videoRetryActive = false
            segmentRestart = false
            sessionStartAt.set(0L)
            recordSeconds = 0L
            notifyAlert("record_stop", I18n.t("录制结束"))
            RecordEventLogger.event("sys", I18n.t("录制结束"))
            if (AudioOnlyRecorder.isActive) {
                AudioOnlyRecorder.stopAndPublish(context, latestSettings.audioStoragePath)
                audioFallback = false
                RecordEventLogger.event("sys", I18n.t("隐式收音结束"))
            }
            if (recorder.state.value is RecordState.Recording) recorder.stop()
            RecordEventLogger.end()
            if (monitoring) RecordEventLogger.start(context, cacheOnly = true)
        } else if (appSettings.cameraEnabled) {
            recordSession = true
            if (RecordEventLogger.isCacheOnly()) {
                RecordEventLogger.end()
                RecordEventLogger.start(context)
            } else if (!RecordEventLogger.isActive()) {
                RecordEventLogger.start(context)
            }
            RecordEventLogger.event("sys", I18n.t("录制开始"))
            notifyAlert("record_start", I18n.t("录制开始"))
            startRecordingNow()
        }
        Unit
    }
    val onStartBoth = {
        val hadSession = recordSession
        if (appSettings.cameraEnabled) {
            recordSession = true
            if (!hadSession && RecordEventLogger.isCacheOnly()) {
                RecordEventLogger.end()
                RecordEventLogger.start(context)
            } else if (!RecordEventLogger.isActive()) {
                RecordEventLogger.start(context)
            }
            RecordEventLogger.event("sys", I18n.t("录制开始"))
            notifyAlert("record_start", I18n.t("录制开始"))
            startRecordingNow()
        } else if (!RecordEventLogger.isActive()) {
            RecordEventLogger.start(context, cacheOnly = true)
        }
        MonitorStateBus.start()
        RecordEventLogger.event("sys", I18n.t("监测开始"))
        notifyAlert("monitor_start", I18n.t("监测开始"))
    }
    val onStopAll = {
        if (recordSession) notifyAlert("record_stop", I18n.t("录制结束"))
        if (monitoring) notifyAlert("monitor_end", I18n.t("监测结束"))
        recordSession = false
        detectOnlyPause = false
        resumeVideoAfterFallback = false
        videoRetryActive = false
        segmentRestart = false
        sessionStartAt.set(0L)
        recordSeconds = 0L
        RecordEventLogger.event("sys", I18n.t("录制结束"))
        RecordEventLogger.event("sys", I18n.t("监测结束"))
        MonitorStateBus.stop()
        overlayOn = false
        if (recorder.state.value is RecordState.Recording) recorder.stop()
        if (AudioOnlyRecorder.isActive) {
            AudioOnlyRecorder.stopAndPublish(context, latestSettings.audioStoragePath)
            audioFallback = false
        }
        RecordEventLogger.end()
    }
    val onToggleMonitor = {
        if (monitoring) {
            notifyAlert("monitor_end", I18n.t("监测结束"))
            RecordEventLogger.event("sys", I18n.t("监测结束"))
            MonitorStateBus.stop()
            if (!recordSession) RecordEventLogger.end()
        } else {
            if (!RecordEventLogger.isActive()) {
                RecordEventLogger.start(context, cacheOnly = !recordSession)
            }
            MonitorStateBus.start()
            RecordEventLogger.event("sys", I18n.t("监测开始"))
            notifyAlert("monitor_start", I18n.t("监测开始"))
        }
    }
    val onSetTorch = { mode: Int ->
        torchMotionExemptUntil.set(System.currentTimeMillis() + 1500L)
        torchMode = mode
        cameraManager.setTorch(mode == TORCH_ON)
        if (mode == TORCH_AUTO) {
            val sensor = (context.getSystemService(Context.SENSOR_SERVICE)
                as? android.hardware.SensorManager)
                ?.getDefaultSensor(android.hardware.Sensor.TYPE_LIGHT)
            Toast.makeText(
                context,
                if (sensor != null) {
                    I18n.t("自动闪光灯：环境较暗时自动开启")
                } else {
                    I18n.t("设备不支持光线传感器，无法使用自动闪光灯")
                },
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    val onSelectCamera = { id: String ->
        selectedCameraId = id
        cameraManager.bindCameraById(id, previewView, lifecycleOwner)
    }
    val onSetRearZoom = { ratio: Float ->
        rearZoom = ratio
        cameraManager.setZoomRatio(ratio)
    }
    val anyActive = recordSession || monitoring
    val overlayActive = overlayOn && anyActive && overlayEnabled
    var showOverlayConfirm by remember { mutableStateOf(false) }

    val wakeLockPolicy = appSettings.wakeLock
    val wakeLockWanted = when (wakeLockPolicy) {
        "always" -> true
        "recording" -> anyActive
        else -> false
    }
    DisposableEffect(wakeLockPolicy, wakeLockWanted) {
        if (!wakeLockWanted) {
            onDispose { }
        } else {
            val pm = context.getSystemService(android.os.PowerManager::class.java)
            val lock = pm?.newWakeLock(
                android.os.PowerManager.PARTIAL_WAKE_LOCK,
                "SleepyMonitor:${wakeLockPolicy}",
            )
            runCatching {
                lock?.setReferenceCounted(false)
                lock?.acquire()
            }
            onDispose {
                runCatching { if (lock?.isHeld == true) lock.release() }
            }
        }
    }

    LaunchedEffect(recordSession, monitoring) {
        if (!recordSession && !monitoring) {
            overlayOn = false
        }
    }

    val audioMonitor = remember { AudioMonitor() }
    val accelMonitor = remember { AccelMonitor() }
    val latestDetection by androidx.compose.runtime.rememberUpdatedState(appSettings)
    val latestFrontCamera by androidx.compose.runtime.rememberUpdatedState(isFrontCamera)
    var audioMonitorRef by remember { mutableStateOf<AudioMonitor?>(null) }
    var accelMonitorRef by remember { mutableStateOf<AccelMonitor?>(null) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val screen: AppScreen = when (currentRoute) {
        ROUTE_HISTORY -> AppScreen.History
        ROUTE_SETTINGS, ROUTE_SETTINGS_GROUP, ROUTE_SETTINGS_SUB, ROUTE_SETTINGS_HELP -> AppScreen.Settings
        ROUTE_AREA_EDITOR -> AppScreen.AreaEditor
        ROUTE_DEBUG -> AppScreen.Debug
        ROUTE_DETAIL -> AppScreen.Detail(navBackStackEntry?.arguments?.getLong("itemId") ?: 0L)
        else -> AppScreen.Preview
    }
    fun openScreen(target: AppScreen) {
        when (target) {
            AppScreen.Preview -> {
                if (currentRoute != ROUTE_PREVIEW) {
                    navController.popBackStack(ROUTE_PREVIEW, false)
                }
            }
            else -> navController.navigate(routeOf(target)) { launchSingleTop = true }
        }
    }
    fun openSettingsGroup(group: String) {
        if (currentRoute != ROUTE_SETTINGS) {
            navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
        }
        navController.navigate("settings/group/$group") { launchSingleTop = true }
    }
    val goBack: () -> Unit = {
        if (!navController.popBackStack()) {
            navController.navigate(ROUTE_PREVIEW) { launchSingleTop = true }
        }
    }
    // 「缺少 X 项权限」点击后进入设置-权限
    val openPermissionsSettings: () -> Unit = {
        openSettingsGroup("permissions")
    }
    val currentTorchMode by androidx.compose.runtime.rememberUpdatedState(torchMode)
    DisposableEffect(torchMode, isFrontCamera, screen) {
        val onCameraScreen = screen == AppScreen.Preview || screen == AppScreen.Debug
        if (!onCameraScreen || torchMode != TORCH_AUTO || isFrontCamera) {
            onDispose {
                if (currentTorchMode != TORCH_ON) cameraManager.setTorch(false)
            }
        } else {
            val sm = context.getSystemService(Context.SENSOR_SERVICE)
                as? android.hardware.SensorManager
            val sensor = sm?.getDefaultSensor(android.hardware.Sensor.TYPE_LIGHT)
            if (sm == null || sensor == null) {
                cameraManager.setTorch(false)
                onDispose { }
            } else {
                var lit = false
                val listener = object : android.hardware.SensorEventListener {
                    override fun onSensorChanged(event: android.hardware.SensorEvent) {
                        val lux = event.values.firstOrNull() ?: return
                        if (!lit && lux <= TORCH_LIGHT_ON_LUX) {
                            lit = true
                            torchMotionExemptUntil.set(System.currentTimeMillis() + 1500L)
                            cameraManager.setTorch(true)
                        } else if (lit && lux >= TORCH_LIGHT_OFF_LUX) {
                            lit = false
                            torchMotionExemptUntil.set(System.currentTimeMillis() + 1500L)
                            cameraManager.setTorch(false)
                        }
                    }

                    override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) {}
                }
                sm.registerListener(
                    listener,
                    sensor,
                    android.hardware.SensorManager.SENSOR_DELAY_NORMAL,
                )
                onDispose {
                    sm.unregisterListener(listener)
                    if (currentTorchMode != TORCH_ON) cameraManager.setTorch(false)
                }
            }
        }
    }
    val detectActive = recordSession || monitoring
    LaunchedEffect(detectActive, screen) {
        alertEngineRef[0]?.cancelFlash()
        val s = latestDetection
        val engine = AlertEngine(
            context,
            enabledTriggers = s.alertTriggers,
            enabledActions = s.alertActions,
            notificationContent = s.notificationContent,
            recordSoundToken = s.soundSelected,
            ringSoundToken = s.ringSelected,
            flashTimes = s.flashTimes,
            curlUrl = s.curlUrl,
            smsNumber = s.smsNumber,
            waitSeconds = s.alertWaitSeconds,
            cameraManager = cameraManager,
        )
        val mappingEngine = cn.oarc.sleepymonitor.rule.MappingRuleEngine(context, engine)
        mappingEngine.enabled = latestSettings.alarmMode == "map"
        fun fire(type: String, label: String, durMs: Long, extras: Map<String, Any?> = emptyMap(), alertAllowed: Boolean = true) {
            val mode = latestSettings.alarmMode
            // 映射卡自定义 IP 的 ping 事件只在映射模式下处理，避免切模式瞬间触发全局告警
            val cardPing = (type == "ping_lost" || type == "ping_online") &&
                extras["target"]?.toString()?.startsWith("card:") == true
            if (cardPing && mode != "map") return
            cn.oarc.sleepymonitor.utils.RuntimeStats.noteEvent(type, label, durMs)
            // 触发窗口独立于告警触发项：即使没有勾选该告警触发，帧率切换也应生效
            val holdMs = latestSettings.triggerHoldSeconds.coerceAtLeast(1) * 1000L
            triggerUntil.set(System.currentTimeMillis() + holdMs)
            applyTriggerFps()
            // 窗口结束后恢复「非触发时抽帧」
            appScope.launch {
                delay(holdMs + 150L)
                if (System.currentTimeMillis() >= triggerUntil.get()) {
                    applyTriggerFps()
                }
            }
            if (mode != "map" && type !in s.alertTriggers) return
            // 无论是否告警，检测到的事件一律记录（历史/事件列表 + Room + 日志）
            EventSink.report(type, label, durMs, extras)
            cn.oarc.sleepymonitor.utils.RuntimeStats.noteTrigger(
                type + " · " + label + " · " + System.currentTimeMillis(),
            )
            // 条件锁存：供映射卡「若」段求值
            when (type) {
                "audio" -> mappingEngine.notifyCondition(
                    "audio_level",
                    extras["peak"]?.toString()?.toFloatOrNull(),
                )
                "motion" -> mappingEngine.notifyCondition(
                    "motion_level",
                    extras["diff"]?.toString()?.toFloatOrNull(),
                )
                "human" -> mappingEngine.notifyCondition(
                    "human_points",
                    extras["points"]?.toString()?.toFloatOrNull(),
                )
                "accel" -> mappingEngine.notifyCondition(
                    "accel_level",
                    extras["level"]?.toString()?.toFloatOrNull(),
                )
            }
            if (!alertAllowed) return
            if (latestSettings.alarmMode == "map") {
                mappingEngine.enabled = true
                val cards = cn.oarc.sleepymonitor.data.MappingCard.decodeCached(latestSettings.mappingCards)
                mappingEngine.onEvent(type, label, cards, extras)
            } else {
                mappingEngine.enabled = false
                engine.onTrigger(type, label)
            }
        }
        alertEngineRef[0] = engine
        fireRef[0] = { type, label, durMs, extras -> fire(type, label, durMs, extras) }
        fun dispatchAlert(type: String, label: String) {
            when (latestSettings.alarmMode) {
                "map" -> {
                    mappingEngine.enabled = true
                    mappingEngine.onEvent(
                        type,
                        label,
                        cn.oarc.sleepymonitor.data.MappingCard.decodeCached(latestSettings.mappingCards),
                    )
                }
                "global" -> {
                    if (type in latestSettings.alertTriggers) {
                        mappingEngine.enabled = false
                        engine.onTrigger(type, label)
                    }
                }
            }
        }
        alertDispatchRef[0] = { type, label -> dispatchAlert(type, label) }
        if (detectActive) {
            val mapCards = if (latestSettings.alarmMode == "map") {
                cn.oarc.sleepymonitor.data.MappingCard.decodeCached(latestSettings.mappingCards)
                    .filter { it.enabled }
            } else {
                emptyList()
            }
            fun cardMin(type: String, key: String): Float? =
                mapCards.filter { type in it.triggerIds }
                    .mapNotNull { it.param("trigger", type, key).toFloatOrNull() }
                    .minOrNull()
            val effectiveMotion = minOf(
                s.motionSens.toFloat(),
                cardMin("motion", "amp") ?: Float.MAX_VALUE,
            )
            val effectiveHuman = minOf(
                s.humanSens,
                cardMin("human", "points")?.toInt() ?: s.humanSens,
            ).coerceAtLeast(1)
            val effectiveAudio = minOf(
                s.audioSens.toDouble(),
                cardMin("audio", "db")?.toDouble() ?: Double.MAX_VALUE,
            )
            val effectiveAccel = minOf(
                s.accelSens.toFloat(),
                cardMin("accel", "g") ?: Float.MAX_VALUE,
            )
            if (s.cameraEnabled && hasPermission(context, Manifest.permission.CAMERA)) {
                cameraManager.setFrameListener(
                    FrameAnalyzer(
                        motionThresholdPct = effectiveMotion,
                        cooldownMs = s.motionDurMs.toLong().coerceAtLeast(200L),
                        humanMinPoints = effectiveHuman,
                        frameSkipProvider = {
                            val st = latestDetection
                            val now = System.currentTimeMillis()
                            val inTrigger = now < triggerUntil.get()
                            val monitoringNow = cn.oarc.sleepymonitor.service.MonitorStateBus.monitoring.value
                            // 触发窗口优先用触发抽帧；监测开启时严格使用监测抽帧，0 = 不监测
                            val base = when {
                                inTrigger && st.frameSkipTrigger > 0 -> st.frameSkipTrigger
                                monitoringNow -> st.monitorFrameSkip
                                st.frameSkipNormal > 0 -> st.frameSkipNormal
                                st.monitorFrameSkip > 0 -> st.monitorFrameSkip
                                st.frameSkipTrigger > 0 -> st.frameSkipTrigger
                                else -> 1
                            }
                            // 高温自动降帧（分析侧）
                            if (base > 0 && thermalMonitor.highTemperature && thermalMonitor.reduceEnabled) {
                                base * 2
                            } else {
                                base
                            }
                        },
                        areaProvider = { latestDetection.monitorArea },
                        mirrorXProvider = { latestFrontCamera },
                        onMotion = { diff ->
                            if (System.currentTimeMillis() >= torchMotionExemptUntil.get() &&
                                !engine.isMotionSuppressed()
                            ) {
                                fire(
                                    "motion", I18n.t("画面变化"), 0, mapOf("diff" to diff),
                                    alertAllowed = cn.oarc.sleepymonitor.service.MonitorStateBus.monitoring.value,
                                )
                            }
                        },
                        onHuman = { points ->
                            if (System.currentTimeMillis() >= torchMotionExemptUntil.get()) {
                            fire(
                                "human", I18n.t("人形检测"), 0,
                                mapOf("points" to points),
                                alertAllowed = cn.oarc.sleepymonitor.service.MonitorStateBus.monitoring.value,
                            )
                            }
                        },
                    ),
                )
            }
            if (s.audioEnabled && hasPermission(context, Manifest.permission.RECORD_AUDIO)) {
                audioMonitorRef = AudioMonitor(
                    thresholdDb = effectiveAudio,
                    cooldownMs = s.audioDurMs.coerceAtLeast(1).toLong(),
                    onExceed = { level -> fire("audio", I18n.t("音量超阈"), s.audioDurMs.toLong(), mapOf("peak" to level)) },
                ).also { it.start(context, s.audioSampleRate) }
            }
            accelMonitorRef = AccelMonitor(
                threshold = effectiveAccel,
                cooldownMs = s.accelDurMs.coerceAtLeast(1).toLong(),
                onExceed = { level -> fire("accel", I18n.t("设备移动"), s.accelDurMs.toLong(), mapOf("level" to level)) },
            ).also { it.start(context) }
        } else {
            alertEngineRef[0]?.cancelFlash()
            alertEngineRef[0] = null
            // 未在录制/监测：调试页仍需要一个分析流来统计 FPS
            if (screen == AppScreen.Debug && hasPermission(context, Manifest.permission.CAMERA)) {
                cameraManager.setFrameListener(
                    object : androidx.camera.core.ImageAnalysis.Analyzer {
                        override fun analyze(proxy: androidx.camera.core.ImageProxy) {
                            cn.oarc.sleepymonitor.utils.RuntimeStats.onAnalyzedFrame()
                            proxy.close()
                        }
                    },
                )
            } else {
                cameraManager.setFrameListener(null)
            }
            audioMonitorRef?.stop()
            accelMonitorRef?.stop()
            audioMonitorRef = null
            accelMonitorRef = null
        }
    }

    val onToggleOverlay = {
        if (overlayOn || !overlayEnabled) {
            overlayOn = false
        } else {
            showOverlayConfirm = true
        }
        Unit
    }

    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

    val darkTheme = when (appSettings.darkMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }

    val activity = context as? Activity
    // 屏幕方向不再跟随重力：仅由预览/调试页的旋转按钮切换
    var forcePortrait by rememberSaveable { mutableStateOf(false) }
    val onRotateToPortrait = {
        // 录制中禁止旋转
        if (!recordSession) forcePortrait = true
        Unit
    }
    val onRotateToLandscape = {
        if (!recordSession) forcePortrait = false
        Unit
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }
    val onRequestLocation = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            )
        )
        Unit
    }

    val navScope = androidx.compose.runtime.rememberCoroutineScope()
    var routeHydrated by remember { mutableStateOf(false) }
    LaunchedEffect(appSettings, currentRoute) {
        if (currentRoute == null) return@LaunchedEffect
        if (!routeHydrated) {
            routeHydrated = true
            val stored = appSettings.lastRoute
            if (stored.isNotEmpty() && lastNavRoute == "p" && currentRoute == ROUTE_PREVIEW) {
                lastNavRoute = stored
                when (val target = navRouteParse(stored)) {
                    AppScreen.Preview -> {}
                    AppScreen.Debug -> {
                        navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                        navController.navigate("settings/group/experimental") { launchSingleTop = true }
                        navController.navigate(ROUTE_DEBUG) { launchSingleTop = true }
                    }
                    is AppScreen.Detail -> {
                        navController.navigate(ROUTE_HISTORY) { launchSingleTop = true }
                        navController.navigate("detail/${target.itemId}") { launchSingleTop = true }
                    }
                    AppScreen.AreaEditor -> {
                        navController.navigate(ROUTE_SETTINGS) { launchSingleTop = true }
                        navController.navigate("settings/group/sampling") { launchSingleTop = true }
                        navController.navigate(ROUTE_AREA_EDITOR) { launchSingleTop = true }
                    }
                    else -> navController.navigate(routeOf(target)) { launchSingleTop = true }
                }
            }
        }
    }
    LaunchedEffect(screen, currentRoute) {
        if (currentRoute != null) {
            val r = navRouteOf(screen)
            lastNavRoute = r
            settingsRepo.setLastRoute(r)
        }
    }

    LaunchedEffect(appSettings.defaultCamera, cameraItems, recordSession, screen, cameraGranted) {
        // 只在预览/调试页生效，避免在设置页修改时重新占用相机
        if (screen != AppScreen.Preview && screen != AppScreen.Debug) return@LaunchedEffect
        if (recordSession || !cameraGranted || !appSettings.cameraEnabled) return@LaunchedEffect
        val items = cameraItems
        if (items.isEmpty()) return@LaunchedEffect
        val want = if (appSettings.defaultCamera == "front") CameraSelector.LENS_FACING_FRONT
        else CameraSelector.LENS_FACING_BACK
        val target = items.firstOrNull { it.lensFacing == want } ?: return@LaunchedEffect
        if (target.cameraId != selectedCameraId) {
            selectedCameraId = target.cameraId
            cameraManager.bindCameraById(target.cameraId, previewView, lifecycleOwner)
        }
    }

    val uiScope = androidx.compose.runtime.rememberCoroutineScope()
    val guardBiometric: (AppScreen, () -> Unit) -> Unit = { target, go ->
        val needsGate = appSettings.biometric == "sh" &&
            (target is AppScreen.Settings || target is AppScreen.History)
        if (!needsGate || !canUseBiometric(context)) {
            go()
        } else {
            uiScope.launch {
                val reqId = startBiometricPrompt(
                    context,
                    title = I18n.t("生物识别验证"),
                    subtitle = if (target is AppScreen.Settings) I18n.t("验证以打开设置") else I18n.t("验证以打开历史记录"),
                    negativeText = I18n.t("取消"),
                )
                if (awaitBiometric(reqId)) {
                    go()
                }
            }
        }
    }


    LaunchedEffect(screen, forcePortrait, isPortrait) {
        val act = context as? Activity
        if (act != null) {
            val cameraScreen = screen == AppScreen.Preview || screen == AppScreen.Debug
            act.requestedOrientation = when {
                // 预览/调试页方向固定，不随重力；只能由界面旋转按钮切换
                cameraScreen && forcePortrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                cameraScreen -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                // 设置、历史等页面跟随重力旋转
                else -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            }
        }
        val insets = WindowCompat.getInsetsController(act!!.window, act.window.decorView)
        val immersive = screen == AppScreen.Preview || screen == AppScreen.Debug
        if (immersive) {
            // 沉浸式：隐藏状态栏与导航栏，从边缘滑动可临时唤出
            insets.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insets.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            insets.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // 帧率范围设置变化时同步到相机（会触发一次重绑）
    LaunchedEffect(appSettings.fpsMin, appSettings.fpsMax) {
        cameraManager.setTargetFpsRange(appSettings.fpsMin, appSettings.fpsMax)
    }

    // 只有预览/调试页才占用相机；进入设置、历史等页面立即释放
    // isPortrait 作为 key：Activity 声明了 configChanges=orientation，旋转不会重建，
    // PreviewView 被换到新的布局树后必须重新绑定，否则画面停在最后一帧/黑屏
    LaunchedEffect(screen, cameraGranted, appSettings.cameraEnabled, isPortrait) {
        val cameraScreen = screen == AppScreen.Preview ||
            screen == AppScreen.Debug ||
            screen == AppScreen.AreaEditor
        if (!cameraScreen || !cameraGranted || !appSettings.cameraEnabled) {
            cameraManager.release()
            return@LaunchedEffect
        }
        val id = selectedCameraId
        if (id != null) {
            cameraManager.bindCameraById(id, previewView, lifecycleOwner)
        } else {
            cameraManager.bindPreview(previewView, lifecycleOwner)
        }
    }

    SleepyMonitorTheme(darkTheme = darkTheme) {
    LaunchedEffect(appSettings.language) {
        cn.oarc.sleepymonitor.ui.i18n.I18n.language = appSettings.language
    }
    LaunchedEffect(appSettings.eventLogEnabled) {
        RecordEventLogger.eventLogEnabled = appSettings.eventLogEnabled
    }
    CompositionLocalProvider(
        LocalMinimumInteractiveComponentSize provides 0.dp,
        cn.oarc.sleepymonitor.ui.i18n.LocalStrings provides
            cn.oarc.sleepymonitor.ui.i18n.stringsFor(appSettings.language),
    ) {
        /** 标准预览布局：预览页与调试页共用，保证元素宽度一致。 */
        /** panel = 预览页 RightPanel / 调试页 DebugInfoPanel */
        val previewLayout: @Composable (
            panel: @Composable (Modifier) -> Unit,
            debugMode: Boolean,
            onExitDebug: () -> Unit,
        ) -> Unit = { panel, debugMode, onExitDebug ->
            if (isPortrait) {
                Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // 黑底先铺满整窗，再让内容避让刘海，两侧因此是黑色而不是主题灰
                        .background(pvBg())
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .awayFromCutoutPadding(),
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val previewWidth = maxWidth - SIDE_COLUMN_WIDTH * 2
                        val sectionWidth = previewWidth + SIDE_COLUMN_WIDTH * 2
                        val rowHeight = minOf(maxHeight, previewWidth * 4f / 3f)
                        Row(
                            modifier = Modifier
                                .height(rowHeight)
                                .width(sectionWidth),
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(SIDE_COLUMN_WIDTH)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                FlashlightButton(torchMode = torchMode, onSetTorch = onSetTorch)
                                if (!started) {
                                    CameraSelectColumn(
                                        items = cameraItems,
                                        selectedId = selectedCameraId,
                                        onSelect = onSelectCamera,
                                        zoom = rearZoom,
                                        onZoom = onSetRearZoom,
                                    )
                                }
                                when {
                                    !started ->
                                        CircleIconButton(
                                            icon = Icons.Filled.Settings,
                                            onClick = { guardBiometric(AppScreen.Settings) { openScreen(AppScreen.Settings) } },
                                        )
                                    overlayEnabled ->
                                        CircleIconButton(
                                            icon = Icons.Filled.Smartphone,
                                            onClick = onToggleOverlay,
                                            active = overlayOn,
                                        )
                                }
                            }
                            PreviewArea(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                cameraGranted = cameraGranted,
                                cameraDisabled = !appSettings.cameraEnabled,
                                previewView = previewView,
                                onRequest = { permissionLauncher.launch(REQUIRED_PERMISSIONS) },
                                isPortrait = true,
                            )
                            Column(
                                modifier = Modifier
                                    .width(SIDE_COLUMN_WIDTH)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (debugMode) {
                                    // 调试态：右上角 debug 图标，下方 "×" 退出调试模式
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        CircleIconButton(
                                            icon = Icons.Filled.BugReport,
                                            onClick = onExitDebug,
                                            background = Color.DarkGray,
                                            foreground = Color(0xFF66BB6A),
                                        )
                                        CircleIconButton(
                                            icon = Icons.Filled.Close,
                                            onClick = onExitDebug,
                                            background = Color.DarkGray,
                                            foreground = Color.White,
                                        )
                                    }
                                } else if (recordSession) {
                                    CircleIconButton(
                                        icon = Icons.Filled.Videocam,
                                        onClick = {},
                                        background = Color.DarkGray,
                                        foreground = Color.White,
                                    )
                                } else if (monitoring) {
                                    CircleIconButton(
                                        icon = Icons.Filled.Sensors,
                                        onClick = {},
                                        background = Color.DarkGray,
                                        foreground = Color.White,
                                    )
                                } else {
                                    CircleIconButton(
                                        icon = Icons.Filled.History,
                                        onClick = { guardBiometric(AppScreen.History) { openScreen(AppScreen.History) } },
                                    )
                                }
                                if (!started) {
                                    CircleIconButton(
                                        icon = Icons.Filled.ScreenRotation,
                                        onClick = onRotateToLandscape,
                                    )
                                }
                            }
                        }
                    }
                    panel(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
                if (overlayActive) {
                    OverlayScrim(onTap = {
            if (appSettings.overlayMode == "tap_lock_exit") {
                runCatching {
                    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
                    dpm.lockNow()
                }
                overlayOn = false
                (context as? Activity)?.finishAffinity()
            } else {
                overlayOn = false
            }
        })
                }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        // 黑底先铺满整窗，再让内容避让刘海，两侧因此是黑色而不是主题灰
                        .background(pvBg())
                        .windowInsetsPadding(WindowInsets.displayCutout)
                        .awayFromCutoutPadding(),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        // 视频按 4:3 的实际可用宽度占位，剩余宽度全部给面板（避免左侧出现大片空白）
                        // 刘海安全区已由外层 insets 处理，这里不再重复扣边距
                        val avail = maxWidth
                        val chromeH = 44.dp + 51.dp
                        val naturalVideo = ((maxHeight - chromeH) * 4f / 3f).coerceAtLeast(0.dp)
                        val panelMin = PILL_UNIT * 3 + 16.dp
                        val videoW = minOf(
                            (avail - panelMin - 16.dp).coerceAtLeast(0.dp),
                            naturalVideo + 16.dp,
                        )
                        val panelW = (avail - videoW).coerceAtLeast(0.dp)
                        Row(modifier = Modifier.fillMaxSize()) {
                        PreviewAndControls(
                            modifier = Modifier
                                .width(videoW)
                                .fillMaxHeight(),
                            cameraGranted = cameraGranted,
                            cameraDisabled = !appSettings.cameraEnabled,
                            previewView = previewView,
                            overlayOn = overlayActive,
                            overlayEnabled = overlayEnabled,
                            onRequest = { permissionLauncher.launch(REQUIRED_PERMISSIONS) },
                            recording = recordSession,
                            torchMode = torchMode,
                            onSetTorch = onSetTorch,
                            cameraItems = cameraItems,
                            selectedCameraId = selectedCameraId,
                            onSelectCamera = onSelectCamera,
                            rearZoom = rearZoom,
                            onSetRearZoom = onSetRearZoom,
                            started = started,
                            onToggleOverlay = onToggleOverlay,
                            onRotateToPortrait = onRotateToPortrait,
                            onOpenHistory = { guardBiometric(AppScreen.History) { openScreen(AppScreen.History) } },
                            onOpenSettings = { guardBiometric(AppScreen.Settings) { openScreen(AppScreen.Settings) } },
                            // 调试态：左上角 debug 图标 + 右方关闭按钮
                            debugMode = debugMode,
                            onExitDebug = onExitDebug,
                        )
                        panel(
                            Modifier
                                .width(panelW)
                                .fillMaxHeight(),
                        )
                        }
                    }
                }
                if (overlayActive) {
                    OverlayScrim(onTap = {
            if (appSettings.overlayMode == "tap_lock_exit") {
                runCatching {
                    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
                    dpm.lockNow()
                }
                overlayOn = false
                (context as? Activity)?.finishAffinity()
            } else {
                overlayOn = false
            }
        })
                }
                }
                }
        }

        fun enterDebug() {
            navScope.launch {
                settingsRepo.setDebugStart(true)
                settingsRepo.setDiagEnabled(true)
            }
            // 调试页默认横屏
            forcePortrait = false
            navController.navigate(ROUTE_DEBUG) { launchSingleTop = true }
        }

        NavHost(
            navController = navController,
            startDestination = ROUTE_PREVIEW,
            modifier = Modifier.fillMaxSize(),
            enterTransition = {
                slideInHorizontally(tween(280)) { it } + fadeIn(tween(280))
            },
            exitTransition = {
                slideOutHorizontally(tween(280)) { -it / 3 } + fadeOut(tween(280))
            },
            popEnterTransition = {
                slideInHorizontally(tween(280)) { -it } + fadeIn(tween(280))
            },
            popExitTransition = {
                slideOutHorizontally(tween(280)) { it / 3 } + fadeOut(tween(280))
            },
            predictivePopEnterTransition = {
                slideInHorizontally(tween(280)) { -it } + fadeIn(tween(280))
            },
            predictivePopExitTransition = {
                slideOutHorizontally(tween(280)) { it / 3 } + fadeOut(tween(280))
            },
        ) {
            composable(ROUTE_PREVIEW) {
                CompositionLocalProvider(LocalScreenTorch provides screenTorch) {
                    previewLayout(
                        { m ->
                            RightPanel(
                                modifier = m,
                                recording = recordSession,
                                monitoring = monitoring,
                                recordSeconds = recordSeconds,
                                missingCount = missingCount,
                                topPadding = 0.dp,
                                disabledHardware = disabledHardware,
                                notifyMissing = appSettings.notifyMissingPerm,
                                recordState = recordState,
                                onToggleRecord = onToggleRecord,
                                onStartBoth = onStartBoth,
                                onToggleMonitor = onToggleMonitor,
                                onStopAll = onStopAll,
                                onRequestLocation = onRequestLocation,
                                onOpenPermissions = openPermissionsSettings,
                            )
                        },
                        false,
                        {},
                    )
                }
            }
            composable(ROUTE_HISTORY) {
                HistoryScreen(
                    onBack = goBack,
                    onOpenDetail = { s2 ->
                        navController.navigate("detail/$s2") { launchSingleTop = true }
                    },
                )
            }
            composable(ROUTE_SETTINGS) {
                SettingsScreen(
                    onBack = goBack,
                    onOpenGroup = { group ->
                        navController.navigate("settings/group/$group") { launchSingleTop = true }
                    },
                    onOpenHelp = {
                        navController.navigate(ROUTE_SETTINGS_HELP) { launchSingleTop = true }
                    },
                )
            }
            composable(
                ROUTE_SETTINGS_GROUP,
                arguments = listOf(navArgument("groupId") { type = NavType.StringType }),
            ) { entry ->
                SettingsGroupScreen(
                    groupId = entry.arguments?.getString("groupId") ?: "general",
                    onBack = goBack,
                    onOpenSub = { sub ->
                        navController.navigate("settings/sub/$sub") { launchSingleTop = true }
                    },
                    onEnterDebug = { enterDebug() },
                    onOpenHelp = {
                        navController.navigate(ROUTE_SETTINGS_HELP) { launchSingleTop = true }
                    },
                    onEditMonitorArea = {
                        navController.navigate(ROUTE_AREA_EDITOR) { launchSingleTop = true }
                    },
                )
            }
            composable(
                ROUTE_SETTINGS_SUB,
                arguments = listOf(navArgument("subId") { type = NavType.StringType }),
            ) { entry ->
                SettingsSubScreen(
                    subId = entry.arguments?.getString("subId") ?: "storage",
                    onBack = goBack,
                )
            }
            composable(ROUTE_SETTINGS_HELP) {
                cn.oarc.sleepymonitor.ui.help.HelpScreen(onBack = goBack)
            }
            composable(ROUTE_AREA_EDITOR) {
                MonitorAreaPage(
                    previewView = previewView,
                    cameraGranted = cameraGranted,
                    cameraDisabled = !appSettings.cameraEnabled,
                    isPortrait = isPortrait,
                    initialArea = appSettings.monitorArea,
                    onRequestPermissions = { permissionLauncher.launch(REQUIRED_PERMISSIONS) },
                    onBack = goBack,
                    onConfirm = { area ->
                        appScope.launch { settingsRepo.setMonitorArea(area) }
                        goBack()
                    },
                )
            }
            composable(ROUTE_DEBUG) {
                DisposableEffect(Unit) {
                    onDispose {
                        navScope.launch {
                            settingsRepo.setDebugStart(false)
                            settingsRepo.setDiagEnabled(false)
                        }
                    }
                }
                CompositionLocalProvider(LocalScreenTorch provides screenTorch) {
                    previewLayout(
                        { m ->
                            // 调试页直接复用标准预览的 RightPanel，控制区尺寸/位置完全一致，
                            // 仅在控制区下方追加调试指标
                            RightPanel(
                                modifier = m,
                                recording = recordSession,
                                monitoring = monitoring,
                                recordSeconds = recordSeconds,
                                missingCount = missingCount,
                                topPadding = 0.dp,
                                disabledHardware = disabledHardware,
                                notifyMissing = appSettings.notifyMissingPerm,
                                recordState = recordState,
                                onRequestLocation = onRequestLocation,
                                onOpenPermissions = openPermissionsSettings,
                                previewFpsFallback = cameraManager.currentPreviewFps,
                                onToggleRecord = onToggleRecord,
                                onStartBoth = onStartBoth,
                                onToggleMonitor = onToggleMonitor,
                                // 结束后保持调试模式，不跳转页面
                                onStopAll = onStopAll,
                                debugMode = true,
                            )
                        },
                        true,
                        { goBack() },
                    )
                }
            }
            composable(
                ROUTE_DETAIL,
                arguments = listOf(navArgument("itemId") { type = NavType.LongType }),
            ) { entry ->
                HistoryDetailScreen(
                    itemId = entry.arguments?.getLong("itemId") ?: 0L,
                    onBack = goBack,
                )
            }
        }
        if (showOverlayConfirm) {
            AlertDialog(
                onDismissRequest = { showOverlayConfirm = false },
                text = {
                    Column {
                        Text(
                            text = I18n.t("请知悉：开启后摄像头画面将被完全遮蔽"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            lineHeight = 20.sp,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = I18n.t("开启黑屏后，轻触屏幕以退出黑屏"),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = I18n.t("在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。"),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        showOverlayConfirm = false
                        overlayOn = true
                        Toast.makeText(context, I18n.t("轻触以退出黑屏"), Toast.LENGTH_SHORT).show()
                    }) { Text(I18n.t("开启")) }
                },
                dismissButton = {
                    TextButton(onClick = { showOverlayConfirm = false }) { Text(I18n.t("取消")) }
                },
            )
        }
        }
    }
}

@Composable
internal fun PreviewAndControls(
    modifier: Modifier = Modifier,
    cameraGranted: Boolean,
    cameraDisabled: Boolean,
    previewView: PreviewView,
    overlayOn: Boolean,
    overlayEnabled: Boolean,
    onRequest: () -> Unit,
    recording: Boolean,
    torchMode: Int,
    onSetTorch: (Int) -> Unit,
    cameraItems: List<CameraItem>,
    selectedCameraId: String?,
    onSelectCamera: (String) -> Unit,
    rearZoom: Float,
    onSetRearZoom: (Float) -> Unit,
    started: Boolean,
    onToggleOverlay: () -> Unit,
    onRotateToPortrait: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    debugMode: Boolean = false,
    onExitDebug: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val chromeHeight = 44.dp + 51.dp
        val previewWidth = minOf(maxWidth, (maxHeight - chromeHeight) * 4f / 3f)
        val targetWidth = previewWidth + 16.dp
        Column(
            modifier = Modifier.width(targetWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(pvBg())
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (debugMode) {
                    // 调试态：左上角 debug 图标，其右方为 "×"（退出调试模式）
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircleIconButton(
                            icon = Icons.Filled.BugReport,
                            onClick = onExitDebug,
                            background = Color.DarkGray,
                            foreground = Color(0xFF66BB6A),
                        )
                        Spacer(Modifier.width(8.dp))
                        CircleIconButton(
                            icon = Icons.Filled.Close,
                            onClick = onExitDebug,
                            background = Color.DarkGray,
                            foreground = Color.White,
                        )
                    }
                } else if (recording) {
                    CircleIconButton(
                        icon = Icons.Filled.Videocam,
                        onClick = {},
                        background = Color.DarkGray,
                        foreground = Color.White,
                    )
                } else if (started) {
                    CircleIconButton(
                        icon = Icons.Filled.Sensors,
                        onClick = {},
                        background = Color.DarkGray,
                        foreground = Color.White,
                    )
                } else {
                    CircleIconButton(
                        icon = Icons.Filled.History,
                        onClick = onOpenHistory,
                    )
                }
                if (!started) {
                    CircleIconButton(
                        icon = Icons.Filled.ScreenRotation,
                        onClick = onRotateToPortrait,
                    )
                }
            }
            PreviewArea(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                cameraGranted = cameraGranted,
                cameraDisabled = cameraDisabled,
                previewView = previewView,
                onRequest = onRequest,
                isPortrait = false,
            )
            BottomControlsRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(51.dp),
                torchMode = torchMode,
                onSetTorch = onSetTorch,
                cameraItems = cameraItems,
                selectedCameraId = selectedCameraId,
                onSelectCamera = onSelectCamera,
                rearZoom = rearZoom,
                onSetRearZoom = onSetRearZoom,
                started = started,
                overlayOn = overlayOn,
                overlayEnabled = overlayEnabled,
                onToggleOverlay = onToggleOverlay,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
internal fun PreviewArea(
    modifier: Modifier = Modifier,
    cameraGranted: Boolean,
    cameraDisabled: Boolean,
    previewView: PreviewView,
    onRequest: () -> Unit,
    isPortrait: Boolean,
    overlay: (@Composable () -> Unit)? = null,
) {
    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        if (!cameraGranted) {
            PermissionRequest(onRequest = onRequest)
        } else if (cameraDisabled) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Filled.VideocamOff,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        LocalStrings.current.cameraDisabled,
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier.aspectRatio(if (isPortrait) 3f / 4f else 4f / 3f),
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { previewView },
                )
                overlay?.invoke()
            }
        }
    }
}

@Composable
private fun OverlayScrim(onTap: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onTap() },
    )
}

@Composable
private fun BottomControlsRow(
    modifier: Modifier = Modifier,
    torchMode: Int,
    onSetTorch: (Int) -> Unit,
    cameraItems: List<CameraItem>,
    selectedCameraId: String?,
    onSelectCamera: (String) -> Unit,
    rearZoom: Float,
    onSetRearZoom: (Float) -> Unit,
    started: Boolean,
    overlayOn: Boolean,
    overlayEnabled: Boolean,
    onToggleOverlay: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = modifier
            .background(pvBg())
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        FlashlightButton(torchMode = torchMode, onSetTorch = onSetTorch)
        if (!started) {
            CameraSelectRow(
                items = cameraItems,
                selectedId = selectedCameraId,
                onSelect = onSelectCamera,
                zoom = rearZoom,
                onZoom = onSetRearZoom,
            )
        } else {
            Spacer(Modifier.width(1.dp))
        }
        when {
            !started -> CircleIconButton(icon = Icons.Filled.Settings, onClick = onOpenSettings)
            overlayEnabled -> CircleIconButton(
                icon = Icons.Filled.Smartphone,
                onClick = onToggleOverlay,
                active = overlayOn,
            )
            else -> Box(Modifier.size(44.dp))
        }
    }
}

@Composable
private fun FlashlightButton(
    torchMode: Int,
    onSetTorch: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        CircleIconButton(
            icon = torchIcon(torchMode),
            onClick = { menuOpen = true },
        )
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(I18n.t("开"), color = if (torchMode == TORCH_ON) MaterialTheme.colorScheme.primary else Color.Unspecified) },
                onClick = { onSetTorch(TORCH_ON); menuOpen = false },
            )
            DropdownMenuItem(
                text = { Text(I18n.t("关"), color = if (torchMode == TORCH_OFF) MaterialTheme.colorScheme.primary else Color.Unspecified) },
                onClick = { onSetTorch(TORCH_OFF); menuOpen = false },
            )
            DropdownMenuItem(
                text = { Text(I18n.t("自动"), color = if (torchMode == TORCH_AUTO) MaterialTheme.colorScheme.primary else Color.Unspecified) },
                onClick = { onSetTorch(TORCH_AUTO); menuOpen = false },
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = CONTROL,
    iconSize: Dp = 20.dp,
    active: Boolean = false,
    background: Color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
    foreground: Color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun CameraSelectRow(
    items: List<CameraItem>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    zoom: Float,
    onZoom: (Float) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val primaryBackId = items.firstOrNull {
            it.lensFacing == CameraSelector.LENS_FACING_BACK
        }?.cameraId
        items.forEach { item ->
            if (item.cameraId == primaryBackId) {
                LensPresetsRow(
                    item = item,
                    selectedId = selectedId,
                    zoom = zoom,
                    onSelect = onSelect,
                    onZoom = onZoom,
                )
            } else {
                CameraButton(item = item, isUsed = item.cameraId == selectedId, onSelect = onSelect)
            }
        }
    }
}

@Composable
private fun CameraSelectColumn(
    items: List<CameraItem>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    zoom: Float,
    onZoom: (Float) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val primaryBackId = items.firstOrNull {
            it.lensFacing == CameraSelector.LENS_FACING_BACK
        }?.cameraId
        items.forEach { item ->
            if (item.cameraId == primaryBackId) {
                LensPresetsColumn(
                    item = item,
                    selectedId = selectedId,
                    zoom = zoom,
                    onSelect = onSelect,
                    onZoom = onZoom,
                )
            } else {
                CameraButton(item = item, isUsed = item.cameraId == selectedId, onSelect = onSelect)
            }
        }
    }
}

@Composable
private fun lensPresets(item: CameraItem): List<Float> {
    val min = item.minZoom.coerceAtLeast(0.1f)
    val max = item.maxZoom.coerceAtLeast(min)
    return buildList {
        if (min < 0.8f) add(min)
        add(1f)
        if (max >= 1.99f) add(2f)
        if (max >= 2.99f) add(3f)
    }.filter { it >= min - 0.01f && it <= max + 0.01f }
        .distinctBy { (it * 10).toInt() }
}

private fun zoomText(ratio: Float): String =
    if (ratio % 1f < 0.05f) "${ratio.toInt()}x"
    else String.format(Locale.US, "%.1fx", ratio)

/** 后摄多镜头：0.5x/1x/2x/3x 直接显示为圆，选中项高亮。 */
@Composable
private fun LensPresetsRow(
    item: CameraItem,
    selectedId: String?,
    zoom: Float,
    onSelect: (String) -> Unit,
    onZoom: (Float) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        lensPresets(item).forEach { ratio ->
            LensCircle(
                ratio = ratio,
                selected = item.cameraId == selectedId && kotlin.math.abs(ratio - zoom) < 0.05f,
                onClick = {
                    onZoom(ratio)
                    if (item.cameraId != selectedId) onSelect(item.cameraId)
                },
            )
        }
    }
}

@Composable
private fun LensPresetsColumn(
    item: CameraItem,
    selectedId: String?,
    zoom: Float,
    onSelect: (String) -> Unit,
    onZoom: (Float) -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        lensPresets(item).forEach { ratio ->
            LensCircle(
                ratio = ratio,
                selected = item.cameraId == selectedId && kotlin.math.abs(ratio - zoom) < 0.05f,
                onClick = {
                    onZoom(ratio)
                    if (item.cameraId != selectedId) onSelect(item.cameraId)
                },
            )
        }
    }
}

@Composable
private fun LensCircle(
    ratio: Float,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val background = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val foreground = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier = Modifier
            .size(CONTROL)
            .clip(CircleShape)
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(zoomText(ratio), color = foreground, fontSize = 11.sp)
    }
}

@Composable
private fun CameraButton(
    item: CameraItem,
    isUsed: Boolean,
    onSelect: (String) -> Unit,
) {
    val background = if (isUsed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val foreground = if (isUsed) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    IconButton(
        onClick = { onSelect(item.cameraId) },
        modifier = Modifier
            .size(CONTROL)
            .clip(CircleShape)
            .background(background),
    ) {
        if (item.zoomLabel == null) {
            Icon(
                imageVector = Icons.Filled.FlipCameraAndroid,
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(20.dp),
            )
        } else {
            Text(item.zoomLabel, color = foreground, fontSize = 12.sp)
        }
    }
}

private fun torchIcon(mode: Int): ImageVector = when (mode) {
    TORCH_ON -> Icons.Filled.FlashOn
    TORCH_AUTO -> Icons.Filled.FlashAuto
    else -> Icons.Filled.FlashOff
}

@Composable
private fun RightPanel(
    modifier: Modifier = Modifier,
    recording: Boolean,
    monitoring: Boolean,
    recordSeconds: Long,
    missingCount: Int,
    disabledHardware: String,
    notifyMissing: Boolean,
    topPadding: Dp,
    recordState: RecordState,
    onRequestLocation: () -> Unit,
    onOpenPermissions: () -> Unit,
    previewFpsFallback: Int = 30,
    onToggleRecord: () -> Unit,
    onStartBoth: () -> Unit,
    onToggleMonitor: () -> Unit,
    onStopAll: () -> Unit,
    // 调试模式：底部信息额外显示 FPS / 设备温度，且不再重复网络/蓝牙/电量
    debugMode: Boolean = false,
) {
    Column(
        modifier = modifier
            .background(if (LocalScreenTorch.current) Color(0xFFFFFFFF).copy(alpha = 0.85f) else Color.Black.copy(alpha = 0.5f))
            .padding(start = 8.dp, end = 8.dp, bottom = 8.dp, top = topPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(22.dp))
        TopStatus(debugMode = debugMode)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RecordingPill(
                    recording = recording,
                    monitoring = monitoring,
                    onToggleRecord = onToggleRecord,
                    onStartBoth = onStartBoth,
                    onToggleMonitor = onToggleMonitor,
                    onStopAll = onStopAll,
                )
                Spacer(Modifier.height(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when {
                            recording -> LocalStrings.current.recording
                            monitoring -> LocalStrings.current.monitoring
                            else -> LocalStrings.current.notRecording
                        },
                        color = Color.White,
                        fontSize = 16.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .background(
                                when {
                                    recording -> Color(0xFFE53935)
                                    monitoring -> Color(0xFFFF9800)
                                    else -> Color(0xFF757575)
                                },
                                shape = RoundedCornerShape(50),
                            )
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    val hint = when (val rs = recordState) {
                        is RecordState.Failed -> rs.message
                        else -> LocalStrings.current.lockHint
                    }
                    Text(
                        text = if (recording) formatDuration(recordSeconds) else hint,
                        color = when {
                            recording -> pvFg()
                            recordState is RecordState.Failed -> Color(0xFFEF5350)
                            else -> pvFg(0.6f)
                        },
                        fontSize = 16.sp,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        BottomStatus(
            missingCount = missingCount,
            started = recording || monitoring,
            disabledHardware = disabledHardware,
            notifyMissing = notifyMissing,
            requestPermissions = onRequestLocation,
            onOpenPermissions = onOpenPermissions,
            previewFpsFallback = previewFpsFallback,
            debugMode = debugMode,
        )
    }
}

@Composable
private fun TopStatus(debugMode: Boolean = false) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "--"
    }
    val versionCode = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
        }.getOrNull() ?: 0
    }
    val now = rememberNowMillis()
    val date = dateFormat.format(Date(now))
    val time = timeFormat.format(Date(now))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = I18n.t("预览版本") + "$versionName($versionCode)",
            color = pvFg(0.55f),
            fontSize = 12.sp,
            lineHeight = 14.sp,
        )
        Spacer(Modifier.height(3.dp))
        if (debugMode) {
            Text(
                text = date,
                color = pvFg(),
                fontSize = 17.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = time,
                color = pvFg(),
                fontSize = 17.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            DebugCurrentStatus(Modifier.padding(top = 4.dp))
        } else {
            // 日期与时间合成一个 Text：宽度不够时自然换行，而不是被挤成逐字折行
            Text(
                text = "$date $time",
                color = pvFg(),
                fontSize = 18.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DebugCurrentStatus(modifier: Modifier = Modifier) {
    var tick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            tick++
        }
    }
    tick.hashCode()
    val events = cn.oarc.sleepymonitor.utils.RuntimeStats.currentEvents()
    val port = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val columns = if (port) 3 else 2
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(top = 2.dp),
    ) {
        if (events.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                DebugStatusCapsule(
                    label = I18n.t("无事件"),
                    type = "",
                )
            }
        } else {
            androidx.compose.foundation.layout.FlowRow(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(
                    6.dp,
                    Alignment.CenterHorizontally,
                ),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                maxItemsInEachRow = columns,
            ) {
                events.forEach { e ->
                    DebugStatusCapsule(
                        label = e.label,
                        type = e.type,
                    )
                }
            }
        }
    }
}

@Composable
private fun DebugStatusCapsule(
    label: String,
    type: String,
    modifier: Modifier = Modifier,
) {
    val bg = debugEventColor(type)
    val fg = debugChipForeground(bg)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
    }
}

private fun debugEventColor(type: String): Color = when (type) {
    "motion" -> Color(0xFFFFB300)
    "human" -> Color(0xFF66BB6A)
    "audio" -> Color(0xFF29B6F6)
    "accel" -> Color(0xFFAB47BC)
    "gyro" -> Color(0xFF26A69A)
    else -> Color(0xFF9E9E9E)
}

private fun debugChipForeground(bg: Color): Color {
    val l = bg.luminance()
    val contrastBlack = (l + 0.05f) / 0.05f
    val contrastWhite = 1.05f / (l + 0.05f)
    return if (contrastBlack >= contrastWhite) Color.Black else Color.White
}

@Composable
private fun BottomStatus(
    missingCount: Int,
    started: Boolean,
    disabledHardware: String,
    notifyMissing: Boolean,
    requestPermissions: () -> Unit,
    onOpenPermissions: () -> Unit,
    previewFpsFallback: Int = 30,
    debugMode: Boolean = false,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (!started && ((notifyMissing && missingCount > 0) || disabledHardware.isNotEmpty())) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (notifyMissing && missingCount > 0) {
                    Text(
                        text = LocalStrings.current.missingPermFmt.format(missingCount),
                        color = Color(0xFFFFB74D),
                        fontSize = 16.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x33FF9800))
                            .clickable { onOpenPermissions() }
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                if (disabledHardware.isNotEmpty()) {
                    Text(
                        text = "$disabledHardware ${LocalStrings.current.disabledSuffix}",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 16.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .background(Color(0x339E9E9E), shape = RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        val statusContext = LocalContext.current
        val coordsText = rememberCoordinates(requestPermissions)
        val networkIcon = if (isNetworkWifi(statusContext)) Icons.Filled.Wifi else Icons.Filled.SignalCellularAlt
        val serviceOffText = I18n.t("系统定位服务未开启")
        val batteryLevel = rememberBatteryLevel()
        // FPS / 温度是普通变量，调试模式下每秒重绘一次才能刷新
        var debugTick by remember { androidx.compose.runtime.mutableIntStateOf(0) }
        LaunchedEffect(debugMode) {
            if (debugMode) {
                while (true) {
                    kotlinx.coroutines.delay(1000)
                    debugTick++
                }
            }
        }
        val thermal = androidx.compose.runtime.key(debugTick) {
            cn.oarc.sleepymonitor.utils.RuntimeStats.thermal
        }
        val measuredFps = androidx.compose.runtime.key(debugTick) {
            cn.oarc.sleepymonitor.utils.RuntimeStats.analysisFps
        }
        val fps = if (measuredFps > 0f) measuredFps else previewFpsFallback.toFloat()
        val tempText = if (thermal != null && thermal.lastCelsius > 0f) {
            String.format(java.util.Locale.US, "%.0f°C", thermal.lastCelsius)
        } else {
            "--"
        }
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = coordsText,
                color = if (coordsText == serviceOffText) pvFg(0.75f) else pvFg(0.6f),
                fontSize = 13.sp,
                lineHeight = 15.sp,
                modifier = Modifier.clickable {
                    if (coordsText == serviceOffText) {
                        runCatching {
                            statusContext.startActivity(
                                android.content.Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS),
                            )
                        }
                    }
                },
            )
            if (debugMode) {
                Text(
                    text = "FPS " + String.format(java.util.Locale.US, "%.0f", fps),
                    color = pvFg(0.7f),
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        Icons.Filled.DeviceThermostat,
                        contentDescription = I18n.t("设备温度"),
                        tint = pvFg(0.7f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(tempText, color = pvFg(0.7f), fontSize = 13.sp, lineHeight = 15.sp)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(networkIcon, contentDescription = null, tint = pvFg(0.7f), modifier = Modifier.size(18.dp))
                Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = pvFg(0.7f), modifier = Modifier.size(18.dp))
                Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = pvFg(0.7f), modifier = Modifier.size(18.dp))
                Text("$batteryLevel%", color = pvFg(0.7f), fontSize = 16.sp, lineHeight = 18.sp)
            }
        }
    }
}

@Composable
private fun RecordingPill(
    recording: Boolean,
    monitoring: Boolean,
    onToggleRecord: () -> Unit,
    onStartBoth: () -> Unit,
    onToggleMonitor: () -> Unit,
    onStopAll: () -> Unit,
) {
    val active = recording || monitoring
    val unit = PILL_UNIT
    val pillColor = MaterialTheme.colorScheme.surfaceVariant
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier
                .width(unit * 3)
                .height(unit)
                .background(pillColor, shape = RoundedCornerShape(unit / 2)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PillIconButton(
                icon = if (recording) Icons.Filled.VideocamOff else Icons.Filled.Videocam,
                onClick = onToggleRecord,
                background = pillColor,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconSize = 30.dp,
                modifier = Modifier.size(unit),
            )
            PillIconButton(
                icon = if (active) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                onClick = if (active) onStopAll else onStartBoth,
                background = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                iconSize = 34.dp,
                modifier = Modifier.size(unit),
            )
            PillIconButton(
                icon = if (monitoring) Icons.Filled.SensorsOff else Icons.Filled.Sensors,
                onClick = onToggleMonitor,
                background = pillColor,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                iconSize = 30.dp,
                modifier = Modifier.size(unit),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(modifier = Modifier.width(unit * 3)) {
            PillLabel(I18n.t("录制"), Modifier.weight(1f))
            PillLabel(if (active) I18n.t("终止") else I18n.t("开始"), Modifier.weight(1f))
            PillLabel(I18n.t("监测"), Modifier.weight(1f))
        }
    }
}

@Composable
private fun PillLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = Color.White.copy(alpha = 0.85f),
        fontSize = 10.sp,
        lineHeight = 12.sp,
        textAlign = TextAlign.Center,
        maxLines = 1,
    )
}

@Composable
private fun PillIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    background: Color,
    contentColor: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(background),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}

@Composable
private fun PermissionRequest(onRequest: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(I18n.t("需要摄像头权限"), color = Color.White, fontSize = 16.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRequest) { Text(I18n.t("授予权限"), fontSize = 16.sp) }
    }
}

@Composable
private fun rememberNowMillis(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    return now
}

@Composable
internal fun rememberBatteryLevel(): Int {
    val context = LocalContext.current
    return remember {
        val manager = context.getSystemService(BatteryManager::class.java)
        manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }
}

@Composable
internal fun rememberCoordinates(requestPermissions: () -> Unit): String {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var text by remember { mutableStateOf("--") }
    var granted by remember { mutableStateOf(hasAnyLocationPermission(context)) }
    var requestedOnce by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val fine = checkedPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                val coarse = checkedPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                granted = fine || coarse
                if (!granted && !requestedOnce) {
                    requestedOnce = true
                    locLog(context, "permission missing -> request")
                    requestPermissions()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(granted) {
        if (!granted) {
            locLog(context, "loc: not granted, skip")
            return@LaunchedEffect
        }
        val fine = checkedPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = checkedPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        locLog(context, "loc fetch begin: granted=$granted fine=$fine coarse=$coarse")
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            ?: run { locLog(context, "loc: no LocationManager"); return@LaunchedEffect }

        fun fmt(location: android.location.Location?): String? =
            location?.let {
                val ns = if (it.latitude >= 0) "N" else "S"
                val ew = if (it.longitude >= 0) "E" else "W"
                String.format(
                    Locale.getDefault(),
                    "%.4f %s, %.4f %s",
                    kotlin.math.abs(it.latitude),
                    ns,
                    kotlin.math.abs(it.longitude),
                    ew,
                )
            }

        val enabled = listOf(
            android.location.LocationManager.GPS_PROVIDER,
            android.location.LocationManager.NETWORK_PROVIDER,
        ).filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        Log.e(LOC_TAG, "loc begin enabled=$enabled")
        locLog(context, "loc begin granted=$granted enabled=$enabled")

        if (enabled.isEmpty()) {
            Log.e(LOC_TAG, "loc: NO provider enabled")
            locLog(context, "loc: NO provider enabled")
            text = I18n.t("系统定位服务未开启")
            return@LaunchedEffect
        }

        val lastKnown = enabled.mapNotNull { p ->
            runCatching { lm.getLastKnownLocation(p)?.let { p to it } }.getOrNull()
        }.maxByOrNull { it.second.time }
        lastKnown?.let { (p, l) ->
            fmt(l)?.let { s ->
                text = s
                Log.e(LOC_TAG, "loc lastKnown[$p]=$s")
                locLog(context, "loc lastKnown[$p]=$s")
            }
        }

        val executor = ContextCompat.getMainExecutor(context)
        val consumer = java.util.function.Consumer<android.location.Location> { l ->
            fmt(l)?.let { s ->
                text = s
                Log.e(LOC_TAG, "loc fix=$s")
                locLog(context, "loc fix=$s")
            }
        }
        enabled.forEach { p ->
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    lm.getCurrentLocation(p, null, executor, consumer)
                    Log.e(LOC_TAG, "loc getCurrentLocation requested on $p (R+)")
                    locLog(context, "loc getCurrentLocation requested on $p (R+)")
                } else {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(p, { l -> consumer.accept(l) }, null)
                    Log.e(LOC_TAG, "loc requestSingleUpdate requested on $p (<R)")
                    locLog(context, "loc requestSingleUpdate requested on $p (<R)")
                }
            }.onFailure { err ->
                Log.e(LOC_TAG, "loc request failed on $p", err)
                locLog(context, "loc request failed on $p", err)
            }
        }
    }

    // 坐标确定后同步到录制日志，供历史记录显示
    LaunchedEffect(text) {
        RecordEventLogger.updateLocation(text)
    }
    return text
}

private fun hasAnyLocationPermission(context: Context): Boolean =
    hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
        hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)

private fun checkedPermission(context: Context, permission: String): Boolean {
    val granted = hasPermission(context, permission)
    locLog(context, "perm ${permission.substringAfterLast('.')}: ${if (granted) "granted" else "denied"}")
    return granted
}

internal fun isNetworkWifi(context: Context): Boolean {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        ?: return false
    val caps = runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull()
        ?: return false
    return caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
}

private fun formatDuration(seconds: Long): String =
    String.format(Locale.getDefault(), "%02d:%02d:%02d", seconds / 3600, (seconds % 3600) / 60, seconds % 60)

internal fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

internal fun missingPermissions(context: Context): List<String> =
    REQUIRED_PERMISSIONS.filter { !hasPermission(context, it) }
