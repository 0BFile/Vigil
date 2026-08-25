package cn.oarc.sleepymonitor.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlin.math.log10
import kotlin.math.sqrt

class AudioMonitor(
    private val thresholdDb: Double = 75.0,
    private val cooldownMs: Long = 2000L,
    private val onLevel: (Double) -> Unit = {},
    private val onExceed: (Double) -> Unit = {},
) {
    private var record: AudioRecord? = null
    private var worker: Thread? = null

    @Volatile
    private var running = false

    fun start(context: Context, sampleRate: Int = 44100): Boolean {
        if (running) return true
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return false
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) return false
        val rec = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            maxOf(minBuf, sampleRate * 2),
        )
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            return false
        }
        record = rec
        running = true
        rec.startRecording()
        worker = Thread {
            val buf = ShortArray(2048)
            var lastEmit = 0L
            while (running) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) continue
                var sum = 0.0
                for (i in 0 until n) sum += buf[i].toDouble() * buf[i]
                val rms = sqrt(sum / n)
                val db = if (rms <= 0.0) {
                    0.0
                } else {
                    (20.0 * log10(rms / 32768.0) + 90.0).coerceIn(0.0, 120.0)
                }
                onLevel(db)
                val now = SystemClock.elapsedRealtime()
                if (db >= thresholdDb && now - lastEmit >= cooldownMs) {
                    lastEmit = now
                    onExceed(db)
                }
            }
        }.apply {
            priority = Thread.MIN_PRIORITY + 1
            start()
        }
        return true
    }

    fun stop() {
        running = false
        worker = null
        record?.let { r ->
            runCatching { r.stop() }
            runCatching { r.release() }
        }
        record = null
    }
}
