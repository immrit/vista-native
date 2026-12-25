package ir.coffevista.vista_native.features.stories.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StorySecurityGuardTest {

    @Test
    fun `isValidUuid recognizes valid UUID v4 and rejects arbitrary strings`() {
        assertTrue(StorySecurityGuard.isValidUuid("c81d4e2e-bcf2-11e6-869b-7df92533d2db"))
        assertTrue(StorySecurityGuard.isValidUuid("00000000-0000-0000-0000-000000000000"))
        assertFalse(StorySecurityGuard.isValidUuid("not-a-uuid"))
        assertFalse(StorySecurityGuard.isValidUuid("@john_doe"))
        assertFalse(StorySecurityGuard.isValidUuid(""))
        assertFalse(StorySecurityGuard.isValidUuid(null))
    }

    @Test
    fun `normalizeSafeHttpUrl validates and normalizes safe URLs`() {
        assertEquals("https://coffevista.ir", StorySecurityGuard.normalizeSafeHttpUrl("coffevista.ir"))
        assertEquals("https://coffevista.ir/path?q=1", StorySecurityGuard.normalizeSafeHttpUrl("https://coffevista.ir/path?q=1"))
        assertEquals("http://example.com/test", StorySecurityGuard.normalizeSafeHttpUrl("http://example.com/test"))
        
        // Schemes that must be blocked
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("javascript:alert(1)"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("data:text/html,<script>"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("file:///etc/passwd"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("intent:#Intent;scheme=bad;end"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("content://media/external/images"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("blob:https://example.com"))

        // Malicious CRLF / whitespace injection
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("https://example.com\r\nSet-Cookie:bad"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("   "))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl(null))
    }

    @Test
    fun `extractDisplayHost correctly strips www and returns clean host`() {
        assertEquals("coffevista.ir", StorySecurityGuard.extractDisplayHost("https://www.coffevista.ir/post/123"))
        assertEquals("example.com", StorySecurityGuard.extractDisplayHost("https://example.com/channel"))
        assertEquals("github.com", StorySecurityGuard.extractDisplayHost("github.com/coffevista/vista_native"))
        assertEquals("", StorySecurityGuard.extractDisplayHost("javascript:void(0)"))
    }

    @Test
    fun `mapReactionEmoji converts string keywords to authentic unicode emojis`() {
        assertEquals("❤️", StorySecurityGuard.mapReactionEmoji("heart"))
        assertEquals("❤️", StorySecurityGuard.mapReactionEmoji("like"))
        assertEquals("😂", StorySecurityGuard.mapReactionEmoji("laugh"))
        assertEquals("😮", StorySecurityGuard.mapReactionEmoji("wow"))
        assertEquals("😢", StorySecurityGuard.mapReactionEmoji("sad"))
        assertEquals("🔥", StorySecurityGuard.mapReactionEmoji("fire"))
        assertEquals("💯", StorySecurityGuard.mapReactionEmoji("100"))
        assertEquals("🎉", StorySecurityGuard.mapReactionEmoji("🎉"))

        assertNull(StorySecurityGuard.mapReactionEmoji("unlike"))
        assertNull(StorySecurityGuard.mapReactionEmoji("none"))
        assertNull(StorySecurityGuard.mapReactionEmoji(""))
        assertNull(StorySecurityGuard.mapReactionEmoji(null))
    }

    @Test
    fun `isSafeCanonicalPath blocks path traversal into private app data dir while allowing cache`() {
        val appData = "/data/user/0/ir.coffevista.vista_native"
        val cacheAllowed = listOf(
            "/data/user/0/ir.coffevista.vista_native/cache/story_shares",
            "/data/user/0/ir.coffevista.vista_native/cache/story_uploads",
            "/data/user/0/ir.coffevista.vista_native/cache/camera",
            "/data/user/0/ir.coffevista.vista_native/cache/incoming_share",
        )

        // Attempt to access databases or shared_prefs
        assertFalse(
            StorySecurityGuard.isSafeCanonicalPath(
                "/data/user/0/ir.coffevista.vista_native/databases/app.db",
                appData,
                cacheAllowed,
            ),
        )
        assertFalse(
            StorySecurityGuard.isSafeCanonicalPath(
                "/data/user/0/ir.coffevista.vista_native/shared_prefs/session.xml",
                appData,
                cacheAllowed,
            ),
        )
        assertFalse(
            StorySecurityGuard.isSafeCanonicalPath(
                "/proc/self/cmdline",
                appData,
                cacheAllowed,
            ),
        )

        // Allowed camera export or incoming share cache files
        assertTrue(
            StorySecurityGuard.isSafeCanonicalPath(
                "/data/user/0/ir.coffevista.vista_native/cache/camera/story_export_123.jpg",
                appData,
                cacheAllowed,
            ),
        )
        assertTrue(
            StorySecurityGuard.isSafeCanonicalPath(
                "/data/user/0/ir.coffevista.vista_native/cache/incoming_share/shared_video.mp4",
                appData,
                cacheAllowed,
            ),
        )

        // External storage public paths
        assertTrue(
            StorySecurityGuard.isSafeCanonicalPath(
                "/storage/emulated/0/DCIM/Camera/VID_2026.mp4",
                appData,
                cacheAllowed,
            ),
        )

        // Sensitive cache subdirectories (decrypted secret chat media & HTTP cache) MUST be denied
        assertFalse(
            StorySecurityGuard.isSafeCanonicalPath(
                "/data/user/0/ir.coffevista.vista_native/cache/chat_downloads/dec_secret.jpg",
                appData,
                cacheAllowed,
            ),
        )
        assertFalse(
            StorySecurityGuard.isSafeCanonicalPath(
                "/data/user/0/ir.coffevista.vista_native/cache/vista_internal_http_cache/journal",
                appData,
                cacheAllowed,
            ),
        )
    }

    @Test
    fun `normalizeSafeHttpUrl blocks private IPs, localhost, and bidi spoof characters`() {
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("http://127.0.0.1/admin"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("https://10.0.0.5/secret"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("https://192.168.1.1/router"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("http://169.254.169.254/latest/meta-data/"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("https://localhost:8080/api"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("https://example.com/\u202Egpj.exe"))
        assertNull(StorySecurityGuard.normalizeSafeHttpUrl("https://ex\u200Bample.com"))

        // normalizeSafeMediaUrl requires HTTPS
        assertNull(StorySecurityGuard.normalizeSafeMediaUrl("http://example.com/sticker.gif"))
        assertEquals("https://media.giphy.com/media/1/giphy.gif", StorySecurityGuard.normalizeSafeMediaUrl("https://media.giphy.com/media/1/giphy.gif"))
    }

    @Test
    fun `isSafeInternalStoryDeepLink enforces host allowlist`() {
        assertTrue(StorySecurityGuard.isSafeInternalStoryDeepLink("vista://post/123"))
        assertTrue(StorySecurityGuard.isSafeInternalStoryDeepLink("vista://profile/abc"))
        assertTrue(StorySecurityGuard.isSafeInternalStoryDeepLink("vista://hashtag/vista"))
        assertFalse(StorySecurityGuard.isSafeInternalStoryDeepLink("vista://settings/security"))
        assertFalse(StorySecurityGuard.isSafeInternalStoryDeepLink("vista://billing/pay"))
        assertFalse(StorySecurityGuard.isSafeInternalStoryDeepLink("https://evil.com"))
    }

    @Test
    fun `isStrictChildOfDir prevents sibling prefix spoofing and traversal`() {
        val dir = java.io.File(System.getProperty("java.io.tmpdir"), "vista_test_story_uploads")
        val child = java.io.File(dir, "video.mp4")
        val siblingSpoof = java.io.File(dir.parentFile, "vista_test_story_uploads_evil/video.mp4")
        val traversal = java.io.File(dir, "../secret.db")

        assertTrue(StorySecurityGuard.isStrictChildOfDir(child, dir))
        assertFalse(StorySecurityGuard.isStrictChildOfDir(dir, dir))
        assertFalse(StorySecurityGuard.isStrictChildOfDir(siblingSpoof, dir))
        assertFalse(StorySecurityGuard.isStrictChildOfDir(traversal, dir))
    }

    @Test
    fun `StoryDrawingCodec enforces global total points budget and clamps widths`() {
        val points = (0 until 1500).joinToString(";") { idx ->
            val v = (idx % 100) / 100f
            "$v,$v"
        }
        val maliciousPayload = (0 until 20).joinToString("|") { "p:#FFFFFFFF:9999.0:$points" }
        val decoded = ir.coffevista.vista_native.features.stories.ui.render.StoryDrawingCodec.decode(maliciousPayload)
        val totalPoints = decoded.sumOf { it.points.size }
        assertTrue("Expected totalPoints <= 10_000 but was $totalPoints", totalPoints <= 10_000)
        assertTrue(decoded.all { it.width <= 64f && it.width >= 0.5f })
    }
}
