package ir.coffevista.vista_native.crash

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VistaCrashReporterTest {
    @Test
    fun `crash logs redact secrets rotate when over cap and clear cleanly`() {
        val tempFile = File.createTempFile("vista-crash-test-", ".log")
        try {
            tempFile.delete()
            val secretErr = IllegalStateException(
                "Bearer abc.def.ghi alice@example.com 09123456789 otp_code=123456 VE2E4:secretBlob== https://dl.cafevista.ir/a.mp4?X-Amz-Signature=sig123",
            )
            VistaCrashReporter.recordExceptionToFile(
                targetFile = tempFile,
                throwable = secretErr,
                fatal = false,
                source = "test_src",
                maxLogBytes = 1024L,
            )
            val singleEntryBytes = tempFile.length()
            assertTrue(singleEntryBytes > 0L)

            repeat(7) {
                VistaCrashReporter.recordExceptionToFile(
                    targetFile = tempFile,
                    throwable = secretErr,
                    fatal = false,
                    source = "test_src",
                    maxLogBytes = 1024L,
                )
            }

            val sanitized = VistaCrashReporter.readSanitizedReports(tempFile)
            assertTrue(sanitized.isNotBlank())
            assertFalse(sanitized.contains("abc.def.ghi"))
            assertFalse(sanitized.contains("alice@example.com"))
            assertFalse(sanitized.contains("09123456789"))
            assertFalse(sanitized.contains("123456"))
            assertFalse(sanitized.contains("secretBlob"))
            assertFalse(sanitized.contains("sig123"))
            assertTrue(sanitized.contains("[REDACTED]"))
            assertTrue(
                "Log file (${tempFile.length()}B) must rotate instead of growing to 8x ($singleEntryBytes*8)",
                tempFile.length() <= singleEntryBytes * 3L,
            )

            assertTrue(VistaCrashReporter.clearReports(tempFile))
            assertEquals("", VistaCrashReporter.readSanitizedReports(tempFile))
        } finally {
            tempFile.delete()
        }
    }
}
