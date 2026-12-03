package ir.coffevista.vista_native.core.designsystem.billing

import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyketBillingClientTest {

    private fun generateRsaPair(): Pair<String, java.security.PrivateKey> {
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(2048)
        val pair = generator.generateKeyPair()
        val publicBase64 = Base64.getEncoder().encodeToString(pair.public.encoded)
        return publicBase64 to pair.private
    }

    private fun signPayload(
        privateKey: java.security.PrivateKey,
        algorithm: String,
        payload: String,
    ): String {
        val signature = Signature.getInstance(algorithm)
        signature.initSign(privateKey)
        signature.update(payload.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(signature.sign())
    }

    @Test
    fun verifySignature_acceptsValidSha1AndSha256RsaSignatures() {
        val (publicKeyB64, privateKey) = generateRsaPair()
        val purchaseJson = """{"orderId":"ord-1","packageName":"ir.coffevista.vista","productId":"vista_premium_monthly","purchaseState":0,"purchaseToken":"tok-1"}"""

        val sha1Sig = signPayload(privateKey, "SHA1withRSA", purchaseJson)
        val sha256Sig = signPayload(privateKey, "SHA256withRSA", purchaseJson)

        assertTrue(MyketBillingClient.isValidRsaPublicKey(publicKeyB64))
        assertTrue(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson, sha1Sig))
        assertTrue(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson, sha256Sig))
    }

    @Test
    fun verifySignature_acceptsPemWrappedAndWhitespacePublicKey() {
        val (publicKeyB64, privateKey) = generateRsaPair()
        val pemKey = "-----BEGIN PUBLIC KEY-----\n${publicKeyB64.chunked(64).joinToString("\n")}\n-----END PUBLIC KEY-----"
        val purchaseJson = """{"productId":"coins_100","purchaseToken":"tok-2"}"""
        val sig = signPayload(privateKey, "SHA1withRSA", purchaseJson)

        assertTrue(MyketBillingClient.isValidRsaPublicKey(pemKey))
        assertTrue(MyketBillingClient.verifySignature(pemKey, purchaseJson, sig))
    }

    @Test
    fun verifySignature_rejectsUuidAccessTokenAndTamperedPayload() {
        val (publicKeyB64, privateKey) = generateRsaPair()
        val purchaseJson = """{"productId":"vista_premium_monthly","purchaseToken":"tok-3"}"""
        val sig = signPayload(privateKey, "SHA1withRSA", purchaseJson)

        val uuidLikeAccessToken = "5733aefe-49ec-4648-bd9f-c981e073c02f"
        assertFalse(MyketBillingClient.isValidRsaPublicKey(uuidLikeAccessToken))
        assertFalse(MyketBillingClient.verifySignature(uuidLikeAccessToken, purchaseJson, sig))
        assertFalse(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson.replace("tok-3", "tok-9"), sig))
        assertFalse(MyketBillingClient.verifySignature("", purchaseJson, sig))
    }
}
