package ir.coffevista.vista_native.features.services.data.ai

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val VISTA_AI_WEB_URL = "https://ai.cafevista.ir"
const val VISTA_AI_HOST = "ai.cafevista.ir"
const val VISTA_AI_UPGRADE_URL = "https://ai.cafevista.ir"

@Serializable
data class VistaAiModelOption(
    val id: String = "auto",
    val label: String = "",
    val description: String = "",
    val kind: String = "mode",
    @SerialName("provider_type") val providerType: String = "",
    @SerialName("model_name") val modelName: String = "",
    val role: String = "",
    val locked: Boolean = false,
    @SerialName("min_role_key") val minRoleKey: String = "free",
    @SerialName("min_role_label") val minRoleLabel: String = "رایگان",
    val category: String = "general",
    @SerialName("credit_tier") val creditTier: String = "اقتصادی",
    @SerialName("supports_vision") val supportsVision: Boolean = false,
    @SerialName("supports_reasoning") val supportsReasoning: Boolean = false,
)

@Serializable
data class VistaAiConversationSummary(
    val id: String = "",
    val title: String = "گفتگوی جدید",
    @SerialName("model_preference") val modelPreference: String = "auto",
    val pinned: Boolean = false,
    val archived: Boolean = false,
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("last_message_preview") val lastMessagePreview: String = "",
)

@Serializable
data class VistaAiSource(
    val title: String = "",
    val url: String = "",
    val provider: String = "",
)

@Serializable
data class VistaAiMessageDto(
    val id: String = "",
    @SerialName("conversation_id") val conversationId: String = "",
    @SerialName("parent_id") val parentId: String = "",
    val role: String = "assistant",
    val content: String = "",
    @SerialName("model_used") val modelUsed: String = "",
    @SerialName("provider_used") val providerUsed: String = "",
    val sources: List<VistaAiSource> = emptyList(),
    val feedback: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

data class VistaAiMessage(
    val id: String,
    val conversationId: String = "",
    val role: String,
    val content: String,
    val modelUsed: String = "",
    val sources: List<VistaAiSource> = emptyList(),
    val feedback: String = "",
    val createdAt: String = "",
    val isStreaming: Boolean = false,
    val statusLabel: String = "",
    val isError: Boolean = false,
    val errorCode: String = "",
)

fun VistaAiMessageDto.toDomain(): VistaAiMessage = VistaAiMessage(
    id = id,
    conversationId = conversationId,
    role = role,
    content = content,
    modelUsed = modelUsed,
    sources = sources,
    feedback = feedback,
    createdAt = createdAt,
)

@Serializable
data class VistaAiConversationDetailDto(
    val conversation: VistaAiConversationSummary,
    val messages: List<VistaAiMessageDto> = emptyList(),
)

data class VistaAiConversationDetail(
    val conversation: VistaAiConversationSummary,
    val messages: List<VistaAiMessage>,
)

@Serializable
data class VistaAiPlanStatus(
    @SerialName("user_id") val userId: String = "",
    @SerialName("role_key") val roleKey: String = "free",
    @SerialName("role_display_name") val roleDisplayName: String = "رایگان",
    @SerialName("global_ai_enabled") val globalAiEnabled: Boolean = true,
    @SerialName("maintenance_message") val maintenanceMessage: String = "",
    @SerialName("is_banned") val isBanned: Boolean = false,
    @SerialName("ban_reason") val banReason: String = "",
    @SerialName("requests_used") val requestsUsed: Int = 0,
    @SerialName("daily_request_limit") val dailyRequestLimit: Int = 0,
    @SerialName("five_hour_used_pct") val fiveHourUsedPct: Int = 0,
    @SerialName("five_hour_requests_used") val fiveHourRequestsUsed: Int = 0,
    @SerialName("five_hour_request_limit") val fiveHourRequestLimit: Int = 0,
    @SerialName("five_hour_reset_at") val fiveHourResetAt: String? = null,
    @SerialName("monthly_used_pct") val monthlyUsedPct: Int = 0,
    @SerialName("extra_credits_vista") val extraCreditsVista: Int = 0,
    @SerialName("web_search_allowed") val webSearchAllowed: Boolean = true,
    @SerialName("vision_allowed") val visionAllowed: Boolean = true,
    @SerialName("temporary_chat_allowed") val temporaryChatAllowed: Boolean = true,
    @SerialName("deep_research_allowed") val deepResearchAllowed: Boolean = false,
    @SerialName("council_allowed") val councilAllowed: Boolean = false,
)

@Serializable
data class VistaAiUsage(
    @SerialName("requests_used") val requestsUsed: Int = 0,
    @SerialName("requests_limit") val requestsLimit: Int = 0,
    val exceeded: Boolean = false,
    @SerialName("five_h_used_pct") val fiveHUsedPct: Int = 0,
    @SerialName("five_h_requests") val fiveHRequests: Int = 0,
    @SerialName("five_h_request_limit") val fiveHRequestLimit: Int = 0,
    @SerialName("five_h_reset_at") val fiveHResetAt: String? = null,
    @SerialName("monthly_used_pct") val monthlyUsedPct: Int = 0,
    @SerialName("extra_credits_vista") val extraCreditsVista: Int = 0,
    @SerialName("should_downgrade") val shouldDowngrade: Boolean = false,
    @SerialName("quota_window_hours") val quotaWindowHours: Int = 5,
)

@Serializable
data class VistaAiAttachment(
    val kind: String = "document",
    val filename: String = "",
    @SerialName("mime_type") val mimeType: String = "",
    @SerialName("extracted_text") val extractedText: String = "",
    @SerialName("data_b64") val dataB64: String = "",
)

@Serializable
data class VistaAiChatRequest(
    val message: String,
    @SerialName("conversation_id") val conversationId: String? = null,
    @SerialName("model_preference") val modelPreference: String = "auto",
    @SerialName("use_web_search") val useWebSearch: Boolean = true,
    @SerialName("is_temporary") val isTemporary: Boolean = false,
    @SerialName("regenerate_message_id") val regenerateMessageId: String? = null,
    val attachments: List<VistaAiAttachment> = emptyList(),
)

data class VistaAiBootstrapData(
    val models: List<VistaAiModelOption>,
    val conversations: List<VistaAiConversationSummary>,
    val planStatus: VistaAiPlanStatus?,
    val usage: VistaAiUsage?,
)

sealed interface VistaAiStreamEvent {
    data class Status(val phase: String, val label: String) : VistaAiStreamEvent
    data class Meta(
        val conversationId: String,
        val conversationTitle: String,
        val userMessageId: String,
        val assistantMessageId: String,
        val modelUsed: String,
        val sources: List<VistaAiSource>,
    ) : VistaAiStreamEvent

    data class Delta(val text: String) : VistaAiStreamEvent
    data class Done(
        val conversationId: String,
        val conversationTitle: String,
        val assistantMessageId: String,
        val answer: String,
        val modelUsed: String,
        val sources: List<VistaAiSource>,
    ) : VistaAiStreamEvent

    data class Error(val message: String, val code: String = "") : VistaAiStreamEvent
}
