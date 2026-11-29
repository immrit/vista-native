package ir.coffevista.vista_native.features.feed.ui

import ir.coffevista.vista_native.core.model.session.AuthenticatedContext
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.feed.data.FeedAppendResult
import ir.coffevista.vista_native.features.feed.data.FeedKind
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRefreshResult
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import ir.coffevista.vista_native.features.feed.data.FeedSnapshot
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeFeedRepository
    private lateinit var storyRepository: ir.coffevista.vista_native.features.stories.data.StoryRepository
    private lateinit var auth: FakeAuthenticationStateProvider

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeFeedRepository()
        storyRepository = ir.coffevista.vista_native.features.stories.data.StoryRepository(
            object : ir.coffevista.vista_native.features.stories.data.StoryApi {
                override suspend fun getActiveStories() = ir.coffevista.vista_native.features.stories.domain.ActiveStoriesResponseDto()
                override suspend fun getStoriesByLocation(location: String) = ir.coffevista.vista_native.features.stories.domain.ActiveStoriesResponseDto()
                override suspend fun getUserStories(userId: String) = ir.coffevista.vista_native.features.stories.domain.UserStoriesResponseDto()
                override suspend fun getFollowingUsers(userId: String, limit: Int, offset: Int) = ir.coffevista.vista_native.features.stories.domain.FollowingStoryUsersResponseDto()
                override suspend fun getCloseFriends(): List<String> = emptyList()
                override suspend fun updateCloseFriends(request: ir.coffevista.vista_native.features.stories.domain.CloseFriendsUpdateRequestDto) = Unit
                override suspend fun getStoryById(storyId: String) = error("unused")
                override suspend fun createStory(request: ir.coffevista.vista_native.features.stories.domain.CreateStoryRequestDto) = error("unused")
                override suspend fun deleteStory(storyId: String) = Unit
                override suspend fun trackView(storyId: String) = Unit
                override suspend fun getStoryViews(storyId: String, limit: Int, offset: Int) = ir.coffevista.vista_native.features.stories.domain.StoryViewsResponseDto()
                override suspend fun reactToStory(storyId: String, request: ir.coffevista.vista_native.features.stories.domain.StoryReactRequestDto) = Unit
                override suspend fun removeStoryReaction(storyId: String) = Unit
                override suspend fun replyToStory(storyId: String, request: ir.coffevista.vista_native.features.stories.domain.StoryReplyRequestDto) = Unit
                override suspend fun votePoll(storyId: String, elementId: String, request: ir.coffevista.vista_native.features.stories.domain.StoryVoteRequestDto) = Unit
                override suspend fun reportStory(storyId: String, request: ir.coffevista.vista_native.features.stories.domain.StoryReportRequestDto) = Unit
                override suspend fun getReplyAccess(storyId: String) = ir.coffevista.vista_native.features.stories.domain.StoryReplyAccessDto()
                override suspend fun answerQuestion(storyId: String, elementId: String, request: ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswerRequestDto) = Unit
                override suspend fun getQuestionAnswers(storyId: String) = ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswersResponseDto()
                override suspend fun getStorySettings() = ir.coffevista.vista_native.features.stories.domain.StorySettingsDto()
                override suspend fun updateStorySettings(request: ir.coffevista.vista_native.features.stories.domain.StorySettingsDto) = Unit
                override suspend fun getUserHighlights(userId: String) = ir.coffevista.vista_native.features.stories.domain.UserHighlightsResponseDto()
                override suspend fun getHighlightCount(userId: String) = ir.coffevista.vista_native.features.stories.domain.HighlightCountResponseDto()
                override suspend fun createHighlight(request: ir.coffevista.vista_native.features.stories.domain.CreateHighlightRequestDto) = error("unused")
                override suspend fun updateHighlight(highlightId: String, request: ir.coffevista.vista_native.features.stories.domain.UpdateHighlightRequestDto) = error("unused")
                override suspend fun deleteHighlight(highlightId: String) = Unit
                override suspend fun getStoryWeatherContext(lat: Double?, lon: Double?, city: String?) = ir.coffevista.vista_native.features.stories.domain.StoryWeatherContextDto()
                override suspend fun getStoryPlacesContext(lat: Double?, lon: Double?, query: String?) = ir.coffevista.vista_native.features.stories.domain.StoryPlacesResponseDto()
            },
            dispatcher,
        )
        auth = FakeAuthenticationStateProvider(signedIn())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialLoadingTransitionsToContent() = runTest(dispatcher) {
        repository.onRefresh = { accountId ->
            repository.emit(accountId, listOf(post("network")), hasMore = true)
            FeedRefreshResult(itemCount = 1, hasMore = true)
        }

        val viewModel = FeedViewModel(repository, storyRepository, auth)
        assertEquals(FeedUiState.Loading, viewModel.uiState.value)
        advanceUntilIdle()

        val content = viewModel.uiState.value as FeedUiState.Content
        assertEquals(listOf("network"), content.posts.map(FeedPost::id))
        assertFalse(content.isOffline)
    }

    @Test
    fun initialLoadingTransitionsToErrorWhenNoCache() = runTest(dispatcher) {
        repository.onRefresh = { throw IOException("offline") }

        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()

        assertEquals(FeedUiState.Error("به‌روزرسانی فید ناموفق بود"), viewModel.uiState.value)
    }

    @Test
    fun refreshUpdatesContentAndClearsStaleFlags() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("cached")), hasMore = true)
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()
        repository.onRefresh = { accountId ->
            repository.emit(accountId, listOf(post("fresh")), hasMore = false)
            FeedRefreshResult(itemCount = 1, hasMore = false)
        }

        viewModel.refresh()
        assertTrue((viewModel.uiState.value as FeedUiState.Content).isRefreshing)
        advanceUntilIdle()

        val content = viewModel.uiState.value as FeedUiState.Content
        assertEquals(listOf("fresh"), content.posts.map(FeedPost::id))
        assertFalse(content.isRefreshing)
        assertFalse(content.hasMore)
    }

    @Test
    fun appendSuccessKeepsOldPostsAndAddsNextPage() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("one")), hasMore = true)
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()
        repository.onAppend = { accountId ->
            repository.emit(accountId, listOf(post("one"), post("two")), hasMore = true)
            FeedAppendResult.Appended(newItemCount = 1, hasMore = true)
        }

        viewModel.loadMore()
        assertTrue((viewModel.uiState.value as FeedUiState.Content).isAppending)
        advanceUntilIdle()

        val content = viewModel.uiState.value as FeedUiState.Content
        assertEquals(listOf("one", "two"), content.posts.map(FeedPost::id))
        assertFalse(content.isAppending)
    }

    @Test
    fun appendErrorPreservesListAndExposesRetryState() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("one")), hasMore = true)
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()
        repository.onAppend = { throw IOException("append offline") }

        viewModel.loadMore()
        advanceUntilIdle()

        val content = viewModel.uiState.value as FeedUiState.Content
        assertEquals(listOf("one"), content.posts.map(FeedPost::id))
        assertEquals("append offline", content.appendError)
        assertFalse(content.isAppending)
    }

    @Test
    fun cachedRefreshFailureBecomesOfflineAndStale() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("cached")), hasMore = true)
        repository.onRefresh = { throw IOException("offline") }

        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()

        val content = viewModel.uiState.value as FeedUiState.Content
        assertEquals(listOf("cached"), content.posts.map(FeedPost::id))
        assertTrue(content.isOffline)
        assertTrue(content.isStale)
        assertEquals("به‌روزرسانی فید ناموفق بود", content.refreshError)
    }

    @Test
    fun endReachedPreventsPaginationTrigger() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("last")), hasMore = false)
        repository.onRefresh = { FeedRefreshResult(itemCount = 1, hasMore = false) }
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()

        viewModel.loadMore()
        advanceUntilIdle()

        assertEquals(0, repository.appendCalls)
        assertFalse((viewModel.uiState.value as FeedUiState.Content).hasMore)
    }

    @Test
    fun duplicatePaginationTriggerIsIgnoredWhileAppendRuns() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("one")), hasMore = true)
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        repository.onAppend = {
            entered.complete(Unit)
            release.await()
            FeedAppendResult.Appended(newItemCount = 0, hasMore = true)
        }

        viewModel.loadMore()
        viewModel.loadMore()
        dispatcher.scheduler.runCurrent()
        entered.await()
        assertEquals(1, repository.appendCalls)
        release.complete(Unit)
        advanceUntilIdle()

        assertFalse((viewModel.uiState.value as FeedUiState.Content).isAppending)
    }

    @Test
    fun markNotInterestedTracksEventRemovesPostLocallyAndFiltersUi() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("good"), post("junk")), hasMore = false)
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()

        viewModel.markNotInterested("junk")
        advanceUntilIdle()

        val content = viewModel.uiState.value as FeedUiState.Content
        assertEquals(listOf("good"), content.posts.map(FeedPost::id))
        assertEquals(listOf("junk"), repository.notInterestedLocalIds)
        assertTrue(repository.detailedEvents.any { it.first == "junk" && it.second == "not_interested" })
    }

    @Test
    fun trackPostEventAndBehaviorForwardRichTelemetry() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("p1")), hasMore = false)
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()

        viewModel.trackPostEvent("p1", "dwell", dwellMs = 3200L, watchPct = 0.8f, sourceSurface = "feed")
        viewModel.trackBehavior("hashtag_click", targetType = "tag", targetId = "kotlin", tags = listOf("kotlin"))
        advanceUntilIdle()

        assertEquals(listOf("p1" to "dwell"), repository.detailedEvents.map { it.first to it.second })
        assertEquals(3200L, repository.lastDwellMs)
        assertEquals(1, repository.behaviorEvents.size)
        assertEquals("hashtag_click", repository.behaviorEvents.single().eventType)
    }

    @Test
    fun selectTabUpdatesActiveTabStateAndCustomHashtagTopic() = runTest(dispatcher) {
        repository.emit("account-a", listOf(post("for-you-1")), hasMore = true)
        val viewModel = FeedViewModel(repository, storyRepository, auth)
        advanceUntilIdle()

        viewModel.selectTab("music")
        advanceUntilIdle()
        assertEquals("music", viewModel.selectedTabId.value)
        assertEquals(FeedKind.Explore, viewModel.selectedKind.value)
        assertTrue(viewModel.tabStates.value.containsKey("music"))

        viewModel.addCustomHashtagTopic("#پادکست")
        advanceUntilIdle()
        assertEquals("tag:پادکست", viewModel.selectedTabId.value)
        assertTrue(viewModel.visibleTabs.value.any { it.id == "tag:پادکست" && it.title == "#پادکست" })
    }

    @Test
    fun personalizedEndpointTopicsRespectAiAutoSortToggleAndEmitTopicTabOpen() = runTest(dispatcher) {
        val settingsStore = FakeSettingsPreferenceStore()
        repository.remoteTopicsResult = listOf(
            ir.coffevista.vista_native.features.feed.data.FeedTab(
                id = "for_you",
                title = "برای شما",
                kind = "for_you",
                sortOrder = 1,
                autoSortLocked = true,
            ),
            ir.coffevista.vista_native.features.feed.data.FeedTab(
                id = "following",
                title = "دنبال‌شده‌ها",
                kind = "following",
                sortOrder = 2,
                autoSortLocked = true,
            ),
            ir.coffevista.vista_native.features.feed.data.FeedTab(
                id = "challenge_autumn",
                title = "چالش پاییز",
                kind = "topic",
                sortOrder = 9,
                badgeText = "ویژه",
                isChallenge = true,
                autoSortLocked = true,
            ),
            ir.coffevista.vista_native.features.feed.data.FeedTab(
                id = "cinema",
                title = "فیلم و سینما",
                kind = "topic",
                sortOrder = 5,
                aiScore = 9.4,
                aiReason = "بر اساس علاقه شما به سینما",
            ),
            ir.coffevista.vista_native.features.feed.data.FeedTab(
                id = "music",
                title = "موزیک",
                kind = "media",
                sortOrder = 3,
                aiScore = 4.1,
            ),
        )
        repository.emit("account-a", listOf(post("for-you-1")), hasMore = false)

        val viewModel = FeedViewModel(repository, storyRepository, auth, settingsStore)
        advanceUntilIdle()

        assertEquals(
            listOf("for_you", "following", "challenge_autumn", "cinema", "music"),
            viewModel.availableTopics.value.map { it.id },
        )
        assertTrue(viewModel.availableTopics.value.first { it.id == "challenge_autumn" }.isChallenge)

        viewModel.selectTab("cinema")
        advanceUntilIdle()
        assertTrue(
            repository.behaviorEvents.any {
                it.eventType == "topic_tab_open" && it.targetId == "cinema" && it.sourceSurface == "feed"
            },
        )

        viewModel.setAiAutoSortFeedTabs(false)
        advanceUntilIdle()

        assertEquals(
            listOf("for_you", "following", "challenge_autumn", "music", "cinema"),
            viewModel.availableTopics.value.map { it.id },
        )
    }

    private fun signedIn() = AuthenticationState.SignedIn(
        AuthenticatedContext(
            userId = "account-a",
            profileCompleted = true,
            passwordRequired = false,
            offline = false,
            displayName = "Vista User",
        ),
    )

    private fun post(id: String) = FeedPost(
        id = id,
        userId = "author",
        content = "caption-$id",
        imageUrl = null,
        imageUrls = emptyList(),
        videoUrl = null,
        musicUrl = null,
        aspectRatio = null,
        musicTitle = null,
        tags = emptyList(),
        likeCount = 1,
        commentCount = 2,
        isLiked = false,
        isSaved = false,
        hideLikeCount = false,
        hideCommentCount = false,
        authorUsername = "author",
        authorFullName = "Author",
        authorAvatarUrl = null,
        authorIsVerified = false,
        authorVerificationType = null,
        createdAt = "2026-07-27T17:21:49Z",
    )
}

private class FakeAuthenticationStateProvider(
    initial: AuthenticationState,
) : AuthenticationStateProvider {
    private val mutableState = MutableStateFlow(initial)
    override val state: StateFlow<AuthenticationState> = mutableState
}

private class FakeFeedRepository : FeedRepository {
    private val snapshots = mutableMapOf<String, MutableStateFlow<FeedSnapshot>>()
    var onRefresh: suspend (String) -> FeedRefreshResult = {
        val snapshot = snapshots[it]?.value ?: FeedSnapshot(emptyList(), true, 0)
        FeedRefreshResult(snapshot.posts.size, snapshot.hasMore)
    }
    var onAppend: suspend (String) -> FeedAppendResult = {
        FeedAppendResult.Appended(newItemCount = 0, hasMore = true)
    }
    var appendCalls = 0
    val notInterestedLocalIds = mutableListOf<String>()
    val detailedEvents = mutableListOf<Pair<String, String>>()
    var lastDwellMs: Long? = null
    val behaviorEvents = mutableListOf<ir.coffevista.vista_native.features.feed.data.BehaviorEventDto>()
    var remoteTopicsResult: List<ir.coffevista.vista_native.features.feed.data.FeedTab> = emptyList()

    override suspend fun fetchRemoteFeedTopics(): List<ir.coffevista.vista_native.features.feed.data.FeedTab> =
        remoteTopicsResult

    override fun observeFeed(accountId: String, kind: FeedKind): Flow<FeedSnapshot> =
        snapshots.getOrPut(accountId) {
            MutableStateFlow(FeedSnapshot(emptyList(), hasMore = true, nextOffset = 0))
        }

    override fun getPostById(accountId: String, postId: String): Flow<FeedPost?> =
        flowOf(snapshots[accountId]?.value?.posts?.firstOrNull { it.id == postId })

    override fun observeUserPosts(accountId: String, userId: String): Flow<FeedSnapshot> =
        observeFeed(accountId, FeedKind.Explore)

    override suspend fun refreshFeed(
        accountId: String,
        kind: FeedKind,
    ): FeedRefreshResult = onRefresh(accountId)

    override suspend fun loadMoreFeed(
        accountId: String,
        kind: FeedKind,
    ): FeedAppendResult {
        appendCalls += 1
        return onAppend(accountId)
    }

    override suspend fun refreshPost(accountId: String, postId: String): FeedPost =
        snapshots[accountId]?.value?.posts?.first { it.id == postId }
            ?: error("missing")

    override suspend fun refreshUserPosts(
        accountId: String,
        userId: String,
    ): FeedRefreshResult = onRefresh(accountId)

    override suspend fun loadMoreUserPosts(
        accountId: String,
        userId: String,
    ): FeedAppendResult = onAppend(accountId)

    override suspend fun getHashtagPosts(accountId: String, hashtag: String, offset: Int): FeedSnapshot =
        FeedSnapshot(emptyList(), hasMore = false, nextOffset = offset)

    override suspend fun getLocationPosts(accountId: String, location: String, offset: Int): FeedSnapshot =
        FeedSnapshot(emptyList(), hasMore = false, nextOffset = offset)

    override suspend fun clearAccount(accountId: String) {
        snapshots.remove(accountId)
    }

    override suspend fun toggleLike(accountId: String, postId: String, ownerId: String, isLiked: Boolean, newLikeCount: Long) {}
    override suspend fun toggleSave(accountId: String, postId: String, isSaved: Boolean) {}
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
    ) = error("unused")
    override suspend fun deletePost(accountId: String, postId: String) = Unit
    override suspend fun reportPost(postId: String, reportedUserId: String, reason: String, additionalDetails: String?) = Unit
    override suspend fun submitAppeal(postId: String, reason: String) = Unit
    override suspend fun trackFeedEvent(postId: String, eventType: String) = Unit
    override suspend fun trackDetailedFeedEvent(
        postId: String,
        eventType: String,
        dwellMs: Long?,
        watchPct: Float?,
        sourceSurface: String?,
    ) {
        detailedEvents += postId to eventType
        lastDwellMs = dwellMs
    }
    override suspend fun trackBehaviorEvent(event: ir.coffevista.vista_native.features.feed.data.BehaviorEventDto) {
        behaviorEvents += event
    }
    override suspend fun markPostNotInterestedLocal(postId: String) {
        notInterestedLocalIds += postId
    }
    override suspend fun updateAuthorFollowStatus(authorId: String, followStatus: String) = Unit

    fun emit(accountId: String, posts: List<FeedPost>, hasMore: Boolean) {
        snapshots.getOrPut(accountId) {
            MutableStateFlow(FeedSnapshot(emptyList(), true, 0))
        }.value = FeedSnapshot(
            posts = posts,
            hasMore = hasMore,
            nextOffset = posts.size,
        )
    }
}

private class FakeSettingsPreferenceStore : ir.coffevista.vista_native.core.datastore.SettingsPreferenceStore {
    private val state = MutableStateFlow(ir.coffevista.vista_native.core.datastore.SettingsPreferences())
    override val preferences: Flow<ir.coffevista.vista_native.core.datastore.SettingsPreferences> = state

    override suspend fun update(
        transform: (ir.coffevista.vista_native.core.datastore.SettingsPreferences) -> ir.coffevista.vista_native.core.datastore.SettingsPreferences,
    ) {
        state.value = transform(state.value)
    }
}
