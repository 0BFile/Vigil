package cn.oarc.sleepymonitor.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RecordEventLogger {

    private var file: File? = null
    private var startMs = 0L
    private var appContext: Context? = null
    private var cameraMeta: Map<String, String> = emptyMap()
    private var lazyPending = false
    private var sessionId: String? = null

    fun currentSessionId(): String? = sessionId

    fun start(context: Context, cameraMeta: Map<String, String> = emptyMap(), lazy: Boolean = false) {
        runCatching {
            appContext = context.applicationContext
            this.cameraMeta = cameraMeta
            startMs = System.currentTimeMillis()
            sessionId = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(startMs))
            if (lazy) {
                lazyPending = true
            } else {
                materialize()
            }
        }
    }

    private fun materialize() {
        val ctx = appContext ?: return
        val dir = File(ctx.getExternalFilesDir(null), "Data/record").apply { mkdirs() }
        val f = File(
            dir,
            "rec_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(startMs)) + ".log",
        )
        f.appendText("START ${tsFormat().format(Date(startMs))}\n")
        f.appendText("META ver=${appVersion(ctx)} schema=1\n")
        if (cameraMeta.isNotEmpty()) {
            val meta = cameraMeta.entries.joinToString(" ") { "${it.key}=${it.value}" }
            f.appendText("CAMERA $meta\n")
        }
        file = f
        lazyPending = false
    }

    fun event(type: String, label: String, durMs: Long = 0L, extras: Map<String, Any?> = emptyMap()) {
        if (lazyPending) materialize()
        val f = file ?: return
        runCatching {
            val offset = System.currentTimeMillis() - startMs
            val dur = durMs.coerceAtLeast(0L)
            val line = buildString {
                append("EV t=").append(ClockFmt.msToClock(offset))
                append(" type=").append(type)
                append(" label=").append(sanitizeLabel(label))
                append(" dur=").append(ClockFmt.msToClock(dur))
                extras.forEach { (k, v) ->
                    if (v != null) append(' ').append(k).append('=').append(v)
                }
                append('\n')
            }
            f.appendText(line)
        }
    }

    fun end(videoCount: Int = 0, videoBytes: Long = 0L, audioCount: Int = 0, audioBytes: Long = 0L) {
        val f = file ?: run { sessionId = null; return }
        file = null
        sessionId = null
        lazyPending = false
        runCatching {
            val now = System.currentTimeMillis()
            val duration = (now - startMs).coerceAtLeast(0L)
            f.appendText(
                "END ${tsFormat().format(Date(now))} " +
                    "DURATION=${ClockFmt.msToClock(duration)} " +
                    "FILES video=$videoCount,audio=$audioCount " +
                    "SIZES video=$videoBytes,audio=$audioBytes\n",
            )
        }
    }

    private fun sanitizeLabel(raw: String): String {
        val cleaned = raw.map { c ->
            when {
                c == '"' -> '’'
                c.isISOControl() -> ' '
                else -> c
            }
        }.joinToString("")
        return when {
            cleaned.isEmpty() -> "\"\""
            cleaned.contains(' ') -> "\"$cleaned\""
            else -> cleaned
        }
    }

    private fun tsFormat() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss XXX", Locale.US)

    private fun appVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }.getOrDefault("")
}
