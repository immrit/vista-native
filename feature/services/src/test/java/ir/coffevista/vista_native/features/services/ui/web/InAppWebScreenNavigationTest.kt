package ir.coffevista.vista_native.features.services.ui.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InAppWebScreenNavigationTest {
    @Test
    fun `scoped game navigation accepts only its host and path`() {
        assertTrue(isNavigationAllowed("https://coffevista.ir/game/sso?ticket=x", "coffevista.ir", "/game"))
        assertTrue(isNavigationAllowed("https://coffevista.ir/game/room/42", "coffevista.ir", "/game"))
        assertFalse(isNavigationAllowed("https://coffevista.ir/account", "coffevista.ir", "/game"))
        assertFalse(isNavigationAllowed("https://evil.example/game", "coffevista.ir", "/game"))
    }

    @Test
    fun `scoped navigation rejects external schemes but permits webview internals`() {
        assertTrue(isNavigationAllowed("about:blank", "coffevista.ir", "/game"))
        assertTrue(isNavigationAllowed("data:text/plain,ok", "coffevista.ir", "/game"))
        assertFalse(isNavigationAllowed("data:text/html,<script>alert(1)</script>", "coffevista.ir", "/game"))
        assertFalse(isNavigationAllowed("http://coffevista.ir/game", null, null))
        assertFalse(isNavigationAllowed("file:///etc/hosts", null, null))
        assertFalse(isNavigationAllowed("javascript:alert(1)", null, null))
        assertFalse(isNavigationAllowed("https://127.0.0.1/admin", null, null))
        assertFalse(isNavigationAllowed("https://169.254.169.254/latest", null, null))
        assertFalse(isNavigationAllowed("https://localhost:8080/", null, null))
        assertFalse(isNavigationAllowed("https://user:pass@coffevista.ir/game", null, null))
        assertFalse(isNavigationAllowed("intent://coffevista.ir/game", "coffevista.ir", "/game"))
        assertFalse(isNavigationAllowed(null, "coffevista.ir", "/game"))
    }

    @Test
    fun `trusted origin helper rejects http and foreign domains`() {
        assertTrue(isTrustedGameOrigin("https://cafevista.ir/game/duel/create"))
        assertTrue(isTrustedGameOrigin("https://www.cafevista.ir/game"))
        assertFalse(isTrustedGameOrigin("http://cafevista.ir/game"))
        assertFalse(isTrustedGameOrigin("https://evil.example/game"))
        assertFalse(isTrustedGameOrigin(null))
    }

    @Test
    fun `bridge request parser extracts valid duel payload and rejects invalid matchId`() {
        val valid = parseDuelShareBridgeRequest(
            """{"requestId":"req-1","matchId":"11111111-1111-4111-8111-111111111111","entryFee":50,"inviterName":"سارا"}""",
        )
        assertNotNull(valid)
        assertEquals("req-1", valid?.requestId)
        assertEquals("11111111-1111-4111-8111-111111111111", valid?.matchId)
        assertEquals(50L, valid?.entryFee)
        assertEquals("سارا", valid?.inviterName)

        assertNull(parseDuelShareBridgeRequest("""{"requestId":"req-2","matchId":"not-a-uuid"}"""))
    }

    @Test
    fun `bridge request parser sanitizes spoofed duelUrl to canonical game url`() {
        val matchId = "11111111-1111-4111-8111-111111111111"
        val canonicalUrl = ir.coffevista.vista_native.core.model.navigation.VistaGameUrlHelper.buildDuelWebUrl(matchId)

        val spoofed = parseDuelShareBridgeRequest(
            """{"requestId":"req-3","matchId":"$matchId","duelUrl":"https://evil.example/phish?m=1"}""",
        )
        assertNotNull(spoofed)
        assertEquals(canonicalUrl, spoofed?.duelUrl)

        val trusted = "https://www.cafevista.ir/game/duel/create?code=$matchId"
        val valid = parseDuelShareBridgeRequest(
            """{"requestId":"req-4","matchId":"$matchId","duelUrl":"$trusted"}""",
        )
        assertNotNull(valid)
        assertEquals(trusted, valid?.duelUrl)
    }

    @Test
    fun `mini app mode is enabled for game urls and disabled for non-game urls`() {
        assertTrue(shouldUseMiniAppMode("https://cafevista.ir/game"))
        assertTrue(shouldUseMiniAppMode("https://cafevista.ir/game/sso?ticket=abc"))
        assertTrue(shouldUseMiniAppMode("https://cafevista.ir/game/spin"))
        assertFalse(shouldUseMiniAppMode("https://cafevista.ir/post/123"))
        assertFalse(shouldUseMiniAppMode("https://cafevista.ir/games"))
        assertFalse(shouldUseMiniAppMode(null))
    }
}
