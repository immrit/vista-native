package ir.coffevista.vista_native.core.database.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.security.KeyStore

@RunWith(AndroidJUnit4::class)
class DatabaseFieldCipherAndroidTest {

    @Test
    fun encryptsAndDecryptsUsingRealAndroidKeyStoreWithoutCallerIvFailure() {
        val phone = "09123456789"
        val email = "test@coffevista.ir"
        val scope = "profile|test-user-1"

        val encryptedPhone = DatabaseFieldCipher.encryptOrNull(phone, scope)
        val encryptedEmail = DatabaseFieldCipher.encryptOrNull(email, scope)

        assertNotNull(encryptedPhone)
        assertNotNull(encryptedEmail)
        assertTrue(encryptedPhone!!.startsWith(DatabaseFieldCipher.PREFIX))
        assertTrue(encryptedEmail!!.startsWith(DatabaseFieldCipher.PREFIX))
        assertNotEquals(phone, encryptedPhone)
        assertNotEquals(email, encryptedEmail)

        // Confirm the encryption actually used a real AndroidKeyStore key, not an in-memory fallback.
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        assertTrue(ks.containsAlias("vista_room_field_key_v1"))

        assertEquals(phone, DatabaseFieldCipher.decryptOrNull(encryptedPhone, scope))
        assertEquals(email, DatabaseFieldCipher.decryptOrNull(encryptedEmail, scope))
        assertEquals("", DatabaseFieldCipher.decryptOrNull(encryptedPhone, "profile|other-user"))
    }
}
