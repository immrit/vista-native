package ir.coffevista.vista_native.features.stories.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.core.common.toSafeUserError
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.stories.data.StoryRepository
import ir.coffevista.vista_native.features.stories.domain.HighlightDto
import ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswerDto
import ir.coffevista.vista_native.features.stories.domain.StoryReplyAccessDto
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@HiltViewModel
class StoryPlayerViewModel @Inject constructor(
    val repository: StoryRepository,
    private val authStateProvider: AuthenticationStateProvider,
) : ViewModel() {

    val activeStoryUsers = repository.activeStoryUsers

    private val replyAccessCache = ConcurrentHashMap<String, StoryReplyAccessDto>()

    val currentUserId: String
        get() = (authStateProvider.state.value as? AuthenticationState.SignedIn)?.context?.userId.orEmpty()

    fun markViewed(storyId: String) {
        repository.markStoryAsViewed(storyId, currentUserId)
    }

    fun checkReplyAccess(
        storyId: String,
        fallbackCanReply: Boolean,
        onResult: (StoryReplyAccessDto) -> Unit,
    ) {
        replyAccessCache[storyId]?.let { cached ->
            onResult(cached)
            return
        }
        viewModelScope.launch {
            repository.getReplyAccess(storyId)
                .onSuccess { dto ->
                    replyAccessCache[storyId] = dto
                    onResult(dto)
                }
                .onFailure {
                    onResult(StoryReplyAccessDto(canReply = fallbackCanReply, reason = null))
                }
        }
    }

    fun deleteStory(storyId: String, onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            repository.deleteStory(storyId)
                .onSuccess { onResult(true, null) }
                .onFailure { onResult(false, it.toSafeUserError("خطا در حذف استوری")) }
        }
    }

    fun reactToStory(storyId: String, reaction: String, onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        val normalized = when (reaction.trim().lowercase()) {
            "like", "love" -> "heart"
            else -> reaction.trim()
        }
        viewModelScope.launch {
            repository.reactToStory(storyId, normalized)
                .onSuccess { onResult(true, null) }
                .onFailure { onResult(false, it.toSafeUserError("خطا در ثبت واکنش")) }
        }
    }

    fun removeReaction(storyId: String, onResult: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            repository.removeReaction(storyId)
                .onSuccess { onResult(true, null) }
                .onFailure { onResult(false, it.toSafeUserError("خطا در حذف واکنش")) }
        }
    }

    fun replyToStory(
        storyId: String,
        message: String,
        dmMirrored: Boolean = false,
        onResult: (Boolean, String?) -> Unit = { _, _ -> },
    ) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) {
            onResult(false, "متن پاسخ نمی‌تواند خالی باشد")
            return
        }
        val safeMessage = trimmed.take(MAX_REPLY_LENGTH)
        viewModelScope.launch {
            repository.replyToStory(storyId, safeMessage, dmMirrored = dmMirrored)
                .onSuccess { onResult(true, null) }
                .onFailure { err ->
                    val statusCode = (err as? retrofit2.HttpException)?.code()
                    val friendly = when (statusCode) {
                        403 -> "امکان ارسال پاسخ برای این استوری مجاز نیست"
                        404 -> "این استوری منقضی شده یا حذف شده است"
                        429 -> "تعداد پیام‌های ارسالی زیاد است. لطفاً کمی بعد تلاش کنید"
                        else -> err.toSafeUserError("خطا در ارسال پاسخ")
                    }
                    onResult(false, friendly)
                }
        }
    }

    fun votePoll(storyId: String, elementId: String, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(storyId, elementId, optionIndex)
        }
    }

    fun votePoll(storyId: String, optionId: String) {
        viewModelScope.launch {
            repository.votePoll(storyId, optionId)
        }
    }

    fun reportStory(storyId: String, reason: String, details: String = "", onResult: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            repository.reportStory(storyId, reason, details)
                .onSuccess { onResult(true, null) }
                .onFailure { onResult(false, it.toSafeUserError("خطا در ثبت گزارش")) }
        }
    }

    fun answerQuestion(storyId: String, elementId: String, answer: String, onResult: (Boolean, String?) -> Unit) {
        val trimmed = answer.trim()
        if (trimmed.isEmpty()) {
            onResult(false, "پاسخ نمی‌تواند خالی باشد")
            return
        }
        viewModelScope.launch {
            repository.answerQuestion(storyId, elementId, trimmed.take(300))
                .onSuccess { onResult(true, null) }
                .onFailure { onResult(false, it.toSafeUserError("خطا در ثبت پاسخ")) }
        }
    }

    fun loadUserHighlights(onResult: (List<HighlightDto>) -> Unit) {
        if (currentUserId.isBlank()) {
            onResult(emptyList())
            return
        }
        viewModelScope.launch {
            val res = repository.getUserHighlights(currentUserId)
            onResult(res.getOrDefault(emptyList()))
        }
    }

    fun addToHighlight(highlight: HighlightDto, storyId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val updatedStoryIds = (highlight.storyIds + storyId).distinct()
            repository.updateHighlight(
                highlightId = highlight.id,
                storyIds = updatedStoryIds,
            ).onSuccess { onResult(true) }.onFailure { onResult(false) }
        }
    }

    fun createHighlight(title: String, coverUrl: String?, storyId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            repository.createHighlight(
                title = title.trim(),
                coverUrl = coverUrl,
                storyIds = listOf(storyId),
            ).onSuccess { onResult(true) }.onFailure { onResult(false) }
        }
    }

    fun loadQuestionAnswers(
        storyId: String,
        onResult: (Result<List<StoryQuestionAnswerDto>>) -> Unit,
    ) {
        viewModelScope.launch {
            onResult(repository.getQuestionAnswers(storyId))
        }
    }

    companion object {
        const val MAX_REPLY_LENGTH = 500
    }
}
