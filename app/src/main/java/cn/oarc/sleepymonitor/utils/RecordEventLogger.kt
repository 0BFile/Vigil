package cn.oarc.sleepymonitor.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RecordEventLogger {

    /** 关闭后不再写入 EV 事件；START/END/FPS/SPLIT 等录像结构日志仍保留 */
    @Volatile
    var eventLogEnabled: Boolean = true

    private var file: File? = null
    private var cacheFile: File? = null
    private var startMs = 0L
    private var appContext: Context? = null
    private var cameraMeta: Map<String, String> = emptyMap()
    private var lazyPending = false
    private var sessionId: String? = null
    /** 最近一次已知坐标（跨会话保留，便于监测转录制时沿用） */
    private var lastLocationText: String? = null
    /** 当前会话要写入日志的坐标 */
    private var locationText: String? = null
    /** 当前日志文件里已写入的坐标，避免重复追加 */
    private var locationWritten: String? = null
    /** 待写入坐标对应的会话内时间（毫秒） */
    private var locationAtMs = 0L
    /** 「记录位置」间隔（分钟）；0 = 仅开始时记录一次 */
    private var locationIntervalMin = 0

    private val locationPattern = Regex("""^\d+(?:\.\d+)? [NS], \d+(?:\.\d+)? [EW]$""")

    /** 设置记录位置的间隔；录制中修改会立即重新排期 */
    fun setLocationInterval(minutes: Int) {
        locationIntervalMin = minutes.coerceAtLeast(0)
        LocationSampler.updateInterval(locationIntervalMin)
    }

    fun currentSessionId(): String? = sessionId

    fun isActive(): Boolean = file != null || cacheFile != null || lazyPending

    fun isCacheOnly(): Boolean = file == null && cacheFile != null

    fun start(
        context: Context,
        cameraMeta: Map<String, String> = emptyMap(),
        lazy: Boolean = false,
        cacheOnly: Boolean = false,
    ) {
        runCatching {
            appContext = context.applicationContext
            this.cameraMeta = cameraMeta
            startMs = System.currentTimeMillis()
            // 优先取系统最近定位；没有则沿用上一会话的坐标
            locationText = GeoSnapshot.lastKnown(context)
                ?: lastLocationText?.takeIf { locationPattern.matches(it) }
            lastLocationText = locationText
            locationWritten = null
            locationAtMs = 0L
            sessionId = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(startMs))
            if (cacheOnly) {
                val dir = File(context.cacheDir, "logs").apply { mkdirs() }
                val f = File(
                    dir,
                    "monitor_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(startMs)) + ".log",
                )
                f.appendText("START ${tsFormat().format(Date(startMs))}\n")
                f.appendText("META ver=${appVersion(context)} schema=1\n")
                locationText?.let {
                    f.appendText("LOC t=00:00:00 $it\n")
                    locationWritten = it
                }
                cacheFile = f
                file = null
                lazyPending = false
            } else if (lazy) {
                lazyPending = true
            } else {
                materialize()
            }
            LocationSampler.start(context.applicationContext, locationIntervalMin)
        }
    }

    private fun activeTarget(): File? = file ?: cacheFile

    private fun materialize() {
        val ctx = appContext ?: return
        val dir = File(ctx.getExternalFilesDir(null), "record").apply { mkdirs() }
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
        locationText?.let {
            f.appendText("LOC t=${ClockFmt.msToClock(locationAtMs)} $it\n")
            locationWritten = it
        }
        file = f
        lazyPending = false
    }

    /**
     * 记录当前坐标（LOC 行，不是事件）。只接受 "12.3456 N, 78.9012 E" 形式，
     * 避免把「定位未开启」等状态文案写进日志。
     * force=true 时即使坐标未变化也追加一条（用于按间隔记录时间序列）。
     */
    fun updateLocation(raw: String?, force: Boolean = false) {
        val text = raw?.trim().orEmpty()
        if (!locationPattern.matches(text)) return
        lastLocationText = text
        locationText = text
        locationAtMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
        if (lazyPending) return
        val f = activeTarget() ?: return
        if (!force && locationWritten == text) return
        runCatching {
            val elapsed = ClockFmt.msToClock((System.currentTimeMillis() - startMs).coerceAtLeast(0L))
            f.appendText("LOC t=$elapsed $text\n")
            locationWritten = text
        }
    }

    /** 记录本段录制的实际帧率（不是事件，不进入事件列表） */
    fun fps(value: Int) {
        if (lazyPending) materialize()
        val f = activeTarget() ?: return
        runCatching {
            val elapsed = ClockFmt.msToClock((System.currentTimeMillis() - startMs).coerceAtLeast(0L))
            f.appendText("FPS t=$elapsed value=$value\n")
        }
    }

    /** 记录分片点及下一分片的实际帧率（不是事件，事件列表单独渲染分隔线） */
    fun split(reason: String, fps: Int) {
        if (lazyPending) materialize()
        val f = activeTarget() ?: return
        runCatching {
            val elapsed = ClockFmt.msToClock((System.currentTimeMillis() - startMs).coerceAtLeast(0L))
            f.appendText("SPLIT t=$elapsed fps=$fps reason=${sanitizeLabel(reason)}\n")
        }
    }

    fun event(type: String, label: String, durMs: Long = 0L, extras: Map<String, Any?> = emptyMap()) {
        if (!eventLogEnabled) return
        if (lazyPending) materialize()
        val f = activeTarget() ?: return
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
        LocationSampler.stop()
        val f = activeTarget() ?: run { sessionId = null; return }
        file = null
        cacheFile = null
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
