package ir.coffevista.vista_native.features.stories.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Vertical tapered wedge slider shared by the story text font-size and brush
 * stroke-width studios. Expands smoothly while dragging for tactile control.
 */
@Composable
internal fun StoryWedgeSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onDragStateChanged: (Boolean) -> Unit = {},
) {
    var isDragging by remember { mutableStateOf(false) }
    val sliderWidth by animateDpAsState(
        targetValue = if (isDragging) 30.dp else 16.dp,
        label = "story_wedge_slider_width",
    )
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)

    Box(
        modifier = modifier
            .width(sliderWidth)
            .height(210.dp)
            .pointerInput(valueRange) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        onDragStateChanged(true)
                        val norm = 1f - (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + norm * span)
                    },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val norm = 1f - (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(valueRange.start + norm * span)
                    },
                    onDragEnd = {
                        isDragging = false
                        onDragStateChanged(false)
                    },
                    onDragCancel = {
                        isDragging = false
                        onDragStateChanged(false)
                    },
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val topHalfW = w * 0.44f
            val botHalfW = w * 0.12f
            val cx = w * 0.5f
            val wedgePath = Path().apply {
                moveTo(cx - topHalfW, 0f)
                lineTo(cx + topHalfW, 0f)
                lineTo(cx + botHalfW, h)
                lineTo(cx - botHalfW, h)
                close()
            }
            drawPath(wedgePath, color = Color.White.copy(alpha = 0.26f))

            val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
            val thumbY = h * (1f - fraction)
            drawLine(
                color = Color.White,
                start = Offset(cx, h),
                end = Offset(cx, thumbY),
                strokeWidth = 3.dp.toPx(),
            )
            drawCircle(
                color = Color.White,
                radius = if (isDragging) 9.5.dp.toPx() else 7.dp.toPx(),
                center = Offset(cx, thumbY),
            )
        }
    }
}
