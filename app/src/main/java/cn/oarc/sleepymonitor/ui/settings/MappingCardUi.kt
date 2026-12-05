package cn.oarc.sleepymonitor.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.window.Popup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.PopupProperties
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.text.KeyboardOptions
import cn.oarc.sleepymonitor.data.AlertConfigCard
import cn.oarc.sleepymonitor.data.AlertConfigSet
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.MappingCard
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.ui.i18n.I18n
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val SEC_TRIGGER = "trigger"
private const val SEC_MONITOR = "monitor"
private const val SEC_ACTION = "action"

private data class ComponentDef(val id: String, val label: String)

private fun triggerCatalog(): List<ComponentDef> = listOf(
    ComponentDef("motion", I18n.t("画面变化")),
    ComponentDef("human", I18n.t("人形检测")),
    ComponentDef("audio", I18n.t("声音识别")),
    ComponentDef("accel", I18n.t("设备移动")),
    ComponentDef("monitor_start", I18n.t("监测开始")),
    ComponentDef("monitor_end", I18n.t("监测结束")),
    ComponentDef("record_start", I18n.t("录制开始")),
    ComponentDef("record_stop", I18n.t("录制结束")),
    ComponentDef("ping_lost", I18n.t("IP 变为离线")),
    ComponentDef("ping_online", I18n.t("IP 恢复在线")),
    ComponentDef("power_connected", I18n.t("接入电源")),
    ComponentDef("power_disconnected", I18n.t("断开电源")),
    ComponentDef("battery_low", I18n.t("电量低于阈值")),
    ComponentDef("battery_high", I18n.t("电量高于阈值")),
    ComponentDef("bluetooth_off", I18n.t("蓝牙已断开")),
    ComponentDef("network_lost", I18n.t("网络已断开")),
    ComponentDef("network_on", I18n.t("网络已连接")),
    ComponentDef("user_input", I18n.t("设备有输入")),
    ComponentDef("record_duration", I18n.t("录制时长达到")),
)

private fun monitorCatalog(): List<ComponentDef> = listOf(
    ComponentDef("audio_level", I18n.t("音量超阈")),
    ComponentDef("motion_level", I18n.t("画面变化幅度")),
    ComponentDef("human_points", I18n.t("人形关键点")),
    ComponentDef("time_range", I18n.t("时间段")),
    ComponentDef("variable", I18n.t("变量值")),
)

private fun actionCatalog(): List<ComponentDef> = listOf(
    ComponentDef("notification", I18n.t("通知")),
    ComponentDef("flashlight", I18n.t("闪光灯")),
    ComponentDef("sound_record", I18n.t("播放指定录音")),
    ComponentDef("ring", I18n.t("铃声")),
    ComponentDef("curl", I18n.t("curl/wget")),
    ComponentDef("sms", I18n.t("发送短信")),
    ComponentDef("call", I18n.t("拨打电话")),
    ComponentDef("end_record", I18n.t("结束录制")),
    ComponentDef("overlay", I18n.t("进入/退出黑屏")),
    ComponentDef("screen_light", I18n.t("屏幕亮度")),
    ComponentDef("wait", I18n.t("等待X秒")),
)

private fun catalogOf(section: String): List<ComponentDef> = when (section) {
    SEC_TRIGGER -> triggerCatalog()
    SEC_MONITOR -> monitorCatalog()
    else -> actionCatalog()
}

private fun labelOf(section: String, id: String): String =
    catalogOf(section).firstOrNull { it.id == id }?.label ?: id

private data class ParamSpec(
    val key: String,
    val label: String,
    val numeric: Boolean = true,
    val placeholder: String? = null,
)

private fun paramSpecs(section: String, id: String): List<ParamSpec> = when (section) {
    SEC_TRIGGER -> when (id) {
        "motion" -> listOf(ParamSpec("dur", I18n.t("持续时间(ms)")), ParamSpec("amp", I18n.t("变化幅度(%)")))
        "human" -> listOf(ParamSpec("dur", I18n.t("持续时间(ms)")), ParamSpec("points", I18n.t("关键点数")))
        "audio" -> listOf(ParamSpec("dur", I18n.t("持续时间(ms)")), ParamSpec("db", I18n.t("灵敏度(dB)")))
        "accel" -> listOf(ParamSpec("dur", I18n.t("持续时间(ms)")), ParamSpec("g", I18n.t("灵敏度(m/s²)")))
        "battery_low", "battery_high" -> listOf(ParamSpec("percent", I18n.t("电量(%)")))
        "record_duration" -> listOf(ParamSpec("minutes", I18n.t("时长(分钟)")))
        "ping_lost", "ping_online" -> listOf(
            ParamSpec("host", I18n.t("监测地址"), false, I18n.t("主机名或 IP")),
            ParamSpec("interval", I18n.t("检测间隔(秒)")),
            ParamSpec("fails", I18n.t("连续失败次数")),
        )
        else -> emptyList()
    }
    SEC_MONITOR -> when (id) {
        "audio_level" -> listOf(ParamSpec("db", I18n.t("阈值(dB)")))
        "motion_level" -> listOf(ParamSpec("amp", I18n.t("幅度(%)")))
        "human_points" -> listOf(ParamSpec("points", I18n.t("关键点数")))
        "time_range" -> listOf(ParamSpec("range", I18n.t("时间段"), false), ParamSpec("days", I18n.t("生效日"), false))
        else -> listOf(ParamSpec("expr", I18n.t("表达式"), false))
    }
    else -> when (id) {
        "notification" -> listOf(ParamSpec("text", I18n.t("通知内容"), false))
        "flashlight" -> listOf(ParamSpec("times", I18n.t("闪烁次数")))
        "sound_record", "ring" -> listOf(ParamSpec("file", I18n.t("音频文件"), false))
        "curl" -> listOf(ParamSpec("url", I18n.t("curl 地址"), false, "https://..."))
        "sms" -> listOf(
            ParamSpec("number", I18n.t("号码"), false, "10086"),
            ParamSpec("text", I18n.t("内容"), false),
        )
        "call" -> listOf(ParamSpec("number", I18n.t("号码"), false, "10086"))
        "overlay" -> listOf(ParamSpec("mode", I18n.t("模式"), false, I18n.t("进入 / 退出")))
        "screen_light" -> listOf(ParamSpec("level", I18n.t("亮度(0-100)")))
        "wait" -> listOf(ParamSpec("seconds", I18n.t("等待秒数")))
        else -> emptyList()
    }
}

private fun componentSummary(card: MappingCard, section: String, id: String): String {
    if (section == SEC_TRIGGER && id in setOf("ping_lost", "ping_online")) {
        return card.param(section, id, "host")
    }
    val specs = paramSpecs(section, id)
    if (specs.isEmpty()) return ""
    val parts = specs.mapNotNull { spec ->
        val v = card.param(section, id, spec.key)
        if (v.isBlank()) null else "$v"
    }
    return if (parts.isEmpty()) "" else parts.joinToString(" · ")
}

private fun defaultCard(): MappingCard = MappingCard(
    id = "default",
    name = "",
)

/**
 * 映射卡只读视图：当前配置集为内置「全局」时使用。
 * 全局是当前实时配置、本身不可修改，因此映射模式下也不提供任何编辑入口。
 */
@Composable
fun MappingCardsReadOnly(settings: AppSettings) {
    val cards = remember(settings.mappingCards) { MappingCard.decode(settings.mappingCards) }
    val shown = if (cards.isEmpty()) listOf(defaultCard()) else cards
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = I18n.t("当前配置集为「全局」，不可编辑；请先切换到其他配置集或新建配置集"),
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontSize = 12.sp,
                lineHeight = 15.sp,
            )
        }
        Spacer(Modifier.height(6.dp))
        shown.forEach { card ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
            ) {
                Text(
                    text = card.name.ifBlank { I18n.t("未命名映射卡") },
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp,
                )
                val trig = card.triggerIds.map { labelOf(SEC_TRIGGER, it) }
                val mon = card.monitorIds.map { labelOf(SEC_MONITOR, it) }
                val act = card.actionIds.map { labelOf(SEC_ACTION, it) }
                Text(
                    text = I18n.t("当") + " " + (trig.ifEmpty { listOf("-") }.joinToString("/")) +
                        "  " + I18n.t("若") + " " + (mon.ifEmpty { listOf("-") }.joinToString("/")) +
                        "  " + I18n.t("就") + " " + (act.ifEmpty { listOf("-") }.joinToString("/")),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun MappingCardsSection(
    repo: SettingsRepository,
    settings: AppSettings,
    scope: CoroutineScope,
) {
    var cards by remember { mutableStateOf(MappingCard.decode(settings.mappingCards)) }
    var fullScreenId by remember { mutableStateOf<String?>(null) }
    var pendingClear by remember { mutableStateOf<Pair<String, String>?>(null) }
    var highlightId by remember { mutableStateOf<String?>(null) }
    var removingIds by remember { mutableStateOf(emptySet<String>()) }
    var importing by remember { mutableStateOf(false) }

    // 初始为一张卡片
    val shown = if (cards.isEmpty()) listOf(defaultCard()) else cards

    LaunchedEffect(settings.mappingCards) {
        cards = MappingCard.decode(settings.mappingCards)
    }

    fun persist(next: List<MappingCard>) {
        cards = next
        scope.launch { repo.setMappingCards(MappingCard.encode(next)) }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = I18n.t("映射：当…如果…就…，可创建多张映射卡，多张卡可同时启用"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        Spacer(Modifier.height(6.dp))
        shown.forEach { card ->
            key(card.id) {
                AnimatedVisibility(
                    visible = card.id !in removingIds,
                    enter = fadeIn(animationSpec = tween(220)) +
                        expandVertically(animationSpec = tween(220)),
                    exit = fadeOut(animationSpec = tween(180)) +
                        shrinkVertically(animationSpec = tween(180)),
                ) {
                    MappingCardView(
                        card = card,
                        settings = settings,
                        repo = repo,
                        scope = scope,
                        onUpdate = { next -> persist(shown.map { if (it.id == card.id) next else it }) },
                        onCopy = {
                            val copy = card.copy(
                                id = java.util.UUID.randomUUID().toString(),
                                name = card.name + I18n.t("(副本)"),
                            )
                            val at = shown.indexOfFirst { it.id == card.id }
                            persist(shown.toMutableList().apply { add(at + 1, copy) })
                            highlightId = copy.id
                        },
                        onDelete = {
                            removingIds = removingIds + card.id
                            scope.launch {
                                kotlinx.coroutines.delay(190)
                                removingIds = removingIds - card.id
                                persist(shown.filterNot { it.id == card.id })
                            }
                        },
                        onClear = { section -> pendingClear = card.id to section },
                        onOpenFull = { fullScreenId = card.id },
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val next = MappingCard(
                        name = I18n.t("映射卡") + " " + (shown.size + 1),
                    )
                    persist(shown + next)
                    highlightId = next.id
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(I18n.t("新建映射卡"), fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = { importing = true },
                modifier = Modifier.weight(1f),
            ) {
                Text(I18n.t("从配置集导入映射表"), fontSize = 14.sp, maxLines = 2)
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    val fullCard = shown.firstOrNull { it.id == fullScreenId }
    if (fullCard != null) {
        MappingCardFullScreen(
            card = fullCard,
            settings = settings,
            repo = repo,
            scope = scope,
            onBack = { fullScreenId = null },
            onUpdate = { next -> persist(shown.map { if (it.id == next.id) next else it }) },
            onCopy = {
                val copy = fullCard.copy(
                    id = java.util.UUID.randomUUID().toString(),
                    name = fullCard.name + I18n.t("(副本)"),
                )
                val at = shown.indexOfFirst { it.id == fullCard.id }
                persist(shown.toMutableList().apply { add(at + 1, copy) })
                highlightId = copy.id
                fullScreenId = null
            },
            onDelete = {
                val target = fullCard.id
                removingIds = removingIds + target
                fullScreenId = null
                scope.launch {
                    kotlinx.coroutines.delay(190)
                    removingIds = removingIds - target
                    persist(shown.filterNot { it.id == target })
                }
            },
            onClear = { section -> pendingClear = fullCard.id to section },
        )
    }

    if (importing) {
        ImportFromConfigSetDialog(
            sets = visibleConfigSets(settings),
            initialSetId = activeConfigSetId(settings),
            activeId = activeConfigSetId(settings),
            onDismiss = { importing = false },
            onAddCard = { setId ->
                val list = AlertConfigSet.decode(settings.configSets).toMutableList()
                val at = list.indexOfFirst { it.id == setId }
                if (at >= 0) {
                    val target = list[at]
                    val card = AlertConfigCard.fromSettings(
                        I18n.t("配置卡") + " " + (target.cards.size + 1),
                        settings,
                    )
                    list[at] = target.addCard(card)
                    scope.launch { repo.setConfigSets(AlertConfigSet.encode(list)) }
                }
            },
            onImport = { cards ->
                var idx = shown.size
                val created = cards.map { c ->
                    idx++
                    c.toMappingCard(idx)
                }
                persist(shown + created)
                created.firstOrNull()?.let { highlightId = it.id }
                importing = false
            },
        )
    }

    val clearTarget = pendingClear?.let { pair -> shown.firstOrNull { it.id == pair.first } to pair.second }
    if (clearTarget != null && clearTarget.first != null) {
        val card = clearTarget.first!!
        val section = clearTarget.second
        AlertDialog(
            onDismissRequest = { pendingClear = null },
            title = { Text(I18n.t("确认清空")) },
            text = { Text(sectionTitle(section) + I18n.t("？该操作不可撤销")) },
            confirmButton = {
                TextButton(onClick = {
                    val next = when (section) {
                        SEC_TRIGGER -> card.copy(triggerIds = emptyList())
                        SEC_MONITOR -> card.copy(monitorIds = emptyList())
                        else -> card.copy(actionIds = emptyList())
                    }
                    persist(shown.map { if (it.id == card.id) next else it })
                    pendingClear = null
                }) { Text(I18n.t("确定")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingClear = null }) { Text(I18n.t("取消")) }
            },
        )
    }
}

private fun sectionTitle(section: String): String = when (section) {
    SEC_TRIGGER -> I18n.t("清空\"当…\"")
    SEC_MONITOR -> I18n.t("清空\"若…\"")
    else -> I18n.t("清空\"就…\"")
}

@Composable
private fun MappingCardView(
    card: MappingCard,
    settings: AppSettings,
    repo: SettingsRepository,
    scope: CoroutineScope,
    onUpdate: (MappingCard) -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onClear: (String) -> Unit,
    onOpenFull: () -> Unit,
) {
    var renaming by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Pair<String, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .animateContentSize(tween(200))
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (card.enabled) MaterialTheme.colorScheme.surfaceContainerLow
                else MaterialTheme.colorScheme.surfaceContainerLowest,
            )
            .padding(vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = card.enabled,
                onCheckedChange = { onUpdate(card.copy(enabled = it)) },
            )
            Text(
                text = card.name.ifBlank { I18n.t("未命名映射卡") },
                color = if (card.enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.weight(1f).clickable { renaming = true },
            )
            IconButton(onClick = { onUpdate(card.copy(collapsed = !card.collapsed)) }) {
                Icon(
                    imageVector = if (card.collapsed) Icons.Filled.Add else Icons.Filled.Remove,
                    contentDescription = I18n.t("卡片模式"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onOpenFull) {
                Icon(
                    Icons.Filled.Fullscreen,
                    contentDescription = I18n.t("全屏"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnchoredMenu(
                expanded = moreOpen,
                onDismiss = { moreOpen = false },
                anchor = {
                    IconButton(onClick = { moreOpen = true }) {
                        Icon(
                            Icons.Filled.MoreHoriz,
                            contentDescription = I18n.t("更多"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            ) { close ->
                MenuItem(I18n.t("重命名")) { close(); renaming = true }
                MenuItem(I18n.t("复制")) { close(); onCopy() }
                MenuItem(I18n.t("清空\"当…\"")) { close(); onClear(SEC_TRIGGER) }
                MenuItem(I18n.t("清空\"若…\"")) { close(); onClear(SEC_MONITOR) }
                MenuItem(I18n.t("清空\"就…\"")) { close(); onClear(SEC_ACTION) }
                MenuItem(
                    I18n.t("删除"),
                    leading = { Icon(Icons.Filled.Delete, null) },
                    destructive = true,
                ) { close(); onDelete() }
            }
        }

        if (!card.collapsed) {
            MappingLabelRow(
                label = I18n.t("当"),
                right = I18n.t("任一触发"),
                onRightClick = null,
            )
            ComponentChipStrip(
                card = card,
                section = SEC_TRIGGER,
                onItemClick = { id -> editing = SEC_TRIGGER to id },
                onAdd = { id -> onUpdate(card.copy(triggerIds = card.triggerIds + id)) },
                onRemove = { id -> onUpdate(card.copy(triggerIds = card.triggerIds - id)) },
            )
            MappingConditionRow(
                label = I18n.t("若"),
                selected = card.conditionMode,
                onSelect = { mode -> onUpdate(card.copy(conditionMode = mode)) },
            )
            ComponentChipStrip(
                card = card,
                section = SEC_MONITOR,
                onItemClick = { id -> editing = SEC_MONITOR to id },
                onAdd = { id -> onUpdate(card.copy(monitorIds = card.monitorIds + id)) },
                onRemove = { id -> onUpdate(card.copy(monitorIds = card.monitorIds - id)) },
            )
            MappingLabelRow(label = I18n.t("就"), right = I18n.t("顺序执行"), onRightClick = null)
            ComponentChipStrip(
                card = card,
                section = SEC_ACTION,
                onItemClick = { id -> editing = SEC_ACTION to id },
                onAdd = { id -> onUpdate(card.copy(actionIds = card.actionIds + id)) },
                onRemove = { id -> onUpdate(card.copy(actionIds = card.actionIds - id)) },
            )
        }
    }

    if (renaming) {
        var text by remember { mutableStateOf(card.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(I18n.t("重命名映射卡")) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(I18n.t("名称")) },
                    shape = RoundedCornerShape(12.dp),
                    colors = longTextFieldColors(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdate(card.copy(name = text.trim()))
                    renaming = false
                }) { Text(I18n.t("确定")) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = false }) { Text(I18n.t("取消")) }
            },
        )
    }

    val target = editing
    if (target != null) {
        ComponentParamDialog(
            section = target.first,
            componentId = target.second,
            card = card,
            settings = settings,
            repo = repo,
            scope = scope,
            onDismiss = { editing = null },
            onSave = { updated -> onUpdate(updated); editing = null },
        )
    }
}

@Composable
private fun MappingLabelRow(
    label: String,
    right: String,
    onRightClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.weight(1f))
        Text(
            text = right,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            modifier = if (onRightClick != null) {
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onRightClick() }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            } else {
                Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            },
        )
    }
}

@Composable
private fun MappingConditionRow(
    label: String,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.weight(1f))
        ChoiceText(I18n.t("全部满足"), selected == "all") { onSelect("all") }
        Spacer(Modifier.width(4.dp))
        ChoiceText(I18n.t("任一满足"), selected == "any") { onSelect("any") }
    }
}

@Composable
private fun ChoiceText(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = text,
        color = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

@Composable
private fun ComponentChipStrip(
    card: MappingCard,
    section: String,
    onItemClick: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val chosen = when (section) {
        SEC_TRIGGER -> card.triggerIds
        SEC_MONITOR -> card.monitorIds
        else -> card.actionIds
    }
    var addOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 12.dp, top = 2.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chosen.forEach { id ->
            key(id) {
                val enter = remember {
                    androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true }
                }
                AnimatedVisibility(
                    visibleState = enter,
                    enter = fadeIn(tween(180)) +
                        androidx.compose.animation.expandHorizontally(tween(220), expandFrom = Alignment.Start) +
                        androidx.compose.animation.scaleIn(
                            animationSpec = tween(220),
                            initialScale = 0.85f,
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f),
                        ),
                ) {
                    val summary = componentSummary(card, section, id)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.secondaryContainer)
                            .clickable { onItemClick(id) }
                            .padding(start = 10.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = labelOf(section, id) + if (summary.isBlank()) "" else " ($summary)",
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                        IconButton(
                            onClick = { onRemove(id) },
                            modifier = Modifier.size(22.dp),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = I18n.t("移除"),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
        Box {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable { addOpen = true }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = I18n.t("添加"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = when (section) {
                        SEC_TRIGGER -> I18n.t("添加触发组件")
                        SEC_MONITOR -> I18n.t("添加监测组件")
                        else -> I18n.t("添加告警组件")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            ComponentPicker(
                expanded = addOpen,
                section = section,
                onDismiss = { addOpen = false },
                onPick = { id -> if (!chosen.contains(id)) onAdd(id) },
            )
        }
    }
}

/** 导入首页色块顺序：当前配置集 → 全局 → 其余配置集；当前配置集与全局显示固定名称。 */
private fun orderedSets(
    sets: List<AlertConfigSet>,
    activeId: String,
): List<Pair<AlertConfigSet, String>> {
    val active = sets.firstOrNull { it.id == activeId && it.id != BUILTIN_CONFIG_SET_ID }
    val builtin = sets.firstOrNull { it.id == BUILTIN_CONFIG_SET_ID }
    val rest = sets.filter { it.id != activeId && it.id != BUILTIN_CONFIG_SET_ID }
    val out = mutableListOf<Pair<AlertConfigSet, String>>()
    if (active != null) out.add(active to I18n.t("当前配置集"))
    if (builtin != null) out.add(builtin to I18n.t("全局"))
    rest.forEach { out.add(it to it.name.ifBlank { I18n.t("未命名配置集") }) }
    return out
}

@Composable
private fun ImportFromConfigSetDialog(
    sets: List<AlertConfigSet>,
    initialSetId: String,
    activeId: String,
    onDismiss: () -> Unit,
    onAddCard: (String) -> Unit,
    onImport: (List<AlertConfigCard>) -> Unit,
) {
    var setId by remember {
        mutableStateOf(
            sets.firstOrNull { it.id == initialSetId }?.id ?: sets.firstOrNull()?.id.orEmpty(),
        )
    }
    var picked by remember { mutableStateOf(emptySet<String>()) }
    val set = sets.firstOrNull { it.id == setId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t("从配置集导入映射表")) },
        text = {
            Column {
                Text(
                    text = I18n.t("① 选择单个配置集"),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                if (sets.isEmpty()) {
                    Text(
                        text = I18n.t("（暂无配置集，请先在配置集中新建）"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        orderedSets(sets, activeId).forEach { entry ->
                            ConfigSetBlock(
                                set = entry.first,
                                selected = entry.first.id == setId,
                                onClick = {
                                    setId = entry.first.id
                                    picked = emptySet()
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = I18n.t("② 勾选要导入的配置卡"),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                if (set == null || set.cards.isEmpty()) {
                    Text(
                        text = I18n.t("该配置集暂无配置卡"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 200.dp).verticalScroll(rememberScrollState()),
                    ) {
                        set.cards.forEach { card ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        picked = if (card.id in picked) picked - card.id else picked + card.id
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = card.id in picked,
                                    onCheckedChange = { on ->
                                        picked = if (on) picked + card.id else picked - card.id
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.name.ifBlank { I18n.t("未命名配置卡") },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                    )
                                    Text(
                                        text = I18n.t("触发") + " ${card.triggers.size} · " +
                                            I18n.t("告警") + " ${card.actions.size}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                    )
                                }
                            }
                        }
                    }
                    if (set.id != BUILTIN_CONFIG_SET_ID) {
                        TextButton(onClick = { onAddCard(set.id) }) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(I18n.t("将当前配置存为配置卡"), fontSize = 13.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = set != null && picked.isNotEmpty(),
                onClick = {
                    val chosen = set?.cards?.filter { it.id in picked } ?: emptyList()
                    if (chosen.isNotEmpty()) onImport(chosen)
                },
            ) { Text(I18n.t("导入") + "(${picked.size})") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(I18n.t("取消")) } },
    )
}

@Composable
private fun AnchoredMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    anchor: @Composable () -> Unit,
    content: @Composable (close: () -> Unit) -> Unit,
) {
    Box {
        anchor()
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismiss,
            properties = PopupProperties(focusable = true),
        ) {
            content { onDismiss() }
        }
    }
}

/** 添加组件：底部弹出的可滑动列表选择面板。 */
@Composable
private fun ComponentPicker(
    expanded: Boolean,
    section: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    // 打开时挂载 Popup；关闭时先播放退出动画再卸载。
    // show 先保持 false，等 Popup 完成一帧布局后再置 true，确保进入动画一定触发。
    var mounted by remember { mutableStateOf(expanded) }
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            mounted = true
            androidx.compose.runtime.withFrameNanos { }
            show = true
        } else {
            show = false
            kotlinx.coroutines.delay(280)
            mounted = false
        }
    }
    if (!mounted) return
    val items = catalogOf(section)
    Popup(
        properties = PopupProperties(focusable = true, dismissOnBackPress = true),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 遮罩淡入淡出
            AnimatedVisibility(
                visible = show,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(160)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.35f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onDismiss() },
                        ),
                )
            }
            // 底部面板上滑进入 / 下滑退出
            AnimatedVisibility(
                visible = show,
                enter = androidx.compose.animation.slideInVertically(tween(300)) { it } + fadeIn(tween(240)),
                exit = androidx.compose.animation.slideOutVertically(tween(240)) { it } + fadeOut(tween(180)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
            Surface(
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 12.dp)
                    .heightIn(max = 420.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = when (section) {
                            SEC_TRIGGER -> I18n.t("选择触发组件")
                            SEC_MONITOR -> I18n.t("选择监测组件")
                            else -> I18n.t("选择告警组件")
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 10.dp),
                    )
                    // 标题与选项之间加分隔线，拉开层级
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    )
                    Spacer(Modifier.height(4.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                    ) {
                        items.forEach { def ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPick(def.id)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = def.label,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun MenuItem(
    text: String,
    leading: (@Composable () -> Unit)? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            color = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
        )
    }
}

@Composable
private fun MappingCardFullScreen(
    card: MappingCard,
    settings: AppSettings,
    repo: SettingsRepository,
    scope: CoroutineScope,
    onBack: () -> Unit,
    onUpdate: (MappingCard) -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onClear: (String) -> Unit,
) {
    var moreOpen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Pair<String, String>?>(null) }

    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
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
                        text = card.name.ifBlank { I18n.t("未命名映射卡") },
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f).clickable { renaming = true },
                    )
                    Box {
                        IconButton(onClick = { moreOpen = true }) {
                            Icon(
                                Icons.Filled.MoreHoriz,
                                contentDescription = I18n.t("更多"),
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        DropdownMenu(expanded = moreOpen, onDismissRequest = { moreOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(I18n.t("重命名")) },
                                onClick = { moreOpen = false; renaming = true },
                            )
                            DropdownMenuItem(
                                text = { Text(I18n.t("复制")) },
                                onClick = { moreOpen = false; onCopy() },
                            )
                            DropdownMenuItem(
                                text = { Text(I18n.t("清空\"当…\"")) },
                                onClick = { moreOpen = false; onClear(SEC_TRIGGER) },
                            )
                            DropdownMenuItem(
                                text = { Text(I18n.t("清空\"若…\"")) },
                                onClick = { moreOpen = false; onClear(SEC_MONITOR) },
                            )
                            DropdownMenuItem(
                                text = { Text(I18n.t("清空\"就…\"")) },
                                onClick = { moreOpen = false; onClear(SEC_ACTION) },
                            )
                            DropdownMenuItem(
                                text = { Text(I18n.t("删除")) },
                                onClick = { moreOpen = false; onDelete() },
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    FullSectionHeader(
                        label = I18n.t("当"),
                        right = I18n.t("任一触发"),
                        onRightClick = null,
                    )
                    DraggableComponentList(
                        card = card,
                        section = SEC_TRIGGER,
                        onReorder = { from, to ->
                            val list = card.triggerIds.toMutableList()
                            list.add(to, list.removeAt(from))
                            onUpdate(card.copy(triggerIds = list))
                        },
                        onItemClick = { id -> editing = SEC_TRIGGER to id },
                        onRemove = { id -> onUpdate(card.copy(triggerIds = card.triggerIds - id)) },
                    )
                    var triggerAdd by remember { mutableStateOf(false) }
                    AddComponentButton(I18n.t("添加触发组件")) { triggerAdd = true }
                    ComponentPicker(
                        expanded = triggerAdd,
                        section = SEC_TRIGGER,
                        onDismiss = { triggerAdd = false },
                        onPick = { id ->
                            if (!card.triggerIds.contains(id)) {
                                onUpdate(card.copy(triggerIds = card.triggerIds + id))
                            }
                        },
                    )

                    FullConditionHeader(
                        label = I18n.t("若"),
                        selected = card.conditionMode,
                        onSelect = { mode -> onUpdate(card.copy(conditionMode = mode)) },
                    )
                    DraggableComponentList(
                        card = card,
                        section = SEC_MONITOR,
                        onReorder = { from, to ->
                            val list = card.monitorIds.toMutableList()
                            list.add(to, list.removeAt(from))
                            onUpdate(card.copy(monitorIds = list))
                        },
                        onItemClick = { id -> editing = SEC_MONITOR to id },
                        onRemove = { id -> onUpdate(card.copy(monitorIds = card.monitorIds - id)) },
                    )
                    var monitorAdd by remember { mutableStateOf(false) }
                    AddComponentButton(I18n.t("添加监测组件")) { monitorAdd = true }
                    ComponentPicker(
                        expanded = monitorAdd,
                        section = SEC_MONITOR,
                        onDismiss = { monitorAdd = false },
                        onPick = { id ->
                            if (!card.monitorIds.contains(id)) {
                                onUpdate(card.copy(monitorIds = card.monitorIds + id))
                            }
                        },
                    )

                    FullSectionHeader(label = I18n.t("就"), right = I18n.t("顺序执行"), onRightClick = null)
                    DraggableComponentList(
                        card = card,
                        section = SEC_ACTION,
                        onReorder = { from, to ->
                            val list = card.actionIds.toMutableList()
                            list.add(to, list.removeAt(from))
                            onUpdate(card.copy(actionIds = list))
                        },
                        onItemClick = { id -> editing = SEC_ACTION to id },
                        onRemove = { id -> onUpdate(card.copy(actionIds = card.actionIds - id)) },
                    )
                    var actionAdd by remember { mutableStateOf(false) }
                    AddComponentButton(I18n.t("添加告警组件")) { actionAdd = true }
                    ComponentPicker(
                        expanded = actionAdd,
                        section = SEC_ACTION,
                        onDismiss = { actionAdd = false },
                        onPick = { id ->
                            if (!card.actionIds.contains(id)) {
                                onUpdate(card.copy(actionIds = card.actionIds + id))
                            }
                        },
                    )
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    val target = editing
    if (target != null) {
        ComponentParamDialog(
            section = target.first,
            componentId = target.second,
            card = card,
            settings = settings,
            repo = repo,
            scope = scope,
            onDismiss = { editing = null },
            onSave = { updated -> onUpdate(updated); editing = null },
        )
    }

    if (renaming) {
        var text by remember { mutableStateOf(card.name) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text(I18n.t("重命名映射卡")) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(I18n.t("名称")) },
                    shape = RoundedCornerShape(12.dp),
                    colors = longTextFieldColors(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdate(card.copy(name = text.trim()))
                    renaming = false
                }) { Text(I18n.t("确定")) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = false }) { Text(I18n.t("取消")) }
            },
        )
    }
}

@Composable
private fun FullSectionHeader(
    label: String,
    right: String,
    onRightClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = right,
            color = MaterialTheme.colorScheme.primary,
            fontSize = 13.sp,
            modifier = if (onRightClick != null) {
                Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onRightClick() }
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            } else {
                Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            },
        )
    }
}

@Composable
private fun FullConditionHeader(
    label: String,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.width(8.dp))
        ChoiceText(I18n.t("全部满足"), selected == "all") { onSelect("all") }
        Spacer(Modifier.width(4.dp))
        ChoiceText(I18n.t("任一满足"), selected == "any") { onSelect("any") }
    }
}

@Composable
private fun DraggableComponentList(
    card: MappingCard,
    section: String,
    onReorder: (Int, Int) -> Unit,
    onItemClick: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val ids = when (section) {
        SEC_TRIGGER -> card.triggerIds
        SEC_MONITOR -> card.monitorIds
        else -> card.actionIds
    }
    if (ids.isEmpty()) {
        Text(
            text = I18n.t("（暂无组件，点击下方按钮添加）"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 20.dp, end = 16.dp, bottom = 6.dp),
        )
        return
    }
    val density = LocalDensity.current
    val rowHeightPx = with(density) { 52.dp.toPx() }
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        ids.forEachIndexed { index, id ->
            key(id) {
            val enter = remember {
                androidx.compose.animation.core.MutableTransitionState(false).apply { targetState = true }
            }
            AnimatedVisibility(
                visibleState = enter,
                enter = fadeIn(tween(180)) + expandVertically(tween(220)),
            ) {
            Column {
            var dragY by remember { mutableFloatStateOf(0f) }
            var dragging by remember { mutableStateOf(false) }
            val summary = componentSummary(card, section, id)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .zIndex(if (dragging) 1f else 0f)
                    .graphicsLayer { translationY = if (dragging) dragY else 0f }
                    .pointerInput(ids.size) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = { dragging = true },
                            onDrag = { change, amount ->
                                change.consume()
                                dragY += amount.y
                            },
                            onDragEnd = {
                                val shift = (dragY / rowHeightPx).toInt()
                                val target = (index + shift).coerceIn(0, ids.lastIndex)
                                if (target != index) onReorder(index, target)
                                dragging = false
                                dragY = 0f
                            },
                            onDragCancel = { dragging = false; dragY = 0f },
                        )
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable { onItemClick(id) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.DragHandle,
                    contentDescription = I18n.t("拖拽排序"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = labelOf(section, id),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                    )
                    if (summary.isNotBlank()) {
                        Text(
                            text = summary,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                        )
                    }
                }
                IconButton(onClick = { onRemove(id) }) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = I18n.t("移除"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            }
            }
            }
        }
    }
}

@Composable
private fun AddComponentButton(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .padding(start = 20.dp, top = 2.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun ComponentParamDialog(
    section: String,
    componentId: String,
    card: MappingCard,
    settings: AppSettings,
    repo: SettingsRepository,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onSave: (MappingCard) -> Unit,
) {
    fun value(key: String): String = card.param(section, componentId, key)

    // 与全局触发阈值完全相同的弹窗
    if (section == SEC_TRIGGER && componentId in setOf("motion", "human", "audio", "accel")) {
        val sensKey = when (componentId) {
            "motion" -> "amp"
            "human" -> "points"
            "audio" -> "db"
            else -> "g"
        }
        val defaultSens = when (componentId) {
            "motion" -> settings.motionSens
            "human" -> settings.humanSens
            "audio" -> settings.audioSens
            else -> settings.accelSens
        }
        val defaultDur = when (componentId) {
            "motion" -> settings.motionDurMs
            "human" -> settings.humanDurMs
            "audio" -> settings.audioDurMs
            else -> settings.accelDurMs
        }
        ThresholdDialog(
            type = componentId,
            sens = value(sensKey).toIntOrNull() ?: defaultSens,
            durMs = value("dur").toIntOrNull() ?: defaultDur,
            onSave = { s, d ->
                onSave(
                    card
                        .withParam(section, componentId, sensKey, s.toString())
                        .withParam(section, componentId, "dur", d.toString()),
                )
            },
            onDismiss = onDismiss,
        )
        return
    }

    // 与全局「系统触发阈值」完全相同的弹窗
    if (section == SEC_TRIGGER &&
        componentId in setOf("battery_low", "battery_high", "record_duration")
    ) {
        val key = if (componentId == "record_duration") "minutes" else "percent"
        val default = when (componentId) {
            "battery_low" -> settings.batteryLowPercent
            "battery_high" -> settings.batteryHighPercent
            else -> settings.recordDurationMin
        }
        SystemThresholdDialog(
            type = componentId,
            value = value(key).toIntOrNull() ?: default,
            onSave = { v ->
                // 系统触发阈值由全局监测器产生，组件设置同时写回全局值
                scope.launch {
                    when (componentId) {
                        "battery_low" -> repo.setBatteryLowPercent(v)
                        "battery_high" -> repo.setBatteryHighPercent(v)
                        else -> repo.setRecordDurationMin(v)
                    }
                }
                onSave(card.withParam(section, componentId, key, v.toString()))
            },
            onDismiss = onDismiss,
        )
        return
    }

    // 每个 ping 组件可单独设置监测 IP；留空则沿用全局 IP
    if (section == SEC_TRIGGER && componentId in setOf("ping_lost", "ping_online")) {
        PingTargetDialog(
            host = value("host"),
            intervalSec = value("interval").toIntOrNull() ?: settings.pingIntervalSec,
            failCount = value("fails").toIntOrNull() ?: settings.pingFailCount,
            onSave = { host, interval, fails ->
                onSave(
                    card
                        .withParam(section, componentId, "host", host)
                        .withParam(section, componentId, "interval", interval.toString())
                        .withParam(section, componentId, "fails", fails.toString()),
                )
            },
            onDismiss = onDismiss,
        )
        return
    }

    // 与全局「自定义通知」完全相同的弹窗（映射卡保存自己的内容，留空则用全局）
    if (section == SEC_ACTION && componentId == "notification") {
        NotificationContentDialog(
            content = value("text").ifBlank { settings.notificationContent },
            onSave = { text -> onSave(card.withParam(section, componentId, "text", text)) },
            onDismiss = onDismiss,
        )
        return
    }

    // 与全局「闪光灯设定」完全相同的弹窗
    if (section == SEC_ACTION && componentId == "flashlight") {
        FlashlightSettingsDialog(
            times = value("times").toIntOrNull() ?: settings.flashTimes,
            onSave = { times -> onSave(card.withParam(section, componentId, "times", times.toString())) },
            onDismiss = onDismiss,
        )
        return
    }

    // 与全局「选择音频」相同的资源列表与导入入口
    if (section == SEC_ACTION && componentId == "sound_record") {
        MappingSoundDialog(
            card = card,
            section = section,
            componentId = componentId,
            settings = settings,
            repo = repo,
            scope = scope,
            onDismiss = onDismiss,
            onSave = onSave,
        )
        return
    }

    // 与全局「选择铃声」相同的资源列表
    if (section == SEC_ACTION && componentId == "ring") {
        MappingRingDialog(
            card = card,
            section = section,
            componentId = componentId,
            settings = settings,
            onDismiss = onDismiss,
            onSave = onSave,
        )
        return
    }

    // 其余项目沿用统一输入弹窗（标签与全局一致）
    val specs = paramSpecs(section, componentId)
    val values = specs.associate { spec -> spec.key to card.param(section, componentId, spec.key) }
    var draft by remember { mutableStateOf(values) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(labelOf(section, componentId)) },
        text = {
            Column {
                if (specs.isEmpty()) {
                    Text(I18n.t("该项无需额外设置"), fontSize = 14.sp)
                } else {
                    specs.forEach { spec ->
                        OutlinedTextField(
                            value = draft[spec.key].orEmpty(),
                            onValueChange = { draft = draft + (spec.key to it) },
                            label = { Text(spec.label) },
                            singleLine = true,
                            placeholder = spec.placeholder?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (spec.numeric) KeyboardType.Number else KeyboardType.Text,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = longTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                var next = card
                specs.forEach { spec ->
                    val v = draft[spec.key].orEmpty()
                    if (v.isNotBlank()) next = next.withParam(section, componentId, spec.key, v)
                }
                onSave(next)
            }) { Text(I18n.t("确定")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(I18n.t("取消")) } },
    )
}

@Composable
private fun MappingSoundDialog(
    card: MappingCard,
    section: String,
    componentId: String,
    settings: AppSettings,
    repo: SettingsRepository,
    scope: CoroutineScope,
    onDismiss: () -> Unit,
    onSave: (MappingCard) -> Unit,
) {
    val context = LocalContext.current
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                importAudioFromUri(context, uri)
            }
            if (saved != null && saved !in settings.soundFiles) {
                repo.setSoundFiles(settings.soundFiles + saved)
            }
        }
    }
    val current = card.param(section, componentId, "file")
    SelectPopupDialog(
        title = I18n.t("选择音频"),
        items = buildList {
            settings.soundFiles.sorted().forEach { name ->
                add(
                    UpdatableItem(
                        token = name,
                        title = name,
                        onDelete = {
                            scope.launch {
                                kotlin.runCatching {
                                    cn.oarc.sleepymonitor.utils.FileHelper.importAudioFile(context, name).delete()
                                }
                                repo.setSoundFiles(settings.soundFiles - name)
                                if (settings.soundSelected == name) repo.setSoundSelected("")
                            }
                            if (current == name) {
                                onSave(card.withParam(section, componentId, "file", ""))
                            } else {
                                onDismiss()
                            }
                        },
                    ),
                )
            }
        },
        selectedToken = current.ifBlank { settings.soundSelected },
        onConfirm = { sel -> onSave(card.withParam(section, componentId, "file", sel)) },
        onDismiss = onDismiss,
        onImport = {
            // 不关闭弹窗，保持 launcher 注册；导入完成后列表会自动刷新
            picker.launch(arrayOf("audio/*"))
        },
    )
}

@Composable
private fun MappingRingDialog(
    card: MappingCard,
    section: String,
    componentId: String,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (MappingCard) -> Unit,
) {
    val context = LocalContext.current
    val presets = remember(context) { systemRingtonePresets(context) }
    val current = card.param(section, componentId, "file")
    SelectPopupDialog(
        title = I18n.t("选择铃声"),
        items = buildList {
            add(UpdatableItem("", I18n.t("默认闹铃（系统）")))
            presets.forEach { (title, token) -> add(UpdatableItem(token, title)) }
        },
        selectedToken = current.ifBlank { settings.ringSelected },
        onConfirm = { sel -> onSave(card.withParam(section, componentId, "file", sel)) },
        onDismiss = onDismiss,
    )
}
