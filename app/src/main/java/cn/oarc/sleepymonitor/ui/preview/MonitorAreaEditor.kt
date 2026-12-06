package cn.oarc.sleepymonitor.ui.preview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.ui.i18n.I18n
import cn.oarc.sleepymonitor.utils.MonitorArea

private enum class AreaDragMode { None, New, Move, TopLeft, TopRight, BottomLeft, BottomRight }

/**
 * 在预览画面上框选监测范围。
 * - 空白处拖动：新建选区
 * - 选区内拖动：整体移动
 * - 拖动四角：调整大小
 */
@Composable
internal fun MonitorAreaEditor(
    initial: MonitorArea,
    onCancel: () -> Unit,
    onConfirm: (MonitorArea) -> Unit,
    modifier: Modifier = Modifier,
) {
    var area by remember { mutableStateOf(initial) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val handleHitPx = with(density) { 26.dp.toPx() }
    val minSize = 0.05f
    val accent = MaterialTheme.colorScheme.primary

    Box(modifier = modifier) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size = it }
                .pointerInput(Unit) {
                    var mode = AreaDragMode.None
                    var startArea = MonitorArea.Full
                    var anchor = Offset.Zero
                    var startPoint = Offset.Zero

                    fun toNorm(p: Offset): Offset {
                        if (size.width <= 0 || size.height <= 0) return Offset.Zero
                        return Offset(
                            (p.x / size.width).coerceIn(0f, 1f),
                            (p.y / size.height).coerceIn(0f, 1f),
                        )
                    }

                    detectDragGestures(
                        onDragStart = { offset ->
                            if (size.width <= 0 || size.height <= 0) return@detectDragGestures
                            val current = area
                            val l = current.left * size.width
                            val t = current.top * size.height
                            val r = current.right * size.width
                            val b = current.bottom * size.height
                            fun near(x: Float, y: Float): Boolean =
                                (offset - Offset(x, y)).getDistance() <= handleHitPx

                            startArea = current
                            startPoint = offset
                            anchor = toNorm(offset)
                            mode = when {
                                // 默认全画面时，任意拖动都开始新建选区，避免只能整体移动
                                current.isFull -> AreaDragMode.New
                                near(l, t) -> AreaDragMode.TopLeft
                                near(r, t) -> AreaDragMode.TopRight
                                near(l, b) -> AreaDragMode.BottomLeft
                                near(r, b) -> AreaDragMode.BottomRight
                                toNorm(offset).let { it.x in current.left..current.right && it.y in current.top..current.bottom } ->
                                    AreaDragMode.Move
                                else -> AreaDragMode.New
                            }
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            if (mode == AreaDragMode.None || size.width <= 0 || size.height <= 0) {
                                return@detectDragGestures
                            }
                            val p = toNorm(change.position)
                            val a = startArea
                            area = when (mode) {
                                AreaDragMode.New -> MonitorArea.normalized(
                                    anchor.x, anchor.y, p.x, p.y, minSize,
                                )
                                AreaDragMode.Move -> {
                                    val halfW = a.width / 2f
                                    val halfH = a.height / 2f
                                    val cx = (a.left + halfW + (p.x - toNorm(startPoint).x))
                                        .coerceIn(halfW, 1f - halfW)
                                    val cy = (a.top + halfH + (p.y - toNorm(startPoint).y))
                                        .coerceIn(halfH, 1f - halfH)
                                    MonitorArea(cx - halfW, cy - halfH, cx + halfW, cy + halfH)
                                }
                                AreaDragMode.TopLeft -> MonitorArea.normalized(
                                    p.x, p.y, a.right, a.bottom, minSize,
                                )
                                AreaDragMode.TopRight -> MonitorArea.normalized(
                                    a.left, p.y, p.x, a.bottom, minSize,
                                )
                                AreaDragMode.BottomLeft -> MonitorArea.normalized(
                                    p.x, a.top, a.right, p.y, minSize,
                                )
                                AreaDragMode.BottomRight -> MonitorArea.normalized(
                                    a.left, a.top, p.x, p.y, minSize,
                                )
                                AreaDragMode.None -> a
                            }
                        },
                        onDragEnd = {
                            if (mode == AreaDragMode.New &&
                                (area.width < minSize || area.height < minSize)
                            ) {
                                area = startArea
                            }
                            mode = AreaDragMode.None
                        },
                        onDragCancel = {
                            area = startArea
                            mode = AreaDragMode.None
                        },
                    )
                },
        ) {
            val l = area.left * size.width
            val t = area.top * size.height
            val r = area.right * size.width
            val b = area.bottom * size.height
            val scrim = Color.Black.copy(alpha = 0.58f)

            if (l > 0f) drawRect(scrim, Offset.Zero, Size(l, size.height.toFloat()))
            if (r < size.width) drawRect(scrim, Offset(r, 0f), Size(size.width - r, size.height.toFloat()))
            if (t > 0f) drawRect(scrim, Offset(l, 0f), Size(r - l, t))
            if (b < size.height) drawRect(scrim, Offset(l, b), Size(r - l, size.height - b))

            drawRect(
                color = Color.White,
                topLeft = Offset(l, t),
                size = Size(r - l, b - t),
                style = Stroke(width = 2.dp.toPx()),
            )

            val radius = 7.dp.toPx()
            listOf(
                Offset(l, t),
                Offset(r, t),
                Offset(l, b),
                Offset(r, b),
            ).forEach { corner ->
                drawCircle(Color.White, radius, corner)
                drawCircle(accent, radius, corner, style = Stroke(width = 2.dp.toPx()))
            }
        }

        Text(
            text = I18n.t("拖动框选需要监测的区域"),
            color = Color.White,
            fontSize = 13.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
                .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onCancel) {
                Text(I18n.t("取消"), color = Color.White)
            }
            Row {
                TextButton(onClick = { area = MonitorArea.Full }) {
                    Text(I18n.t("全选"), color = Color.White)
                }
                TextButton(onClick = { onConfirm(MonitorArea.normalized(area.left, area.top, area.right, area.bottom)) }) {
                    Text(I18n.t("确定"), color = Color.White)
                }
            }
        }
    }
}