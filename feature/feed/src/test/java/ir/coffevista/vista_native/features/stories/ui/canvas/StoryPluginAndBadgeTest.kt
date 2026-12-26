package ir.coffevista.vista_native.features.stories.ui.canvas

import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.domain.StoryLocation
import ir.coffevista.vista_native.features.stories.domain.StoryPoll
import ir.coffevista.vista_native.features.stories.ui.plugins.PhotoStickerPlugin
import ir.coffevista.vista_native.features.stories.ui.plugins.StoryStickerPluginRegistry
import ir.coffevista.vista_native.features.stories.ui.plugins.TextStickerPlugin
import ir.coffevista.vista_native.features.stories.ui.plugins.UnknownStickerFallbackPlugin
import ir.coffevista.vista_native.features.stories.ui.render.BadgeCommand
import ir.coffevista.vista_native.features.stories.ui.render.LineRect
import ir.coffevista.vista_native.features.stories.ui.render.PHOTO_VARIANT_CARD_STICKER
import ir.coffevista.vista_native.features.stories.ui.render.StoryLineBadge
import ir.coffevista.vista_native.features.stories.ui.render.containsInteractiveEntities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryPluginAndBadgeTest {

    @Test
    fun `legacy schema 1 element upcasts offsets while preserving transform and payload`() {
        val loc = StoryLocation(name = "تهران", latitude = 35.6892, longitude = 51.3890)
        val v1 = StoryElement(
            id = "loc_v1",
            type = "location",
            schema = 1,
            x = 0.54f,
            y = -0.64f,
            scale = 1.25f,
            rotation = -12f,
            location = loc,
        )
        val transform = LegacyStoryMapper.resolve(v1)
        assertEquals(0.5f + 0.54f * 200f / 1080f, transform.cx, 0.001f)
        assertEquals(0.5f - 0.64f * 300f / 1920f, transform.cy, 0.001f)
        assertEquals(1.25f, transform.scale, 0.001f)
        assertEquals(-12f, transform.rotation, 0.001f)
        assertEquals(loc, v1.location)
    }

    @Test
    fun `registry registers all 16 concrete plugins and falls back for unknown type`() {
        val expectedTypes = setOf(
            "text", "drawing", "photo", "emoji",
            "poll", "question", "countdown", "location",
            "weather", "date", "mention", "hashtag",
            "link", "reaction", "music", "gif",
        )
        assertEquals(16, StoryStickerPluginRegistry.registeredTypeIds.size)
        assertEquals(expectedTypes, StoryStickerPluginRegistry.registeredTypeIds)
        assertTrue(StoryStickerPluginRegistry.isFullStageLayer("drawing"))
        assertFalse(StoryStickerPluginRegistry.isFullStageLayer("text"))
        assertTrue(StoryStickerPluginRegistry.isSkippedOverlayType("media_transform"))

        val futureElement = StoryElement(id = "f1", type = "future_3d_widget", content = "{\"k\":\"v\"}")
        val resolved = StoryStickerPluginRegistry.resolve(futureElement.type)
        assertSame(UnknownStickerFallbackPlugin, resolved)
        assertEquals(LayerRenderMode.ALWAYS_LIVE_INTERACTIVE, StoryStickerPluginRegistry.renderModeOf(futureElement))
        assertEquals(futureElement, UnknownStickerFallbackPlugin.encode(futureElement, futureElement))
    }

    @Test
    fun `interactive entity regex matches Persian hashtags and mentions with ZWNJ`() {
        assertTrue(containsInteractiveEntities("#تهران"))
        assertTrue(containsInteractiveEntities("امروز #می‌روم سفر"))
        assertTrue(containsInteractiveEntities("سلام @کاربر_ایرانی"))
        assertTrue(containsInteractiveEntities("check #vista and @ali"))
        assertFalse(containsInteractiveEntities("متن ساده بدون تگ"))
        assertFalse(containsInteractiveEntities("test@example.com"))
    }

    @Test
    fun `text and photo plugin renderMode respects inline entities and post share variant 4`() {
        val plainText = StoryElement(id = "t1", type = "text", content = "سلام دنیا")
        val taggedText = StoryElement(id = "t2", type = "text", content = "سلام #ویستا")
        assertEquals(LayerRenderMode.STATIC_BAKEABLE, TextStickerPlugin.renderMode(plainText))
        assertEquals(LayerRenderMode.ALWAYS_LIVE_INTERACTIVE, TextStickerPlugin.renderMode(taggedText))

        val squircleCutout = StoryElement(id = "p0", type = "photo", content = "content://img", variant = 0)
        val heartCutout = StoryElement(id = "p3", type = "photo", content = "content://img", variant = 3)
        val postShareCard = StoryElement(id = "p4", type = "photo", content = "https://cdn/card.png", variant = PHOTO_VARIANT_CARD_STICKER)
        assertEquals(LayerRenderMode.STATIC_BAKEABLE, PhotoStickerPlugin.renderMode(squircleCutout))
        assertEquals(LayerRenderMode.STATIC_BAKEABLE, PhotoStickerPlugin.renderMode(heartCutout))
        assertEquals(LayerRenderMode.ALWAYS_LIVE_INTERACTIVE, PhotoStickerPlugin.renderMode(postShareCard))
    }

    @Test
    fun `partitionForPhotoExport bakes only contiguous static bottom prefix and preserves author Z-order`() {
        val drawing = StoryElement(id = "d1", type = "drawing", content = "p:#FFFFFFFF:4.00:0.1,0.1;0.2,0.2")
        val plainText = StoryElement(id = "t1", type = "text", content = "عنوان")
        val poll = StoryElement(id = "poll1", type = "poll", poll = StoryPoll(id = "p", question = "؟"))
        val topCutout = StoryElement(id = "photo1", type = "photo", content = "content://a", variant = 1)
        val topText = StoryElement(id = "t2", type = "text", content = "روی نظرسنجی")

        val ordered = listOf(drawing, plainText, poll, topCutout, topText)
        val (toBake, toKeepLive) = partitionForPhotoExport(ordered, StoryStickerPluginRegistry::renderModeOf)

        assertEquals(listOf("d1", "t1"), toBake.map { it.id })
        assertEquals(listOf("poll1", "photo1", "t2"), toKeepLive.map { it.id })
        assertEquals(ordered, toBake + toKeepLive)
    }

    @Test
    fun `partitionForPhotoExport never bakes media_transform`() {
        val drawing = StoryElement(id = "d1", type = "drawing", content = "")
        val mediaTransform = StoryElement(id = "__media_transform__", type = "media_transform", schema = 2)
        val (toBake, toKeepLive) = partitionForPhotoExport(
            listOf(drawing, mediaTransform),
            StoryStickerPluginRegistry::renderModeOf,
        )
        assertEquals(listOf("d1"), toBake.map { it.id })
        assertEquals(listOf("__media_transform__"), toKeepLive.map { it.id })
    }

    @Test
    fun `stage minTouchHalfPx enforces 44 reference units`() {
        val stage1x = StageSize(width = 360f, height = 640f)
        assertEquals(22f, stage1x.minTouchHalfPx, 0.001f)

        val stage3x = StageSize(width = 1080f, height = 1920f)
        assertEquals(66f, stage3x.minTouchHalfPx, 0.001f)
    }

    @Test
    fun `StoryLineBadge clamps narrow adjacent line steps without NaN coordinates`() {
        // Adjacent lines differ by only 4px horizontally while radius is 18px
        val lines = listOf(
            LineRect(left = 40f, top = 0f, right = 180f, bottom = 48f),
            LineRect(left = 36f, top = 48f, right = 184f, bottom = 96f),
            LineRect(left = 90f, top = 96f, right = 130f, bottom = 144f),
        )
        val commands = StoryLineBadge.build(lines, radius = 18f)
        assertTrue(commands.isNotEmpty())
        assertTrue(commands.first() is BadgeCommand.MoveTo)
        assertTrue(commands.last() is BadgeCommand.Close)
        commands.forEach { cmd ->
            when (cmd) {
                is BadgeCommand.MoveTo -> {
                    assertTrue(cmd.x.isFinite() && cmd.y.isFinite())
                }
                is BadgeCommand.LineTo -> {
                    assertTrue(cmd.x.isFinite() && cmd.y.isFinite())
                }
                is BadgeCommand.CubicTo -> {
                    assertTrue(
                        cmd.x1.isFinite() && cmd.y1.isFinite() &&
                            cmd.x2.isFinite() && cmd.y2.isFinite() &&
                            cmd.x3.isFinite() && cmd.y3.isFinite(),
                    )
                }
                BadgeCommand.Close -> Unit
            }
        }
    }
}
