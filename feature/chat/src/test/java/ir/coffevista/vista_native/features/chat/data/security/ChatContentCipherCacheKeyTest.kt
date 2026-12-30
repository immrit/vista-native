package ir.coffevista.vista_native.features.chat.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatContentCipherCacheKeyTest {
    @Test
    fun `cache key uses sha256 digest and unambiguous length prefixes`() {
        // Two byte arrays with identical 32-bit String/ByteArray polynomial hash collision pattern:
        // "Aa" and "BB" have identical JVM hashCode (2112).
        val ct1 = "Aa".toByteArray(Charsets.UTF_8)
        val ct2 = "BB".toByteArray(Charsets.UTF_8)
        assertEquals(ct1.contentHashCode(), ct2.contentHashCode())

        val k1 = buildChatCipherCacheKey("u1", "c1", "m1", ct1)
        val k2 = buildChatCipherCacheKey("u1", "c1", "m1", ct2)
        assertNotEquals("Different ciphertexts with same 32-bit hashCode must not collide", k1, k2)
        assertTrue(k1.endsWith("|") || k1.substringAfterLast('|').length == 64)

        // Colon boundary ambiguity check
        val amb1 = buildChatCipherCacheKey("a:b", "c", "r1", ct1)
        val amb2 = buildChatCipherCacheKey("a", "b:c", "r1", ct1)
        assertNotEquals("Length-prefixed keys must prevent separator ambiguity", amb1, amb2)
    }
}
