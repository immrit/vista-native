package ir.coffevista.vista_native.features.chat.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class StructuredMessageFormatterTest {

    private fun baseMessage(
        content: MessageContent,
        transportType: String? = "text",
    ) = Message(
        accountId = "acc-1",
        conversationId = "conv-1",
        clientId = "client-1",
        serverId = "srv-1",
        senderId = "user-2",
        content = content,
        transportType = transportType,
        createdAtEpochMillis = 1_700_000_000_000L,
        status = MessageStatus.SENT,
        isMine = false,
    )

    @Test
    fun `story reply raw JSON in reply quote never surfaces to UI`() {
        val truncatedStoryJson = """{"story_id":"3bb19d76-32d6-4044-a6ff-f3ecd4d08125","story_owner_id":"57fffc28-744..."""
        val fullStoryJson = """{"story_id":"3bb19d76-32d6-4044-a6ff-f3ecd4d08125","story_owner_id":"57fffc28-7440"}"""

        assertEquals(
            "استوری",
            StructuredMessageFormatter.formatReplyQuotePreview(
                rawReplyContent = truncatedStoryJson,
                replyToKind = "text",
                isStoryReply = true,
            ),
        )
        assertEquals(
            "استوری",
            StructuredMessageFormatter.formatReplyQuotePreview(
                rawReplyContent = fullStoryJson,
                replyToKind = "storyReply",
                isStoryReply = true,
            ),
        )
        assertEquals(
            "کپشن استوری",
            StructuredMessageFormatter.formatReplyQuotePreview(
                rawReplyContent = """{"story_id":"1","story_owner_id":"2","caption":"کپشن استوری"}""",
                replyToKind = "story_reply",
                isStoryReply = true,
            ),
        )
    }

    @Test
    fun `structured storyReply message body never renders raw JSON`() {
        val payload = """{"story_id":"3bb19d76-32d6-4044-a6ff-f3ecd4d08125","story_owner_id":"57fffc28-7440"}"""
        val message = baseMessage(
            content = MessageContent.Structured("storyReply", payload),
            transportType = "storyReply",
        )

        assertEquals("📖 پاسخ به استوری", StructuredMessageFormatter.formatBubbleText(message))
        assertEquals("📖 پاسخ به استوری", StructuredMessageFormatter.formatMessagePreview(message))
        assertEquals("📖 پاسخ به استوری", message.inboxPreviewText())
    }

    @Test
    fun `unknown JSON payloads are masked everywhere`() {
        val unknownJson = """{"unexpected_key":"value","nested":{"a":1}}"""
        val truncatedJson = """{"unexpected_key":"very_long_value_cut_off"""
        val arrayJson = """[{"id":"1","status":"active"}]"""

        for (raw in listOf(unknownJson, truncatedJson, arrayJson)) {
            val msg = baseMessage(MessageContent.Text(raw), transportType = "text")
            val bubble = StructuredMessageFormatter.formatBubbleText(msg)
            val preview = StructuredMessageFormatter.formatMessagePreview(msg)
            val reply = StructuredMessageFormatter.formatReplyQuotePreview(raw)
            val inbox = msg.inboxPreviewText()

            assertFalse("Bubble leaked JSON: $bubble", bubble.contains("{") || bubble.contains("unexpected_key"))
            assertFalse("Preview leaked JSON: $preview", preview.contains("{") || preview.contains("unexpected_key"))
            assertFalse("Reply leaked JSON: $reply", reply.contains("{") || reply.contains("unexpected_key"))
            assertFalse("Inbox leaked JSON: $inbox", inbox.contains("{") || inbox.contains("unexpected_key"))
        }
    }

    @Test
    fun `location, contact, and poll JSONs format cleanly`() {
        assertEquals(
            "📍 موقعیت مکانی: کافه ویستا",
            StructuredMessageFormatter.formatStructuredOrJsonPreview(
                """{"type":"location","lat":35.7,"lng":51.4,"title":"کافه ویستا"}""",
            ),
        )
        assertEquals(
            "👤 مخاطب: علی رضایی",
            StructuredMessageFormatter.formatStructuredOrJsonPreview(
                """{"type":"contact","name":"علی رضایی","phone":"09120000000"}""",
            ),
        )
        assertEquals(
            "📊 نظرسنجی: نظرتان چیست؟",
            StructuredMessageFormatter.formatStructuredOrJsonPreview(
                """{"type":"poll","question":"نظرتان چیست؟"}""",
            ),
        )
    }

    @Test
    fun `story reply parser extracts story_thumbnail_url and story_caption`() {
        val raw = """{"story_id":"st-1","story_owner_id":"u-1","story_owner_username":"ahmadesmaili","story_thumbnail_url":"https://cdn.vista.ir/thumb.jpg","story_caption":"کپشن تست"}"""
        val parsed = StoryReplyParser.tryParse(raw, "story")
        assertEquals("st-1", parsed?.storyId)
        assertEquals("u-1", parsed?.storyOwnerId)
        assertEquals("ahmadesmaili", parsed?.ownerName)
        assertEquals("https://cdn.vista.ir/thumb.jpg", parsed?.mediaUrl)
        assertEquals("کپشن تست", parsed?.replyText)
        assertFalse(parsed?.isVideo == true)
        val videoRaw = """{"story_id":"st-2","story_owner_id":"u-1","story_media_type":"video","story_thumbnail_url":"https://cdn.vista.ir/v.jpg"}"""
        assertEquals(true, StoryReplyParser.tryParse(videoRaw, "story")?.isVideo)
        val noCaptionReply = """{"story_id":"st-3","story_owner_id":"u-1","reply_kind":"reply"}"""
        assertEquals(
            "استوری",
            StructuredMessageFormatter.formatReplyQuotePreview(
                rawReplyContent = noCaptionReply,
                replyToKind = "story",
                isStoryReply = true,
            ),
        )
        val truncatedVideoRaw = """{"story_id":"st-2","story_owner_id":"u-1","story_media_type":"video","story_caption":"ویدیو"""
        assertEquals(true, StoryReplyParser.tryParse(truncatedVideoRaw, "story")?.isVideo)
        assertEquals(
            "کپشن تست",
            StructuredMessageFormatter.formatReplyQuotePreview(
                rawReplyContent = raw,
                replyToKind = "story",
                isStoryReply = true,
            ),
        )
    }

    @Test
    fun `normal user text including braces without JSON shape is preserved`() {
        val msg = baseMessage(MessageContent.Text("سلام {دوست} خوبی؟"))
        assertEquals("سلام {دوست} خوبی؟", StructuredMessageFormatter.formatBubbleText(msg))
        assertEquals("سلام {دوست} خوبی؟", StructuredMessageFormatter.formatMessagePreview(msg))
        assertEquals("سلام {دوست} خوبی؟", msg.inboxPreviewText())
    }
}
