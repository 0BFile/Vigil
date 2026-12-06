package cn.oarc.sleepymonitor.camera

import android.graphics.Bitmap
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import cn.oarc.sleepymonitor.utils.MonitorArea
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
    /** 监测画面范围（显示方向）；默认整幅画面。 */
    private val areaProvider: () -> MonitorArea = { MonitorArea.Full },
    /** 前摄预览镜像时置 true，把预览选区换算到分析帧。 */
    private val mirrorXProvider: () -> Boolean = { false },
    private val onMotion: (Float) -> Unit,
    private val onHuman: (Int) -> Unit,
) : ImageAnalysis.Analyzer {

    private val detector = PoseDetection.getClient(
        PoseDetectorOptions.Builder()
            .setDetectorMode(PoseDetectorOptions.STREAM_MODE)
            .build(),
    )

    private var prevGray: IntArray? = null
    private var lastArea: MonitorArea? = null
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

        val diff = run {
            val area = areaProvider().let { if (mirrorXProvider()) it.mirroredHorizontally() else it }
            if (area != lastArea) {
                lastArea = area
                prevGray = null
            }
            diffRatio(bitmap, area, rotation)
        }
        bitmap.recycle()
        val now = System.currentTimeMillis()
        val motion = diff >= motionThresholdPct && (now - lastMotionAt) >= cooldownMs
        if (motion) {
            lastMotionAt = now
            onMotion(diff)
            val media = proxy.image
            if (media != null) {
                val input = InputImage.fromMediaImage(media, rotation)
                val orientedWidth = if (rotation % 180 == 0) proxy.width else proxy.height
                val orientedHeight = if (rotation % 180 == 0) proxy.height else proxy.width
                val area = lastArea ?: MonitorArea.Full
                detector.process(input)
                    .addOnSuccessListener { pose ->
                        val visible = if (orientedWidth <= 0 || orientedHeight <= 0) {
                            emptyList()
                        } else {
                            pose.allPoseLandmarks.filter { it.inFrameLikelihood > humanLikelihood }
                        }
                        // 前提仍是画面中有人形；自定义范围时要求至少有关键点落在选区内
                        val anyInArea = area.isFull || visible.any { landmark ->
                            area.contains(
                                landmark.position.x / orientedWidth,
                                landmark.position.y / orientedHeight,
                            )
                        }
                        if (visible.size >= humanMinPoints && anyInArea) onHuman(visible.size)
                    }
                    .addOnCompleteListener { proxy.close() }
                return
            }
        }
        proxy.close()
    }

    private fun diffRatio(src: Bitmap, area: MonitorArea, rotation: Int): Float {
        val raw = area.toRawRotation(rotation)
        val srcW = src.width
        val srcH = src.height
        if (srcW <= 0 || srcH <= 0) return 0f
        val x = (raw.left * srcW).toInt().coerceIn(0, srcW - 1)
        val y = (raw.top * srcH).toInt().coerceIn(0, srcH - 1)
        val right = (raw.right * srcW).toInt().coerceIn(x + 1, srcW)
        val bottom = (raw.bottom * srcH).toInt().coerceIn(y + 1, srcH)
        val cropW = right - x
        val cropH = bottom - y
        val crop = if (x == 0 && y == 0 && cropW == srcW && cropH == srcH) {
            src
        } else {
            Bitmap.createBitmap(src, x, y, cropW, cropH)
        }
        val small = Bitmap.createScaledBitmap(crop, 32, 32, true)
        if (crop !== src && crop !== small) crop.recycle()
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
