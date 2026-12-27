package ir.coffevista.vista_native.features.stories.ui.player

import androidx.compose.ui.geometry.Rect
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.canvas.StageSize
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryHitTest
import ir.coffevista.vista_native.features.stories.ui.canvas.resolvedTransform

/**
 * Standard tap navigation mapping for the story viewer (matching Instagram & Telegram):
 * - Left 32% (`tapX < stageWidth * 0.32f`) = [StoryTapAction.Previous]
 * - Right 68% (`tapX >= stageWidth * 0.32f`) = [StoryTapAction.Next]
 */
enum class StoryTapAction {
    Next,
    Previous,
}

/**
 * Visual dismiss transition chosen from whether the active user's avatar ring is currently
 * visible inside the `StoryTray` viewport.
 */
enum class DismissTransitionMode {
    ReturnToAnchor,
    VerticalSlideFade,
}

internal object StoryPlayerGestures {
    const val PREVIOUS_ZONE_FRACTION = 0.32f
    const val DISMISS_DRAG_THRESHOLD_DP = 140f
    const val DISMISS_VELOCITY_THRESHOLD_DP_PER_SEC = 900f
    const val HOLD_PAUSE_THRESHOLD_MS = 200L

    fun resolveTapAction(tapX: Float, stageWidth: Float): StoryTapAction {
        if (stageWidth <= 0f) return StoryTapAction.Next
        return if (tapX < stageWidth * PREVIOUS_ZONE_FRACTION) {
            StoryTapAction.Previous
        } else {
            StoryTapAction.Next
        }
    }

    fun resolveRtlTapAction(tapX: Float, stageWidth: Float): StoryTapAction =
        resolveTapAction(tapX = tapX, stageWidth = stageWidth)

    fun shouldCommitDragDismiss(offsetYDp: Float, velocityYDpPerSec: Float): Boolean =
        offsetYDp > DISMISS_DRAG_THRESHOLD_DP || velocityYDpPerSec > DISMISS_VELOCITY_THRESHOLD_DP_PER_SEC

    fun resolveDismissMode(
        anchorRect: Rect?,
        viewportWidth: Float,
        viewportHeight: Float,
    ): DismissTransitionMode {
        if (anchorRect == null || anchorRect.isEmpty) return DismissTransitionMode.VerticalSlideFade
        val viewport = Rect(0f, 0f, viewportWidth.coerceAtLeast(1f), viewportHeight.coerceAtLeast(1f))
        return if (viewport.overlaps(anchorRect)) {
            DismissTransitionMode.ReturnToAnchor
        } else {
            DismissTransitionMode.VerticalSlideFade
        }
    }

    /**
     * Reverse-Z hit-testing over interactive live elements using the shared rotated inverse-transform
     * math from [StoryHitTest] so sticker taps always take priority over edge tap navigation.
     */
    fun hitTestInteractiveElement(
        elements: List<StoryElement>,
        tapX: Float,
        tapY: Float,
        stage: StageSize,
        halfExtentsProvider: (StoryElement) -> Pair<Float, Float> = { el ->
            when (el.type) {
                "poll", "question" -> 130f to 72f
                "countdown" -> 120f to 56f
                "drawing", "media_transform" -> 0f to 0f
                else -> 88f to 36f
            }
        },
    ): StoryElement? {
        for (i in elements.lastIndex downTo 0) {
            val el = elements[i]
            if (el.type == "drawing" || el.type == "media_transform") continue
            val (halfW, halfH) = halfExtentsProvider(el)
            if (halfW <= 0f || halfH <= 0f) continue
            val t = el.resolvedTransform()
            if (StoryHitTest.contains(t, stage, halfW, halfH, tapX, tapY, minTouchHalfPx = stage.minTouchHalfPx)) {
                return el
            }
        }
        return null
    }
}
