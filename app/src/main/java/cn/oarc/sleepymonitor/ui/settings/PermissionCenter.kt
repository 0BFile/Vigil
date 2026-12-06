package cn.oarc.sleepymonitor.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cn.oarc.sleepymonitor.ui.i18n.I18n

/**
 * 权限中心：逐项查询授权状态并跳转到对应系统设置页。
 * 状态全部由应用侧 API / 系统能力查询得出，不再要求用户自行到系统设置里确认。
 */
object PermissionCenter {

    enum class Status { GRANTED, PARTIAL, DENIED }

    data class Item(
        val id: String,
        val label: String,
        val permission: String?,
        val enabled: Boolean = true,
    )

    val items: List<Item> = listOf(
        Item("camera", I18n.t("摄像头权限"), android.Manifest.permission.CAMERA),
        Item("mic", I18n.t("麦克风权限"), android.Manifest.permission.RECORD_AUDIO),
        Item(
            "media_video",
            I18n.t("相册读写权限"),
            "android.permission.READ_MEDIA_VIDEO",
        ),
        Item(
            "media_audio",
            I18n.t("媒体读写权限"),
            "android.permission.READ_MEDIA_AUDIO",
        ),
        Item(
            "notify",
            I18n.t("通知权限"),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                android.Manifest.permission.POST_NOTIFICATIONS
            } else {
                null
            },
        ),
        Item("coarse", I18n.t("粗略位置"), android.Manifest.permission.ACCESS_COARSE_LOCATION),
        Item("fine", I18n.t("详细位置"), android.Manifest.permission.ACCESS_FINE_LOCATION),
        Item("internet", I18n.t("联网权限"), android.Manifest.permission.INTERNET),
        Item(
            "net_state",
            I18n.t("网络状态权限"),
            android.Manifest.permission.ACCESS_NETWORK_STATE,
        ),
        Item(
            "nearby",
            I18n.t("附近设备"),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                android.Manifest.permission.BLUETOOTH_CONNECT
            } else {
                android.Manifest.permission.BLUETOOTH
            },
        ),
        Item("overlay", I18n.t("悬浮窗权限"), null),
        Item("show_locked", I18n.t("锁屏上显示权限"), null),
        Item("sms", I18n.t("发送短信权限"), android.Manifest.permission.SEND_SMS),
        Item("call", I18n.t("拨打电话权限"), android.Manifest.permission.CALL_PHONE),
    )

    fun status(context: Context, item: Item): Status = when (item.id) {
        "media_video" -> when {
            hasPermission(context, "android.permission.READ_MEDIA_VIDEO") -> Status.GRANTED
            // Android 14+ 可能只授予「选中的照片和视频」，此时 READ_MEDIA_VIDEO 仍为拒绝
            hasPermission(context, "android.permission.READ_MEDIA_VISUAL_USER_SELECTED") -> Status.PARTIAL
            else -> Status.DENIED
        }
        "overlay" -> boolStatus(Settings.canDrawOverlays(context))
        "battery" -> boolStatus(runCatching {
            val pm = context.getSystemService(PowerManager::class.java)
            pm != null && pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false))
        "notify" -> {
            val permissionGranted = item.permission == null ||
                hasPermission(context, item.permission)
            boolStatus(
                permissionGranted &&
                    NotificationManagerCompat.from(context).areNotificationsEnabled(),
            )
        }
        // 应用自身已声明 showWhenLocked / turnScreenOn，运行期必然可用
        "show_locked" -> Status.GRANTED
        else -> boolStatus(item.permission?.let { hasPermission(context, it) } ?: true)
    }

    private fun boolStatus(granted: Boolean): Status =
        if (granted) Status.GRANTED else Status.DENIED

    private fun hasPermission(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    fun jump(context: Context, item: Item) {
        val intent = when (item.id) {
            "overlay" -> Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            )
            "battery" -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            "show_locked" -> appDetails(context)
            else -> appDetails(context)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun appDetails(context: Context): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"),
    )
}