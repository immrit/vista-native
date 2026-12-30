package ir.coffevista.vista_native.core.database.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.SecureRandom
import java.security.Security
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts sensitive Room columns at rest using an Android Keystore AES-256-GCM key.
 * On host JVM unit tests where AndroidKeyStore is absent, falls back strictly in-memory
 * to an ephemeral AES-256 key so entity/repository tests exercise real authenticated encryption.
 */
object DatabaseFieldCipher {
    const val PREFIX = "VDB1:"
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "vista_room_field_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private val secureRandom = SecureRandom()
    @Volatile
    private var jvmFallbackKey: SecretKey? = null

    fun encrypt(plainText: String, scope: String = "room"): String {
        if (plainText.isEmpty()) return plainText
        if (plainText.startsWith(PREFIX)) return plainText
        return encryptWithKey(resolveKey(), plainText, scope)
    }

    private fun encryptWithKey(key: SecretKey, plainText: String, scope: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        // Let AndroidKeyStore generate the random IV; caller-provided IVs fail when
        // KeyGenParameterSpec enforces randomized encryption.
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD("vista-room-field-v1|$scope".toByteArray(Charsets.UTF_8))
        val cipherAndTag = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val iv = cipher.iv
        require(iv != null && iv.size in 12..16) { "Invalid cipher IV" }
        val out = ByteBuffer.allocate(1 + iv.size + cipherAndTag.size)
            .put(iv.size.toByte())
            .put(iv)
            .put(cipherAndTag)
            .array()
        return PREFIX + Base64.getEncoder().encodeToString(out)
    }

    fun decrypt(stored: String, scope: String = "room"): String {
        if (stored.isEmpty()) return stored
        if (!stored.startsWith(PREFIX)) {
            // Legacy unencrypted row prior to field encryption rollout
            return stored
        }
        return try {
            val raw = Base64.getDecoder().decode(stored.removePrefix(PREFIX))
            val buf = ByteBuffer.wrap(raw)
            require(buf.remaining() > 2) { "Malformed VDB1 field" }
            val ivSize = buf.get().toInt() and 0xFF
            require(ivSize in 12..16 && buf.remaining() > ivSize + 16) { "Invalid VDB1 IV" }
            val iv = ByteArray(ivSize).also(buf::get)
            val cipherAndTag = ByteArray(buf.remaining()).also(buf::get)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, resolveKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD("vista-room-field-v1|$scope".toByteArray(Charsets.UTF_8))
            String(cipher.doFinal(cipherAndTag), Charsets.UTF_8)
        } catch (_: AEADBadTagException) {
            ""
        } catch (_: IllegalArgumentException) {
            ""
        } catch (_: KeyPermanentlyInvalidatedException) {
            ""
        }
    }

    fun encryptOrNull(value: String?, scope: String = "room"): String? {
        val clean = value ?: return null
        return if (clean.isEmpty()) clean else encrypt(clean, scope)
    }

    fun decryptOrNull(value: String?, scope: String = "room"): String? {
        val clean = value ?: return null
        return if (clean.isEmpty()) clean else decrypt(clean, scope)
    }

    @Synchronized
    private fun resolveKey(): SecretKey =
        resolveKeyForProvider(
            androidKeystorePresent = Security.getProvider(KEYSTORE_PROVIDER) != null,
            keyStoreSupplier = ::loadOrGenerateAndroidKey,
        )

    internal fun resolveKeyForProvider(
        androidKeystorePresent: Boolean,
        keyStoreSupplier: () -> SecretKey,
    ): SecretKey {
        // Fallback strictly when the AndroidKeyStore provider itself is absent (host JVM tests).
        // When AndroidKeyStore is present, NEVER fall back to an ephemeral key or delete existing keys.
        if (!androidKeystorePresent) {
            return fallbackKey()
        }
        return keyStoreSupplier()
    }

    private fun loadOrGenerateAndroidKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        if (ks.containsAlias(KEY_ALIAS)) {
            val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            throw IllegalStateException("AndroidKeyStore alias $KEY_ALIAS exists but did not yield a SecretKey")
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build(),
        )
        return generator.generateKey()
    }

    @Synchronized
    private fun fallbackKey(): SecretKey =
        jvmFallbackKey ?: SecretKeySpec(ByteArray(32).also(secureRandom::nextBytes), "AES").also {
            jvmFallbackKey = it
        }
}
