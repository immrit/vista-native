package ir.coffevista.vista_native.features.feed.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.core.database.profile.OwnProfileDao
import ir.coffevista.vista_native.core.database.profile.hasBlueBadge
import ir.coffevista.vista_native.core.database.profile.hasPremiumPrivileges
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.feed.data.FeedAppendResult
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import javax.inject.Inject

data class ProfilePostsUiState(
    val posts: List<FeedPost> = emptyList(),
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isAppending: Boolean = false,
    val isOffline: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
    val appendError: String? = null,
    val viewerUserId: String? = null,
    val viewerIsBlueTick: Boolean = false,
    val viewerHasPremiumEdit: Boolean = false,
)

@HiltViewModel
class ProfilePostsViewModel @Inject constructor(
    private val repository: FeedRepository,
    private val authStateProvider: AuthenticationStateProvider,
    private val ownProfileDao: OwnProfileDao? = null,
) : ViewModel() {

    // Test constructor
    constructor(
        repository: FeedRepository,
        authStateProvider: AuthenticationStateProvider,
    ) : this(
        repository = repository,
        authStateProvider = authStateProvider,
        ownProfileDao = null,
    )

    private val _uiState = MutableStateFlow(ProfilePostsUiState())
    val uiState: StateFlow<ProfilePostsUiState> = _uiState.asStateFlow()

    private val _postAiState = MutableStateFlow(PostAiUiState())
    val postAiState: StateFlow<PostAiUiState> = _postAiState.asStateFlow()

    fun requestPostAnalysis(post: FeedPost, mode: String = "explain") {
        _postAiState.value = PostAiUiState(
            post = post,
            mode = mode,
            isLoading = true,
        )
        viewModelScope.launch {
            repository.analyzePost(post.id, mode)
                .onSuccess { dto ->
                    _postAiState.update { current ->
                        if (current.post?.id == post.id && current.mode == mode) {
                            current.copy(isLoading = false, result = dto, error = null)
                        } else {
                            current
                        }
                    }
                }
                .onFailure { err ->
                    _postAiState.update { current ->
                        if (current.post?.id == post.id && current.mode == mode) {
                            current.copy(
                                isLoading = false,
                                error = err.message ?: "تحلیل هوشمند پست با خطا مواجه شد",
                            )
                        } else {
                            current
                        }
                    }
                }
        }
    }

    fun dismissPostAnalysis() {
        _postAiState.value = PostAiUiState()
    }

    private var targetUserId: String? = null
    private var accountId: String? = null
    private var bindJob: Job? = null

    fun bind(userId: String) {
        if (targetUserId == userId && bindJob?.isActive == true) return
        targetUserId = userId
        bindJob?.cancel()
        _uiState.value = ProfilePostsUiState()
        bindJob = viewModelScope.launch {
            authStateProvider.state.collectLatest { authState ->
                if (authState is AuthenticationState.SignedIn) {
                    accountId = authState.context.userId
                    load(authState.context.userId, userId)
                }
            }
        }
    }

    private suspend fun load(accountId: String, userId: String) = coroutineScope {
        if (ownProfileDao != null) {
            launch {
                ownProfileDao.getOwnProfile(accountId).collectLatest { profile ->
                    val isBlue = profile?.hasBlueBadge == true
                    val hasPremium = profile?.hasPremiumPrivileges == true
                    _uiState.update {
                        it.copy(
                            viewerUserId = accountId,
                            viewerIsBlueTick = isBlue,
                            viewerHasPremiumEdit = hasPremium,
                        )
                    }
                }
            }
        } else {
            _uiState.update { it.copy(viewerUserId = accountId) }
        }
        launch {
            repository.observeUserPosts(accountId, userId).collectLatest { snapshot ->
                _uiState.update {
                    it.copy(
                        posts = snapshot.posts,
                        hasMore = snapshot.hasMore,
                        isInitialLoading = it.isInitialLoading && snapshot.posts.isEmpty(),
                    )
                }
            }
        }
        launch {
            yield()
            refresh()
        }
    }

    fun refresh() {
        val account = accountId ?: return
        val target = targetUserId ?: return
        _uiState.update {
            it.copy(
                isRefreshing = it.posts.isNotEmpty(),
                isInitialLoading = it.posts.isEmpty(),
                error = null,
            )
        }
        viewModelScope.launch {
            try {
                repository.refreshUserPosts(account, target)
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isOffline = false,
                        error = null,
                    )
                }
            } catch (error: Exception) {
                val userFriendlyMessage = when {
                    error is java.io.IOException -> "خطا در برقراری ارتباط با سرور. لطفاً اتصال اینترنت را بررسی کنید."
                    error is kotlinx.serialization.SerializationException -> "خطا در پردازش اطلاعات پست‌ها"
                    error.message?.contains("EOF", ignoreCase = true) == true -> "پاسخ سرور ناقص دریافت شد. لطفاً دوباره تلاش کنید."
                    else -> "دریافت پست‌های نمایه ناموفق بود"
                }
                _uiState.update {
                    it.copy(
                        isInitialLoading = false,
                        isRefreshing = false,
                        isOffline = it.posts.isNotEmpty(),
                        error = if (it.posts.isEmpty()) userFriendlyMessage else null,
                    )
                }
            }
        }
    }

    fun loadMore() {
        val account = accountId ?: return
        val target = targetUserId ?: return
        val current = _uiState.value
        if (
            current.isInitialLoading ||
            current.isRefreshing ||
            current.isAppending ||
            !current.hasMore
        ) return
        _uiState.update { it.copy(isAppending = true, appendError = null) }
        viewModelScope.launch {
            try {
                val result = repository.loadMoreUserPosts(account, target)
                _uiState.update {
                    when (result) {
                        is FeedAppendResult.Appended -> it.copy(
                            isAppending = false,
                            hasMore = result.hasMore,
                        )
                        FeedAppendResult.EndReached -> it.copy(
                            isAppending = false,
                            hasMore = false,
                        )
                        FeedAppendResult.IgnoredAlreadyLoading ->
                            it.copy(isAppending = false)
                    }
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isAppending = false,
                        appendError = "بارگذاری پست‌های بیشتر ناموفق بود",
                    )
                }
            }
        }
    }

    fun toggleLike(postId: String, isLiked: Boolean, currentLikeCount: Long) {
        val accountId = accountId ?: return
        viewModelScope.launch {
            try {
                val newCount = if (isLiked) currentLikeCount - 1 else currentLikeCount + 1
                val ownerId = _uiState.value.posts
                    .firstOrNull { it.id == postId }?.userId ?: return@launch
                repository.toggleLike(accountId, postId, ownerId, !isLiked, maxOf(0L, newCount))
            } catch (e: Exception) {
                // Ignored, repository handles rollback
            }
        }
    }

    fun toggleSave(postId: String, isSaved: Boolean) {
        val accountId = accountId ?: return
        viewModelScope.launch {
            try {
                repository.toggleSave(accountId, postId, !isSaved)
            } catch (e: Exception) {
                // Ignored, repository handles rollback
            }
        }
    }

    fun deletePost(postId: String) {
        val account = accountId ?: return
        viewModelScope.launch {
            try {
                repository.deletePost(account, postId)
                _uiState.update { current ->
                    current.copy(posts = current.posts.filterNot { it.id == postId })
                }
            } catch (_: Exception) {
                // Ignore or handle
            }
        }
    }

    fun updatePostContent(
        postId: String,
        newContent: String?,
        moderationReason: String? = null,
        clearContent: Boolean? = null,
        clearImage: Boolean? = null,
        clearVideo: Boolean? = null,
        clearMusic: Boolean? = null,
        notifyUser: Boolean? = null,
        onResult: (Boolean) -> Unit,
    ) {
        val account = accountId ?: return
        viewModelScope.launch {
            try {
                repository.updatePost(
                    accountId = account,
                    postId = postId,
                    content = newContent,
                    moderationReason = moderationReason,
                    clearContent = clearContent,
                    clearImage = clearImage,
                    clearVideo = clearVideo,
                    clearMusic = clearMusic,
                    notifyUser = notifyUser,
                )
                _uiState.update { current ->
                    current.copy(
                        posts = current.posts.map { post ->
                            if (post.id == postId) {
                                post.copy(
                                    content = if (clearContent == true) "" else (newContent ?: post.content),
                                    editedByVista = moderationReason != null || post.editedByVista,
                                    moderationReason = moderationReason ?: post.moderationReason,
                                    imageUrl = if (clearImage == true) null else post.imageUrl,
                                    imageUrls = if (clearImage == true) emptyList() else post.imageUrls,
                                    videoUrl = if (clearVideo == true) null else post.videoUrl,
                                    musicUrl = if (clearMusic == true) null else post.musicUrl,
                                )
                            } else post
                        }
                    )
                }
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun updateEngagementVisibility(
        postId: String,
        hideLikeCount: Boolean?,
        hideCommentCount: Boolean?,
    ) {
        val account = accountId ?: return
        viewModelScope.launch {
            try {
                repository.updatePost(
                    accountId = account,
                    postId = postId,
                    hideLikeCount = hideLikeCount,
                    hideCommentCount = hideCommentCount,
                )
                _uiState.update { current ->
                    current.copy(
                        posts = current.posts.map { post ->
                            if (post.id == postId) {
                                post.copy(
                                    hideLikeCount = hideLikeCount ?: post.hideLikeCount,
                                    hideCommentCount = hideCommentCount ?: post.hideCommentCount,
                                )
                            } else post
                        }
                    )
                }
            } catch (_: Exception) {}
        }
    }

    fun reportPost(
        postId: String,
        reportedUserId: String,
        reason: String,
        additionalDetails: String? = null,
        onResult: ((Boolean) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                repository.reportPost(
                    postId = postId,
                    reportedUserId = reportedUserId,
                    reason = reason,
                    additionalDetails = additionalDetails,
                )
                onResult?.invoke(true)
            } catch (e: Exception) {
                onResult?.invoke(false)
            }
        }
    }
}
