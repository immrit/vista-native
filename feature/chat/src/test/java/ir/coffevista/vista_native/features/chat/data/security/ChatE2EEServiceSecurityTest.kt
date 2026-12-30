package ir.coffevista.vista_native.features.chat.data.security

import ir.coffevista.vista_native.core.security.FlutterSecureValue
import java.security.SecureRandom
import java.util.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatE2EEServiceSecurityTest {

    @Test
    fun `x25519 matches rfc 7748 test vector and masks msb bit`() {
        val aliceScalar = hexToBytes("a546e36bf0527c9d3b16154b82465edd62144c0ac1fc5a18506a2244ba449ac4")
        val bobU = hexToBytes("e6db6867583030db3594c1a424b15f7c726624ec26b3353b10a903a6d0ab1c4c")
        val expected = hexToBytes("c3da55379de9c6908e94ea4df28d084f32eccf03491c71f754b4075577a28552")

        val shared = X25519.scalarMult(aliceScalar, bobU)
        assertArrayEquals(expected, shared)

        // RFC 7748 Section 5: most significant bit of u-coordinate must be masked out.
        val bobUWithMsbSet = bobU.copyOf().also { it[31] = (it[31].toInt() or 0x80).toByte() }
        val sharedMsb = X25519.scalarMult(aliceScalar, bobUWithMsbSet)
        assertArrayEquals(expected, sharedMsb)
    }

    @Test(expected = SecurityException::class)
    fun `v4 encryption rejects low order all zero peer public key`() {
        val alicePriv = generateRandomClampedScalar(SecureRandom())
        val zeroPeerPub = ByteArray(32)
        encryptV4Payload(
            plainText = "should fail",
            myPrivateKey = alicePriv,
            peerPublicKey = zeroPeerPub,
            conversationId = "conv-1",
            senderId = "user-a",
            messageId = "msg-1",
        )
    }

    @Test
    fun `ed25519 prekey signature binds signed prekey and rejects tampering`() {
        val kp = Ed25519Crypto.generateKeyPair(SecureRandom())
        val spkPub = Base64.getEncoder().encodeToString(ByteArray(32) { 7 })
        val msg = "VISTA-E2EE-SPK-V1:$spkPub".toByteArray(Charsets.UTF_8)
        val sig = Ed25519Crypto.sign(kp.seed, msg)

        assertTrue(Ed25519Crypto.verify(kp.publicKey, msg, sig))
        val tamperedMsg = "VISTA-E2EE-SPK-V1:${Base64.getEncoder().encodeToString(ByteArray(32) { 8 })}".toByteArray(Charsets.UTF_8)
        assertFalse(Ed25519Crypto.verify(kp.publicKey, tamperedMsg, sig))
    }

    @Test
    fun `v4 envelope supports peer decryption and sender self decryption and rejects field mismatch`() {
        val rng = SecureRandom()
        val alicePriv = generateRandomClampedScalar(rng)
        val alicePub = X25519.scalarMultBase(alicePriv)
        val bobPriv = generateRandomClampedScalar(rng)
        val bobPub = X25519.scalarMultBase(bobPriv)

        val ciphertext = encryptV4Payload(
            plainText = "hello secret world",
            myPrivateKey = alicePriv,
            peerPublicKey = bobPub,
            conversationId = "conv-secret-1",
            senderId = "alice",
            messageId = "msg-42",
            field = "reply",
            secureRandom = rng,
        )
        assertTrue(ciphertext.startsWith(ChatE2EEService.PREFIX_V4))

        val decryptedByPeer = decryptV4Payload(
            encrypted = ciphertext,
            myPrivateKey = bobPriv,
            peerPublicKey = alicePub,
            conversationId = "conv-secret-1",
            senderId = "alice",
            messageId = "msg-42",
            isMine = false,
            field = "reply",
        )
        assertEquals("hello secret world", decryptedByPeer)

        val decryptedBySender = decryptV4Payload(
            encrypted = ciphertext,
            myPrivateKey = alicePriv,
            peerPublicKey = bobPub,
            conversationId = "conv-secret-1",
            senderId = "alice",
            messageId = "msg-42",
            isMine = true,
            field = "reply",
        )
        assertEquals("hello secret world", decryptedBySender)

        val wrongFieldResult = runCatching {
            decryptV4Payload(
                encrypted = ciphertext,
                myPrivateKey = bobPriv,
                peerPublicKey = alicePub,
                conversationId = "conv-secret-1",
                senderId = "alice",
                messageId = "msg-42",
                isMine = false,
                field = "content",
            )
        }
        assertTrue(wrongFieldResult.isFailure)
    }

    @Test
    fun `v5 ratcheted envelope supports forward secrecy, opk consumption, out-of-order window, and no self wrap`() {
        val rng = SecureRandom()
        val alicePriv = generateRandomClampedScalar(rng)
        val alicePub = X25519.scalarMultBase(alicePriv)
        val bobPriv = generateRandomClampedScalar(rng)
        val bobPub = X25519.scalarMultBase(bobPriv)
        val bobSpkId = 1001L
        val bobSpkPriv = generateRandomClampedScalar(rng)
        val bobSpkPub = X25519.scalarMultBase(bobSpkPriv)
        val bobOpkId = 2002L
        val bobOpkPriv = generateRandomClampedScalar(rng)
        val bobOpkPub = X25519.scalarMultBase(bobOpkPriv)

        val aliceState = initRatchetStateV5(alicePriv, bobPub).apply {
            peerSpkId = bobSpkId
            peerSpkPublicKey = bobSpkPub
            peerOpkId = bobOpkId
            peerOpkPublicKey = bobOpkPub
        }
        val bobState = initRatchetStateV5(bobPriv, alicePub)

        val initialSendChain = aliceState.sendChainKey.copyOf()
        val msg0 = encryptV5Payload(
            plainText = "first ratchet msg",
            myPrivateKey = alicePriv,
            peerPublicKey = bobPub,
            state = aliceState,
            conversationId = "conv-v5",
            senderId = "alice",
            messageId = "m-0",
            secureRandom = rng,
        )
        assertTrue(msg0.startsWith(ChatE2EEService.PREFIX_V5))
        // Chain key must have ratcheted forward and overwritten previous state
        assertFalse(initialSendChain.contentEquals(aliceState.sendChainKey))
        // Clear transient OPK on sender side after message 0
        aliceState.peerOpkId = 0L
        aliceState.peerOpkPublicKey = null

        val msg1 = encryptV5Payload(
            plainText = "second ratchet msg",
            myPrivateKey = alicePriv,
            peerPublicKey = bobPub,
            state = aliceState,
            conversationId = "conv-v5",
            senderId = "alice",
            messageId = "m-1",
            secureRandom = rng,
        )
        val msg2 = encryptV5Payload(
            plainText = "third out-of-order",
            myPrivateKey = alicePriv,
            peerPublicKey = bobPub,
            state = aliceState,
            conversationId = "conv-v5",
            senderId = "alice",
            messageId = "m-2",
            secureRandom = rng,
        )

        var opkConsumedCount = 0
        var opkAvailable = true
        val bobDecrypt: (String, String) -> String = { env, msgId ->
            decryptV5Payload(
                encrypted = env,
                myPrivateKey = bobPriv,
                peerPublicKey = alicePub,
                state = bobState,
                conversationId = "conv-v5",
                senderId = "alice",
                messageId = msgId,
                spkPrivateLookup = { id -> if (id == bobSpkId) bobSpkPriv.copyOf() else null },
                opkPrivateLookup = { id -> if (id == bobOpkId && opkAvailable) bobOpkPriv.copyOf() else null },
                onOpkConsumed = { id ->
                    if (id == bobOpkId) {
                        opkAvailable = false
                        opkConsumedCount++
                    }
                },
            )
        }

        // Bob receives msg0 -> OPK consumed once, step 0 passes
        assertEquals("first ratchet msg", bobDecrypt(msg0, "m-0"))
        assertEquals(1, opkConsumedCount)
        assertFalse(opkAvailable)

        // Replay of msg0 fails because step=0 key and OPK were consumed
        assertTrue(runCatching { bobDecrypt(msg0, "m-0") }.isFailure)

        // Receive msg2 before msg1 (out-of-order skipped key cached)
        assertEquals("third out-of-order", bobDecrypt(msg2, "m-2"))
        assertEquals("second ratchet msg", bobDecrypt(msg1, "m-1"))
        // Replay of skipped msg1 fails
        assertTrue(runCatching { bobDecrypt(msg1, "m-1") }.isFailure)

        // Tampered AAD rejected
        assertTrue(runCatching {
            decryptV5Payload(
                encrypted = msg2,
                myPrivateKey = bobPriv,
                peerPublicKey = alicePub,
                state = initRatchetStateV5(bobPriv, alicePub),
                conversationId = "conv-wrong",
                senderId = "alice",
                messageId = "m-2",
            )
        }.isFailure)

        // State serialization round-trip preserves step counters
        val encoded = encodeRatchetState(aliceState)
        val decoded = decodeRatchetState(encoded)
        assertEquals(aliceState.sendStep, decoded.sendStep)
        assertArrayEquals(aliceState.sendChainKey, decoded.sendChainKey)
    }

    @Test
    fun `canonical safety number is symmetric and produces 8 five-digit groups`() {
        val rng = SecureRandom()
        val k1 = X25519.scalarMultBase(generateRandomClampedScalar(rng))
        val k2 = X25519.scalarMultBase(generateRandomClampedScalar(rng))
        val s12 = computeCanonicalSafetyNumber(k1, k2)
        val s21 = computeCanonicalSafetyNumber(k2, k1)
        assertEquals(s12, s21)
        val groups = s12.trim().split(Regex("\\s+"))
        assertEquals(8, groups.size)
        assertTrue(groups.all { it.length == 5 && it.all(Char::isDigit) })
    }

    @Test
    fun `parseGcmEnvelope enforces nonce 12-16, mac 16, and exact bounds`() {
        val valid = byteArrayOf(12) + ByteArray(12) { 1 } + byteArrayOf(16) + ByteArray(16) { 2 } + byteArrayOf(3, 4)
        val parsed = parseGcmEnvelope(valid, saltLength = 0, allowEmptyCipherText = false)
        assertEquals(12, parsed.nonce.size)
        assertEquals(16, parsed.mac.size)
        assertEquals(2, parsed.cipherText.size)

        val badMac = byteArrayOf(12) + ByteArray(12) + byteArrayOf(12) + ByteArray(12) + byteArrayOf(1)
        assertTrue(runCatching { parseGcmEnvelope(badMac, saltLength = 0) }.isFailure)

        val badNonce = byteArrayOf(250.toByte()) + ByteArray(12) + byteArrayOf(16) + ByteArray(16) + byteArrayOf(1)
        assertTrue(runCatching { parseGcmEnvelope(badNonce, saltLength = 0) }.isFailure)

        val emptyCipher = byteArrayOf(12) + ByteArray(12) + byteArrayOf(16) + ByteArray(16)
        assertTrue(runCatching { parseGcmEnvelope(emptyCipher, saltLength = 0, allowEmptyCipherText = false) }.isFailure)
    }

    @Test
    fun `decryptChaCha20Poly1305 fails cleanly on API below 28`() {
        val res = runCatching {
            decryptChaCha20Poly1305(ByteArray(40), ByteArray(32) { 1 }, sdkInt = 27)
        }
        assertTrue(res.exceptionOrNull() is UnsupportedOperationException)
    }

    @Test
    fun `shouldClearAccountKey matches exact account-scoped keys only`() {
        assertTrue(shouldClearAccountKey("e2e_priv_enc_u1", "u1"))
        assertTrue(shouldClearAccountKey("e2e_v5_ratchet_u1_conv9", "u1"))
        assertTrue(shouldClearAccountKey("group_sender_key_enc_g1_u1", "u1"))
        assertFalse(shouldClearAccountKey("e2e_priv_enc_u10", "u1"))
        assertFalse(shouldClearAccountKey("e2e_v5_ratchet_u10_conv9", "u1"))
        assertFalse(shouldClearAccountKey("global_pref_u1_misc", "u1"))
        assertFalse(shouldClearAccountKey("e2e_priv_enc_u1", ""))
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        return ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    @Test
    fun `getOrGenerateMySenderKey fails closed when encrypted key exists but decrypt fails transiently`() {
        val prefs = InMemoryPrefs()
        prefs.edit().putString("group_sender_key_enc_g1_u1", "encrypted-blob").commit()
        val failingCipher = object : ScopedSecretCipher {
            override fun encrypt(aad: ByteArray, plain: ByteArray): String = "enc"
            override fun decrypt(aad: ByteArray, encoded: String): ByteArray =
                throw IllegalStateException("transient keystore error")
        }
        val svc = ChatE2EEService(prefs = prefs, secretCipher = failingCipher)
        val res = runCatching { svc.getOrGenerateMySenderKey("g1", "u1") }
        assertTrue(res.exceptionOrNull() is IllegalStateException)
        assertEquals("encrypted-blob", prefs.getString("group_sender_key_enc_g1_u1", null))
    }

    @Test
    fun `getOrGenerateKeyPair fails closed when FlutterSecureStorage reports Unavailable`() {
        val prefs = InMemoryPrefs()
        val cipher = object : ScopedSecretCipher {
            override fun encrypt(aad: ByteArray, plain: ByteArray): String = "enc"
            override fun decrypt(aad: ByteArray, encoded: String): ByteArray = plainStub()
            private fun plainStub(): ByteArray = ByteArray(32)
        }
        val svc = ChatE2EEService(
            prefs = prefs,
            secretCipher = cipher,
            flutterReader = { FlutterSecureValue.Unavailable },
        )
        val res = runCatching { svc.getOrGenerateKeyPair("u1") }
        assertTrue(res.exceptionOrNull() is IllegalStateException)
        assertEquals(null, prefs.getString("e2e_pub_u1", null))
    }

    @Test
    fun `decryptMessage handles malformed e2ee v1 legacy payload safely without throwing`() {
        val prefs = InMemoryPrefs()
        val svc = ChatE2EEService(
            prefs = prefs,
            secretCipher = object : ScopedSecretCipher {
                override fun encrypt(aad: ByteArray, plaintext: ByteArray): String =
                    Base64.getEncoder().encodeToString(plaintext)
                override fun decrypt(aad: ByteArray, encoded: String): ByteArray =
                    Base64.getDecoder().decode(encoded)
            },
            base64Codec = JvmBase64Codec,
        )
        val secret = ByteArray(32) { 0x42 }
        val badLegacy = "e2ee:v1:!!!not-valid-base64!!!"
        val result = svc.decryptMessage(badLegacy, secret)
        assertEquals(badLegacy, result)
    }
}

private class InMemoryPrefs : android.content.SharedPreferences {
    private val map = linkedMapOf<String, Any?>()
    override fun getAll(): MutableMap<String, *> = map.toMutableMap()
    override fun getString(key: String?, defValue: String?): String? = map[key] as? String ?: defValue
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? =
        @Suppress("UNCHECKED_CAST") (map[key] as? MutableSet<String> ?: defValues)
    override fun getInt(key: String?, defValue: Int): Int = map[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = map[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = map[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = map[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = map.containsKey(key)
    override fun edit(): android.content.SharedPreferences.Editor = object : android.content.SharedPreferences.Editor {
        private val pending = linkedMapOf<String, Any?>()
        private var clearAll = false
        override fun putString(key: String?, value: String?) = apply { if (key != null) pending[key] = value }
        override fun putStringSet(key: String?, values: MutableSet<String>?) = apply { if (key != null) pending[key] = values }
        override fun putInt(key: String?, value: Int) = apply { if (key != null) pending[key] = value }
        override fun putLong(key: String?, value: Long) = apply { if (key != null) pending[key] = value }
        override fun putFloat(key: String?, value: Float) = apply { if (key != null) pending[key] = value }
        override fun putBoolean(key: String?, value: Boolean) = apply { if (key != null) pending[key] = value }
        override fun remove(key: String?) = apply { if (key != null) pending[key] = null }
        override fun clear() = apply { clearAll = true }
        override fun commit(): Boolean {
            if (clearAll) map.clear()
            pending.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
            return true
        }
        override fun apply() { commit() }
    }
    override fun registerOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
    override fun unregisterOnSharedPreferenceChangeListener(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
}
