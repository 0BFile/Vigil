package cn.oarc.sleepymonitor.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.SettingsRepository
import kotlinx.coroutines.launch

private val PERMISSION_ITEMS = listOf(
    "摄像头权限" to Manifest.permission.CAMERA,
    "麦克风权限" to Manifest.permission.RECORD_AUDIO,
    "相册权限" to Manifest.permission.READ_MEDIA_VIDEO,
    "通知权限" to Manifest.permission.POST_NOTIFICATIONS,
    "粗略位置" to Manifest.permission.ACCESS_COARSE_LOCATION,
    "详细位置" to Manifest.permission.ACCESS_FINE_LOCATION,
)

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

    if (openGroup != null) {
        val group = SETTINGS_GROUPS.first { it.title == openGroup }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { openGroup = null }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                }
                Text(group.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, modifier = Modifier.weight(1f))
            }
            when (group.title) {
                "通用与界面设置" -> GeneralGroupPage(repo, scope, settings)
                "画面与音频采样设置" -> SamplingGroupPage(repo, scope, settings)
                "监测设置" -> MonitorGroupPage(repo, scope, settings)
                "录制设置" -> RecordGroupPage(repo, scope, settings)
                "系统权限设置" -> PermissionsGroupPage()
                "关于" -> AboutGroupPage()
                "实验性设置" -> ExperimentalGroupPage(repo, scope, settings, onEnterDebug = onEnterDebug)
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("设置", color = MaterialTheme.colorScheme.onSurface, fontSize = 32.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = { /* 帮助占位 */ }) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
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
                        .clickable { openGroup = group.title }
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
private fun GeneralGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        GroupSection(header = null) {
            DropdownSubRow(
                title = "语言",
                options = listOf(Opt("system", "跟随系统"), Opt("zh", "简体中文"), Opt("en", "English")),
                selectedValue = settings.language,
                onSelect = { v -> scope.launch { repo.setLanguage(v) } },
            )
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = null) {
            ToggleGroupBlock(
                title = "深色模式",
                options = listOf(Opt("auto", "自动"), Opt("light", "总白"), Opt("dark", "总黑")),
                selectedValue = settings.darkMode,
                onSelect = { v -> scope.launch { repo.setDarkMode(v) } },
            )
            SwitchSubRow(
                title = "监测时启用全屏黑色遮罩",
                checked = settings.blackOverlay,
                onCheckedChange = { v -> scope.launch { repo.setBlackOverlay(v) } },
            )
            Text(
                text = "请知悉：开启后摄像头画面将被完全遮蔽。在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。",
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Spacer(Modifier.height(8.dp))
            ToggleGroupBlock(
                title = "生物识别",
                options = listOf(Opt("app", "打开App时"), Opt("sh", "打开设置或历史记录时"), Opt("never", "从不")),
                selectedValue = settings.biometric,
                onSelect = { v -> scope.launch { repo.setBiometric(v) } },
            )
            ToggleGroupBlock(
                title = "接入电源提示",
                options = listOf(Opt("app_start", "启动App时"), Opt("start", "开始时"), Opt("never", "从不")),
                selectedValue = settings.powerPrompt,
                onSelect = { v -> scope.launch { repo.setPowerPrompt(v) } },
            )
            ToggleGroupBlock(
                title = "使用唤醒锁",
                options = listOf(Opt("recording", "录制时"), Opt("always", "总是"), Opt("never", "从不")),
                selectedValue = settings.wakeLock,
                onSelect = { v -> scope.launch { repo.setWakeLock(v) } },
            )
            DropdownSubRow(
                title = "系统锁定后App行为",
                options = listOf(Opt("save_exit", "保存并退出"), Opt("stop_only", "仅结束"), Opt("background", "进入后台"), Opt("keep", "保持")),
                selectedValue = settings.lockBehavior,
                onSelect = { v -> scope.launch { repo.setLockBehavior(v) } },
            )
            SubRow("后台保活引导")
        }
    }
}

@Composable
private fun SamplingGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
) {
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
            InputSubBlock("帧率范围", "${settings.fpsMin} - ${settings.fpsMax}", { _ -> }, "Min - Max")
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = "画面监测设置") {
            SubRow("监测画面范围")
            DropdownSubRow("分辨率", listOf(Opt("full", "全"), Opt("1080p", "1080p"), Opt("720p", "720p")), "full") { _ -> }
            InputSubBlock("抽帧", "${settings.frameSkipNormal}", { v ->
                scope.launch { repo.setFrameSkipNormal(v.toIntOrNull() ?: 6) }
            }, "每X个画面只取1个", numericOnly = true)
            SubRow("识别触发测试")
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "音频监测设置") {
            SubRow("分贝触发测试")
            SubRow("识别触发测试")
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "其他监测设置") {
            InputSubBlock("curl保活间隔(s)", "", { _ -> }, "允许1位小数")
            SubRow("ping测试")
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
) {
    var storagePath by remember { mutableStateOf(settings.videoStoragePath) }
    var namingPattern by remember { mutableStateOf(settings.namingPattern) }
    var segmentMinutes by remember { mutableIntStateOf(settings.segmentMinutes) }
    var maxMinutes by remember { mutableIntStateOf(settings.maxRecordMinutes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        GroupSection(header = null) {
            DropdownSubRow(
                "录制开关",
                listOf(Opt("all", "全部"), Opt("video_only", "仅视频"), Opt("audio_only", "仅音频"), Opt("off", "关闭")),
                settings.alertMode.takeIf { it != "global" } ?: "all",
            ) { _ -> }
            SubRow("隐藏相册(.nomedia)")
            SubRow("按每次开始分文件夹保存")
            SubRow("声音视频分开保存")
            SubRow("文件命名方式")
            DropdownSubRow("保存分辨率", listOf(Opt("same", "同采样画面"), Opt("1080p", "1080p"), Opt("720p", "720p")), "same") { _ -> }
            DropdownSubRow("时间水印", listOf(Opt("none", "不启用"), Opt("overlay", "叠加在画面"), Opt("outside_white", "白底黑字"), Opt("outside_black", "黑底白字")), settings.watermark) { v ->
                scope.launch { repo.setWatermark(v) }
            }
            SwitchSubRow("记录事件log", settings.eventLogEnabled) { v ->
                scope.launch { repo.setEventLogEnabled(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = "存储与分片") {
            InputSubBlock("文件存储位置", storagePath, { storagePath = it }, "/storage/emulated/0/...")
            InputSubBlock("文件命名方式", namingPattern, { namingPattern = it }, "yyyyMMdd_HHmm")
            InputSubBlock("每X分钟分片", "$segmentMinutes", { v ->
                segmentMinutes = v.toIntOrNull() ?: 0
                scope.launch { repo.setSegmentMinutes(segmentMinutes) }
            }, "0表示不分片", numericOnly = true)
            InputSubBlock("最长录制时间(分钟)", "$maxMinutes", { v ->
                maxMinutes = v.toIntOrNull() ?: 0
                scope.launch { repo.setMaxRecordMinutes(maxMinutes) }
            }, "整数，单位分钟", numericOnly = true)
            InputSubBlock("循环录制覆盖设置(GB)", "", { _ -> }, "按占用空间大小")
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PermissionsGroupPage() {
    val context = LocalContext.current
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(PERMISSION_ITEMS) { (label, permission) ->
            val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            Row(
                modifier = Modifier
                    .fillMaxWidth()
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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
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

    Column(modifier = Modifier.fillMaxSize()) {
        SubRow("版本号", summary = versionName, showChevron = false)
        SubRow("项目地址")
        SubRow("反馈与建议")
        SubRow("导出日志")
        SubRow("帮助文档")
        SubRow("开源项目使用声明")
        SubRow("隐私政策/使用条款")
    }
}

@Composable
private fun ExperimentalGroupPage(
    repo: SettingsRepository,
    scope: kotlinx.coroutines.CoroutineScope,
    settings: AppSettings,
    onEnterDebug: () -> Unit,
) {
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
                scope.launch { repo.setTimersEnabled(v) }
            }
            SwitchSubRow("变量系统I/O", settings.variablesEnabled) { v ->
                scope.launch { repo.setVariablesEnabled(v) }
            }
        }
        Spacer(Modifier.height(12.dp))
        GroupSection(header = null) {
            SwitchSubRow("以调试模式开始", settings.debugStart) { v ->
                scope.launch { repo.setDebugStart(v) }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}