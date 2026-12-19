package ir.coffevista.vista_native.core.network

import ir.coffevista.vista_native.core.common.looksLikeJsonPayload
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

data class ParsedBackendError(
    val code: String?,
    val message: String?,
    val retryAfterSeconds: Int?,
    val feature: String? = null,
)

object BackendErrorParser {
    private val KNOWN_MACHINE_CODES = setOf(
        "banned",
        "account_banned",
        "account_suspended",
        "account_disabled",
        "maintenance_mode",
        "feature_disabled",
    )

    fun parse(rawBody: String, retryAfterHeader: String? = null): ParsedBackendError {
        val root = runCatching { Json.parseToJsonElement(rawBody) as? JsonObject }.getOrNull()
        val nested = root?.get("error") as? JsonObject
        val flatError = (root?.get("error") as? JsonPrimitive)
            ?.takeIf { it.isString }
            ?.content
            ?.trim()
            ?.takeIf(String::isNotEmpty)
        val legacy = (root?.get("errors") as? JsonArray)?.firstOrNull() as? JsonObject

        val rawCode = root?.optionalString("code")
            ?: nested?.optionalString("code")
            ?: legacy?.optionalString("code")
            ?: flatError

        val explicitMessage = root?.optionalString("message")
            ?: nested?.optionalString("message")
            ?: legacy?.optionalString("message")
            ?: legacy?.optionalString("detail")

        val promotedCode = if (
            rawCode != null &&
            rawCode.equals("error", ignoreCase = true) &&
            explicitMessage != null &&
            explicitMessage.lowercase() in KNOWN_MACHINE_CODES
        ) {
            explicitMessage.lowercase()
        } else {
            rawCode
        }

        val resolvedMessage = explicitMessage
            ?.takeUnless { candidate ->
                looksLikeJsonPayload(candidate) ||
                    candidate.lowercase().let { it.startsWith("<!doctype") || it.startsWith("<html") }
            }
            ?: flatError?.takeIf { candidate ->
                !looksLikeJsonPayload(candidate) &&
                    (candidate.any { ch -> ch in '\u0600'..'\u06FF' } || candidate.contains(' '))
            }

        val feature = root?.optionalString("feature")
            ?: nested?.optionalString("feature")
            ?: legacy?.optionalString("feature")

        return ParsedBackendError(
            code = promotedCode,
            message = resolvedMessage,
            retryAfterSeconds = root?.positiveInt("retry_after_seconds")
                ?: nested?.positiveInt("retry_after_seconds")
                ?: legacy?.positiveInt("retry_after_seconds")
                ?: retryAfterHeader?.toIntOrNull()?.takeIf { it > 0 },
            feature = feature,
        )
    }

    private fun JsonObject.optionalString(key: String): String? {
        val primitive = this[key] as? JsonPrimitive ?: return null
        if (primitive is JsonNull) return null
        return primitive.content.trim().takeIf(String::isNotEmpty)
    }

    private fun JsonObject.positiveInt(key: String): Int? =
        (this[key] as? JsonPrimitive)?.intOrNull?.takeIf { it > 0 }
}
