package cn.oarc.sleepymonitor.ui.onboarding

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.ui.theme.SleepyMonitorTheme
import cn.oarc.sleepymonitor.ui.theme.PredictiveBackScale
import kotlinx.coroutines.launch

private val PERMISSIONS = arrayOf(
    android.Manifest.permission.CAMERA,
    android.Manifest.permission.RECORD_AUDIO,
    android.Manifest.permission.READ_MEDIA_VIDEO,
    android.Manifest.permission.READ_MEDIA_AUDIO,
    android.Manifest.permission.ACCESS_FINE_LOCATION,
    android.Manifest.permission.ACCESS_COARSE_LOCATION,
    android.Manifest.permission.POST_NOTIFICATIONS,
)

private const val PAGE_WELCOME = 0
private const val PAGE_PRIVACY = 1
private const val PAGE_PERMISSIONS = 2
private const val PAGE_TRIGGERS = 3
private const val PAGE_ACTIONS = 4
private const val PAGE_OTHER = 5

private val TitleInk = Color(0xFF1C1B1F)
private val BodyInk = Color(0xFF49454F)

class OnboardingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val controller = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
        controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        val repo = SettingsRepository(applicationContext)
        setContent {
            SleepyMonitorTheme {
                OnboardingFlow(repo)
            }
        }
    }
}

@Composable
private fun OnboardingFlow(repo: SettingsRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by repo.settings.collectAsState(initial = AppSettings())
    LaunchedEffect(settings.language) {
        I18n.language = settings.language
    }
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "--"
    }

    var page by remember { mutableStateOf(PAGE_WELCOME) }
    var guideMode by remember { mutableStateOf(true) }
    var docAsset by remember { mutableStateOf<String?>(null) }

    PredictiveBackScale(
        enabled = docAsset == null && page > PAGE_WELCOME,
        onBack = {
            page = when (page) {
                PAGE_ACTIONS -> PAGE_TRIGGERS
                PAGE_OTHER -> PAGE_ACTIONS
                else -> PAGE_PRIVACY
            }
        },
    ) { navModifier ->
    Box(modifier = navModifier.fillMaxSize()) {
    PageScaffold {
        when (page) {
            PAGE_WELCOME -> WelcomePage(
                versionName = versionName,
                onSkip = { guideMode = false; page = PAGE_PRIVACY },
                onNext = { guideMode = true; page = PAGE_PRIVACY },
            )
            PAGE_PRIVACY -> PrivacyPage(
                onOpenDoc = { docAsset = it },
                // 无论是否跳过引导，都先经过权限页
                onAgree = { page = PAGE_PERMISSIONS },
            )
            PAGE_PERMISSIONS -> PermissionsPage(
                onDone = {
                    if (guideMode) page = PAGE_TRIGGERS else scope.launch {
                        repo.setOnboardingDone(true); (context as Activity).finish()
                    }
                },
            )
            PAGE_TRIGGERS -> TriggersPage(
                selected = settings.alertTriggers,
                onSaveAndNext = { sel -> scope.launch { repo.setAlertTriggers(sel); page = PAGE_ACTIONS } },
            )
            PAGE_ACTIONS -> ActionsPage(
                selected = settings.alertActions,
                onSaveAndNext = { sel -> scope.launch { repo.setAlertActions(sel); page = PAGE_OTHER } },
            )
            PAGE_OTHER -> OtherIntroPage(
                onComplete = {
                    scope.launch { repo.setOnboardingDone(true); (context as Activity).finish() }
                },
            )
        }
    }
    }
    }

    docAsset?.let { asset ->
        PredictiveBackScale(
            enabled = true,
            onBack = { docAsset = null },
        ) { navModifier ->
        Box(modifier = navModifier.fillMaxSize()) {
            DocViewer(assetName = asset, onClose = { docAsset = null })
        }
        }
    }
}

@Composable
private fun PageScaffold(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            // 横屏时限制内容宽度并居中，竖屏保持原样
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 720.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun WelcomePage(versionName: String, onSkip: () -> Unit, onNext: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(Modifier.height(32.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Sleepy Monitor",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "v$versionName",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = I18n.t("将闲置手机变为智能看门狗，实时监测摄像头画面变化、声音异常及设备移动，并在触发条件满足时执行告警和录制操作。本应用的核心功能均在设备本地运行，不依赖云端服务。"),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                fontSize = 15.sp,
                lineHeight = 22.sp,
            )
            Spacer(Modifier.height(20.dp))
            NoticeCard(
                icon = Icons.Filled.Lightbulb,
                containerBg = Color(0xFFFFF0DC),
                chipBg = Color(0xFFFFDDB3),
                iconTint = Color(0xFFEF6C00),
                title = I18n.t("提示"),
                body = I18n.t("为了优化存储空间与手机负载，录制时会压缩帧率。"),
            )
            Spacer(Modifier.height(14.dp))
            NoticeCard(
                icon = Icons.Filled.WarningAmber,
                containerBg = Color(0xFFFBE4E4),
                chipBg = Color(0xFFF7CFCF),
                iconTint = Color(0xFFC62828),
                title = I18n.t("警告"),
                body = I18n.t("本应用仅供在您拥有合法使用权的场所使用，请确保监控行为符合当地法律法规。\n严禁用于偷拍、偷录或任何侵犯他人隐私的非法目的。\n您需要自行承担因违规使用本应用而产生的法律责任。"),
            )
        }
        Spacer(Modifier.height(16.dp))
        NavButton(
            text = I18n.t("快速开始"),
            icon = Icons.Filled.KeyboardDoubleArrowRight,
            outlined = true,
            onClick = onSkip,
        )
        Spacer(Modifier.height(12.dp))
        NavButton(
            text = I18n.t("下一步"),
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            outlined = false,
            onClick = onNext,
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun NavButton(text: String, icon: ImageVector, outlined: Boolean, onClick: () -> Unit) {
    if (outlined) {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(50),
                ),
        ) {
            Text(text, fontSize = 16.sp)
            Spacer(Modifier.width(6.dp))
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    } else {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(text, fontSize = 16.sp)
            Spacer(Modifier.width(6.dp))
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun NoticeCard(
    icon: ImageVector,
    containerBg: Color,
    chipBg: Color,
    iconTint: Color,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(containerBg)
            .padding(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(chipBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(title, color = TitleInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                body,
                color = BodyInk,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun PrivacyPage(onOpenDoc: (String) -> Unit, onAgree: () -> Unit) {
    var consent by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(
            text = I18n.t("法律声明与使用须知"),
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = I18n.t("Sleepy Monitor 是一款 Android 设备监控工具，请在使用前仔细阅读以下条款：\n\n") +
                    I18n.t("1. 本应用仅供在您拥有合法使用权的场所使用。您有责任确保监控行为符合当地法律法规。\n\n") +
                    I18n.t("2. 请勿将本应用用于侵犯他人隐私、偷拍偷录或其他任何非法目的。\n\n") +
                    I18n.t("3. 所有数据均在设备本地处理，本应用不收集、不上传您的任何个人信息。\n\n") +
                    I18n.t("4. 录制过程中，视频/音频文件将保存在您的设备本地相册中，请注意保管。\n\n") +
                    I18n.t("5. 如因违反上述条款或法律法规使用本应用而产生的法律纠纷，由用户自行承担全部责任。"),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                fontSize = 14.sp,
                lineHeight = 21.sp,
            )
            Spacer(Modifier.height(14.dp))
            DocLink(I18n.t("查看完整《隐私政策》")) { onOpenDoc(localizeDoc("privacy")) }
            DocLink(I18n.t("查看完整《用户协议》")) { onOpenDoc(localizeDoc("terms")) }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = consent, onCheckedChange = { consent = it })
                Text(
                    text = I18n.t("我已阅读并同意上述条款，并确认已年满 18 周岁。"),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = onAgree,
            enabled = consent,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(I18n.t("同意并继续"), fontSize = 16.sp)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun DocLink(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
    )
}

@Composable
private fun PermissionsPage(onDone: () -> Unit) {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { onDone() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(I18n.t("权限"), color = MaterialTheme.colorScheme.onSurface, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        PermissionCard(Icons.Filled.PhotoCamera, I18n.t("摄像头"), I18n.t("用于实时画面预览、变化监测与视频录制"))
        PermissionCard(Icons.Filled.Mic, I18n.t("麦克风"), I18n.t("用于环境声音异常与音量监测"))
        PermissionCard(Icons.Filled.LocationOn, I18n.t("位置信息"), I18n.t("用于显示设备位置及录制水印（可选）"))
        PermissionCard(Icons.Filled.Notifications, I18n.t("通知"), I18n.t("用于告警通知与前台服务常驻提醒"))
        Spacer(Modifier.weight(1f))
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onDone,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text(I18n.t("跳过"), fontSize = 15.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Filled.KeyboardDoubleArrowRight, contentDescription = null, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = { launcher.launch(PERMISSIONS) },
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Text(I18n.t("下一步"), fontSize = 15.sp)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun PermissionCard(icon: ImageVector, title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(desc, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun TriggersPage(selected: Set<String>, onSaveAndNext: (Set<String>) -> Unit) {
    var picked by remember { mutableStateOf(selected) }
    MultiSelectPage(
        title = I18n.t("基础设置 · 告警触发项（全局）"),
        subtitle = I18n.t("选择满足哪些条件时执行告警，可随时在设置中修改。"),
        options = listOf(
            Triple("motion", I18n.t("画面变动"), I18n.t("检测到摄像头画面发生变化")),
            Triple("human", I18n.t("有人出现"), I18n.t("识别到人形目标")),
            Triple("sound", I18n.t("声音异常"), I18n.t("检测到环境声音异常")),
            Triple("volume", I18n.t("音量过高"), I18n.t("环境分贝超过设定阈值")),
        ),
        picked = picked,
        onToggle = { key -> picked = if (key in picked) picked - key else picked + key },
        onNext = { onSaveAndNext(picked) },
    )
}

@Composable
private fun ActionsPage(selected: Set<String>, onSaveAndNext: (Set<String>) -> Unit) {
    var picked by remember { mutableStateOf(selected) }
    MultiSelectPage(
        title = I18n.t("基础设置 · 告警方式（全局）"),
        subtitle = I18n.t("选择触发后执行的告警动作，可随时在设置中修改。"),
        options = listOf(
            Triple("notification", I18n.t("应用通知"), I18n.t("弹出高优先级告警通知")),
            Triple("flashlight", I18n.t("闪光灯"), I18n.t("闪烁闪光灯进行现场警示")),
            Triple("playsound", I18n.t("播放录音"), I18n.t("播放预先录制的警告音频")),
        ),
        picked = picked,
        onToggle = { key -> picked = if (key in picked) picked - key else picked + key },
        onNext = { onSaveAndNext(picked) },
    )
}

@Composable
private fun MultiSelectPage(
    title: String,
    subtitle: String,
    options: List<Triple<String, String, String>>,
    picked: Set<String>,
    onToggle: (String) -> Unit,
    onNext: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 13.sp)
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            options.forEach { (key, label, desc) ->
                val active = key in picked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                        )
                        .clickable { onToggle(key) }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (active) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(desc, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
        Button(
            onClick = onNext,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Text(I18n.t("下一步"), fontSize = 16.sp)
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun OtherIntroPage(onComplete: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text(I18n.t("其他设置"), color = MaterialTheme.colorScheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            I18n.t("以下设置均可在「设置」中随时调整："),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(14.dp))
        IntroRow(I18n.t("画面与音频采样设置"), I18n.t("分辨率、帧率、音频采样等采集参数"))
        IntroRow(I18n.t("监测设置"), I18n.t("监测抽帧、触发测试、保活间隔"))
        IntroRow(I18n.t("录制设置"), I18n.t("存储位置、文件命名、分片与循环覆盖"))
        IntroRow(I18n.t("系统权限设置"), I18n.t("各项权限状态一览与跳转"))
        IntroRow(I18n.t("关于"), I18n.t("版本号、隐私政策、帮助文档"))
        IntroRow(I18n.t("实验性设置"), I18n.t("RTMP 推流、自动化等前瞻功能"))
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onComplete,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) { Text(I18n.t("完成"), fontSize = 16.sp) }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun IntroRow(title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(desc, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), fontSize = 12.sp)
        }
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun DocViewer(assetName: String, onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (assetName.startsWith("privacy")) I18n.t("隐私政策") else I18n.t("用户协议"),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = I18n.t("关闭"),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 15.sp,
                modifier = Modifier.clickable(onClick = onClose),
            )
        }
        Spacer(Modifier.height(10.dp))
        val context = LocalContext.current
        val webView = remember {
            WebView(context).apply {
                settings.javaScriptEnabled = false
                webViewClient = WebViewClient()
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        }
        AndroidView(
            factory = { webView },
            update = { wv -> wv.loadUrl("file:///android_asset/$assetName") },
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp)),
        )
        DisposableEffect(Unit) {
            onDispose { webView.destroy() }
        }
        Spacer(Modifier.height(12.dp))
    }
}


private fun localizeDoc(base: String): String =
    if (I18n.current().isEn) "${base}_en.html" else "$base.html"
