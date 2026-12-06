package cn.oarc.sleepymonitor.ui

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.utils.EventSink
import cn.oarc.sleepymonitor.ui.biometric.AppLockOverlay
import cn.oarc.sleepymonitor.ui.biometric.awaitBiometric
import cn.oarc.sleepymonitor.ui.biometric.canUseBiometric
import cn.oarc.sleepymonitor.ui.biometric.startBiometricPrompt
import cn.oarc.sleepymonitor.ui.onboarding.OnboardingActivity
import cn.oarc.sleepymonitor.ui.preview.MonitorScreen
import cn.oarc.sleepymonitor.ui.theme.SleepyMonitorTheme

class MainActivity : ComponentActivity() {
    // 「设备有输入」触发：把触摸/按键事件交给告警系统（仅在监测/录制时生效）
    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        if (ev?.action == android.view.MotionEvent.ACTION_DOWN) {
            cn.oarc.sleepymonitor.rule.ActionExecutors.notifyUserInput?.invoke("touch")
        }
        return super.dispatchTouchEvent(ev)
    }

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_DOWN) {
            cn.oarc.sleepymonitor.rule.ActionExecutors.notifyUserInput?.invoke("key")
        }
        return super.dispatchKeyEvent(event)
    }

    /** 离开 App 时优先进入画中画，保持相机预览和录制存活 */
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (isInPictureInPictureMode) return
        if (cn.oarc.sleepymonitor.ui.preview.RecordingHooks.leaveBehavior != "overlay") return
        if (cn.oarc.sleepymonitor.ui.preview.RecordingHooks.isActive?.invoke() != true) return
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        val params = PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .build()
        runCatching { enterPictureInPictureMode(params) }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            cn.oarc.sleepymonitor.service.OverlayWindowHelper.hide(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        EventSink.init(applicationContext)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.statusBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        setContent {
            SleepyMonitorTheme {
                val repo = remember { SettingsRepository(applicationContext) }
                val settings by repo.settings.collectAsState(initial = null as AppSettings?)
                LaunchedEffect(settings?.language) {
                    settings?.language?.let { I18n.language = it }
                }
                var onboardingLaunched by rememberSaveable { mutableStateOf(false) }
                var appUnlocked by rememberSaveable { mutableStateOf(false) }
                var promptTick by remember { mutableStateOf(0) }

                LaunchedEffect(settings?.onboardingDone) {
                    val done = settings?.onboardingDone ?: return@LaunchedEffect
                    if (!done && !onboardingLaunched) {
                        onboardingLaunched = true
                        startActivity(Intent(this@MainActivity, OnboardingActivity::class.java))
                    }
                }

                val needAppLock = settings?.biometric == "app" &&
                    canUseBiometric(this@MainActivity)

                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
                    var backgrounded = false
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        when (event) {
                            androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                                backgrounded = true
                                val interactive = try {
                                    val pm = getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                                    pm.isInteractive
                                } catch (_: Exception) { true }
                                if (interactive && appUnlocked) {
                                    when (settings?.leaveBehavior) {
                                        "stop" ->
                                            if (cn.oarc.sleepymonitor.ui.preview.RecordingHooks.isActive?.invoke() == true)
                                                cn.oarc.sleepymonitor.ui.preview.RecordingHooks.stopAll?.invoke()
                                        "overlay" -> {
                                            val active = cn.oarc.sleepymonitor.ui.preview.RecordingHooks.isActive?.invoke() == true
                                            if (active && !isInPictureInPictureMode && !isFinishing) {
                                                // 画中画不可用时退化为隐式收音 + 悬浮提示，保证解锁/回前台后能续录
                                                cn.oarc.sleepymonitor.ui.preview.RecordingHooks.pauseForBackground?.invoke()
                                                if (cn.oarc.sleepymonitor.service.OverlayWindowHelper.isShowing().not()) {
                                                    cn.oarc.sleepymonitor.service.OverlayWindowHelper.show(this@MainActivity)
                                                }
                                            }
                                        }
                                        "hidden" -> {
                                            if (!isInPictureInPictureMode && !isFinishing) {
                                                cn.oarc.sleepymonitor.ui.preview.RecordingHooks.pauseForBackground?.invoke()
                                                if (cn.oarc.sleepymonitor.service.OverlayWindowHelper.isShowing().not()) {
                                                    cn.oarc.sleepymonitor.service.OverlayWindowHelper.showTransparent(this@MainActivity)
                                                }
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                            }
                            androidx.lifecycle.Lifecycle.Event.ON_START -> {
                                cn.oarc.sleepymonitor.service.OverlayWindowHelper.hide(this@MainActivity)
                                val shouldLock = settings?.biometric == "app" &&
                                    canUseBiometric(this@MainActivity)
                                if (backgrounded && shouldLock && appUnlocked) {
                                    appUnlocked = false
                                    promptTick++
                                }
                                backgrounded = false
                            }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                if (needAppLock && !appUnlocked) {
                    LaunchedEffect(Unit, promptTick) {
                        val reqId = startBiometricPrompt(
                            this@MainActivity,
                            title = I18n.t("生物识别验证"),
                            subtitle = I18n.t("验证以进入 SleepyMonitor"),
                            negativeText = I18n.t("取消"),
                        )
                        if (awaitBiometric(reqId)) {
                            appUnlocked = true
                        }
                    }
                    AppLockOverlay(
                        title = I18n.t("已锁定"),
                        subtitle = I18n.t("通过生物识别验证后可继续使用"),
                        onRetry = { promptTick++ },
                    )
                } else {
                    MonitorScreen()
                }
            }
        }
    }
}
