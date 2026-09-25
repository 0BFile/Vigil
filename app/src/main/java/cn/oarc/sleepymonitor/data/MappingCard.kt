package cn.oarc.sleepymonitor.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 自动化映射卡：当（触发组件）…若（监测组件）…就（告警组件）
 * 引擎接线前的纯数据结构 + 持久化编解码。
 */
data class MappingCard(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "",
    val enabled: Boolean = true,
    val triggerIds: List<String> = emptyList(),
    val matchMode: String = "any",
    val monitorIds: List<String> = emptyList(),
    val conditionMode: String = "all",
    val actionIds: List<String> = emptyList(),
    val collapsed: Boolean = false,
    val params: Map<String, String> = emptyMap(),
) {

    fun param(section: String, componentId: String, specKey: String): String =
        params["$section:$componentId:$specKey"].orEmpty()

    fun withParam(
        section: String,
        componentId: String,
        specKey: String,
        value: String,
    ): MappingCard = copy(
        params = params + ("$section:$componentId:$specKey" to value),
    )

    fun toJson(): String = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("enabled", enabled)
        put("triggers", JSONArray(triggerIds))
        put("match", matchMode)
        put("monitors", JSONArray(monitorIds))
        put("condition", conditionMode)
        put("actions", JSONArray(actionIds))
        put("collapsed", collapsed)
        put("params", JSONObject(params as Map<*, *>))
    }.toString()

    companion object {
        @Volatile private var cachedRaw: String? = null
        @Volatile private var cachedList: List<MappingCard> = emptyList()

        /** 带缓存的解析：同一份原文只解析一次（事件回调高频调用） */
        fun decodeCached(raw: String): List<MappingCard> {
            if (raw == cachedRaw) return cachedList
            val parsed = decode(raw)
            cachedRaw = raw
            cachedList = parsed
            return parsed
        }

        fun encode(cards: List<MappingCard>): String =
            JSONArray().apply { cards.forEach { put(JSONObject(it.toJson())) } }.toString()

        fun decode(raw: String): List<MappingCard> {
            if (raw.isBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    fun strList(key: String): List<String> {
                        val a = o.optJSONArray(key) ?: return emptyList()
                        return (0 until a.length()).mapNotNull { a.optString(it).takeIf(String::isNotBlank) }
                    }
                    val p = o.optJSONObject("params")
                    val paramMap = buildMap {
                        if (p != null) {
                            p.keys().forEach { k -> put(k, p.optString(k)) }
                        }
                    }
                    MappingCard(
                        id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                        name = o.optString("name"),
                        enabled = o.optBoolean("enabled", true),
                        triggerIds = strList("triggers"),
                        matchMode = o.optString("match", "any"),
                        monitorIds = strList("monitors"),
                        conditionMode = o.optString("condition", "all"),
                        actionIds = strList("actions"),
                        collapsed = o.optBoolean("collapsed", false),
                        params = paramMap,
                    )
                }
            }.getOrDefault(emptyList())
        }

        /** 从「全局」配置集导入为一张映射卡副本。 */
        fun fromConfigSet(index: Int, triggers: List<String>, actions: List<String>): MappingCard =
            MappingCard(
                name = "",
                triggerIds = triggers,
                actionIds = actions,
                params = mapOf("meta:index" to index.toString()),
            )
    }
}
