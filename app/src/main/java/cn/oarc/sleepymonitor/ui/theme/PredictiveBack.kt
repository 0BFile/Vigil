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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.CancellationException

/** 预测返回完成、正在把当前页面滑出并准备切换页面 */
val LocalPredictiveBackSettling = compositionLocalOf { false }

/**
 * 预测返回（Predictive Back）动画容器。
 *
 * - 手势进行中：按进度把当前内容右移、缩小并淡化，露出 [backdrop]（上一页快照）
 * - 手势完成：从当前位置继续滑出当前页，完全露出上一页后再切换页面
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
    val exit = remember { Animatable(0f) }
    var settling by remember { mutableStateOf(false) }
    // onBack 触发的目标页要到下一次组合才会出现。必须等这次组合完成后再清 settling，
    // 否则 AnimatedContent 会看到 false，在预测动画结束后再播一次普通返回动画。
    var clearSettlingAfterComposition by remember { mutableStateOf(false) }
    if (clearSettlingAfterComposition) {
        SideEffect {
            clearSettlingAfterComposition = false
            settling = false
        }
    }
    PredictiveBackHandler(enabled = enabled) { events ->
        try {
            events.collect { event ->
                progress.snapTo(event.progress.coerceIn(0f, 1f))
                exit.snapTo(0f)
            }
            // 手势完成：从预测位置继续滑出，完全露出上一页后再切换，避免叠加页面滑动
            settling = true
            exit.animateTo(1f, tween(durationMillis = 220))
            // 先复位自身位移，让目标页在无过渡的情况下直接出现在正常位置
            progress.snapTo(0f)
            exit.snapTo(0f)
            clearSettlingAfterComposition = true
            onBack()
        } catch (e: CancellationException) {
            // 手势取消：弹回原位
            exit.snapTo(0f)
            clearSettlingAfterComposition = false
            settling = false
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
        val e = exit.value
        val baseTranslate = 0.18f * p
        val baseScale = 1f - 0.06f * p
        CompositionLocalProvider(LocalPredictiveBackSettling provides settling) {
            content(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = size.width * (baseTranslate + (1f - baseTranslate) * e)
                        val shrink = baseScale * (1f - 0.02f * e)
                        scaleX = shrink
                        scaleY = shrink
                        alpha = (1f - 0.18f * p) * (1f - e)
                    },
            )
        }
    }
}