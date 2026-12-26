package ir.coffevista.vista_native.features.stories.ui.plugins

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.canvas.LayerRenderMode
import ir.coffevista.vista_native.features.stories.ui.render.PHOTO_VARIANT_CARD_STICKER
import ir.coffevista.vista_native.features.stories.ui.render.StoryDrawingCodec
import ir.coffevista.vista_native.features.stories.ui.render.StoryDrawingLayer
import ir.coffevista.vista_native.features.stories.ui.render.StoryEmojiStickerWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryPhotoCutoutWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryRichText
import ir.coffevista.vista_native.features.stories.ui.render.StoryStroke
import ir.coffevista.vista_native.features.stories.ui.render.StoryTextSpec
import ir.coffevista.vista_native.features.stories.ui.render.StoryWidgetActions
import ir.coffevista.vista_native.features.stories.ui.render.applyTo
import ir.coffevista.vista_native.features.stories.ui.render.containsInteractiveEntities
import ir.coffevista.vista_native.features.stories.ui.render.toTextSpec

internal object TextStickerPlugin : StoryStickerPlugin<StoryTextSpec> {
    override val typeId: String = "text"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        if (containsInteractiveEntities(element.content.orEmpty())) {
            LayerRenderMode.ALWAYS_LIVE_INTERACTIVE
        } else {
            LayerRenderMode.STATIC_BAKEABLE
        }

    override fun decode(element: StoryElement): StoryTextSpec = element.toTextSpec()

    override fun encode(payload: StoryTextSpec, base: StoryElement): StoryElement =
        payload.applyTo(base)

    @Composable
    override fun PreviewContent(payload: StoryTextSpec, variant: Int, modifier: Modifier) {
        StoryRichText(spec = payload, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: StoryTextSpec,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryRichText(
            spec = payload,
            modifier = modifier,
            onHashtagClick = actions.onHashtagClick,
            onMentionClick = actions.onMentionClick,
        )
    }
}

internal object DrawingStickerPlugin : StoryStickerPlugin<List<StoryStroke>> {
    override val typeId: String = "drawing"
    override val variantCount: Int = 1
    override val isFullStageLayer: Boolean = true

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.STATIC_BAKEABLE

    override fun decode(element: StoryElement): List<StoryStroke> =
        StoryDrawingCodec.decode(element.content)

    override fun encode(payload: List<StoryStroke>, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = StoryDrawingCodec.encode(payload))

    @Composable
    override fun PreviewContent(payload: List<StoryStroke>, variant: Int, modifier: Modifier) {
        val strokes = remember(payload) { payload }
        StoryDrawingLayer(strokes = strokes, modifier = modifier.fillMaxSize())
    }

    @Composable
    override fun InteractiveContent(
        payload: List<StoryStroke>,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        PreviewContent(payload = payload, variant = variant, modifier = modifier)
    }
}

internal object PhotoStickerPlugin : StoryStickerPlugin<String> {
    override val typeId: String = "photo"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        if (element.variant == PHOTO_VARIANT_CARD_STICKER) {
            LayerRenderMode.ALWAYS_LIVE_INTERACTIVE
        } else {
            LayerRenderMode.STATIC_BAKEABLE
        }

    override fun decode(element: StoryElement): String = element.content.orEmpty()

    override fun encode(payload: String, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = payload)

    @Composable
    override fun PreviewContent(payload: String, variant: Int, modifier: Modifier) {
        StoryPhotoCutoutWidget(imageUri = payload, variant = variant, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: String,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryPhotoCutoutWidget(imageUri = payload, variant = variant, modifier = modifier)
    }
}

internal object EmojiStickerPlugin : StoryStickerPlugin<String> {
    override val typeId: String = "emoji"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): String =
        element.content?.ifBlank { null } ?: "🔥"

    override fun encode(payload: String, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = payload)

    @Composable
    override fun PreviewContent(payload: String, variant: Int, modifier: Modifier) {
        StoryEmojiStickerWidget(emoji = payload, variant = variant, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: String,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryEmojiStickerWidget(emoji = payload, variant = variant, modifier = modifier)
    }
}
