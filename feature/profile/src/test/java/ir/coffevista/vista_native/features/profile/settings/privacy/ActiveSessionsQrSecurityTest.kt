package ir.coffevista.vista_native.features.profile.settings.privacy

import org.junit.Assert.assertEquals
import org.junit.Test

class ActiveSessionsQrSecurityTest {

    @Test
    fun `extractQrLoginToken accepts only trusted vista schemes and domains`() {
        val token = "AbCdEfGh_0123456789-xyz"
        assertEquals(token, extractQrLoginToken("vista://login?token=$token"))
        assertEquals(token, extractQrLoginToken("coffevista://auth/qr?qr_token=$token"))
        assertEquals(token, extractQrLoginToken("https://cafevista.ir/login?token=$token"))
        assertEquals(token, extractQrLoginToken("https://web.cafevista.ir/auth?token=$token"))

        // Untrusted third-party origins and arbitrary URLs must be rejected (anti-QRLJacking)
        assertEquals("", extractQrLoginToken("https://evil.example/login?token=$token"))
        assertEquals("", extractQrLoginToken("http://cafevista.ir/login?token=$token"))
        assertEquals("", extractQrLoginToken("https://cafevista.ir.evil.com/?token=$token"))
        assertEquals("", extractQrLoginToken("javascript:alert(1)?token=$token"))

        // Bare tokens rejected from camera/gallery scan, allowed only when manually entered
        assertEquals("", extractQrLoginToken(token, allowRawManualCode = false))
        assertEquals(token, extractQrLoginToken(token, allowRawManualCode = true))
        assertEquals("", extractQrLoginToken("short", allowRawManualCode = true))
    }
}
