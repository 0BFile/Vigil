package cn.oarc.sleepymonitor.ui.history

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import java.io.File
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import cn.oarc.sleepymonitor.data.SettingsRepository
import cn.oarc.sleepymonitor.utils.ClockFmt
import cn.oarc.sleepymonitor.utils.DiagLog
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.flow.first

data class HistoryEvent(
    val label: String,
    val startSec: Int,
    val endSec: Int?,
    val type: String = "",
)

/** 录制日志里按间隔记录的位置；sec 为相对录制起点的秒数 */
data class HistoryLocation(val sec: Int, val text: String)

/** 同一次录制被分片/切帧率拆出的单个视频文件 */
data class HistoryPart(
    val videoId: Long,
    val durationSec: Int,
    val sizeBytes: Long,
    val epochSec: Long,
    /** MediaStore / SAF / FileProvider URI，供播放与分享 */
    val uri: String? = null,
    /** App 内部文件的绝对路径，供删除与缩略图兜底 */
    val filePath: String? = null,
)

/** 日志中的分片点；sec 为相对录制起点的秒数，fps 为下一分片的实际帧率 */
data class HistorySplit(
    val sec: Int,
    val fps: Int,
    val reason: String,
)

data class HistoryItem(
    val id: Long,
    val videoId: Long = -1L,
    val startText: String,
    val location: String,
    val sizeBytes: Long,
    val durationSec: Int,
    val events: List<HistoryEvent>,
    /** 录制起点（epoch 秒），用于在视频窗显示「当时时间」 */
    val startEpochSec: Long = 0L,
    /** 按时间记录的位置（回放时随进度切换） */
    val locations: List<HistoryLocation> = emptyList(),
    /** 同一次录制的所有视频分片（按时长/大小/帧率切换拆分） */
    val parts: List<HistoryPart> = emptyList(),
    /** 第一段视频文件名，用于搜索 */
    val videoName: String = "",
    /** 第一段录制的实际帧率 */
    val initialFps: Int = 0,
    /** 分片点（事件列表用分隔线展示） */
    val splits: List<HistorySplit> = emptyList(),
) {
    val sizeText: String
        get() {
            val mb = sizeBytes / (1024.0 * 1024.0)
            return if (mb >= 1.0) String.format(java.util.Locale.US, "%.1fMB", mb)
            else "${sizeBytes / 1024}KB"
        }
    val durationText: String
        get() = String.format(java.util.Locale.US, "%02d:%02d", durationSec / 60, durationSec % 60)

    /** 搜索用：把文件名、日期、位置、时长、大小、事件类型与标签拼在一起（小写） */
    val searchText: String by lazy {
        buildString {
            append(videoName).append(' ')
            append(location).append(' ')
            append(startText).append(' ')
            append(durationText).append(' ')
            append(sizeText).append(' ')
            append((sizeBytes / 1024 / 1024).toString()).append("MB ")
            events.forEach {
                append(it.type).append(' ')
                append(it.label).append(' ')
            }
        }.lowercase()
    }
}

object HistoryRepository {

    private var cache: List<HistoryItem> = emptyList()

    fun snapshot(): List<HistoryItem> = cache

    private data class RawVideo(
        val id: Long,
        val name: String,
        val uri: String?,
        val filePath: String?,
        val epochSec: Long,
        val sizeBytes: Long,
        val durationSec: Int,
    )

    private data class LogEntry(
        val file: File,
        val epochStart: Long,
        val epochEnd: Long,
        val durationMs: Long,
        val events: List<HistoryEvent>,
        val locations: List<HistoryLocation> = emptyList(),
        val initialFps: Int = 0,
        val splits: List<HistorySplit> = emptyList(),
    )

    private val evTokenRegex = Regex("""(\w+)=(?:"([^"]*)"|(\S+))""")

    /**
     * 同一类型事件的最小分段间隔：只有距上一段结束 >= 2 秒才算新的一段。
     * 间隔更短的相邻同类事件在展示时合并为一段（例如 00:01-00:02 与 00:03-00:04 -> 00:01-00:04）。
     */
    private const val EVENT_MERGE_GAP_MS = 2_000L

    /**
     * 合并同类型、间隔小于 [EVENT_MERGE_GAP_MS] 的事件。
     * 先按「类型 + 标签」分组各自合并（即使中间夹着其他类型的事件），
     * 再按起始时间排序，这样连续触发的画面变化/人形等会合并成一整段。
     */
    private fun mergeAdjacent(
        list: List<Triple<Long, Long, Pair<String, String>>>,
        gapByType: Map<String, Long> = emptyMap(),
    ): List<Triple<Long, Long, Pair<String, String>>> {
        val out = ArrayList<Triple<Long, Long, Pair<String, String>>>(list.size)
        list.groupBy { it.third }.values.forEach { group ->
            var current: Triple<Long, Long, Pair<String, String>>? = null
            group.sortedBy { it.first }.forEach { ev ->
                val cur = current
                if (cur != null) {
                    val prevEnd = ClockFmt.endMs(cur.first, cur.second)
                    // 该类型最低记录间隔（监测防抖/持续时间造成）应被忽略
                    val gap = (gapByType[cur.third.first] ?: EVENT_MERGE_GAP_MS) + 300L
                    if (ev.first - prevEnd < gap) {
                        val newEnd = maxOf(prevEnd, ClockFmt.endMs(ev.first, ev.second))
                        current = Triple(cur.first, newEnd - cur.first, cur.third)
                        return@forEach
                    }
                    out.add(cur)
                }
                current = ev
            }
            current?.let { out.add(it) }
        }
        out.sortBy { it.first }
        return out
    }

    private fun typeLabelOf(type: String): String? = when (type) {
        "human" -> I18n.t("人形检测")
        "motion" -> I18n.t("画面变化")
        "audio" -> I18n.t("音量超阈")
        "accel" -> I18n.t("加速度计")
        "gyro" -> I18n.t("陀螺仪")
        else -> null
    }

    private fun logIdFor(path: String): Long =
        -((path.hashCode().toLong() and 0x7FFFFFFFL))

    suspend fun load(context: Context): List<HistoryItem> {
        val appSettings = runCatching {
            SettingsRepository(context.applicationContext).settings.first()
        }.getOrNull()
        val legacyCompat = appSettings?.legacyEventCompat ?: false
        // 每类事件的最低记录间隔：取「持续时间」与「告警间隔」的较大值，
        // 这些间隔由监测防抖造成，合并成段时应忽略
        val alertGapMs = ((appSettings?.alertWaitSeconds ?: 5) * 1000L).coerceAtLeast(0L)
        fun gapOf(durMs: Int): Long = maxOf(EVENT_MERGE_GAP_MS, durMs.toLong(), alertGapMs)
        val mergeGaps = mapOf(
            "motion" to gapOf(appSettings?.motionDurMs ?: 0),
            "human" to gapOf(appSettings?.humanDurMs ?: 0),
            "audio" to gapOf(appSettings?.audioDurMs ?: 0),
            "accel" to gapOf(appSettings?.accelDurMs ?: 0),
            "gyro" to gapOf(appSettings?.accelDurMs ?: 0),
        )

        val videos = mutableListOf<RawVideo>()
        runCatching {
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DATE_ADDED,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.RELATIVE_PATH,
            )
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val pathCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)
                while (c.moveToNext()) {
                    val rel = c.getString(pathCol) ?: ""
                    if (!rel.contains("SleepyMonitor", ignoreCase = true)) continue
                    videos += RawVideo(
                        id = c.getLong(idCol),
                        name = c.getString(nameCol) ?: "",
                        uri = ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            c.getLong(idCol),
                        ).toString(),
                        filePath = null,
                        epochSec = c.getLong(dateCol),
                        sizeBytes = c.getLong(sizeCol),
                        durationSec = ((c.getLong(durCol).coerceAtLeast(0L)) / 1000L).toInt(),
                    )
                }
            }
        }

        videos += scanInternalVideos(context)
        val storage = appSettings?.videoStoragePath.orEmpty()
        if (storage.startsWith("content:")) {
            videos += scanSafVideos(context, storage)
        }

        val logs = mutableListOf<LogEntry>()
        runCatching {
            val logDir = File(context.getExternalFilesDir(null), "record")
            val files = logDir.listFiles { f ->
                f.isFile && (f.name.endsWith(".log") || f.name.endsWith(".txt"))
            } ?: emptyArray()
            for (f in files) {
                runCatching { parseLog(context, f, legacyCompat, mergeGaps) }.getOrNull()
                    ?.let { logs += it }
            }
        }
        logs.sortByDescending { it.epochStart }

        val items = logs.map { log ->
            // 同一次录制可能因时长/大小分片或触发切帧率产生多个视频文件；
            // 它们都落在本次日志的时间范围内，按时间排序后作为一个历史记录。
            val matchedParts = videos.filter { v ->
                v.epochSec >= log.epochStart - 2 && v.epochSec <= log.epochEnd + 5
            }.sortedBy { it.epochSec }
            val matched = matchedParts.firstOrNull()
            val recordedDuration = matchedParts.sumOf { it.durationSec }
            val logDuration = ((log.durationMs.coerceAtLeast(0L)) / 1000L).toInt()
            val lastPartEnd = matchedParts.lastOrNull()?.let { p ->
                (p.epochSec - log.epochStart).coerceAtLeast(0L).toInt() + p.durationSec
            } ?: 0
            // 总时长按会话时间显示：抽帧 0 未写视频的空档由上一段末帧撑住
            val totalDuration = maxOf(recordedDuration, logDuration, lastPartEnd)
            val totalSize = matchedParts.sumOf { it.sizeBytes }
                .takeIf { it > 0 }
                ?: log.file.length()
            val locations = log.locations
            HistoryItem(
                id = logIdFor(log.file.absolutePath),
                videoId = matched?.id ?: -1L,
                startText = formatEpoch(log.epochStart) ?: "--",
                // 列表卡片显示录制开始时的位置
                location = locations.firstOrNull()?.text ?: "--",
                sizeBytes = totalSize,
                durationSec = totalDuration,
                events = log.events,
                startEpochSec = log.epochStart,
                locations = locations,
                initialFps = log.initialFps,
                splits = log.splits,
                videoName = matched?.name ?: "",
                parts = matchedParts.map {
                    HistoryPart(
                        videoId = it.id,
                        durationSec = it.durationSec,
                        sizeBytes = it.sizeBytes,
                        epochSec = it.epochSec,
                        uri = it.uri,
                        filePath = it.filePath,
                    )
                },
            )
        }

        cache = items
        return items
    }

    private fun scanInternalVideos(context: Context): List<RawVideo> {
        val root = File(context.getExternalFilesDir(null), "record/video")
        if (!root.exists()) return emptyList()
        return root.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".mp4", ignoreCase = true) }
            .mapNotNull { file ->
                runCatching {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file,
                    )
                    RawVideo(
                        id = -1L,
                        name = file.name,
                        uri = uri.toString(),
                        filePath = file.absolutePath,
                        epochSec = file.lastModified() / 1000L,
                        sizeBytes = file.length(),
                        durationSec = videoDurationSec(context, uri, file.absolutePath),
                    )
                }.getOrNull()
            }
            .toList()
    }

    private fun scanSafVideos(context: Context, treeUri: String): List<RawVideo> {
        val root = runCatching {
            DocumentFile.fromTreeUri(context, Uri.parse(treeUri))
        }.getOrNull() ?: return emptyList()
        val out = mutableListOf<RawVideo>()
        fun walk(dir: DocumentFile) {
            dir.listFiles().forEach { doc ->
                if (doc.isDirectory) {
                    walk(doc)
                } else if (doc.isFile) {
                    val name = doc.name.orEmpty()
                    val type = doc.type.orEmpty()
                    if (!name.endsWith(".mp4", ignoreCase = true) && !type.startsWith("video/")) {
                        return@forEach
                    }
                    runCatching {
                        out += RawVideo(
                            id = -1L,
                            name = name,
                            uri = doc.uri.toString(),
                            filePath = null,
                            epochSec = doc.lastModified() / 1000L,
                            sizeBytes = doc.length(),
                            durationSec = videoDurationSec(context, doc.uri, null),
                        )
                    }
                }
            }
        }
        walk(root)
        return out
    }

    private fun videoDurationSec(context: Context, uri: Uri, filePath: String?): Int =
        runCatching {
            val mmr = MediaMetadataRetriever()
            try {
                if (filePath != null) mmr.setDataSource(filePath) else mmr.setDataSource(context, uri)
                (mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L).div(1000L).toInt()
            } finally {
                mmr.release()
            }
        }.getOrDefault(0)

    private fun parseLog(
        context: Context,
        f: File,
        legacyCompat: Boolean,
        mergeGaps: Map<String, Long> = emptyMap(),
    ): LogEntry {
        val text = runCatching { f.readText() }.getOrDefault("")
        val lines = text.split('\n')
        val startLine = lines.firstOrNull { it.startsWith("START ") }
        val tsText = startLine?.removePrefix("START ")?.trim()?.take(19)
        val start = parseEpoch(tsText ?: "") ?: (f.lastModified() / 1000L)

        val hasEnd = lines.any { it.startsWith("END ") }
        val lastIdx = if (text.endsWith('\n')) lines.size - 2 else lines.size - 1
        val lastLineTornCandidate = !text.endsWith('\n') && !hasEnd
        var durationMs = -1L
        var invalid = 0
        var torn = 0
        val problems = mutableListOf<Int>()
        val real = mutableListOf<Triple<Long, Long, Pair<String, String>>>()
        val legacyLabels = mutableListOf<String>()

        lines.forEachIndexed { i, line ->
            when {
                line.startsWith("EV ") -> {
                    val parsed = parseEvLine(line)
                    if (parsed != null) {
                        real += parsed
                    } else {
                        if (i == lastIdx && lastLineTornCandidate) torn++ else invalid++
                        if (problems.size < 5) problems += i + 1
                    }
                }
                line.startsWith("EVENT ") && legacyCompat -> {
                    legacyLabels += line.removePrefix("EVENT ").trim()
                }
            }
        }
        real.sortBy { it.first }
        val merged = mergeAdjacent(real, mergeGaps)

        val locations = parseLocations(lines)
        val initialFps = parseInitialFps(lines)
        val splits = parseSplits(lines)

        val endLine = lines.lastOrNull { it.startsWith("END ") }
        if (endLine != null) {
            durationMs = Regex("""DURATION=(\S+)""").find(endLine)
                ?.let { ClockFmt.clockToMs(it.groupValues[1]) }
                ?: endLine.substringAfter("DURATION_MS ", "").toLongOrNull()
                ?: -1L
        }
        if (durationMs < 0) {
            durationMs = merged.lastOrNull()?.let { ClockFmt.endMs(it.second, it.first) } ?: 0L
        }

        val events = buildList {
            merged.forEach { (tMs, durMs, meta) ->
                add(
                    HistoryEvent(
                        label = resolveLabel(meta.first, meta.second),
                        startSec = (tMs / 1000L).toInt(),
                        endSec = (ClockFmt.endMs(tMs, durMs) / 1000L).toInt(),
                        type = meta.first,
                    ),
                )
            }
            var cursorSec = merged.lastOrNull()
                ?.let { (ClockFmt.endMs(it.second, it.first) / 1000L).toInt() }
                ?: 0
            legacyLabels.forEach { lbl ->
                add(HistoryEvent(label = lbl, startSec = cursorSec, endSec = cursorSec))
            }
        }

        DiagLog.recordParse(context, f.name, invalid + torn, torn, invalid, problems)
        val end = if (durationMs > 0) start + durationMs / 1000L else start + f.lastModified() / 1000L % 60
        return LogEntry(f, start, end, durationMs, events, locations, initialFps, splits)
    }

    private fun parseInitialFps(lines: List<String>): Int =
        lines.firstOrNull { it.startsWith("FPS ") }
            ?.let { line ->
                Regex("""\bvalue=(\d+)""").find(line)?.groupValues?.get(1)?.toIntOrNull()
            } ?: 0

    private fun parseSplits(lines: List<String>): List<HistorySplit> {
        return lines.mapNotNull { line ->
            if (!line.startsWith("SPLIT ")) return@mapNotNull null
            val t = Regex("""\bt=(\S+)""").find(line)?.groupValues?.get(1)
                ?: return@mapNotNull null
            val fps = Regex("""\bfps=(\d+)""").find(line)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val reason = Regex("""\breason=(?:"([^"]*)"|(\S+))""").find(line)?.let { m ->
                m.groupValues[1].ifEmpty { m.groupValues[2] }
            } ?: ""
            val sec = ClockFmt.clockToMs(t)?.let { (it / 1000L).toInt() } ?: 0
            HistorySplit(sec, fps, reason)
        }.sortedBy { it.sec }
    }

    /** 解析 LOC 行（可带 t=HH:MM:SS 相对时间），按时间排序并去重 */
    private fun parseLocations(lines: List<String>): List<HistoryLocation> {
        return lines.mapNotNull { line ->
            if (!line.startsWith("LOC ")) return@mapNotNull null
            val raw = line.removePrefix("LOC ").trim()
            if (raw.isEmpty()) return@mapNotNull null
            var sec = 0
            var text = raw
            if (raw.startsWith("t=")) {
                val space = raw.indexOf(' ')
                if (space <= 2) return@mapNotNull null
                sec = ClockFmt.clockToMs(raw.substring(2, space))
                    ?.let { (it / 1000L).toInt() } ?: 0
                text = raw.substring(space + 1).trim()
            }
            if (text.isEmpty()) return@mapNotNull null
            HistoryLocation(sec, text)
        }.sortedBy { it.sec }.distinctBy { it.sec to it.text }
    }

    private fun parseEvLine(line: String): Triple<Long, Long, Pair<String, String>>? {
        val body = line.removePrefix("EV ")
        val matches = evTokenRegex.findAll(body).toList()
        if (matches.isEmpty()) return null
        var consumed = 0
        val kv = LinkedHashMap<String, String>()
        for (m in matches) {
            val raw = m.groupValues[2].ifEmpty { m.groupValues[3] }
            if (raw.contains('"')) return null
            kv[m.groupValues[1]] = raw
            consumed += m.value.length
        }
        // 忽略 token 间空白后比较，防止尾随垃圾；不再因空格误弃整行
        if (consumed != body.replace(Regex("\\s+"), "").length) return null
        val t = kv["t"] ?: return null
        val durRaw = kv["dur"] ?: return null
        val type = (kv["type"] ?: "").trim()
        if (type.isEmpty()) return null
        val tMs = ClockFmt.clockToMs(t) ?: return null
        val durMs = if (durRaw.trim() == "-1") 0L else ClockFmt.clockToMs(durRaw) ?: return null
        return Triple(tMs, durMs, type to (kv["label"] ?: ""))
    }

    private fun resolveLabel(type: String, label: String): String {
        if (label.isNotBlank()) return label
        return typeLabelOf(type) ?: type.ifEmpty { I18n.t("未知事件") }
    }

    fun delete(context: Context, item: HistoryItem): Boolean {
        var deletedAny = false
        val ids = item.parts.map { it.videoId }.filter { it > 0 }.ifEmpty {
            listOfNotNull(item.videoId.takeIf { it > 0 })
        }
        ids.forEach { id ->
            val deleted = runCatching {
                context.contentResolver.delete(
                    ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                    null,
                    null,
                )
            }.getOrDefault(0)
            if (deleted > 0) deletedAny = true
        }
        item.parts.forEach { part ->
            part.filePath?.let { path ->
                runCatching { if (File(path).delete()) deletedAny = true }
            }
            val uriText = part.uri
            if (uriText != null && !uriText.startsWith("content://media/")) {
                val uri = Uri.parse(uriText)
                val viaDocument = runCatching {
                    android.provider.DocumentsContract.deleteDocument(context.contentResolver, uri)
                }.getOrDefault(false)
                if (viaDocument) {
                    deletedAny = true
                } else {
                    runCatching {
                        if (context.contentResolver.delete(uri, null, null) > 0) deletedAny = true
                    }
                }
            }
        }
        var logDeleted = false
        runCatching {
            val logDir = File(context.getExternalFilesDir(null), "record")
            logDir.listFiles()?.firstOrNull { logIdFor(it.absolutePath) == item.id }?.let {
                logDeleted = it.delete()
            }
        }
        return deletedAny || logDeleted
    }

    private fun formatEpoch(sec: Long): String? {
        if (sec <= 0) return null
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(sec * 1000))
    }

    private fun parseEpoch(text: String): Long? = try {
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(text)?.time?.div(1000L)
    } catch (_: ParseException) {
        null
    }
}
