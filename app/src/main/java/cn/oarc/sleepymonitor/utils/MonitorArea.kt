package cn.oarc.sleepymonitor.utils

import kotlin.math.max
import kotlin.math.min

/**
 * 监测画面范围，使用归一化坐标（0..1），相对预览/分析画面的显示方向。
 *
 * 默认 [Full] 表示整幅画面。选区在检测时同时用于：
 * - 画面变化（运动）计算：只比较选区内的像素；
 * - 人形检测：只统计落在选区内的人体关键点。
 */
data class MonitorArea(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)

    val isFull: Boolean
        get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom

    /** 前摄预览会水平镜像，分析帧不会；把预览选区换算到分析帧方向。 */
    fun mirroredHorizontally(): MonitorArea =
        MonitorArea(1f - right, top, 1f - left, bottom)

    /**
     * 把显示方向的归一化选区换算到原始帧坐标。
     * rotation 为 CameraX 返回的顺时针旋转角度（0/90/180/270）。
     */
    fun toRawRotation(rotation: Int): MonitorArea = when (((rotation % 360) + 360) % 360) {
        90 -> MonitorArea(top, 1f - right, bottom, 1f - left)
        180 -> MonitorArea(1f - right, 1f - bottom, 1f - left, 1f - top)
        270 -> MonitorArea(1f - bottom, left, 1f - top, right)
        else -> this
    }

    fun encode(): String = "$left,$top,$right,$bottom"

    companion object {
        val Full = MonitorArea()

        fun decode(raw: String?): MonitorArea {
            val parts = raw?.split(',') ?: return Full
            if (parts.size != 4) return Full
            val l = parts[0].trim().toFloatOrNull() ?: return Full
            val t = parts[1].trim().toFloatOrNull() ?: return Full
            val r = parts[2].trim().toFloatOrNull() ?: return Full
            val b = parts[3].trim().toFloatOrNull() ?: return Full
            if (!l.isFinite() || !t.isFinite() || !r.isFinite() || !b.isFinite()) return Full
            val area = MonitorArea(
                left = l.coerceIn(0f, 1f),
                top = t.coerceIn(0f, 1f),
                right = r.coerceIn(0f, 1f),
                bottom = b.coerceIn(0f, 1f),
            )
            return if (area.width < 0.02f || area.height < 0.02f) Full else area
        }

        /** 保证选区合法且不小于 [minSize]。 */
        fun normalized(
            left: Float,
            top: Float,
            right: Float,
            bottom: Float,
            minSize: Float = 0.03f,
        ): MonitorArea {
            val l = min(left, right).coerceIn(0f, 1f - minSize)
            val t = min(top, bottom).coerceIn(0f, 1f - minSize)
            val r = max(left, right).coerceIn(l + minSize, 1f)
            val b = max(top, bottom).coerceIn(t + minSize, 1f)
            return MonitorArea(l, t, r, b)
        }
    }
}