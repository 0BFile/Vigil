package cn.oarc.sleepymonitor.ui.settings

import cn.oarc.sleepymonitor.ui.i18n.I18n
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.sp

data class Opt(val value: String, val label: String)

data class SettingsGroup(
    val id: String,
    val icon: ImageVector,
    val color: Color,
    val children: List<String>,
)

fun settingsGroups(): List<SettingsGroup> = listOf(
    SettingsGroup("general", Icons.Filled.Tune, Color(0xFF1E88E5), listOf(I18n.t("语言"), I18n.t("深色模式"), I18n.t("监测时启用全屏黑色遮罩"), I18n.t("生物识别"), I18n.t("接入电源提示"), I18n.t("使用唤醒锁"), I18n.t("系统锁定后App行为"), I18n.t("后台运行设置"))),
    SettingsGroup("sampling", Icons.Filled.Videocam, Color(0xFF8E24AA), listOf(I18n.t("画面采样开关"), I18n.t("默认摄像头"), I18n.t("监测画面范围"), I18n.t("分辨率"), I18n.t("帧率范围"), I18n.t("音频采样开关"), I18n.t("解析度"), I18n.t("麦克风测试"))),
    SettingsGroup("alerts", Icons.Filled.Notifications, Color(0xFFF4511E), listOf(I18n.t("关闭 / 全局 / 映射"))),
    SettingsGroup("record", Icons.Filled.FiberManualRecord, Color(0xFF43A047), listOf(I18n.t("录制开关"), I18n.t("文件存储位置"), I18n.t("隐藏相册"), I18n.t("按每次录制分文件夹保存"), I18n.t("声音视频分开保存"), I18n.t("文件命名方式"), I18n.t("保存分辨率设置"), I18n.t("非触发时抽帧"), I18n.t("触发时抽帧"), I18n.t("触发后保持时间(秒)"), I18n.t("时间水印"), I18n.t("记录事件log"), I18n.t("每X分钟分片"), I18n.t("循环录制覆盖设置"), I18n.t("最长录制时间"))),
    SettingsGroup(
        "playback",
        Icons.Filled.PlayCircle,
        Color(0xFF00897B),
        listOf(
            I18n.t("事件时间格式"),
            I18n.t("显示日期分隔"),
            I18n.t("显示类型图标"),
            I18n.t("进度条显示事件区间"),
            I18n.t("顶部信息内容"),
            I18n.t("默认倍速"),
            I18n.t("自动播放"),
            I18n.t("循环播放"),
            I18n.t("记忆播放位置"),
            I18n.t("默认静音"),
            I18n.t("快进/快退步长"),
        ),
    ),
    SettingsGroup("permissions", Icons.Filled.Security, Color(0xFF3949AB), emptyList()),
    SettingsGroup("about", Icons.Filled.Info, Color(0xFF6D4C41), listOf(I18n.t("版本号"), I18n.t("项目地址"), I18n.t("反馈与建议"), I18n.t("导出日志"), I18n.t("帮助文档"), I18n.t("开源项目使用声明"), I18n.t("隐私政策/使用条款"))),
    SettingsGroup("experimental", Icons.Filled.Science, Color(0xFFD81B60), listOf(I18n.t("高级设置I/O"), I18n.t("rtmp推流"), I18n.t("自动化相关"), I18n.t("以调试模式开始"))),
)

@Composable
fun GroupSection(
    header: String?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Box(modifier = modifier.padding(horizontal = 16.dp)) {
        Column {
            if (!header.isNullOrBlank()) {
                Text(
                    text = header,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = contentAlpha),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 16.dp, bottom = 6.dp),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .alpha(contentAlpha),
            ) {
                content()
            }
        }
        if (!enabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {},
            )
        }
    }
}

@Composable
fun SubRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = onClick != null && enabled) { onClick?.invoke() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(title, color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha), fontSize = 16.sp)
            if (summary != null) {
                Text(
                    summary,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                )
            }
        }
    }
}

@Composable
fun DropdownSubRow(
    title: String,
    options: List<Opt>,
    selectedValue: String,
    enabled: Boolean = true,
    disabledValues: Set<String> = emptySet(),
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val currentLabel = options.firstOrNull { it.value == selectedValue }?.label ?: ""
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { open = true }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha), fontSize = 16.sp)
        Box {
            Text(currentLabel, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha), fontSize = 14.sp)
            DropdownMenu(expanded = open && enabled, onDismissRequest = { open = false }) {
                options.forEach { o ->
                    val optEnabled = o.value !in disabledValues
                    DropdownMenuItem(
                        enabled = optEnabled,
                        text = {
                            val baseColor = if (o.value == selectedValue) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                            Text(
                                o.label,
                                color = baseColor.copy(alpha = if (optEnabled) 1f else 0.38f),
                            )
                        },
                        onClick = { onSelect(o.value); open = false },
                    )
                }
            }
        }
    }
}

@Composable
fun SwitchSubRow(
    title: String,
    checked: Boolean,
    desc: String? = null,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val contentAlpha = if (enabled) 1f else 0.38f
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha), fontSize = 16.sp)
            if (desc != null) {
                Text(desc, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha), fontSize = 12.sp, lineHeight = 15.sp)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
    }
}

@Composable
fun ToggleGroupBlock(
    title: String,
    options: List<Opt>,
    selectedValue: String,
    onSelect: (String) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, o ->
                SegmentedButton(
                    selected = o.value == selectedValue,
                    onClick = { onSelect(o.value) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Text(
                        o.label,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
fun longTextFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.outline,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
    disabledBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
)

@Composable
fun InputSubBlock(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    numericOnly: Boolean = false,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text(title, color = MaterialTheme.colorScheme.onSurface, fontSize = 16.sp)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = { v ->
                onValueChange(if (numericOnly) v.filter { ch -> ch.isDigit() } else v)
            },
            singleLine = true,
            placeholder = { Text(placeholder, fontSize = 14.sp) },
            shape = RoundedCornerShape(12.dp),
            colors = longTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun InputRow(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    numericOnly: Boolean = false,
    enabled: Boolean = true,
) {
    val contentAlpha = if (enabled) 1f else 0.38f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            title,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Box(
            modifier = Modifier
                .widthIn(min = 56.dp, max = 110.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = contentAlpha))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            contentAlignment = Alignment.CenterEnd,
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = { v ->
                    if (enabled) onValueChange(if (numericOnly) v.filter { ch -> ch.isDigit() } else v)
                },
                singleLine = true,
                readOnly = !enabled,
                textStyle = androidx.compose.ui.text.TextStyle(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = contentAlpha),
                    fontSize = 16.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                ),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
            if (value.isEmpty()) {
                Text(
                    placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.55f else 0.38f),
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
        }
    }
}
