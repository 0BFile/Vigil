package cn.oarc.sleepymonitor.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FileHelper {

    const val DEFAULT_VIDEO_DIR = "Movies/SleepyMonitor"
    const val DEFAULT_AUDIO_DIR = "Recordings/SleepyMonitor"
    private const val IMPORT_AUDIO_SUBDIR = "import/audio"
    private const val FALLBACK_PATTERN = "yyyyMMdd_HHmmss"

    fun importAudioDir(context: Context): File =
        File(context.filesDir, IMPORT_AUDIO_SUBDIR).apply { mkdirs() }

    fun importAudioFile(context: Context, name: String): File =
        File(importAudioDir(context), name)

    fun videoRelativeDir(setting: String): String =
        if (setting.isBlank() || setting.startsWith("content:")) DEFAULT_VIDEO_DIR else setting

    fun audioRelativeDir(setting: String): String =
        if (setting.isBlank() || setting.startsWith("content:")) DEFAULT_AUDIO_DIR else setting

    fun buildFileName(pattern: String, at: Long = System.currentTimeMillis()): String {
        val safePattern = pattern.trim().ifEmpty { FALLBACK_PATTERN }
        val name = runCatching {
            SimpleDateFormat(safePattern, Locale.getDefault()).format(Date(at))
        }.getOrElse {
            SimpleDateFormat(FALLBACK_PATTERN, Locale.getDefault()).format(Date(at))
        }
        return sanitize(name)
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
