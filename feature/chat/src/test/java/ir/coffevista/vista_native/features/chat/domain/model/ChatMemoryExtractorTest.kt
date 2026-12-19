package ir.coffevista.vista_native.features.chat.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatMemoryExtractorTest {

    private fun textMessage(
        id: String,
        text: String,
        createdAt: Long = 1_000L,
        isMine: Boolean = false,
        deleted: Boolean = false,
    ): Message = Message(
        accountId = "acc-1",
        conversationId = "conv-1",
        clientId = id,
        serverId = id,
        senderId = if (isMine) "acc-1" else "peer-1",
        content = if (deleted) MessageContent.Deleted else MessageContent.Text(text),
        createdAtEpochMillis = createdAt,
        status = MessageStatus.SENT,
        isMine = isMine,
    )

    @Test
    fun `extracts valid Iranian bank cards with Persian digits and ignores invalid Luhn`() {
        val messages = listOf(
            textMessage("m1", "بزن به ۶۰۳۷ ۹۹۷۵ ۱۲۳۴ ۵۶۷۰ بانک ملی"),
            textMessage("m2", "کارت بلو: 6219-8619-0000-0018"),
            textMessage("m3", "کارت غلط: 6037997512345671"),
        )

        val items = ChatMemoryExtractor.extractFromMessages(messages, partnerTitle = "علی")
        val cards = items.filter { it.category == ChatMemoryCategory.BANK_CARD }

        assertEquals(2, cards.size)
        assertTrue(cards.any { it.primaryValue == "6037997512345670" && it.subtitle == "بانک ملی" })
        assertTrue(cards.any { it.primaryValue == "6219861900000018" && it.subtitle == "بلوبانک (سامان)" })
        assertFalse(cards.any { it.primaryValue == "6037997512345671" })
        // Ensure bank card digits are not falsely parsed as mobile phone numbers
        assertTrue(items.none { it.category == ChatMemoryCategory.PHONE })
    }

    @Test
    fun `extracts valid Mod-97 Iranian Sheba and rejects invalid check digit`() {
        val messages = listOf(
            textMessage("m1", "شبا: IR۷۰۰۱۷۰۰۰۰۰۰۰۲۰۱۲۳۴۵۶۷۸۹۰"),
            textMessage("m2", "شبا غلط: IR720170000000201234567890"),
        )

        val items = ChatMemoryExtractor.extractFromMessages(messages, partnerTitle = "سارا")
        val shebas = items.filter { it.category == ChatMemoryCategory.SHEBA }

        assertEquals(1, shebas.size)
        assertEquals("IR700170000000201234567890", shebas.first().primaryValue)
    }

    @Test
    fun `extracts phone numbers, postal codes, tracking codes, map links, and appointments`() {
        val messages = listOf(
            textMessage("m1", "شماره من +98 912 345 6789 هست، کد پستی: ۱۴۱۵۵-۶۳۱۱۱", createdAt = 2000L),
            textMessage("m2", "کد پیگیری مرسوله: 123456789012345678901234", createdAt = 3000L),
            textMessage("m3", "لوکیشن کافه: https://nshn.ir/ab12cd قرارمون فردا ساعت ۱۷:۳۰", createdAt = 4000L),
        )

        val items = ChatMemoryExtractor.extractFromMessages(messages, partnerTitle = "رضا")

        assertTrue(items.any { it.category == ChatMemoryCategory.PHONE && it.primaryValue == "09123456789" })
        assertTrue(items.any { it.category == ChatMemoryCategory.POSTAL_AND_TRACKING && it.primaryValue == "1415563111" })
        assertTrue(items.any { it.category == ChatMemoryCategory.POSTAL_AND_TRACKING && it.primaryValue == "123456789012345678901234" })
        assertTrue(items.any { it.category == ChatMemoryCategory.LOCATION_LINK && it.subtitle == "نقشه نشان" })
        assertTrue(items.any { it.category == ChatMemoryCategory.APPOINTMENT && it.primaryValue.contains("فردا") })
    }

    @Test
    fun `deduplicates repeated values keeping newest and excludes hidden or deleted messages`() {
        val messages = listOf(
            textMessage("m-old", "شماره: 09121112233", createdAt = 1000L),
            textMessage("m-new", "دوباره میفرستم ۰۹۱۲۱۱۱۲۲۳۳", createdAt = 5000L),
            textMessage("m-del", "09359998877", createdAt = 6000L, deleted = true),
            textMessage("m-json", """{"type":"gameInvite","matchId":"abc"}""", createdAt = 7000L),
        )

        val items = ChatMemoryExtractor.extractFromMessages(messages, partnerTitle = "نگار")
        assertEquals(1, items.size)
        assertEquals("m-new", items.first().messageStableKey)

        val afterHide = ChatMemoryExtractor.extractFromMessages(
            messages = messages,
            partnerTitle = "نگار",
            hiddenIds = setOf(items.first().id),
        )
        assertTrue(afterHide.isEmpty())
    }

    @Test
    fun `luhn helper and bin resolver behave strictly`() {
        assertTrue(ChatMemoryExtractor.isValidLuhn("6037997512345670"))
        assertFalse(ChatMemoryExtractor.isValidLuhn("6037997512345671"))
        assertNull(ChatMemoryExtractor.resolveIranianBankName("1234567890123456"))
    }
}
