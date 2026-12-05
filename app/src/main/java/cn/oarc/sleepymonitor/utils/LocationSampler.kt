package cn.oarc.sleepymonitor.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat

/**
 * 按「记录位置」设置的间隔采样并写入录制日志（LOC 行）。
 * - intervalMinutes > 0：开始时立即记录一次，之后每 X 分钟记录一次
 * - intervalMinutes = 0：仅记录开始时的位置
 * LOC 不是事件，不会出现在事件列表里，只用于回放时按进度显示位置。
 */
object LocationSampler {

    private val handler = Handler(Looper.getMainLooper())
    private var appContext: Context? = null
    private var intervalMinutes = 0
    private var running = false
    private var generation = 0
    private var firstTick = true

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            sample()
            if (intervalMinutes > 0) {
                handler.postDelayed(this, intervalMinutes * 60_000L)
            }
        }
    }

    fun start(context: Context, intervalMin: Int) {
        stop()
        appContext = context.applicationContext
        intervalMinutes = intervalMin.coerceAtLeast(0)
        firstTick = true
        running = true
        handler.post(tick)
    }

    fun updateInterval(intervalMin: Int) {
        val v = intervalMin.coerceAtLeast(0)
        if (v == intervalMinutes) return
        intervalMinutes = v
        if (running) {
            handler.removeCallbacks(tick)
            handler.post(tick)
        }
    }

    fun stop() {
        running = false
        generation++
        handler.removeCallbacks(tick)
        appContext = null
    }

    private fun sample() {
        val ctx = appContext ?: return
        if (!hasPermission(ctx)) return
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        ).filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return

        val gen = generation
        // 首次采样不强制写入，避免和日志开头的最近位置重复
        val force = !firstTick
        firstTick = false
        val executor = ContextCompat.getMainExecutor(ctx)
        val consumer = java.util.function.Consumer<Location> { l ->
            if (!running || gen != generation) return@Consumer
            RecordEventLogger.updateLocation(GeoSnapshot.format(l), force = force)
        }
        providers.forEach { provider ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    lm.getCurrentLocation(provider, null, executor, consumer)
                } else {
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(provider, { l -> consumer.accept(l) }, Looper.getMainLooper())
                }
            }
        }
    }

    private fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
}
