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
    const val PRESET_NAMING_PATTERN = "YYYY/MM/DD_HH:mm-HH:mm.type"

    private const val IMPORT_AUDIO_SUBDIR = "import/audio"
    private const val FALLBACK_PATTERN = "yyyyMMdd_HHmmss"

    data class RecordingTarget(
        val useMediaStore: Boolean,
        val relativeDir: String,
        val fileDir: File? = null,
    )

    fun videoTarget(context: Context, setting: String): RecordingTarget = when (setting) {
        APP_INTERNAL_VIDEO -> RecordingTarget(
            useMediaStore = false,
            relativeDir = "",
            fileDir = File(context.getExternalFilesDir(null), "record/video"),
        )
        else -> RecordingTarget(
            useMediaStore = true,
            relativeDir = if (setting.isBlank() || setting.startsWith("content:")) DEFAULT_VIDEO_DIR else setting,
        )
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
            .replace("type", ext)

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
