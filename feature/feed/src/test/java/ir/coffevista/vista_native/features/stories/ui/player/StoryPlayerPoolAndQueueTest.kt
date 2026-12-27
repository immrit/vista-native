package ir.coffevista.vista_native.features.stories.ui.player

import androidx.compose.ui.geometry.Rect
import ir.coffevista.vista_native.features.stories.data.StoryApi
import ir.coffevista.vista_native.features.stories.data.StoryRepository
import ir.coffevista.vista_native.features.stories.domain.ActiveStoriesResponseDto
import ir.coffevista.vista_native.features.stories.domain.CloseFriendsUpdateRequestDto
import ir.coffevista.vista_native.features.stories.domain.CreateHighlightRequestDto
import ir.coffevista.vista_native.features.stories.domain.CreateStoryRequestDto
import ir.coffevista.vista_native.features.stories.domain.FollowingStoryUsersResponseDto
import ir.coffevista.vista_native.features.stories.domain.HighlightCountResponseDto
import ir.coffevista.vista_native.features.stories.domain.HighlightDto
import ir.coffevista.vista_native.features.stories.domain.Story
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.domain.StoryMediaType
import ir.coffevista.vista_native.features.stories.domain.StoryPlacesResponseDto
import ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswerRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswersResponseDto
import ir.coffevista.vista_native.features.stories.domain.StoryReactRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryReplyAccessDto
import ir.coffevista.vista_native.features.stories.domain.StoryReplyRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryReportRequestDto
import ir.coffevista.vista_native.features.stories.domain.StorySettingsDto
import ir.coffevista.vista_native.features.stories.domain.StoryUser
import ir.coffevista.vista_native.features.stories.domain.StoryViewsResponseDto
import ir.coffevista.vista_native.features.stories.domain.StoryVoteRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryWeatherContextDto
import ir.coffevista.vista_native.features.stories.domain.UpdateHighlightRequestDto
import ir.coffevista.vista_native.features.stories.domain.UserHighlightsResponseDto
import ir.coffevista.vista_native.features.stories.domain.UserStoriesResponseDto
import ir.coffevista.vista_native.features.stories.ui.canvas.StageSize
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class StoryPlayerPoolAndQueueTest {

    private class FakeStoryVideoSlot(override val slotId: String) : StoryVideoSlot {
        override var boundUrl: String? = null
        override var isReady: Boolean = false
        override var isReleased: Boolean = false
        var lastPlayWhenReady: Boolean = false
        var lastVolume: Float = 0f

        override fun prepare(url: String, playWhenReady: Boolean, volume: Float) {
            boundUrl = url
            isReady = true
            lastPlayWhenReady = playWhenReady
            lastVolume = volume
        }

        override fun setPlayWhenReady(play: Boolean) {
            lastPlayWhenReady = play
        }

        override fun setVolume(volume: Float) {
            lastVolume = volume
        }

        override fun stopAndClear() {
            boundUrl = null
            isReady = false
            lastPlayWhenReady = false
            lastVolume = 0f
        }

        override fun release() {
            isReleased = true
            boundUrl = null
            isReady = false
        }
    }

    private class QueueFakeApi(private val users: List<StoryUser>) : StoryApi {
        override suspend fun getActiveStories() = ActiveStoriesResponseDto(users = users)
        override suspend fun getStoriesByLocation(location: String) = ActiveStoriesResponseDto()
        override suspend fun getUserStories(userId: String) = UserStoriesResponseDto()
        override suspend fun getFollowingUsers(userId: String, limit: Int, offset: Int) = FollowingStoryUsersResponseDto()
        override suspend fun getCloseFriends() = emptyList<String>()
        override suspend fun updateCloseFriends(request: CloseFriendsUpdateRequestDto) = Unit
        override suspend fun getStoryById(storyId: String) = users.first().stories.first()
        override suspend fun createStory(request: CreateStoryRequestDto) = users.first().stories.first()
        override suspend fun deleteStory(storyId: String) = Unit
        override suspend fun trackView(storyId: String) = Unit
        override suspend fun getStoryViews(storyId: String, limit: Int, offset: Int) = StoryViewsResponseDto()
        override suspend fun reactToStory(storyId: String, request: StoryReactRequestDto) = Unit
        override suspend fun removeStoryReaction(storyId: String) = Unit
        override suspend fun replyToStory(storyId: String, request: StoryReplyRequestDto) = Unit
        override suspend fun votePoll(storyId: String, elementId: String, request: StoryVoteRequestDto) = Unit
        override suspend fun reportStory(storyId: String, request: StoryReportRequestDto) = Unit
        override suspend fun getReplyAccess(storyId: String) = StoryReplyAccessDto()
        override suspend fun answerQuestion(storyId: String, elementId: String, request: StoryQuestionAnswerRequestDto) = Unit
        override suspend fun getQuestionAnswers(storyId: String) = StoryQuestionAnswersResponseDto()
        override suspend fun getStorySettings() = StorySettingsDto()
        override suspend fun updateStorySettings(request: StorySettingsDto) = Unit
        override suspend fun getUserHighlights(userId: String) = UserHighlightsResponseDto()
        override suspend fun getHighlightCount(userId: String) = HighlightCountResponseDto()
        override suspend fun createHighlight(request: CreateHighlightRequestDto) = HighlightDto(id = "h", title = request.title)
        override suspend fun updateHighlight(highlightId: String, request: UpdateHighlightRequestDto) = HighlightDto(id = highlightId, title = request.title.orEmpty())
        override suspend fun deleteHighlight(highlightId: String) = Unit
        override suspend fun getStoryWeatherContext(lat: Double?, lon: Double?, city: String?) = StoryWeatherContextDto()
        override suspend fun getStoryPlacesContext(lat: Double?, lon: Double?, query: String?) = StoryPlacesResponseDto()
    }

    @Test
    fun `normalizeAndSortStoryUsers deduplicates users and merges duplicate stories with OR viewed flag`() {
        val now = Instant.parse("2026-12-26T10:00:00Z")
        val s1Old = Story(
            id = "s1",
            userId = "u1",
            mediaUrl = "https://cdn.example.com/old.jpg",
            createdAt = "2026-12-26T08:00:00Z",
            expiresAt = "2026-12-27T08:00:00Z",
            isViewed = true,
        )
        val s1New = Story(
            id = "s1",
            userId = "u1",
            mediaUrl = "https://cdn.example.com/new.jpg",
            createdAt = "2026-12-26T09:00:00Z",
            expiresAt = "2026-12-27T09:00:00Z",
            isViewed = false,
        )
        val dupUser1 = StoryUser(rawId = "u1", username = "ali", stories = listOf(s1Old))
        val dupUser2 = StoryUser(rawId = "u1", username = "", avatarUrl = "https://cdn.example.com/av.jpg", stories = listOf(s1New))

        val result = StoryRepository.normalizeAndSortStoryUsers(listOf(dupUser1, dupUser2), now = now)
        assertEquals(1, result.size)
        assertEquals("u1", result[0].id)
        assertEquals("ali", result[0].username)
        assertEquals("https://cdn.example.com/av.jpg", result[0].avatarUrl)
        assertEquals(1, result[0].stories.size)
        assertEquals("https://cdn.example.com/new.jpg", result[0].stories[0].mediaUrl)
        assertTrue(result[0].stories[0].isViewed)
    }

    @Test
    fun `deferred viewed reorder holds order while overlay is open and moves viewed user to end on commit`() = runTest {
        val future = Instant.now().plusSeconds(3600).toString()
        val older = Instant.now().minusSeconds(1200).toString()
        val newer = Instant.now().minusSeconds(600).toString()
        val userA = StoryUser(
            rawId = "user_a",
            username = "a",
            stories = listOf(Story(id = "sa", userId = "user_a", mediaUrl = "https://e.com/a.jpg", createdAt = newer, expiresAt = future, isViewed = false)),
        )
        val userB = StoryUser(
            rawId = "user_b",
            username = "b",
            stories = listOf(Story(id = "sb", userId = "user_b", mediaUrl = "https://e.com/b.jpg", createdAt = older, expiresAt = future, isViewed = false)),
        )

        val repo = StoryRepository(QueueFakeApi(listOf(userA, userB)), UnconfinedTestDispatcher(testScheduler))
        repo.refreshActiveStories("me")
        assertEquals(listOf("user_a", "user_b"), repo.activeStoryUsers.value.map { it.id })

        repo.setPlayerOverlayActive(true)
        repo.markStoryAsViewed("sa", "me")
        // Order must NOT shift while player overlay is open
        assertEquals(listOf("user_a", "user_b"), repo.activeStoryUsers.value.map { it.id })
        assertTrue(repo.activeStoryUsers.value.first().stories.first().isViewed)

        // Commit reorder after dismiss animation finishes
        repo.setPlayerOverlayActive(false)
        repo.commitPendingViewedReorder("me")
        assertEquals(listOf("user_b", "user_a"), repo.activeStoryUsers.value.map { it.id })
    }

    @Test
    fun `video pool caps at 2 slots skips photo standby promotes warm slot and evicts standby on resource error`() {
        val pool = StoryVideoPoolController { id -> FakeStoryVideoSlot(id) }

        val videoStory1 = Story(
            id = "v1",
            userId = "u1",
            mediaUrl = "https://cdn.example.com/1.mp4",
            mediaType = StoryMediaType.Video,
            createdAt = "2026-12-26T08:00:00Z",
            expiresAt = "2026-12-27T08:00:00Z",
        )
        val photoStory = Story(
            id = "p1",
            userId = "u1",
            mediaUrl = "https://cdn.example.com/p.jpg",
            mediaType = StoryMediaType.Image,
            createdAt = "2026-12-26T08:30:00Z",
            expiresAt = "2026-12-27T08:30:00Z",
        )
        val videoStory2 = Story(
            id = "v2",
            userId = "u1",
            mediaUrl = "https://cdn.example.com/2.mp4",
            mediaType = StoryMediaType.Video,
            createdAt = "2026-12-26T09:00:00Z",
            expiresAt = "2026-12-27T09:00:00Z",
        )

        // Photo neighbor must return null standby URL
        assertNull(
            StoryVideoPoolController.selectStandbyCandidate(
                currentUserStories = listOf(videoStory1, photoStory),
                currentStoryIndex = 0,
                nextUserFirstStory = videoStory2,
                prevUserLastStory = null,
                swipeDirection = 1,
            ),
        )
        // Video neighbor returns URL
        assertEquals(
            "https://cdn.example.com/2.mp4",
            StoryVideoPoolController.selectStandbyCandidate(
                currentUserStories = listOf(videoStory1, videoStory2),
                currentStoryIndex = 0,
                nextUserFirstStory = null,
                prevUserLastStory = null,
                swipeDirection = 1,
            ),
        )

        val active1 = pool.bindActive("https://cdn.example.com/1.mp4", volume = 1f, playWhenReady = true)
        pool.prewarmStandby("https://cdn.example.com/2.mp4")
        assertEquals(2, pool.activeSlotCount)

        // Warm standby promotes in O(1) without allocating a 3rd decoder
        val promoted = pool.bindActive("https://cdn.example.com/2.mp4", volume = 1f, playWhenReady = true)
        assertEquals("https://cdn.example.com/2.mp4", promoted.boundUrl)
        assertTrue(promoted !== active1)
        assertEquals(2, pool.activeSlotCount)

        // Hardware shortage immediately releases standby and prevents re-allocation
        pool.onDecoderResourceError(DecoderEvictionReason.INSUFFICIENT_RESOURCE)
        assertEquals(1, pool.activeSlotCount)
        pool.prewarmStandby("https://cdn.example.com/3.mp4")
        assertEquals(1, pool.activeSlotCount)
    }

    @Test
    fun `dismiss mode falls back to vertical slide fade when anchor is missing or off screen`() {
        assertEquals(
            DismissTransitionMode.VerticalSlideFade,
            StoryPlayerGestures.resolveDismissMode(null, 1080f, 1920f),
        )
        assertEquals(
            DismissTransitionMode.VerticalSlideFade,
            StoryPlayerGestures.resolveDismissMode(Rect(1200f, 100f, 1400f, 300f), 1080f, 1920f),
        )
        assertEquals(
            DismissTransitionMode.ReturnToAnchor,
            StoryPlayerGestures.resolveDismissMode(Rect(80f, 140f, 240f, 300f), 1080f, 1920f),
        )
        assertTrue(StoryPlayerGestures.shouldCommitDragDismiss(150f, 0f))
        assertTrue(StoryPlayerGestures.shouldCommitDragDismiss(20f, 950f))
    }

    @Test
    fun `story tap mapping follows standard left previous and right next zones with sticker hit-test priority`() {
        assertEquals(StoryTapAction.Previous, StoryPlayerGestures.resolveTapAction(tapX = 120f, stageWidth = 1000f))
        assertEquals(StoryTapAction.Previous, StoryPlayerGestures.resolveTapAction(tapX = 319f, stageWidth = 1000f))
        assertEquals(StoryTapAction.Next, StoryPlayerGestures.resolveTapAction(tapX = 320f, stageWidth = 1000f))
        assertEquals(StoryTapAction.Next, StoryPlayerGestures.resolveTapAction(tapX = 820f, stageWidth = 1000f))

        val stage = StageSize(width = 1080f, height = 1920f)
        val rotatedPoll = StoryElement(
            id = "poll-rot",
            type = "poll",
            xNorm = 0.5f,
            yNorm = 0.5f,
            scale = 1f,
            rotation = 45f,
            schema = 2,
        )
        val hit = StoryPlayerGestures.hitTestInteractiveElement(
            elements = listOf(rotatedPoll),
            tapX = 540f,
            tapY = 960f,
            stage = stage,
        )
        assertNotNull(hit)
        assertEquals("poll-rot", hit?.id)
    }

    @Test
    fun `computeExactClipWindow sanitizes negative, inverted, and out-of-range music trims`() {
        assertEquals(15_000L to 45_000L, StoryVideoPoolController.computeExactClipWindow(15_000, 45_000, 180_000L))
        assertEquals(0L to 15_000L, StoryVideoPoolController.computeExactClipWindow(-500, 15_000, 180_000L))
        assertEquals(20_000L to 0L, StoryVideoPoolController.computeExactClipWindow(20_000, 10_000, 180_000L))
        assertEquals(10_000L to 30_000L, StoryVideoPoolController.computeExactClipWindow(10_000, 60_000, 30_000L))
        assertEquals(0L to 0L, StoryVideoPoolController.computeExactClipWindow(0, 0, 0L))
        assertEquals(12_000L to 27_000L, StoryVideoPoolController.computeExactClipWindow(12_000, 27_000, 0L))
    }
}
