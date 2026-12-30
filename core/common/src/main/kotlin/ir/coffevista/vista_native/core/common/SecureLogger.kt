package ir.coffevista.vista_native.core.common

enum class LogLevel {
    DEBUG,
    INFO,
    WARN,
    ERROR,
}

data class LogRecord(
    val level: LogLevel,
    val event: String,
    val fields: Map<String, String>,
)

fun interface LogSink {
    fun write(record: LogRecord)
}

interface SecureLogger {
    fun log(
        level: LogLevel,
        event: String,
        fields: Map<String, Any?> = emptyMap(),
    )
}

class RedactingLogger(
    private val enabled: Boolean,
    private val sink: LogSink,
) : SecureLogger {
    override fun log(level: LogLevel, event: String, fields: Map<String, Any?>) {
        if (!enabled) return
        val safeFields = fields.mapValues { (key, value) ->
            if (SENSITIVE_KEY.containsMatchIn(key)) {
                REDACTED
            } else {
                redactValue(value?.toString().orEmpty())
            }
        }
        sink.write(LogRecord(level, redactValue(event), safeFields))
    }

    private fun redactValue(value: String): String = redactSensitiveText(value)

    companion object {
        const val REDACTED = "[REDACTED]"
        val SENSITIVE_KEY = Regex(
            "(?i)(token|authorization|cookie|set-cookie|phone|email|otp|verify_code|verification_code|pin_code|message|payload|key|secret|password|credential|session|signature|purchase)",
        )
        private val BEARER = Regex("(?i)Bearer\\s+[^\\s,;]+")
        private val JWT = Regex("[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}")
        private val IRAN_PHONE = Regex("(?<!\\d)(?:\\+98|0098|0)?9\\d{9}(?!\\d)")
        private val EMAIL = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
        private val COOKIE_HEADER = Regex("(?i)(Set-Cookie|Cookie)\\s*[:=]\\s*[^\\r\\n]+")
        private val SIGNED_QUERY_PARAM = Regex(
            "(?i)([?&](?:X-Amz-Signature|X-Amz-Credential|X-Amz-Security-Token|Signature|sig|token|access_token|refresh_token|purchaseToken|purchase_token|session_token|otp|key)=)[^&#\\s\"']+",
        )
        private val E2EE_ENVELOPE = Regex("(?:VE2E[1-5]|VE2E_GROUP_V1|e2ee:v1):[A-Za-z0-9+/=_-]+")
        private val OTP_FIELD = Regex(
            "(?i)((?:otp|otp_code|verification_code|verify_code|pin)[\"']?\\s*[:=]\\s*[\"']?)\\d{4,8}(\\b)",
        )
        private val KEY_VALUE_SECRET = Regex(
            "(?i)((?:private_key|e2ee_private_key|sender_key|session_token|refresh_token|access_token|purchase_token|password)[\"']?\\s*[:=]\\s*[\"']?)[^\\s,\"'&;}]+",
        )

        /**
         * Strips sensitive credentials, PII, cookies, signed query parameters,
         * OTP codes, and E2EE envelopes from arbitrary log/crash strings.
         */
        fun redactSensitiveText(value: String): String = value
            .replace(COOKIE_HEADER) { match -> "${match.groupValues[1]}: $REDACTED" }
            .replace(BEARER, "Bearer $REDACTED")
            .replace(JWT, REDACTED)
            .replace(E2EE_ENVELOPE, "[REDACTED_E2EE]")
            .replace(SIGNED_QUERY_PARAM) { match -> "${match.groupValues[1]}$REDACTED" }
            .replace(OTP_FIELD) { match -> "${match.groupValues[1]}$REDACTED${match.groupValues[2]}" }
            .replace(KEY_VALUE_SECRET) { match -> "${match.groupValues[1]}$REDACTED" }
            .replace(EMAIL, REDACTED)
            .replace(IRAN_PHONE, REDACTED)

        /**
         * Returns a URL safe for diagnostics by stripping query strings and fragments.
         */
        fun sanitizeUrl(rawUrl: String): String = rawUrl
            .substringBefore('?')
            .substringBefore('#')
            .let(::redactSensitiveText)
    }
}
