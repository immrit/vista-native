package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun SwipeToReplyLayout(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    bubbleOnRight: Boolean = false,
    onReply: () -> Unit,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val threshold = with(density) { 72.dp.toPx() }
    val edgeGuardPx = with(density) { 28.dp.toPx() }
    val swipePolicy = remember(threshold, bubbleOnRight) {
        ReplySwipePolicy(
            thresholdPx = threshold,
            touchSlopPx = with(density) { 8.dp.toPx() },
            bubbleOnRight = bubbleOnRight,
        )
    }

    val rawOffset = remember { Animatable(0f) }
    var targetOffsetX by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var ignoreEdgeGesture by remember { mutableStateOf(false) }
    var triggeredHaptic by remember { mutableStateOf(false) }
    var iconPopped by remember { mutableStateOf(false) }

    // Non-linear rubber-band resistance past threshold in pure graphicsLayer phase.
    fun visualTranslationX(raw: Float): Float {
        if (raw <= 0f) return 0f
        val damped = if (raw <= threshold) {
            raw
        } else {
            threshold + (raw - threshold) * 0.32f
        }
        // Explicitly handle RTL: graphicsLayer.translationX does not auto-mirror in RTL.
        // Keep pulling inward toward the conversation center (leftward in both LTR and RTL here,
        // matching ReplySwipePolicy's leftward trigger and leaving right edge clear for RTL back).
        return -damped
    }

    val iconScalePop by animateFloatAsState(
        targetValue = if (iconPopped) 1f else 0.4f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "replyIconScalePop",
    )

    LaunchedEffect(triggeredHaptic) {
        if (triggeredHaptic) {
            iconPopped = true
        }
    }

    DisposableEffect(enabled) {
        if (!enabled) {
            isDragging = false
            ignoreEdgeGesture = false
            targetOffsetX = 0f
            triggeredHaptic = false
            iconPopped = false
            scope.launch { rawOffset.snapTo(0f) }
        }
        onDispose { }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (enabled) {
                    Modifier.pointerInput(enabled, threshold, bubbleOnRight, isRtl) {
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                // Respect Android 15–16 Predictive Back edge zones on both screen sides.
                                val nearLeftEdge = startOffset.x < edgeGuardPx
                                val nearRightEdge = size.width > 0 && startOffset.x > (size.width - edgeGuardPx)
                                ignoreEdgeGesture = nearLeftEdge || nearRightEdge
                                isDragging = false
                                triggeredHaptic = false
                                iconPopped = false
                            },
                            onDragEnd = {
                                val shouldReply = !ignoreEdgeGesture && isDragging && swipePolicy.shouldTrigger(targetOffsetX)
                                isDragging = false
                                ignoreEdgeGesture = false
                                targetOffsetX = 0f
                                triggeredHaptic = false
                                iconPopped = false
                                scope.launch {
                                    rawOffset.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                                if (shouldReply) onReply()
                            },
                            onDragCancel = {
                                isDragging = false
                                ignoreEdgeGesture = false
                                targetOffsetX = 0f
                                triggeredHaptic = false
                                iconPopped = false
                                scope.launch {
                                    rawOffset.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                if (ignoreEdgeGesture) return@detectHorizontalDragGestures
                                if (swipePolicy.shouldConsumeDrag(targetOffsetX, dragAmount)) {
                                    isDragging = true
                                    change.consume()
                                    val newOffset = swipePolicy.nextOffset(targetOffsetX, dragAmount)
                                    targetOffsetX = newOffset
                                    scope.launch { rawOffset.snapTo(newOffset) }
                                    val pastThreshold = swipePolicy.shouldTrigger(newOffset)
                                    if (pastThreshold && !triggeredHaptic) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        triggeredHaptic = true
                                    } else if (!pastThreshold && triggeredHaptic) {
                                        triggeredHaptic = false
                                        iconPopped = false
                                    }
                                }
                            },
                        )
                    }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Reply Icon Indicator Behind Bubble — pure graphicsLayer (zero layout/recompose per frame)
        Box(
            modifier = Modifier
                .align(AbsoluteAlignment.CenterRight)
                .padding(horizontal = 16.dp)
                .size(36.dp)
                .graphicsLayer {
                    val progress = (rawOffset.value / threshold).coerceIn(0f, 1f)
                    val baseScale = if (triggeredHaptic) {
                        // Bounce pop 0.4f -> 1.15f -> 1.0f driven by low-bouncy spring
                        (iconScalePop * 1.15f).coerceAtMost(1.15f)
                    } else {
                        0.4f + progress * 0.6f
                    }
                    alpha = (progress * 1.4f).coerceIn(0f, 1f)
                    scaleX = baseScale
                    scaleY = baseScale
                    rotationZ = if (isRtl) (1f - progress) * 45f else (1f - progress) * -45f
                    translationX = -((1f - progress) * 12.dp.toPx()) * (if (isRtl) -1f else 1f)
                }
                .clip(CircleShape)
                .background(VistaBrandColors.ViuBlueDeep),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Reply,
                contentDescription = "پاسخ",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }

        // Swipable Message Bubble Container — pure graphicsLayer translationX (zero layout pass!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = visualTranslationX(rawOffset.value)
                    // Subtle micro-tilt guard for clean linear feel
                    val norm = (abs(rawOffset.value) / threshold).coerceIn(0f, 1f)
                    alpha = 1f - (norm * 0.02f)
                },
        ) {
            content()
        }
    }
}
