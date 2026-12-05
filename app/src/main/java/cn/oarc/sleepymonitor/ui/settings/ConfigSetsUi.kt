package cn.oarc.sleepymonitor.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.data.AlertConfigCard
import cn.oarc.sleepymonitor.data.AlertConfigSet
import cn.oarc.sleepymonitor.data.AppSettings
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.ui.i18n.I18n
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** 内置「全局(不可编辑)」配置集：默认选中，不可删除/重命名/修改。 */
const val BUILTIN_CONFIG_SET_ID = "builtin_global"
const val BUILTIN_CONFIG_CARD_ID = "builtin_global_card"

/** 展示用配置集列表：内置全局集始终在首位，其余为用户配置集。 */
fun visibleConfigSets(settings: AppSettings): List<AlertConfigSet> {
    val builtin = AlertConfigSet.fromSettings(I18n.t("全局"), settings).copy(
        id = BUILTIN_CONFIG_SET_ID,
        cards = listOf(
            AlertConfigCard.fromSettings(I18n.t("当前配置"), settings)
                .copy(id = BUILTIN_CONFIG_CARD_ID),
        ),
    )
    val stored = AlertConfigSet.decode(settings.configSets)
        .filter { it.id != BUILTIN_CONFIG_SET_ID }
    return listOf(builtin) + stored
}

fun activeConfigSetId(settings: AppSettings): String =
    settings.activeConfigSet.ifBlank { BUILTIN_CONFIG_SET_ID }

/** 配置集色块：选中高亮，右侧箭头；内置全局集不可修改（无更多菜单）。 */
@Composable
fun ConfigSetBlock(
    set: AlertConfigSet,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            // 未选中项加描边，与选中项的填充高亮形成区分
            .then(
                if (selected) Modifier
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), shape),
            )
            .combinedClickableCompat(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 12.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = set.name.ifBlank { I18n.t("未命名配置集") },
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            maxLines = 1,
        )
        // 只有选中项保留箭头；未选中项不再显示
        if (selected) {
            Spacer(Modifier.width(2.dp))
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
): Modifier = this.combinedClickable(onClick = onClick, onLongClick = onLongClick)

/**
 * 配置集：快速切换多套「触发 + 告警」配置。
 * 选中某个配置集后，当前配置的修改会立即写回该配置集；内置「全局」只读。
 */
@Composable
fun ConfigSetsSection(
    repo: SettingsRepository,
    settings: AppSettings,
    scope: CoroutineScope,
) {
    var open by remember { mutableStateOf(false) }
    val sets = remember(settings.configSets, settings.signatureForPresets()) {
        visibleConfigSets(settings)
    }
    val activeId = activeConfigSetId(settings)
    val activeName = sets.firstOrNull { it.id == activeId }?.name

    SubRow(
        title = I18n.t("配置集"),
        summary = activeName?.ifBlank { I18n.t("未命名配置集") } ?: I18n.t("未选择"),
        onClick = { open = true },
    )

    // 修改后立刻保存：当前配置变化时写回选中的配置集（内置全局集跟随当前配置，无需写库）
    val signature = AlertConfigSet.fromSettings("", settings).signature()
    LaunchedEffect(signature, activeId) {
        if (activeId == BUILTIN_CONFIG_SET_ID) return@LaunchedEffect
        val list = AlertConfigSet.decode(settings.configSets).toMutableList()
        val at = list.indexOfFirst { it.id == activeId }
        if (at < 0) return@LaunchedEffect
        val current = list[at]
        if (current.signature() == signature) return@LaunchedEffect
        list[at] = AlertConfigSet.fromSettings(current.name, settings).copy(id = current.id)
        repo.setConfigSets(AlertConfigSet.encode(list))
    }

    if (open) {
        ConfigSetsDialog(
            sets = sets,
            activeId = activeId,
            onDismiss = { open = false },
            onSelect = { id ->
                // 选中即切换：用户配置集直接套用；「全局」回到当前实时配置
                scope.launch {
                    repo.setActiveConfigSet(if (id == BUILTIN_CONFIG_SET_ID) "" else id)
                    val target = sets.firstOrNull { it.id == id }
                    if (id != BUILTIN_CONFIG_SET_ID && target != null) {
                        repo.setAlertTriggers(target.triggers.toSet())
                        repo.setAlertActions(target.actions.toSet())
                        repo.setMotionThreshold(target.motionSens, target.motionDurMs)
                        repo.setHumanThreshold(target.humanSens, target.humanDurMs)
                        repo.setAudioThreshold(target.audioSens, target.audioDurMs)
                        repo.setAccelThreshold(target.accelSens, target.accelDurMs)
                        repo.setFlashTimes(target.flashTimes)
                    }
                }
            },
            onRename = { id, name ->
                if (id == BUILTIN_CONFIG_SET_ID) return@ConfigSetsDialog
                val list = storedSets(settings).toMutableList()
                val at = list.indexOfFirst { it.id == id }
                if (at >= 0) {
                    list[at] = list[at].copy(name = name)
                    scope.launch { repo.setConfigSets(AlertConfigSet.encode(list)) }
                }
            },
            onDelete = { id ->
                if (id == BUILTIN_CONFIG_SET_ID) return@ConfigSetsDialog
                val list = storedSets(settings).filterNot { it.id == id }
                scope.launch {
                    repo.setConfigSets(AlertConfigSet.encode(list))
                    if (activeId == id) repo.setActiveConfigSet("")
                }
            },
            onCreate = {
                // 新建为空白配置集：不复制当前配置，也不改变当前选中项
                val name = I18n.t("配置集") + " " + (storedSets(settings).size + 1)
                val set = AlertConfigSet(name = name)
                val list = storedSets(settings) + set
                scope.launch { repo.setConfigSets(AlertConfigSet.encode(list)) }
            },
        )
    }
}

private fun storedSets(settings: AppSettings): List<AlertConfigSet> =
    AlertConfigSet.decode(settings.configSets).filter { it.id != BUILTIN_CONFIG_SET_ID }

private fun AppSettings.signatureForPresets(): String =
    AlertConfigSet.fromSettings("", this).signature()

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConfigSetsDialog(
    sets: List<AlertConfigSet>,
    activeId: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onCreate: () -> Unit,
) {
    var renaming by remember { mutableStateOf<AlertConfigSet?>(null) }
    var menuFor by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(I18n.t("配置集")) },
        text = {
            Column {
                Text(
                    text = I18n.t("选中配置集即切换到该配置；「全局」为当前实时配置，不可修改"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    sets.forEach { set ->
                        val builtin = set.id == BUILTIN_CONFIG_SET_ID
                        Box {
                            ConfigSetBlock(
                                set = set,
                                selected = set.id == activeId,
                                onClick = {
                                    menuFor = null
                                    onSelect(set.id)
                                },
                                onLongClick = { if (!builtin) menuFor = set.id },
                            )
                            DropdownMenu(
                                expanded = menuFor == set.id,
                                onDismissRequest = { menuFor = null },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(I18n.t("重命名")) },
                                    leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                    onClick = {
                                        menuFor = null
                                        renaming = set
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(I18n.t("删除")) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, null) },
                                    onClick = {
                                        menuFor = null
                                        onDelete(set.id)
                                    },
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.padding(top = 6.dp))
                OutlinedButton(
                    onClick = onCreate,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(I18n.t("新建空白配置集"), fontSize = 13.sp, maxLines = 1)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(I18n.t("关闭")) } },
    )

    val target = renaming
    if (target != null) {
        var text by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text(I18n.t("重命名配置集")) },
            text = {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(I18n.t("名称")) },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(target.id, text.trim())
                    renaming = null
                }) { Text(I18n.t("确定")) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text(I18n.t("取消")) }
            },
        )
    }
}
