package cn.oarc.sleepymonitor.rule

import android.content.Context
import android.os.PowerManager
import android.util.Log
import cn.oarc.sleepymonitor.ui.i18n.I18n
import cn.oarc.sleepymonitor.utils.DiagLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * 温度监控：优先读 thermal_zone（可读到具体摄氏度），否则退回 PowerManager 的热状态。
 * 达到 [ThermalStatus.SEVERE] 时置 [highTemperature]，供录制抽帧降速使用。
 */
class ThermalMonitor(private val context: Context) {

    @Volatile var highTemperature: Boolean = false
        private set

    @Volatile var lastCelsius: Float = -1f
        private set

    @Volatile var lastStatus: Int = PowerManager.THERMAL_STATUS_NONE
        private set

    @Volatile var reduceEnabled: Boolean = true

    /** 状态变化回调（进入/退出高温） */
    @Volatile var onChange: ((Boolean) -> Unit)? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    fun start() {
        if (job != null) return
        job = scope.launch {
            while (isActive) {
                val celsius = readThermalZone()
                if (celsius > 0f) {
                    lastCelsius = celsius
                    updateHigh(celsius >= HIGH_CELSIUS)
                } else {
                    val pm = context.getSystemService(PowerManager::class.java)
                    val status = pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
                    lastStatus = status
                    updateHigh(status >= PowerManager.THERMAL_STATUS_SEVERE)
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun stop() {
        job?.cancel()
        job = null
    }

    private fun updateHigh(next: Boolean) {
        if (next == highTemperature) return
        highTemperature = next
        Log.i(TAG, "high temperature = $next (celsius=$lastCelsius status=$lastStatus)")
        DiagLog.log(context, TAG, "thermal high=$next celsius=$lastCelsius")
        onChange?.invoke(next)
    }

    /**
     * 读取 SoC 温度：优先使用 CPU/GPU/AP 等类型的热区，避免把电池、充电、
     * 外壳等热区的高温误判为「负载过重」。
     */
    private fun readThermalZone(): Float {
        val dir = File("/sys/class/thermal")
        if (!dir.isDirectory) return -1f
        val zones = dir.listFiles { f: File -> f.name.startsWith("thermal_zone") } ?: return -1f
        var preferred = -1f
        var fallback = -1f
        for (zone in zones) {
            val tempFile = File(zone, "temp")
            if (!tempFile.canRead()) continue
            val raw = runCatching { tempFile.readText().trim() }.getOrNull() ?: continue
            val milli = raw.toLongOrNull() ?: continue
            val celsius = milli / 1000f
            if (celsius <= 0f) continue
            val type = runCatching { File(zone, "type").readText().trim().lowercase() }
                .getOrNull().orEmpty()
            val isChipZone = type.contains("cpu") || type.contains("soc") ||
                type.contains("gpu") || type.contains("ap") || type.contains("tsens") ||
                type.contains("big") || type.contains("little") || type.contains("core")
            val isBatteryZone = type.contains("batt") || type.contains("charg") ||
                type.contains("usb") || type.contains("pmic") || type.contains("shell") ||
                type.contains("backlight") || type.contains("skin")
            if (isChipZone) {
                if (celsius > preferred) preferred = celsius
            } else if (!isBatteryZone) {
                if (celsius > fallback) fallback = celsius
            }
        }
        return if (preferred > 0f) preferred else fallback
    }

    /** 优化建议文本（诊断面板展示）。 */
    fun advice(): List<String> {
        val out = mutableListOf<String>()
        if (highTemperature) {
            out += I18n.t("温度偏高：已自动降低录制帧率，建议降低保存分辨率或缩短单片时长")
        }
        if (lastCelsius in 1f..<HIGH_CELSIUS && lastCelsius > 45f) {
            out += I18n.t("温度偏高：可考虑启用高温降帧或关闭不必要检测项") +
                " (" + lastCelsius + "°C)"
        }
        if (lastCelsius <= 0f && lastStatus == PowerManager.THERMAL_STATUS_NONE) {
            out += I18n.t("未读到具体温度（系统未开放 thermal_zone），仅按热状态判断")
        }
        return out
    }

    companion object {
        private const val TAG = "SM_THERMAL"
        private const val POLL_INTERVAL_MS = 20_000L
        private const val HIGH_CELSIUS = 55f
    }
}
