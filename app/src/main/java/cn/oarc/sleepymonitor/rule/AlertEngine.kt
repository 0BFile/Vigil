package cn.oarc.sleepymonitor.rule

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cn.oarc.sleepymonitor.camera.CameraManager
import cn.oarc.sleepymonitor.utils.DiagLog
import cn.oarc.sleepymonitor.utils.FileHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface AlertAction {
    data class AppNotification(val label: String, val time: String) : AlertAction
    data class Flashlight(val times: Int) : AlertAction
    data object PlayRecordSound : AlertAction
    data object PlayRingSound : AlertAction
}

class AlertEngine(
    private val context: Context,
    private val enabledTriggers: Set<String>,
    private val enabledActions: Set<String>,
    private val notificationContent: String,
    private val recordSoundToken: String,
    private val ringSoundToken: String,
    private val flashTimes: Int,
    cameraManager: CameraManager,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var flashJob: kotlinx.coroutines.Job? = null
    private var recordPlayer: MediaPlayer? = null
    private var ringPlayer: MediaPlayer? = null

    private val torch: (Boolean) -> Unit = { on ->
        runCatching { cameraManager.setTorch(on) }
    }

    fun onTrigger(type: String, label: String): Boolean {
        Log.i(TAG, "onTrigger type=$type triggers=$enabledTriggers actions=$enabledActions")
        DiagLog.log(context, TAG, "onTrigger type=$type triggers=$enabledTriggers actions=$enabledActions")
        if (type !in enabledTriggers) {
            Log.w(TAG, "suppressed: $type not in enabledTriggers")
            DiagLog.log(context, TAG, "suppressed: $type not in enabledTriggers")
            return false
        }
        if (enabledActions.isEmpty()) {
            Log.w(TAG, "suppressed: no enabled actions")
            DiagLog.log(context, TAG, "suppressed: no enabled actions")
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
            val action = AlertAction.Flashlight(flashTimes)
            fireFlashlight(action)
            fired += action
        }
        if ("sound_record" in enabledActions) {
            firePlay(CHANNEL_REC, resolveRecordUri())
            fired += AlertAction.PlayRecordSound
        }
        if ("sound_ring" in enabledActions) {
            firePlay(CHANNEL_RING, resolveRingUri())
            fired += AlertAction.PlayRingSound
        }
        Log.i(TAG, "fired=${fired.map { it::class.simpleName }}")
        DiagLog.log(context, TAG, "fired=${fired.map { it::class.simpleName }}")
        return fired.isNotEmpty()
    }

    fun cancelFlash() {
        flashJob?.cancel()
        flashJob = null
        torch(false)
    }

    private fun renderContent(label: String, time: String): String =
        notificationContent.ifBlank { I18n.t("{label} 触发 @ {time}") }
            .replace("{label}", label)
            .replace("{time}", time)

    private fun fireNotification(action: AlertAction.AppNotification) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED ||
            android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU
        if (!granted) {
            Log.w(TAG, "notification skipped: POST_NOTIFICATIONS denied")
            DiagLog.log(context, TAG, "notification skipped: POST_NOTIFICATIONS denied")
            return
        }
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, I18n.t("告警通知"), NotificationManager.IMPORTANCE_HIGH),
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(context.applicationInfo.icon)
                .setContentTitle(I18n.t("SleepyMonitor 告警"))
                .setContentText(renderContent(action.label, action.time))
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun fireFlashlight(action: AlertAction.Flashlight) {
        flashJob?.cancel()
        flashJob = scope.launch {
            if (action.times <= 0) {
                while (isActive) {
                    torch(true)
                    delay(400)
                    torch(false)
                    delay(100)
                }
                torch(false)
            } else {
                repeat(action.times) {
                    torch(true)
                    delay(400)
                    torch(false)
                    delay(100)
                }
                torch(false)
            }
        }
    }

    private fun resolveRecordUri(): Uri? = when {
        recordSoundToken.startsWith("file:") -> {
            val f = File(FileHelper.importAudioDir(context), recordSoundToken.removePrefix("file:"))
            if (f.exists()) Uri.fromFile(f) else null
        }
        else -> null
    }

    private fun resolveRingUri(): Uri? =
        if (ringSoundToken.startsWith("sys:")) Uri.parse(ringSoundToken.removePrefix("sys:")) else null

    private fun firePlay(channel: String, uri: Uri?) {
        val source = uri
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return
        val existing = if (channel == CHANNEL_REC) recordPlayer else ringPlayer
        existing?.runCatching { stop(); release() }
        if (channel == CHANNEL_REC) recordPlayer = null else ringPlayer = null
        scope.launch {
            runCatching {
                val player = withContext(Dispatchers.IO) {
                    MediaPlayer.create(context, source)
                } ?: return@launch
                if (channel == CHANNEL_REC) recordPlayer = player else ringPlayer = player
                player.setOnCompletionListener { p ->
                    p.runCatching { release() }
                    if (channel == CHANNEL_REC && recordPlayer === p) recordPlayer = null
                    if (channel == CHANNEL_RING && ringPlayer === p) ringPlayer = null
                }
                player.start()
                DiagLog.log(context, TAG, "play[$channel] $source")
            }.onFailure { err ->
                DiagLog.log(context, TAG, "play[$channel] failed", err)
            }
        }
    }

    companion object {
        private const val TAG = "SM-ALERT"
        private const val CHANNEL_ID = "alert_channel"
        private const val NOTIFICATION_ID = 4001
        private const val CHANNEL_REC = "rec"
        private const val CHANNEL_RING = "ring"
    }
}
