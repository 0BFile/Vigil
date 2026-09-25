package cn.oarc.sleepymonitor.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 配置集：触发/告警相关配置的快照，用于快速切换多套配置。
 * 自动保存开启时，当前配置变化会写回被选中的配置集。
 */
data class AlertConfigSet(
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
    val cards: List<AlertConfigCard> = emptyList(),
) {

    fun addCard(card: AlertConfigCard): AlertConfigSet = copy(cards = cards + card)

    fun removeCard(cardId: String): AlertConfigSet = copy(cards = cards.filterNot { it.id == cardId })

    /** 配置签名：用于判断当前配置是否变化（自动保存用）。 */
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
        put("cards", JSONArray().apply { cards.forEach { put(JSONObject(it.toJson())) } })
    }.toString()

    companion object {
        fun fromSettings(name: String, s: AppSettings): AlertConfigSet = AlertConfigSet(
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

        fun encode(sets: List<AlertConfigSet>): String =
            JSONArray().apply { sets.forEach { put(JSONObject(it.toJson())) } }.toString()

        fun decode(raw: String): List<AlertConfigSet> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    fun strList(key: String): List<String> {
                        val a = o.optJSONArray(key) ?: return emptyList()
                        return (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) }
                    }
                    AlertConfigSet(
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
                        cards = AlertConfigCard.decode(o.optJSONArray("cards")?.toString().orEmpty()),
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
