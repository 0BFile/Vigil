package cn.oarc.sleepymonitor.ui.help

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawingPadding
import cn.oarc.sleepymonitor.ui.theme.awayFromCutoutPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.ui.i18n.I18n

/**
 * 应用内帮助：分类主题（可展开）+ 完整手册 / 隐私政策 / 使用条款入口。
 */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val topics = remember { helpTopics() }
    var expanded by remember { mutableStateOf(setOf(0)) }

    fun openDoc(base: String, titleZh: String, titleEn: String) {
        context.startActivity(
            android.content.Intent(context, cn.oarc.sleepymonitor.ui.docs.DocActivity::class.java).apply {
                putExtra(cn.oarc.sleepymonitor.ui.docs.DocActivity.EXTRA_BASE, base)
                putExtra(cn.oarc.sleepymonitor.ui.docs.DocActivity.EXTRA_TITLE_ZH, titleZh)
                putExtra(cn.oarc.sleepymonitor.ui.docs.DocActivity.EXTRA_TITLE_EN, titleEn)
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .awayFromCutoutPadding(),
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
                text = I18n.t("帮助"),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f),
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 12.dp, end = 12.dp, top = 4.dp,
                bottom = 24.dp + cn.oarc.sleepymonitor.ui.theme.rememberCutoutInfo().extent,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(topics) { index, topic ->
                val open = index in expanded
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable {
                            expanded = if (open) expanded - index else expanded + index
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = topic.title,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (open) I18n.t("收起") else I18n.t("展开"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    AnimatedVisibility(
                        visible = open,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Text(
                            text = topic.body,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { openDoc("user_manual", I18n.t("用户手册"), I18n.t("User Manual")) },
                        modifier = Modifier.weight(1f),
                    ) { Text(I18n.t("完整手册"), fontSize = 13.sp) }
                    OutlinedButton(
                        onClick = { openDoc("privacy", I18n.t("隐私政策"), I18n.t("Privacy Policy")) },
                        modifier = Modifier.weight(1f),
                    ) { Text(I18n.t("隐私政策"), fontSize = 13.sp) }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { openDoc("terms", I18n.t("使用条款"), I18n.t("Terms of Service")) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(I18n.t("使用条款"), fontSize = 13.sp) }
            }
        }
    }
}

private data class HelpTopic(val title: String, val body: String)

private fun helpTopics(): List<HelpTopic> = listOf(
    HelpTopic(
        I18n.t("快速开始"),
        I18n.t("① 首次进入按提示授予相机、麦克风、通知等权限；② 在预览页点中间「开始」同时开始录制与监测；③ 触发条件满足时按告警设置执行动作；④ 在「历史记录」查看事件并回放。"),
    ),
    HelpTopic(
        I18n.t("录制"),
        I18n.t("录制参数在「录制设置」：分辨率、时间水印、文件命名、分片与存储位置。抽帧值越大录制帧率越低、占用越小；触发窗口内使用「触发时抽帧」，其余时间使用「非触发时抽帧」。抽帧为 0 表示该时段不存储视频、仅继续侦测。录制中切换帧率需要重建会话，会结束当前片段并接续下一片，因此默认关闭，可在采样设置中开启「触发时切换录制帧率」。"),
    ),
    HelpTopic(
        I18n.t("监测与触发"),
        I18n.t("「采样设置」中的灵敏度决定触发阈值，持续时间决定需要持续多久才触发，同时也是该类型事件的最低记录间隔。监测抽帧越小越省电；高温时可自动降帧。"),
    ),
    HelpTopic(
        I18n.t("识别准确性"),
        I18n.t("画面变化、人形、声音、设备移动等识别结果由本机算法估算，受光照、遮挡、角度、距离、镜头、环境噪声、设备性能、阈值与抽帧设置影响，可能出现误报、漏报、延迟或无法识别。检测结果仅供参考，不应作为安全、安防、医疗或法律等关键决策的唯一依据，也不能替代人工值守或专业安防设备。"),
    ),
    HelpTopic(
        I18n.t("触发与告警"),
        I18n.t("三种模式：关闭 / 全局 / 映射。全局模式下勾选触发项与告警动作；映射模式用「当…若…就…」的映射卡自由组合，可创建多张并同时启用。配置集保存整套触发与告警；内置「全局」代表当前实时配置，只读，不能在映射模式下编辑。"),
    ),
    HelpTopic(
        I18n.t("历史与回放"),
        I18n.t("历史按时间倒序排列。详情页左侧为视频、进度条与播放控制，右侧为当前状态与事件列表。进度条显示播放进度；开启「进度条显示事件区间」后事件按类型以半透明颜色叠加，监测/录制的开始与结束等系统事件不显示。顶部信息行显示日期、当时时间、视频帧率与位置，可在播放设置中分别关闭。"),
    ),
    HelpTopic(
        I18n.t("事件列表"),
        I18n.t("连续触发的同类事件会合并为一段，合并时会忽略监测防抖造成的最低记录间隔。开启「显示日期分隔」后按日期分组，日期以圆形胶囊左对齐吸顶显示，可用右侧的展开/收起按钮折叠该日期下的事件。点击事件直接跳转到对应时间，播放/暂停状态保持不变。"),
    ),
    HelpTopic(
        I18n.t("播放设置"),
        I18n.t("「播放设置」包含：事件时间格式（相对录制时间 / 24 小时制 / 12 小时制）、显示日期分隔、显示类型图标、进度条显示事件区间、默认倍速、自动播放、循环播放、记忆播放位置、默认静音、快进/快退步长，以及顶部信息中日期/位置/帧率的显示开关。"),
    ),
    HelpTopic(
        I18n.t("权限与后台运行"),
        I18n.t("在「应用权限管理」逐项查看授权状态并跳转系统设置。电池优化白名单未加入时，后台录像可能被系统中断；「离开应用时的行为」可设为停止或浮窗继续。"),
    ),
    HelpTopic(
        I18n.t("调试模式"),
        I18n.t("「实验性设置 → 进入调试模式」进入调试页：左侧为视频与控件，右侧为调试面板（日期时间、状态、FPS、设备温度、网络、蓝牙、电量）。结束录制或监测后仍保持调试模式；点左上角 debug 图标、关闭按钮或返回键退出并回到高级页。"),
    ),
    HelpTopic(
        I18n.t("常见问题"),
        I18n.t("预览黑屏：检查相机权限、是否被其他应用占用，或尝试重新进入预览。没有事件：确认已开始监测且灵敏度合适。找不到录制文件：检查存储位置与相册隐藏设置。后台中断：加入电池优化白名单。帧率偏低：抽帧值越大帧率越低，部分机型相机会话下限约为 8fps。"),
    ),
)