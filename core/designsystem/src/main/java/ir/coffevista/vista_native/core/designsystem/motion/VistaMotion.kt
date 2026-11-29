package ir.coffevista.vista_native.core.designsystem.motion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle

/**
 * Shared Vista motion constants matching Telegram/iOS tactile curves.
 */
object VistaMotion {
    val QuintEaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val ScreenPushDurationMs = 240
    const val TabCrossfadeDurationMs = 150

    val PressSpring = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 560f,
    )

    val MicroBounceSpring = spring<Float>(
        dampingRatio = 0.62f,
        stiffness = 480f,
    )
}

/**
 * Subtle Telegram-like spring press compression using GPU graphicsLayer scaling (zero layout invalidation).
 */
fun Modifier.vistaPressScale(
    pressedScale: Float = 0.965f,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
): Modifier = composed {
    val sourcePressed = interactionSource?.collectIsPressedAsState()?.value ?: false
    var pointerPressed by remember { mutableStateOf(false) }
    val pressed = enabled && (sourcePressed || pointerPressed)
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = VistaMotion.PressSpring,
        label = "vista-press-scale",
    )
    val pointerModifier = if (interactionSource == null && enabled) {
        Modifier.pointerInput(enabled) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pointerPressed = true
                try {
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                    } while (event.changes.any { it.pressed })
                } finally {
                    pointerPressed = false
                }
            }
        }
    } else {
        Modifier
    }
    pointerModifier.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Telegram-style rolling counter transition for followers, likes, and metrics.
 */
@Composable
fun VistaRollingCount(
    count: Long,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            if (targetState >= initialState) {
                (slideInVertically(tween(220, easing = VistaMotion.QuintEaseOut)) { it / 2 } +
                    fadeIn(tween(180))) togetherWith
                    (slideOutVertically(tween(180, easing = VistaMotion.QuintEaseOut)) { -it / 2 } +
                        fadeOut(tween(140)))
            } else {
                (slideInVertically(tween(220, easing = VistaMotion.QuintEaseOut)) { -it / 2 } +
                    fadeIn(tween(180))) togetherWith
                    (slideOutVertically(tween(180, easing = VistaMotion.QuintEaseOut)) { it / 2 } +
                        fadeOut(tween(140)))
            }
        },
        modifier = modifier,
        label = "vista-rolling-count",
    ) { target ->
        Text(
            text = target.toString(),
            style = style,
            color = color,
            maxLines = 1,
        )
    }
}
