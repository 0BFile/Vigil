package cn.oarc.sleepymonitor.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FileHelper {

    const val DEFAULT_VIDEO_DIR = "Movies/SleepyMonitor"
    const val DEFAULT_AUDIO_DIR = "Recordings/SleepyMonitor"
    const val APP_INTERNAL_VIDEO = "app://record/video"
    const val APP_INTERNAL_AUDIO = "app://record/audio"
    const val PRESET_NAMING_PATTERN = "YYYY/MM/DD_HH:mm-HH:mm"

    private const val IMPORT_AUDIO_SUBDIR = "import/audio"
    private const val FALLBACK_PATTERN = "yyyyMMdd_HHmmss"

    data class RecordingTarget(
        val useMediaStore: Boolean,
        val relativeDir: String,
        val fileDir: File? = null,
        val treeUri: String? = null,
    )

    fun videoTarget(context: Context, setting: String, sessionStamp: String? = null): RecordingTarget =
        target(context, setting, "record/video", DEFAULT_VIDEO_DIR, sessionStamp)

    fun audioTarget(context: Context, setting: String, sessionStamp: String? = null): RecordingTarget =
        target(context, setting, "record/audio", DEFAULT_AUDIO_DIR, sessionStamp)

    private fun target(
        context: Context,
        setting: String,
        internalSub: String,
        defaultRelative: String,
        sessionStamp: String?,
    ): RecordingTarget {
        val sub = sessionStamp?.takeIf { it.isNotBlank() }
        return when {
            setting == "app://$internalSub" || setting == APP_INTERNAL_VIDEO || setting == APP_INTERNAL_AUDIO -> {
                val base = File(context.getExternalFilesDir(null), internalSub)
                RecordingTarget(false, "", if (sub != null) File(base, sub).apply { mkdirs() } else base)
            }
            setting.startsWith("content:") ->
                RecordingTarget(true, "", null, setting)
            else -> {
                val base = setting.ifBlank { defaultRelative }
                RecordingTarget(true, if (sub != null) "$base/$sub" else base)
            }
        }
    }

    /** 将本地文件发布到自定义 SAF 目录（可选会话子目录），返回新文档 Uri。 */
    fun publishToTree(
        context: Context,
        treeUri: String,
        sessionStamp: String?,
        fileName: String,
        mime: String,
        src: File,
    ): android.net.Uri? = runCatching {
        val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(
            context,
            android.net.Uri.parse(treeUri),
        ) ?: return null
        var dir = root
        if (!sessionStamp.isNullOrBlank()) {
            dir = root.findFile(sessionStamp) ?: root.createDirectory(sessionStamp) ?: root
        }
        dir.findFile(fileName)?.delete()
        val doc = dir.createFile(mime, fileName) ?: return null
        context.contentResolver.openOutputStream(doc.uri)?.use { out ->
            src.inputStream().use { it.copyTo(out) }
        } ?: return null
        if (nomediaWanted) runCatching { dir.createFile("application/octet-stream", NOMEDIA) }
        doc.uri
    }.getOrNull()

    /** 目标目录内添加 .nomedia（内部目录 / SAF 目录 / 公共目录需全文件权限）。 */
    fun ensureNoMedia(context: Context, target: RecordingTarget, sessionStamp: String?) {
        if (!nomediaWanted) return
        target.fileDir?.let { runCatching { File(it, NOMEDIA).createNewFile() } }
        target.treeUri?.let { runCatching { writeNoMediaTree(context, it, sessionStamp) } }
        if (target.fileDir == null && target.treeUri == null && target.relativeDir.isNotBlank() &&
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R &&
            android.os.Environment.isExternalStorageManager()
        ) {
            runCatching {
                val root = android.os.Environment.getExternalStorageDirectory()
                val dir = File(root, target.relativeDir)
                if (dir.exists() || dir.mkdirs()) File(dir, NOMEDIA).createNewFile()
            }
        }
    }

    private fun writeNoMediaTree(context: Context, treeUri: String, sessionStamp: String?) {
        val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, android.net.Uri.parse(treeUri)) ?: return
        val dir = if (!sessionStamp.isNullOrBlank()) root.findFile(sessionStamp) ?: root else root
        dir.createFile("application/octet-stream", NOMEDIA)
    }

    private const val NOMEDIA = ".nomedia"
    /** 由设置页写入：是否在目标目录放置 .nomedia。 */
    @Volatile var nomediaWanted: Boolean = false

    /** 统计目标目录内已用字节（视频/音频同用）。 */
    fun folderUsedBytes(context: Context, target: RecordingTarget): Long {
        target.fileDir?.let { dir ->
            return dir.listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
        }
        val uri = android.provider.MediaStore.Video.Media.getContentUri(
            android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY,
        )
        val rel = if (target.relativeDir.endsWith("/")) target.relativeDir else target.relativeDir + "/"
        var total = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.MediaStore.Video.Media.SIZE),
                "${android.provider.MediaStore.Video.Media.RELATIVE_PATH}=?",
                arrayOf(rel),
                null,
            )?.use { c ->
                while (c.moveToNext()) total += c.getLong(0)
            }
        }
        return total
    }

    /** 超过 limitBytes 时按最旧优先删除，返回删除数量。 */
    fun pruneToLimit(context: Context, target: RecordingTarget, limitBytes: Long): Int {
        if (limitBytes <= 0) return 0
        var removed = 0
        target.fileDir?.let { dir ->
            val files = dir.walkTopDown().filter { it.isFile }
                .sortedBy { it.lastModified() }.toList()
            var used = files.sumOf { it.length() }
            for (f in files) {
                if (used <= limitBytes) break
                val len = f.length()
                if (f.delete()) {
                    used -= len
                    removed++
                }
            }
            return removed
        }
        target.treeUri?.let { treeUri ->
            val root = runCatching {
                androidx.documentfile.provider.DocumentFile.fromTreeUri(
                    context,
                    android.net.Uri.parse(treeUri),
                )
            }.getOrNull()
            if (root != null) {
                val files = mutableListOf<androidx.documentfile.provider.DocumentFile>()
                fun walk(dir: androidx.documentfile.provider.DocumentFile) {
                    dir.listFiles().forEach { f ->
                        if (f.isDirectory) walk(f) else files += f
                    }
                }
                walk(root)
                val ordered = files.sortedBy { it.lastModified() }
                var used = ordered.sumOf { it.length() }
                for (f in ordered) {
                    if (used <= limitBytes) break
                    val len = f.length()
                    if (f.delete()) {
                        used -= len
                        removed++
                    }
                }
                return removed
            }
        }
        val uri = android.provider.MediaStore.Video.Media.getContentUri(
            android.provider.MediaStore.VOLUME_EXTERNAL_PRIMARY,
        )
        val rel = target.relativeDir.trim('/').split('/').take(2).joinToString("/") + "/"
        data class Row(val id: Long, val size: Long, val added: Long)
        val rows = mutableListOf<Row>()
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(
                    android.provider.MediaStore.Video.Media._ID,
                    android.provider.MediaStore.Video.Media.SIZE,
                    android.provider.MediaStore.Video.Media.DATE_ADDED,
                ),
                "${android.provider.MediaStore.Video.Media.RELATIVE_PATH} LIKE ?",
                arrayOf("$rel%"),
                "${android.provider.MediaStore.Video.Media.DATE_ADDED} ASC",
            )?.use { c ->
                while (c.moveToNext()) rows += Row(c.getLong(0), c.getLong(1), c.getLong(2))
            }
        }
        var used = rows.sumOf { it.size }
        for (r in rows) {
            if (used <= limitBytes) break
            val item = android.content.ContentUris.withAppendedId(uri, r.id)
            if (context.contentResolver.delete(item, null, null) > 0) {
                used -= r.size
                removed++
            }
        }
        return removed
    }

    fun importAudioDir(context: Context): File =
        File(context.filesDir, IMPORT_AUDIO_SUBDIR).apply { mkdirs() }

    fun importAudioFile(context: Context, name: String): File =
        File(importAudioDir(context), name)

    fun audioRelativeDir(setting: String): String =
        if (setting.isBlank() || setting.startsWith("content:") || setting == APP_INTERNAL_AUDIO) {
            DEFAULT_AUDIO_DIR
        } else setting

    fun buildFileName(pattern: String, at: Long = System.currentTimeMillis()): String {
        val safePattern = pattern.trim().ifEmpty { FALLBACK_PATTERN }
        val name = runCatching {
            SimpleDateFormat(safePattern, Locale.getDefault()).format(Date(at))
        }.getOrElse {
            SimpleDateFormat(FALLBACK_PATTERN, Locale.getDefault()).format(Date(at))
        }
        return sanitize(name)
    }

    fun recordFileName(
        pattern: String,
        sessionStartAt: Long,
        lengthMinutes: Int,
        part: Int,
        ext: String = "mp4",
    ): String = previewRecordingName(pattern, sessionStartAt, lengthMinutes, part, ext)
        .removeSuffix(".$ext")

    fun sessionStamp(at: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(at))

    private val WEEKDAYS_EN = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    fun previewRecordingName(
        pattern: String,
        at: Long = System.currentTimeMillis(),
        lengthMinutes: Int = 60,
        part: Int = 1,
        ext: String = "mp4",
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = at }
        fun p2(v: Int) = v.toString().padStart(2, '0')
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val sec = cal.get(Calendar.SECOND)
        val endCal = (cal.clone() as Calendar).apply { add(Calendar.MINUTE, lengthMinutes.coerceAtLeast(0)) }
        val endHour = endCal.get(Calendar.HOUR_OF_DAY)
        val endMinute = endCal.get(Calendar.MINUTE)

        var out = pattern
            // 兼容旧模板中的 .type / type 占位符，扩展名统一由下方补上
            .replace(".type", "")
            .replace("type", "")
            .replace("yyyy", year.toString())
            .replace("YYYY", year.toString())
            .replace("YY", p2(year % 100))
            .replace("dd", p2(day))
            .replace("DD", p2(day))
            .replace("MM", p2(month))
            .replace("HH", p2(hour))
            .replace("mm", p2(minute))
            .replace("SS", p2(sec))
            .replace("M", month.toString())
            .replace("D", day.toString())
            .replace("H", hour.toString())
            .replace(Regex("(?<![A-Za-z])m"), minute.toString())
            .replace(Regex("(?<![A-Za-z])S"), sec.toString())
            .replace(
                "E",
                WEEKDAYS_EN.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 2) { "Mon" },
            )
            .replace("Length", lengthMinutes.toString())
            .replace("p", part.toString())
            .trimEnd('.', ' ')

        if (!out.contains('.')) out += ".$ext"
        return sanitize(out)
    }

    fun formatBytes(bytes: Long): String = when {
        bytes >= 1 shl 30 -> "%.2f GB".format(bytes / 1073741824.0)
        bytes >= 1 shl 20 -> "%.1f MB".format(bytes / 1048576.0)
        bytes >= 1 shl 10 -> "%.0f KB".format(bytes / 1024.0)
        else -> "$bytes B"
    }

    private fun sanitize(name: String): String =
        name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), "_")
            .trim('_', ' ')
            .ifEmpty { SimpleDateFormat(FALLBACK_PATTERN, Locale.getDefault()).format(Date()) }
}
