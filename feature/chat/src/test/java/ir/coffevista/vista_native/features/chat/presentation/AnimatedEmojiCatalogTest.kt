package ir.coffevista.vista_native.features.chat.presentation

import ir.coffevista.vista_native.features.chat.presentation.components.AnimatedEmojiCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimatedEmojiCatalogTest {
    @Test
    fun `heart resolves with and without variation selector`() {
        assertEquals(listOf("2764_fe0f", "2764"), AnimatedEmojiCatalog.candidateKeys("\u2764\uFE0F"))
    }

    @Test
    fun `supplementary plane emoji resolves to single codepoint`() {
        assertEquals(listOf("1f602"), AnimatedEmojiCatalog.candidateKeys("\uD83D\uDE02"))
    }

    @Test
    fun `flag emoji resolves to regional indicator pair`() {
        assertEquals(listOf("1f1ee_1f1f7"), AnimatedEmojiCatalog.candidateKeys("🇮🇷"))
    }

    @Test
    fun `skin tone modifier falls back to base emoji key`() {
        assertEquals(listOf("1f44d_1f3fd", "1f44d"), AnimatedEmojiCatalog.candidateKeys("👍🏽"))
    }

    @Test
    fun `zwj emoji strips variation selector in fallback key`() {
        assertEquals(
            listOf("2764_fe0f_200d_1f525", "2764_200d_1f525"),
            AnimatedEmojiCatalog.candidateKeys("❤️‍🔥"),
        )
    }

    @Test
    fun `keycap emoji resolves with and without variation selector`() {
        assertEquals(listOf("31_fe0f_20e3", "31_20e3"), AnimatedEmojiCatalog.candidateKeys("1️⃣"))
    }

    @Test
    fun `dice darts and bowling resolve deterministic outcome keys and flags`() {
        val index = setOf(
            "1f3b2", "1f3b2_1", "1f3b2_2", "1f3b2_3", "1f3b2_4", "1f3b2_5", "1f3b2_6",
            "1f3af", "1f3b3", "2764",
        )
        assertTrue(AnimatedEmojiCatalog.isOutcomeEmoji("🎲"))
        assertTrue(AnimatedEmojiCatalog.isOutcomeEmoji("🎯"))
        assertTrue(AnimatedEmojiCatalog.isOutcomeEmoji("🎳"))
        assertFalse(AnimatedEmojiCatalog.isOutcomeEmoji("❤️"))

        val resolved = AnimatedEmojiCatalog.resolveKey(index, "🎲", seedKey = "msg-42")
        assertTrue(resolved != null && resolved.startsWith("1f3b2_"))
        assertEquals(resolved, AnimatedEmojiCatalog.resolveKey(index, "🎲", seedKey = "msg-42"))
        assertEquals("1f3b2", AnimatedEmojiCatalog.resolveKey(index, "🎲", seedKey = ""))
        assertNull(AnimatedEmojiCatalog.resolveKey(index, "💦", seedKey = "msg-42"))
    }
}
