package cn.oarc.sleepymonitor.ui.settings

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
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
    val title: String,
    val icon: ImageVector,
    val color: Color,
    val children: List<String>,
)

val SETTINGS_GROUPS = listOf(
    SettingsGroup("通用与界面设置", Icons.Filled.Tune, Color(0xFF1E88E5), listOf("语言", "深色模式", "监测时启用全屏黑色遮罩", "生物识别", "接入电源提示", "使用唤醒锁", "系统锁定后App行为", "后台保活引导")),
    SettingsGroup("采样设置", Icons.Filled.Videocam, Color(0xFF8E24AA), listOf("画面采样开关", "默认摄像头", "分辨率", "帧率范围", "音频采样开关", "解析度", "麦克风测试")),
    SettingsGroup("监测设置", Icons.Filled.Sensors, Color(0xFF00897B), listOf("监测画面范围", "分辨率", "抽帧", "识别触发测试", "分贝触发测试", "curl保活间隔", "ping测试", "陀螺仪与加速度计测试")),
    SettingsGroup("告警与触发设置", Icons.Filled.Notifications, Color(0xFFF4511E), listOf("关闭 / 全局 / 映射")),
    SettingsGroup("录制设置", Icons.Filled.FiberManualRecord, Color(0xFF43A047), listOf("录制开关", "文件存储位置", "隐藏相册", "按每次开始分文件夹保存", "声音视频分开保存", "文件命名方式", "保存分辨率设置", "非触发时抽帧", "触发时抽帧", "时间水印", "记录事件log", "每X分钟分片", "循环录制覆盖设置", "最长录制时间")),
    SettingsGroup("系统权限设置", Icons.Filled.Security, Color(0xFF3949AB), emptyList()),
    SettingsGroup("关于", Icons.Filled.Info, Color(0xFF6D4C41), listOf("版本号", "项目地址", "反馈与建议", "导出日志", "帮助文档", "开源项目使用声明", "隐私政策/使用条款")),
    SettingsGroup("实验性设置", Icons.Filled.Science, Color(0xFFD81B60), listOf("高级设置I/O", "rtmp推流", "自动化相关", "以调试模式开始")),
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
        if (showChevron) {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = contentAlpha),
            )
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
                ) {
                    Text(o.label, fontSize = 13.sp)
                }
            }
        }
    }
}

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
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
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
