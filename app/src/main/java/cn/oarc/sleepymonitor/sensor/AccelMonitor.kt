package cn.oarc.sleepymonitor.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import kotlin.math.abs
import kotlin.math.sqrt

class AccelMonitor(
    private val threshold: Float = 3f,
    private val cooldownMs: Long = 2000L,
    private val onLevel: (Float) -> Unit = {},
    private val onExceed: (Float) -> Unit = {},
) : SensorEventListener {

    private var manager: SensorManager? = null

    @Volatile
    private var running = false

    @Volatile
    private var peak = 0f

    @Volatile
    private var lastEmit = 0L

    fun start(context: Context, samplingPeriodUs: Int = SensorManager.SENSOR_DELAY_GAME): Boolean {
        if (running) return true
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return false
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return false
        manager = sm
        running = true
        peak = 0f
        lastEmit = 0L
        val ok = sm.registerListener(this, sensor, samplingPeriodUs)
        if (!ok) {
            running = false
            return false
        }
        return true
    }

    override fun onSensorChanged(event: SensorEvent) {
        val x = event.values.getOrElse(0) { 0f }
        val y = event.values.getOrElse(1) { 0f }
        val z = event.values.getOrElse(2) { 0f }
        val magnitude = sqrt(x * x + y * y + z * z)
        val delta = abs(magnitude - 9.81f)
        onLevel(delta)
        if (delta > peak) peak = delta
        val now = SystemClock.elapsedRealtime()
        if (delta >= threshold && now - lastEmit >= cooldownMs) {
            lastEmit = now
            onExceed(peak.coerceAtLeast(delta))
            peak = 0f
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun stop() {
        running = false
        runCatching { manager?.unregisterListener(this) }
        manager = null
    }
}
