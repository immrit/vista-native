package ir.coffevista.vista_native.features.stories.ui.render

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.domain.StoryLocation
import ir.coffevista.vista_native.features.stories.ui.canvas.StageSize
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryTransform
import ir.coffevista.vista_native.features.stories.ui.canvas.resolvedTransform
import ir.coffevista.vista_native.features.stories.ui.plugins.StoryStickerPluginRegistry

internal data class StoryWidgetActions(
    val isAuthor: Boolean = false,
    val onPollVote: (elementId: String, optionIndex: Int) -> Unit = { _, _ -> },
    val onQuestionClick: (element: StoryElement) -> Unit = {},
    val onViewQuestionAnswers: (elementId: String) -> Unit = {},
    val onLinkClick: (url: String) -> Unit = {},
    val onMentionClick: (userId: String) -> Unit = {},
    val onHashtagClick: (tag: String) -> Unit = {},
    val onLocationClick: (location: StoryLocation) -> Unit = {},
    val onReactionClick: (element: StoryElement) -> Unit = {},
)

internal class ElementVisualState(
    val transform: () -> StoryTransform,
    val extraScale: () -> Float = { 1f },
    val alpha: () -> Float = { 1f },
)

private const val MaxElementWidthFraction = 0.9f

internal fun Modifier.storyPlacement(stage: StageSize, visual: ElementVisualState): Modifier =
    this
        .layout { measurable, _ ->
            val placeable = measurable.measure(
                Constraints(
                    maxWidth = (stage.width * MaxElementWidthFraction).toInt().coerceAtLeast(1),
                    maxHeight = stage.height.toInt().coerceAtLeast(1),
                ),
            )
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        }
        .graphicsLayer {
            val t = visual.transform()
            val s = t.scale * visual.extraScale()
            translationX = t.cx * stage.width - size.width / 2f
            translationY = t.cy * stage.height - size.height / 2f
            scaleX = s
            scaleY = s
            rotationZ = t.rotation
            alpha = visual.alpha()
        }

@Composable
internal fun BoxScope.StoryElementLayers(
    elements: List<StoryElement>,
    stage: StageSize,
    actions: StoryWidgetActions? = null,
    selectedElementId: String? = null,
    visualFor: (StoryElement) -> ElementVisualState = { element ->
        val resolved = element.resolvedTransform()
        ElementVisualState(transform = { resolved })
    },
    onSizeChanged: (id: String, size: IntSize) -> Unit = { _, _ -> },
) {
    elements.filter { StoryStickerPluginRegistry.isFullStageLayer(it.type) }.forEach { layerElement ->
        key(layerElement.id) {
            StoryStickerPluginRegistry.RenderElement(
                element = layerElement,
                actions = actions,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
    elements.forEach { element ->
        if (StoryStickerPluginRegistry.isFullStageLayer(element.type) ||
            StoryStickerPluginRegistry.isSkippedOverlayType(element.type)
        ) {
            return@forEach
        }
        key(element.id) {
            val visual = visualFor(element)
            val isSelected = selectedElementId == element.id && actions == null
            Box(
                modifier = Modifier
                    .onSizeChanged { onSizeChanged(element.id, it) }
                    .storyPlacement(stage, visual)
                    .then(
                        if (isSelected) {
                            Modifier
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .padding(2.dp)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    StoryElementContent(element = element, actions = actions)
                }
            }
        }
    }
}

@Composable
internal fun StoryElementContent(
    element: StoryElement,
    actions: StoryWidgetActions?,
) {
    StoryStickerPluginRegistry.RenderElement(
        element = element,
        actions = actions,
    )
}

internal fun effectiveVariant(element: StoryElement): Int {
    if (element.schema >= 2) return element.variant
    return when (element.type) {
        "link", "weather", "poll", "question" -> 0
        "hashtag" -> 2
        else -> 1
    }
}
