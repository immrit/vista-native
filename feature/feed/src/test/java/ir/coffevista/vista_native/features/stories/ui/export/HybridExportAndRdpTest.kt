package ir.coffevista.vista_native.features.stories.ui.export

import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.domain.StoryPoll
import ir.coffevista.vista_native.features.stories.domain.StoryPollOption
import ir.coffevista.vista_native.features.stories.ui.canvas.PRIMARY_MEDIA_GESTURE_ID
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryTransform
import ir.coffevista.vista_native.features.stories.ui.editor.EditorCanvasController
import ir.coffevista.vista_native.features.stories.ui.render.PHOTO_VARIANT_CARD_STICKER
import ir.coffevista.vista_native.features.stories.ui.render.RdpStrokeSimplifier
import ir.coffevista.vista_native.features.stories.ui.render.StoryBrush
import ir.coffevista.vista_native.features.stories.ui.render.StoryDrawingCodec
import ir.coffevista.vista_native.features.stories.ui.render.StoryStroke
import ir.coffevista.vista_native.features.stories.ui.render.preparePhotoExportPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class HybridExportAndRdpTest {

    @Test
    fun `rdp simplifies collinear points and quantizes to 4 decimals`() {
        val denseCollinear = (0..50).map { i ->
            val t = i / 50f
            t to t
        }
        val stroke = StoryStroke(
            brush = StoryBrush.Pen,
            argb = 0xFFFFFFFF.toInt(),
            width = 8f,
            points = denseCollinear,
        )

        val simplified = RdpStrokeSimplifier.simplifyStroke(stroke, epsilon = 0.002f)
        assertEquals(2, simplified.points.size)
        assertEquals(0f to 0f, simplified.points.first())
        assertEquals(1f to 1f, simplified.points.last())
    }

    @Test
    fun `enforceStoryPayloadBudget escalates epsilon and enforces 32KB cap`() {
        // Generate dense multi-stroke drawing exceeding 32 KB when encoded
        val strokes = (0 until 35).map { idx ->
            val yBase = (idx % 10) * 0.08f + 0.1f
            val pts = (0 until 120).map { i ->
                val x = i / 120f
                val y = yBase + sin(i * 0.25f).toFloat() * 0.003f
                x to y
            }
            StoryStroke(
                brush = StoryBrush.Pen,
                argb = 0xFFFFFFFF.toInt(),
                width = 6f,
                points = pts,
            )
        }
        val rawDrawing = StoryDrawingCodec.encode(strokes)
        val rawElement = StoryElement(
            id = "draw-1",
            type = "drawing",
            content = rawDrawing,
            schema = 2,
        )

        assertTrue("Expected test drawing to exceed 32 KB", rawDrawing.toByteArray(Charsets.UTF_8).size > 32 * 1024)

        val result = RdpStrokeSimplifier.enforceStoryPayloadBudget(listOf(rawElement))
        assertNotNull("Progressive RDP epsilon should have been applied", result.appliedEpsilon)
        assertTrue("Expected simplified payload <= 32 KB, got ${result.byteSize}", result.withinBudget)
        assertTrue(result.byteSize <= RdpStrokeSimplifier.MAX_PAYLOAD_BYTES)
    }

    @Test
    fun `enforceStoryPayloadBudget rejects more than 20 non-transform elements`() {
        val elements = (1..21).map { i ->
            StoryElement(id = "el-$i", type = "text", content = "سلام $i", schema = 2)
        }
        val result = RdpStrokeSimplifier.enforceStoryPayloadBudget(elements)
        assertFalse(result.withinBudget)
        assertNotNull(result.warningMessage)
    }

    @Test
    fun `preparePhotoExportPlan bakes bottom prefix and preserves interactive entities and static above live`() {
        val drawing = StoryElement(id = "draw", type = "drawing", content = "p:#FFFFFFFF:8.00:0.1000,0.1000;0.9000,0.9000", schema = 2)
        val plainText = StoryElement(id = "txt-plain", type = "text", content = "سلام دنیا", schema = 2)
        val hashtagText = StoryElement(id = "txt-hash", type = "text", content = "سفر به #تهران_بزرگ", schema = 2)
        val postShare = StoryElement(id = "card", type = "photo", content = "file:///card.png", variant = PHOTO_VARIANT_CARD_STICKER, schema = 2)
        val poll = StoryElement(
            id = "poll",
            type = "poll",
            poll = StoryPoll(
                id = "poll-1",
                question = "خوبه؟",
                options = listOf(StoryPollOption("1", "بله", 0), StoryPollOption("2", "خیر", 0)),
            ),
            schema = 2,
        )
        val staticAboveLive = StoryElement(id = "txt-top", type = "text", content = "روی استیکر", schema = 2)
        val mediaTransform = StoryElement(id = "__media_transform__", type = "media_transform", schema = 2, xNorm = 0.5f, yNorm = 0.5f)

        val plan = preparePhotoExportPlan(
            listOf(drawing, plainText, hashtagText, postShare, poll, staticAboveLive, mediaTransform),
        )

        assertEquals(listOf("draw", "txt-plain"), plan.toBake.map { it.id })
        assertEquals(2, plan.bakedCount)
        assertEquals(
            listOf("txt-hash", "card", "poll", "txt-top", "__media_transform__"),
            plan.toKeepLive.map { it.id },
        )
    }

    @Test
    fun `flushTransientTransform commits pending media and element transforms synchronously`() {
        val controller = EditorCanvasController()
        val mediaT = StoryTransform(cx = 0.42f, cy = 0.58f, scale = 1.4f, rotation = 12f)
        val stickerT = StoryTransform(cx = 0.65f, cy = 0.35f, scale = 1.15f, rotation = -8f)

        controller.transientTransforms[PRIMARY_MEDIA_GESTURE_ID] = mediaT
        controller.transientTransforms["el-1"] = stickerT

        var committedMedia: StoryTransform? = null
        val committedElements = mutableMapOf<String, StoryTransform>()

        val flushedCount = controller.flushTransientTransform(
            onCommitMediaTransform = { committedMedia = it },
            onCommitElementTransform = { id, t -> committedElements[id] = t },
        )

        assertEquals(2, flushedCount)
        assertTrue(controller.transientTransforms.isEmpty())
        assertEquals(mediaT, committedMedia)
        assertEquals(stickerT, committedElements["el-1"])
    }
}
