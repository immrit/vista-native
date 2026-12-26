package ir.coffevista.vista_native.features.stories.ui.plugins

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.domain.StoryLink
import ir.coffevista.vista_native.features.stories.domain.StoryLocation
import ir.coffevista.vista_native.features.stories.domain.StoryMention
import ir.coffevista.vista_native.features.stories.domain.StoryMusic
import ir.coffevista.vista_native.features.stories.domain.StoryPoll
import ir.coffevista.vista_native.features.stories.ui.canvas.LayerRenderMode
import ir.coffevista.vista_native.features.stories.ui.render.DateIcon
import ir.coffevista.vista_native.features.stories.ui.render.LinkIcon
import ir.coffevista.vista_native.features.stories.ui.render.LocationIcon
import ir.coffevista.vista_native.features.stories.ui.render.StoryCountdownWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryGifWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryMusicStickerWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryPillWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryPollWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryQuestionWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryReactionWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryWidgetActions
import ir.coffevista.vista_native.features.stories.ui.render.WeatherIcon
import java.net.URI

internal object PollStickerPlugin : StoryStickerPlugin<StoryPoll> {
    override val typeId: String = "poll"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): StoryPoll? = element.poll

    override fun encode(payload: StoryPoll, base: StoryElement): StoryElement =
        base.copy(type = typeId, poll = payload)

    @Composable
    override fun PreviewContent(payload: StoryPoll, variant: Int, modifier: Modifier) {
        StoryPollWidget(poll = payload, variant = variant, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: StoryPoll,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryPollWidget(
            poll = payload,
            variant = variant,
            modifier = modifier,
            isAuthor = actions.isAuthor,
            onVote = { index -> actions.onPollVote(element.id, index) },
        )
    }
}

internal object QuestionStickerPlugin : StoryStickerPlugin<String> {
    override val typeId: String = "question"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): String =
        element.content?.ifBlank { null } ?: "از من بپرسید"

    override fun encode(payload: String, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = payload)

    @Composable
    override fun PreviewContent(payload: String, variant: Int, modifier: Modifier) {
        StoryQuestionWidget(prompt = payload, variant = variant, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: String,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryQuestionWidget(
            prompt = payload,
            variant = variant,
            modifier = modifier,
            isAuthor = actions.isAuthor,
            onAnswerClick = { actions.onQuestionClick(element) },
            onViewAnswers = { actions.onViewQuestionAnswers(element.id) },
        )
    }
}

internal data class CountdownPayload(val title: String, val targetMs: Long)

internal object CountdownStickerPlugin : StoryStickerPlugin<CountdownPayload> {
    override val typeId: String = "countdown"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): CountdownPayload {
        val parts = element.content.orEmpty().split("|")
        return CountdownPayload(
            title = parts.getOrNull(0)?.ifBlank { null } ?: "شمارش معکوس",
            targetMs = parts.getOrNull(1)?.toLongOrNull() ?: (System.currentTimeMillis() + 86_400_000L),
        )
    }

    override fun encode(payload: CountdownPayload, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = "${payload.title}|${payload.targetMs}")

    @Composable
    override fun PreviewContent(payload: CountdownPayload, variant: Int, modifier: Modifier) {
        StoryCountdownWidget(title = payload.title, targetMs = payload.targetMs, variant = variant, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: CountdownPayload,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        PreviewContent(payload = payload, variant = variant, modifier = modifier)
    }
}

internal object LocationStickerPlugin : StoryStickerPlugin<StoryLocation> {
    override val typeId: String = "location"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): StoryLocation? = element.location

    override fun encode(payload: StoryLocation, base: StoryElement): StoryElement =
        base.copy(type = typeId, location = payload)

    @Composable
    override fun PreviewContent(payload: StoryLocation, variant: Int, modifier: Modifier) {
        StoryPillWidget(
            text = payload.name,
            variant = variant,
            modifier = modifier,
            icon = LocationIcon,
            categoryAccent = Color(0xFFFF4B55),
            gleaming = false,
        )
    }

    @Composable
    override fun InteractiveContent(
        payload: StoryLocation,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryPillWidget(
            text = payload.name,
            variant = variant,
            modifier = modifier.clickable { actions.onLocationClick(payload) },
            icon = LocationIcon,
            categoryAccent = Color(0xFFFF4B55),
            gleaming = true,
        )
    }
}

internal data class WeatherPayload(
    val city: String,
    val temperature: String,
    val conditionEmoji: String?,
)

internal object WeatherStickerPlugin : StoryStickerPlugin<WeatherPayload> {
    override val typeId: String = "weather"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): WeatherPayload {
        val parts = element.content.orEmpty().split("|")
        return WeatherPayload(
            city = parts.getOrNull(0)?.ifBlank { null } ?: "تهران",
            temperature = parts.getOrNull(1)?.ifBlank { null } ?: "۲۴°C",
            conditionEmoji = parts.getOrNull(2)?.trim()?.takeIf { it.isNotBlank() },
        )
    }

    override fun encode(payload: WeatherPayload, base: StoryElement): StoryElement {
        val content = if (!payload.conditionEmoji.isNullOrBlank()) {
            "${payload.city}|${payload.temperature}|${payload.conditionEmoji}"
        } else {
            "${payload.city}|${payload.temperature}"
        }
        return base.copy(type = typeId, content = content)
    }

    @Composable
    override fun PreviewContent(payload: WeatherPayload, variant: Int, modifier: Modifier) {
        StoryPillWidget(
            text = payload.temperature,
            trailing = payload.city,
            variant = variant,
            modifier = modifier,
            icon = if (payload.conditionEmoji == null) WeatherIcon else null,
            leadingEmoji = payload.conditionEmoji,
            categoryAccent = Color(0xFFFFB300),
            gleaming = false,
        )
    }

    @Composable
    override fun InteractiveContent(
        payload: WeatherPayload,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryPillWidget(
            text = payload.temperature,
            trailing = payload.city,
            variant = variant,
            modifier = modifier,
            icon = if (payload.conditionEmoji == null) WeatherIcon else null,
            leadingEmoji = payload.conditionEmoji,
            categoryAccent = Color(0xFFFFB300),
            gleaming = true,
        )
    }
}

internal object DateStickerPlugin : StoryStickerPlugin<String> {
    override val typeId: String = "date"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): String =
        element.content?.ifBlank { null } ?: "امروز"

    override fun encode(payload: String, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = payload)

    @Composable
    override fun PreviewContent(payload: String, variant: Int, modifier: Modifier) {
        StoryPillWidget(
            text = payload,
            variant = variant,
            modifier = modifier,
            icon = DateIcon,
            categoryAccent = Color(0xFF00E676),
        )
    }

    @Composable
    override fun InteractiveContent(
        payload: String,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        PreviewContent(payload = payload, variant = variant, modifier = modifier)
    }
}

internal object MentionStickerPlugin : StoryStickerPlugin<StoryMention> {
    override val typeId: String = "mention"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): StoryMention? = element.mention

    override fun encode(payload: StoryMention, base: StoryElement): StoryElement =
        base.copy(type = typeId, mention = payload)

    @Composable
    override fun PreviewContent(payload: StoryMention, variant: Int, modifier: Modifier) {
        StoryPillWidget(
            text = "@${payload.username}",
            variant = variant,
            modifier = modifier,
            categoryAccent = Color(0xFF9C27B0),
            gleaming = false,
        )
    }

    @Composable
    override fun InteractiveContent(
        payload: StoryMention,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryPillWidget(
            text = "@${payload.username}",
            variant = variant,
            modifier = modifier.clickable { actions.onMentionClick(payload.userId) },
            categoryAccent = Color(0xFF9C27B0),
            gleaming = true,
        )
    }
}

internal object HashtagStickerPlugin : StoryStickerPlugin<String> {
    override val typeId: String = "hashtag"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): String = element.content.orEmpty()

    override fun encode(payload: String, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = payload)

    @Composable
    override fun PreviewContent(payload: String, variant: Int, modifier: Modifier) {
        StoryPillWidget(
            text = "#$payload",
            variant = variant,
            modifier = modifier,
            categoryAccent = Color(0xFF4092FF),
            gleaming = false,
        )
    }

    @Composable
    override fun InteractiveContent(
        payload: String,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryPillWidget(
            text = "#$payload",
            variant = variant,
            modifier = modifier.clickable { actions.onHashtagClick(payload) },
            categoryAccent = Color(0xFF4092FF),
            gleaming = true,
        )
    }
}

internal object LinkStickerPlugin : StoryStickerPlugin<StoryLink> {
    override val typeId: String = "link"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): StoryLink? = element.link

    override fun encode(payload: StoryLink, base: StoryElement): StoryElement =
        base.copy(type = typeId, link = payload)

    @Composable
    override fun PreviewContent(payload: StoryLink, variant: Int, modifier: Modifier) {
        StoryPillWidget(
            text = payload.title?.ifBlank { null } ?: displayHost(payload.url),
            variant = variant,
            modifier = modifier,
            icon = LinkIcon,
            categoryAccent = Color(0xFF2481CC),
            gleaming = false,
        )
    }

    @Composable
    override fun InteractiveContent(
        payload: StoryLink,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryPillWidget(
            text = payload.title?.ifBlank { null } ?: displayHost(payload.url),
            variant = variant,
            modifier = modifier.clickable { actions.onLinkClick(payload.url) },
            icon = LinkIcon,
            categoryAccent = Color(0xFF2481CC),
            gleaming = true,
        )
    }
}

internal object ReactionStickerPlugin : StoryStickerPlugin<String> {
    override val typeId: String = "reaction"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): String =
        element.content?.ifBlank { null } ?: "❤️"

    override fun encode(payload: String, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = payload)

    @Composable
    override fun PreviewContent(payload: String, variant: Int, modifier: Modifier) {
        StoryReactionWidget(
            emoji = payload,
            variant = variant,
            modifier = modifier,
            gleaming = false,
        )
    }

    @Composable
    override fun InteractiveContent(
        payload: String,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryReactionWidget(
            emoji = payload,
            variant = variant,
            modifier = modifier.clickable { actions.onReactionClick(element) },
            gleaming = true,
        )
    }
}

internal object MusicStickerPlugin : StoryStickerPlugin<StoryMusic> {
    override val typeId: String = "music"
    override val variantCount: Int = 4

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): StoryMusic? = element.music

    override fun encode(payload: StoryMusic, base: StoryElement): StoryElement =
        base.copy(type = typeId, music = payload)

    @Composable
    override fun PreviewContent(payload: StoryMusic, variant: Int, modifier: Modifier) {
        StoryMusicStickerWidget(music = payload, variant = variant, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: StoryMusic,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        PreviewContent(payload = payload, variant = variant, modifier = modifier)
    }
}

internal object GifStickerPlugin : StoryStickerPlugin<String> {
    override val typeId: String = "gif"
    override val variantCount: Int = 1

    override fun renderMode(element: StoryElement): LayerRenderMode =
        LayerRenderMode.ALWAYS_LIVE_INTERACTIVE

    override fun decode(element: StoryElement): String = element.content.orEmpty()

    override fun encode(payload: String, base: StoryElement): StoryElement =
        base.copy(type = typeId, content = payload)

    @Composable
    override fun PreviewContent(payload: String, variant: Int, modifier: Modifier) {
        StoryGifWidget(url = payload, modifier = modifier)
    }

    @Composable
    override fun InteractiveContent(
        payload: String,
        variant: Int,
        element: StoryElement,
        actions: StoryWidgetActions,
        modifier: Modifier,
    ) {
        StoryGifWidget(url = payload, modifier = modifier)
    }
}

private fun displayHost(url: String): String = runCatching {
    URI(url.trim()).host?.removePrefix("www.")
}.getOrNull()?.takeIf { it.isNotBlank() } ?: url
