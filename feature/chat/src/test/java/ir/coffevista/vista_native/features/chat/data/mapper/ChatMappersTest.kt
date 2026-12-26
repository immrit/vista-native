package ir.coffevista.vista_native.features.chat.data.mapper

import ir.coffevista.vista_native.features.chat.data.remote.MessageDto
import ir.coffevista.vista_native.features.chat.data.remote.ConversationDto
import ir.coffevista.vista_native.features.chat.data.remote.ConversationParticipantDto
import ir.coffevista.vista_native.features.chat.data.remote.ProfileDto
import ir.coffevista.vista_native.features.chat.domain.model.MessageContent
import ir.coffevista.vista_native.features.chat.domain.model.MessageStatus
import ir.coffevista.vista_native.features.chat.domain.model.ConversationType
import ir.coffevista.vista_native.features.chat.domain.repository.ChatContentCipher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMappersTest {
    private val cipher = object : ChatContentCipher {
        override suspend fun encrypt(accountId: String, conversationId: String, recordId: String, plaintext: String) =
            plaintext.encodeToByteArray()

        override suspend fun decrypt(accountId: String, conversationId: String, recordId: String, ciphertext: ByteArray) =
            ciphertext.decodeToString()
    }

    @Test
    fun `server read flags map to highest monotonic status`() {
        val message = dto().copy(isRead = true).toDomain("account")
        assertEquals(MessageStatus.READ, message.status)
    }

    @Test
    fun `secret payload never maps ciphertext into UI text`() {
        val message = dto().copy(isSecret = true, content = "VE2E1:ciphertext").toDomain("account")
        assertEquals(MessageContent.EncryptedUnavailable, message.content)
        assertEquals("VE2E1:ciphertext", message.opaqueEncryptedPayload)
    }

    @Test
    fun `unavailable secret payload survives encrypted cache round trip for later key recovery`() = runTest {
        val original = dto().copy(isSecret = true, content = "VE2E2:opaque-envelope").toDomain("account")
        val stored = original.toEntity(cipher, 10)
        val restored = stored.toDomain(cipher)

        assertEquals("encrypted_unavailable", stored.contentKind)
        assertEquals(MessageContent.EncryptedUnavailable, restored.content)
        assertEquals("VE2E2:opaque-envelope", restored.opaqueEncryptedPayload)
    }

    @Test
    fun `secret conversation preview never exposes ciphertext`() = runTest {
        val entity = ConversationDto(
            id = "conversation-1",
            name = "sara84",
            conversationType = "secret",
            lastMessageText = "VE2E2:ciphertext",
        ).toEntity("account", cipher, 10)

        assertEquals("🔒 پیام محرمانه", entity.toDomain(cipher).lastMessage)
    }

    @Test
    fun `legacy unprefixed base64 conversation preview never reaches inbox`() = runTest {
        val entity = ConversationDto(
            id = "conversation-legacy-cipher",
            name = "mahshid",
            lastMessageText = "8YHOwA4MIJclaktvdNT8hscH0XQ4A+vBEkElz9EC2mBGMH7mQv0X",
        ).toEntity("account", cipher, 10)

        assertEquals("پیام جدید", entity.toDomain(cipher).lastMessage)
    }

    @Test
    fun `document conversation preview matches Flutter media label`() = runTest {
        val entity = ConversationDto(
            id = "conversation-file",
            name = "mahshid",
            lastMessage = "",
            lastMessageType = "document",
        ).toEntity("account", cipher, 10)

        assertEquals("📎 فایل", entity.toDomain(cipher).lastMessage)
    }

    @Test
    fun `secret audio preview exposes type but never content`() = runTest {
        val entity = ConversationDto(
            id = "conversation-secret-audio",
            conversationType = "secret",
            lastMessageText = "VE2E2:ciphertext",
            lastMessageType = "audio",
        ).toEntity("account", cipher, 10)

        assertEquals("🔒 پیام صوتی", entity.toDomain(cipher).lastMessage)
    }

    @Test
    fun `entity round trip uses cipher boundary and preserves identity`() = runTest {
        val original = dto().toDomain("account").copy(isMine = true)
        val restored = original.toEntity(cipher, 10).toDomain(cipher)
        assertEquals(original.clientId, restored.clientId)
        assertEquals(original.serverId, restored.serverId)
        assertTrue(restored.content is MessageContent.Text)
    }

    @Test
    fun `profile identity accepts singular endpoint id alias`() {
        val profile = ProfileDto(id = "peer-1", username = "sara84")

        assertEquals("peer-1", profile.resolvedUserId)
    }

    @Test
    fun `profile identity prefers canonical batch user id`() {
        val profile = ProfileDto(userId = "peer-1", id = "legacy-peer")

        assertEquals("peer-1", profile.resolvedUserId)
    }

    @Test
    fun `relative avatar storage key resolves to Flutter CDN host`() {
        assertEquals(
            "https://s3.coffevista.ir/avatars/sara84.jpg",
            "/avatars/sara84.jpg".resolvedAvatarUrl(),
        )
    }

    @Test
    fun `absolute avatar URL remains unchanged`() {
        val absolute = "https://media.example.test/avatar.jpg"

        assertEquals(absolute, absolute.resolvedAvatarUrl())
    }

    @Test
    fun `Flutter bundled avatar source remains available to Native renderer`() {
        val asset = "lib/utils/images/vistalogo-new.png"

        assertEquals(asset, asset.resolvedAvatarUrl())
    }

    @Test
    fun `Flutter group chat alias maps to group instead of private`() = runTest {
        val entity = ConversationDto(
            id = "group-1",
            name = "گروه نمونه",
            conversationType = "group_chat",
        ).toEntity("account", cipher, 10)

        assertEquals(ConversationType.GROUP, entity.toDomain(cipher).type)
    }

    @Test
    fun `Flutter message request aliases survive cache and domain mapping`() = runTest {
        val canonical = ConversationDto(
            id = "request-canonical",
            isMessageRequest = true,
            messageRequestStatus = "pending",
        ).toEntity("account", cipher, 10).toDomain(cipher)
        val legacy = ConversationDto(
            id = "request-legacy",
            messageRequest = true,
            requestStatus = "pending",
        ).toEntity("account", cipher, 10).toDomain(cipher)

        assertTrue(canonical.isMessageRequest)
        assertEquals("pending", canonical.requestStatus)
        assertTrue(legacy.isMessageRequest)
        assertEquals("pending", legacy.requestStatus)
    }

    @Test
    fun `inbox delivery metadata survives cache and uses sender fallback`() = runTest {
        val direct = ConversationDto(
            id = "delivery-direct",
            lastMessageText = "سلام",
            lastMessageType = "text",
            isLastMessageFromMe = true,
            lastMessageDeliveryStatus = "seen",
        ).toEntity("account", cipher, 10).toDomain(cipher)
        val fallback = ConversationDto(
            id = "delivery-fallback",
            lastMessageText = "تصویر",
            lastMessageType = "image",
            lastMessageSenderId = "account",
            lastMessageIsDelivered = true,
        ).toEntity("account", cipher, 10).toDomain(cipher)

        assertTrue(direct.isLastMessageFromMe)
        assertEquals(MessageStatus.READ, direct.lastMessageStatus)
        assertEquals("text", direct.lastMessageType)
        assertTrue(fallback.isLastMessageFromMe)
        assertEquals(MessageStatus.DELIVERED, fallback.lastMessageStatus)
        assertEquals("image", fallback.lastMessageType)

        val omittedFlags = ConversationDto(
            id = "delivery-omitted",
            lastMessageText = "سلام بدون وضعیت",
            lastMessageType = "text",
            isLastMessageFromMe = true,
            lastMessageIsSent = false,
            lastMessageIsDelivered = false,
            lastMessageIsRead = false,
            lastMessageIsSeen = false,
        ).toEntity("account", cipher, 12)
        assertEquals(MessageStatus.SENT.name, omittedFlags.lastMessageStatus)
    }

    @Test
    fun `Flutter participant profile aliases hydrate direct peer identity`() = runTest {
        val entity = ConversationDto(
            id = "conversation-service",
            conversationType = "private",
            conversationParticipants = listOf(
                ConversationParticipantDto(userId = "account", unreadCount = 4),
                ConversationParticipantDto(
                    userId = "service-peer",
                    profiles = buildJsonArray {
                        add(buildJsonObject {
                            put("username", "vista_service")
                            put("avatar_url", "/avatars/vista-service.png")
                        })
                    },
                ),
            ),
        ).toEntity("account", cipher, 10)

        val conversation = entity.toDomain(cipher)
        assertEquals("service-peer", conversation.peerId)
        assertEquals("Vista Service", conversation.title)
        assertEquals("https://s3.coffevista.ir/avatars/vista-service.png", conversation.avatarUrl)
        assertEquals(4, conversation.unreadCount)
    }

    @Test
    fun `official vista service peer displays Vista Service even when username is Vista`() = runTest {
        val entity = ConversationDto(
            id = "conversation-official-service",
            conversationType = "direct",
            peerId = "00000000-0000-4000-8000-000000000101",
            name = "Vista",
            username = "Vista",
            peerFullName = "Vista Service",
            accountType = "system",
        ).toEntity("account", cipher, 11)

        val conversation = entity.toDomain(cipher)
        assertEquals("Vista Service", conversation.title)
    }

    @Test
    fun `participant profile verification badge aliases hydrate conversation entity and domain`() = runTest {
        val entity = ConversationDto(
            id = "conversation-verified",
            conversationType = "private",
            conversationParticipants = listOf(
                ConversationParticipantDto(userId = "account", unreadCount = 0),
                ConversationParticipantDto(
                    userId = "verified-peer",
                    profiles = buildJsonArray {
                        add(buildJsonObject {
                            put("username", "ahmad")
                            put("is_verified", true)
                            put("verification_type", "goldTick")
                            put("role", "vip")
                        })
                    },
                ),
            ),
        ).toEntity("account", cipher, 10)

        val conversation = entity.toDomain(cipher)
        assertTrue(conversation.isVerified)
        assertEquals("goldTick", conversation.verificationType)
        assertEquals("vip", conversation.role)
    }

    @Test
    fun `group conversations never expose peer verification badge`() = runTest {
        val entity = ConversationDto(
            id = "group-verified-flag",
            conversationType = "group",
            name = "گروه عمومی",
            isVerified = true,
            verificationType = "blueTick",
            role = "creator",
        ).toEntity("account", cipher, 10)

        val conversation = entity.toDomain(cipher)
        assertFalse(conversation.isVerified)
        assertNull(conversation.verificationType)
        assertNull(conversation.role)
    }

    @Test
    fun `profile dto decodes verification fields and distinguishes absent flag`() {
        val parser = Json { ignoreUnknownKeys = true }
        val verified = parser.decodeFromString(
            ProfileDto.serializer(),
            """{"user_id":"u-1","username":"sara","is_verified":true,"verification_type":"blackTick","account_type":"creator"}""",
        )
        val unverified = parser.decodeFromString(
            ProfileDto.serializer(),
            """{"user_id":"u-2","username":"ali","is_verified":false}""",
        )
        val partial = parser.decodeFromString(
            ProfileDto.serializer(),
            """{"user_id":"u-3","username":"reza"}""",
        )

        assertEquals(true, verified.resolvedIsVerified)
        assertEquals("blackTick", verified.verificationType)
        assertEquals("creator", verified.resolvedRole)
        assertEquals(false, unverified.resolvedIsVerified)
        assertNull(partial.resolvedIsVerified)
    }

    @Test
    fun `music and audio transport types map separately from voice`() {
        val voice = dto().copy(messageType = "voice", mediaUrl = "https://cdn.example.com/v.m4a").toDomain("account")
        val audio = dto().copy(messageType = "audio", mediaUrl = "https://cdn.example.com/s.mp3", audioTitle = "Song").toDomain("account")
        val music = dto().copy(messageType = "music", mediaUrl = "https://cdn.example.com/m.mp3", audioTitle = "Track").toDomain("account")

        assertEquals(ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind.VOICE, voice.attachment?.kind)
        assertEquals(ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind.AUDIO, audio.attachment?.kind)
        assertEquals(ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind.AUDIO, music.attachment?.kind)
    }

    @Test
    fun `conversation preview never exposes raw JSON even when lastMessageType is text`() = runTest {
        val entity = ConversationDto(
            id = "conversation-story-json",
            name = "yasaman",
            lastMessageText = """{"story_id":"3bb19d76-32d6-4044-a6ff-f3ecd4d08125","story_owner_id":"57fffc28-7440"}""",
            lastMessageType = "text",
        ).toEntity("account", cipher, 10)

        assertEquals("📖 پاسخ به استوری", entity.toDomain(cipher).lastMessage)
    }

    @Test
    fun `story_reply underscore alias maps to Structured content`() {
        val message = dto().copy(
            messageType = "story_reply",
            content = """{"story_id":"st-1","story_owner_id":"u-1"}""",
        ).toDomain("account")

        assertTrue(message.content is MessageContent.Structured)
    }

    private fun dto() = MessageDto(
        id = "message-1",
        conversationId = "conversation-1",
        senderId = "account",
        content = "fixture",
        createdAt = "2026-08-06T00:00:00Z",
        isSent = true,
    )
}
