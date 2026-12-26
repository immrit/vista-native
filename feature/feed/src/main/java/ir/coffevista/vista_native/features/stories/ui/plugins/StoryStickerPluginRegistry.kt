package ir.coffevista.vista_native.features.stories.ui.plugins

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.canvas.LayerRenderMode
import ir.coffevista.vista_native.features.stories.ui.render.StoryWidgetActions
import ir.coffevista.vista_native.features.stories.ui.render.effectiveVariant

/**
 * Central registry mapping all 16 concrete story sticker types plus
 * [UnknownStickerFallbackPlugin] without duplicating dispatch logic.
 */
internal object StoryStickerPluginRegistry {
    const val TYPE_MEDIA_TRANSFORM = "media_transform"
    const val MAX_GIFS_PER_STORY = 2

    private val allPlugins: List<StoryStickerPlugin<*>> = listOf(
        TextStickerPlugin,
        DrawingStickerPlugin,
        PhotoStickerPlugin,
        EmojiStickerPlugin,
        PollStickerPlugin,
        QuestionStickerPlugin,
        CountdownStickerPlugin,
        LocationStickerPlugin,
        WeatherStickerPlugin,
        DateStickerPlugin,
        MentionStickerPlugin,
        HashtagStickerPlugin,
        LinkStickerPlugin,
        ReactionStickerPlugin,
        MusicStickerPlugin,
        GifStickerPlugin,
    )

    private val pluginsByType: Map<String, StoryStickerPlugin<*>> =
        allPlugins.associateBy { it.typeId }

    val registeredTypeIds: Set<String> get() = pluginsByType.keys

    fun isSkippedOverlayType(type: String): Boolean = type == TYPE_MEDIA_TRANSFORM

    fun isFullStageLayer(type: String): Boolean =
        pluginsByType[type]?.isFullStageLayer == true

    fun resolve(type: String): StoryStickerPlugin<*> =
        pluginsByType[type] ?: UnknownStickerFallbackPlugin

    fun renderModeOf(element: StoryElement): LayerRenderMode =
        if (isSkippedOverlayType(element.type)) {
            LayerRenderMode.ALWAYS_LIVE_INTERACTIVE
        } else {
            resolve(element.type).renderMode(element)
        }

    @Composable
    fun RenderElement(
        element: StoryElement,
        actions: StoryWidgetActions?,
        modifier: Modifier = Modifier,
    ) {
        if (isSkippedOverlayType(element.type)) return
        val plugin = resolve(element.type)
        val variant = effectiveVariant(element)
        RenderWithPlugin(
            plugin = plugin,
            element = element,
            variant = variant,
            actions = actions,
            modifier = modifier,
        )
    }

    @Composable
    private fun <P> RenderWithPlugin(
        plugin: StoryStickerPlugin<P>,
        element: StoryElement,
        variant: Int,
        actions: StoryWidgetActions?,
        modifier: Modifier,
    ) {
        val payload = plugin.decode(element) ?: return
        if (actions != null) {
            plugin.InteractiveContent(
                payload = payload,
                variant = variant,
                element = element,
                actions = actions,
                modifier = modifier,
            )
        } else {
            plugin.PreviewContent(
                payload = payload,
                variant = variant,
                modifier = modifier,
            )
        }
    }
}
