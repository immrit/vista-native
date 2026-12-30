package ir.coffevista.vista_native.core.database.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DatabaseFieldCipherTest {

    @Test
    fun `encrypts and decrypts sensitive room columns with VDB1 prefix and scope AAD`() {
        val secretEmail = "alice@cafevista.ir"
        val enc1 = DatabaseFieldCipher.encrypt(secretEmail, "profile|u1")
        val enc2 = DatabaseFieldCipher.encrypt(secretEmail, "profile|u1")

        assertTrue(enc1.startsWith(DatabaseFieldCipher.PREFIX))
        assertNotEquals(secretEmail, enc1)
        assertNotEquals(enc1, enc2) // randomized IV per encryption
        assertEquals(secretEmail, DatabaseFieldCipher.decrypt(enc1, "profile|u1"))

        // Wrong scope AAD must not return plaintext
        assertEquals("", DatabaseFieldCipher.decrypt(enc1, "profile|u2"))
    }

    @Test
    fun `gracefully reads legacy plaintext rows and handles nulls`() {
        assertNull(DatabaseFieldCipher.encryptOrNull(null, "profile|u1"))
        assertNull(DatabaseFieldCipher.decryptOrNull(null, "profile|u1"))
        assertEquals("legacy query", DatabaseFieldCipher.decrypt("legacy query", "search|u1"))
    }

    @Test
    fun `encrypts and decrypts phone number with cipher-generated 12-byte IV`() {
        val phone = "09123456789"
        val enc = DatabaseFieldCipher.encryptOrNull(phone, "profile|u1")!!

        assertTrue(enc.startsWith(DatabaseFieldCipher.PREFIX))
        val raw = java.util.Base64.getDecoder().decode(enc.removePrefix(DatabaseFieldCipher.PREFIX))
        assertEquals(12, raw[0].toInt() and 0xFF)
        assertEquals(phone, DatabaseFieldCipher.decryptOrNull(enc, "profile|u1"))
    }

    @Test
    fun `resolveKeyForProvider only falls back when AndroidKeyStore provider is absent`() {
        var supplierCalled = false
        val fallback = DatabaseFieldCipher.resolveKeyForProvider(
            androidKeystorePresent = false,
            keyStoreSupplier = {
                supplierCalled = true
                error("should not be called")
            },
        )
        assertEquals("AES", fallback.algorithm)
        assertEquals(false, supplierCalled)

        var threw = false
        try {
            DatabaseFieldCipher.resolveKeyForProvider(
                androidKeystorePresent = true,
                keyStoreSupplier = { throw IllegalStateException("transient keystore error") },
            )
        } catch (e: IllegalStateException) {
            threw = e.message == "transient keystore error"
        }
        assertTrue("Transient AndroidKeyStore failure must propagate instead of falling back", threw)
    }

    @Test
    fun `tampered corrupt and truncated VDB1 payloads fail closed to empty string`() {
        val enc = DatabaseFieldCipher.encrypt("secret value", "profile|u1")
        val raw = java.util.Base64.getDecoder().decode(enc.removePrefix(DatabaseFieldCipher.PREFIX))
        raw[raw.lastIndex] = (raw[raw.lastIndex].toInt() xor 0xFF).toByte()
        val tampered = DatabaseFieldCipher.PREFIX + java.util.Base64.getEncoder().encodeToString(raw)

        assertEquals("", DatabaseFieldCipher.decrypt(tampered, "profile|u1"))
        assertEquals("", DatabaseFieldCipher.decrypt("${DatabaseFieldCipher.PREFIX}!!!invalid-b64!!!", "profile|u1"))
        val invalidIv = DatabaseFieldCipher.PREFIX + java.util.Base64.getEncoder().encodeToString(byteArrayOf(3, 1, 2, 3))
        assertEquals("", DatabaseFieldCipher.decrypt(invalidIv, "profile|u1"))
    }
}
