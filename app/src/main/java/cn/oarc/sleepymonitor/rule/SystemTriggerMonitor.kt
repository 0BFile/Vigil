package cn.oarc.sleepymonitor.rule

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.os.BatteryManager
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

/**
 * 系统类触发源：电源 / 电量 / 蓝牙 / 网络 / IP(ping) / 录制时长。
 * 通过 [onEvent] 把触发事件交给上层 fire()，与画面/声音类触发走同一条告警链路。
 */
class SystemTriggerMonitor(
    private val context: Context,
    private val onEvent: (type: String, label: String, extras: Map<String, Any?>) -> Unit,
) {

    data class PingTarget(
        val key: String,
        val host: String,
        val intervalSec: Int = 30,
        val failCount: Int = 3,
    )

    data class Config(
        val pingTargets: List<PingTarget> = emptyList(),
        val batteryLowPercent: Int = 20,
        val batteryHighPercent: Int = 90,
    )

    @Volatile var config: Config = Config()
        private set

    fun updateConfig(c: Config) {
        config = c
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pingJob: Job? = null
    private var running = false

    private var lastBatteryPercent = -1
    private var lastBluetoothOn = false

    private data class PingState(
        var host: String = "",
        var lastCheckAt: Long = 0L,
        var fails: Int = 0,
        var online: Boolean? = null,
    )

    private val pingStates = java.util.concurrent.ConcurrentHashMap<String, PingState>()

    private var receiverRegistered = false
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED ->
                    emit("power_connected", I18n.t("接入电源"), mapOf("state" to "connected"))
                Intent.ACTION_POWER_DISCONNECTED ->
                    emit("power_disconnected", I18n.t("断开电源"), mapOf("state" to "disconnected"))
                Intent.ACTION_BATTERY_CHANGED -> handleBattery(intent)
                BluetoothAdapter.ACTION_STATE_CHANGED -> handleBluetooth(intent)
            }
        }
    }

    fun start() {
        if (running) return
        running = true
        registerReceivers()
        registerNetworkCallback()
        startPingLoop()
        Log.i(TAG, "started")
        DiagLog.log(context, TAG, "started")
    }

    fun stop() {
        if (!running) return
        running = false
        runCatching { context.unregisterReceiver(receiver) }
        receiverRegistered = false
        networkCallback?.let { cb ->
            runCatching {
                context.getSystemService(ConnectivityManager::class.java)
                    ?.unregisterNetworkCallback(cb)
            }
        }
        networkCallback = null
        pingJob?.cancel()
        pingJob = null
        Log.i(TAG, "stopped")
    }

    /** 录制时长达到（由录制会话循环调用）。 */
    fun notifyRecordDurationReached(minutes: Int) {
        emit("record_duration", I18n.t("录制时长达到"), mapOf("minutes" to minutes))
    }

    /** 设备触摸/按键输入（由界面手势回调调用，带去抖）。 */
    fun notifyUserInput(source: String) {
        val now = System.currentTimeMillis()
        if (now - lastInputAt < INPUT_DEBOUNCE_MS) return
        lastInputAt = now
        emit("user_input", I18n.t("设备有输入"), mapOf("source" to source))
    }

    private var lastInputAt = 0L

    private fun registerReceivers() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        runCatching { context.registerReceiver(receiver, filter) }
            .onSuccess { receiverRegistered = true }
            .onFailure { Log.w(TAG, "registerReceiver failed: ${it.message}") }

        // 初始状态
        runCatching {
            val bm = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            bm?.let { handleBattery(it) }
        }
        runCatching {
            val adapter = BluetoothAdapter.getDefaultAdapter()
            lastBluetoothOn = adapter?.isEnabled == true
        }
    }

    private fun registerNetworkCallback() {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                emit("network_on", I18n.t("网络已连接"), emptyMap())
            }

            override fun onLost(network: Network) {
                emit("network_lost", I18n.t("网络已断开"), emptyMap())
            }
        }
        networkCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
            .onFailure { Log.w(TAG, "network callback failed: ${it.message}") }
    }

    private fun handleBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return
        val percent = level * 100 / scale
        val cfg = config
        if (cfg.batteryLowPercent > 0 && lastBatteryPercent >= 0 &&
            lastBatteryPercent > cfg.batteryLowPercent && percent <= cfg.batteryLowPercent
        ) {
            emit("battery_low", I18n.t("电量低于阈值"), mapOf("percent" to percent))
        }
        if (cfg.batteryHighPercent in 1..100 && lastBatteryPercent >= 0 &&
            lastBatteryPercent < cfg.batteryHighPercent && percent >= cfg.batteryHighPercent
        ) {
            emit("battery_high", I18n.t("电量高于阈值"), mapOf("percent" to percent))
        }
        lastBatteryPercent = percent
    }

    private fun handleBluetooth(intent: Intent?) {
        val state = intent?.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
            ?: return
        val on = state == BluetoothAdapter.STATE_ON
        if (lastBluetoothOn && !on) {
            emit("bluetooth_off", I18n.t("蓝牙已断开"), emptyMap())
        }
        lastBluetoothOn = on
    }

    private fun startPingLoop() {
        pingJob?.cancel()
        pingJob = scope.launch {
            while (isActive && running) {
                val cfg = config
                val targets = cfg.pingTargets
                val activeKeys = targets.map { it.key }.toSet()
                pingStates.keys.toList().forEach { key ->
                    if (key !in activeKeys) pingStates.remove(key)
                }
                val now = System.currentTimeMillis()
                targets.forEach { target ->
                    if (target.host.isBlank()) return@forEach
                    val st = pingStates.getOrPut(target.key) { PingState() }
                    if (st.host != target.host) {
                        // 目标地址变更后重新判断在线状态
                        st.host = target.host
                        st.fails = 0
                        st.online = null
                        st.lastCheckAt = 0L
                    }
                    val intervalMs = target.intervalSec.coerceIn(5, 3600) * 1000L
                    if (st.lastCheckAt != 0L && now - st.lastCheckAt < intervalMs) {
                        return@forEach
                    }
                    st.lastCheckAt = now
                    val ok = ActionExecutors.ping(target.host)
                    val wasOnline = st.online
                    if (ok) {
                        st.fails = 0
                        if (wasOnline == false) {
                            st.online = true
                            emit(
                                "ping_online",
                                I18n.t("IP 恢复在线"),
                                mapOf("host" to target.host, "target" to target.key),
                            )
                        } else {
                            st.online = true
                        }
                    } else {
                        st.fails++
                        if (wasOnline != false &&
                            st.fails >= target.failCount.coerceAtLeast(1)
                        ) {
                            st.online = false
                            emit(
                                "ping_lost",
                                I18n.t("IP 变为离线"),
                                mapOf(
                                    "host" to target.host,
                                    "target" to target.key,
                                    "fails" to st.fails,
                                ),
                            )
                        }
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun emit(type: String, label: String, extras: Map<String, Any?>) {
        Log.i(TAG, "trigger $type $extras")
        DiagLog.log(context, TAG, "trigger $type")
        onEvent(type, label, extras)
    }

    companion object {
        private const val TAG = "SM_SYSTRIG"
        private const val INPUT_DEBOUNCE_MS = 3000L
    }
}
