package ir.coffevista.vista_native.features.feed.ui

import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import ir.coffevista.vista_native.features.feed.data.SocialAiChatTurnDto
import ir.coffevista.vista_native.features.feed.data.SocialCommentsSummaryDto
import ir.coffevista.vista_native.features.feed.data.SocialPostAnalysisDto
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class PostAiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val usedWeb: Boolean = false,
    val isError: Boolean = false,
    val providerUsed: String? = null,
)

data class PostAiUiState(
    val post: FeedPost? = null,
    val mode: String = "explain",
    val isLoading: Boolean = false,
    val result: SocialPostAnalysisDto? = null,
    val commentsSummary: SocialCommentsSummaryDto? = null,
    val messages: List<PostAiChatMessage> = emptyList(),
    val isSendingMessage: Boolean = false,
    val suggestedQuestions: List<String> = emptyList(),
    val error: String? = null,
    val focusInputOnOpen: Boolean = false,
)

data class CommentsSummaryUiState(
    val isVisible: Boolean = false,
    val isLoading: Boolean = false,
    val result: SocialCommentsSummaryDto? = null,
    val error: String? = null,
)

class PostAiController(
    private val scope: CoroutineScope,
    private val feedRepository: FeedRepository,
) {
    private val _state = MutableStateFlow(PostAiUiState())
    val state: StateFlow<PostAiUiState> = _state.asStateFlow()

    private val postAnalysisCache = mutableMapOf<Pair<String, String>, SocialPostAnalysisDto>()
    private val commentsSummaryCache = mutableMapOf<String, SocialCommentsSummaryDto>()
    private var activeLoadJob: Job? = null
    private var activeAskJob: Job? = null

    fun open(
        post: FeedPost,
        mode: String = "explain",
        focusInput: Boolean = false,
    ) {
        val normalizedMode = normalizeMode(mode)
        val samePost = _state.value.post?.id == post.id
        if (!samePost) {
            activeAskJob?.cancel()
        }
        activeLoadJob?.cancel()

        val existingMessages = if (samePost) _state.value.messages else emptyList()
        val cachedAnalysis = if (normalizedMode != "comments_summary") {
            postAnalysisCache[post.id to normalizedMode]
        } else {
            null
        }
        val cachedComments = if (normalizedMode == "comments_summary") {
            commentsSummaryCache[post.id]
        } else {
            null
        }

        val hasCached = cachedAnalysis != null || cachedComments != null
        _state.value = PostAiUiState(
            post = post,
            mode = normalizedMode,
            isLoading = !hasCached,
            result = cachedAnalysis,
            commentsSummary = cachedComments,
            messages = existingMessages,
            isSendingMessage = samePost && _state.value.isSendingMessage,
            suggestedQuestions = resolveSuggestions(
                explicit = cachedAnalysis?.suggestedQuestions.orEmpty(),
                mode = normalizedMode,
                post = post,
                currentSuggestions = if (samePost) _state.value.suggestedQuestions else emptyList(),
            ),
            error = null,
            focusInputOnOpen = focusInput,
        )

        if (!hasCached) {
            fetchModeData(post, normalizedMode)
        }
    }

    fun selectMode(mode: String) {
        val post = _state.value.post ?: return
        open(post = post, mode = mode, focusInput = false)
    }

    fun retry() {
        val current = _state.value
        val post = current.post ?: return
        activeLoadJob?.cancel()
        _state.update {
            it.copy(
                isLoading = true,
                error = null,
            )
        }
        fetchModeData(post, current.mode)
    }

    fun askQuestion(rawQuestion: String) {
        val question = rawQuestion.trim()
        val current = _state.value
        val post = current.post ?: return
        if (question.isBlank() || current.isSendingMessage) return

        val history = buildHistory(current)
        val userBubble = PostAiChatMessage(isUser = true, text = question)
        _state.update {
            it.copy(
                messages = it.messages + userBubble,
                isSendingMessage = true,
                focusInputOnOpen = false,
            )
        }

        activeAskJob?.cancel()
        activeAskJob = scope.launch {
            feedRepository.askAboutPost(
                postId = post.id,
                question = question,
                history = history,
            ).onSuccess { dto ->
                val aiBubble = PostAiChatMessage(
                    isUser = false,
                    text = dto.answer.ifBlank { "پاسخی دریافت نشد؛ لطفاً سوال را دقیق‌تر بپرسید." },
                    usedWeb = dto.usedWeb,
                    providerUsed = dto.providerUsed,
                )
                _state.update { latest ->
                    if (latest.post?.id != post.id) {
                        latest
                    } else {
                        latest.copy(
                            messages = latest.messages + aiBubble,
                            isSendingMessage = false,
                            suggestedQuestions = dto.suggestedQuestions.takeIf { it.isNotEmpty() }
                                ?: defaultSuggestionsFor(latest.mode, post),
                        )
                    }
                }
            }.onFailure { err ->
                val errBubble = PostAiChatMessage(
                    isUser = false,
                    text = err.message?.takeIf { it.isNotBlank() }
                        ?: "دریافت پاسخ هوشمند با خطا مواجه شد.",
                    isError = true,
                )
                _state.update { latest ->
                    if (latest.post?.id != post.id) {
                        latest
                    } else {
                        latest.copy(
                            messages = latest.messages + errBubble,
                            isSendingMessage = false,
                        )
                    }
                }
            }
        }
    }

    fun resetChat() {
        activeAskJob?.cancel()
        _state.update { current ->
            val post = current.post ?: return@update current
            current.copy(
                messages = emptyList(),
                isSendingMessage = false,
                suggestedQuestions = resolveSuggestions(
                    explicit = current.result?.suggestedQuestions.orEmpty(),
                    mode = current.mode,
                    post = post,
                    currentSuggestions = emptyList(),
                ),
            )
        }
    }

    fun dismiss() {
        activeLoadJob?.cancel()
        activeAskJob?.cancel()
        _state.value = PostAiUiState()
    }

    private fun fetchModeData(post: FeedPost, mode: String) {
        activeLoadJob = scope.launch {
            if (mode == "comments_summary") {
                feedRepository.summarizePostComments(post.id)
                    .onSuccess { dto ->
                        commentsSummaryCache[post.id] = dto
                        _state.update { latest ->
                            if (latest.post?.id == post.id && latest.mode == mode) {
                                latest.copy(
                                    isLoading = false,
                                    commentsSummary = dto,
                                    error = null,
                                    suggestedQuestions = latest.suggestedQuestions.ifEmpty {
                                        defaultSuggestionsFor(mode, post)
                                    },
                                )
                            } else {
                                latest
                            }
                        }
                    }
                    .onFailure { err ->
                        _state.update { latest ->
                            if (latest.post?.id == post.id && latest.mode == mode) {
                                latest.copy(
                                    isLoading = false,
                                    error = err.message?.takeIf { it.isNotBlank() }
                                        ?: "جمع‌بندی نظرات با خطا مواجه شد.",
                                )
                            } else {
                                latest
                            }
                        }
                    }
            } else {
                feedRepository.analyzePost(post.id, mode)
                    .onSuccess { dto ->
                        postAnalysisCache[post.id to mode] = dto
                        _state.update { latest ->
                            if (latest.post?.id == post.id && latest.mode == mode) {
                                latest.copy(
                                    isLoading = false,
                                    result = dto,
                                    error = null,
                                    suggestedQuestions = dto.suggestedQuestions.takeIf { it.isNotEmpty() }
                                        ?: defaultSuggestionsFor(mode, post),
                                )
                            } else {
                                latest
                            }
                        }
                    }
                    .onFailure { err ->
                        _state.update { latest ->
                            if (latest.post?.id == post.id && latest.mode == mode) {
                                latest.copy(
                                    isLoading = false,
                                    error = err.message?.takeIf { it.isNotBlank() }
                                        ?: "تحلیل هوشمند پست با خطا مواجه شد.",
                                )
                            } else {
                                latest
                            }
                        }
                    }
            }
        }
    }

    private fun buildHistory(state: PostAiUiState): List<SocialAiChatTurnDto> {
        val turns = mutableListOf<SocialAiChatTurnDto>()
        val seedSummary = state.result?.summary?.takeIf { it.isNotBlank() }
            ?: state.commentsSummary?.summary?.takeIf { it.isNotBlank() }
        if (seedSummary != null && state.messages.isEmpty()) {
            turns += SocialAiChatTurnDto(role = "assistant", content = seedSummary)
        }
        state.messages
            .filter { !it.isError && it.text.isNotBlank() }
            .takeLast(8)
            .forEach { msg ->
                turns += SocialAiChatTurnDto(
                    role = if (msg.isUser) "user" else "assistant",
                    content = msg.text,
                )
            }
        return turns.takeLast(8)
    }

    private fun normalizeMode(mode: String): String = when (mode.trim().lowercase()) {
        "fact_check" -> "fact_check"
        "comments_summary" -> "comments_summary"
        else -> "explain"
    }

    private fun resolveSuggestions(
        explicit: List<String>,
        mode: String,
        post: FeedPost,
        currentSuggestions: List<String>,
    ): List<String> {
        if (explicit.isNotEmpty()) return explicit
        if (currentSuggestions.isNotEmpty()) return currentSuggestions
        return defaultSuggestionsFor(mode, post)
    }

    private fun defaultSuggestionsFor(mode: String, post: FeedPost): List<String> = when (mode) {
        "fact_check" -> listOf(
            "منبع یا دلیل این ادعا چیه؟",
            "دیدگاه مخالف این موضوع چیه؟",
            "به‌صورت خلاصه جمع‌بندی کن",
        )
        "comments_summary" -> listOf(
            "بیشتر کامنت‌ها موافقن یا مخالف؟",
            "جالب‌ترین نکته نظرات چیه؟",
            "یه جمع‌بندی دوخطی بگو",
        )
        else -> buildList {
            add("نکته پنهان یا کنایه پست چیه؟")
            if (post.commentCount > 0) {
                add("واکنش کاربرا تو نظرات چطور بوده؟")
            } else {
                add("این موضوع دقیقاً به چی اشاره داره؟")
            }
            add("خیلی ساده و خودمونی توضیح بده")
        }
    }
}
