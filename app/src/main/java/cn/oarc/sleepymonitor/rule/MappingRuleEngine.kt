package cn.oarc.sleepymonitor.rule

import android.content.Context
import android.util.Log
import cn.oarc.sleepymonitor.data.MappingCard
import cn.oarc.sleepymonitor.utils.DiagLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * 映射卡规则引擎：当（触发组件，任一）… 若（监测组件，全部/任一满足）… 就（告警组件，顺序执行）。
 *
 * - 多张启用中的卡可同时命中，按卡顺序依次执行；
 * - 「若」条件：时间段/变量直接求值；其余条件采用锁存器（对应条件在窗口内出现过即视为满足）；
 * - 动作执行委托 [AlertEngine.executeAction]，未实现的动作由执行器侧补齐。
 */
class MappingRuleEngine(
    private val context: Context,
    private val engine: AlertEngine,
) {

    private val lastFiredAt = ConcurrentHashMap<String, Long>()
    /** 动作链执行作用域：用于「等待 X 秒」真正延迟后续动作 */
    private val actionScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** 条件锁存：监测组件 id -> 最近一次满足的时间与数值 */
    private data class ConditionHit(val at: Long, val value: Float?)
    private val conditionLatch = ConcurrentHashMap<String, ConditionHit>()

    /** 由宿主按当前告警模式设置（关闭/全局模式下映射卡不生效） */
    @Volatile
    var enabled: Boolean = false

    /** 记录某个监测条件刚刚满足（检测回调调用）。 */
    fun notifyCondition(componentId: String, value: Float? = null) {
        conditionLatch[componentId] = ConditionHit(System.currentTimeMillis(), value)
    }

    fun reset() {
        lastFiredAt.clear()
        conditionLatch.clear()
    }

    /**
     * 事件入口：type 为触发组件 id（motion / human / audio / accel / monitor_start / …）。
     * @return 实际执行了动作的卡片数量
     */
    fun onEvent(
        type: String,
        label: String,
        cards: List<MappingCard>,
        extras: Map<String, Any?> = emptyMap(),
    ): Int {
        if (!enabled) return 0
        val now = System.currentTimeMillis()
        var firedCards = 0
        cards.forEach { card ->
            if (!card.enabled) return@forEach
            if (card.triggerIds.isEmpty() || type !in card.triggerIds) return@forEach
            if (!targetMatches(card, type, extras)) return@forEach
            if (!triggerThresholdMet(card, type, extras)) return@forEach
            if (now - (lastFiredAt[card.id] ?: 0L) < DEBOUNCE_MS) return@forEach
            if (!conditionsSatisfied(card, now)) {
                Log.i(TAG, "card=${card.name} trigger=$type conditions not satisfied")
                DiagLog.log(context, TAG, "card=${card.name} conditions not satisfied")
                return@forEach
            }
            lastFiredAt[card.id] = now

            val actions = card.actionIds.toList()
            actionScope.launch {
                var executed = 0
                for (actionId in actions) {
                    val params = actionParams(card, actionId)
                    if (actionId == "wait") {
                        // 顺序等待：延迟后续动作
                        val sec = (params["seconds"]?.toIntOrNull() ?: 5).coerceIn(0, 3600)
                        delay(sec * 1000L)
                        executed++
                    } else if (engine.executeAction(actionId, label, params)) {
                        executed++
                    }
                }
                Log.i(TAG, "card=${card.name} trigger=$type actions=$executed/${actions.size}")
                DiagLog.log(context, TAG, "card=${card.name} trigger=$type actions=$executed")
            }
            var executed = actions.size
            if (executed > 0) firedCards++
        }
        return firedCards
    }

    private fun targetMatches(
        card: MappingCard,
        type: String,
        extras: Map<String, Any?>,
    ): Boolean {
        if (type !in PING_TYPES) return true
        val eventTarget = extras["target"]?.toString() ?: return true
        return eventTarget == "card:${card.id}:$type"
    }

    /** 每张映射卡自己的触发阈值；未配置时沿用全局检测结果。 */
    private fun triggerThresholdMet(card: MappingCard, type: String, extras: Map<String, Any?>): Boolean {
        val key = when (type) {
            "motion" -> "amp"
            "human" -> "points"
            "audio" -> "db"
            "accel" -> "g"
            else -> return true
        }
        val limit = card.param(SEC_TRIGGER, type, key).toFloatOrNull() ?: return true
        val raw = when (type) {
            "motion" -> extras["diff"]
            "human" -> extras["points"]
            "audio" -> extras["peak"]
            else -> extras["level"]
        }?.toString()?.toFloatOrNull() ?: return true
        return raw >= limit
    }

    private fun actionParams(card: MappingCard, actionId: String): Map<String, String> =
        ACTION_PARAM_SPECS.mapNotNull { spec ->
            card.param(SEC_ACTION, actionId, spec)
                .takeIf { it.isNotBlank() }
                ?.let { spec to it }
        }.toMap()

    private fun conditionsSatisfied(card: MappingCard, now: Long): Boolean {
        if (card.monitorIds.isEmpty()) return true
        val checks = card.monitorIds.map { id -> conditionMet(card, id, now) }
        return if (card.conditionMode == "any") checks.any { it } else checks.all { it }
    }

    private fun conditionMet(card: MappingCard, componentId: String, now: Long): Boolean =
        when (componentId) {
            "time_range" -> inTimeRange(card, now)
            "variable" -> {
                // 变量系统尚未实现：条件恒不满足（后续由变量执行器补齐）
                Log.i(TAG, "condition 'variable' not implemented yet")
                false
            }
            else -> {
                val hit = conditionLatch[componentId] ?: return false
                if (now - hit.at > CONDITION_WINDOW_MS) return false
                val key = when (componentId) {
                    "audio_level" -> "db"
                    "motion_level" -> "amp"
                    "human_points" -> "points"
                    else -> null
                }
                if (key != null) {
                    val limit = card.param(SEC_MONITOR, componentId, key).toFloatOrNull()
                    val value = hit.value
                    if (limit != null && value != null) return value >= limit
                }
                true
            }
        }

    /** 时间段：range 形如 22:00-06:00（支持跨零点），days 形如 1,2,3（Calendar.DAY_OF_WEEK）。 */
    private fun inTimeRange(card: MappingCard, now: Long): Boolean {
        val range = card.param(SEC_MONITOR, "time_range", "range")
        if (!range.contains('-')) return false
        val start = parseHm(range.substringBefore('-').trim()) ?: return false
        val end = parseHm(range.substringAfter('-').trim()) ?: return false
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val days = card.param(SEC_MONITOR, "time_range", "days")
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
        val dayOk = days.isEmpty() || days.contains(cal.get(Calendar.DAY_OF_WEEK))
        val inRange =
            if (start <= end) minutes in start..end else (minutes >= start || minutes <= end)
        return dayOk && inRange
    }

    private fun parseHm(v: String): Int? {
        val parts = v.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    companion object {
        private const val TAG = "SM_MAP"
        private const val SEC_TRIGGER = "trigger"
        private const val SEC_MONITOR = "monitor"
        private const val SEC_ACTION = "action"
        private val ACTION_PARAM_SPECS = listOf(
            "times", "file", "url", "text", "number", "mode", "level", "seconds",
        )
        private const val DEBOUNCE_MS = 800L
        private const val CONDITION_WINDOW_MS = 3000L
        private val PING_TYPES = setOf("ping_lost", "ping_online")
    }
}
