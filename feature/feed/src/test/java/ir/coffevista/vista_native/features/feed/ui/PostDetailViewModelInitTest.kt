package ir.coffevista.vista_native.features.feed.ui

import androidx.lifecycle.SavedStateHandle
import ir.coffevista.vista_native.core.model.session.AuthenticatedContext
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.feed.data.FeedAppendResult
import ir.coffevista.vista_native.features.feed.data.FeedKind
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRefreshResult
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import ir.coffevista.vista_native.features.feed.data.FeedSnapshot
import ir.coffevista.vista_native.features.feed.data.PostSprintRoomDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PostDetailViewModelInitTest {

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initOnImmediateDispatcherInitializesSprintAndAiStateWithoutNpe() {
        val repo = object : FeedRepository {
            override fun observeFeed(accountId: String, kind: FeedKind): Flow<FeedSnapshot> = emptyFlow()
            override fun getPostById(accountId: String, postId: String): Flow<FeedPost?> = emptyFlow()
            override fun observeUserPosts(accountId: String, userId: String): Flow<FeedSnapshot> = emptyFlow()
            override suspend fun refreshFeed(accountId: String, kind: FeedKind) = FeedRefreshResult(0, false)
            override suspend fun loadMoreFeed(accountId: String, kind: FeedKind) = FeedAppendResult.EndReached
            override suspend fun refreshPost(accountId: String, postId: String): FeedPost = error("offline")
            override suspend fun refreshUserPosts(accountId: String, userId: String) = FeedRefreshResult(0, false)
            override suspend fun loadMoreUserPosts(accountId: String, userId: String) = FeedAppendResult.EndReached
            override suspend fun getHashtagPosts(accountId: String, hashtag: String, offset: Int) = FeedSnapshot(emptyList(), false, 0)
            override suspend fun getLocationPosts(accountId: String, location: String, offset: Int) = FeedSnapshot(emptyList(), false, 0)
            override suspend fun clearAccount(accountId: String) = Unit
            override suspend fun toggleLike(accountId: String, postId: String, ownerId: String, isLiked: Boolean, newLikeCount: Long) = Unit
            override suspend fun toggleSave(accountId: String, postId: String, isSaved: Boolean) = Unit
            override suspend fun updatePost(
                accountId: String,
                postId: String,
                content: String?,
                hideLikeCount: Boolean?,
                hideCommentCount: Boolean?,
                moderationReason: String?,
                clearContent: Boolean?,
                clearImage: Boolean?,
                clearVideo: Boolean?,
                clearMusic: Boolean?,
                notifyUser: Boolean?,
            ): FeedPost = error("unused")
            override suspend fun deletePost(accountId: String, postId: String) = Unit
            override suspend fun reportPost(postId: String, reportedUserId: String, reason: String, additionalDetails: String?) = Unit
            override suspend fun submitAppeal(postId: String, reason: String) = Unit
            override suspend fun trackFeedEvent(postId: String, eventType: String) = Unit
            override suspend fun updateAuthorFollowStatus(authorId: String, followStatus: String) = Unit
            override suspend fun getPostSprintRoom(postId: String): Result<PostSprintRoomDto?> =
                Result.success(
                    PostSprintRoomDto(
                        id = "room-1",
                        postId = postId,
                        conversationId = "conv-1",
                        topic = "اسپرینت تست",
                        remainingSeconds = 600,
                    ),
                )
        }
        val auth = object : AuthenticationStateProvider {
            override val state: StateFlow<AuthenticationState> = MutableStateFlow(
                AuthenticationState.SignedIn(
                    AuthenticatedContext(
                        userId = "user-1",
                        profileCompleted = true,
                        passwordRequired = false,
                        offline = false,
                        displayName = "Ali",
                    ),
                ),
            )
        }

        val vm = PostDetailViewModel(
            repository = repo,
            authStateProvider = auth,
            savedStateHandle = SavedStateHandle(mapOf("reference" to "post-42")),
        )

        assertNotNull(vm.postAiState.value)
        assertEquals("room-1", vm.postSprintState.value.room?.id)
    }
}
