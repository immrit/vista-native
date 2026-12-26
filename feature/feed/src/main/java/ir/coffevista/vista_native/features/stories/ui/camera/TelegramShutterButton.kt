package ir.coffevista.vista_native.features.stories.ui.camera

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Telegram-style single-gesture story shutter:
 * - Tap (`< 200ms`): captures a photo.
 * - Hold (`>= 200ms`): starts video recording with animated red progress ring.
 * - Vertical drag while recording: continuous zoom (`0f..1f`).
 * - Horizontal slide (`>= 64.dp`, RTL-aware) while recording: locks hands-free mode.
 */
@Composable
internal fun TelegramShutterButton(
    isRecording: Boolean,
    isLocked: Boolean,
    recordingProgress: Float,
    enabled: Boolean,
    onTapPhoto: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onLockRecording: () -> Unit,
    onZoomFractionChange: (Float) -> Unit,
    onLockHaptic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()

    val latestIsRecording by rememberUpdatedState(isRecording)
    val latestIsLocked by rememberUpdatedState(isLocked)
    val latestOnTapPhoto by rememberUpdatedState(onTapPhoto)
    val latestOnStart by rememberUpdatedState(onStartRecording)
    val latestOnStop by rememberUpdatedState(onStopRecording)
    val latestOnLock by rememberUpdatedState(onLockRecording)
    val latestOnZoom by rememberUpdatedState(onZoomFractionChange)
    val latestOnLockHaptic by rememberUpdatedState(onLockHaptic)

    var isPressed by remember { mutableStateOf(false) }
    var slideOffsetX by remember { mutableFloatStateOf(0f) }

    val lockThresholdPx = with(density) { 64.dp.toPx() }
    val zoomDragRangePx = with(density) { 240.dp.toPx() }

    val outerScale by animateFloatAsState(
        targetValue = when {
            isRecording -> 1.24f
            isPressed -> 0.94f
            else -> 1f
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shutter_outer_scale",
    )
    val innerFraction by animateFloatAsState(
        targetValue = if (isRecording) 0.42f else 0.78f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "shutter_inner_fraction",
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        if (isRecording && !isLocked) {
            val lockProgress = (abs(slideOffsetX) / lockThresholdPx).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .graphicsLayer {
                        val s = 0.88f + lockProgress * 0.24f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(
                        if (lockProgress >= 1f) VistaBrandColors.Coral
                        else Color(0xCC11131A),
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (lockProgress >= 0.85f) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = "قفل ضبط",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .size(86.dp)
                .offset { IntOffset(x = slideOffsetX.roundToInt(), y = 0) }
                .graphicsLayer {
                    scaleX = outerScale
                    scaleY = outerScale
                }
                .then(
                    if (isLocked && isRecording) {
                        Modifier.clickable { latestOnStop() }
                    } else {
                        Modifier.pointerInput(enabled, layoutDirection) {
                            if (!enabled) return@pointerInput
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val downTime = System.currentTimeMillis()
                                isPressed = true
                                var startedRecording = false
                                var lockedInGesture = false

                                val holdJob = scope.launch {
                                    delay(HOLD_THRESHOLD_MS)
                                    if (isPressed && !latestIsRecording) {
                                        startedRecording = true
                                        latestOnStart()
                                    }
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!change.pressed) break
                                        change.consume()

                                        if (startedRecording || latestIsRecording) {
                                            val dy = downPos.y - change.position.y
                                            if (dy > 0f) {
                                                latestOnZoom((dy / zoomDragRangePx).coerceIn(0f, 1f))
                                            }

                                            val rawDx = change.position.x - downPos.x
                                            val signedSlide = if (layoutDirection == LayoutDirection.Rtl) -rawDx else rawDx
                                            val clampedSlide = signedSlide.coerceIn(0f, lockThresholdPx * 1.1f)
                                            slideOffsetX = if (layoutDirection == LayoutDirection.Rtl) -clampedSlide else clampedSlide

                                            if (!lockedInGesture && abs(slideOffsetX) >= lockThresholdPx) {
                                                lockedInGesture = true
                                                latestOnLockHaptic()
                                                latestOnLock()
                                                break
                                            }
                                        }
                                    }
                                } finally {
                                    holdJob.cancel()
                                    isPressed = false
                                    slideOffsetX = 0f
                                    val elapsed = System.currentTimeMillis() - downTime
                                    when {
                                        lockedInGesture -> Unit
                                        startedRecording -> latestOnStop()
                                        elapsed < HOLD_THRESHOLD_MS -> latestOnTapPhoto()
                                        latestIsRecording && !latestIsLocked -> latestOnStop()
                                    }
                                }
                            }
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeW = 4.dp.toPx()
                val ringRadius = (size.minDimension - strokeW) * 0.5f
                val center = Offset(size.width * 0.5f, size.height * 0.5f)

                drawCircle(
                    color = Color.White.copy(alpha = if (isRecording) 0.35f else 0.96f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = strokeW),
                )

                if (isRecording) {
                    drawArc(
                        color = VistaBrandColors.Coral,
                        startAngle = -90f,
                        sweepAngle = 360f * recordingProgress.coerceIn(0f, 1f),
                        useCenter = false,
                        topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                        size = Size(ringRadius * 2f, ringRadius * 2f),
                        style = Stroke(width = strokeW + 1.dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                val innerSize = size.minDimension * innerFraction
                val cornerRadius = if (isRecording) {
                    CornerRadius(innerSize * 0.24f, innerSize * 0.24f)
                } else {
                    CornerRadius(innerSize * 0.5f, innerSize * 0.5f)
                }
                drawRoundRect(
                    color = if (isRecording) VistaBrandColors.Coral else Color.White,
                    topLeft = Offset(center.x - innerSize * 0.5f, center.y - innerSize * 0.5f),
                    size = Size(innerSize, innerSize),
                    cornerRadius = cornerRadius,
                )
            }
        }
    }
}

private const val HOLD_THRESHOLD_MS = 200L
