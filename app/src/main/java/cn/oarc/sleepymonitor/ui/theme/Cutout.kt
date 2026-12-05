package cn.oarc.sleepymonitor.ui.theme

import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 远离刘海的一侧 */
enum class AwaySide { Top, Bottom, Start, End }

/**
 * 当前方向下的刘海信息：尺寸 + 远离刘海的一侧。
 * 利用 displayCutout 的真实安全区，而不是写死的数值。
 */
data class CutoutInfo(val extent: Dp, val awaySide: AwaySide)

@Composable
fun rememberCutoutInfo(): CutoutInfo {
    val density = LocalDensity.current
    val insets = WindowInsets.displayCutout
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val top = with(density) { insets.getTop(this).toDp() }
    val bottom = with(density) { insets.getBottom(this).toDp() }
    val left = with(density) { insets.getLeft(this, layoutDirection).toDp() }
    val right = with(density) { insets.getRight(this, layoutDirection).toDp() }
    val portrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    return if (portrait) {
        when {
            top > 0.dp -> CutoutInfo(top, AwaySide.Bottom)
            bottom > 0.dp -> CutoutInfo(bottom, AwaySide.Top)
            else -> CutoutInfo(0.dp, AwaySide.Bottom)
        }
    } else {
        when {
            left > 0.dp -> CutoutInfo(left, AwaySide.End)
            right > 0.dp -> CutoutInfo(right, AwaySide.Start)
            else -> CutoutInfo(0.dp, AwaySide.End)
        }
    }
}

/** 在远离刘海的一侧补上与刘海等宽的空白，使布局在视觉上对称 */
@Composable
fun Modifier.awayFromCutoutPadding(): Modifier {
    val info = rememberCutoutInfo()
    if (info.extent <= 0.dp) return this
    return when (info.awaySide) {
        AwaySide.Top -> this.padding(top = info.extent)
        AwaySide.Bottom -> this.padding(bottom = info.extent)
        AwaySide.Start -> this.padding(start = info.extent)
        AwaySide.End -> this.padding(end = info.extent)
    }
}