package cn.oarc.sleepymonitor.ui.settings

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.Manifest
import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.content.pm.PackageManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileUpload
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import cn.oarc.sleepymonitor.ui.theme.awayFromCutoutPadding
import cn.oarc.sleepymonitor.ui.theme.LocalPredictiveBackSettling
import cn.oarc.sleepymonitor.ui.theme.PredictiveBackScale
import cn.oarc.sleepymonitor.utils.WindowSnapshot
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.HelpOutline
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
import androidx.compose.material3.Switch
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.ui.overlay.OverlayLauncher
import cn.oarc.sleepymonitor.ui.i18n.LocalStrings
import cn.oarc.sleepymonitor.sensor.AudioMonitor
import cn.oarc.sleepymonitor.sensor.AccelMonitor
import cn.oarc.sleepymonitor.utils.FileHelper
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers

private data class PermissionItem(
    val label: String,
    val desc: String,
    val icon: ImageVector,
    val permission: String,
)

private fun permissionItems(): List<PermissionItem> = listOf(
    PermissionItem(I18n.t("摄像头"), I18n.t("访问相机，用于采集监控画面"), Icons.Filled.Videocam, Manifest.permission.CAMERA),
    PermissionItem(I18n.t("麦克风录音"), I18n.t("访问麦克风，用于采集现场声音"), Icons.Filled.Mic, Manifest.permission.RECORD_AUDIO),
    PermissionItem(I18n.t("视频媒体文件"), I18n.t("读取本应用保存的视频（历史记录/回放）"), Icons.Filled.Movie, Manifest.permission.READ_MEDIA_VIDEO),
    PermissionItem(I18n.t("音频媒体文件"), I18n.t("读取本应用保存的音频记录"), Icons.Filled.MusicNote, Manifest.permission.READ_MEDIA_AUDIO),
    PermissionItem(I18n.t("精确定位"), I18n.t("获取GPS精确位置，写入录像坐标"), Icons.Filled.LocationOn, Manifest.permission.ACCESS_FINE_LOCATION),
    PermissionItem(I18n.t("粗略定位"), I18n.t("获取网络大致位置，用于坐标显示"), Icons.Filled.LocationSearching, Manifest.permission.ACCESS_COARSE_LOCATION),
)

private fun videoStorageOptions(): List<Pair<String, String>> = listOf(
    I18n.t("Movies/SleepyMonitor（默认）") to "Movies/SleepyMonitor",
    "DCIM/SleepyMonitor" to "DCIM/SleepyMonitor",
    "Pictures/SleepyMonitor" to "Pictures/SleepyMonitor",
    I18n.t("App内部") to FileHelper.APP_INTERNAL_VIDEO,
)

private fun audioStorageOptions(): List<Pair<String, String>> = listOf(
    I18n.t("Recordings/SleepyMonitor（默认）") to "Recordings/SleepyMonitor",
    "Music/SleepyMonitor" to "Music/SleepyMonitor",
    I18n.t("App内部") to FileHelper.APP_INTERNAL_AUDIO,
)

@Composable
private fun SamplingNotice(cameraOff: Boolean, audioOff: Boolean) {
    if (!cameraOff && !audioOff) return
    val msg = buildString {
        if (cameraOff && audioOff) append(I18n.t("画面与音频采样被关闭"))
        else if (cameraOff) append(I18n.t("画面采样被关闭"))
        else append(I18n.t("音频采样被关闭"))
        append(I18n.t("，部分选项暂不可用"))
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
fun SettingsScreen(
    onBack: () -> Unit,
    onEnterDebug: () -> Unit,
    settingsGroup: String? = null,
    onEditMonitorArea: () -> Unit = {},
) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val settings by repo.settings.collectAsState(initial = AppSettings())
    var query by remember { mutableStateOf("") }
    var openGroup by remember { mutableStateOf<String?>(settingsGroup) }
    var groupBackdrop by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    fun openGroupWithBackdrop(id: String) {
        val act = context as? android.app.Activity
        if (act == null) {
            openGroup = id
            return
        }
        WindowSnapshot.capture(act) { bmp ->
            groupBackdrop = bmp
            openGroup = id
        }
    }
    LaunchedEffect(settingsGroup) {
        if (settingsGroup != null) openGroup = settingsGroup
    }

    val strings = LocalStrings.current
    val filtered = settingsGroups().filter { g ->
        query.isBlank() || strings.groupTitle(g.id).contains(query, ignoreCase = true) ||
            g.children.any { it.contains(query, ignoreCase = true) }
    }

    PredictiveBackScale(
        enabled = openGroup != null,
        onBack = { openGroup = null },
        backdrop = groupBackdrop,
    ) { navModifier ->
    val predictiveSettling = LocalPredictiveBackSettling.current
    Column(
        modifier = navModifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        AnimatedContent(
            targetState = openGroup,
            transitionSpec = {
                if (predictiveSettling) {
                    androidx.compose.animation.EnterTransition.None togetherWith
                        androidx.compose.animation.ExitTransition.None
                } else if (targetState != null) {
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
                    onOpenGroup = { openGroupWithBackdrop(it) },
                    onBack = onBack,
                    onOpenHelp = { openGroupWithBackdrop("help") },
                )
            } else if (g == "help") {
                cn.oarc.sleepymonitor.ui.help.HelpScreen(onBack = { openGroup = null })
            } else {
                val group = settingsGroups().first { it.id == g }
                SettingsDetailPage(
                    groupId = group.id,
                    onBack = { openGroup = null },
                    repo = repo,
                    scope = scope,
                    settings = settings,
                    onEnterDebug = onEnterDebug,
                    onOpenHelp = { openGroup = "help" },
                    onEditMonitorArea = onEditMonitorArea,
                )
            }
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
    onOpenHelp: () -> Unit,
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
            Text(LocalStrings.current.settings, color = MaterialTheme.colorScheme.onSurface, fontSize = 32.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onOpenHelp) {
                Icon(
                    Icons.Filled.HelpOutline,
                    contentDescription = I18n.t("帮助"),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text(LocalStrings.current.search, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), fontSize = 15.sp) },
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
            text = I18n.t("受Android限制，系统锁定期间相机不可用"),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(4.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(filtered, key = { it.id }) { group ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { onOpenGroup(group.id) }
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
                    Text(LocalStrings.current.groupTitle(group.id), color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SettingsDetailPage(
    groupId: String,
    onBack: () -> Unit,
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
    onEnterDebug: () -> Unit,
    onOpenHelp: () -> Unit,
    onEditMonitorArea: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var openSub by remember { mutableStateOf<String?>(null) }
    var subBackdrop by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    fun openSubWithBackdrop(id: String) {
        val act = context as? android.app.Activity
        if (act == null) {
            openSub = id
            return
        }
        WindowSnapshot.capture(act) { bmp ->
            subBackdrop = bmp
            openSub = id
        }
    }
    PredictiveBackScale(
        enabled = openSub != null,
        onBack = { openSub = null },
        backdrop = subBackdrop,
    ) { navModifier ->
    val predictiveSettling = LocalPredictiveBackSettling.current
    AnimatedContent(
        targetState = openSub,
        transitionSpec = {
            if (predictiveSettling) {
                androidx.compose.animation.EnterTransition.None togetherWith
                    androidx.compose.animation.ExitTransition.None
            } else if (targetState != null) {
                (slideInHorizontally(tween(260)) { it } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260)) { -it / 2 } + fadeOut(tween(260)))
            } else {
                (slideInHorizontally(tween(260)) { -it } + fadeIn(tween(260))) togetherWith
                    (slideOutHorizontally(tween(260)) { it / 2 } + fadeOut(tween(260)))
            }
        },
        label = "settings-subnav",
        modifier = navModifier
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
                    Text(LocalStrings.current.groupTitle(groupId), color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, modifier = Modifier.weight(1f))
                }
                when (groupId) {
                    "general" -> GeneralGroupPage(repo, scope, settings)
                    "sampling" -> SamplingGroupPage(repo, scope, settings, onEditMonitorArea)
                    "record" -> RecordGroupPage(repo, scope, settings, onOpenStorage = { openSubWithBackdrop("storage") })
                    "alerts" -> AlertsGroupPage(repo, scope, settings, pluginsVisible = true, onOpenPlugins = { openSubWithBackdrop("plugins") })
                    "permissions" -> PermissionsGroupPage(repo, scope, settings)
                    "about" -> AboutGroupPage(settings, onOpenHelp)
                    "playback" -> PlaybackGroupPage(repo, scope, settings)
                    "experimental" -> ExperimentalGroupPage(repo, scope, settings, onEnterDebug)
                }
            }
        } else {
            val subTitle = if (sub == "plugins") I18n.t("APKS按需下载模块管理") else I18n.t("文件存储位置")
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
                    IconButton(onClick = { openSub = null }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(subTitle, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, modifier = Modifier.weight(1f))
                }
                when (sub) {
                    "plugins" -> PluginManagerPage(repo, settings) { openSub = null }
                    else -> StorageLocationPage(repo, settings) { openSub = null }
                }
            }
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
    val context = LocalContext.current
    var pendingLeave by remember { mutableStateOf<String?>(null) }
    var pendingOverlay by remember { mutableStateOf<String?>(null) }
    var showBackgroundGuide by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = null) {
            DropdownSubRow(
                title = I18n.t("语言"),
                options = listOf(Opt("system", I18n.t("跟随系统")), Opt("zh", I18n.t("简体中文")), Opt("en", "English")),
                selectedValue = settings.language,
                onSelect = { v -> scope.launch { repo.setLanguage(v) } },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            DropdownSubRow(
                title = I18n.t("深色模式"),
                options = listOf(Opt("auto", I18n.t("跟随系统")), Opt("light", I18n.t("浅色模式")), Opt("dark", I18n.t("深色模式"))),
                selectedValue = settings.darkMode,
                onSelect = { v -> scope.launch { repo.setDarkMode(v) } },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            DropdownSubRow(
                title = I18n.t("全屏黑色遮罩"),
                options = listOf(
                    Opt("off", I18n.t("关")),
                    Opt("tap_exit", I18n.t("触摸屏幕时退出")),
                    Opt("tap_lock_exit", I18n.t("触摸屏幕时锁定并退出")),
                    Opt("screen_off_exit", I18n.t("锁定时退出")),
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
                text = I18n.t("请知悉：开启后摄像头画面将被完全遮蔽。在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。"),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            DropdownSubRow(
                title = I18n.t("生物识别"),
                options = listOf(Opt("app", I18n.t("打开App时")), Opt("sh", I18n.t("打开设置或历史记录时")), Opt("never", I18n.t("从不"))),
                selectedValue = settings.biometric,
                onSelect = { v -> scope.launch { repo.setBiometric(v) } },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            DropdownSubRow(
                title = I18n.t("接入电源提示"),
                options = listOf(Opt("app_start", I18n.t("启动App时")), Opt("start", I18n.t("开始时")), Opt("never", I18n.t("从不"))),
                selectedValue = settings.powerPrompt,
                onSelect = { v -> scope.launch { repo.setPowerPrompt(v) } },
            )
        }
        if (settings.advancedEnabled) {
            Spacer(Modifier.height(10.dp))
            GroupSection(header = null) {
                DropdownSubRow(
                    title = I18n.t("使用唤醒锁"),
                    options = listOf(Opt("recording", I18n.t("录制时")), Opt("always", I18n.t("总是")), Opt("never", I18n.t("从不"))),
                    selectedValue = settings.wakeLock,
                    onSelect = { v -> scope.launch { repo.setWakeLock(v) } },
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            DropdownSubRow(
                title = I18n.t("系统锁定后App行为"),
                options = listOf(Opt("save_exit", I18n.t("保存并退出")), Opt("stop_only", I18n.t("仅结束")), Opt("background", I18n.t("进入后台")), Opt("keep", I18n.t("保持"))),
                selectedValue = settings.lockBehavior,
                onSelect = { v -> scope.launch { repo.setLockBehavior(v) } },
            )
            DropdownSubRow(
                title = I18n.t("离开App时行为"),
                options = listOf(Opt("stop", I18n.t("结束")), Opt("overlay", I18n.t("继续录制并显示悬浮窗")), Opt("hidden", I18n.t("隐式录制（透明浮窗）"))),
                selectedValue = settings.leaveBehavior,
                onSelect = { v ->
                    if ((v == "overlay" || v == "hidden") &&
                        !android.provider.Settings.canDrawOverlays(context)
                    ) {
                        Toast.makeText(
                            context,
                            I18n.t("未授予悬浮窗权限"),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else if (v == "hidden") {
                        pendingLeave = "hidden"
                    } else {
                        scope.launch { repo.setLeaveBehavior(v) }
                    }
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            SubRow(
                I18n.t("后台运行设置"),
                summary = I18n.t("电池优化、自启动、锁屏与离开 App 行为"),
                onClick = { showBackgroundGuide = true },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            val cacheContext = LocalContext.current
            SubRow(
                title = I18n.t("清除缓存"),
                summary = I18n.t("清理临时文件与诊断日志，不影响录像与配置"),
                onClick = {
                    scope.launch {
                        val freed = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            clearCache(cacheContext)
                        }
                        Toast.makeText(cacheContext, I18n.t("已清除缓存 ") + "$freed MB", Toast.LENGTH_SHORT).show()
                    }
                },
            )
        }
        Spacer(Modifier.height(10.dp))
        GroupSection(header = null) {
            val onboardContext = LocalContext.current
            SubRow(
                title = I18n.t("初次启动引导"),
                summary = I18n.t("重新运行首次启动向导"),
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
            title = { Text(I18n.t("法律风险提示"), fontWeight = FontWeight.Bold, fontSize = 20.sp) },
            text = {
                Text(
                    text = I18n.t("您正在开启「全屏黑色遮罩」。开启后摄像头画面将被完全遮蔽。在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。确定启用吗？"),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                CountdownConfirmButton {
                    val v = pendingOverlay
                    pendingOverlay = null
                    if (v != null) scope.launch { repo.setOverlayMode(v) }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingOverlay = null }) { Text(I18n.t("取消")) }
            },
        )
    }
    if (pendingLeave != null) {
        AlertDialog(
            onDismissRequest = { pendingLeave = null },
            title = { Text(I18n.t("警告"), fontWeight = FontWeight.Bold, fontSize = 20.sp) },
            text = {
                Text(
                    text = I18n.t("「隐式录制（透明浮窗）」将在离开App后无任何可见提示地继续录像与收音。在他人不知情的情况下进行录音录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。确定启用吗？"),
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                )
            },
            confirmButton = {
                CountdownConfirmButton {
                    val v = pendingLeave
                    pendingLeave = null
                    if (v != null) scope.launch { repo.setLeaveBehavior(v) }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLeave = null }) { Text(I18n.t("取消")) }
            },
        )
    }
    if (showBackgroundGuide) {
        val pm = context.getSystemService(android.os.PowerManager::class.java)
        val whitelisted = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
        AlertDialog(
            onDismissRequest = { showBackgroundGuide = false },
            title = { Text(I18n.t("后台运行设置"), fontWeight = FontWeight.Bold, fontSize = 20.sp) },
            text = {
                Column {
                    Text(
                        text = I18n.t("为了减少锁屏或切到后台时被系统中断，建议完成以下设置：\n\n1. 电池优化：将本应用设为「不限制」或允许后台活动；\n2. 自启动/后台弹出界面：在系统应用设置中允许；\n3. 锁屏与离开 App 行为：选择「保持」「进入后台」「继续录制并显示悬浮窗」或「隐式录制（透明浮窗）」；\n4. 长时间监测时保持充电，并允许通知。\n\n不同厂商的设置路径不同，可在「应用详情」中查找「自启动」「省电策略」「后台运行」等选项。"),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (whitelisted) {
                            I18n.t("已加入白名单，后台录像更稳定")
                        } else {
                            I18n.t("未加入白名单，系统可能中断后台录像")
                        },
                        color = if (whitelisted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        fontSize = 13.sp,
                    )
                }
            },
            confirmButton = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = {
                            showBackgroundGuide = false
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.parse("package:${context.packageName}"),
                                    ),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(I18n.t("打开应用详情")) }
                    TextButton(
                        onClick = {
                            showBackgroundGuide = false
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(
                                        android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                                    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(I18n.t("打开电池优化设置")) }
                    TextButton(
                        onClick = { showBackgroundGuide = false },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(I18n.t("返回")) }
                }
            },
        )
    }
}

@Composable
private fun SamplingGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
    onEditMonitorArea: () -> Unit,
) {
    val context = LocalContext.current
    var fpsRange by remember(settings.fpsMin, settings.fpsMax) {
        mutableStateOf(settings.fpsMin.toFloat()..settings.fpsMax.toFloat())
    }
    // 拖动后未触发 onValueChangeFinished 就离开页面时兜底保存
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            val lo = fpsRange.start.roundToInt()
            val hi = fpsRange.endInclusive.roundToInt()
            if (lo != settings.fpsMin || hi != settings.fpsMax) {
                scope.launch { repo.setFpsRange(lo, hi) }
            }
        }
    }
    var testDialog by remember { mutableStateOf<String?>(null) }
    val cameraOff = !settings.cameraEnabled
    val audioOff = !settings.audioEnabled
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SamplingNotice(cameraOff, audioOff)
        GroupSection(header = I18n.t("画面"), enabled = settings.cameraEnabled) {
            SwitchSubRow(I18n.t("画面采样开关"), settings.cameraEnabled) { v ->
                scope.launch { repo.setCameraEnabled(v) }
            }
            DropdownSubRow(
                I18n.t("默认摄像头"),
                listOf(Opt("back", I18n.t("后置")), Opt("front", I18n.t("前置"))),
                settings.defaultCamera,
                enabled = settings.cameraEnabled,
            ) { v ->
                scope.launch { repo.setDefaultCamera(v) }
            }
            DropdownSubRow(
                I18n.t("分辨率"),
                listOf(
                    Opt("640*480", "SD"),
                    Opt("1280*960", "HD"),
                    Opt("1920*1440", "FHD"),
                    Opt("2560*1920", "UHD"),
                    Opt("3840*2880", "UHD+"),
                ),
                if (settings.resolution == "1080p") "1920*1440" else settings.resolution,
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
                    Text(I18n.t("帧率范围"), color = MaterialTheme.colorScheme.onSurface.copy(alpha = fpsAlpha), fontSize = 15.sp)
                    Text(
                        "${fpsRange.start.roundToInt()} - ${fpsRange.endInclusive.roundToInt()} FPS",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = fpsAlpha),
                        fontSize = 13.sp,
                    )
                }
                RangeSlider(
                    value = fpsRange,
                    onValueChange = { fpsRange = it },
                    valueRange = 5f..30f,
                    enabled = settings.cameraEnabled,
                    onValueChangeFinished = {
                        scope.launch {
                            repo.setFpsRange(fpsRange.start.roundToInt(), fpsRange.endInclusive.roundToInt())
                        }
                    },
                )
                // 显示「实际生效」帧率：抽帧会把录制帧率压到 30 / 抽帧数，避免配置值与实际不符
                val previewFps = settings.fpsMax.coerceIn(1, 60)
                val recordFps = minOf(
                    previewFps,
                    (30 / settings.frameSkipNormal.coerceAtLeast(1)).coerceAtLeast(1),
                )
                val triggerFps = minOf(
                    previewFps,
                    (30 / settings.frameSkipTrigger.coerceAtLeast(1)).coerceAtLeast(1),
                )
                val recordText =
                    if (settings.frameSkipNormal <= 0) I18n.t("仅侦测") else "$recordFps FPS"
                val triggerText =
                    if (settings.frameSkipTrigger <= 0) I18n.t("仅侦测") else "$triggerFps FPS"
                Text(
                    text = I18n.t("实际：预览 %d FPS · 录制 %s（触发时 %s）")
                        .format(previewFps, recordText, triggerText),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = fpsAlpha),
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            SubRow(
                title = I18n.t("监测画面范围"),
                summary = if (settings.monitorArea.isFull) I18n.t("全") else I18n.t("自定义"),
                enabled = settings.cameraEnabled,
                onClick = onEditMonitorArea,
            )
            if (settings.advancedEnabled) {
                DropdownSubRow(
                    I18n.t("监测使用的分辨率"),
                    listOf(
                        Opt("full", I18n.t("全")),
                        Opt("640*480", "SD"),
                        Opt("1280*960", "HD"),
                        Opt("1920*1440", "FHD"),
                        Opt("2560*1920", "UHD"),
                        Opt("3840*2880", "UHD+"),
                    ),
                    settings.monitorResolution.takeIf { it != "1080p" && it != "720p" } ?: "full",
                    enabled = settings.cameraEnabled,
                ) { v ->
                    scope.launch { repo.setMonitorResolution(v) }
                }
                InputRow(
                    I18n.t("监测使用的抽帧"),
                    "${settings.monitorFrameSkip}",
                    { v -> scope.launch { repo.setMonitorFrameSkip(v.toIntOrNull()?.coerceAtLeast(0) ?: 0) } },
                    I18n.t("每X个画面只取1个，0=不监测"),
                    numericOnly = true,
                    enabled = settings.cameraEnabled,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("音频"), enabled = settings.audioEnabled) {
            SwitchSubRow(I18n.t("音频采样开关"), settings.audioEnabled) { v ->
                scope.launch { repo.setAudioEnabled(v) }
            }
            DropdownSubRow(
                I18n.t("解析度"),
                listOf(Opt("44100", "44.1KHz"), Opt("48000", "48KHz")),
                "${settings.audioSampleRate}",
                enabled = settings.audioEnabled,
            ) { v ->
                scope.launch { repo.setAudioSampleRate(v.toIntOrNull() ?: 44100) }
            }
            SubRow(
                title = I18n.t("分贝触发测试"),
                enabled = settings.audioEnabled,
                onClick = { testDialog = "audio" },
            )
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("其他")) {
            if (settings.advancedEnabled) {
                SwitchSubRow(I18n.t("高温自动降帧"), settings.highTempReduce) { v ->
                    scope.launch { repo.setHighTempReduce(v) }
                }
                SubRow(
                    title = I18n.t("curl测试"),
                    onClick = { testDialog = "curltest" },
                )
                SubRow(
                    title = I18n.t("ping测试"),
                    onClick = { testDialog = "ping" },
                )
            }
            SubRow(
                title = I18n.t("陀螺仪测试"),
                onClick = { testDialog = "gyro" },
            )
            SubRow(
                title = I18n.t("加速度计测试"),
                summary = I18n.t("静置手机时约为9.8"),
                onClick = { testDialog = "accel" },
            )
        }
        Spacer(Modifier.height(24.dp))
    }

    when (testDialog) {
        "curltest" -> NetworkTestDialog(I18n.t("curl 测试"), settings.curlUrl, "curl") { testDialog = null }
        "ping" -> NetworkTestDialog(I18n.t("ping 测试"), "www.example.com", "ping") { testDialog = null }
        else -> if (testDialog != null) {
            RealTimeTestDialog(type = testDialog!!, onClose = { testDialog = null })
        }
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
    var loopGb by remember { mutableStateOf("${settings.loopGb}") }
    var splitSizeMb by remember { mutableIntStateOf(settings.splitSizeMb) }
    var locationIntervalMin by remember { mutableIntStateOf(settings.locationIntervalMin) }

    val cameraOff = !settings.cameraEnabled
    val audioOff = !settings.audioEnabled
    val recordDisabledValues = buildSet {
        if (cameraOff) { add("all"); add("video_only") }
        if (audioOff) { add("all"); add("audio_only") }
    }
    val avForcedSeparate = cameraOff || audioOff

    val videoLabel = videoStorageOptions()
        .firstOrNull { it.second == settings.videoStoragePath }?.first
        ?: if (settings.videoStoragePath.startsWith("content:")) I18n.t("自定义")
        else videoStorageOptions().first().first.replace(I18n.t("（默认）"), "")
    val audioLabel = if (settings.audioStoragePath.startsWith("content:")) I18n.t("自定义")
        else audioStorageOptions().firstOrNull { it.second == settings.audioStoragePath }?.first?.replace(I18n.t("（默认）"), "")
            ?: "Recordings"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        SamplingNotice(cameraOff, audioOff)
        GroupSection(header = I18n.t("视频")) {
            SwitchSubRow(
                title = I18n.t("存储视频"),
                checked = settings.storeVideo,
            ) { v ->
                scope.launch { repo.setStoreVideo(v) }
            }
            DropdownSubRow(
                title = I18n.t("保存分辨率设置"),
                options = listOf(
                    Opt("same", I18n.t("同采样画面")),
                    Opt("640*480", "SD"),
                    Opt("1280*960", "HD"),
                    Opt("1920*1440", "FHD"),
                    Opt("2560*1920", "UHD"),
                    Opt("3840*2880", "UHD+"),
                ),
                selectedValue = settings.recordResolution,
            ) { v -> scope.launch { repo.setRecordResolution(v) } }
            if (settings.advancedEnabled) {
                InputRow(
                    title = I18n.t("非触发时抽帧"),
                    value = "${settings.frameSkipNormal}",
                    onValueChange = { v ->
                        scope.launch { repo.setFrameSkipNormal((v.toIntOrNull() ?: 6).coerceAtLeast(0)) }
                    },
                    placeholder = I18n.t("0=仅侦测，预设：6"),
                    numericOnly = true,
                    enabled = settings.cameraEnabled,
                )
                InputRow(
                    title = I18n.t("触发时抽帧"),
                    value = "${settings.frameSkipTrigger}",
                    onValueChange = { v ->
                        scope.launch { repo.setFrameSkipTrigger((v.toIntOrNull() ?: 1).coerceAtLeast(0)) }
                    },
                    placeholder = I18n.t("0=仅侦测，预设：1"),
                    numericOnly = true,
                    enabled = settings.cameraEnabled,
                )
                InputRow(
                    title = I18n.t("触发后保持时间(秒)"),
                    value = "${settings.triggerHoldSeconds}",
                    onValueChange = { v ->
                        val n = v.toIntOrNull() ?: 10
                        scope.launch { repo.setTriggerHoldSeconds(n.coerceIn(1, 3600)) }
                    },
                    placeholder = I18n.t("正整数，默认 10"),
                    numericOnly = true,
                    enabled = settings.cameraEnabled,
                )
                // 抽帧大于 1 时的副作用提醒：录制期间预览也会降帧
                val activeSkips = listOf(settings.frameSkipNormal, settings.frameSkipTrigger)
                    .filter { it > 0 }
                if (activeSkips.any { it > 1 }) {
                    val recordingFps = activeSkips.minOf { (30 / it).coerceAtLeast(1) }
                    Text(
                        text = I18n.t("注意：抽帧大于 1 时，录制期间的预览帧率会降到约 %d FPS（30 ÷ 抽帧数）；空闲预览不受影响")
                            .format(recordingFps),
                        color = Color(0xFFFFB74D),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
                    )
                }
                if (settings.frameSkipNormal == 0 || settings.frameSkipTrigger == 0) {
                    Text(
                        text = I18n.t("抽帧为 0 的时段不存储视频，仅继续侦测。"),
                        color = Color(0xFFFFB74D),
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp),
                    )
                }
                SwitchSubRow(I18n.t("触发时切换录制帧率"), settings.triggerFpsSwitch) { v ->
                    scope.launch { repo.setTriggerFpsSwitch(v) }
                }
                Text(
                    text = I18n.t("说明：录制时每 X 个画面只录 1 个（降低录制帧率），值越大存储占用越小；检测触发后保持「触发时抽帧」%d 秒，之后使用「非触发时抽帧」")
                        .format(settings.triggerHoldSeconds),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                )
            }
            DropdownSubRow(
                title = I18n.t("时间水印"),
                options = listOf(Opt("none", I18n.t("不启用")), Opt("overlay", I18n.t("叠加在画面")), Opt("outside_white", I18n.t("白底黑字")), Opt("outside_black", I18n.t("黑底白字"))),
                selectedValue = settings.watermark,
            ) { v ->
                scope.launch { repo.setWatermark(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("音频")) {
            SwitchSubRow(
                title = I18n.t("存储音频"),
                checked = settings.storeAudio,
            ) { v ->
                scope.launch { repo.setStoreAudio(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("文件管理")) {
            SubRow(title = I18n.t("存储位置"), summary = I18n.t("视频") + " $videoLabel\n" + I18n.t("音频") + " $audioLabel", onClick = onOpenStorage)
            SwitchSubRow(
                title = I18n.t("隐藏相册"),
                checked = settings.hideGallery,
                onCheckedChange = { v ->
                    scope.launch { repo.setHideGallery(v) }
                },
                desc = I18n.t("在文件夹内添加.nomedia"),
            )
            SwitchSubRow(
                title = I18n.t("按每次录制分文件夹保存"),
                checked = settings.folderPerStart,
                desc = I18n.t("方便在系统相册中显示为多个相册"),
            ) { v ->
                scope.launch { repo.setFolderPerStart(v) }
            }
            if (settings.advancedEnabled) {
                SwitchSubRow(
                    title = I18n.t("音频与视频分开保存"),
                    checked = avForcedSeparate || settings.separateAV,
                    enabled = !avForcedSeparate,
                    onCheckedChange = { v ->
                        scope.launch { repo.setSeparateAV(v) }
                    },
                )
                DropdownSubRow(
                    title = I18n.t("文件命名方式"),
                    options = listOf(
                        Opt(FileHelper.PRESET_NAMING_PATTERN, I18n.t("预设 YYYY/MM/DD_HH:mm-HH:mm")),
                        Opt("custom", I18n.t("自定义")),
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
                    InputSubBlock(I18n.t("自定义命名格式"), namingPattern, { namingPattern = it }, I18n.t("例如 yyyyMMdd_HHmm"))
                    Text(
                        text = I18n.t("占位符说明："),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 2.dp),
                    )
                    Text(
                        text = I18n.t("YYYY/yyyy 年 · YY 两位年 · MM/M 月 · DD/dd/D 日"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                    )
                    Text(
                        text = I18n.t("HH/H 时 · mm/m 分 · SS/S 秒 · E 星期"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                    )
                    Text(
                        text = I18n.t("p 分片序号 · Length 分片时长(分钟)"),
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
                    text = I18n.t("预览：") + previewName,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                )
                SwitchSubRow(
                    title = I18n.t("记录事件log"),
                    checked = settings.eventLogEnabled,
                    desc = I18n.t("关闭后，历史记录将无法显示新的录制"),
                ) { v ->
                    scope.launch { repo.setEventLogEnabled(v) }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("位置")) {
            LabeledInputRow(
                title = I18n.t("记录位置"),
                desc = I18n.t("每 X 分钟记录一次；0 表示仅记录开始时的位置"),
                value = "$locationIntervalMin",
                onValueChange = { v ->
                    val n = v.toIntOrNull() ?: 0
                    locationIntervalMin = n.coerceIn(0, 10080)
                    scope.launch { repo.setLocationIntervalMin(locationIntervalMin) }
                },
                numericOnly = true,
            )
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("分片")) {
            LabeledInputRow(
                title = I18n.t("单片最大时长(分钟)"),
                desc = I18n.t("0 表示不分片"),
                value = "$segmentMinutes",
                onValueChange = { v ->
                    val n = v.toIntOrNull() ?: 0
                    segmentMinutes = n.coerceIn(0, 9999)
                    scope.launch { repo.setSegmentMinutes(segmentMinutes) }
                },
                numericOnly = true,
            )
            LabeledInputRow(
                title = I18n.t("达到指定大小立即分片(MB)"),
                desc = I18n.t("介于 50–3800，默认 2048"),
                value = "$splitSizeMb",
                onValueChange = { v ->
                    val n = v.toIntOrNull() ?: 2048
                    splitSizeMb = n.coerceIn(50, 3800)
                    scope.launch { repo.setSplitSizeMb(splitSizeMb) }
                },
                numericOnly = true,
            )
            LabeledInputRow(
                title = I18n.t("循环录制覆盖设置(GB)"),
                desc = I18n.t("超出后自动删除最旧的分片，0 表示不清理"),
                value = loopGb,
                onValueChange = { v ->
                    val n = v.toIntOrNull() ?: 0
                    loopGb = n.coerceIn(0, 9999).toString()
                    scope.launch { repo.setLoopGb(loopGb.toInt()) }
                },
                numericOnly = true,
            )
            LabeledInputRow(
                title = I18n.t("最长录制时间(分钟)"),
                desc = I18n.t("0 表示不停止"),
                value = "$maxMinutes",
                onValueChange = { v ->
                    val n = v.toIntOrNull() ?: 0
                    maxMinutes = n.coerceIn(0, 9999)
                    scope.launch { repo.setMaxRecordMinutes(maxMinutes) }
                },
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
            Text(I18n.t("文件存储位置"), color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, modifier = Modifier.weight(1f))
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                I18n.t("视频存储"),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 32.dp, bottom = 6.dp),
            )
            GroupSection(header = null) {
                StorageOptionsList(
                    currentPath = settings.videoStoragePath,
                    options = videoStorageOptions(),
                    onSelect = { v -> scope.launch { repo.setVideoStoragePath(v) } },
                )
                NewDirectoryButton(onClick = { videoPicker.launch(null) })
            }
            Spacer(Modifier.height(16.dp))
            Text(
                I18n.t("音频存储"),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 32.dp, bottom = 6.dp),
            )
            GroupSection(header = null) {
                StorageOptionsList(
                    currentPath = settings.audioStoragePath,
                    options = audioStorageOptions(),
                    onSelect = { v -> scope.launch { repo.setAudioStoragePath(v) } },
                )
                NewDirectoryButton(onClick = { audioPicker.launch(null) })
            }
            Spacer(Modifier.height(16.dp))
            Text(
                I18n.t("SMB 网络存储"),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 32.dp, bottom = 6.dp),
            )
            GroupSection(header = null) {
                SwitchSubRow(
                    title = I18n.t("启用 SMB 存储"),
                    checked = settings.smbEnabled,
                    desc = I18n.t("将录像同步上传到局域网 SMB 共享"),
                ) { v ->
                    scope.launch { repo.setSmbEnabled(v) }
                }
                if (settings.smbEnabled) {
                    InputSubBlock(
                        I18n.t("SMB 路径"),
                        settings.smbPath,
                        { v -> scope.launch { repo.setSmbPath(v) } },
                        I18n.t("smb://服务器/共享目录"),
                    )
                    InputSubBlock(
                        I18n.t("SMB 用户名"),
                        settings.smbUser,
                        { v -> scope.launch { repo.setSmbUser(v) } },
                        I18n.t("可留空（匿名/来宾）"),
                    )
                    InputSubBlock(
                        I18n.t("SMB 密码"),
                        settings.smbPassword,
                        { v -> scope.launch { repo.setSmbPassword(v) } },
                        I18n.t("可留空"),
                    )
                    InputSubBlock(
                        I18n.t("SMB 域"),
                        settings.smbDomain,
                        { v -> scope.launch { repo.setSmbDomain(v) } },
                        I18n.t("可留空；工作组常填 WORKGROUP"),
                    )
                    Text(
                        text = I18n.t("说明：录制分段结束后在后台将文件上传到共享；目录不存在会自动创建"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                    )
                }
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
                Text(I18n.t("自定义目录"), color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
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
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                I18n.t("自定义位置"),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 16.sp,
            )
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
    var curlTestOpen by remember { mutableStateOf(false) }
    var sysThresholdEditing by remember { mutableStateOf<String?>(null) }
    var pingEditing by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        android.util.Log.d(
            "SM-ALERT",
            "AlertsGroupPage render mode=${settings.alarmMode} triggers=${settings.alertTriggers} actions=${settings.alertActions}",
        )
    }

    val sysPresets = remember(context) { systemRingtonePresets(context) }
    val pickSound = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                importAudioFromUri(context, uri)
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
                SubRow(title = I18n.t("APKS按需下载模块管理"), summary = I18n.t("检测组件与扩展的按需安装"), onClick = onOpenPlugins)
            }
            Spacer(Modifier.height(12.dp))
        }
        GroupSection(header = null) {
            ToggleGroupBlock(
                title = I18n.t("触发与告警模式"),
                options = listOf(Opt("off", I18n.t("关闭")), Opt("global", I18n.t("全局")), Opt("map", I18n.t("映射"))),
                selectedValue = settings.alarmMode,
                onSelect = { v -> scope.launch { repo.setAlarmMode(v) } },
            )
        }
        Spacer(Modifier.height(6.dp))
        if (settings.alarmMode == "map") {
            GroupSection(header = null) {
                ConfigSetsSection(repo, settings, scope)
            }
        }
        when (settings.alarmMode) {
            "off" -> {
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = I18n.t("触发与告警方式为关闭；如需仅监测不告警，请切换为全局模式并取消勾选所有告警"),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                    )
                }
            }
            "map" -> {
                // 内置「全局」配置集只读：映射模式下不允许编辑全局配置
                if (activeConfigSetId(settings) == BUILTIN_CONFIG_SET_ID) {
                    MappingCardsReadOnly(settings)
                } else {
                    MappingCardsSection(repo, settings, scope)
                }
            }
            else -> Unit
        }
        if (settings.alarmMode == "global") {
            Spacer(Modifier.height(16.dp))
            ColumnBlockHeader(I18n.t("当"), I18n.t("检测到"))
            AlertBlock {
                AlertCheckRow(
                    label = I18n.t("画面变化"),
                    checked = "motion" in settings.alertTriggers,
                    summary = I18n.t("灵敏度") + " ${settings.motionSens}% · " + I18n.t("持续时间") + " ${settings.motionDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "motion" else next -= "motion"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "motion" },
                )
                AlertCheckRow(
                    label = I18n.t("人形检测"),
                    checked = "human" in settings.alertTriggers,
                    summary = I18n.t("关键点") + " ${settings.humanSens} · " + I18n.t("持续时间") + " ${settings.humanDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "human" else next -= "human"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "human" },
                )
                AlertCheckRow(
                    label = I18n.t("音量超阈"),
                    checked = "audio" in settings.alertTriggers,
                    summary = I18n.t("灵敏度") + " ${settings.audioSens}dB · " + I18n.t("持续时间") + " ${settings.audioDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "audio" else next -= "audio"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "audio" },
                )
                AlertCheckRow(
                    label = I18n.t("设备移动"),
                    checked = "accel" in settings.alertTriggers,
                    summary = I18n.t("灵敏度") + " ${settings.accelSens}m/s² · " + I18n.t("持续时间") + " ${settings.accelDurMs}ms",
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "accel" else next -= "accel"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                    onEdit = { thresholdEditing = "accel" },
                )
                AlertCheckRow(
                    label = I18n.t("监测开始"),
                    checked = "monitor_start" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "monitor_start" else next -= "monitor_start"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
                AlertCheckRow(
                    label = I18n.t("监测结束"),
                    checked = "monitor_end" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "monitor_end" else next -= "monitor_end"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
                AlertCheckRow(
                    label = I18n.t("录制开始"),
                    checked = "record_start" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "record_start" else next -= "record_start"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
                listOf(
                    "ping_lost" to I18n.t("IP 变为离线"),
                    "ping_online" to I18n.t("IP 恢复在线"),
                    "power_connected" to I18n.t("接入电源"),
                    "power_disconnected" to I18n.t("断开电源"),
                    "battery_low" to I18n.t("电量低于阈值"),
                    "battery_high" to I18n.t("电量高于阈值"),
                    "bluetooth_off" to I18n.t("蓝牙已断开"),
                    "network_lost" to I18n.t("网络已断开"),
                    "network_on" to I18n.t("网络已连接"),
                    "user_input" to I18n.t("设备有输入"),
                    "record_duration" to I18n.t("录制时长达到"),
                ).forEach { (id, label) ->
                    val summary = when (id) {
                        "battery_low" -> "${settings.batteryLowPercent}%"
                        "battery_high" -> "${settings.batteryHighPercent}%"
                        "record_duration" ->
                            if (settings.recordDurationMin > 0) {
                                "${settings.recordDurationMin} " + I18n.t("分钟")
                            } else {
                                I18n.t("0 表示不触发")
                            }
                        "ping_lost", "ping_online" ->
                            if (settings.pingEnabled && settings.pingHost.isNotBlank()) {
                                settings.pingHost
                            } else {
                                I18n.t("未设置")
                            }
                        else -> null
                    }
                    AlertCheckRow(
                        label = label,
                        checked = id in settings.alertTriggers,
                        summary = summary,
                        onToggle = { on ->
                            val next = settings.alertTriggers.toMutableSet()
                            if (on) next += id else next -= id
                            scope.launch { repo.setAlertTriggers(next) }
                        },
                        onEdit = when (id) {
                            "battery_low", "battery_high", "record_duration" ->
                                ({ sysThresholdEditing = id })
                            "ping_lost", "ping_online" ->
                                ({ pingEditing = id })
                            else -> null
                        },
                    )
                }
                AlertCheckRow(
                    label = I18n.t("录制结束"),
                    checked = "record_stop" in settings.alertTriggers,
                    onToggle = { on ->
                        val next = settings.alertTriggers.toMutableSet()
                        if (on) next += "record_stop" else next -= "record_stop"
                        scope.launch { repo.setAlertTriggers(next) }
                    },
                )
            }
            Spacer(Modifier.height(16.dp))
            ColumnBlockHeader(I18n.t("就"), I18n.t("执行"))
            AlertBlock {
                AlertCheckRow(
                    label = I18n.t("系统通知"),
                    checked = "notification" in settings.alertActions,
                    summary = if (settings.notificationContent.isBlank())
                        I18n.t("内容：默认（{label} 触发 @ {time}）")
                    else I18n.t("内容：自定义（") + "${settings.notificationContent.take(10)}…）",
                    onToggle = { on ->
                        val next = settings.alertActions.toMutableSet()
                        if (on) next += "notification" else next -= "notification"
                        scope.launch { repo.setAlertActions(next) }
                    },
                    onEdit = { editingNotif = true },
                )
                AlertCheckRow(
                    label = I18n.t("闪光灯闪烁"),
                    checked = "flashlight" in settings.alertActions,
                    summary = if (settings.flashTimes == 0) I18n.t("闪烁次数：无限循环") else I18n.t("闪烁次数：") + "${settings.flashTimes}" + I18n.t(" 次"),
                    onToggle = { on ->
                        val next = settings.alertActions.toMutableSet()
                        if (on) next += "flashlight" else next -= "flashlight"
                        scope.launch { repo.setAlertActions(next) }
                    },
                    onEdit = { flashEditing = true },
                )
                Text(
                    text = I18n.t("说明：闪光灯闪耀期间将豁免由此产生的画面变化触发，避免与画面监测形成循环触发"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 6.dp),
                )
                var recOpen by remember { mutableStateOf(false) }
                Box {
                    AlertCheckRow(
                        label = I18n.t("播放音频"),
                        checked = "sound_record" in settings.alertActions,
                        summary = when {
                            "sound_record" !in settings.alertActions -> null
                            settings.soundSelected.isBlank() -> null
                            else -> I18n.t("文件：") + settings.soundSelected
                        },
                            onToggle = { on ->
                                val next = settings.alertActions.toMutableSet()
                                if (on) next += "sound_record" else next -= "sound_record"
                                scope.launch { repo.setAlertActions(next) }
                                if (on) recOpen = true
                            },
                        onEdit = { recOpen = true },
                    )
                    if (recOpen) {
                        SelectPopupDialog(
                            title = I18n.t("选择音频"),
                            items = buildList {
                                settings.soundFiles.sorted().forEach { name ->
                                    add(
                                        UpdatableItem(
                                            token = name,
                                            title = name,
                                            onDelete = {
                                                scope.launch {
                                                    kotlin.runCatching {
                                                        cn.oarc.sleepymonitor.utils.FileHelper.importAudioFile(context, name).delete()
                                                    }
                                                    repo.setSoundFiles(settings.soundFiles - name)
                                                    if (settings.soundSelected == name) repo.setSoundSelected("")
                                                }
                                                recOpen = false
                                            },
                                        ),
                                    )
                                }
                            },
                            selectedToken = settings.soundSelected,
                            onConfirm = { sel ->
                                scope.launch { repo.setSoundSelected(sel) }
                                recOpen = false
                            },
                            onDismiss = { recOpen = false },
                            onImport = {
                                recOpen = false
                                pickSound.launch(arrayOf("audio/*"))
                            },
                        )
                    }
                }
                var ringOpen by remember { mutableStateOf(false) }
                Box {
                    AlertCheckRow(
                        label = I18n.t("播放铃声"),
                        checked = "sound_ring" in settings.alertActions,
                        summary = if ("sound_ring" in settings.alertActions && settings.ringSelected.startsWith("sys:"))
                            I18n.t("系统音频（已选）")
                        else null,
                        onToggle = { on ->
                            val next = settings.alertActions.toMutableSet()
                            if (on) next += "sound_ring" else next -= "sound_ring"
                            scope.launch { repo.setAlertActions(next) }
                            if (on) ringOpen = true
                        },
                        onEdit = { ringOpen = true },
                    )
                    if (ringOpen) {
                        SelectPopupDialog(
                            title = I18n.t("选择铃声"),
                            items = buildList {
                                add(UpdatableItem("", I18n.t("默认闹铃（系统）")))
                                sysPresets.forEach { (title, token) ->
                                    add(UpdatableItem(token, title))
                                }
                            },
                            selectedToken = settings.ringSelected,
                            onConfirm = { sel ->
                                scope.launch { repo.setRingSelected(sel) }
                                ringOpen = false
                            },
                            onDismiss = { ringOpen = false },
                        )
                    }
                }
                listOf(
                    Triple("curl", I18n.t("curl/wget 请求"), I18n.t("向指定地址发起一次请求")),
                    Triple("sms", I18n.t("发送短信"), I18n.t("需要短信权限")),
                    Triple("call", I18n.t("拨打电话"), I18n.t("需要电话权限")),
                    Triple("end_record", I18n.t("结束录制"), I18n.t("立即停止当前录像")),
                    Triple("overlay", I18n.t("进入/退出黑屏"), I18n.t("需要悬浮窗权限")),
                    Triple("screen_light", I18n.t("屏幕亮度"), I18n.t("调整为指定亮度")),
                    Triple("wait", I18n.t("等待X秒"), I18n.t("等待指定秒数")),
                ).forEach { (id, label, desc) ->
                    AlertCheckRow(
                        label = label,
                        checked = id in settings.alertActions,
                        summary = desc,
                        onToggle = { on ->
                            val next = settings.alertActions.toMutableSet()
                            if (on) next += id else next -= id
                            scope.launch { repo.setAlertActions(next) }
                        },
                    )
                }
                AnimatedVisibility(
                    visible = "curl" in settings.alertActions,
                    enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                ) {
                    Column {
                        InputSubBlock(
                            I18n.t("curl 地址"),
                            settings.curlUrl,
                            { v -> scope.launch { repo.setCurlUrl(v) } },
                            "https://...",
                        )
                        SubRow(
                            title = I18n.t("curl测试"),
                            onClick = { curlTestOpen = true },
                        )
                    }
                }
                AnimatedVisibility(
                    visible = "sms" in settings.alertActions || "call" in settings.alertActions,
                    enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                ) {
                    InputSubBlock(
                        I18n.t("号码"),
                        settings.smsNumber,
                        { v -> scope.launch { repo.setSmsNumber(v) } },
                        "10086",
                    )
                }
                AnimatedVisibility(
                    visible = "wait" in settings.alertActions,
                    enter = expandVertically(tween(220)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
                ) {
                    InputSubBlock(
                        I18n.t("等待秒数"),
                        "${settings.alertWaitSeconds}",
                        { v ->
                            val n = v.toIntOrNull() ?: 5
                            scope.launch { repo.setAlertWaitSeconds(n.coerceIn(0, 3600)) }
                        },
                        "5",
                        numericOnly = true,
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    if (editingNotif) {
        NotificationContentDialog(
            content = settings.notificationContent,
            onSave = { text ->
                scope.launch { repo.setNotificationContent(text) }
                editingNotif = false
            },
            onDismiss = { editingNotif = false },
        )
    }
    if (flashEditing) {
        FlashlightSettingsDialog(
            times = settings.flashTimes,
            onSave = { t ->
                scope.launch { repo.setFlashTimes(t) }
                flashEditing = false
            },
            onDismiss = { flashEditing = false },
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
        ThresholdDialog(
            type = type,
            sens = curSens,
            durMs = curDur,
            onSave = { s, d ->
                scope.launch {
                    when (type) {
                        "motion" -> repo.setMotionThreshold(s, d)
                        "human" -> repo.setHumanThreshold(s, d)
                        "accel" -> repo.setAccelThreshold(s, d)
                        else -> repo.setAudioThreshold(s, d)
                    }
                }
                thresholdEditing = null
            },
            onDismiss = { thresholdEditing = null },
        )
    }
    if (curlTestOpen) {
        NetworkTestDialog(I18n.t("curl 测试"), settings.curlUrl, "curl") { curlTestOpen = false }
    }
    sysThresholdEditing?.let { type ->
        val current = when (type) {
            "battery_low" -> settings.batteryLowPercent
            "battery_high" -> settings.batteryHighPercent
            else -> settings.recordDurationMin
        }
        SystemThresholdDialog(
            type = type,
            value = current,
            onSave = { v ->
                scope.launch {
                    when (type) {
                        "battery_low" -> repo.setBatteryLowPercent(v)
                        "battery_high" -> repo.setBatteryHighPercent(v)
                        else -> repo.setRecordDurationMin(v)
                    }
                }
                sysThresholdEditing = null
            },
            onDismiss = { sysThresholdEditing = null },
        )
    }
    pingEditing?.let {
        PingTargetDialog(
            host = settings.pingHost,
            intervalSec = settings.pingIntervalSec,
            failCount = settings.pingFailCount,
            onSave = { host, interval, fails ->
                scope.launch {
                    repo.setPingHost(host)
                    repo.setPingIntervalSec(interval)
                    repo.setPingFailCount(fails)
                    repo.setPingEnabled(host.isNotBlank())
                }
                pingEditing = null
            },
            onDismiss = { pingEditing = null },
        )
    }
}

@Composable
private fun CountdownConfirmButton(
    seconds: Int = 10,
    onClick: () -> Unit,
) {
    var remaining by remember { mutableIntStateOf(seconds) }
    LaunchedEffect(Unit) {
        while (remaining > 0) {
            delay(1000L)
            remaining--
        }
    }
    TextButton(
        onClick = onClick,
        enabled = remaining <= 0,
    ) {
        Text(
            if (remaining > 0) {
                I18n.t("确认（%d秒）").format(remaining)
            } else {
                I18n.t("确认")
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
                    contentDescription = I18n.t("编辑阈值"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
@Composable
private fun ColumnBlockHeader(text: String, small: String? = null) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 26.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        if (small != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = small,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
    }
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
internal fun LabeledInputRow(
    title: String,
    desc: String,
    value: String,
    onValueChange: (String) -> Unit,
    numericOnly: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
            Text(
                desc,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .widthIn(min = 60.dp, max = 130.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = { v ->
                    onValueChange(if (numericOnly) v.filter(Char::isDigit) else v)
                },
                singleLine = true,
                textStyle = LocalTextStyle.current.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    textAlign = TextAlign.End,
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
internal fun SelectPopupDialog(
    title: String,
    items: List<UpdatableItem>,
    selectedToken: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    onImport: (() -> Unit)? = null,
) {
    var pending by remember { mutableStateOf(selectedToken) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                if (items.isEmpty()) {
                    Text(
                        I18n.t("没有音频文件"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .fillMaxWidth(),
                    ) {
                        items(items) { it ->
                            val isSel = it.token == pending
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { pending = it.token }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (isSel) "●" else "○",
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 18.sp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(it.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                if (it.onDelete != null) {
                                    IconButton(onClick = it.onDelete, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Filled.Delete, contentDescription = I18n.t("删除"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(pending) }) { Text(I18n.t("确定")) }
        },
        dismissButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onImport != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable(onClick = onImport)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FileUpload, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(I18n.t("导入"), color = MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp)
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                TextButton(onClick = onDismiss) { Text(I18n.t("取消")) }
            }
        },
    )
}

internal data class UpdatableItem(
    val token: String,
    val title: String,
    val onDelete: (() -> Unit)? = null,
)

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
                Icon(Icons.Filled.Delete, contentDescription = I18n.t("删除"), tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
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
        GroupSection(header = I18n.t("核心检测组件（随 APK 内置）")) {
            listOf(
                I18n.t("画面变化") to "motion",
                I18n.t("人形检测") to "human",
                I18n.t("音量超阈") to "audio",
                I18n.t("设备移动") to "accel",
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
                        Text(I18n.t("内置"), color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("检测扩展（按需下发）")) {
            Text(
                text = I18n.t("暂无可下载的检测扩展"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp,
                modifier = Modifier.padding(16.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}
internal fun queryAudioDisplayName(ctx: Context, uri: android.net.Uri): String? =
    runCatching {
        ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    }.getOrNull()

@Composable
private fun PermissionsGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
    val context = LocalContext.current
    // 从系统设置返回时刷新授权状态，避免「未授权/未加入白名单」提示残留
    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item(key = "notify-missing") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("在预览界面提醒权限缺失"), color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
                    Text(
                        I18n.t("开启后，监看界面底部会提示缺失的权限"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                    )
                }
                Switch(
                    checked = settings.notifyMissingPerm,
                    onCheckedChange = { v -> scope.launch { repo.setNotifyMissingPerm(v) } },
                )
            }
        }
        item(key = "perm-center-header") {
            Text(
                I18n.t("权限中心：逐项查看授权状态，点击可跳转到系统设置"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp),
            )
        }
        items(PermissionCenter.items) { item ->
            val granted = remember(item, refreshTick) { PermissionCenter.granted(context, item) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable {
                        runCatching { PermissionCenter.jump(context, item) }
                            .onFailure {
                                Toast.makeText(context, I18n.t("无法打开系统设置"), Toast.LENGTH_SHORT)
                                    .show()
                            }
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.label,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = when {
                            item.manualCheck && granted -> I18n.t("已开启（需在系统设置确认）")
                            granted -> I18n.t("已授权")
                            else -> I18n.t("未授权")
                        },
                        color = if (granted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        },
                        fontSize = 12.sp,
                    )
                }
            }
        }
        item(key = "battery-guide") {
            val whitelisted = remember(refreshTick) {
                val pm = context.getSystemService(android.os.PowerManager::class.java)
                pm != null && pm.isIgnoringBatteryOptimizations(context.packageName)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (whitelisted) {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                        },
                    )
                    .clickable {
                        runCatching {
                            cn.oarc.sleepymonitor.rule.ActionExecutors
                                .requestIgnoreBatteryOptimizations(context)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(I18n.t("电池优化白名单"), color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                    Text(
                        text = if (whitelisted) {
                            I18n.t("已加入白名单，后台录像更稳定")
                        } else {
                            I18n.t("未加入白名单，系统可能中断后台录像，点击加入")
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                    )
                }
            }
        }
    }
}


@Composable
private fun PlaybackGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = I18n.t("事件列表")) {
            DropdownSubRow(
                I18n.t("事件时间格式"),
                listOf(
                    Opt("relative", I18n.t("相对录制时间")),
                    Opt("h24", I18n.t("24 小时制")),
                    Opt("h12", I18n.t("12 小时制")),
                ),
                settings.eventTimeFormat,
            ) { v -> scope.launch { repo.setEventTimeFormat(v) } }
            SwitchSubRow(I18n.t("显示日期分隔"), settings.eventShowDate) { v ->
                scope.launch { repo.setEventShowDate(v) }
            }
            SwitchSubRow(I18n.t("显示类型图标"), settings.showEventTypeIcon) { v ->
                scope.launch { repo.setShowEventTypeIcon(v) }
            }
            SwitchSubRow(I18n.t("进度条显示事件区间"), settings.showEventRangesOnBar) { v ->
                scope.launch { repo.setShowEventRangesOnBar(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("播放")) {
            DropdownSubRow(
                I18n.t("默认倍速"),
                listOf(Opt("0.5", "0.5x"), Opt("1.0", "1.0x"), Opt("1.5", "1.5x"), Opt("2.0", "2.0x")),
                settings.defaultSpeed,
            ) { v -> scope.launch { repo.setDefaultSpeed(v) } }
            SwitchSubRow(I18n.t("自动播放"), settings.autoPlay) { v ->
                scope.launch { repo.setAutoPlay(v) }
            }
            SwitchSubRow(I18n.t("循环播放"), settings.loopPlayback) { v ->
                scope.launch { repo.setLoopPlayback(v) }
            }
            SwitchSubRow(I18n.t("记忆播放位置"), settings.rememberPosition) { v ->
                scope.launch { repo.setRememberPosition(v) }
            }
            SwitchSubRow(I18n.t("默认静音"), settings.defaultMuted) { v ->
                scope.launch { repo.setDefaultMuted(v) }
            }
            DropdownSubRow(
                I18n.t("快进/快退步长"),
                listOf(Opt("5", I18n.t("5 秒")), Opt("10", I18n.t("10 秒")), Opt("15", I18n.t("15 秒"))),
                settings.seekStepSec.toString(),
            ) { v -> scope.launch { repo.setSeekStepSec(v.toIntOrNull() ?: 5) } }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("顶部信息")) {
            SwitchSubRow(I18n.t("显示日期"), settings.topShowDate) { v ->
                scope.launch { repo.setTopShowDate(v) }
            }
            SwitchSubRow(I18n.t("显示位置"), settings.topShowLocation) { v ->
                scope.launch { repo.setTopShowLocation(v) }
            }
            SwitchSubRow(I18n.t("显示帧率"), settings.topShowFps) { v ->
                scope.launch { repo.setTopShowFps(v) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/** 项目地址（显示在「关于」顶部卡片，按需修改） */
private const val PROJECT_URL = "https://github.com/oarc/SleepyMonitor"

@Composable
private fun AboutGroupPage(settings: AppSettings, onOpenHelp: () -> Unit) {
    val context = LocalContext.current
    val pkgInfo = try {
        context.packageManager.getPackageInfo(context.packageName, 0)
    } catch (_: Exception) { null }
    val versionName = pkgInfo?.versionName ?: "--"
    val versionCode = pkgInfo?.let {
        androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(it)
    } ?: 0L
    val appName = runCatching {
        context.packageManager.getApplicationLabel(context.applicationInfo).toString()
    }.getOrDefault("Sleepy Monitor")
    val appIcon = remember(context) {
        runCatching {
            val d = androidx.core.content.ContextCompat.getDrawable(context, context.applicationInfo.icon)
            if (d == null) {
                null
            } else {
                val size = 144
                val bmp = android.graphics.Bitmap.createBitmap(
                    size, size, android.graphics.Bitmap.Config.ARGB_8888,
                )
                val canvas = android.graphics.Canvas(bmp)
                d.setBounds(0, 0, size, size)
                d.draw(canvas)
                bmp.asImageBitmap()
            }
        }.getOrNull()
    }
    fun openUrl(url: String) {
        runCatching {
            context.startActivity(
                android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)),
            )
        }
    }
    val items = listOf(
        Triple(I18n.t("反馈与建议"), "", false),
        Triple(I18n.t("导出日志"), "", false),
        Triple(I18n.t("帮助文档"), "", false),
        Triple(I18n.t("开源项目使用声明"), "", false),
        Triple(I18n.t("隐私政策/使用条款"), "", false),
    )
    fun openDoc(base: String, titleZh: String, titleEn: String) {
        context.startActivity(
            android.content.Intent(context, cn.oarc.sleepymonitor.ui.docs.DocActivity::class.java).apply {
                putExtra(cn.oarc.sleepymonitor.ui.docs.DocActivity.EXTRA_BASE, base)
                putExtra(cn.oarc.sleepymonitor.ui.docs.DocActivity.EXTRA_TITLE_ZH, titleZh)
                putExtra(cn.oarc.sleepymonitor.ui.docs.DocActivity.EXTRA_TITLE_EN, titleEn)
            },
        )
    }
    var docChoice by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        // 顶部大卡片：左侧图标，右侧名称 / 版本号 / 项目地址
        GroupSection(header = null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (appIcon != null) {
                    Image(
                        bitmap = appIcon,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                } else {
                    Icon(
                        Icons.Filled.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appName,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "$versionName ($versionCode)",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = PROJECT_URL,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable { openUrl(PROJECT_URL) },
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        items.forEach { (title, summary, chevron) ->
            GroupSection(header = null) {
                SubRow(
                    title,
                    summary = summary.ifEmpty { null },
                    showChevron = chevron,
                    onClick = when (title) {
                        I18n.t("帮助文档") -> onOpenHelp
                        I18n.t("开源项目使用声明") -> {
                            {
                                openDoc(
                                    "licenses",
                                    I18n.t("开源项目使用声明"),
                                    I18n.t("Open-source notices"),
                                )
                            }
                        }
                        I18n.t("隐私政策/使用条款") -> {
                            { docChoice = true }
                        }
                        else -> null
                    },
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        Spacer(Modifier.height(24.dp))
    }
    if (docChoice) {
        AlertDialog(
            onDismissRequest = { docChoice = false },
            title = { Text(I18n.t("隐私政策/使用条款")) },
            text = {
                Column {
                    TextButton(onClick = {
                        docChoice = false
                        openDoc("privacy", I18n.t("隐私政策"), I18n.t("Privacy Policy"))
                    }) { Text(I18n.t("查看完整隐私政策")) }
                    TextButton(onClick = {
                        docChoice = false
                        openDoc("terms", I18n.t("使用条款"), I18n.t("Terms of Service"))
                    }) { Text(I18n.t("查看完整使用条款")) }
                }
            },
            confirmButton = {
                TextButton(onClick = { docChoice = false }) { Text(I18n.t("取消")) }
            },
        )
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = I18n.t("功能可能不稳定，必要时手动清空App数据"),
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontSize = 13.sp,
                lineHeight = 17.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        GroupSection(header = null) {
            SwitchSubRow(I18n.t("高级设置"), settings.advancedEnabled) { v ->
                scope.launch { repo.setAdvancedEnabled(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("rtmp推流")) {
            SwitchSubRow(I18n.t("rtmp推流"), settings.rtmpEnabled) { v ->
                scope.launch { repo.setRtmpEnabled(v) }
            }
            InputSubBlock(I18n.t("rtmp推流地址"), settings.rtmpUrl, { v ->
                scope.launch { repo.setRtmpUrl(v) }
            }, "rtmp://...")
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = I18n.t("自动化相关")) {
            SwitchSubRow(I18n.t("计时器系统I/O"), settings.timersEnabled) { v ->
                if (v) pendingToggle = "timers"
                else scope.launch { repo.setTimersEnabled(false) }
            }
            SwitchSubRow(I18n.t("变量系统I/O"), settings.variablesEnabled) { v ->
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
                Text(I18n.t("进入调试模式"), fontSize = 16.sp)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    if (pendingToggle != null) {
        AlertDialog(
            onDismissRequest = { pendingToggle = null },
            title = { Text(I18n.t("警告")) },
            text = {
                Text(I18n.t("开启自动化相关功能可能带来隐私与安全风险，请确认已充分了解后果。确定要开启吗？"))
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = pendingToggle
                    if (t == "timers") scope.launch { repo.setTimersEnabled(true) }
                    if (t == "variables") scope.launch { repo.setVariablesEnabled(true) }
                    pendingToggle = null
                }) { Text(I18n.t("确定")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingToggle = null }) { Text(I18n.t("取消")) }
            },
        )
    }
}

@Composable
private fun RealTimeTestDialog(
    type: String,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    var value by remember { mutableStateOf(0.0) }
    var running by remember { mutableStateOf(false) }
    var accelMag by remember { mutableStateOf(0.0) }
    var gyroMag by remember { mutableStateOf(0.0) }
    val manager = remember { ctx.getSystemService(android.content.Context.SENSOR_SERVICE) as? android.hardware.SensorManager }
    val listener = remember {
        object : android.hardware.SensorEventListener {
            override fun onSensorChanged(event: android.hardware.SensorEvent) {
                val mag = kotlin.math.sqrt(
                    event.values[0] * event.values[0] + event.values[1] * event.values[1] + event.values[2] * event.values[2],
                )
                if (event.sensor.type == android.hardware.Sensor.TYPE_ACCELEROMETER) {
                    accelMag = mag.toDouble()
                } else {
                    gyroMag = mag.toDouble()
                }
            }
            override fun onAccuracyChanged(sensor: android.hardware.Sensor?, accuracy: Int) = Unit
        }
    }
    val listenerRef = remember { mutableStateOf<Any?>(null) }
    DisposableEffect(type) {
        if (type == "audio") {
            val m = AudioMonitor(
                thresholdDb = 0.0,
                cooldownMs = 100L,
                onLevel = { value = it },
            )
            running = m.start(ctx)
            listenerRef.value = m
        } else if (type == "gyro") {
            val gyro = manager?.getDefaultSensor(android.hardware.Sensor.TYPE_GYROSCOPE)
            running = gyro != null && manager?.registerListener(listener, gyro, android.hardware.SensorManager.SENSOR_DELAY_GAME) == true
        } else {
            val accel = manager?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER)
            running = accel != null && manager?.registerListener(listener, accel, android.hardware.SensorManager.SENSOR_DELAY_GAME) == true
        }
        onDispose {
            if (type == "audio") {
                when (val m = listenerRef.value) {
                    is AudioMonitor -> m.stop()
                    else -> {}
                }
            } else {
                manager?.unregisterListener(listener)
            }
            listenerRef.value = null
        }
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (type == "audio") I18n.t("分贝监测测试") else if (type == "gyro") I18n.t("陀螺仪测试") else I18n.t("加速度计测试")) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (type == "audio") {
                    Text(
                        text = "%.2f dB".format(value),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else if (type == "gyro") {
                    Text(
                        text = "%.3f rad/s".format(gyroMag),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                    )
                } else {
                    Text(
                        text = "%.3f m/s²".format(accelMag),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = if (running) I18n.t("实时采集中…") else I18n.t("无法启动采样（缺少传感器/权限）"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onClose) { Text(I18n.t("关闭")) }
        },
    )
}


@Composable
private fun PingTestDialog(
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf("") }
    var testing by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!testing) onClose() },
        title = { Text(I18n.t("Ping测试"), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    singleLine = true,
                    placeholder = { Text(I18n.t("输入网址或地址")) },
                    shape = RoundedCornerShape(12.dp),
                    colors = longTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = I18n.t("点击下方[测试]将发送3次ping"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !testing && host.isNotBlank(),
                onClick = {
                    scope.launch {
                        testing = true
                        val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            runPing(host.trim())
                        }
                        testing = false
                        Toast.makeText(context, result, Toast.LENGTH_SHORT).show()
                    }
                },
            ) { Text(if (testing) I18n.t("测试中…") else I18n.t("测试")) }
        },
        dismissButton = {
            TextButton(enabled = !testing, onClick = onClose) { Text(I18n.t("取消")) }
        },
    )
}

private data class PingOutcome(val success: Int, val avgMs: String)

private fun runPing(host: String): String {
    return try {
        val process = java.lang.Runtime.getRuntime().exec(arrayOf("ping", "-c", "3", host))
        val text = process.inputStream.bufferedReader().readText()
        process.waitFor()
        // 成功行：形如 "64 bytes from ... : icmp_seq=0 ttl=.. time=12.3 ms"
        val success = text.lineSequence().count { it.contains("bytes from") && it.contains("time=") }
        // 平均延迟：Android toolbox ping 输出 "rtt min/avg/max/mdev = a/b/c/d ms"
        val avg = Regex("(?:rtt|round-trip)\\s+min/avg/max[^=]*=\\s*[0-9.]+/([0-9.]+)/", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.getOrNull(1)
            ?: Regex("avg\\s*=\\s*([0-9]+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
                .find(text)?.groupValues?.getOrNull(1)
        if (success >= 1) {
            I18n.t("成功率") + " $success/3" + I18n.t("，平均延迟 ") + "${avg ?: "—"} ms"
        } else {
            I18n.t("成功率 0/3，无法连通") + " $host"
        }
    } catch (e: Exception) {
        I18n.t("ping失败：") + "${e.message}"
    }
}


@Composable
private fun NetworkTestDialog(
    title: String,
    initialHost: String,
    kind: String,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf(initialHost) }
    var started by remember { mutableStateOf(false) }
    val lines = remember { mutableStateListOf<String>() }
    val listState = rememberLazyListState()
    AlertDialog(
        onDismissRequest = { if (!started) onClose() },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it },
                    singleLine = true,
                    placeholder = { Text(I18n.t("地址栏（从）")) },
                    shape = RoundedCornerShape(12.dp),
                    colors = longTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    I18n.t("返回值（滚动内容，记录到 cache 日志）："),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.height(4.dp))
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .heightIn(max = 220.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    items(lines.size) { i ->
                        Text(
                            lines[i],
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.sp,
                            lineHeight = 15.sp,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = host.isNotBlank(),
                onClick = {
                    started = !started
                    if (started) {
                        val h = host.trim()
                        scope.launch {
                            while (started) {
                                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                    runNetTest(kind, h)
                                }
                                lines.add(result)
                                appendToCacheLog(context, "$title $h $result")
                                runCatching { listState.scrollToItem(lines.size - 1) }
                                delay(if (kind == "curl") 1500 else 2000)
                            }
                        }
                    }
                },
            ) { Text(if (started) I18n.t("停止") else I18n.t("开始")) }
        },
        dismissButton = {
            TextButton(
                enabled = !started,
                onClick = onClose,
            ) { Text(I18n.t("退出")) }
        },
    )
}

private fun runNetTest(kind: String, host: String): String {
    return runCatching {
        val cmd = if (kind == "curl") {
            arrayOf("curl", "-s", "-m", "5", host)
        } else {
            arrayOf("ping", "-c", "1", host)
        }
        val proc = Runtime.getRuntime().exec(cmd)
        val text = proc.inputStream.bufferedReader().readText()
        proc.destroy()
        if (kind == "curl") {
            if (text.isBlank()) I18n.t("curl: 无响应") else text.take(120)
        } else {
            text.lineSequence()
                .firstOrNull { it.contains("bytes from") || it.contains("time=") }
                ?.take(120) ?: I18n.t("ping: 无法解析（网络异常）")
        }
    }.getOrElse { I18n.t("错误: ") + "${it.message}" }
}

private fun appendToCacheLog(context: android.content.Context, line: String) {
    runCatching {
        val dir = File(context.cacheDir, "logs").apply { mkdirs() }
        File(dir, "net_test.log").appendText(line + "\n")
    }
}


private fun clearCache(context: android.content.Context): Long {
    var total = 0L
    fun deleteRecursively(dir: java.io.File) {
        dir.walkTopDown().forEach { f ->
            runCatching {
                if (f.isFile) {
                    total += f.length()
                    f.delete()
                } else {
                    f.delete()
                }
            }
        }
    }
    runCatching { deleteRecursively(java.io.File(context.cacheDir, "logs")) }
    runCatching {
        File(context.cacheDir, "record_parse.log")?.takeIf { it.exists() }?.let {
            total += it.length(); it.delete()
        }
    }
    val mb = total / (1024.0 * 1024.0)
    return if (mb >= 1.0) "%.1f".format(mb).toDouble().toLong().coerceAtLeast(0) else 0L
}
