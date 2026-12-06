package cn.oarc.sleepymonitor.utils

import android.content.Context
import cn.oarc.sleepymonitor.data.db.AppDatabase
import cn.oarc.sleepymonitor.data.db.TriggerEventRow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object EventSink {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        if (appContext == null) appContext = context.applicationContext
    }

    fun report(
        type: String,
        label: String,
        durMs: Long = 0L,
        extras: Map<String, Any?> = emptyMap(),
    ) {
        if (!RecordEventLogger.eventLogEnabled) return
        val clampedDur = durMs.coerceAtLeast(0L)
        RecordEventLogger.event(type, label, clampedDur, extras)
        val ctx = appContext ?: return
        val extrasText = extras.entries
            .filter { it.value != null }
            .joinToString(",") { "${it.key}=${it.value}" }
            .ifEmpty { null }
        scope.launch {
            runCatching {
                AppDatabase.get(ctx).triggerEventDao().insert(
                    TriggerEventRow(
                        type = type,
                        label = label,
                        timestamp = System.currentTimeMillis(),
                        durMs = clampedDur,
                        sessionId = RecordEventLogger.currentSessionId(),
                        extras = extrasText,
                    ),
                )
            }.onFailure { err ->
                DiagLog.log(ctx, "SM-DB", "room insert failed type=$type", err)
            }
        }
    }
}
