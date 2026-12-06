package cn.oarc.sleepymonitor.utils

import cn.oarc.sleepymonitor.rule.ThermalMonitor
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/** 运行时统计：诊断面板的数据源（跨模块共享，故放在 utils）。 */
object RuntimeStats {

    /** 调试页「当前状态」用的瞬时事件（与历史回放的事件胶囊一致） */
    data class ActiveEvent(
        val type: String,
        val label: String,
        val startMs: Long,
        val endMs: Long,
    )

    private val activeEventList = CopyOnWriteArrayList<ActiveEvent>()

    fun noteEvent(type: String, label: String, durMs: Long) {
        if (type.isBlank() || label.isBlank()) return
        val now = System.currentTimeMillis()
        activeEventList.add(ActiveEvent(type, label, now, now + durMs.coerceAtLeast(0L)))
        activeEventList.removeIf { it.endMs < now - 60_000L }
        while (activeEventList.size > 60) {
            activeEventList.removeAt(0)
        }
    }

    /** 当前仍在有效区间内的事件（与历史回放的 ±0.5 秒判定一致） */
    fun currentEvents(now: Long = System.currentTimeMillis()): List<ActiveEvent> =
        activeEventList
            .filter { now >= it.startMs - 500L && now <= it.endMs + 500L }
            .sortedBy { it.startMs }
            .distinctBy { it.type to it.label }
            .take(12)

    /** 分析帧率（由 FrameAnalyzer 统计） */
    private val analyzedFrames = AtomicLong(0)
    private val analyzeWindowStart = AtomicLong(System.currentTimeMillis())
    @Volatile var analysisFps: Float = 0f
        private set

    fun onAnalyzedFrame() {
        analyzedFrames.incrementAndGet()
        val now = System.currentTimeMillis()
        val start = analyzeWindowStart.get()
        if (now - start >= 2000) {
            val fps = analyzedFrames.get() * 1000f / (now - start)
            analysisFps = fps
            analyzedFrames.set(0)
            analyzeWindowStart.set(now)
        }
    }

    /** 录制字节（由 CameraManager 更新） */
    @Volatile var recordBytes: Long = 0L

    /** 最近触发事件（时间戳 -> 描述），最多保留 100 条 */
    private val recentTriggers = ConcurrentHashMap<Long, String>()
    @Volatile var triggerCount: Int = 0
        private set

    fun noteTrigger(describe: String) {
        val now = System.currentTimeMillis()
        recentTriggers[now] = describe
        triggerCount++
        if (recentTriggers.size > 100) {
            val oldest = recentTriggers.keys.minOrNull() ?: return
            recentTriggers.remove(oldest)
        }
    }

    fun recentTriggers(limit: Int = 50): List<Pair<Long, String>> =
        recentTriggers.entries.sortedByDescending { it.key }.take(limit).map { it.key to it.value }

    /** 温度监控句柄（由预览页注册） */
    @Volatile var thermal: ThermalMonitor? = null

    /** 最近一次 DiagLog 路径（诊断面板用） */
    @Volatile var lastDiagFile: String? = null
}
