package cn.oarc.sleepymonitor.ui.overlay

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.service.MonitorStateBus
import cn.oarc.sleepymonitor.ui.theme.SleepyMonitorTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        // 供映射卡「退出黑屏」使用
        cn.oarc.sleepymonitor.rule.ActionExecutors.closeBlackScreen = { finish() }
        setContent {
            SleepyMonitorTheme {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    OverlayCard(
                        onStopMonitoring = {
                            MonitorStateBus.stop()
                            finish()
                        },
                        onDismiss = { finish() },
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        cn.oarc.sleepymonitor.rule.ActionExecutors.closeBlackScreen = null
        super.onDestroy()
    }
}

@Composable
private fun OverlayCard(
    onStopMonitoring: () -> Unit,
    onDismiss: () -> Unit,
) {
    val monitoring by MonitorStateBus.monitoring.collectAsState()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(now))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "Sleepy Monitor",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = time,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 34.sp,
                lineHeight = 36.sp,
            )
            Spacer(Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = if (monitoring) Color(0xFF2E7D32) else Color(0xFF757575),
            ) {
                Text(
                    text = if (monitoring) I18n.t("监测运行中") else I18n.t("监测未在运行"),
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.height(22.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onDismiss) {
                    Text(I18n.t("忽略"))
                }
                Button(onClick = onStopMonitoring) {
                    Text(I18n.t("停止监测"))
                }
            }
        }
    }
}
