package cn.oarc.sleepymonitor.ui.theme

import android.graphics.Bitmap
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.CancellationException

/**
 * 预测返回（Predictive Back）动画容器。
 *
 * - 手势进行中：按进度把当前内容右移、缩小并淡化，露出 [backdrop]（上一页快照）
 * - 手势完成：回调 [onBack] 执行实际返回导航
 * - 手势取消：弹回原位
 *
 * [backdrop] 为空时退回主题背景色。嵌套使用时最内层启用的 handler 优先。
 */
@Composable
fun PredictiveBackScale(
    enabled: Boolean,
    onBack: () -> Unit,
    backdrop: Bitmap? = null,
    modifier: Modifier = Modifier,
    content: @Composable (Modifier) -> Unit,
) {
    val progress = remember { Animatable(0f) }
    var navigating by remember { mutableStateOf(false) }
    // 手势完成后保持预测位置进入页面切换，同时平滑回正，避免先闪回初始位置
    LaunchedEffect(navigating) {
        if (navigating) {
            progress.animateTo(0f, tween(durationMillis = 280))
            navigating = false
        }
    }
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { event ->
                navigating = false
                progress.snapTo(event.progress.coerceIn(0f, 1f))
            }
            // 手势完成：保留当前预测位置，直接执行返回并平滑复位
            navigating = true
            onBack()
        } catch (e: CancellationException) {
            // 手势取消：弹回原位
            navigating = false
            progress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            throw e
        }
    }
    Box(modifier = modifier) {
        val image = remember(backdrop) { backdrop?.asImageBitmap() }
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
            )
        }
        val p = progress.value
        content(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = size.width * 0.18f * p
                    val shrink = 1f - 0.06f * p
                    scaleX = shrink
                    scaleY = shrink
                    alpha = 1f - 0.18f * p
                },
        )
    }
}