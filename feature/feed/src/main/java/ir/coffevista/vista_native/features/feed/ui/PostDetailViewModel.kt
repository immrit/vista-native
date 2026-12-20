package ir.coffevista.vista_native.features.feed.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import javax.inject.Inject

import ir.coffevista.vista_native.core.database.profile.OwnProfileDao
import ir.coffevista.vista_native.core.database.profile.hasBlueBadge
import ir.coffevista.vista_native.core.database.profile.hasPremiumPrivileges
import ir.coffevista.vista_native.core.database.profile.tierCapabilities

sealed interface PostDetailUiState {
    data object Loading : PostDetailUiState
    data class Content(
        val post: FeedPost,
        val viewerUserId: String? = null,
        val viewerIsBlueTick: Boolean = false,
        val viewerHasPremiumEdit: Boolean = false,
        val viewerMaxPostChars: Int = 300,
        val isRefreshing: Boolean = false,
        val isStale: Boolean = false,
        val refreshError: String? = null,
    ) : PostDetailUiState
    data class Error(val message: String) : PostDetailUiState
}

@HiltViewModel
class PostDetailViewModel @Inject constructor(
    private val repository: FeedRepository,
    private val authStateProvider: AuthenticationStateProvider,
    savedStateHandle: SavedStateHandle,
    private val ownProfileDao: OwnProfileDao? = null,
) : ViewModel() {

    // Test constructor
    constructor(
        repository: FeedRepository,
        authStateProvider: AuthenticationStateProvider,
        savedStateHandle: SavedStateHandle,
    ) : this(
        repository = repository,
        authStateProvider = authStateProvider,
        savedStateHandle = savedStateHandle,
        ownProfileDao = null,
    )

    private var isBlueTick: Boolean = false
    private var hasPremium: Boolean = false
    private var maxPostChars: Int = 300

    private val postId: String = savedStateHandle.get<String>("reference") ?: ""
    private val _uiState = MutableStateFlow<PostDetailUiState>(PostDetailUiState.Loading)
    val uiState: StateFlow<PostDetailUiState> = _uiState.asStateFlow()
    private val postAiController = PostAiController(viewModelScope, repository)
    val postAiState: StateFlow<PostAiUiState> = postAiController.state
    private val _postSprintState = MutableStateFlow(PostSprintUiState())
    val postSprintState: StateFlow<PostSprintUiState> = _postSprintState.asStateFlow()

    init {
        if (postId.isBlank()) {
            _uiState.value = PostDetailUiState.Error("شناسه پست موجود نیست")
        } else {
            viewModelScope.launch {
                authStateProvider.state.collectLatest { authState ->
                    when (authState) {
                        is AuthenticationState.SignedIn ->
                            load(authState.context.userId)
                        is AuthenticationState.SignedOut ->
                            _uiState.value = PostDetailUiState.Error("نشست فعال نیست")
                        else -> Unit
                    }
                }
            }
        }
    }

    private suspend fun load(accountId: String) = coroutineScope {
        if (ownProfileDao != null) {
            launch {
                ownProfileDao.getOwnProfile(accountId).collectLatest { profile ->
                    isBlueTick = profile?.hasBlueBadge == true
                    hasPremium = profile?.hasPremiumPrivileges == true
                    maxPostChars = profile?.tierCapabilities?.maxPostChars ?: 300
                    val current = _uiState.value as? PostDetailUiState.Content
                    if (current != null) {
                        _uiState.value = current.copy(
                            viewerIsBlueTick = isBlueTick,
                            viewerHasPremiumEdit = hasPremium,
                            viewerMaxPostChars = maxPostChars,
                        )
                    }
                }
            }
        }
        launch {
            repository.getPostById(accountId, postId)
                .catch { error ->
                    if (_uiState.value !is PostDetailUiState.Content) {
                        _uiState.value = PostDetailUiState.Error(
                            error.message ?: "خواندن پست ناموفق بود",
                        )
                    }
                }
                .collectLatest { post ->
                    if (post != null) {
                        val current = _uiState.value as? PostDetailUiState.Content
                        _uiState.value = PostDetailUiState.Content(
                            post = post,
                            viewerUserId = accountId,
                            viewerIsBlueTick = isBlueTick,
                            viewerHasPremiumEdit = hasPremium,
                            viewerMaxPostChars = maxPostChars,
                            isRefreshing = current?.isRefreshing ?: true,
                            isStale = current?.isStale ?: false,
                            refreshError = current?.refreshError,
                        )
                    }
                }
        }
        launch {
            yield()
            refresh(accountId)
        }
        loadPostSprint()
    }

    fun refresh() {
        viewModelScope.launch {
            val authState = authStateProvider.state.value
            val accountId = (authState as? AuthenticationState.SignedIn)?.context?.userId ?: return@launch
            loadPostSprint()
            refresh(accountId)
        }
    }

    private suspend fun refresh(accountId: String) {
        val cached = (_uiState.value as? PostDetailUiState.Content)?.post
        if (cached != null) {
            _uiState.value = PostDetailUiState.Content(
                post = cached,
                viewerUserId = accountId,
                viewerIsBlueTick = isBlueTick,
                viewerHasPremiumEdit = hasPremium,
                viewerMaxPostChars = maxPostChars,
                isRefreshing = true,
            )
        }
        try {
            val refreshed = repository.refreshPost(accountId, postId)
            _uiState.value = PostDetailUiState.Content(
                post = refreshed,
                viewerUserId = accountId,
                viewerIsBlueTick = isBlueTick,
                viewerHasPremiumEdit = hasPremium,
                viewerMaxPostChars = maxPostChars,
            )
        } catch (error: Exception) {
            val current = (_uiState.value as? PostDetailUiState.Content)?.post ?: cached
            if (current != null) {
                _uiState.value = PostDetailUiState.Content(
                    post = current,
                    viewerUserId = accountId,
                    viewerIsBlueTick = isBlueTick,
                    viewerHasPremiumEdit = hasPremium,
                    viewerMaxPostChars = maxPostChars,
                    isStale = true,
                    refreshError = error.message ?: "به‌روزرسانی پست ناموفق بود",
                )
            } else {
                _uiState.value = PostDetailUiState.Error(
                    error.message ?: "پست در دسترس نیست",
                )
            }
        }
    }

    fun toggleLike(isLiked: Boolean, currentLikeCount: Long) {
        viewModelScope.launch {
            val authState = authStateProvider.state.value
            val accountId = (authState as? AuthenticationState.SignedIn)?.context?.userId ?: return@launch
            if (!isLiked) {
                runCatching { repository.trackFeedEvent(postId, "like") }
            }
            try {
                val newCount = if (isLiked) currentLikeCount - 1 else currentLikeCount + 1
                val ownerId = (_uiState.value as? PostDetailUiState.Content)?.post?.userId ?: return@launch
                repository.toggleLike(accountId, postId, ownerId, !isLiked, maxOf(0L, newCount))
            } catch (e: Exception) {
                // Ignored, repository handles rollback
            }
        }
    }

    fun toggleSave(isSaved: Boolean) {
        viewModelScope.launch {
            val authState = authStateProvider.state.value
            val accountId = (authState as? AuthenticationState.SignedIn)?.context?.userId ?: return@launch
            if (!isSaved) {
                runCatching { repository.trackFeedEvent(postId, "save") }
            }
            try {
                repository.toggleSave(accountId, postId, !isSaved)
            } catch (e: Exception) {
                // Ignored, repository handles rollback
            }
        }
    }

    fun deletePost() {
        viewModelScope.launch {
            val accountId = signedInAccountId() ?: return@launch
            runCatching { repository.deletePost(accountId, postId) }
                .onSuccess { _uiState.value = PostDetailUiState.Error("این پست حذف شد") }
        }
    }

    fun updatePostContent(
        newContent: String?,
        moderationReason: String? = null,
        clearContent: Boolean? = null,
        clearImage: Boolean? = null,
        clearVideo: Boolean? = null,
        clearMusic: Boolean? = null,
        notifyUser: Boolean? = null,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val accountId = signedInAccountId() ?: return@launch
            try {
                val updated = repository.updatePost(
                    accountId = accountId,
                    postId = postId,
                    content = newContent,
                    moderationReason = moderationReason,
                    clearContent = clearContent,
                    clearImage = clearImage,
                    clearVideo = clearVideo,
                    clearMusic = clearMusic,
                    notifyUser = notifyUser,
                )
                val current = _uiState.value as? PostDetailUiState.Content
                if (current != null) {
                    _uiState.value = current.copy(post = updated)
                }
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun reportPost(
        reason: String,
        additionalDetails: String? = null,
        onResult: ((Boolean) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val post = (_uiState.value as? PostDetailUiState.Content)?.post ?: return@launch
            try {
                repository.reportPost(post.id, post.userId, reason, additionalDetails)
                onResult?.invoke(true)
            } catch (e: Exception) {
                onResult?.invoke(false)
            }
        }
    }

    fun markNotInterested() {
        viewModelScope.launch {
            runCatching { repository.trackFeedEvent(postId, "not_interested") }
        }
    }

    fun updateEngagementVisibility(hideLikeCount: Boolean?, hideCommentCount: Boolean?) {
        viewModelScope.launch {
            val accountId = signedInAccountId() ?: return@launch
            runCatching {
                repository.updatePost(
                    accountId = accountId,
                    postId = postId,
                    hideLikeCount = hideLikeCount,
                    hideCommentCount = hideCommentCount,
                )
            }
        }
    }

    fun trackShare() {
        viewModelScope.launch { runCatching { repository.trackFeedEvent(postId, "share") } }
    }

    fun requestPostAnalysis(
        post: FeedPost,
        mode: String = "explain",
        focusInput: Boolean = false,
    ) = postAiController.open(post = post, mode = mode, focusInput = focusInput)

    fun askPostQuestion(question: String) = postAiController.askQuestion(question)

    fun retryPostAnalysis() = postAiController.retry()

    fun resetPostAiChat() = postAiController.resetChat()

    fun dismissPostAnalysis() = postAiController.dismiss()

    fun clearPostSprintError() {
        _postSprintState.value = _postSprintState.value.copy(error = null)
    }

    fun loadPostSprint() {
        viewModelScope.launch {
            _postSprintState.value = _postSprintState.value.copy(isLoading = true, error = null)
            repository.getPostSprintRoom(postId)
                .onSuccess { room ->
                    _postSprintState.value = _postSprintState.value.copy(room = room, isLoading = false, error = null)
                }
                .onFailure {
                    // Initial status fetch stays silent so unsupported/offline sprint endpoints never pollute post details.
                    _postSprintState.value = _postSprintState.value.copy(isLoading = false)
                }
        }
    }

    fun createPostSprint(
        topic: String,
        excerpt: String,
        durationMinutes: Int,
        onJoined: (conversationId: String, title: String) -> Unit,
    ) {
        viewModelScope.launch {
            _postSprintState.value = _postSprintState.value.copy(isSubmitting = true, error = null)
            repository.createPostSprintRoom(postId, topic, excerpt, durationMinutes)
                .onSuccess { room ->
                    _postSprintState.value = _postSprintState.value.copy(room = room, isSubmitting = false, error = null)
                    if (room.conversationId.isNotBlank()) {
                        onJoined(room.conversationId, "⚡ ${room.topic}")
                    }
                }
                .onFailure { err ->
                    _postSprintState.value = _postSprintState.value.copy(isSubmitting = false, error = err.message ?: "ساخت اتاق اسپرینت ناموفق بود")
                }
        }
    }

    fun joinPostSprint(
        room: ir.coffevista.vista_native.features.feed.data.PostSprintRoomDto,
        onJoined: (conversationId: String, title: String) -> Unit,
    ) {
        viewModelScope.launch {
            _postSprintState.value = _postSprintState.value.copy(isSubmitting = true, error = null)
            repository.joinPostSprintRoom(room.id)
                .onSuccess { updated ->
                    _postSprintState.value = _postSprintState.value.copy(room = updated, isSubmitting = false, error = null)
                    val targetConv = updated.conversationId.ifBlank { room.conversationId }
                    if (targetConv.isNotBlank()) {
                        onJoined(targetConv, "⚡ ${updated.topic.ifBlank { room.topic }}")
                    }
                }
                .onFailure {
                    // Fallback: even if already a member or offline, still open conversation if available
                    _postSprintState.value = _postSprintState.value.copy(isSubmitting = false)
                    if (room.conversationId.isNotBlank()) {
                        onJoined(room.conversationId, "⚡ ${room.topic}")
                    }
                }
        }
    }

    private fun signedInAccountId(): String? =
        (authStateProvider.state.value as? AuthenticationState.SignedIn)?.context?.userId
}

data class PostSprintUiState(
    val room: ir.coffevista.vista_native.features.feed.data.PostSprintRoomDto? = null,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
)
