package ir.coffevista.vista_native.features.stories.ui.editor

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.canvas.PRIMARY_MEDIA_GESTURE_ID
import ir.coffevista.vista_native.features.stories.ui.canvas.SnapGuides
import ir.coffevista.vista_native.features.stories.ui.canvas.SnapState
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryGestureCallbacks
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryHaptics
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryHitTest
import ir.coffevista.vista_native.features.stories.ui.canvas.StorySnapEngine
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryStage
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryTransform
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryTransformMath
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryTrashZone
import ir.coffevista.vista_native.features.stories.ui.canvas.detectStoryGestures
import ir.coffevista.vista_native.features.stories.ui.canvas.resolvedTransform
import ir.coffevista.vista_native.features.stories.ui.render.ElementVisualState
import ir.coffevista.vista_native.features.stories.ui.render.PHOTO_VARIANT_CARD_STICKER
import ir.coffevista.vista_native.features.stories.ui.render.StoryDominantColors
import ir.coffevista.vista_native.features.stories.ui.render.StoryElementLayers

/**
 * Owns transient GPU-phase transforms for the story editor canvas and provides a synchronous
 * [flushTransientTransform] barrier called strictly BEFORE Undo, Redo, Delete, Publish, and
 * Save-to-Gallery so no in-flight gesture transform is ever dropped or stale.
 */
internal class EditorCanvasController(
    val transientTransforms: SnapshotStateMap<String, StoryTransform> = mutableStateMapOf(),
    val rawTransientTransforms: MutableMap<String, StoryTransform> = mutableMapOf(),
) {
    /**
     * Synchronously flushes every pending transient transform to committed ViewModel state
     * and clears [transientTransforms] and [rawTransientTransforms]. Safe to invoke when empty.
     */
    fun flushTransientTransform(
        onCommitMediaTransform: (StoryTransform) -> Unit,
        onCommitElementTransform: (String, StoryTransform) -> Unit,
    ): Int {
        if (transientTransforms.isEmpty()) {
            rawTransientTransforms.clear()
            return 0
        }
        val snapshot = transientTransforms.toMap()
        transientTransforms.clear()
        rawTransientTransforms.clear()
        snapshot.forEach { (id, transform) ->
            if (id == PRIMARY_MEDIA_GESTURE_ID) {
                onCommitMediaTransform(transform.copy(scale = transform.scale.coerceIn(0.35f, 4.0f)))
            } else {
                onCommitElementTransform(id, transform)
            }
        }
        return snapshot.size
    }
}

/**
 * Layered 9:16 editor stage hosting:
 * - Layer 0: Dominant dual-color gradient
 * - Layer 1: Transformable photo/video media
 * - Layers 2–3: Freehand drawing & Z-ordered stickers reading `transientTransforms` in `graphicsLayer`
 * - Layer 4: Snap guides & magnetic trash drop target
 */
@androidx.annotation.OptIn(UnstableApi::class)
@Composable
internal fun BoxScope.EditorCanvasHost(
    mediaUri: Uri?,
    isVideo: Boolean,
    exoPlayer: ExoPlayer?,
    mediaTransform: StoryTransform,
    elements: List<StoryElement>,
    dominantColors: StoryDominantColors,
    canvasController: EditorCanvasController,
    elementSizes: SnapshotStateMap<String, IntSize>,
    selectedElementId: String?,
    activeDraggingId: String?,
    snapState: SnapState,
    snapGuides: SnapGuides,
    isHoveredTrash: Boolean,
    trashProximity: Float,
    trashHoverProgressState: State<Float>,
    haptics: StoryHaptics,
    onSelectedElementChange: (String?) -> Unit,
    onActiveDraggingChange: (String?) -> Unit,
    onSnapChange: (SnapState, SnapGuides) -> Unit,
    onTrashStateChange: (Boolean, Float) -> Unit,
    onBringToFront: (String) -> Unit,
    onCommitMediaTransform: (StoryTransform) -> Unit,
    onCommitElementTransform: (String, StoryTransform) -> Unit,
    onRemoveElement: (String) -> Unit,
    onEditTextElement: (StoryElement) -> Unit,
    onCycleWidgetVariant: (String) -> Unit,
    onResetMediaTransform: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val transientTransforms = canvasController.transientTransforms
    val rawTransientTransforms = canvasController.rawTransientTransforms

    StoryStage(
        modifier = modifier.fillMaxSize(),
        cornerRadius = 18.dp,
    ) { stage ->
        // LAYER 0: Dynamic Dual-Color Dominant Background Gradient
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(dominantColors.topColor, dominantColors.bottomColor),
                    ),
                ),
        )

        // LAYER 1: Transformable Primary Media Layer (graphicsLayer phase)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val activeMediaTransform = transientTransforms[PRIMARY_MEDIA_GESTURE_ID] ?: mediaTransform
                    translationX = (activeMediaTransform.cx - 0.5f) * stage.width
                    translationY = (activeMediaTransform.cy - 0.5f) * stage.height
                    scaleX = activeMediaTransform.scale
                    scaleY = activeMediaTransform.scale
                    rotationZ = activeMediaTransform.rotation
                },
        ) {
            if (isVideo && exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (mediaUri != null) {
                AsyncImage(
                    model = mediaUri,
                    contentDescription = "پیش‌نمایش استوری",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        val snapEngine = remember(stage) { StorySnapEngine(stage) }
        val trashZone = remember(stage) { StoryTrashZone(stage) }

        // LAYERS 2 & 3: Freehand Drawing Layer + Z-Ordered Interactive Entities
        StoryElementLayers(
            elements = elements,
            stage = stage,
            selectedElementId = if (activeDraggingId == null) selectedElementId else null,
            visualFor = { el ->
                val fallback = el.resolvedTransform()
                ElementVisualState(
                    transform = {
                        val baseTransform = transientTransforms[el.id] ?: fallback
                        val isBeingDragged = el.id == activeDraggingId
                        val pullProgress = trashHoverProgressState.value
                        if (isBeingDragged && pullProgress > 0.001f) {
                            trashZone.applyMagneticPull(baseTransform, pullProgress)
                        } else {
                            baseTransform
                        }
                    },
                    extraScale = {
                        if (el.id == activeDraggingId) {
                            StoryTrashZone.interpolateScaleMultiplier(trashHoverProgressState.value)
                        } else 1f
                    },
                    alpha = {
                        if (el.id == activeDraggingId) {
                            StoryTrashZone.interpolateAlpha(trashHoverProgressState.value)
                        } else 1f
                    },
                )
            },
            onSizeChanged = { id, size ->
                elementSizes[id] = size
            },
        )

        // LAYER 4A: Magnetic Alignment Guidelines Overlay
        StorySnapGuidesOverlay(guides = snapGuides)

        val latestElements by rememberUpdatedState(elements)
        val latestMediaTransform by rememberUpdatedState(mediaTransform)
        val latestSelectedId by rememberUpdatedState(selectedElementId)
        val latestDraggingId by rememberUpdatedState(activeDraggingId)
        val latestSnapState by rememberUpdatedState(snapState)
        val latestIsHoveredTrash by rememberUpdatedState(isHoveredTrash)

        val gestureCallbacks = remember(stage) {
            object : StoryGestureCallbacks {
                override val selectedId: String? get() = latestSelectedId

                override fun hitTest(x: Float, y: Float): String? {
                    val nonDrawing = latestElements.filterNot { it.type == "drawing" }.reversed()
                    for (el in nonDrawing) {
                        val t = transientTransforms[el.id] ?: el.resolvedTransform()
                        val size = elementSizes[el.id]
                        val halfW = (size?.width?.toFloat() ?: 140f) / 2f
                        val halfH = (size?.height?.toFloat() ?: 68f) / 2f
                        if (StoryHitTest.contains(t, stage, halfW, halfH, x, y, minTouchHalfPx = stage.minTouchHalfPx)) {
                            return el.id
                        }
                    }
                    return null
                }

                override fun onGestureStart(id: String) {
                    onActiveDraggingChange(id)
                    if (id == PRIMARY_MEDIA_GESTURE_ID) {
                        rawTransientTransforms[id] = latestMediaTransform
                        transientTransforms[id] = latestMediaTransform
                    } else {
                        onSelectedElementChange(id)
                        val el = latestElements.firstOrNull { it.id == id }
                        if (el != null) {
                            val initial = el.resolvedTransform()
                            rawTransientTransforms[id] = initial
                            transientTransforms[id] = initial
                        }
                        onBringToFront(id)
                    }
                    onSnapChange(SnapState.None, SnapGuides.None)
                }

                override fun onGestureUpdate(
                    prevCx: Float,
                    prevCy: Float,
                    cx: Float,
                    cy: Float,
                    zoom: Float,
                    rotationDeg: Float,
                    pointerX: Float,
                    pointerY: Float,
                ) {
                    val id = latestDraggingId ?: return
                    // Accumulate deltas strictly on the UNSNAPPED raw transform so magnetic snap
                    // never feeds back into the next frame and glues widgets to center/margins.
                    val currentRaw = rawTransientTransforms[id] ?: transientTransforms[id] ?: return

                    val updatedRaw = StoryTransformMath.applyGesture(
                        t = currentRaw,
                        stage = stage,
                        prevCentroidX = prevCx,
                        prevCentroidY = prevCy,
                        centroidX = cx,
                        centroidY = cy,
                        zoom = zoom,
                        rotationDeg = rotationDeg,
                    )
                    rawTransientTransforms[id] = updatedRaw

                    if (id == PRIMARY_MEDIA_GESTURE_ID) {
                        val snapRes = snapEngine.snap(
                            raw = updatedRaw,
                            halfW = stage.width * 0.5f,
                            halfH = stage.height * 0.5f,
                            previous = latestSnapState,
                            snapPosition = true,
                            snapRotation = true,
                        )
                        if (snapRes.state.newlyEngagedComparedTo(latestSnapState)) {
                            haptics.snap()
                        }
                        onSnapChange(snapRes.state, snapRes.guides)
                        transientTransforms[id] = snapRes.transform
                        onTrashStateChange(false, 0f)
                        return
                    }

                    val size = elementSizes[id]
                    val halfW = (size?.width?.toFloat() ?: 140f) / 2f
                    val halfH = (size?.height?.toFloat() ?: 68f) / 2f
                    val snapRes = snapEngine.snap(
                        raw = updatedRaw,
                        halfW = halfW,
                        halfH = halfH,
                        previous = latestSnapState,
                    )

                    if (snapRes.state.newlyEngagedComparedTo(latestSnapState)) {
                        haptics.snap()
                    }
                    onSnapChange(snapRes.state, snapRes.guides)
                    transientTransforms[id] = snapRes.transform

                    val wasHovered = latestIsHoveredTrash
                    val nowHovered = trashZone.isHovered(pointerX, pointerY)
                    val nextProximity = trashZone.proximity(pointerX, pointerY)
                    if (nowHovered != wasHovered) {
                        haptics.trashHover()
                    }
                    onTrashStateChange(nowHovered, nextProximity)
                }

                override fun onGestureEnd(id: String, cancelled: Boolean) {
                    val finalTransform = transientTransforms[id]
                    transientTransforms.remove(id)
                    rawTransientTransforms.remove(id)
                    onSnapChange(SnapState.None, SnapGuides.None)

                    if (id == PRIMARY_MEDIA_GESTURE_ID) {
                        if (finalTransform != null && !cancelled) {
                            onCommitMediaTransform(
                                finalTransform.copy(scale = finalTransform.scale.coerceIn(0.35f, 4.0f)),
                            )
                        }
                        onActiveDraggingChange(null)
                        onTrashStateChange(false, 0f)
                        return
                    }

                    if (latestIsHoveredTrash && !cancelled) {
                        haptics.deleted()
                        onRemoveElement(id)
                        if (latestSelectedId == id) onSelectedElementChange(null)
                    } else if (finalTransform != null && !cancelled) {
                        val size = elementSizes[id]
                        val halfW = (size?.width?.toFloat() ?: 140f) / 2f
                        val halfH = (size?.height?.toFloat() ?: 68f) / 2f
                        val resting = StoryTransformMath.restingTransform(
                            t = finalTransform,
                            halfExtentsUnrotatedPx = halfW to halfH,
                            stage = stage,
                        )
                        onCommitElementTransform(id, resting)
                    }

                    onActiveDraggingChange(null)
                    onTrashStateChange(false, 0f)
                }

                override fun onTap(x: Float, y: Float, hitId: String?) {
                    if (hitId != null) {
                        onSelectedElementChange(hitId)
                        onBringToFront(hitId)
                        val el = latestElements.firstOrNull { it.id == hitId }
                        if (el != null) {
                            if (el.type == "text") {
                                onEditTextElement(el)
                            } else if (el.variant != PHOTO_VARIANT_CARD_STICKER) {
                                onCycleWidgetVariant(el.id)
                                haptics.boundary()
                            } else {
                                haptics.boundary()
                            }
                        }
                    } else {
                        onSelectedElementChange(null)
                    }
                }

                override fun onDoubleTap(x: Float, y: Float, hitId: String?) {
                    if (hitId != null) {
                        val el = latestElements.firstOrNull { it.id == hitId }
                        if (el != null && el.type == "text") {
                            onEditTextElement(el)
                        }
                    } else {
                        onResetMediaTransform()
                        haptics.snap()
                    }
                }
            }
        }

        val latestGestureCallbacks by rememberUpdatedState(gestureCallbacks)

        // Key ONLY on `stage` so z-index reordering on drag-start NEVER cancels active touch streams
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(stage) {
                    detectStoryGestures { latestGestureCallbacks }
                },
        )

        if (activeDraggingId == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f)),
                        ),
                    ),
            )
        }
    }

    // LAYER 4B: Interactive Trash Target with Lid Animation & Magnetic Proximity
    StoryTrashDropZone(
        isVisible = activeDraggingId != null && activeDraggingId != PRIMARY_MEDIA_GESTURE_ID,
        isHovered = isHoveredTrash,
        proximity = trashProximity,
    )
}
