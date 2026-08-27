package cn.oarc.sleepymonitor.ui.settings

import android.Manifest
import android.content.Intent
import android.content.Context
import android.content.pm.PackageManager
import android.media.RingtoneManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocationSearching
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.ui.overlay.OverlayLauncher
import cn.oarc.sleepymonitor.utils.ClockFmt
import cn.oarc.sleepymonitor.utils.DiagLog
import cn.oarc.sleepymonitor.utils.EventSink
import cn.oarc.sleepymonitor.utils.GeoSnapshot
import cn.oarc.sleepymonitor.utils.PackagingSignals
import cn.oarc.sleepymonitor.utils.RecordEventLogger
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.ColumnScope
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
 import java.text.SimpleDateFormat
 import java.util.Date
 import java.util.Locale

private data class PermissionItem(
    val label: String,
    val desc: String,
    val icon: ImageVector,
    val permission: String,
)

private val PERMISSION_ITEMS = listOf(
    PermissionItem("摄像头", "访问相机，用于采集监控画面", Icons.Filled.Videocam, Manifest.permission.CAMERA),
    PermissionItem("麦克风录音", "访问麦克风，用于采集现场声音", Icons.Filled.Mic, Manifest.permission.RECORD_AUDIO),
    PermissionItem("视频媒体文件", "读取本应用保存的视频（历史记录/回放）", Icons.Filled.Movie, Manifest.permission.READ_MEDIA_VIDEO),
    PermissionItem("音频媒体文件", "读取本应用保存的音频记录", Icons.Filled.MusicNote, Manifest.permission.READ_MEDIA_AUDIO),
    PermissionItem("精确定位", "获取GPS精确位置，写入录像坐标", Icons.Filled.LocationOn, Manifest.permission.ACCESS_FINE_LOCATION),
    PermissionItem("粗略定位", "获取网络大致位置，用于坐标显示", Icons.Filled.LocationSearching, Manifest.permission.ACCESS_COARSE_LOCATION),
)

private val STORAGE_OPTIONS = listOf(
    "Movies/SleepyMonitor（默认）" to "Movies/SleepyMonitor",
    "Movies" to "Movies",
    "DCIM/SleepyMonitor" to "DCIM/SleepyMonitor",
    "Pictures/SleepyMonitor" to "Pictures/SleepyMonitor",
)

private val AUDIO_STORAGE_OPTIONS = listOf(
    "Recordings/SleepyMonitor（默认）" to "Recordings/SleepyMonitor",
    "Music/SleepyMonitor" to "Music/SleepyMonitor",
)

@Composable
fun SettingsScreen(onBack: () -> Unit, onEnterDebug: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val settings by repo.settings.collectAsState(initial = AppSettings())
    remember { EventSink.init(context.applicationContext); true }
    var query by remember { mutableStateOf("") }
    var openGroup by remember { mutableStateOf<String?>(null) }

    val filtered = SETTINGS_GROUPS.filter { g ->
        query.isBlank() || g.title.contains(query, ignoreCase = true) ||
            g.children.any { it.contains(query, ignoreCase = true) }
    }

    BackHandler(enabled = openGroup != null) { openGroup = null }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
    ) {
        AnimatedContent(
            targetState = openGroup,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally(tween(260)) { it } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(260)) { -it / 2 } + fadeOut(tween(260)))
                } else {
                    (slideInHorizontally(tween(260)) { -it } + fadeIn(tween(260))) togetherWith
                        (slideOutHorizontally(tween(260)) { it / 2 } + fadeOut(tween(260)))
                }
            },
            label = "settings-nav",
            modifier = Modifier.fillMaxSize(),
        ) { g ->
            if (g == null) {
                SettingsMainList(
                    query = query,
                    onQueryChange = { query = it },
                    filtered = filtered,
                    onOpenGroup = { openGroup = it },
                    onBack = onBack,
                )
            } else {
                val group = SETTINGS_GROUPS.first { it.title == g }
                SettingsDetailPage(
                    title = group.title,
                    onBack = { openGroup = null },
                    repo = repo,
                    scope = scope,
                    settings = settings,
                    onEnterDebug = onEnterDebug,
                )
            }
        }
    }
}

@Composable
private fun SettingsMainList(
    query: String,
    onQueryChange: (String) -> Unit,
    filtered: List<SettingsGroup>,
    onOpenGroup: (String) -> Unit,
    onBack: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
            Text("设置", color = MaterialTheme.colorScheme.onSurface, fontSize = 32.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = {}) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text("搜索", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), fontSize = 15.sp) },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    modifier = Modifier.padding(start = 10.dp),
                )
            },
            shape = RoundedCornerShape(50),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        Text(
            text = "*受Android限制，系统锁定期间相机不可用",
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filtered, key = { it.title }) { group ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { onOpenGroup(group.title) }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(group.color),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(group.icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(group.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailPage(
    title: String,
    onBack: () -> Unit,
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
    onEnterDebug: () -> Unit,
) {
    val context = LocalContext.current
    var openSub by remember { mutableStateOf<String?>(null) }
    val pluginsVisible = remember {
        runCatching { PackagingSignals.pluginManagementVisible(context) }.getOrDefault(false)
    }
    BackHandler(enabled = openSub != null) { openSub = null }
    AnimatedContent(
        targetState = openSub,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(260)) { it } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 2 } + fadeOut(tween(260)))
            } else {
                (slideInHorizontally(tween(260)) { -it } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260)) { it / 2 } + fadeOut(tween(260)))
            }
        },
        label = "settings-subnav",
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) { sub ->
        if (sub == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, modifier = Modifier.weight(1f))
                }
                when (title) {
                    "通用与界面设置" -> GeneralGroupPage(repo, scope, settings)
                    "采样设置" -> SamplingGroupPage(repo, scope, settings)
                    "监测设置" -> MonitorGroupPage(repo, scope, settings)
                    "录制设置" -> RecordGroupPage(repo, scope, settings, onOpenStorage = { openSub = "storage" })
                    "告警与触发设置" -> AlertsGroupPage(
                        repo = repo,
                        scope = scope,
                        settings = settings,
                        pluginsVisible = pluginsVisible,
                        onOpenPlugins = { openSub = "plugins" },
                    )
                    "系统权限设置" -> PermissionsGroupPage()
                    "关于" -> AboutGroupPage(showExportLog = settings.diagLogEnabled)
                    "实验性设置" -> ExperimentalGroupPage(repo, scope, settings, onEnterDebug)
                }
            }
        } else {
            when (sub) {
                "plugins" -> PluginManagerPage(repo, settings) { openSub = null }
                else -> StorageLocationPage(repo, settings) { openSub = null }
            }
        }
    }
}

@Composable
private fun GeneralGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
    var showLegalDialog by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = null) {
            DropdownSubRow(
                title = "语言",
                options = listOf(Opt("system", "跟随系统"), Opt("zh", "简体中文"), Opt("en", "English")),
                selectedValue = settings.language,
                onSelect = { v -> scope.launch { repo.setLanguage(v) } },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            ToggleGroupBlock(
                title = "深色模式",
                options = listOf(Opt("auto", "自动"), Opt("light", "总白"), Opt("dark", "总黑")),
                selectedValue = settings.darkMode,
                onSelect = { v -> scope.launch { repo.setDarkMode(v) } },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            SwitchSubRow(
                title = "监测时启用全屏黑色遮罩",
                checked = settings.blackOverlay,
                onCheckedChange = { v ->
                    if (v) {
                        showLegalDialog = true
                    } else {
                        scope.launch { repo.setBlackOverlay(false) }
                    }
                },
            )
            Text(
                text = "请知悉：开启后摄像头画面将被完全遮蔽。在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。",
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            DropdownSubRow(
                title = "生物识别",
                options = listOf(Opt("app", "打开App时"), Opt("sh", "打开设置或历史记录时"), Opt("never", "从不")),
                selectedValue = settings.biometric,
                onSelect = { v -> scope.launch { repo.setBiometric(v) } },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            ToggleGroupBlock(
                title = "接入电源提示",
                options = listOf(Opt("app_start", "启动App时"), Opt("start", "开始时"), Opt("never", "从不")),
                selectedValue = settings.powerPrompt,
                onSelect = { v -> scope.launch { repo.setPowerPrompt(v) } },
            )
        }
        if (settings.advancedEnabled) {
            Spacer(Modifier.height(10.dp))
            GroupSection(header = null) {
                ToggleGroupBlock(
                    title = "使用唤醒锁",
                    options = listOf(Opt("recording", "录制时"), Opt("always", "总是"), Opt("never", "从不")),
                    selectedValue = settings.wakeLock,
                    onSelect = { v -> scope.launch { repo.setWakeLock(v) } },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            DropdownSubRow(
                title = "系统锁定后App行为",
                options = listOf(Opt("save_exit", "保存并退出"), Opt("stop_only", "仅结束"), Opt("background", "进入后台"), Opt("keep", "保持")),
                selectedValue = settings.lockBehavior,
                onSelect = { v -> scope.launch { repo.setLockBehavior(v) } },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            SubRow("后台保活引导")
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            val onboardContext = LocalContext.current
            SubRow(
                title = "初次启动引导",
                summary = "重新运行首次启动向导",
                onClick = {
                    runCatching {
                        onboardContext.startActivity(
                            Intent(onboardContext, cn.oarc.sleepymonitor.ui.onboarding.OnboardingActivity::class.java),
                        )
                    }
                },
            )
        }
        Spacer(Modifier.height(24.dp))
    }
    if (showLegalDialog) {
        var acknowledged by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showLegalDialog = false },
            title = { Text("法律风险提示", fontWeight = FontWeight.Bold, fontSize = 22.sp) },
            text = {
                Column {
                    Text(
                        text = "您正在开启“全屏黑色遮罩”功能。开启后，他人将无法看到摄像头画面。",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        lineHeight = 23.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "请确认：",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                    )
                    listOf(
                        "您具有监控场所的合法权力",
                        "您的使用方式不侵犯他人隐私权",
                        "使用前已向相关方明确告知监控行为（如适用）",
                        "因不当使用产生的法律后果由您自行承担。",
                    ).forEach { line ->
                        Text(
                            text = line,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { acknowledged = !acknowledged },
                    ) {
                        Checkbox(checked = acknowledged, onCheckedChange = { acknowledged = it })
                        Text(
                            text = "我已知悉",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLegalDialog = false
                        scope.launch { repo.setBlackOverlay(true) }
                    },
                    enabled = acknowledged,
                ) { Text("启用") }
            },
            dismissButton = {
                TextButton(onClick = { showLegalDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun SamplingGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
    var fpsRange by remember(settings.fpsMin, settings.fpsMax) {
        mutableStateOf(settings.fpsMin.toFloat()..settings.fpsMax.toFloat())
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = "增加采样率会增大发热与耗电，效果可能更差",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        GroupSection(header = "画面采样设置") {
            SwitchSubRow("画面采样开关", settings.cameraEnabled) { v ->
                scope.launch { repo.setCameraEnabled(v) }
            }
            DropdownSubRow("默认摄像头", listOf(Opt("back", "后置"), Opt("front", "前置")), if (settings.cameraEnabled) "back" else "front") { _ -> }
            DropdownSubRow("分辨率", listOf(Opt("1080p", "1080p"), Opt("720p", "720p"), Opt("480p", "480p")), settings.resolution) { v ->
                scope.launch { repo.setResolution(v) }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("帧率范围", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                    Text(
                        "${fpsRange.start.roundToInt()} - ${fpsRange.endInclusive.roundToInt()} FPS",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                }
                RangeSlider(
                    value = fpsRange,
                    onValueChange = { fpsRange = it },
                    valueRange = 5f..60f,
                    onValueChangeFinished = {
                        scope.launch {
                            repo.setFpsRange(fpsRange.start.roundToInt(), fpsRange.endInclusive.roundToInt())
                        }
                    },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "音频采样设置") {
            SwitchSubRow("音频采样开关", settings.audioEnabled) { v ->
                scope.launch { repo.setAudioEnabled(v) }
            }
            DropdownSubRow("解析度", listOf(Opt("44100", "44.1KHz"), Opt("48000", "48KHz")), "${settings.audioSampleRate}") { v ->
                scope.launch { repo.setAudioSampleRate(v.toIntOrNull() ?: 44100) }
            }
            SubRow("麦克风测试")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MonitorGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
    var curl by remember { mutableStateOf("") }
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = "画面监测设置") {
            SubRow("监测画面范围")
            if (settings.advancedEnabled) {
                DropdownSubRow("分辨率", listOf(Opt("full", "全"), Opt("1080p", "1080p"), Opt("720p", "720p")), "full") { _ -> }
                InputRow("抽帧", "${settings.frameSkipNormal}", { v ->
                    scope.launch { repo.setFrameSkipNormal(v.toIntOrNull() ?: 6) }
                }, "每X个画面只取1个", numericOnly = true)
            }
            SubRow(
                title = "识别触发测试",
                summary = "模拟人形事件并拉起浮窗",
                showChevron = false,
                onClick = {
                    RecordEventLogger.event("human", "人形检测（测试）")
                    OverlayLauncher.launch(context)
                },
            )
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "音频监测设置") {
            SubRow(
                title = "分贝触发测试",
                summary = "模拟音量超阈事件",
                showChevron = false,
                onClick = {
                    RecordEventLogger.event("audio", "音量超阈（测试）", durMs = 1000L, extras = mapOf("peak" to 99.9))
                },
            )
            SubRow("识别触发测试")
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "其他监测设置") {
            if (settings.advancedEnabled) {
                InputRow("curl保活间隔(s)", curl, { curl = it }, "允许1位小数")
                SubRow("ping测试")
            }
            SubRow("陀螺仪与加速度计测试")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun RecordGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
    onOpenStorage: () -> Unit,
) {
    var namingPattern by remember { mutableStateOf(settings.namingPattern) }
    var segmentMinutes by remember { mutableIntStateOf(settings.segmentMinutes) }
    var maxMinutes by remember { mutableIntStateOf(settings.maxRecordMinutes) }
    var loopGb by remember { mutableStateOf("") }
    var saveResolution by remember { mutableStateOf("640*480") }

    val videoLabel = STORAGE_OPTIONS
        .firstOrNull { it.second == settings.videoStoragePath }?.first
        ?: STORAGE_OPTIONS.first().first.replace("（默认）", "")
    val audioLabel = if (settings.audioStoragePath.startsWith("content:")) "自定义"
        else AUDIO_STORAGE_OPTIONS.firstOrNull { it.second == settings.audioStoragePath }?.first?.replace("（默认）", "")
            ?: "Recordings"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = null) {
            DropdownSubRow(
                "录制开关",
                listOf(Opt("all", "全部"), Opt("video_only", "仅视频"), Opt("audio_only", "仅音频"), Opt("off", "关闭")),
                settings.recordMode,
            ) { v -> scope.launch { repo.setRecordMode(v) } }
            SwitchSubRow(
                title = "仅有事件时记录",
                checked = settings.eventOnlyLog,
                onCheckedChange = { v ->
                    scope.launch { repo.setEventOnlyLog(v) }
                },
                desc = "开启后：未触发任何事件则不生成事件日志文件",
            )
            SwitchSubRow(
                title = "隐藏相册",
                checked = settings.hideGallery,
                onCheckedChange = { v ->
                    scope.launch { repo.setHideGallery(v) }
                },
                desc = "在文件夹内添加.nomedia",
            )
            SwitchSubRow("按每次开始分文件夹保存", settings.folderPerStart) { v ->
                scope.launch { repo.setFolderPerStart(v) }
            }
            if (settings.advancedEnabled) {
                SubRow(title = "文件存储位置", summary = "视频 $videoLabel · 音频 $audioLabel", onClick = onOpenStorage)
                SwitchSubRow("声音视频分开保存", settings.separateAV) { v ->
                    scope.launch { repo.setSeparateAV(v) }
                }
            }
            DropdownSubRow(
                "保存分辨率",
                listOf(Opt("640*480", "640*480"), Opt("1280*960", "1280*960"), Opt("1920*1440", "1920*1440"), Opt("2560*1920", "2560*1920"), Opt("3840*2880", "3840*2880")),
                saveResolution,
            ) { v -> saveResolution = v }
            DropdownSubRow("时间水印", listOf(Opt("none", "不启用"), Opt("overlay", "叠加在画面"), Opt("outside_white", "白底黑字"), Opt("outside_black", "黑底白字")), settings.watermark) { v ->
                scope.launch { repo.setWatermark(v) }
            }
            if (settings.advancedEnabled) {
                SwitchSubRow(
                    title = "记录事件log",
                    checked = settings.eventLogEnabled,
                    onCheckedChange = { v ->
                        scope.launch { repo.setEventLogEnabled(v) }
                    },
                    desc = "关闭后，历史记录将无法显示新的录制",
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "存储与分片") {
            if (settings.advancedEnabled) {
                InputSubBlock("命名格式", namingPattern, { namingPattern = it }, "yyyyMMdd_HHmm")
                Text(
                    text = "支持占位符：yyyy(年) MM(月) dd(日) HH(时) mm(分) ss(秒)，可自由组合，例如 yyyyMMdd_HHmm",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                )
            }
            InputRow("每X分钟分片", "$segmentMinutes", { v ->
                segmentMinutes = v.toIntOrNull() ?: 0
                scope.launch { repo.setSegmentMinutes(segmentMinutes) }
            }, "0表示不分片", numericOnly = true)
            InputRow("最长录制时间(分钟)", "$maxMinutes", { v ->
                maxMinutes = v.toIntOrNull() ?: 0
                scope.launch { repo.setMaxRecordMinutes(maxMinutes) }
            }, "整数，单位分钟", numericOnly = true)
            InputRow("循环录制覆盖设置(GB)", loopGb, { loopGb = it }, "按占用空间大小", numericOnly = true)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StorageLocationPage(
    repo: SettingsRepository,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            scope.launch { repo.setVideoStoragePath(uri.toString()) }
        }
    }
    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
                )
            }
            scope.launch { repo.setAudioStoragePath(uri.toString()) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
            Text("文件存储位置", color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, modifier = Modifier.weight(1f))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                "视频存储",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 32.dp, bottom = 6.dp),
            )
            GroupSection(header = null) {
                StorageOptionsList(
                    currentPath = settings.videoStoragePath,
                    options = STORAGE_OPTIONS,
                    onSelect = { v -> scope.launch { repo.setVideoStoragePath(v) } },
                )
                NewDirectoryButton(onClick = { videoPicker.launch(null) })
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "音频存储",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 32.dp, bottom = 6.dp),
            )
            GroupSection(header = null) {
                StorageOptionsList(
                    currentPath = settings.audioStoragePath,
                    options = AUDIO_STORAGE_OPTIONS,
                    onSelect = { v -> scope.launch { repo.setAudioStoragePath(v) } },
                )
                NewDirectoryButton(onClick = { audioPicker.launch(null) })
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StorageOptionsList(
    currentPath: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    val isCustom = currentPath.startsWith("content:")
    val effectiveValue = if (isCustom) "" else currentPath.ifEmpty { options.first().second }
    options.forEach { (label, value) ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onSelect(value) }
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = !isCustom && value == effectiveValue,
                onClick = { onSelect(value) },
            )
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
        }
    }
    if (isCustom) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = true, onClick = {})
            Column(modifier = Modifier.weight(1f)) {
                Text("自定义目录", color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
                Text(
                    runCatching {
                        android.net.Uri.parse(currentPath).lastPathSegment ?: currentPath
                    }.getOrDefault(currentPath),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun NewDirectoryButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.primary)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Create,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text("自定义位置", color = Color.White, fontSize = 16.sp)
        }
    }
}

@Composable
private fun AlertsGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
    pluginsVisible: Boolean,
    onOpenPlugins: () -> Unit,
) {
    val context = LocalContext.current
    var thresholdEditing by remember { mutableStateOf<String?>(null) }
    var editingNotif by remember { mutableStateOf(false) }
    var flashEditing by remember { mutableStateOf(false) }
    var recOpen by remember { mutableStateOf(false) }
    var ringOpen by remember { mutableStateOf(false) }

    val sysPresets = remember(context) {
        runCatching {
            val items = mutableListOf<Pair<String, String>>()
            listOf(
                "闹铃" to RingtoneManager.TYPE_ALARM,
                "提示音" to RingtoneManager.TYPE_NOTIFICATION,
            ).forEach { (groupLabel, type) ->
                val rm = RingtoneManager(context)
                rm.setType(type)
                rm.cursor.let { cursor ->
                    val titleIdx = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media.TITLE)
                    val idIdx = cursor.getColumnIndexOrThrow(android.provider.MediaStore.Audio.Media._ID)
                    while (cursor.moveToNext()) {
                        val title = cursor.getString(titleIdx) ?: continue
                        val id = cursor.getLong(idIdx)
                        val uri = android.content.ContentUris.withAppendedId(
                            android.provider.MediaStore.Audio.Media.INTERNAL_CONTENT_URI,
                            id,
                        )
                        items += "$groupLabel·$title" to "sys:$uri"
                    }
                }
            }
            items
        }.getOrDefault(emptyList())
    }
    val pickSound = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val dir = cn.oarc.sleepymonitor.utils.FileHelper.importAudioDir(context)
                    val displayName = queryAudioDisplayName(context, uri)
                        ?: "audio_" + SimpleDateFormat("HHmmss_SSS", Locale.US).format(Date())
                    val safeName = displayName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    val dest = java.io.File(dir, safeName)
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    } ?: return@runCatching null
                    dest.name
                }.getOrNull()
            }
            if (saved != null && saved !in settings.soundFiles) {
                repo.setSoundFiles(settings.soundFiles + saved)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        if (pluginsVisible) {
            GroupSection(header = null) {
                SubRow(title = "插件管理", summary = "检测组件与扩展", onClick = onOpenPlugins)
            }
            Spacer(Modifier.height(12.dp))
        }
        GroupSection(header = null) {
            ToggleGroupBlock(
                title = "触发与执行模式",
                options = listOf(Opt("off", "关闭"), Opt("global", "全局"), Opt("map", "映射")),
                selectedValue = settings.alarmMode,
                onSelect = { v -> scope.launch { repo.setAlarmMode(v) } },
            )
        }
        if (settings.alarmMode == "global") {
            Spacer(Modifier.height(16.dp))
            ColumnBlockHeader("当")
            AlertBlock {
                AlertCheckRow(
                    label = "画面变化",
                    checked = "motion" in settings.alertTriggers,
                    summary = "灵敏度 ${settings.motionSens}% · 持续 ${settings.motionDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "motion" else next -= "motion"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "motion" },
                )
                AlertCheckRow(
                    label = "人形检测",
                    checked = "human" in settings.alertTriggers,
                    summary = "关键点 ${settings.humanSens} · 持续 ${settings.humanDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "human" else next -= "human"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "human" },
                )
                AlertCheckRow(
                    label = "音量超阈",
                    checked = "audio" in settings.alertTriggers,
                    summary = "灵敏度 ${settings.audioSens}dB · 持续 ${settings.audioDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "audio" else next -= "audio"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "audio" },
                )
                AlertCheckRow(
                    label = "设备移动",
                    checked = "accel" in settings.alertTriggers,
                    summary = "灵敏度 ${settings.accelSens}m/s² · 持续 ${settings.accelDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "accel" else next -= "accel"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "accel" },
                )
                AlertCheckRow(
                    label = "监测开始",
                    checked = "monitor_start" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "monitor_start" else next -= "monitor_start"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
                AlertCheckRow(
                    label = "监测结束",
                    checked = "monitor_end" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "monitor_end" else next -= "monitor_end"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
                AlertCheckRow(
                    label = "录制开始",
                    checked = "record_start" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "record_start" else next -= "record_start"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
                AlertCheckRow(
                    label = "录制结束",
                    checked = "record_stop" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "record_stop" else next -= "record_stop"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
            }
            Spacer(Modifier.height(16.dp))
            ColumnBlockHeader("就")
            AlertBlock {
                AlertCheckRow(
                    label = "系统通知",
                    checked = "notification" in settings.alertActions,
                    summary = if (settings.notificationContent.isBlank())
                        "内容：默认（{label} 触发 @ {time}）"
                    else "内容：自定义（${settings.notificationContent.take(10)}…）",
                    onToggle = { on ->
                        val next = settings.alertActions.toMutableSet()
                        if (on) next += "notification" else next -= "notification"
                        scope.launch { repo.setAlertActions(next) }
                    },
                    onEdit = { editingNotif = true },
                )
                AlertCheckRow(
                    label = "闪光灯闪烁",
                    checked = "flashlight" in settings.alertActions,
                    summary = if (settings.flashTimes == 0) "闪烁次数：无限循环" else "闪烁次数：${settings.flashTimes} 次",
                    onToggle = { on ->
                        val next = settings.alertActions.toMutableSet()
                        if (on) next += "flashlight" else next -= "flashlight"
                        scope.launch { repo.setAlertActions(next) }
                    },
                    onEdit = { flashEditing = true },
                )
                var recOpen by remember { mutableStateOf(false) }
                Box {
                    AlertCheckRow(
                        label = "播放录音",
                        checked = "sound_record" in settings.alertActions,
                        summary = when {
                            "sound_record" !in settings.alertActions -> null
                            settings.soundSelected.isBlank() -> null
                            else -> "文件：${settings.soundSelected}"
                        },
                        onToggle = { on ->
                            val next = settings.alertActions.toMutableSet()
                            if (on) next += "sound_record" else next -= "sound_record"
                            scope.launch { repo.setAlertActions(next) }
                        },
                        onEdit = { recOpen = true },
                    )
                    RowActionPopup(recOpen, { recOpen = false }) {
                        MenuItemRow(
                            selected = settings.soundSelected.isBlank(),
                            title = "内置闹铃（默认）",
                            onClick = {
                                scope.launch { repo.setSoundSelected("") }
                                recOpen = false
                            },
                        )
                        for (name in settings.soundFiles.sorted()) {
                            MenuItemRow(
                                selected = settings.soundSelected == name,
                                title = name,
                                onDelete = {
                                    scope.launch {
                                        kotlin.runCatching {
                                            cn.oarc.sleepymonitor.utils.FileHelper.importAudioFile(context, name).delete()
                                        }
                                        repo.setSoundFiles(settings.soundFiles - name)
                                        if (settings.soundSelected == name) repo.setSoundSelected("")
                                    }
                                },
                                onClick = {
                                    scope.launch { repo.setSoundSelected(name) }
                                    recOpen = false
                                },
                            )
                        }
                        MenuItemRow(
                            selected = false,
                            title = "导入音频文件…",
                            onClick = {
                                recOpen = false
                                pickSound.launch(arrayOf("audio/*"))
                            },
                        )
                    }
                }
                var ringOpen by remember { mutableStateOf(false) }
                Box {
                    AlertCheckRow(
                        label = "播放铃声",
                        checked = "sound_ring" in settings.alertActions,
                        summary = if ("sound_ring" in settings.alertActions && settings.ringSelected.startsWith("sys:"))
                            "系统音频（已选）"
                        else null,
                        onToggle = { on ->
                            val next = settings.alertActions.toMutableSet()
                            if (on) next += "sound_ring" else next -= "sound_ring"
                            scope.launch { repo.setAlertActions(next) }
                        },
                        onEdit = { ringOpen = true },
                    )
                    RowActionPopup(ringOpen, { ringOpen = false }) {
                        MenuItemRow(
                            selected = settings.ringSelected.isBlank(),
                            title = "默认闹铃（系统）",
                            onClick = {
                                scope.launch { repo.setRingSelected("") }
                                ringOpen = false
                            },
                        )
                        sysPresets.forEach { (title, token) ->
                            MenuItemRow(
                                selected = settings.ringSelected == token,
                                title = title,
                                onClick = {
                                    scope.launch { repo.setRingSelected(token) }
                                    ringOpen = false
                                },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    if (editingNotif) {
        var text by remember { mutableStateOf(settings.notificationContent) }
        AlertDialog(
            onDismissRequest = { editingNotif = false },
            title = { Text("自定义通知", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "支持占位符：{label} 触发项名称、{time} 触发时间",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text("默认：{label} 触发 @ {time}") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repo.setNotificationContent(text.trim()) }
                    editingNotif = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { editingNotif = false }) { Text("取消") }
            },
        )
    }
    if (flashEditing) {
        var timesText by remember { mutableStateOf(settings.flashTimes.toString()) }
        AlertDialog(
            onDismissRequest = { flashEditing = false },
            title = { Text("闪光灯闪烁 · 阈值") },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("闪烁次数", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        OutlinedTextField(
                            value = timesText,
                            onValueChange = { timesText = it.filter(Char::isDigit) },
                            textStyle = LocalTextStyle.current.copy(textAlign = TextAlign.End),
                            singleLine = true,
                            modifier = Modifier.width(140.dp),
                        )
                    }
                    Text(
                        "0 = 无限循环（监测结束后自动停止）",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = timesText.toIntOrNull() ?: return@TextButton
                    scope.launch { repo.setFlashTimes(t) }
                    flashEditing = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { flashEditing = false }) { Text("取消") }
            },
        )
    }
    thresholdEditing?.let { type ->
        val curSens = when (type) {
            "motion" -> settings.motionSens
            "human" -> settings.humanSens
            "accel" -> settings.accelSens
            else -> settings.audioSens
        }
        val curDur = when (type) {
            "motion" -> settings.motionDurMs
            "human" -> settings.humanDurMs
            "accel" -> settings.accelDurMs
            else -> settings.audioDurMs
        }
        val label = when (type) {
            "motion" -> "画面变化"
            "human" -> "人形检测"
            "accel" -> "设备移动"
            else -> "音量超阈"
        }
        var sensText by remember(type) { mutableStateOf(curSens.toString()) }
        var durText by remember(type) { mutableStateOf(curDur.toString()) }
        AlertDialog(
            onDismissRequest = { thresholdEditing = null },
            title = { Text("$label · 阈值") },
            text = {
                Column {
                    val sensDesc = when (type) {
                        "audio" -> "dB，越大越难触发"
                        "human" -> "所需可见关键点数"
                        "accel" -> "m/s² 变化幅度"
                        else -> "% 画面变化像素占比"
                    }
                    InputRow("灵敏度", sensText, { sensText = it.filter(Char::isDigit) }, sensDesc, numericOnly = true)
                    Spacer(Modifier.height(14.dp))
                    InputRow("持续时间", durText, { durText = it.filter(Char::isDigit) }, "毫秒；0=瞬时事件", numericOnly = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val s = sensText.toIntOrNull() ?: return@TextButton
                    val d = durText.toIntOrNull() ?: 0
                    scope.launch {
                        when (type) {
                            "motion" -> repo.setMotionThreshold(s, d)
                            "human" -> repo.setHumanThreshold(s, d)
                            "accel" -> repo.setAccelThreshold(s, d)
                            else -> repo.setAudioThreshold(s, d)
                        }
                    }
                    thresholdEditing = null
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { thresholdEditing = null }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun PermissionsGroupPage() {
    val context = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(PERMISSION_ITEMS) { item ->
            val granted = ContextCompat.checkSelfPermission(context, item.permission) == PackageManager.PERMISSION_GRANTED
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    android.net.Uri.fromParts("package", context.packageName, null),
                                )
                            )
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.label, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
                    Text(item.desc, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, lineHeight = 15.sp)
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (granted) Color(0xFF43A047) else Color(0xFFE53935))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                ) {
                    Text(
                        if (granted) "已授权" else "未授权",
                        color = Color.White,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutGroupPage(showExportLog: Boolean) {
    val context = LocalContext.current
    val versionName = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "--"
    } catch (_: Exception) { "--" }
    val items = listOf(
        Triple("版本号", versionName, false),
        Triple("项目地址", "", false),
        Triple("反馈与建议", "", false),
        Triple("导出日志", "", false),
        Triple("帮助文档", "", false),
        Triple("开源项目使用声明", "", false),
        Triple("隐私政策/使用条款", "", false),
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        items.forEach { (title, summary, chevron) ->
            GroupSection(header = null) {
                SubRow(title, summary = summary.ifEmpty { null }, showChevron = chevron)
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ExperimentalGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
    onEnterDebug: () -> Unit,
) {
    var pendingToggle by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = null) {
            SwitchSubRow("高级设置", settings.advancedEnabled) { v ->
                scope.launch { repo.setAdvancedEnabled(v) }
            }
        }
        if (settings.advancedEnabled) {
            Spacer(Modifier.height(12.dp))
            GroupSection(header = null) {
                SwitchSubRow(
                    title = "兼容旧版事件日志",
                    checked = settings.legacyEventCompat,
                    desc = "解析旧版无时间戳 EVENT 行",
                ) { v ->
                    scope.launch { repo.setLegacyEventCompat(v) }
                }
            }
            Spacer(Modifier.height(12.dp))
            GroupSection(header = null) {
                SwitchSubRow(
                    title = "诊断日志",
                    checked = settings.diagLogEnabled,
                    onCheckedChange = { v ->
                        scope.launch { repo.setDiagLogEnabled(v) }
                    },
                    desc = "定位/告警决策写入 cache/diag/*.log；关闭后关于页隐藏导出日志",
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "rtmp推流") {
            SwitchSubRow("rtmp推流", settings.rtmpEnabled) { v ->
                scope.launch { repo.setRtmpEnabled(v) }
            }
            InputSubBlock("rtmp推流地址", settings.rtmpUrl, { v ->
                scope.launch { repo.setRtmpUrl(v) }
            }, "rtmp://...")
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "自动化相关") {
            SwitchSubRow("计时器系统I/O", settings.timersEnabled) { v ->
                if (v) pendingToggle = "timers"
                else scope.launch { repo.setTimersEnabled(false) }
            }
            SwitchSubRow("变量系统I/O", settings.variablesEnabled) { v ->
                if (v) pendingToggle = "variables"
                else scope.launch { repo.setVariablesEnabled(false) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = null) {
            Button(
                onClick = onEnterDebug,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Icon(
                    Icons.Filled.BugReport,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("以调试模式开始", fontSize = 16.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    if (pendingToggle != null) {
        AlertDialog(
            onDismissRequest = { pendingToggle = null },
            title = { Text("警告") },
            text = {
                Text("开启自动化相关功能可能带来隐私与安全风险，请确认已充分了解后果。确定要开启吗？")
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = pendingToggle
                    if (t == "timers") scope.launch { repo.setTimersEnabled(true) }
                    if (t == "variables") scope.launch { repo.setVariablesEnabled(true) }
                    pendingToggle = null
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { pendingToggle = null }) { Text("取消") }
            },
        )
    }
}
@Composable
private fun AlertCheckRow(
    label: String,
    checked: Boolean,
    summary: String? = null,
    onToggle: (Boolean) -> Unit,
    onEdit: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!checked) }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle(it) })
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            if (summary != null) {
                Text(summary, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, lineHeight = 14.sp)
            }
        }
        if (onEdit != null) {
            IconButton(onClick = onEdit) {
                Icon(
                    Icons.Filled.MoreHoriz,
                    contentDescription = "编辑阈值",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
@Composable
private fun ColumnBlockHeader(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
    )
}

@Composable
private fun AlertBlock(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        content()
    }
}

@Composable
private fun RowActionPopup(
    expanded: Boolean,
    onDismiss: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    if (!expanded) return
    androidx.compose.ui.window.Popup(
        alignment = Alignment.BottomEnd,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true),
        onDismissRequest = onDismiss,
    ) {
        androidx.compose.material3.Surface(
            shape = RoundedCornerShape(14.dp),
            tonalElevation = 3.dp,
            shadowElevation = 6.dp,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 230.dp, max = 300.dp)
                    .heightIn(max = 340.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun MenuItemRow(
    selected: Boolean,
    title: String,
    sub: String? = null,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (selected) "●" else "○",
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, maxLines = 1)
            if (sub != null) {
                Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun PluginManagerPage(
    repo: SettingsRepository,
    settings: AppSettings,
    onBack: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = "核心检测组件（随 APK 内置）") {
            listOf(
                "画面变化" to "motion",
                "人形检测" to "human",
                "音量超阈" to "audio",
                "设备移动" to "accel",
            ).forEach { (label, _) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    ) {
                        Text("内置", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "检测扩展（按需下发）") {
            Text(
                text = "暂无可下载的检测扩展",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier.padding(16.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
private fun queryAudioDisplayName(ctx: Context, uri: android.net.Uri): String? =
    runCatching {
        ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()