package ir.coffevista.vista_native.crash

import android.content.Context
import android.util.Log
import ir.coffevista.vista_native.core.common.RedactingLogger
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

object VistaCrashReporter {
    private const val TAG = "VistaCrashReporter"
    internal const val MAX_LOG_SIZE_BYTES = 512 * 1024L // 512 KB cap
    private const val MAX_RETURNED_REPORT_BYTES = 64 * 1024
    private const val CRASH_LOG_FILE = "crash_reports.log"

    private var initialized = false
    private var logFile: File? = null
    private var defaultHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        if (initialized) return
        initialized = true

        val filesDir = runCatching { context.filesDir }.getOrNull()
        if (filesDir != null) {
            logFile = File(filesDir, CRASH_LOG_FILE)
        }

        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                recordException(throwable, fatal = true, source = "uncaught_${thread.name}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to record fatal crash: ${e.javaClass.simpleName}")
            } finally {
                defaultHandler?.uncaughtException(thread, throwable)
            }
        }
        Log.i(TAG, "Global crash reporter installed successfully")
    }

    fun recordNonFatal(throwable: Throwable, source: String = "non_fatal") {
        try {
            recordException(throwable, fatal = false, source = source)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record non-fatal exception: ${e.javaClass.simpleName}")
        }
    }

    /** Returns sanitized crash log contents (capped to the most recent tail) for local diagnostics. */
    @Synchronized
    fun readSanitizedReports(targetFile: File? = logFile): String {
        val file = targetFile ?: return ""
        if (!file.exists()) return ""
        return runCatching {
            val raw = file.readText(Charsets.UTF_8)
            val tail = if (raw.length > MAX_RETURNED_REPORT_BYTES) {
                raw.takeLast(MAX_RETURNED_REPORT_BYTES)
            } else {
                raw
            }
            RedactingLogger.redactSensitiveText(tail)
        }.getOrDefault("")
    }

    /** Clears persisted crash reports safely. */
    @Synchronized
    fun clearReports(targetFile: File? = logFile): Boolean {
        val file = targetFile ?: return true
        return runCatching {
            !file.exists() || file.delete()
        }.getOrDefault(false)
    }

    internal fun recordExceptionToFile(
        targetFile: File,
        throwable: Throwable,
        fatal: Boolean = false,
        source: String = "non_fatal",
        maxLogBytes: Long = MAX_LOG_SIZE_BYTES,
    ) {
        val entry = formatEntryJson(throwable, fatal, source)
        writeToFile(targetFile, entry, maxLogBytes)
    }

    private fun recordException(throwable: Throwable, fatal: Boolean, source: String) {
        val file = logFile ?: return
        writeToFile(file, formatEntryJson(throwable, fatal, source), MAX_LOG_SIZE_BYTES)
    }

    private fun formatEntryJson(throwable: Throwable, fatal: Boolean, source: String): String {
        val stackTraceString = StringWriter().use { sw ->
            PrintWriter(sw).use { pw ->
                throwable.printStackTrace(pw)
            }
            sw.toString()
        }

        val redactedError = redact(throwable.message ?: throwable.javaClass.simpleName)
        val redactedTrace = redact(stackTraceString)
        val redactedSource = redact(source)

        return buildJsonObject {
            put("timestamp", DateTimeFormatter.ISO_INSTANT.format(Instant.now()))
            put("fatal", fatal)
            put("source", redactedSource)
            put("exception_class", throwable.javaClass.name)
            put("error", redactedError)
            put("stackTrace", redactedTrace)
        }.toString()
    }

    @Synchronized
    private fun writeToFile(file: File, entry: String, maxLogBytes: Long = MAX_LOG_SIZE_BYTES) {
        try {
            if (file.exists() && file.length() > maxLogBytes) {
                val lines = file.readText(Charsets.UTF_8)
                    .lines()
                    .filter(String::isNotBlank)
                val keepCount = (lines.size / 2).coerceAtLeast(1)
                val pruned = lines.takeLast(keepCount).joinToString("\n")
                file.writeText(if (pruned.isNotEmpty()) "$pruned\n" else "", Charsets.UTF_8)
            }
            FileWriter(file, true).use { writer ->
                writer.appendLine(entry)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write crash entry to disk: ${e.javaClass.simpleName}")
        }
    }

    internal fun redact(value: String): String = RedactingLogger.redactSensitiveText(value)
}
