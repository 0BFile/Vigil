package cn.oarc.sleepymonitor.ui.history

data class HistoryEvent(
    val label: String,
    val startSec: Int,
    val endSec: Int?,
)

data class HistoryItem(
    val id: Long,
    val startText: String,
    val location: String,
    val sizeBytes: Long,
    val durationSec: Int,
    val events: List<HistoryEvent>,
) {
    val sizeText: String
        get() {
            val mb = sizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1fMB", mb)
            else "${sizeBytes / 1024}KB"
        }
    val durationText: String
        get() = String.format(java.util.Locale.US, "%02d:%02d", durationSec / 60, durationSec % 60)
}

object HistoryRepository {

    private val items = listOf(
        HistoryItem(
            id = 1L,
            startText = "2026-08-24 14:32",
            location = "北京·朝阳区",
            sizeBytes = 25_690_112L,
            durationSec = 30,
            events = listOf(
                HistoryEvent("人形检测", 12, 18),
                HistoryEvent("画面变化", 26, 31),
            ),
        ),
        HistoryItem(
            id = 2L,
            startText = "2026-08-24 12:15",
            location = "北京·海淀区",
            sizeBytes = 8_601_600L,
            durationSec = 10,
            events = listOf(HistoryEvent("音量监测", 4, 6)),
        ),
        HistoryItem(
            id = 3L,
            startText = "2026-08-24 11:32",
            location = "北京·朝阳区",
            sizeBytes = 41_943_040L,
            durationSec = 55,
            events = listOf(
                HistoryEvent("人形检测", 8, 15),
                HistoryEvent("加速度计", 40, 44),
            ),
        ),
        HistoryItem(
            id = 4L,
            startText = "2026-08-24 10:15",
            location = "北京·海淀区",
            sizeBytes = 17_825_792L,
            durationSec = 22,
            events = emptyList(),
        ),
        HistoryItem(
            id = 5L,
            startText = "2026-08-23 09:32",
            location = "北京·朝阳区",
            sizeBytes = 34_603_008L,
            durationSec = 48,
            events = listOf(HistoryEvent("画面变化", 5, 9)),
        ),
        HistoryItem(
            id = 6L,
            startText = "2026-08-23 08:11",
            location = "北京·朝阳区",
            sizeBytes = 2_097_152L,
            durationSec = 5,
            events = emptyList(),
        ),
    )

    fun snapshot(): List<HistoryItem> = items
}
