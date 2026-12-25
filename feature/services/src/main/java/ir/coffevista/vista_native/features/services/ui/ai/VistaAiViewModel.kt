package ir.coffevista.vista_native.features.services.ui.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.features.services.data.ai.VISTA_AI_UPGRADE_URL
import ir.coffevista.vista_native.features.services.data.ai.VistaAiAttachment
import ir.coffevista.vista_native.features.services.data.ai.VistaAiChatRequest
import ir.coffevista.vista_native.features.services.data.ai.VistaAiConversationSummary
import ir.coffevista.vista_native.features.services.data.ai.VistaAiMessage
import ir.coffevista.vista_native.features.services.data.ai.VistaAiModelOption
import ir.coffevista.vista_native.features.services.data.ai.VistaAiPlanStatus
import ir.coffevista.vista_native.features.services.data.ai.VistaAiRepository
import ir.coffevista.vista_native.features.services.data.ai.VistaAiSseParser
import ir.coffevista.vista_native.features.services.data.ai.VistaAiStreamEvent
import ir.coffevista.vista_native.features.services.data.ai.VistaAiUsage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class VistaAiLimitReason {
    QuotaExceeded,
    LockedModel,
    UpgradeRequired,
    PlanInfo,
}

data class VistaAiLimitNotice(
    val title: String,
    val message: String,
    val reasonType: VistaAiLimitReason,
    val websiteUrl: String = VISTA_AI_UPGRADE_URL,
    val resetAtText: String? = null,
)

data class VistaAiUiState(
    val activeUserId: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val models: List<VistaAiModelOption> = emptyList(),
    val selectedModelId: String = "auto",
    val conversations: List<VistaAiConversationSummary> = emptyList(),
    val activeConversationId: String? = null,
    val activeConversationTitle: String = "",
    val messages: List<VistaAiMessage> = emptyList(),
    val isLoadingConversation: Boolean = false,
    val planStatus: VistaAiPlanStatus? = null,
    val usage: VistaAiUsage? = null,
    val useWebSearch: Boolean = true,
    val isTemporaryChat: Boolean = false,
    val isStreaming: Boolean = false,
    val pendingAttachment: VistaAiAttachment? = null,
    val isUploadingAttachment: Boolean = false,
    val attachmentError: String? = null,
    val limitNotice: VistaAiLimitNotice? = null,
) {
    val selectedModel: VistaAiModelOption?
        get() = models.firstOrNull { it.id == selectedModelId } ?: models.firstOrNull()

    val isQuotaExceeded: Boolean
        get() = usage?.exceeded == true
}

@HiltViewModel
class VistaAiViewModel @Inject constructor(
    private val aiRepository: VistaAiRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(VistaAiUiState())
    val uiState: StateFlow<VistaAiUiState> = _uiState.asStateFlow()

    private var streamJob: Job? = null
    private var bootstrapJob: Job? = null
    private var conversationJob: Job? = null
    private var attachmentJob: Job? = null
    private var refreshJob: Job? = null
    private var bootstrappedUserId: String? = null

    private fun cancelAllInFlightJobs() {
        streamJob?.cancel()
        streamJob = null
        bootstrapJob?.cancel()
        bootstrapJob = null
        conversationJob?.cancel()
        conversationJob = null
        attachmentJob?.cancel()
        attachmentJob = null
        refreshJob?.cancel()
        refreshJob = null
    }

    fun ensureInitialized(userId: String) {
        if (userId.isBlank()) return
        if (bootstrappedUserId == userId && _uiState.value.models.isNotEmpty()) return
        if (bootstrappedUserId != null && bootstrappedUserId != userId) {
            cancelAllInFlightJobs()
            _uiState.value = VistaAiUiState(activeUserId = userId)
        }
        bootstrappedUserId = userId
        bootstrap(userId)
    }

    fun retryBootstrap() {
        val uid = _uiState.value.activeUserId.ifBlank { bootstrappedUserId.orEmpty() }
        if (uid.isNotBlank()) bootstrap(uid)
    }

    private fun bootstrap(userId: String) {
        bootstrapJob?.cancel()
        _uiState.update { it.copy(activeUserId = userId, isLoading = true, error = null) }
        bootstrapJob = viewModelScope.launch {
            aiRepository.bootstrap(userId)
                .onSuccess { data ->
                    _uiState.update { current ->
                        if (current.activeUserId != userId) return@update current
                        val fallbackModel = data.models.firstOrNull { !it.locked }?.id ?: "auto"
                        val chosenModel = if (data.models.any { it.id == current.selectedModelId && !it.locked }) {
                            current.selectedModelId
                        } else {
                            fallbackModel
                        }
                        current.copy(
                            isLoading = false,
                            error = null,
                            models = data.models,
                            selectedModelId = chosenModel,
                            conversations = data.conversations,
                            planStatus = data.planStatus,
                            usage = data.usage,
                            useWebSearch = data.planStatus?.webSearchAllowed ?: current.useWebSearch,
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { current ->
                        if (current.activeUserId != userId) return@update current
                        current.copy(
                            isLoading = false,
                            error = err.message?.takeIf { msg -> msg.isNotBlank() }
                                ?: "اتصال به سرویس ویستا AI برقرار نشد.",
                        )
                    }
                }
        }
    }

    fun startNewChat() {
        streamJob?.cancel()
        streamJob = null
        conversationJob?.cancel()
        conversationJob = null
        _uiState.update {
            it.copy(
                activeConversationId = null,
                activeConversationTitle = "",
                messages = emptyList(),
                isLoadingConversation = false,
                isStreaming = false,
                pendingAttachment = null,
                attachmentError = null,
            )
        }
    }

    fun selectModel(model: VistaAiModelOption) {
        if (model.locked) {
            val roleLabel = model.minRoleLabel.ifBlank { "اشتراک بالاتر" }
            _uiState.update {
                it.copy(
                    limitNotice = VistaAiLimitNotice(
                        title = "نیاز به ارتقای اشتراک",
                        message = "مدل «${model.label}» ویژه سطح «$roleLabel» است. برای دسترسی به این مدل، اشتراک حساب خود را ارتقا دهید.",
                        reasonType = VistaAiLimitReason.LockedModel,
                        websiteUrl = VISTA_AI_UPGRADE_URL,
                    ),
                )
            }
            return
        }
        _uiState.update { it.copy(selectedModelId = model.id) }
    }

    fun toggleWebSearch() {
        val current = _uiState.value
        val allowed = current.planStatus?.webSearchAllowed ?: true
        if (!allowed) {
            showUpgradeNotice("جستجوی وب در سطح فعلی حساب شما فعال نیست.")
            return
        }
        _uiState.update { it.copy(useWebSearch = !it.useWebSearch) }
    }

    fun toggleTemporaryChat() {
        val current = _uiState.value
        val allowed = current.planStatus?.temporaryChatAllowed ?: true
        if (!allowed) {
            showUpgradeNotice("گفتگوی موقت در سطح فعلی حساب شما فعال نیست.")
            return
        }
        _uiState.update { it.copy(isTemporaryChat = !it.isTemporaryChat) }
    }

    fun openConversation(conversationId: String) {
        val uid = _uiState.value.activeUserId
        if (uid.isBlank() || conversationId.isBlank()) return
        streamJob?.cancel()
        streamJob = null
        conversationJob?.cancel()
        conversationJob = viewModelScope.launch {
            _uiState.update { current ->
                if (current.activeUserId != uid) return@update current
                current.copy(
                    isLoadingConversation = true,
                    activeConversationId = conversationId,
                    isStreaming = false,
                    isTemporaryChat = false,
                )
            }
            aiRepository.getConversation(uid, conversationId)
                .onSuccess { detail ->
                    _uiState.update { current ->
                        if (current.activeUserId != uid) return@update current
                        current.copy(
                            isLoadingConversation = false,
                            activeConversationId = detail.conversation.id,
                            activeConversationTitle = detail.conversation.title,
                            selectedModelId = detail.conversation.modelPreference.ifBlank { current.selectedModelId },
                            messages = detail.messages,
                        )
                    }
                }
                .onFailure {
                    _uiState.update { current ->
                        if (current.activeUserId != uid) return@update current
                        current.copy(isLoadingConversation = false)
                    }
                }
        }
    }

    fun deleteConversation(conversationId: String) {
        val uid = _uiState.value.activeUserId
        if (uid.isBlank()) return
        viewModelScope.launch {
            aiRepository.deleteConversation(uid, conversationId)
                .onSuccess {
                    _uiState.update { current ->
                        if (current.activeUserId != uid) return@update current
                        val isCurrent = current.activeConversationId == conversationId
                        current.copy(
                            conversations = current.conversations.filterNot { it.id == conversationId },
                            activeConversationId = if (isCurrent) null else current.activeConversationId,
                            activeConversationTitle = if (isCurrent) "" else current.activeConversationTitle,
                            messages = if (isCurrent) emptyList() else current.messages,
                        )
                    }
                }
        }
    }

    fun attachFile(filename: String, mimeType: String, bytes: ByteArray) {
        val uid = _uiState.value.activeUserId
        if (uid.isBlank()) return
        if (mimeType.startsWith("image/") && _uiState.value.planStatus?.visionAllowed == false) {
            showUpgradeNotice("تحلیل تصویر در سطح فعلی حساب شما فعال نیست.")
            return
        }
        attachmentJob?.cancel()
        attachmentJob = viewModelScope.launch {
            _uiState.update { current ->
                if (current.activeUserId != uid) return@update current
                current.copy(isUploadingAttachment = true, attachmentError = null)
            }
            aiRepository.extractAttachment(uid, filename, mimeType, bytes)
                .onSuccess { att ->
                    _uiState.update { current ->
                        if (current.activeUserId != uid) return@update current
                        current.copy(isUploadingAttachment = false, pendingAttachment = att)
                    }
                }
                .onFailure { err ->
                    val msg = err.message ?: "بارگذاری پیوست ناموفق بود."
                    if (VistaAiSseParser.isQuotaOrUpgradeError(null, null, msg)) {
                        _uiState.update { current ->
                            if (current.activeUserId != uid) return@update current
                            current.copy(
                                isUploadingAttachment = false,
                                limitNotice = buildQuotaNotice(msg),
                            )
                        }
                    } else {
                        _uiState.update { current ->
                            if (current.activeUserId != uid) return@update current
                            current.copy(isUploadingAttachment = false, attachmentError = msg)
                        }
                    }
                }
        }
    }

    fun clearAttachment() {
        _uiState.update { it.copy(pendingAttachment = null, attachmentError = null) }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        val state = _uiState.value
        val uid = state.activeUserId
        if (text.isEmpty() || uid.isBlank() || state.isStreaming) return

        // Pre-flight quota check — show Website Upgrade Sheet immediately
        if (state.usage?.exceeded == true) {
            _uiState.update { it.copy(limitNotice = buildQuotaNotice()) }
            return
        }

        val attachment = state.pendingAttachment
        val userMsgId = "local-u-${UUID.randomUUID()}"
        val asstPlaceholderId = "local-a-${UUID.randomUUID()}"

        val userMsg = VistaAiMessage(
            id = userMsgId,
            conversationId = state.activeConversationId.orEmpty(),
            role = "user",
            content = text,
        )
        val asstPlaceholder = VistaAiMessage(
            id = asstPlaceholderId,
            conversationId = state.activeConversationId.orEmpty(),
            role = "assistant",
            content = "",
            isStreaming = true,
            statusLabel = "در حال آماده‌سازی…",
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMsg + asstPlaceholder,
                isStreaming = true,
                pendingAttachment = null,
                attachmentError = null,
            )
        }

        executeStream(
            userId = uid,
            placeholderId = asstPlaceholderId,
            userLocalId = userMsgId,
            request = VistaAiChatRequest(
                message = text,
                conversationId = state.activeConversationId,
                modelPreference = state.selectedModelId,
                useWebSearch = state.useWebSearch,
                isTemporary = state.isTemporaryChat,
                attachments = listOfNotNull(attachment),
            ),
        )
    }

    fun regenerateLast() {
        val state = _uiState.value
        val uid = state.activeUserId
        if (uid.isBlank() || state.isStreaming) return

        val lastAsstIdx = state.messages.indexOfLast { it.role == "assistant" }
        val lastUser = state.messages.lastOrNull { it.role == "user" } ?: return
        val lastAsst = if (lastAsstIdx >= 0) state.messages[lastAsstIdx] else null

        if (state.usage?.exceeded == true) {
            _uiState.update { it.copy(limitNotice = buildQuotaNotice()) }
            return
        }

        val placeholderId = "local-a-${UUID.randomUUID()}"
        val placeholder = VistaAiMessage(
            id = placeholderId,
            conversationId = state.activeConversationId.orEmpty(),
            role = "assistant",
            content = "",
            isStreaming = true,
            statusLabel = "در حال تولید مجدد…",
        )

        _uiState.update { current ->
            val trimmed = if (lastAsstIdx >= 0) {
                current.messages.toMutableList().apply { set(lastAsstIdx, placeholder) }
            } else {
                current.messages + placeholder
            }
            current.copy(messages = trimmed, isStreaming = true)
        }

        val canServerRegen = lastAsst != null &&
            !lastAsst.id.startsWith("local-") &&
            !lastAsst.isError &&
            !state.activeConversationId.isNullOrBlank()

        executeStream(
            userId = uid,
            placeholderId = placeholderId,
            userLocalId = null,
            request = VistaAiChatRequest(
                message = lastUser.content,
                conversationId = state.activeConversationId,
                modelPreference = state.selectedModelId,
                useWebSearch = state.useWebSearch,
                isTemporary = state.isTemporaryChat,
                regenerateMessageId = if (canServerRegen) lastAsst?.id else null,
            ),
        )
    }

    fun stopStreaming() {
        streamJob?.cancel()
        streamJob = null
        _uiState.update { current ->
            current.copy(
                isStreaming = false,
                messages = current.messages.map { msg ->
                    if (msg.isStreaming) {
                        msg.copy(
                            isStreaming = false,
                            statusLabel = "",
                            content = msg.content.ifBlank { "پاسخ متوقف شد." },
                        )
                    } else {
                        msg
                    }
                },
            )
        }
    }

    fun sendFeedback(messageId: String, rating: String) {
        val uid = _uiState.value.activeUserId
        if (uid.isBlank() || messageId.startsWith("local-")) return
        val current = _uiState.value.messages.firstOrNull { it.id == messageId } ?: return
        val nextRating = if (current.feedback == rating) "" else rating

        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) msg.copy(feedback = nextRating) else msg
                },
            )
        }
        viewModelScope.launch {
            aiRepository.sendFeedback(uid, messageId, nextRating)
        }
    }

    fun openPlanInfoSheet() {
        val state = _uiState.value
        val role = state.planStatus?.roleDisplayName?.ifBlank { "رایگان" } ?: "رایگان"
        val pct = state.usage?.fiveHUsedPct ?: state.planStatus?.fiveHourUsedPct ?: 0
        val exceeded = state.usage?.exceeded == true
        val title = if (exceeded) "سهمیه استفاده به پایان رسید" else "پلن فعلی: $role"
        val body = if (exceeded) {
            "سقف استفاده فعلی حساب شما تکمیل شده است. برای ادامه گفتگو، سهمیه جدید تهیه کنید."
        } else {
            "مصرف پنجره فعلی: $pct٪. برای افزایش سقف استفاده و دسترسی به مدل‌های پیشرفته‌تر، اشتراک حساب خود را ارتقا دهید."
        }
        _uiState.update {
            it.copy(
                limitNotice = VistaAiLimitNotice(
                    title = title,
                    message = body,
                    reasonType = if (exceeded) VistaAiLimitReason.QuotaExceeded else VistaAiLimitReason.PlanInfo,
                    websiteUrl = VISTA_AI_UPGRADE_URL,
                    resetAtText = state.usage?.fiveHResetAt ?: state.planStatus?.fiveHourResetAt,
                ),
            )
        }
    }

    fun dismissLimitNotice() {
        _uiState.update { it.copy(limitNotice = null) }
    }

    private fun showUpgradeNotice(message: String) {
        _uiState.update {
            it.copy(
                limitNotice = VistaAiLimitNotice(
                    title = "نیاز به ارتقای اشتراک",
                    message = message,
                    reasonType = VistaAiLimitReason.UpgradeRequired,
                    websiteUrl = VISTA_AI_UPGRADE_URL,
                ),
            )
        }
    }

    private fun buildQuotaNotice(customMessage: String? = null): VistaAiLimitNotice {
        val state = _uiState.value
        val msg = customMessage?.takeIf { it.isNotBlank() }
            ?: "سهمیه استفاده حساب شما به پایان رسیده است. برای ادامه گفتگو، سهمیه جدید تهیه کنید."
        return VistaAiLimitNotice(
            title = "محدودیت سهمیه ویستا AI",
            message = msg,
            reasonType = VistaAiLimitReason.QuotaExceeded,
            websiteUrl = VISTA_AI_UPGRADE_URL,
            resetAtText = state.usage?.fiveHResetAt ?: state.planStatus?.fiveHourResetAt,
        )
    }

    private fun executeStream(
        userId: String,
        placeholderId: String,
        userLocalId: String?,
        request: VistaAiChatRequest,
    ) {
        streamJob?.cancel()
        streamJob = viewModelScope.launch {
            var currentPlaceholderId = placeholderId
            var resolvedConversationId = request.conversationId
            aiRepository.streamChat(userId, request).collect { event ->
                if (_uiState.value.activeUserId != userId) return@collect
                when (event) {
                    is VistaAiStreamEvent.Status -> {
                        _uiState.update { state ->
                            if (state.activeUserId != userId) return@update state
                            state.copy(
                                messages = state.messages.map { msg ->
                                    if (msg.id == currentPlaceholderId) {
                                        msg.copy(statusLabel = event.label)
                                    } else {
                                        msg
                                    }
                                },
                            )
                        }
                    }

                    is VistaAiStreamEvent.Meta -> {
                        if (event.conversationId.isNotBlank()) {
                            resolvedConversationId = event.conversationId
                        }
                        _uiState.update { state ->
                            if (state.activeUserId != userId) return@update state
                            val newAsstId = event.assistantMessageId.ifBlank { currentPlaceholderId }
                            val updatedMsgs = state.messages.map { msg ->
                                when {
                                    userLocalId != null && msg.id == userLocalId && event.userMessageId.isNotBlank() ->
                                        msg.copy(id = event.userMessageId, conversationId = event.conversationId)

                                    msg.id == currentPlaceholderId -> msg.copy(
                                        id = newAsstId,
                                        conversationId = event.conversationId,
                                        modelUsed = event.modelUsed.ifBlank { msg.modelUsed },
                                        sources = event.sources.ifEmpty { msg.sources },
                                    )

                                    else -> msg
                                }
                            }
                            currentPlaceholderId = newAsstId
                            state.copy(
                                activeConversationId = event.conversationId.ifBlank { state.activeConversationId },
                                activeConversationTitle = event.conversationTitle.ifBlank { state.activeConversationTitle },
                                messages = updatedMsgs,
                            )
                        }
                    }

                    is VistaAiStreamEvent.Delta -> {
                        _uiState.update { state ->
                            if (state.activeUserId != userId) return@update state
                            state.copy(
                                messages = state.messages.map { msg ->
                                    if (msg.id == currentPlaceholderId) {
                                        msg.copy(
                                            content = msg.content + event.text,
                                            statusLabel = "",
                                        )
                                    } else {
                                        msg
                                    }
                                },
                            )
                        }
                    }

                    is VistaAiStreamEvent.Done -> {
                        _uiState.update { state ->
                            if (state.activeUserId != userId) return@update state
                            val finalId = event.assistantMessageId.ifBlank { currentPlaceholderId }
                            val updated = state.messages.map { msg ->
                                if (msg.id == currentPlaceholderId) {
                                    msg.copy(
                                        id = finalId,
                                        conversationId = event.conversationId.ifBlank { msg.conversationId },
                                        content = event.answer.ifBlank { msg.content },
                                        modelUsed = event.modelUsed.ifBlank { msg.modelUsed },
                                        sources = event.sources.ifEmpty { msg.sources },
                                        isStreaming = false,
                                        statusLabel = "",
                                    )
                                } else {
                                    msg
                                }
                            }
                            currentPlaceholderId = finalId
                            state.copy(
                                isStreaming = false,
                                activeConversationId = event.conversationId.ifBlank { resolvedConversationId },
                                activeConversationTitle = event.conversationTitle.ifBlank { state.activeConversationTitle },
                                messages = updated,
                            )
                        }
                        // Quietly refresh conversation history & quota usage
                        if (_uiState.value.activeUserId == userId) {
                            refreshAfterTurn(userId)
                        }
                    }

                    is VistaAiStreamEvent.Error -> {
                        val isQuota = VistaAiSseParser.isQuotaOrUpgradeError(event.code, null, event.message)
                        val isUpgrade = event.code.equals("upgrade_required", ignoreCase = true)
                        _uiState.update { state ->
                            if (state.activeUserId != userId) return@update state
                            val updated = state.messages.map { msg ->
                                if (msg.id == currentPlaceholderId) {
                                    msg.copy(
                                        content = event.message,
                                        isStreaming = false,
                                        statusLabel = "",
                                        isError = true,
                                        errorCode = event.code.ifBlank { if (isQuota) "quota_exceeded" else "" },
                                    )
                                } else {
                                    msg
                                }
                            }
                            val notice = if (isQuota) {
                                VistaAiLimitNotice(
                                    title = if (isUpgrade) "نیاز به ارتقای اشتراک" else "محدودیت سهمیه ویستا AI",
                                    message = event.message.ifBlank {
                                        "سهمیه استفاده حساب شما به پایان رسیده است. برای ادامه گفتگو، سهمیه جدید تهیه کنید."
                                    },
                                    reasonType = if (isUpgrade) VistaAiLimitReason.UpgradeRequired else VistaAiLimitReason.QuotaExceeded,
                                    websiteUrl = VISTA_AI_UPGRADE_URL,
                                    resetAtText = state.usage?.fiveHResetAt ?: state.planStatus?.fiveHourResetAt,
                                )
                            } else {
                                state.limitNotice
                            }
                            state.copy(
                                isStreaming = false,
                                messages = updated,
                                limitNotice = notice,
                            )
                        }
                        if (isQuota && _uiState.value.activeUserId == userId) {
                            refreshAfterTurn(userId)
                        }
                    }
                }
            }
            // Ensure streaming flag resets even if stream closes cleanly without Done
            _uiState.update { state ->
                if (state.activeUserId != userId || !state.isStreaming) state
                else state.copy(
                    isStreaming = false,
                    messages = state.messages.map { msg ->
                        if (msg.id == currentPlaceholderId && msg.isStreaming) {
                            msg.copy(isStreaming = false, statusLabel = "")
                        } else {
                            msg
                        }
                    },
                )
            }
        }
    }

    private fun refreshAfterTurn(userId: String) {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            aiRepository.listConversations(userId).onSuccess { list ->
                _uiState.update { current ->
                    if (current.activeUserId != userId) return@update current
                    current.copy(conversations = list)
                }
            }
            aiRepository.refreshUsageAndPlan(userId).onSuccess { (plan, usage) ->
                _uiState.update { current ->
                    if (current.activeUserId != userId) return@update current
                    current.copy(
                        planStatus = plan ?: current.planStatus,
                        usage = usage ?: current.usage,
                    )
                }
            }
        }
    }

    override fun onCleared() {
        cancelAllInFlightJobs()
        super.onCleared()
    }
}
