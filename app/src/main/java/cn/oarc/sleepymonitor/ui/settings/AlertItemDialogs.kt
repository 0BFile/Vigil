package cn.oarc.sleepymonitor.ui.settings

import android.content.Context
import android.media.RingtoneManager
import android.widget.Toast
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.ui.i18n.I18n
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 全局与映射卡共用的「项目设置」弹窗。
 * 同一个项目在两处必须使用同一套 UI、同一套资源与弹出菜单。
 */

@Composable
internal fun ThresholdDialog(
    type: String,
    sens: Int,
    durMs: Int,
    onSave: (sens: Int, durMs: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var sensText by remember(type, sens) { mutableStateOf(sens.toString()) }
    var durText by remember(type, durMs) { mutableStateOf(durMs.toString()) }
    val label = when (type) {
        "motion" -> I18n.t("画面变化")
        "human" -> I18n.t("人形检测")
        "accel" -> I18n.t("设备移动")
        else -> I18n.t("音量超阈")
    }
    val sensDesc = when (type) {
        "audio" -> I18n.t("dB，越大越难触发")
        "human" -> I18n.t("所需可见关键点数")
        "accel" -> I18n.t("m/s² 变化幅度")
        else -> I18n.t("% 画面变化像素占比")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label + " · " + I18n.t("阈值")) },
        text = {
            Column {
                LabeledInputRow(
                    title = I18n.t("灵敏度"),
                    desc = sensDesc,
                    value = sensText,
                    onValueChange = { sensText = it.filter(Char::isDigit) },
                    numericOnly = true,
                )
                Spacer(Modifier.height(14.dp))
                LabeledInputRow(
                    title = I18n.t("持续时间"),
                    desc = I18n.t("毫秒；0 = 瞬时事件"),
                    value = durText,
                    onValueChange = { durText = it.filter(Char::isDigit) },
                    numericOnly = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val s = sensText.toIntOrNull() ?: return@TextButton
                val d = durText.toIntOrNull() ?: 0
                onSave(s, d)
            }) { Text(I18n.t("确定")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t("取消")) }
        },
    )
}

@Composable
internal fun PingTargetDialog(
    host: String,
    intervalSec: Int,
    failCount: Int,
    onSave: (host: String, intervalSec: Int, failCount: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var hostText by remember(host) { mutableStateOf(host) }
    var intervalText by remember(intervalSec) { mutableStateOf(intervalSec.toString()) }
    var failText by remember(failCount) { mutableStateOf(failCount.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t("使用ping监测IP")) },
        text = {
            Column {
                LabeledInputRow(
                    title = I18n.t("监测地址"),
                    desc = I18n.t("IP 或主机名（必填）"),
                    value = hostText,
                    onValueChange = { hostText = it },
                )
                Spacer(Modifier.height(14.dp))
                LabeledInputRow(
                    title = I18n.t("检测间隔(秒)"),
                    desc = I18n.t("5 - 3600 秒"),
                    value = intervalText,
                    onValueChange = { intervalText = it.filter(Char::isDigit) },
                    numericOnly = true,
                )
                Spacer(Modifier.height(14.dp))
                LabeledInputRow(
                    title = I18n.t("连续失败次数"),
                    desc = I18n.t("达到该次数后判定为离线"),
                    value = failText,
                    onValueChange = { failText = it.filter(Char::isDigit) },
                    numericOnly = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = hostText.isNotBlank(),
                onClick = {
                    val interval = (intervalText.toIntOrNull() ?: 30).coerceIn(5, 3600)
                    val fails = (failText.toIntOrNull() ?: 3).coerceIn(1, 20)
                    onSave(hostText.trim(), interval, fails)
                },
            ) { Text(I18n.t("确定")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t("取消")) }
        },
    )
}

@Composable
internal fun SystemThresholdDialog(
    type: String,
    value: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val label = when (type) {
        "battery_low" -> I18n.t("电量低于阈值")
        "battery_high" -> I18n.t("电量高于阈值")
        else -> I18n.t("录制时长达到")
    }
    val desc = when (type) {
        "battery_low" -> I18n.t("电量降到该值及以下时触发一次")
        "battery_high" -> I18n.t("电量升到该值及以上时触发一次")
        else -> I18n.t("从录制开始计时，达到后触发；0 = 不触发")
    }
    val min = when (type) {
        "record_duration" -> 0
        "battery_high" -> 2
        else -> 1
    }
    val max = when (type) {
        "record_duration" -> 9999
        else -> 100
    }
    var text by remember(type, value) { mutableStateOf(value.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(label + " · " + I18n.t("阈值")) },
        text = {
            Column {
                LabeledInputRow(
                    title = I18n.t("阈值"),
                    desc = desc,
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit) },
                    numericOnly = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = text.toIntOrNull() ?: return@TextButton
                onSave(n.coerceIn(min, max))
            }) { Text(I18n.t("确定")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t("取消")) }
        },
    )
}

@Composable
internal fun NotificationContentDialog(
    content: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(content) { mutableStateOf(content) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t("自定义通知"), fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    I18n.t("支持占位符：{label} 触发项名称、{time} 触发时间"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(I18n.t("默认：{label} 触发 @ {time}")) },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    colors = longTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }) { Text(I18n.t("确定")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t("取消")) }
        },
    )
}

@Composable
internal fun FlashlightSettingsDialog(
    times: Int,
    onSave: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var timesText by remember(times) { mutableStateOf(times.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t("闪光灯设定")) },
        text = {
            Column {
                LabeledInputRow(
                    title = I18n.t("闪烁次数"),
                    desc = I18n.t("0 = 无限循环（监测结束后自动停止）"),
                    value = timesText,
                    onValueChange = { timesText = it.filter(Char::isDigit) },
                    numericOnly = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val t = timesText.toIntOrNull() ?: return@TextButton
                onSave(t)
            }) { Text(I18n.t("确定")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(I18n.t("取消")) }
        },
    )
}

/** 与全局「播放铃声」弹出菜单使用同一份系统铃声资源 */
internal fun systemRingtonePresets(context: Context): List<Pair<String, String>> =
    runCatching {
        val items = mutableListOf<Pair<String, String>>()
        listOf(
            I18n.t("闹铃") to RingtoneManager.TYPE_ALARM,
            I18n.t("提示音") to RingtoneManager.TYPE_NOTIFICATION,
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

/** 与全局「播放音频」导入使用同一套逻辑与目录 */
internal fun importAudioFromUri(context: Context, uri: android.net.Uri): String? =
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
    }.onFailure {
        Toast.makeText(context, I18n.t("导入失败"), Toast.LENGTH_SHORT).show()
    }.getOrNull()