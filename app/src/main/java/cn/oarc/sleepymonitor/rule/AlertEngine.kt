package cn.oarc.sleepymonitor.rule

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cn.oarc.sleepymonitor.camera.CameraManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface AlertAction {
    data class AppNotification(val label: String, val time: String) : AlertAction
    data class Flashlight(val durationMs: Long = 3000L) : AlertAction
    data class PlayAlarmSound(val durationMs: Long = 3000L) : AlertAction
}

class AlertEngine(
    private val context: Context,
    private val enabledTriggers: Set<String>,
    private val enabledActions: Set<String>,
    cameraManager: CameraManager,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var flashJob: kotlinx.coroutines.Job? = null
    private var soundPlayer: MediaPlayer? = null

    private val torch: (Boolean) -> Unit = { on ->
        runCatching { cameraManager.setTorch(on) }
    }

    fun onTrigger(type: String, label: String): Boolean {
        Log.i(TAG, "onTrigger type=$type triggers=$enabledTriggers actions=$enabledActions")
        if (type !in enabledTriggers) {
            Log.w(TAG, "suppressed: $type not in enabledTriggers")
            return false
        }
        if (enabledActions.isEmpty()) {
            Log.w(TAG, "suppressed: no enabled actions")
            return false
        }
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        val fired = mutableListOf<AlertAction>()
        if ("notification" in enabledActions) {
            val action = AlertAction.AppNotification(label, time)
            fireNotification(action)
            fired += action
        }
        if ("flashlight" in enabledActions) {
            val action = AlertAction.Flashlight()
            fireFlashlight(action)
            fired += action
        }
        if ("sound" in enabledActions) {
            val action = AlertAction.PlayAlarmSound()
            fireSound(action)
            fired += action
        }
        Log.i(TAG, "fired=${fired.map { it::class.simpleName }}")
        return fired.isNotEmpty()
    }

    private fun fireNotification(action: AlertAction.AppNotification) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED ||
            android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU
        if (!granted) {
            Log.w(TAG, "notification skipped: POST_NOTIFICATIONS denied")
            return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "告警通知", NotificationManager.IMPORTANCE_HIGH),
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(context.applicationInfo.icon)
                .setContentTitle("SleepyMonitor 告警")
                .setContentText("${action.label} 触发 @ ${action.time}")
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun fireFlashlight(action: AlertAction.Flashlight) {
        flashJob?.cancel()
        flashJob = scope.launch {
            val cycles = (action.durationMs / 500L).coerceAtLeast(1L)
            repeat(cycles.toInt()) {
                torch(true)
                delay(400)
                torch(false)
                delay(100)
            }
            torch(false)
        }
    }

    private fun fireSound(action: AlertAction.PlayAlarmSound) {
        soundPlayer?.runCatching { stop(); release() }
        soundPlayer = null
        scope.launch {
            val uri = withContext(Dispatchers.IO) {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            } ?: return@launch
            runCatching {
                val player = withContext(Dispatchers.IO) {
                    MediaPlayer.create(context, uri)
                } ?: return@launch
                soundPlayer = player
                player.start()
                delay(action.durationMs)
                player.runCatching { stop(); release() }
                if (soundPlayer === player) soundPlayer = null
            }
        }
    }

    companion object {
        private const val TAG = "SM-ALERT"
        private const val CHANNEL_ID = "alert_channel"
        private const val NOTIFICATION_ID = 4001
    }
}
