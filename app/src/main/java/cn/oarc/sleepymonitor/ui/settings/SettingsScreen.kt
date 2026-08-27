package cn.oarc.sleepymonitor.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import cn.oarc.sleepymonitor.utils.FileHelper
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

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

private val VIDEO_STORAGE_OPTIONS = listOf(
    "Movies/SleepyMonitor（默认）" to "Movies/SleepyMonitor",
    "DCIM/SleepyMonitor" to "DCIM/SleepyMonitor",
    "Pictures/SleepyMonitor" to "Pictures/SleepyMonitor",
    "App内部（files/record/video）" to FileHelper.APP_INTERNAL_VIDEO,
)

private val AUDIO_STORAGE_OPTIONS = listOf(
    "Recordings/SleepyMonitor（默认）" to "Recordings/SleepyMonitor",
    "Music/SleepyMonitor" to "Music/SleepyMonitor",
    "App内部（files/record/audio）" to FileHelper.APP_INTERNAL_AUDIO,
)

@Composable
private fun SamplingNotice(cameraOff: Boolean, audioOff: Boolean) {
    if (!cameraOff && !audioOff) return
    val msg = buildString {
        if (cameraOff && audioOff) append("画面与音频采样被关闭")
        else if (cameraOff) append("画面采样被关闭")
        else append("音频采样被关闭")
        append("，部分选项暂不可用")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            msg,
            color = MaterialTheme.colorScheme.onErrorContainer,
            fontSize = 12.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit, onEnterDebug: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val settings by repo.settings.collectAsState(initial = AppSettings())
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
    var openSub by remember { mutableStateOf<String?>(null) }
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
                    "告警与触发设置" -> AlertsGroupPage(repo, scope, settings)
                    "系统权限设置" -> PermissionsGroupPage()
                    "关于" -> AboutGroupPage()
                    "实验性设置" -> ExperimentalGroupPage(repo, scope, settings, onEnterDebug)
                }
            }
        } else {
            StorageLocationPage(repo, settings) { openSub = null }
        }
    }
}

@Composable
private fun GeneralGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
    var pendingLeave by remember { mutableStateOf<String?>(null) }
    var pendingOverlay by remember { mutableStateOf<String?>(null) }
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
            DropdownSubRow(
                title = "全屏黑色遮罩",
                options = listOf(
                    Opt("off", "关"),
                    Opt("tap_exit", "触摸屏幕时退出"),
                    Opt("tap_lock_exit", "触摸屏幕时锁定并退出"),
                    Opt("screen_off_exit", "锁定时退出"),
                ),
                selectedValue = settings.overlayMode,
                onSelect = { v ->
                    if (v == "off") {
                        scope.launch { repo.setOverlayMode(v) }
                    } else {
                        pendingOverlay = v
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
            DropdownSubRow(
                title = "离开App时行为",
                options = listOf(Opt("stop", "结束"), Opt("overlay", "继续录制并显示悬浮窗"), Opt("hidden", "隐式录制")),
                selectedValue = settings.leaveBehavior,
                onSelect = { v ->
                    if (v == "hidden") {
                        pendingLeave = "hidden"
                    } else {
                        scope.launch { repo.setLeaveBehavior(v) }
                    }
                },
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
    if (pendingOverlay != null) {
        AlertDialog(
            onDismissRequest = { pendingOverlay = null },
            title = { Text("法律风险提示", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
            text = {
                Text(
                    text = "您正在开启「全屏黑色遮罩」。开启后摄像头画面将被完全遮蔽。在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。确定启用吗？",
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = pendingOverlay
                    pendingOverlay = null
                    if (v != null) scope.launch { repo.setOverlayMode(v) }
                }) { Text("启用") }
            },
            dismissButton = {
                TextButton(onClick = { pendingOverlay = null }) { Text("取消") }
            },
        )
    }
    if (pendingLeave != null) {
        AlertDialog(
            onDismissRequest = { pendingLeave = null },
            title = { Text("警告", fontWeight = FontWeight.Bold, fontSize = 20.sp) },
            text = {
                Text(
                    text = "「隐式录制」将在离开App后无任何可见提示地继续录像与收音。在他人不知情的情况下进行录音录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。确定启用吗？",
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = pendingLeave
                    pendingLeave = null
                    if (v != null) scope.launch { repo.setLeaveBehavior(v) }
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { pendingLeave = null }) { Text("取消") }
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
            DropdownSubRow(
                "默认摄像头",
                listOf(Opt("back", "后置"), Opt("front", "前置")),
                if (settings.cameraEnabled) "back" else "front",
                enabled = settings.cameraEnabled,
            ) { _ -> }
            DropdownSubRow(
                "分辨率",
                listOf(Opt("1080p", "1080p"), Opt("720p", "720p"), Opt("480p", "480p")),
                settings.resolution,
                enabled = settings.cameraEnabled,
            ) { v ->
                scope.launch { repo.setResolution(v) }
            }
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                val fpsAlpha = if (settings.cameraEnabled) 1f else 0.38f
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("帧率范围", color = MaterialTheme.colorScheme.onSurface.copy(alpha = fpsAlpha), fontSize = 15.sp)
                    Text(
                        "${fpsRange.start.roundToInt()} - ${fpsRange.endInclusive.roundToInt()} FPS",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = fpsAlpha),
                        fontSize = 13.sp,
                    )
                }
                RangeSlider(
                    value = fpsRange,
                    onValueChange = { fpsRange = it },
                    valueRange = 5f..60f,
                    enabled = settings.cameraEnabled,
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
            DropdownSubRow(
                "解析度",
                listOf(Opt("44100", "44.1KHz"), Opt("48000", "48KHz")),
                "${settings.audioSampleRate}",
                enabled = settings.audioEnabled,
            ) { v ->
                scope.launch { repo.setAudioSampleRate(v.toIntOrNull() ?: 44100) }
            }
            SubRow("麦克风测试", enabled = settings.audioEnabled)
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
    val cameraOff = !settings.cameraEnabled
    val audioOff = !settings.audioEnabled
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SamplingNotice(cameraOff, audioOff)
        GroupSection(header = "画面监测设置", enabled = settings.cameraEnabled) {
            SubRow("监测画面范围", enabled = settings.cameraEnabled)
            if (settings.advancedEnabled) {
                DropdownSubRow(
                    "分辨率",
                    listOf(Opt("full", "全"), Opt("1080p", "1080p"), Opt("720p", "720p")),
                    "full",
                    enabled = settings.cameraEnabled,
                ) { _ -> }
                InputRow(
                    "抽帧", "${settings.frameSkipNormal}",
                    { v -> scope.launch { repo.setFrameSkipNormal(v.toIntOrNull() ?: 6) } },
                    "每X个画面只取1个",
                    numericOnly = true,
                    enabled = settings.cameraEnabled,
                )
            }
            SubRow(
                title = "识别触发测试",
                summary = "模拟触发：拉起浮窗弹卡",
                showChevron = false,
                onClick = { OverlayLauncher.launch(context) },
            )
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "音频监测设置", enabled = settings.audioEnabled) {
            SubRow("分贝触发测试", enabled = settings.audioEnabled)
            SubRow("识别触发测试", enabled = settings.audioEnabled)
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

    val cameraOff = !settings.cameraEnabled
    val audioOff = !settings.audioEnabled
    val recordDisabledValues = buildSet {
        if (cameraOff) { add("all"); add("video_only") }
        if (audioOff) { add("all"); add("audio_only") }
    }
    val avForcedSeparate = cameraOff || audioOff

    val videoLabel = VIDEO_STORAGE_OPTIONS
        .firstOrNull { it.second == settings.videoStoragePath }?.first
        ?: if (settings.videoStoragePath.startsWith("content:")) "自定义"
        else VIDEO_STORAGE_OPTIONS.first().first.replace("（默认）", "")
    val audioLabel = if (settings.audioStoragePath.startsWith("content:")) "自定义"
        else AUDIO_STORAGE_OPTIONS.firstOrNull { it.second == settings.audioStoragePath }?.first?.replace("（默认）", "")
            ?: "Recordings"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SamplingNotice(cameraOff, audioOff)
        GroupSection(header = "视频") {
            SwitchSubRow(
                title = "存储视频",
                checked = settings.storeVideo,
            ) { v ->
                scope.launch { repo.setStoreVideo(v) }
            }
            DropdownSubRow(
                title = "保存分辨率设置",
                options = listOf(
                    Opt("same", "同采样画面"),
                    Opt("640*480", "640*480"),
                    Opt("1280*960", "1280*960"),
                    Opt("1920*1440", "1920*1440"),
                    Opt("2560*1920", "2560*1920"),
                    Opt("3840*2880", "3840*2880"),
                ),
                selectedValue = saveResolution,
            ) { v -> saveResolution = v }
            if (settings.advancedEnabled) {
                InputRow(
                    title = "非触发时抽帧",
                    value = "${settings.frameSkipNormal}",
                    onValueChange = { v -> scope.launch { repo.setFrameSkipNormal(v.toIntOrNull() ?: 6) } },
                    placeholder = "预设：6",
                    numericOnly = true,
                    enabled = settings.cameraEnabled,
                )
                InputRow(
                    title = "触发时抽帧",
                    value = "${settings.frameSkipTrigger}",
                    onValueChange = { v -> scope.launch { repo.setFrameSkipTrigger(v.toIntOrNull() ?: 1) } },
                    placeholder = "预设：1",
                    numericOnly = true,
                    enabled = settings.cameraEnabled,
                )
            }
            DropdownSubRow(
                title = "是否启用时间水印",
                options = listOf(Opt("none", "不启用"), Opt("overlay", "叠加在画面"), Opt("outside_white", "白底黑字"), Opt("outside_black", "黑底白字")),
                selectedValue = settings.watermark,
            ) { v ->
                scope.launch { repo.setWatermark(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "音频") {
            SwitchSubRow(
                title = "存储音频",
                checked = settings.storeAudio,
            ) { v ->
                scope.launch { repo.setStoreAudio(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "文件管理") {
            SubRow(title = "存储位置", summary = "视频 $videoLabel\n音频 $audioLabel", onClick = onOpenStorage)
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
                SwitchSubRow(
                    title = "音频与视频分开保存",
                    checked = avForcedSeparate || settings.separateAV,
                    enabled = !avForcedSeparate,
                    onCheckedChange = { v ->
                        scope.launch { repo.setSeparateAV(v) }
                    },
                )
                DropdownSubRow(
                    title = "文件命名方式",
                    options = listOf(
                        Opt(FileHelper.PRESET_NAMING_PATTERN, "预设 YYYY/MM/DD_HH:mm-HH:mm.type"),
                        Opt("custom", "自定义"),
                    ),
                    selectedValue = if (namingPattern == FileHelper.PRESET_NAMING_PATTERN || namingPattern.isBlank()) {
                        FileHelper.PRESET_NAMING_PATTERN
                    } else {
                        "custom"
                    },
                ) { v ->
                    namingPattern = if (v == "custom") "" else FileHelper.PRESET_NAMING_PATTERN
                }
                if (namingPattern != FileHelper.PRESET_NAMING_PATTERN && namingPattern.isNotBlank()) {
                    InputSubBlock("自定义命名格式", namingPattern, { namingPattern = it }, "例如 yyyyMMdd_HHmm")
                    Text(
                        text = "占位符：YYYY YY MM M DD D HH H mm m SS S E p Length type",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 2.dp),
                    )
                }
                val previewName = FileHelper.previewRecordingName(
                    if (namingPattern.isBlank()) FileHelper.PRESET_NAMING_PATTERN else namingPattern,
                )
                Text(
                    text = "预览：$previewName",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                )
                SwitchSubRow(
                    title = "记录事件log",
                    checked = settings.eventLogEnabled,
                    desc = "关闭后，历史记录将无法显示新的录制",
                ) { v ->
                    scope.launch { repo.setEventLogEnabled(v) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "分片") {
            InputRow(
                title = "单片最大时长(分钟)",
                value = "$segmentMinutes",
                onValueChange = { v ->
                    segmentMinutes = v.toIntOrNull() ?: 0
                    scope.launch { repo.setSegmentMinutes(segmentMinutes) }
                },
                placeholder = "0表示不分片",
                numericOnly = true,
            )
            SwitchSubRow(
                title = "达到指定大小立即分片",
                checked = settings.sizeSplitEnabled,
            ) { v ->
                scope.launch { repo.setSizeSplitEnabled(v) }
            }
            InputRow("循环录制覆盖设置(GB)", loopGb, { loopGb = it }, "按占用空间大小", numericOnly = true)
            InputRow(
                title = "最长录制时间(分钟)",
                value = "$maxMinutes",
                onValueChange = { v ->
                    maxMinutes = v.toIntOrNull() ?: 0
                    scope.launch { repo.setMaxRecordMinutes(maxMinutes) }
                },
                placeholder = "整数，单位分钟",
                numericOnly = true,
            )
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
                    options = VIDEO_STORAGE_OPTIONS,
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
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SamplingNotice(!settings.cameraEnabled, !settings.audioEnabled)
        GroupSection(header = null) {
            ToggleGroupBlock(
                title = "触发与执行模式",
                options = listOf(Opt("off", "关闭"), Opt("global", "全局"), Opt("map", "映射")),
                selectedValue = settings.alarmMode,
                onSelect = { v -> scope.launch { repo.setAlarmMode(v) } },
            )
        }
        Spacer(Modifier.height(24.dp))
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
private fun AboutGroupPage() {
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