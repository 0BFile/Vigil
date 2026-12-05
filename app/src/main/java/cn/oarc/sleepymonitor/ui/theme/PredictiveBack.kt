package cn.oarc.sleepymonitor.ui.theme

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.CancellationException

/**
 * 预测返回（Predictive Back）动画容器。
 *
 * - 手势进行中：按 [progress] 跟随手指，把整块内容轻微右移、缩小并淡化
 * - 手势完成：回调 [onBack] 执行实际返回导航
 * - 手势取消：弹回原位
 *
 * 嵌套使用时，最内层启用的 handler 优先（与 OnBackPressedDispatcher 一致）。
 */
@Composable
fun PredictiveBackScale(
    enabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val progress = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { event ->
                progress.snapTo(event.progress.coerceIn(0f, 1f))
            }
            // 手势完成：复位后执行返回
            progress.snapTo(0f)
            onBack()
        } catch (e: CancellationException) {
            // 手势取消：弹回原位
            progress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            throw e
        }
    }
    val p = progress.value
    content(
        modifier.graphicsLayer {
            translationX = size.width * 0.18f * p
            val shrink = 1f - 0.06f * p
            scaleX = shrink
            scaleY = shrink
            alpha = 1f - 0.18f * p
        },
    )
}