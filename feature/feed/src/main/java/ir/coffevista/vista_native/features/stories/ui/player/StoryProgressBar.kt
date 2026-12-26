package ir.coffevista.vista_native.features.stories.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Isolated draw-phase story progress bar.
 * Reads [progressProvider] strictly inside [Canvas] DrawScope so 30ms progress ticks never
 * trigger layout passes or recompose the surrounding StoryPlayerScreen, video player, or stickers.
 */
@Composable
fun StoryProgressBar(
    totalCount: Int,
    currentIndex: Int,
    progressProvider: () -> Float,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
) {
    if (totalCount <= 0) return

    val trackColor = Color.White.copy(alpha = 0.32f)
    val completedColor = Color.White.copy(alpha = 0.92f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp),
    ) {
        val gapPx = 4.dp.toPx()
        val totalGapPx = gapPx * (totalCount - 1)
        val segmentWidth = ((size.width - totalGapPx) / totalCount).coerceAtLeast(1f)
        val cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        val barHeight = size.height
        val activeProgress = progressProvider().coerceIn(0f, 1f)

        for (i in 0 until totalCount) {
            val left = i * (segmentWidth + gapPx)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(segmentWidth, barHeight),
                cornerRadius = cornerRadius,
            )
            val fillFraction = when {
                i < currentIndex -> 1f
                i == currentIndex -> activeProgress
                else -> 0f
            }
            if (fillFraction > 0f) {
                drawRoundRect(
                    color = if (i == currentIndex) activeColor else completedColor,
                    topLeft = Offset(left, 0f),
                    size = Size(segmentWidth * fillFraction, barHeight),
                    cornerRadius = cornerRadius,
                )
            }
        }
    }
}

@Composable
fun StoryProgressBar(
    totalCount: Int,
    currentIndex: Int,
    currentProgress: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = Color.White,
) = StoryProgressBar(
    totalCount = totalCount,
    currentIndex = currentIndex,
    progressProvider = { currentProgress },
    modifier = modifier,
    activeColor = activeColor,
)
