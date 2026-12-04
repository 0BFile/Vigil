package cn.oarc.sleepymonitor.ui.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

data class Strings(
    val settings: String,
    val groupIdTitle: Map<String, String>,
    val history: String,
    val noHistory: String,
    val search: String,
    val selected: String,
    val share: String,
    val delete: String,
    val cancel: String,
    val confirm: String,
    val filter: String,
    val sort: String,
    val multiSelect: String,
    val more: String,
    val detail: String,
    val events: String,
    val noEvents: String,
    val noVideoFile: String,
    val cannotJump: String,
    val deleted: String,
    val previewVersion: String,
    val recording: String,
    val monitoring: String,
    val notRecording: String,
    val lockHint: String,
    val cameraDisabled: String,
    val missingPermFmt: String,
    val disabledSuffix: String,
    val savedTo: String,
    val isEn: Boolean = false,
) {
    fun groupTitle(id: String): String = groupIdTitle[id] ?: id

    /** 中文原文 → 当前语言（英文时查词典，未命中回退原文） */
    fun t(zh: String): String = if (isEn) ZH_EN[zh] ?: zh else zh
}

/** 全局语言（Compose State：读取即订阅，变更立即刷新所有界面；亦供非 Composable 环境使用） */
object I18n {
    var language by mutableStateOf("system")

    fun current(): Strings = stringsFor(language)

    fun t(zh: String): String = current().t(zh)
}

private val ZH = Strings(
    settings = "设置",
    groupIdTitle = mapOf(
        "general" to "通用与界面设置",
        "sampling" to "采样设置",
        "alerts" to "触发与告警设置",
        "record" to "录制设置",
        "playback" to "播放设置",
        "permissions" to "系统权限设置",
        "about" to "关于",
        "experimental" to "实验性设置",
    ),
    history = "历史记录",
    noHistory = "无历史事件",
    search = "搜索",
    selected = "已选",
    share = "分享",
    delete = "删除",
    cancel = "取消",
    confirm = "确定",
    filter = "筛选",
    sort = "排序",
    multiSelect = "多选",
    more = "更多",
    detail = "详情",
    events = "事件",
    noEvents = "暂无事件",
    noVideoFile = "无视频文件（仅事件记录）",
    cannotJump = "该记录无视频，无法跳转",
    deleted = "已删除",
    previewVersion = "预览版本",
    recording = "正在录制",
    monitoring = "正在监测",
    notRecording = "未在录制",
    lockHint = "锁定会打断监测",
    cameraDisabled = "摄象机已禁用",
    missingPermFmt = "缺少 %d 项权限",
    disabledSuffix = "已禁用",
    savedTo = "已保存到 Movies/SleepyMonitor",
    isEn = false,
)

private val EN = Strings(
    settings = "Settings",
    groupIdTitle = mapOf(
        "general" to "General & Interface",
        "sampling" to "Sampling",
        "alerts" to "Triggers & Alerts",
        "record" to "Recording",
        "playback" to "Playback",
        "permissions" to "Permissions",
        "about" to "About",
        "experimental" to "Experimental",
    ),
    history = "History",
    noHistory = "No history",
    search = "Search",
    selected = "Selected",
    share = "Share",
    delete = "Delete",
    cancel = "Cancel",
    confirm = "OK",
    filter = "Filter",
    sort = "Sort",
    multiSelect = "Select",
    more = "More",
    detail = "Detail",
    events = "Events",
    noEvents = "No events",
    noVideoFile = "No video (events only)",
    cannotJump = "No video to jump to",
    deleted = "Deleted",
    previewVersion = "Preview version",
    recording = "Recording",
    monitoring = "Monitoring",
    notRecording = "Not recording",
    lockHint = "Locking interrupts monitoring",
    cameraDisabled = "Camera disabled",
    missingPermFmt = "%d permissions missing",
    disabledSuffix = "disabled",
    savedTo = "Saved to Movies/SleepyMonitor",
    isEn = true,
)

val LocalStrings = staticCompositionLocalOf { ZH }

fun stringsFor(language: String): Strings = when (language) {
    "en" -> EN
    "zh" -> ZH
    else -> if (Locale.getDefault().language.startsWith("zh")) ZH else EN
}