package ir.coffevista.vista_native.features.chat

import ir.coffevista.vista_native.features.chat.data.local.ConversationEntity
import ir.coffevista.vista_native.features.chat.data.mapper.toDomain
import ir.coffevista.vista_native.features.chat.data.repository.areConversationEntitiesEqual
import ir.coffevista.vista_native.features.chat.domain.repository.ChatContentCipher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveConversationsTypingTest {

    @Test
    fun `conversation entity diff compares lastMessageCiphertext bytes properly`() {
        val a = conversationEntity(preview = byteArrayOf(1, 2, 3))
        val b = conversationEntity(preview = byteArrayOf(1, 2, 3))
        val c = conversationEntity(preview = byteArrayOf(1, 2, 4))

        assertTrue(areConversationEntitiesEqual(a, b))
        assertFalse(areConversationEntitiesEqual(a, c))
    }

    @Test
    fun `typing updates perform zero extra cipher decrypt calls`() = runTest {
        var decryptCount = 0
        val cipher = object : ChatContentCipher {
            override suspend fun encrypt(
                accountId: String,
                conversationId: String,
                recordId: String,
                plaintext: String,
            ): ByteArray = plaintext.toByteArray()

            override suspend fun decrypt(
                accountId: String,
                conversationId: String,
                recordId: String,
                ciphertext: ByteArray,
            ): String {
                decryptCount++
                return String(ciphertext)
            }
        }

        val rowsFlow = MutableStateFlow(listOf(conversationEntity(preview = "سلام".toByteArray())))
        val typingFlow = MutableStateFlow<Map<String, Set<String>>>(emptyMap())

        val mapped = rowsFlow
            .distinctUntilChanged { prev, curr ->
                prev.size == curr.size && prev.indices.all { i -> areConversationEntitiesEqual(prev[i], curr[i]) }
            }
            .map { rows -> rows.map { it.toDomain(cipher) } }

        val combined = combine(mapped, typingFlow) { conversations, typingByConv ->
            conversations.map { conv ->
                val ids = typingByConv[conv.id].orEmpty()
                if (conv.typingUserIds == ids) conv else conv.copy(typingUserIds = ids)
            }
        }

        val emitted = mutableListOf<List<String>>()
        val collector = launch {
            combined.collect { list ->
                emitted += list.single().typingUserIds.toList()
            }
        }
        advanceUntilIdle()
        assertEquals(1, decryptCount)

        // Emit typing updates without changing conversation rows.
        typingFlow.value = mapOf("conv-1" to setOf("peer-1"))
        advanceUntilIdle()
        typingFlow.value = emptyMap()
        advanceUntilIdle()

        assertEquals(1, decryptCount)
        assertEquals(setOf("peer-1"), emitted[1].toSet())

        // Changing lastMessageCiphertext bytes must trigger exactly one new decrypt.
        rowsFlow.value = listOf(conversationEntity(preview = "خوبی؟".toByteArray()))
        advanceUntilIdle()
        assertEquals(2, decryptCount)
        collector.cancel()
        assertEquals("خوبی؟", combined.first().single().lastMessage)
    }

    private fun conversationEntity(preview: ByteArray?) = ConversationEntity(
        accountId = "acc-1",
        id = "conv-1",
        type = "PRIVATE",
        title = "مخاطب",
        avatarUrl = null,
        peerId = "peer-1",
        lastMessageCiphertext = preview,
        lastMessageAtEpochMillis = 1_000L,
        unreadCount = 0,
        isArchived = false,
        isPinned = false,
        isMuted = false,
        requestStatus = null,
        lastSyncedAtEpochMillis = 1_000L,
    )
}
