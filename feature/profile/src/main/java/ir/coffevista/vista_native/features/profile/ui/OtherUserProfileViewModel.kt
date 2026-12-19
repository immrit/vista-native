package ir.coffevista.vista_native.features.profile.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.profile.data.FollowMutationResult
import ir.coffevista.vista_native.features.profile.data.ProfileHighlightDto
import ir.coffevista.vista_native.features.profile.data.ProfileRefreshResult
import ir.coffevista.vista_native.features.profile.data.UserProfileRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class OtherUserProfileViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: UserProfileRepository,
    authenticationStateProvider: AuthenticationStateProvider,
) : ViewModel() {
    private val profileUserId: String = requireNotNull(savedStateHandle[PROFILE_USER_ID_KEY])
    private val viewerAccountId: String? =
        (authenticationStateProvider.state.value as? AuthenticationState.SignedIn)
            ?.context
            ?.userId

    private val mutableUiState = MutableStateFlow(OtherUserProfileUiState())
    val uiState: StateFlow<OtherUserProfileUiState> = mutableUiState.asStateFlow()

    private val _highlights = MutableStateFlow<List<ProfileHighlightDto>>(emptyList())
    val highlights: StateFlow<List<ProfileHighlightDto>> = _highlights.asStateFlow()

    private val _activeNote = MutableStateFlow<ir.coffevista.vista_native.features.profile.data.ProfileNoteDto?>(null)
    val activeNote: StateFlow<ir.coffevista.vista_native.features.profile.data.ProfileNoteDto?> = _activeNote.asStateFlow()

    private val effectChannel = Channel<OtherUserProfileEffect>(Channel.BUFFERED)
    val effects = effectChannel.receiveAsFlow()

    private val _profileAiState = MutableStateFlow(ProfileAiUiState())
    val profileAiState: StateFlow<ProfileAiUiState> = _profileAiState.asStateFlow()
    private val profileAiCache = mutableMapOf<String, ir.coffevista.vista_native.features.profile.data.SocialProfileAnalysisDto>()

    fun analyzeProfile(mode: String = "insight", forceRefresh: Boolean = false) {
        val targetUserId = mutableUiState.value.profile?.userId?.takeIf { it.isNotBlank() } ?: profileUserId
        val existingMessages = _profileAiState.value.messages
        val existingSuggestions = _profileAiState.value.suggestedQuestions
        if (!forceRefresh) {
            profileAiCache[mode]?.let { cached ->
                _profileAiState.value = ProfileAiUiState(
                    isVisible = true,
                    mode = mode,
                    isLoading = false,
                    result = cached,
                    messages = existingMessages,
                    suggestedQuestions = cached.suggestedQuestions.ifEmpty {
                        existingSuggestions.ifEmpty { defaultOtherProfileSuggestions(mode) }
                    },
                    error = null,
                )
                return
            }
        }
        _profileAiState.value = ProfileAiUiState(
            isVisible = true,
            mode = mode,
            isLoading = true,
            messages = existingMessages,
            suggestedQuestions = existingSuggestions,
        )
        viewModelScope.launch {
            repository.analyzePublicProfile(targetUserId, mode)
                .onSuccess { dto ->
                    profileAiCache[mode] = dto
                    _profileAiState.update { current ->
                        if (current.isVisible && current.mode == mode) {
                            current.copy(
                                isLoading = false,
                                result = dto,
                                suggestedQuestions = dto.suggestedQuestions.ifEmpty {
                                    defaultOtherProfileSuggestions(mode)
                                },
                                error = null,
                            )
                        } else {
                            current
                        }
                    }
                }
                .onFailure { err ->
                    _profileAiState.update { current ->
                        if (current.isVisible && current.mode == mode) {
                            current.copy(
                                isLoading = false,
                                error = err.message?.takeIf { it.isNotBlank() } ?: "تحلیل هوشمند پروفایل با خطا مواجه شد",
                            )
                        } else {
                            current
                        }
                    }
                }
        }
    }

    fun askProfileQuestion(rawQuestion: String) {
        val targetUserId = mutableUiState.value.profile?.userId?.takeIf { it.isNotBlank() } ?: profileUserId
        val question = rawQuestion.trim()
        val current = _profileAiState.value
        if (question.isBlank() || current.isSendingMessage) return

        val history = buildList {
            current.result?.summary?.takeIf { it.isNotBlank() }?.let { seed ->
                if (current.messages.isEmpty()) {
                    add(ir.coffevista.vista_native.features.profile.data.SocialProfileChatTurnDto("assistant", seed))
                }
            }
            current.messages
                .filter { !it.isError && it.text.isNotBlank() }
                .takeLast(8)
                .forEach { msg ->
                    add(
                        ir.coffevista.vista_native.features.profile.data.SocialProfileChatTurnDto(
                            role = if (msg.isUser) "user" else "assistant",
                            content = msg.text,
                        ),
                    )
                }
        }.takeLast(8)

        _profileAiState.update {
            it.copy(
                messages = it.messages + ProfileAiChatMessage(isUser = true, text = question),
                isSendingMessage = true,
            )
        }
        viewModelScope.launch {
            repository.askAboutPublicProfile(
                userId = targetUserId,
                question = question,
                history = history,
            ).onSuccess { dto ->
                _profileAiState.update { latest ->
                    if (!latest.isVisible) latest
                    else latest.copy(
                        messages = latest.messages + ProfileAiChatMessage(
                            isUser = false,
                            text = dto.answer.ifBlank { "پاسخی دریافت نشد." },
                        ),
                        isSendingMessage = false,
                        suggestedQuestions = dto.suggestedQuestions.ifEmpty {
                            defaultOtherProfileSuggestions(latest.mode)
                        },
                    )
                }
            }.onFailure { err ->
                _profileAiState.update { latest ->
                    if (!latest.isVisible) latest
                    else latest.copy(
                        messages = latest.messages + ProfileAiChatMessage(
                            isUser = false,
                            text = err.message?.takeIf { it.isNotBlank() } ?: "گفتگو با خطا مواجه شد",
                            isError = true,
                        ),
                        isSendingMessage = false,
                    )
                }
            }
        }
    }

    fun resetProfileAiChat() {
        _profileAiState.update { current ->
            current.copy(
                messages = emptyList(),
                isSendingMessage = false,
                suggestedQuestions = current.result?.suggestedQuestions?.takeIf { it.isNotEmpty() }
                    ?: defaultOtherProfileSuggestions(current.mode),
            )
        }
    }

    private fun defaultOtherProfileSuggestions(mode: String): List<String> = when (mode) {
        "roast" -> listOf(
            "یه شوخی باحال دیگه بگو",
            "نقطه قوت واقعی این پیج چیه؟",
            "یه کامنت بامزه زیر پستش پیشنهاد بده",
        )
        "compatibility" -> listOf(
            "بیشترین نقطه مشترک ما کجاست؟",
            "چه موضوعی برای شروع گفتگو بهتره؟",
            "تفاوت اصلی سبک نوشتارمون چیه؟",
        )
        else -> listOf(
            "سبک و لحن این کاربر چطوره؟",
            "دغدغه اصلی پست‌هاش چیه؟",
            "یه پیشنهاد برای شروع گفتگو بده",
        )
    }

    fun dismissProfileAi() {
        _profileAiState.value = ProfileAiUiState()
    }

    init {
        val viewer = viewerAccountId
        if (viewer == null) {
            mutableUiState.update {
                it.copy(
                    isInitialLoading = false,
                    initialError = ir.coffevista.vista_native.core.common.AppError(
                        kind = ir.coffevista.vista_native.core.common.ErrorKind.UNAUTHORIZED,
                        messageFa = "برای مشاهده نمایه وارد حساب شوید",
                    ),
                )
            }
        } else if (viewer == profileUserId) {
            mutableUiState.update { it.copy(isInitialLoading = false) }
            viewModelScope.launch {
                effectChannel.send(OtherUserProfileEffect.RedirectToOwnProfile)
            }
        } else {
            observeProfile(viewer)
            refresh(viewer)
        }
    }

    fun onAction(action: OtherUserProfileAction) {
        when (action) {
            OtherUserProfileAction.Refresh -> {
                if (mutableUiState.value.followMutationPending == null) {
                    viewerAccountId?.let(::refresh)
                }
            }
            OtherUserProfileAction.Retry -> viewerAccountId?.let(::refresh)
            OtherUserProfileAction.FollowClicked -> mutate(following = true)
            OtherUserProfileAction.UnfollowClicked -> mutate(following = false)
            OtherUserProfileAction.BackClicked -> viewModelScope.launch {
                effectChannel.send(OtherUserProfileEffect.NavigateBack)
            }
        }
    }

    private fun observeProfile(viewer: String) {
        viewModelScope.launch {
            repository.observeProfile(viewer, profileUserId).collect { profile ->
                if (profile != null) {
                    mutableUiState.update {
                        it.copy(
                            isInitialLoading = false,
                            profile = profile,
                            initialError = null,
                            userNotFound = false,
                        )
                    }
                }
            }
        }
    }

    private fun refresh(viewer: String) {
        viewModelScope.launch {
            launch {
                _highlights.value = repository.getUserHighlights(profileUserId)
            }
            launch {
                val batchResult = repository.getBatchNotes(listOf(profileUserId))
                _activeNote.value = batchResult.getOrNull()?.get(profileUserId)
            }
            val hadContent = mutableUiState.value.profile != null
            mutableUiState.update {
                it.copy(
                    isInitialLoading = !hadContent,
                    isRefreshing = hadContent,
                    initialError = null,
                    userNotFound = false,
                    followMutationError = null,
                )
            }
            when (val result = repository.refreshProfile(viewer, profileUserId)) {
                ProfileRefreshResult.Success -> mutableUiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isStale = false,
                    )
                }
                ProfileRefreshResult.SelfProfile -> {
                    mutableUiState.update {
                        it.copy(isInitialLoading = false, isRefreshing = false)
                    }
                    effectChannel.send(OtherUserProfileEffect.RedirectToOwnProfile)
                }
                is ProfileRefreshResult.Failure -> {
                    val notFound = result.error.code == PROFILE_NOT_FOUND_CODE
                    mutableUiState.update {
                        it.copy(
                            isInitialLoading = false,
                            isRefreshing = false,
                            isStale = result.hadCache,
                            initialError = result.error.takeUnless { result.hadCache || notFound },
                            userNotFound = notFound && !result.hadCache,
                        )
                    }
                    if (result.hadCache) {
                        effectChannel.send(
                            OtherUserProfileEffect.ShowSnackbar(result.error.messageFa),
                        )
                    }
                }
            }
        }
    }

    private fun mutate(following: Boolean) {
        val viewer = viewerAccountId ?: return
        if (mutableUiState.value.followMutationPending != null) return
        mutableUiState.update {
            it.copy(
                followMutationPending = if (following) {
                    FollowMutationPending.Follow
                } else {
                    FollowMutationPending.Unfollow
                },
                followMutationError = null,
            )
        }
        viewModelScope.launch {
            val result = if (following) {
                repository.follow(viewer, profileUserId)
            } else {
                repository.unfollow(viewer, profileUserId)
            }
            when (result) {
                is FollowMutationResult.Success -> mutableUiState.update {
                    it.copy(followMutationPending = null, followMutationError = null)
                }
                is FollowMutationResult.Failure -> {
                    mutableUiState.update {
                        it.copy(
                            followMutationPending = null,
                            followMutationError = result.error,
                        )
                    }
                    effectChannel.send(
                        OtherUserProfileEffect.ShowSnackbar(result.error.messageFa),
                    )
                }
                FollowMutationResult.IgnoredConcurrent -> mutableUiState.update {
                    it.copy(followMutationPending = null)
                }
                FollowMutationResult.Unavailable -> {
                    mutableUiState.update { it.copy(followMutationPending = null) }
                    effectChannel.send(
                        OtherUserProfileEffect.ShowSnackbar("این عملیات برای این نمایه در دسترس نیست"),
                    )
                }
            }
        }
    }

    fun reportProfile(
        reason: String,
        additionalDetails: String? = null,
        onResult: (Boolean, String?) -> Unit,
    ) {
        viewModelScope.launch {
            repository.reportProfile(profileUserId, reason, additionalDetails)
                .onSuccess { onResult(true, null) }
                .onFailure { error -> onResult(false, error.message) }
        }
    }

    companion object {
        const val PROFILE_USER_ID_KEY = "userId"
        private const val PROFILE_NOT_FOUND_CODE = "PROFILE_NOT_FOUND"
    }
}
