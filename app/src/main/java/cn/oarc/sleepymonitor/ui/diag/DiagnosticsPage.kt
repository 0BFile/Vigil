package cn.oarc.sleepymonitor.ui.diag

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.ui.i18n.I18n
import cn.oarc.sleepymonitor.utils.FileHelper
import cn.oarc.sleepymonitor.utils.RuntimeStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 诊断面板：FPS / 录制字节 / 温度 / 触发列表 / 优化建议（v2.1.0 + v2.1.1）。 */
@Composable
fun DiagnosticsPage(
    videoStoragePath: String,
    onBack: () -> Unit,
) {
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            tick++
        }
    }

    val thermal = RuntimeStats.thermal
    val fps = RuntimeStats.analysisFps
    val recordBytes = RuntimeStats.recordBytes
    val triggers = RuntimeStats.recentTriggers(30)
    val advice = thermal?.advice().orEmpty()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val repo = remember { cn.oarc.sleepymonitor.data.SettingsRepository(ctx) }
    val usedBytes = remember(tick) {
        runCatching { FileHelper.folderUsedBytes(ctx, FileHelper.videoTarget(ctx, videoStoragePath)) }
            .getOrDefault(0L)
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
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                I18n.t("诊断面板"),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = I18n.t("退出调试模式"),
                color = MaterialTheme.colorScheme.primary,
                fontSize = 13.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        scope.launch {
                            repo.setDebugStart(false)
                            repo.setDiagEnabled(false)
                        }
                        onBack()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item("metrics") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow),
                ) {
                    MetricRow(I18n.t("分析帧率"), String.format(Locale.US, "%.1f fps", fps))
                    MetricRow(
                        I18n.t("当前录制大小"),
                        FileHelper.formatBytes(recordBytes),
                    )
                    MetricRow(
                        I18n.t("存储目录占用"),
                        FileHelper.formatBytes(usedBytes),
                    )
                    MetricRow(
                        I18n.t("设备温度"),
                        if (thermal != null && thermal.lastCelsius > 0) {
                            String.format(Locale.US, "%.1f°C", thermal.lastCelsius) +
                                if (thermal.highTemperature) "  " + I18n.t("高温") else ""
                        } else {
                            I18n.t("不可用")
                        },
                    )
                    MetricRow(
                        I18n.t("热状态"),
                        thermalStatusLabel(thermal?.lastStatus ?: 0),
                    )
                    MetricRow(I18n.t("累计触发"), "${RuntimeStats.triggerCount}")
                }
            }

            if (advice.isNotEmpty()) {
                item("advice") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(14.dp),
                    ) {
                        Text(
                            I18n.t("优化建议"),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                        )
                        Spacer(Modifier.height(6.dp))
                        advice.forEach {
                            Text(
                                "· " + it,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )
                        }
                    }
                }
            }

            item("trigger-header") {
                Text(
                    I18n.t("最近触发"),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            if (triggers.isEmpty()) {
                item("trigger-empty") {
                    Text(
                        I18n.t("暂无触发记录"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                }
            } else {
                items(triggers) { (ts, desc) ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(
                            timeFmt.format(Date(ts)),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                        Text(
                            desc.substringBefore(" · " + ts),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        }
    }
}

private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

@Composable
private fun MetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
        Text(
            value,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 15.sp,
        )
    }
}

private fun thermalStatusLabel(status: Int): String = when (status) {
    0 -> I18n.t("正常")
    1 -> I18n.t("轻度")
    2 -> I18n.t("中度")
    3 -> I18n.t("严重")
    else -> "$status"
}
