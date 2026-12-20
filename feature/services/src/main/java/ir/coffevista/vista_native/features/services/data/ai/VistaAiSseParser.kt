package ir.coffevista.vista_native.features.services.data.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object VistaAiSseParser {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun parseSseEvent(eventName: String, dataJson: String): VistaAiStreamEvent? {
        val cleanData = dataJson.trim()
        if (cleanData.isEmpty() || cleanData == "[DONE]") return null

        val obj = runCatching { json.parseToJsonElement(cleanData).jsonObject }.getOrNull()
            ?: return null

        return when (eventName.trim().lowercase()) {
            "status" -> VistaAiStreamEvent.Status(
                phase = obj.string("phase"),
                label = obj.string("label").ifBlank { "در حال پردازش…" },
            )

            "meta" -> VistaAiStreamEvent.Meta(
                conversationId = obj.string("conversation_id"),
                conversationTitle = obj.string("conversation_title"),
                userMessageId = obj.string("user_message_id"),
                assistantMessageId = obj.string("assistant_message_id"),
                modelUsed = obj.string("model_used"),
                sources = obj.sourcesList("sources"),
            )

            "delta" -> {
                val text = obj.string("text")
                if (text.isEmpty()) null else VistaAiStreamEvent.Delta(text)
            }

            "done" -> VistaAiStreamEvent.Done(
                conversationId = obj.string("conversation_id"),
                conversationTitle = obj.string("conversation_title"),
                assistantMessageId = obj.string("assistant_message_id"),
                answer = obj.string("answer"),
                modelUsed = obj.string("model_used"),
                sources = obj.sourcesList("sources"),
            )

            "error" -> VistaAiStreamEvent.Error(
                message = obj.string("message")
                    .ifBlank { obj.string("detail") }
                    .ifBlank { "خطا در دریافت پاسخ هوش مصنوعی." },
                code = obj.string("code"),
            )

            else -> null
        }
    }

    fun isQuotaOrUpgradeError(
        code: String?,
        statusCode: Int? = null,
        message: String? = null,
    ): Boolean {
        val normalizedCode = code?.trim()?.lowercase().orEmpty()
        if (normalizedCode == "quota_exceeded" || normalizedCode == "upgrade_required") {
            return true
        }
        if (statusCode == 402 || statusCode == 429) {
            return true
        }
        val msg = message.orEmpty()
        return msg.contains("سهمیه") ||
            msg.contains("محدودیت") && (msg.contains("پلن") || msg.contains("اشتراک") || msg.contains("مصرف")) ||
            msg.contains("ارتقا دهید") ||
            msg.contains("ویژه اشتراک")
    }

    private fun JsonObject.string(key: String): String =
        runCatching { this[key]?.jsonPrimitive?.content.orEmpty() }.getOrDefault("")

    private fun JsonObject.sourcesList(key: String): List<VistaAiSource> {
        val arr: JsonArray = runCatching { this[key]?.jsonArray }.getOrNull() ?: return emptyList()
        return arr.mapNotNull { el ->
            val src = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
            val url = src.string("url")
            if (url.isBlank()) return@mapNotNull null
            VistaAiSource(
                title = src.string("title").ifBlank { url },
                url = url,
                provider = src.string("provider"),
            )
        }
    }
}
