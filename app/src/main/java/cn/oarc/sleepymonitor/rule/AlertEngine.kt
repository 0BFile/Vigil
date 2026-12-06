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
    data class Other(val id: String) : AlertAction
}

class AlertEngine(
    private val context: Context,
    private val enabledTriggers: Set<String>,
    private val enabledActions: Set<String>,
    private val notificationContent: String,
    private val recordSoundToken: String,
    private val ringSoundToken: String,
    private val flashTimes: Int,
    private val curlUrl: String = "",
    private val smsNumber: String = "",
    private val waitSeconds: Int = 5,
    cameraManager: CameraManager,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var flashJob: kotlinx.coroutines.Job? = null
    @Volatile private var flashEndAt = 0L
    private var recordPlayer: MediaPlayer? = null
    private var ringPlayer: MediaPlayer? = null

    private val torch: (Boolean) -> Unit = { on ->
        runCatching { cameraManager.setTorch(on) }
    }

    /**
     * 按动作 id 执行单个告警动作（映射卡「就」段使用）。
     * params 为映射卡中该组件的设定（如闪烁次数、录音文件、URL 等）。
     * 返回是否真正执行了（未实现的动作返回 false 并记录日志，便于后续补齐执行器）。
     */
    fun executeAction(
        actionId: String,
        label: String,
        params: Map<String, String> = emptyMap(),
    ): Boolean {
        val time = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
        Log.i(TAG, "executeAction id=$actionId label=$label params=$params")
        DiagLog.log(context, TAG, "executeAction id=$actionId label=$label params=$params")
        return when (actionId) {
            "notification" -> {
                // 映射卡可单独设定通知内容；留空时使用全局内容
                fireNotification(AlertAction.AppNotification(label, time), params["text"])
                true
            }
            "flashlight" -> {
                val times = params["times"]?.toIntOrNull() ?: flashTimes
                fireFlashlight(AlertAction.Flashlight(times.coerceAtLeast(0)))
                true
            }
            "sound_record" -> {
                firePlay(CHANNEL_REC, resolveSoundToken(params["file"]))
                true
            }
            "ring" -> {
                firePlay(CHANNEL_RING, resolveRingToken(params["file"]))
                true
            }
            "curl" -> ActionExecutors.httpRequest(
                params["url"].orEmpty(),
                params["method"] ?: "GET",
            )
            "sms" -> ActionExecutors.sendSms(
                context,
                params["number"].orEmpty(),
                params["text"].orEmpty(),
            )
            "call" -> ActionExecutors.placeCall(context, params["number"].orEmpty())
            "end_record" -> ActionExecutors.stopRecording()
            "overlay" -> {
                val mode = params["mode"].orEmpty().trim().lowercase()
                val exit = mode == "exit" || mode == "退出" || mode == "off"
                ActionExecutors.toggleBlackScreen(context, enter = !exit)
            }
            "screen_light" -> ActionExecutors.screenBrightness(
                params["level"]?.toIntOrNull() ?: 80,
            )
            "wait" -> ActionExecutors.waitSeconds(params["seconds"]?.toIntOrNull() ?: 5) { }
            else -> {
                Log.w(TAG, "action not implemented yet: $actionId")
                DiagLog.log(context, TAG, "action not implemented yet: $actionId")
                false
            }
        }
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
        if ("wait" in enabledActions && waitSeconds > 0) {
            Log.i(TAG, "wait ${waitSeconds}s before actions")
            DiagLog.log(context, TAG, "wait ${waitSeconds}s before actions")
            scope.launch {
                delay(waitSeconds * 1000L)
                executeEnabledActions(label, time)
            }
            return true
        }
        return executeEnabledActions(label, time)
    }

    private fun executeEnabledActions(label: String, time: String): Boolean {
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
        // 以下动作全局模式同样生效（参数取全局设置）
        if ("curl" in enabledActions) {
            if (ActionExecutors.httpRequest(curlUrl, "GET")) fired += AlertAction.Other("curl")
        }
        if ("sms" in enabledActions) {
            if (ActionExecutors.sendSms(context, smsNumber, notificationContent.ifBlank { label })) {
                fired += AlertAction.Other("sms")
            }
        }
        if ("call" in enabledActions) {
            if (ActionExecutors.placeCall(context, smsNumber)) fired += AlertAction.Other("call")
        }
        if ("end_record" in enabledActions) {
            if (ActionExecutors.stopRecording()) fired += AlertAction.Other("end_record")
        }
        if ("overlay" in enabledActions) {
            if (ActionExecutors.toggleBlackScreen(context)) fired += AlertAction.Other("overlay")
        }
        if ("screen_light" in enabledActions) {
            if (ActionExecutors.screenBrightness(80)) fired += AlertAction.Other("screen_light")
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

    private fun renderContent(label: String, time: String, template: String? = null): String =
        (template?.takeIf { it.isNotBlank() }
            ?: notificationContent.ifBlank { I18n.t("{label} 触发 @ {time}") })
            .replace("{label}", label)
            .replace("{time}", time)

    private fun fireNotification(action: AlertAction.AppNotification, template: String? = null) {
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
                .setContentTitle(I18n.t("Sleepy Monitor 告警"))
                .setContentText(renderContent(action.label, action.time, template))
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    private fun fireFlashlight(action: AlertAction.Flashlight) {
        flashJob?.cancel()
        val job = scope.launch {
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
        flashJob = job
        job.invokeOnCompletion { flashEndAt = System.currentTimeMillis() + FLASH_MOTION_EXEMPT_MS }
    }

    /** 闪光灯闪耀期间（及结束后短暂窗口）豁免由此导致画面变化触发的运动检测，避免死循环 */
    fun isMotionSuppressed(): Boolean =
        flashJob?.isActive == true || System.currentTimeMillis() < flashEndAt

    private fun resolveRecordUri(): Uri? = soundUri(recordSoundToken)

    private fun resolveRingUri(): Uri? =
        if (ringSoundToken.startsWith("sys:")) Uri.parse(ringSoundToken.removePrefix("sys:")) else null

    /** 录音令牌：支持裸文件名、file: 前缀、content/文件 URI */
    private fun soundUri(token: String?): Uri? {
        val t = token.orEmpty().trim()
        if (t.isEmpty()) return null
        return when {
            t.startsWith("file:") -> {
                val f = File(FileHelper.importAudioDir(context), t.removePrefix("file:"))
                if (f.exists()) Uri.fromFile(f) else null
            }
            t.startsWith("content:") || t.startsWith("http") -> Uri.parse(t)
            else -> {
                val f = File(FileHelper.importAudioDir(context), t)
                if (f.exists()) Uri.fromFile(f) else null
            }
        }
    }

    private fun resolveSoundToken(token: String?): Uri? = soundUri(token) ?: resolveRecordUri()

    /** 铃声令牌：支持 sys: 前缀、content URI；留空回退全局铃声 */
    private fun resolveRingToken(token: String?): Uri? {
        val t = token.orEmpty().trim()
        return when {
            t.isEmpty() -> resolveRingUri()
            t.startsWith("sys:") -> Uri.parse(t.removePrefix("sys:"))
            else -> Uri.parse(t)
        }
    }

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
        private const val FLASH_MOTION_EXEMPT_MS = 800L
    }
}
