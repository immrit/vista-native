package ir.coffevista.vista_native.features.chat

import ir.coffevista.vista_native.features.chat.data.local.MessageEntity
import ir.coffevista.vista_native.features.chat.data.repository.areMessageEntitiesEqual
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveMessagesDiffTest {

    @Test
    fun `equal byte arrays with distinct references return true`() {
        val old = baseEntity(
            contentCiphertext = byteArrayOf(1, 2, 3, 4),
            replyToContentCiphertext = byteArrayOf(9, 8, 7),
        )
        val new = baseEntity(
            contentCiphertext = byteArrayOf(1, 2, 3, 4),
            replyToContentCiphertext = byteArrayOf(9, 8, 7),
        )
        assertTrue(areMessageEntitiesEqual(old, new))
    }

    @Test
    fun `changed contentCiphertext returns false`() {
        val old = baseEntity(contentCiphertext = byteArrayOf(1, 2, 3, 4))
        val new = baseEntity(contentCiphertext = byteArrayOf(1, 2, 3, 5))
        assertFalse(areMessageEntitiesEqual(old, new))
    }

    @Test
    fun `changed non-null replyToContentCiphertext returns false`() {
        val old = baseEntity(replyToContentCiphertext = byteArrayOf(9, 8, 7))
        val new = baseEntity(replyToContentCiphertext = byteArrayOf(9, 8, 6))
        assertFalse(areMessageEntitiesEqual(old, new))
    }

    @Test
    fun `null to non-null replyToContentCiphertext returns false`() {
        val old = baseEntity(replyToContentCiphertext = null)
        val new = baseEntity(replyToContentCiphertext = byteArrayOf(1))
        assertFalse(areMessageEntitiesEqual(old, new))
    }

    @Test
    fun `scalar field mutations return false`() {
        val base = baseEntity(replyToContentCiphertext = byteArrayOf(5, 6))
        val statusChanged = base.copy(status = "READ", replyToContentCiphertext = byteArrayOf(5, 6))
        val pinChanged = base.copy(isPinned = true, replyToContentCiphertext = byteArrayOf(5, 6))
        val deletedChanged = base.copy(deletedAtEpochMillis = 999L, replyToContentCiphertext = byteArrayOf(5, 6))

        assertFalse(areMessageEntitiesEqual(base, statusChanged))
        assertFalse(areMessageEntitiesEqual(base, pinChanged))
        assertFalse(areMessageEntitiesEqual(base, deletedChanged))
    }

    private fun baseEntity(
        contentCiphertext: ByteArray = byteArrayOf(1, 2, 3),
        replyToContentCiphertext: ByteArray? = null,
    ) = MessageEntity(
        accountId = "acc-1",
        conversationId = "conv-1",
        clientId = "client-1",
        serverId = "srv-1",
        senderId = "user-1",
        contentCiphertext = contentCiphertext,
        contentKind = "text",
        createdAtEpochMillis = 1_000L,
        editedAtEpochMillis = null,
        deletedAtEpochMillis = null,
        status = "SENT",
        replyToMessageId = if (replyToContentCiphertext != null) "srv-0" else null,
        replyToContentCiphertext = replyToContentCiphertext,
        isMine = true,
        lastMutationAtEpochMillis = 1_000L,
    )
}
