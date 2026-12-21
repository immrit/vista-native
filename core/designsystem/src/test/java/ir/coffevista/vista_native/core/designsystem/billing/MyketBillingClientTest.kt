package ir.coffevista.vista_native.core.designsystem.billing

import java.security.KeyPairGenerator
import java.security.Signature
import java.util.Base64
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyketBillingClientTest {

    private fun generateRsaPair(keySize: Int = 2048): Pair<String, java.security.PrivateKey> {
        val generator = KeyPairGenerator.getInstance("RSA")
        generator.initialize(keySize)
        val pair = generator.generateKeyPair()
        val publicBase64 = Base64.getEncoder().encodeToString(pair.public.encoded)
        return publicBase64 to pair.private
    }

    private fun signPayload(
        privateKey: java.security.PrivateKey,
        algorithm: String,
        payload: String,
        urlSafe: Boolean = false,
    ): String {
        val signature = Signature.getInstance(algorithm)
        signature.initSign(privateKey)
        signature.update(payload.toByteArray(Charsets.UTF_8))
        val signed = signature.sign()
        return if (urlSafe) {
            Base64.getUrlEncoder().withoutPadding().encodeToString(signed)
        } else {
            Base64.getEncoder().encodeToString(signed)
        }
    }

    @Test
    fun verifySignature_acceptsValidSha1AndSha256RsaSignatures() {
        val (publicKeyB64, privateKey) = generateRsaPair()
        val purchaseJson = """{"orderId":"ord-1","packageName":"ir.coffevista.vista","productId":"vista_premium_monthly","purchaseState":0,"purchaseToken":"tok-1"}"""

        val sha1Sig = signPayload(privateKey, "SHA1withRSA", purchaseJson)
        val sha256Sig = signPayload(privateKey, "SHA256withRSA", purchaseJson)
        val sha384Sig = signPayload(privateKey, "SHA384withRSA", purchaseJson)
        val sha512Sig = signPayload(privateKey, "SHA512withRSA", purchaseJson)

        assertTrue(MyketBillingClient.isValidRsaPublicKey(publicKeyB64))
        assertTrue(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson, sha1Sig))
        assertTrue(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson, sha256Sig))
        assertTrue(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson, sha384Sig))
        assertTrue(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson, sha512Sig))
    }

    @Test
    fun verifySignature_acceptsUrlSafeBase64And1024BitRsaKeys() {
        val (publicKeyB64, privateKey) = generateRsaPair(keySize = 1024)
        var purchaseJson = ""
        var urlSafeSig = ""
        for (i in 0..100) {
            val candidateJson = """{"orderId":"ord-$i","packageName":"ir.coffevista.vista","productId":"coins_100","purchaseState":0,"token":"tok-url-safe-$i"}"""
            val candidateSig = signPayload(privateKey, "SHA1withRSA", candidateJson, urlSafe = true)
            if (candidateSig.contains('-') || candidateSig.contains('_')) {
                purchaseJson = candidateJson
                urlSafeSig = candidateSig
                break
            }
        }
        assertTrue("Expected URL-safe signature containing '-' or '_'", urlSafeSig.contains('-') || urlSafeSig.contains('_'))

        assertTrue(MyketBillingClient.isValidRsaPublicKey(publicKeyB64))
        assertTrue(MyketBillingClient.verifySignature(publicKeyB64, purchaseJson, urlSafeSig))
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

    @Test
    fun isValidRsaPublicKey_acceptsConfiguredMyketPanelPublicKeyFormat() {
        val panelPublicKey =
            "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDQ0vD07uNffK8SmEM7XFsPyNEJoqVlvCkLEXjpFCaZ3RFaFFxSthwaB8uocp5VEcAxiZPYAO39D0Nq+GvBbqF4lLuYUyL+cjc3snnFbJkv+WxEz8HFrdnz3I2smcXgQE0a3WrTRO9oNvEYMQKXY4GGIfX2z2fSF+tyCbFSrARjLQIDAQAB"
        assertTrue(MyketBillingClient.isValidRsaPublicKey(panelPublicKey))
    }

    @Test
    fun parsePurchaseJsonResult_rejectsInvalidSignatureAndEmptyDeveloperPayload() {
        val receiptWithPayload = """{"productId":"coins_100","packageName":"ir.coffevista.vista","purchaseState":0,"purchaseToken":"tok-ok","developerPayload":"user_abc"}"""
        val receiptEmptyPayload = """{"productId":"coins_100","packageName":"ir.coffevista.vista","purchaseState":0,"purchaseToken":"tok-ok","developerPayload":""}"""

        val unverified = MyketBillingClient.parsePurchaseJsonResult(
            purchaseData = receiptWithPayload,
            expectedSku = "coins_100",
            expectedDeveloperPayload = "user_abc",
            expectedPackageName = "ir.coffevista.vista",
            signatureVerified = false,
        )
        assertTrue(unverified is MyketActivityParseResult.Error)

        val missingPayload = MyketBillingClient.parsePurchaseJsonResult(
            purchaseData = receiptEmptyPayload,
            expectedSku = "coins_100",
            expectedDeveloperPayload = "user_abc",
            expectedPackageName = "ir.coffevista.vista",
            signatureVerified = true,
        )
        assertTrue(missingPayload is MyketActivityParseResult.Error)

        val valid = MyketBillingClient.parsePurchaseJsonResult(
            purchaseData = receiptWithPayload,
            expectedSku = "coins_100",
            expectedDeveloperPayload = "user_abc",
            expectedPackageName = "ir.coffevista.vista",
            signatureVerified = true,
        )
        assertTrue(valid is MyketActivityParseResult.Success)
    }
}
