package cn.oarc.sleepymonitor.utils

import android.app.Activity
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy

/**
 * 捕获当前窗口画面（含 SurfaceView / 相机预览），用作预测返回时的「上一页」背景。
 * 结果会缩放到 [scale]，避免为动画保留整屏大图。
 */
object WindowSnapshot {

    fun capture(
        activity: Activity,
        scale: Float = 0.5f,
        onResult: (Bitmap?) -> Unit,
    ) {
        val window = activity.window
        val view = window.decorView
        val w = view.width
        val h = view.height
        if (w <= 0 || h <= 0) {
            onResult(null)
            return
        }
        val full = runCatching {
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        }.getOrNull() ?: run {
            onResult(null)
            return
        }
        val handler = Handler(Looper.getMainLooper())
        val done = java.util.concurrent.atomic.AtomicBoolean(false)
        fun deliver(bitmap: Bitmap?) {
            if (done.compareAndSet(false, true)) {
                onResult(bitmap)
            } else {
                bitmap?.recycle()
            }
        }
        // 兜底：极端情况下 PixelCopy 不回调时不能让导航一直挂起
        handler.postDelayed({ deliver(null) }, 300)
        runCatching {
            PixelCopy.request(
                window,
                full,
                { result ->
                    if (result == PixelCopy.SUCCESS) {
                        val scaled = if (scale in 0.05f..0.99f) {
                            runCatching {
                                Bitmap.createScaledBitmap(
                                    full,
                                    (w * scale).toInt().coerceAtLeast(1),
                                    (h * scale).toInt().coerceAtLeast(1),
                                    true,
                                )
                            }.getOrNull() ?: full
                        } else {
                            full
                        }
                        if (scaled !== full) full.recycle()
                        deliver(scaled)
                    } else {
                        full.recycle()
                        deliver(null)
                    }
                },
                handler,
            )
        }.onFailure {
            full.recycle()
            deliver(null)
        }
    }
}