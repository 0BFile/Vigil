package cn.oarc.sleepymonitor.utils

import java.util.Locale

object ClockFmt {

    fun msToClock(ms: Long): String {
        val total = ms.coerceAtLeast(0L)
        val h = total / 3_600_000L
        val m = (total % 3_600_000L) / 60_000L
        val s = (total % 60_000L) / 1_000L
        val msec = total % 1_000L
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d.%03d", h, m, s, msec)
        } else {
            String.format(Locale.US, "%02d:%02d.%03d", m, s, msec)
        }
    }

    fun clockToMs(text: String): Long? {
        val trimmed = text.trim()
        if (trimmed == "-1") return -1L
        val parts = trimmed.split(":")
        if (parts.size !in 2..3) return null
        val hours = if (parts.size == 3) parts[0].toLongOrNull() ?: return null else 0L
        val minutes = parts[if (parts.size == 3) 1 else 0].toLongOrNull() ?: return null
        val secParts = parts.last().split(".")
        if (secParts.size !in 1..2) return null
        val seconds = secParts[0].toLongOrNull() ?: return null
        val millisText = secParts.getOrElse(1) { "" }
        val millis = when {
            millisText.isEmpty() -> 0L
            else -> millisText.padEnd(3, '0').take(3).toLongOrNull() ?: return null
        }
        return hours * 3_600_000L + minutes * 60_000L + seconds * 1_000L + millis
    }

    fun durationOrZero(durMs: Long, startMs: Long): Long =
        if (durMs < 0) startMs else startMs + durMs
}
