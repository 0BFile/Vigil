package cn.oarc.sleepymonitor.camera

import android.graphics.Bitmap
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions

class FrameAnalyzer(
    private val motionThresholdPct: Float = 15f,
    private val cooldownMs: Long = 1500L,
    private val diffPixelDelta: Int = 24,
    private val humanMinPoints: Int = 4,
    private val humanLikelihood: Float = 0.45f,
    private val frameSkip: Int = 1,
    private val frameSkipProvider: (() -> Int)? = null,
    private val onMotion: (Float) -> Unit,
    private val onHuman: () -> Unit,
) : ImageAnalysis.Analyzer {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build(),
    )

    private var prevGray: IntArray? = null
    private var lastMotionAt = 0L
    private var frameCount = 0L

    override fun analyze(proxy: ImageProxy) {
        // 抽帧：每 X 个画面只取 1 个（X<=1 表示不抽帧；X=0 表示停用分析）
        val skip = frameSkipProvider?.invoke() ?: frameSkip
        if (skip <= 0) {
            proxy.close()
            prevGray = null
            return
        }
        frameCount++
        if (skip > 1 && frameCount % skip != 0L) {
            proxy.close()
            return
        }
        cn.oarc.sleepymonitor.utils.RuntimeStats.onAnalyzedFrame()
        val rotation = proxy.imageInfo.rotationDegrees
        val bitmap = try {
            proxy.toBitmap()
        } catch (_: Exception) {
            proxy.close()
            return
        }

        val diff = diffRatio(bitmap)
        val now = System.currentTimeMillis()
        val motion = diff >= motionThresholdPct && (now - lastMotionAt) >= cooldownMs
        if (motion) {
            lastMotionAt = now
            onMotion(diff)
            val media = proxy.image
            if (media != null) {
                val input = InputImage.fromMediaImage(media, rotation)
                detector.process(input)
                    .addOnSuccessListener { pose ->
                        val inFrame = pose.allPoseLandmarks.count { it.inFrameLikelihood > humanLikelihood }
                        if (inFrame >= humanMinPoints) onHuman()
                    }
                    .addOnCompleteListener { proxy.close() }
                return
            }
        }
        proxy.close()
    }

    private fun diffRatio(src: Bitmap): Float {
        val small = Bitmap.createScaledBitmap(src, 32, 32, true)
        val px = IntArray(32 * 32)
        small.getPixels(px, 0, 32, 0, 0, 32, 32)
        small.recycle()
        val gray = IntArray(px.size) { i ->
            val p = px[i]
            (p shr 16 and 0xFF) * 299 / 1000 +
                (p shr 8 and 0xFF) * 587 / 1000 +
                (p and 0xFF) * 114 / 1000
        }
        val prev = prevGray
        prevGray = gray
        if (prev == null || prev.size != gray.size) return 0f
        var changed = 0
        for (i in gray.indices) {
            if (kotlin.math.abs(gray[i] - prev[i]) > diffPixelDelta) changed++
        }
        return changed * 100f / gray.size
    }

    fun release() {
        runCatching { detector.close() }
    }
}
