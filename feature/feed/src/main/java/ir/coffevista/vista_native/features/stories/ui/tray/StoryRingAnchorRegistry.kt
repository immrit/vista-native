package ir.coffevista.vista_native.features.stories.ui.tray

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

/**
 * Shared registry mapping visible story tray avatar ring `userId`s to their latest window bounds.
 *
 * Allows the root translucent `StoryPlayerScreen` overlay to animate drag-to-dismiss cleanly
 * back to the active user's avatar ring — and tells `StoryTray` which user is currently open
 * so it can proactively scroll its `LazyRow` without triggering deferred viewed reordering.
 */
@Stable
class StoryRingAnchorRegistry {
    private val _anchors = mutableStateMapOf<String, Rect>()
    val anchors: Map<String, Rect> get() = _anchors

    var activePlayerUserId: String? by mutableStateOf(null)

    fun register(userId: String, boundsInWindow: Rect) {
        if (userId.isBlank() || boundsInWindow.isEmpty) return
        _anchors[userId] = boundsInWindow
    }

    fun unregister(userId: String) {
        if (userId.isBlank()) return
        _anchors.remove(userId)
    }

    fun resolveAnchor(userId: String, viewportBounds: Rect? = null): Rect? {
        val rect = _anchors[userId] ?: return null
        if (rect.isEmpty || rect.width <= 0f || rect.height <= 0f) return null
        if (viewportBounds != null && !viewportBounds.overlaps(rect)) return null
        return rect
    }
}

val LocalStoryRingAnchorRegistry = staticCompositionLocalOf<StoryRingAnchorRegistry?> { null }
