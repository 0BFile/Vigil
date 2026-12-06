package cn.oarc.sleepymonitor.service

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import cn.oarc.sleepymonitor.ui.MainActivity

object OverlayWindowHelper {

    private var overlayView: View? = null

    fun isShowing(): Boolean = overlayView != null

    @SuppressLint("InflateParams")
    fun show(context: Context) {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(context)) return
        runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val pill = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setBackgroundColor(0xCC1B1B1B.toInt())
                gravity = Gravity.CENTER_VERTICAL
                setPadding(28, 14, 28, 14)
            }
            val dot = TextView(context).apply {
                text = "●"
                setTextColor(Color.parseColor("#E53935"))
                textSize = 12f
                setPadding(0, 0, 16, 0)
            }
            val label = TextView(context).apply {
                text = I18n.t("录制中 · 点击返回")
                setTextColor(Color.WHITE)
                textSize = 13f
            }
            pill.addView(dot)
            pill.addView(label)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 48
                y = 96
            }

            pill.setOnClickListener {
                runCatching {
                    context.startActivity(
                        Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    )
                }
                hide(context)
            }
            wm.addView(pill, params)
            overlayView = pill
        }
    }

    fun hide(context: Context) {
        val v = overlayView ?: return
        runCatching {
            (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v)
        }
        overlayView = null
    }

    /** 1x1 透明悬浮窗：仅用于隐式录制时保活，不显示任何内容 */
    fun showTransparent(context: Context) {
        if (overlayView != null) return
        if (!Settings.canDrawOverlays(context)) return
        runCatching {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val v = View(context)
            val params = WindowManager.LayoutParams(
                1,
                1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
            }
            wm.addView(v, params)
            overlayView = v
        }
    }
}
