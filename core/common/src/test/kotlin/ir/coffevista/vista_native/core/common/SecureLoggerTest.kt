package ir.coffevista.vista_native.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureLoggerTest {
    @Test
    fun sensitiveKeysAndValuesAreRedacted() {
        val records = mutableListOf<LogRecord>()
        val logger = RedactingLogger(enabled = true, sink = records::add)
        val jwt = "abcdefgh.ijklmnop.qrstuvwx"

        logger.log(
            level = LogLevel.ERROR,
            event = "auth failed for 09123456789",
            fields = mapOf(
                "authorization" to "Bearer $jwt",
                "message" to "متن خصوصی",
                "safe_code" to "bad_session",
                "detail" to "Bearer $jwt phone=09123456789",
            ),
        )

        val rendered = records.single().toString()
        assertTrue(rendered.contains("[REDACTED]"))
        assertTrue(rendered.contains("bad_session"))
        assertFalse(rendered.contains(jwt))
        assertFalse(rendered.contains("09123456789"))
        assertFalse(rendered.contains("متن خصوصی"))
    }

    @Test
    fun disabledLoggerWritesNothing() {
        val records = mutableListOf<LogRecord>()
        val logger = RedactingLogger(enabled = false, sink = records::add)

        logger.log(LogLevel.DEBUG, "event")

        assertEquals(emptyList<LogRecord>(), records)
    }

    @Test
    fun expandedRedactionCoversEmailsOtpCookiesE2eeAndSignedUrls() {
        val raw = buildString {
            append("user=alice@example.com ")
            append("Set-Cookie: session_id=abc123; HttpOnly ")
            append("Cookie: sid=xyz789\n")
            append("otp_code=482910 ")
            append("private_key=\"supersecretkey\" ")
            append("VE2E4:AAAAbbbbCCCC1234+/== ")
            append("https://dl.cafevista.ir/file.mp4?X-Amz-Signature=deadbeef&token=tok123&purchaseToken=pt999")
        }
        val redacted = RedactingLogger.redactSensitiveText(raw)
        assertFalse(redacted.contains("alice@example.com"))
        assertFalse(redacted.contains("abc123"))
        assertFalse(redacted.contains("xyz789"))
        assertFalse(redacted.contains("482910"))
        assertFalse(redacted.contains("supersecretkey"))
        assertFalse(redacted.contains("AAAAbbbbCCCC1234"))
        assertFalse(redacted.contains("deadbeef"))
        assertFalse(redacted.contains("tok123"))
        assertFalse(redacted.contains("pt999"))
        assertTrue(redacted.contains("[REDACTED]"))
        assertTrue(redacted.contains("[REDACTED_E2EE]"))

        assertEquals(
            "https://dl.cafevista.ir/file.mp4",
            RedactingLogger.sanitizeUrl("https://dl.cafevista.ir/file.mp4?X-Amz-Signature=deadbeef#frag"),
        )
    }
}
