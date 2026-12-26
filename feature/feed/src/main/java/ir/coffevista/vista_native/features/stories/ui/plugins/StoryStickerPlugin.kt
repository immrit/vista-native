package ir.coffevista.vista_native.features.stories.ui.plugins

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.canvas.LayerRenderMode
import ir.coffevista.vista_native.features.stories.ui.render.StoryWidgetActions

/**
 * Lightweight plugin contract wrapping the flat [StoryElement] wire format (`schema = 2`).
 *
 * Adding a new sticker type requires registering one implementation in
 * [StoryStickerPluginRegistry] without changing core editor or viewer loops.
 */
internal interface StoryStickerPlugin<P> {
    val typeId: String
    val variantCount: Int
    val isFullStageLayer: Boolean get() = false

    fun renderMode(element: StoryElement): LayerRenderMode
    fun decode(element: StoryElement): P?
    fun encode(payload: P, base: StoryElement): StoryElement

    @Composable
    fun PreviewContent(payload: P, variant: Int, modifier: Modifier)

    @Composable
    fun InteractiveContent(
        payload: P,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    )
}

/**
 * Safe no-op fallback for unrecognized future or legacy [StoryElement.type] values.
 * Preserves the raw payload without crashing the renderer or export pipeline.
 */
internal object UnknownStickerFallbackPlugin : StoryStickerPlugin<StoryElement> {
    override val typeId: String = "unknown"
    override val variantCount: Int = 1

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): StoryElement = element

    override fun encode(payload: StoryElement, base: StoryElement): StoryElement = payload

    @Composable
    override fun PreviewContent(payload: StoryElement, variant: Int, modifier: Modifier) = Unit

    @Composable
    override fun InteractiveContent(
        payload: StoryElement,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) = Unit
}
