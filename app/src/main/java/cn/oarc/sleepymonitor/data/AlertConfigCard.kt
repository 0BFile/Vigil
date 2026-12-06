package cn.oarc.sleepymonitor.data

import cn.oarc.sleepymonitor.ui.i18n.I18n
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 配置卡：配置集内的一张触发/告警配置卡。
 * 导入映射表时按「选一个配置集 → 勾选多个配置卡 → 导入」的逻辑批量生成映射卡。
 */
data class AlertConfigCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val triggers: List<String> = emptyList(),
    val actions: List<String> = emptyList(),
    val motionSens: Int = 15,
    val motionDurMs: Int = 800,
    val humanSens: Int = 4,
    val humanDurMs: Int = 0,
    val audioSens: Int = 75,
    val audioDurMs: Int = 1000,
    val accelSens: Int = 3,
    val accelDurMs: Int = 1000,
    val flashTimes: Int = 3,
) {

    fun signature(): String = listOf(
        triggers.sorted().joinToString(","),
        actions.sorted().joinToString(","),
        motionSens, motionDurMs, humanSens, humanDurMs,
        audioSens, audioDurMs, accelSens, accelDurMs, flashTimes,
    ).joinToString("|")

    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("triggers", JSONArray(triggers))
        put("actions", JSONArray(actions))
        put("motionSens", motionSens)
        put("motionDurMs", motionDurMs)
        put("humanSens", humanSens)
        put("humanDurMs", humanDurMs)
        put("audioSens", audioSens)
        put("audioDurMs", audioDurMs)
        put("accelSens", accelSens)
        put("accelDurMs", accelDurMs)
        put("flashTimes", flashTimes)
    }.toString()

    fun toMappingCard(fallbackIndex: Int): MappingCard = MappingCard(
        name = name.ifBlank { I18n.t("映射卡") + " $fallbackIndex" },
        triggerIds = triggers,
        actionIds = actions,
        params = buildMap {
            triggers.forEach { put("import:$it:triggers", "1") }
            actions.forEach { put("import:$it:actions", "1") }
            if ("motion" in triggers) {
                put("trigger:motion:amp", motionSens.toString())
                put("trigger:motion:dur", motionDurMs.toString())
            }
            if ("human" in triggers) {
                put("trigger:human:points", humanSens.toString())
                put("trigger:human:dur", humanDurMs.toString())
            }
            if ("audio" in triggers) {
                put("trigger:audio:db", audioSens.toString())
                put("trigger:audio:dur", audioDurMs.toString())
            }
            if ("accel" in triggers) {
                put("trigger:accel:g", accelSens.toString())
                put("trigger:accel:dur", accelDurMs.toString())
            }
            if ("flashlight" in actions) {
                put("action:flashlight:times", flashTimes.toString())
            }
        },
    )

    companion object {
        fun fromSettings(name: String, s: AppSettings): AlertConfigCard = AlertConfigCard(
            name = name,
            triggers = s.alertTriggers.toList(),
            actions = s.alertActions.toList(),
            motionSens = s.motionSens,
            motionDurMs = s.motionDurMs,
            humanSens = s.humanSens,
            humanDurMs = s.humanDurMs,
            audioSens = s.audioSens,
            audioDurMs = s.audioDurMs,
            accelSens = s.accelSens,
            accelDurMs = s.accelDurMs,
            flashTimes = s.flashTimes,
        )

        fun encode(cards: List<AlertConfigCard>): String =
            JSONArray().apply { cards.forEach { put(JSONObject(it.toJson())) } }.toString()

        fun decode(raw: String): List<AlertConfigCard> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    fun strList(key: String): List<String> {
                        val a = o.optJSONArray(key) ?: return emptyList()
                        return (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) }
                    }
                    AlertConfigCard(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = o.optString("name"),
                        triggers = strList("triggers"),
                        actions = strList("actions"),
                        motionSens = o.optInt("motionSens", 15),
                        motionDurMs = o.optInt("motionDurMs", 800),
                        humanSens = o.optInt("humanSens", 4),
                        humanDurMs = o.optInt("humanDurMs", 0),
                        audioSens = o.optInt("audioSens", 75),
                        audioDurMs = o.optInt("audioDurMs", 1000),
                        accelSens = o.optInt("accelSens", 3),
                        accelDurMs = o.optInt("accelDurMs", 1000),
                        flashTimes = o.optInt("flashTimes", 3),
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
