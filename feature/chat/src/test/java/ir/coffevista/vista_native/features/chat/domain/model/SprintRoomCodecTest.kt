package ir.coffevista.vista_native.features.chat.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SprintRoomCodecTest {

    @Test
    fun `createDraftRoom clamps duration and excludes SharedPostParser`() {
        val room = SprintRoomCodec.createDraftRoom(
            postId = "post-1",
            conversationId = "conv-1",
            creatorId = "user-a",
            creatorName = "احمد",
            topic = "بررسی معماری ویستا",
            postExcerpt = "پیشنهاد بهبود رابط کاربری چت",
            durationMinutes = 999,
            nowEpochMillis = 1_000_000L,
            roomId = "room-1",
        )
        assertEquals(180, room.durationMinutes)
        assertEquals(1_000_000L + 180 * 60_000L, room.expiresAtEpochMillis)

        val serialized = SprintRoomCodec.serializeRoom(room)
        assertNotNull(SprintRoomCodec.tryParseRoom(serialized))
        assertNull(SharedPostParser.tryParse(serialized))
    }

    @Test
    fun `synthesizeSummary prioritizes actionable messages and resolves archive state`() {
        val room = SprintRoomCodec.createDraftRoom(
            postId = "post-1",
            conversationId = "conv-1",
            creatorId = "user-a",
            creatorName = "احمد",
            topic = "طراحی جدید",
            postExcerpt = "",
            durationMinutes = 60,
            nowEpochMillis = 1_000L,
            roomId = "room-2",
        )
        val roomMsg = Message(
            accountId = "acc-1",
            conversationId = "conv-1",
            clientId = "m1",
            serverId = "s1",
            senderId = "user-a",
            content = MessageContent.Structured(SprintRoomPayload.TYPE_SPRINT_ROOM, SprintRoomCodec.serializeRoom(room)),
            transportType = SprintRoomPayload.TYPE_SPRINT_ROOM,
            createdAtEpochMillis = 1_000L,
            status = MessageStatus.SENT,
            isMine = true,
        )
        val m2 = Message(
            accountId = "acc-1",
            conversationId = "conv-1",
            clientId = "m2",
            serverId = "s2",
            senderId = "user-a",
            content = MessageContent.Text("پیشنهاد می‌کنم تمام شیت‌ها مات و با خط جداکننده باشند"),
            createdAtEpochMillis = 2_000L,
            status = MessageStatus.SENT,
            isMine = true,
        )
        val m3 = Message(
            accountId = "acc-1",
            conversationId = "conv-1",
            clientId = "m3",
            serverId = "s3",
            senderId = "user-b",
            content = MessageContent.Text("موافقم و باید رنگ‌های ویو‌بلو یکدست بمانند"),
            createdAtEpochMillis = 3_000L,
            status = MessageStatus.SENT,
            isMine = false,
        )

        val summary = SprintRoomCodec.synthesizeSummary(room, listOf(roomMsg, m2, m3), nowEpochMillis = 4_000L)
        assertEquals(2, summary.messageCount)
        assertEquals(2, summary.consensusPoints.size)
        assertEquals(2, summary.actionItems.size)

        val summaryMsg = Message(
            accountId = "acc-1",
            conversationId = "conv-1",
            clientId = "m4",
            serverId = "s4",
            senderId = "user-a",
            content = MessageContent.Structured(SprintSummaryPayload.TYPE_SPRINT_SUMMARY, SprintRoomCodec.serializeSummary(summary)),
            transportType = SprintSummaryPayload.TYPE_SPRINT_SUMMARY,
            createdAtEpochMillis = 4_000L,
            status = MessageStatus.SENT,
            isMine = true,
        )

        val resolved = SprintRoomCodec.resolveLatestActiveRoom(listOf(roomMsg, m2, m3, summaryMsg))
        assertEquals(SprintRoomPayload.STATUS_ARCHIVED, resolved?.status)
    }

    @Test
    fun `synthesizeSummary ignores messages created before sprint window`() {
        val room = SprintRoomCodec.createDraftRoom(
            postId = "",
            conversationId = "group-1",
            creatorId = "user-a",
            creatorName = "احمد",
            topic = "بررسی باگ فید",
            postExcerpt = "",
            durationMinutes = 30,
            nowEpochMillis = 100_000L,
            roomId = "room-3",
        )
        assertEquals("group", room.scope)
        val oldMsg = Message(
            accountId = "acc-1",
            conversationId = "group-1",
            clientId = "old",
            serverId = "s-old",
            senderId = "user-c",
            content = MessageContent.Text("این یک پیام قدیمی قبل از شروع اسپرینت گروهی است"),
            createdAtEpochMillis = 10_000L,
            status = MessageStatus.SENT,
            isMine = false,
        )
        val newMsg = Message(
            accountId = "acc-1",
            conversationId = "group-1",
            clientId = "new",
            serverId = "s-new",
            senderId = "user-b",
            content = MessageContent.Text("موافقم، کش پست‌ها باید فوراً به‌روز شود"),
            createdAtEpochMillis = 105_000L,
            status = MessageStatus.SENT,
            isMine = false,
        )
        val summary = SprintRoomCodec.synthesizeSummary(room, listOf(oldMsg, newMsg), nowEpochMillis = 110_000L)
        assertEquals(1, summary.messageCount)
        assertEquals("موافقم، کش پست‌ها باید فوراً به‌روز شود", summary.consensusPoints.first())
    }
}
