package cn.oarc.sleepymonitor.ui.history

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import java.io.File
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class HistoryEvent(
    val label: String,
    val startSec: Int,
    val endSec: Int?,
)

data class HistoryItem(
    val id: Long,
    val videoId: Long = -1L,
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

    private var cache: List<HistoryItem> = emptyList()

    fun snapshot(): List<HistoryItem> = cache

    private data class RawVideo(
        val id: Long,
        val epochSec: Long,
        val sizeBytes: Long,
        val durationSec: Int,
    )

    private data class LogEntry(
        val file: File,
        val epochStart: Long,
        val epochEnd: Long,
        val durationMs: Long,
    )

    private fun logIdFor(path: String): Long =
        -((path.hashCode().toLong() and 0x7FFFFFFFL))

    fun load(context: Context): List<HistoryItem> {
        val videos = mutableListOf<RawVideo>()
        runCatching {
            val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            val projection = arrayOf(
                MediaStore.Video.Media._ID,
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
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val pathCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.RELATIVE_PATH)
                while (c.moveToNext()) {
                    val rel = c.getString(pathCol) ?: ""
                    if (!rel.contains("SleepyMonitor", ignoreCase = true)) continue
                    videos += RawVideo(
                        id = c.getLong(idCol),
                        epochSec = c.getLong(dateCol),
                        sizeBytes = c.getLong(sizeCol),
                        durationSec = ((c.getLong(durCol).coerceAtLeast(0L)) / 1000L).toInt(),
                    )
                }
            }
        }

        val logs = mutableListOf<LogEntry>()
        runCatching {
            val logDir = File(context.getExternalFilesDir(null), "record")
            val files = logDir.listFiles { f -> f.isFile && f.name.endsWith(".txt") } ?: emptyArray()
            for (f in files) {
                val lines = runCatching { f.readLines() }.getOrDefault(emptyList())
                val startLine = lines.firstOrNull { it.startsWith("START ") } ?: continue
                val endLine = lines.lastOrNull { it.startsWith("END ") }
                val tsText = startLine.removePrefix("START ").trim().take(19)
                val start = parseEpoch(tsText) ?: (f.lastModified() / 1000L)
                val durationMs = endLine?.substringAfter("DURATION_MS ", "")?.toLongOrNull() ?: 0L
                val end = if (durationMs > 0) start + durationMs / 1000L else start + f.lastModified() / 1000L % 60
                logs += LogEntry(f, start, end, durationMs)
            }
        }
        logs.sortByDescending { it.epochStart }

        val items = logs.map { log ->
            val matched = videos.firstOrNull { v ->
                v.epochSec >= log.epochStart - 2 && v.epochSec <= log.epochEnd + 5
            }
            HistoryItem(
                id = logIdFor(log.file.absolutePath),
                videoId = matched?.id ?: -1L,
                startText = formatEpoch(log.epochStart) ?: "--",
                location = "--",
                sizeBytes = matched?.sizeBytes ?: log.file.length(),
                durationSec = matched?.durationSec ?: ((log.durationMs.coerceAtLeast(0L)) / 1000L).toInt(),
                events = emptyList(),
            )
        }

        cache = items
        return items
    }

    fun delete(context: Context, item: HistoryItem): Boolean {
        var mediaDeleted = false
        if (item.videoId > 0) {
            mediaDeleted = runCatching {
                context.contentResolver.delete(
                    ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, item.videoId),
                    null,
                    null,
                )
            }.getOrDefault(0) > 0
        }
        var logDeleted = false
        runCatching {
            val logDir = File(context.getExternalFilesDir(null), "record")
            logDir.listFiles()?.firstOrNull { logIdFor(it.absolutePath) == item.id }?.let {
                logDeleted = it.delete()
            }
        }
        return mediaDeleted || logDeleted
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
