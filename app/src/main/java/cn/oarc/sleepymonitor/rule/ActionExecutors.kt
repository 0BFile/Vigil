package cn.oarc.sleepymonitor.rule

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.SmsManager
import android.util.Log
import cn.oarc.sleepymonitor.ui.overlay.OverlayActivity
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

/**
 * 告警动作执行器：把映射卡「就」段与全局告警的动作落到具体系统能力上。
 *
 * 与 [AlertEngine] 的区别：这里只做「能力调用」，不涉及告警判定；
 * 需要权限的动作（短信/电话）在未授权时返回 false 并记录日志，不崩溃。
 */
object ActionExecutors {

    private const val TAG = "SM_ACTION"
    private val main = Handler(Looper.getMainLooper())

    /** 宿主注入：结束当前视频录制（MonitorScreen 注册） */
    @Volatile var stopVideoRecording: (() -> Unit)? = null

    /** 宿主注入：屏幕亮度 0..100（MonitorScreen 应用到窗口） */
    @Volatile var applyBrightness: ((Int) -> Unit)? = null

    /** 宿主注入：设备触摸/按键输入通知（去抖后转成 user_input 触发） */
    @Volatile var notifyUserInput: ((String) -> Unit)? = null

    /** 宿主注入：SMS/CALL 权限请求（返回是否已授权） */
    @Volatile var requestSmsPermission: (() -> Boolean)? = null
    @Volatile var requestCallPermission: (() -> Boolean)? = null

    fun stopRecording(): Boolean {
        val hook = stopVideoRecording ?: run {
            Log.w(TAG, "stopVideoRecording hook not registered")
            return false
        }
        return main.post { runCatching(hook) }.let { true }
    }

    /** 由 OverlayActivity 注册：关闭当前黑屏界面 */
    @Volatile var closeBlackScreen: (() -> Unit)? = null

    fun toggleBlackScreen(context: Context, enter: Boolean? = null): Boolean = runCatching {
        val shouldEnter = enter ?: (closeBlackScreen == null)
        if (shouldEnter) {
            context.startActivity(
                Intent(context, OverlayActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        } else {
            val hook = closeBlackScreen
            if (hook == null) {
                Log.i(TAG, "exit black screen requested but no overlay is showing")
                false
            } else {
                main.post { runCatching(hook) }
                true
            }
        }
    }.getOrElse {
        Log.w(TAG, "black screen failed: ${it.message}")
        false
    }

    fun screenBrightness(level: Int): Boolean {
        val hook = applyBrightness ?: run {
            Log.w(TAG, "applyBrightness hook not registered")
            return false
        }
        val v = level.coerceIn(0, 100)
        main.post { runCatching { hook(v) } }
        return true
    }

    fun waitSeconds(seconds: Int, onDone: () -> Unit): Boolean {
        val s = seconds.coerceIn(0, 3600)
        main.postDelayed({ onDone() }, s * 1000L)
        return true
    }

    fun sendSms(context: Context, number: String, text: String): Boolean {
        if (!hasPermission(context, android.Manifest.permission.SEND_SMS)) {
            Log.w(TAG, "SEND_SMS not granted")
            requestSmsPermission?.invoke()
            return false
        }
        return runCatching {
            @Suppress("DEPRECATION")
            SmsManager.getDefault().sendTextMessage(number, null, text, null, null)
            true
        }.getOrElse {
            Log.w(TAG, "sendSms failed: ${it.message}")
            false
        }
    }

    fun placeCall(context: Context, number: String): Boolean {
        if (!hasPermission(context, android.Manifest.permission.CALL_PHONE)) {
            Log.w(TAG, "CALL_PHONE not granted")
            requestCallPermission?.invoke()
            return false
        }
        return runCatching {
            context.startActivity(
                Intent(Intent.ACTION_CALL, Uri.parse("tel:$number"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            true
        }.getOrElse {
            Log.w(TAG, "placeCall failed: ${it.message}")
            false
        }
    }

    /** curl/wget 语义：http(s) 走 HttpURLConnection，其余交给系统 curl/wget 命令行。 */
    fun httpRequest(url: String, method: String = "GET", timeoutSec: Int = 10): Boolean =
        runCatching {
            if (url.startsWith("http://") || url.startsWith("https://")) {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = method.uppercase().ifBlank { "GET" }
                conn.connectTimeout = timeoutSec.coerceIn(1, 120) * 1000
                conn.readTimeout = timeoutSec.coerceIn(1, 120) * 1000
                conn.instanceFollowRedirects = true
                val code = try {
                    conn.responseCode
                } finally {
                    conn.disconnect()
                }
                Log.i(TAG, "http $method $url -> $code")
                code in 200..399
            } else {
                execCommand("curl -s -m ${timeoutSec.coerceIn(1, 120)} $url")
            }
        }.getOrElse {
            Log.w(TAG, "httpRequest failed: ${it.message}")
            false
        }

    /** ping：true=在线 */
    fun ping(host: String, timeoutMs: Int = 1500): Boolean = runCatching {
        InetAddress.getByName(host).isReachable(timeoutMs.coerceIn(200, 5000))
    }.getOrElse {
        runCatching { execCommand("ping -c 1 -W ${timeoutMs.coerceIn(200, 5000) / 1000} $host") }
            .getOrDefault(false)
    }

    private fun execCommand(cmd: String): Boolean = runCatching {
        val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
        BufferedReader(InputStreamReader(p.inputStream)).use { it.readText() }
        p.waitFor() == 0
    }.getOrElse {
        Log.w(TAG, "exec failed: ${it.message}")
        false
    }

    /** 请求忽略电池优化（白名单） */
    fun requestIgnoreBatteryOptimizations(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        val pm = context.getSystemService(android.os.PowerManager::class.java)
        if (pm != null && pm.isIgnoringBatteryOptimizations(context.packageName)) return true
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrElse {
        Log.w(TAG, "battery whitelist failed: ${it.message}")
        false
    }

    private fun hasPermission(context: Context, permission: String): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
}
