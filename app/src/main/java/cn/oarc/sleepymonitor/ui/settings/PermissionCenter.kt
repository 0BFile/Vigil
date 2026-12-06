package cn.oarc.sleepymonitor.ui.settings

import android.app.NotificationManager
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
            I18n.t("相册权限(视频)"),
            "android.permission.READ_MEDIA_VIDEO",
        ),
        Item(
            "media_audio",
            I18n.t("相册权限(音频)"),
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
        Item("full_screen", I18n.t("后台弹出界面权限"), null),
        Item("media_volume", I18n.t("媒体音量控制权限"), null),
        Item(
            "activity",
            I18n.t("获取设备动作与方向权限"),
            android.Manifest.permission.ACTIVITY_RECOGNITION,
        ),
        Item("sms", I18n.t("发送短信权限"), android.Manifest.permission.SEND_SMS),
        Item("call", I18n.t("拨打电话权限"), android.Manifest.permission.CALL_PHONE),
    )

    fun granted(context: Context, item: Item): Boolean = when (item.id) {
        "overlay" -> Settings.canDrawOverlays(context)
        "battery" -> runCatching {
            val pm = context.getSystemService(PowerManager::class.java)
            pm != null && pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false)
        "notify" -> {
            val permissionGranted = item.permission == null ||
                ContextCompat.checkSelfPermission(context, item.permission) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        // 应用自身已声明 showWhenLocked / turnScreenOn，运行期必然可用
        "show_locked" -> true
        "full_screen" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            context.getSystemService(NotificationManager::class.java)?.canUseFullScreenIntent() == true
        } else {
            true
        }
        "media_volume" -> Settings.System.canWrite(context)
        else -> item.permission?.let {
            ContextCompat.checkSelfPermission(context, it) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        } ?: true
    }

    fun jump(context: Context, item: Item) {
        val intent = when (item.id) {
            "overlay" -> Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            )
            "battery" -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            "show_locked" -> appDetails(context)
            "full_screen" -> Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
            "media_volume" -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS)
            else -> appDetails(context)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    private fun appDetails(context: Context): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.parse("package:${context.packageName}"),
    )
}