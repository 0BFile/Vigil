package cn.oarc.sleepymonitor.ui

import android.content.Intent
import android.os.Bundle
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
import cn.oarc.sleepymonitor.ui.onboarding.OnboardingActivity
import cn.oarc.sleepymonitor.ui.preview.MonitorScreen
import cn.oarc.sleepymonitor.ui.theme.SleepyMonitorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.statusBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        setContent {
            SleepyMonitorTheme {
                val repo = remember { SettingsRepository(applicationContext) }
                val settings by repo.settings.collectAsState(initial = null as AppSettings?)
                var onboardingLaunched by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(settings?.onboardingDone) {
                    val done = settings?.onboardingDone ?: return@LaunchedEffect
                    if (!done && !onboardingLaunched) {
                        onboardingLaunched = true
                        startActivity(Intent(this@MainActivity, OnboardingActivity::class.java))
                    }
                }
                MonitorScreen()
            }
        }
    }
}
