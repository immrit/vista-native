package ir.coffevista.vista_native.features.chat.data.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import java.security.SecureRandom

/**
 * نگهداری امن کلید خصوصی امضای دیجیتال (Ed25519) هر کاربر برای قول‌نامه‌های چت.
 * سید ۳۲ بایتی با رمزنگاری AES-256-GCM مبتنی بر Android Keystore رمزگذاری و ذخیره می‌شود
 * و هرگز به صورت متن خام از دستگاه خارج نمی‌شود.
 */
class ContractIdentityStore(
    context: Context,
    private val cipher: AndroidKeystoreChatContentCipher = AndroidKeystoreChatContentCipher(),
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    suspend fun getOrCreateKeyPair(accountId: String): Ed25519Crypto.SigningKeyPair {
        val seedB64 = prefs.getString(seedKey(accountId), null)
        val pubB64 = prefs.getString(pubKey(accountId), null)
        if (!seedB64.isNullOrBlank()) {
            val decrypted = runCatching {
                val ciphertext = Base64.decode(seedB64, Base64.NO_WRAP)
                val hexSeed = cipher.decrypt(accountId, SCOPE, accountId, ciphertext)
                Base64.decode(hexSeed, Base64.NO_WRAP)
            }.getOrNull()
            if (decrypted != null && decrypted.size == 32) {
                val derivedPub = Ed25519Crypto.derivePublicKey(decrypted)
                val storedPub = runCatching { Base64.decode(pubB64.orEmpty(), Base64.NO_WRAP) }.getOrNull()
                if (storedPub == null || !storedPub.contentEquals(derivedPub)) {
                    prefs.edit()
                        .putString(pubKey(accountId), Base64.encodeToString(derivedPub, Base64.NO_WRAP))
                        .apply()
                }
                return Ed25519Crypto.SigningKeyPair(seed = decrypted, publicKey = derivedPub)
            }
        }

        val generated = Ed25519Crypto.generateKeyPair(SecureRandom())
        val seedEncoded = Base64.encodeToString(generated.seed, Base64.NO_WRAP)
        val encryptedSeed = cipher.encrypt(accountId, SCOPE, accountId, seedEncoded)
        prefs.edit()
            .putString(seedKey(accountId), Base64.encodeToString(encryptedSeed, Base64.NO_WRAP))
            .putString(pubKey(accountId), Base64.encodeToString(generated.publicKey, Base64.NO_WRAP))
            .apply()
        return generated
    }

    private fun seedKey(accountId: String) = "seal_seed_$accountId"
    private fun pubKey(accountId: String) = "seal_pub_$accountId"

    private companion object {
        const val PREFS_NAME = "vista_seal_identity"
        const val SCOPE = "vista_seal_ed25519"
    }
}
