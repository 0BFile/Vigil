package cn.oarc.sleepymonitor.ui.settings

import android.Manifest
import android.content.Intent
import android.content.res.Configuration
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
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Rocket
import androidx.compose.material.icons.filled.ScreenLockPortrait
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.ui.overlay.OverlayLauncher
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { SettingsRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val settings by repo.settings.collectAsState(initial = AppSettings())

    var query by remember { mutableStateOf("") }
    var openGroup by remember { mutableStateOf<String?>(null) }
    var showLegalDialog by remember { mutableStateOf(false) }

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
            if (group.title == "系统权限设置") {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(PERMISSION_ITEMS) { (label, permission) ->
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            permission,
                        ) == PackageManager.PERMISSION_GRANTED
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
                            Text(
                                text = if (granted) "已授权" else "未授权",
                                color = if (granted) Color(0xFF4CAF50) else Color(0xFFE57373),
                                fontSize = 14.sp,
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Spacer(Modifier.height(4.dp))
                    group.children.forEach { label ->
                        when {
                            group.title == "通用与界面设置" && label == "语言" ->
                                DropdownSubRow(
                                    title = label,
                                    options = listOf(
                                        Opt("system", "跟随系统"),
                                        Opt("zh", "简体中文"),
                                        Opt("en", "English"),
                                    ),
                                    selectedValue = settings.language,
                                    onSelect = { lang -> scope.launch { repo.setLanguage(lang) } },
                                )
                            group.title == "通用与界面设置" && label == "深色模式" ->
                                DropdownSubRow(
                                    title = label,
                                    options = listOf(Opt("auto", "自动"), Opt("light", "总白"), Opt("dark", "总黑")),
                                    selectedValue = settings.darkMode,
                                    onSelect = { mode -> scope.launch { repo.setDarkMode(mode) } },
                                )
                            group.title == "通用与界面设置" && label == "生物识别" ->
                                DropdownSubRow(
                                    title = label,
                                    options = listOf(Opt("app", "打开App时"), Opt("settings_history", "打开设置或历史记录时"), Opt("never", "从不")),
                                    selectedValue = settings.biometric,
                                    onSelect = { bio -> scope.launch { repo.setBiometric(bio) } },
                                )
                            group.title == "通用与界面设置" && label == "接入电源提示" ->
                                DropdownSubRow(
                                    title = label,
                                    options = listOf(Opt("app_start", "启动App时"), Opt("start", "开始时"), Opt("never", "从不")),
                                    selectedValue = settings.powerPrompt,
                                    onSelect = { pp -> scope.launch { repo.setPowerPrompt(pp) } },
                                )
                            group.title == "通用与界面设置" && label == "使用唤醒锁" ->
                                DropdownSubRow(
                                    title = label,
                                    options = listOf(Opt("recording", "录制时"), Opt("always", "总是"), Opt("never", "从不")),
                                    selectedValue = settings.wakeLock,
                                    onSelect = { wl -> scope.launch { repo.setWakeLock(wl) } },
                                )
                            group.title == "监测设置" && label == "识别触发测试" ->
                                SubRow(
                                    title = label,
                                    summary = "模拟触发：拉起浮窗弹卡（v0.1.1）",
                                    showChevron = false,
                                    onClick = { OverlayLauncher.launch(context) },
                                )
                            else -> StubRow(label = label)
                        }
                    }
                    if (group.title == "通用与界面设置") {
                        SwitchSubRow(
                            title = "监测时启用全屏黑色遮罩",
                            checked = settings.blackOverlay,
                            onCheckedChange = { bo ->
                                if (bo) {
                                    showLegalDialog = true
                                } else {
                                    scope.launch { repo.setBlackOverlay(false) }
                                }
                            },
                        )
                        Text(
                            text = "在他人不知情的情况下进行录像可能违反当地法律，请确保您的使用场景已获得相关人员的知情同意。因不当使用产生的法律责任由您自行承担。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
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
            Text(
                text = "设置",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 32.sp,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { /* 帮助文档占位 */ }) {
                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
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
                        .clickable {
                            query = ""
                            openGroup = group.title
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            group.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(group.title, color = MaterialTheme.colorScheme.onSurface, fontSize = 17.sp, modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Filled.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    )
                }
            }
        }
    }
}

private val PERMISSION_ITEMS = listOf(
    "摄像头权限" to Manifest.permission.CAMERA,
    "麦克风权限" to Manifest.permission.RECORD_AUDIO,
    "相册权限" to Manifest.permission.READ_MEDIA_VIDEO,
    "通知权限" to Manifest.permission.POST_NOTIFICATIONS,
    "粗略位置" to Manifest.permission.ACCESS_COARSE_LOCATION,
    "详细位置" to Manifest.permission.ACCESS_FINE_LOCATION,
)

@Composable
private fun StubRow(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
