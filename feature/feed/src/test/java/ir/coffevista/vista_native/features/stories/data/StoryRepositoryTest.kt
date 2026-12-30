package ir.coffevista.vista_native.features.stories.data

import ir.coffevista.vista_native.features.stories.domain.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StoryRepositoryTest {

    private class FakeStoryApi : StoryApi {
        var lastStoryIdTracked: String? = null
        var lastReactionSent: String? = null
        var lastReplySent: String? = null
        var lastVoteOption: String? = null
        var isDeleteCalled: Boolean = false
        var isRemoveReactionCalled: Boolean = false

        val sampleStory = Story(
            id = "story_1",
            userId = "user_1",
            mediaUrl = "https://example.com/story1.jpg",
            mediaType = StoryMediaType.Image,
            createdAt = java.time.Instant.now().minusSeconds(600).toString(),
            expiresAt = java.time.Instant.now().plusSeconds(3600).toString(),
            isViewed = false,
        )

        val sampleUser = StoryUser(
            id = "user_1",
            username = "ali_vista",
            avatarUrl = "https://example.com/avatar.jpg",
            stories = listOf(sampleStory),
        )

        override suspend fun getActiveStories(): ActiveStoriesResponseDto {
            return ActiveStoriesResponseDto(users = listOf(sampleUser))
        }

        override suspend fun getStoriesByLocation(location: String): ActiveStoriesResponseDto {
            return ActiveStoriesResponseDto()
        }

        override suspend fun getUserStories(userId: String): UserStoriesResponseDto {
            return UserStoriesResponseDto(stories = listOf(sampleStory))
        }

        override suspend fun getFollowingUsers(
            userId: String,
            limit: Int,
            offset: Int,
        ): ir.coffevista.vista_native.features.stories.domain.FollowingStoryUsersResponseDto {
            return ir.coffevista.vista_native.features.stories.domain.FollowingStoryUsersResponseDto()
        }

        override suspend fun getCloseFriends(): List<String> = emptyList()

        override suspend fun updateCloseFriends(
            request: ir.coffevista.vista_native.features.stories.domain.CloseFriendsUpdateRequestDto,
        ) = Unit

        override suspend fun getStoryById(storyId: String): Story = sampleStory

        override suspend fun createStory(request: CreateStoryRequestDto): Story = sampleStory

        override suspend fun deleteStory(storyId: String) {
            isDeleteCalled = true
        }

        override suspend fun trackView(storyId: String) {
            lastStoryIdTracked = storyId
        }

        override suspend fun getStoryViews(storyId: String, limit: Int, offset: Int): StoryViewsResponseDto {
            return StoryViewsResponseDto(views = emptyList(), total = 0)
        }

        override suspend fun reactToStory(storyId: String, request: StoryReactRequestDto) {
            lastReactionSent = request.reaction
        }

        override suspend fun removeStoryReaction(storyId: String) {
            isRemoveReactionCalled = true
        }

        override suspend fun replyToStory(storyId: String, request: StoryReplyRequestDto) {
            lastReplySent = request.message
        }

        override suspend fun votePoll(storyId: String, elementId: String, request: StoryVoteRequestDto) {
            lastVoteOption = request.legacyOptionId ?: request.optionIndex.toString()
        }

        override suspend fun reportStory(storyId: String, request: StoryReportRequestDto) = Unit
        override suspend fun getReplyAccess(storyId: String): StoryReplyAccessDto = StoryReplyAccessDto()
        override suspend fun answerQuestion(storyId: String, elementId: String, request: StoryQuestionAnswerRequestDto) = Unit
        override suspend fun getQuestionAnswers(storyId: String): StoryQuestionAnswersResponseDto = StoryQuestionAnswersResponseDto()
        override suspend fun getStorySettings(): StorySettingsDto = StorySettingsDto()
        override suspend fun updateStorySettings(request: StorySettingsDto) = Unit
        override suspend fun getUserHighlights(userId: String): UserHighlightsResponseDto = UserHighlightsResponseDto()
        override suspend fun getHighlightCount(userId: String): HighlightCountResponseDto = HighlightCountResponseDto()
        override suspend fun createHighlight(request: CreateHighlightRequestDto): HighlightDto = HighlightDto(id = "new_hl", title = request.title)
        override suspend fun updateHighlight(highlightId: String, request: UpdateHighlightRequestDto): HighlightDto = HighlightDto(id = highlightId, title = request.title.orEmpty())
        override suspend fun deleteHighlight(highlightId: String) = Unit
        override suspend fun getStoryWeatherContext(lat: Double?, lon: Double?, city: String?): StoryWeatherContextDto = StoryWeatherContextDto()
        override suspend fun getStoryPlacesContext(lat: Double?, lon: Double?, query: String?): StoryPlacesResponseDto = StoryPlacesResponseDto()
    }

    private lateinit var fakeApi: FakeStoryApi
    private lateinit var repository: StoryRepository

    @Before
    fun setUp() {
        fakeApi = FakeStoryApi()
        repository = StoryRepository(fakeApi)
    }

    @Test
    fun `refreshActiveStories updates activeStoryUsers flow`() = runTest {
        val result = repository.refreshActiveStories()
        assertTrue(result.isSuccess)

        val users = repository.activeStoryUsers.value
        assertEquals(1, users.size)
        assertEquals("user_1", users.first().id)
        assertEquals("ali_vista", users.first().username)
        assertTrue(users.first().hasUnseenStories)
        assertFalse(users.first().allViewed)
    }

    @Test
    fun `markStoryAsViewed updates in-memory story state immediately`() = runTest {
        repository.refreshActiveStories()
        repository.markStoryAsViewed("story_1")

        val users = repository.activeStoryUsers.value
        val story = users.first().stories.first()
        assertTrue(story.isViewed)
        assertTrue(users.first().allViewed)
    }

    @Test
    fun `reactToStory sends correct reaction payload`() = runTest {
        val result = repository.reactToStory("story_1", "heart")
        assertTrue(result.isSuccess)
        assertEquals("heart", fakeApi.lastReactionSent)
    }

    @Test
    fun `replyToStory sends direct message`() = runTest {
        val result = repository.replyToStory("story_1", "عالی بود!")
        assertTrue(result.isSuccess)
        assertEquals("عالی بود!", fakeApi.lastReplySent)
    }

    @Test
    fun `votePoll records user choice and updates state optimistically`() = runTest {
        repository.refreshActiveStories()
        val result = repository.votePoll("story_1", "elem_1", 2)
        assertTrue(result.isSuccess)
        assertEquals("2", fakeApi.lastVoteOption)
    }

    @Test
    fun `reportStory succeeds`() = runTest {
        val result = repository.reportStory("story_1", "اسپم")
        assertTrue(result.isSuccess)
    }

    @Test
    fun `answerQuestion succeeds`() = runTest {
        val result = repository.answerQuestion("story_1", "q_1", "پاسخ من")
        assertTrue(result.isSuccess)
    }

    @Test
    fun `getUserHighlights returns list`() = runTest {
        val result = repository.getUserHighlights("user_1")
        assertTrue(result.isSuccess)
    }

    @Test
    fun `createHighlight succeeds`() = runTest {
        val result = repository.createHighlight("خاطرات", null, listOf("story_1"))
        assertTrue(result.isSuccess)
    }

    @Test
    fun `removeReaction calls removeStoryReaction API`() = runTest {
        val result = repository.removeReaction("story_1")
        assertTrue(result.isSuccess)
        assertTrue(fakeApi.isRemoveReactionCalled)
    }

    @Test
    fun `normalizeAndSortStoryUsers prioritizes current user, unseen stories, and recency`() {
        val storyOlder = Story(
            id = "s_old",
            userId = "user_b",
            mediaUrl = "https://example.com/2.jpg",
            createdAt = "2026-08-20T10:00:00Z",
            expiresAt = "2026-08-21T10:00:00Z",
            isViewed = true,
        )
        val storyNewer = Story(
            id = "s_new",
            userId = "user_b",
            mediaUrl = "https://example.com/3.jpg",
            createdAt = "2026-08-24T12:00:00Z",
            expiresAt = "2026-08-25T12:00:00Z",
            isViewed = false,
        )

        // Stories provided in reverse chronological order
        val userB = StoryUser(
            id = "user_b",
            username = "user_b",
            stories = listOf(storyNewer, storyOlder),
        )

        val storyMe = Story(
            id = "s_me",
            userId = "my_user_id",
            mediaUrl = "https://example.com/me.jpg",
            createdAt = "2026-08-22T10:00:00Z",
            expiresAt = "2026-08-23T10:00:00Z",
            isViewed = true,
        )
        val userMe = StoryUser(
            id = "my_user_id",
            username = "me",
            stories = listOf(storyMe),
        )

        val sortedUsers = StoryRepository.normalizeAndSortStoryUsers(
            users = listOf(userB, userMe),
            currentUserId = "my_user_id",
            now = java.time.Instant.parse("2026-08-20T12:00:00Z"),
        )

        assertEquals(2, sortedUsers.size)
        // Current user must be first
        assertEquals("my_user_id", sortedUsers[0].id)
        assertEquals("user_b", sortedUsers[1].id)

        // Stories inside user_b must be sorted ascending chronologically (oldest first)
        val sortedStoriesB = sortedUsers[1].stories
        assertEquals("s_old", sortedStoriesB[0].id)
        assertEquals("s_new", sortedStoriesB[1].id)
    }

    @Test
    fun `FollowingStoryUsersResponseDto decodes successfully when profiles contain user_id without id`() {
        val jsonStr = """
            {
                "profiles": [
                    {
                        "user_id": "usr_9988",
                        "username": "sara_art",
                        "full_name": "سارا رضایی",
                        "avatar_url": "https://example.com/sara.jpg",
                        "is_verified": true,
                        "verification_type": "blue"
                    }
                ],
                "total": 1
            }
        """.trimIndent()

        val json = kotlinx.serialization.json.Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

        val decoded = json.decodeFromString<ir.coffevista.vista_native.features.stories.domain.FollowingStoryUsersResponseDto>(jsonStr)
        assertEquals(1, decoded.allUsers.size)
        val user = decoded.allUsers[0]
        assertEquals("usr_9988", user.id)
        assertEquals("usr_9988", user.userId)
        assertEquals("sara_art", user.username)
        assertEquals("سارا رضایی", user.fullName)
        assertTrue(user.isVerified)
        assertEquals(ir.coffevista.vista_native.features.stories.domain.StoryVerificationType.Blue, user.verificationType)
    }

    @Test
    fun `normalizeAndSortStoryUsers filters out expired stories and removes empty users`() {
        val now = java.time.Instant.parse("2026-12-25T12:00:00Z")
        val expiredOnlyUser = StoryUser(
            id = "expired_user",
            username = "expired",
            stories = listOf(
                Story(
                    id = "s_exp",
                    userId = "expired_user",
                    mediaUrl = "https://example.com/old.jpg",
                    createdAt = "2026-12-23T10:00:00Z",
                    expiresAt = "2026-12-24T10:00:00Z",
                ),
            ),
        )
        val mixedUser = StoryUser(
            id = "mixed_user",
            username = "mixed",
            stories = listOf(
                Story(
                    id = "s_mixed_exp",
                    userId = "mixed_user",
                    mediaUrl = "https://example.com/old2.jpg",
                    createdAt = "2026-12-23T10:00:00Z",
                    expiresAt = "2026-12-25T11:59:59Z",
                ),
                Story(
                    id = "s_mixed_live",
                    userId = "mixed_user",
                    mediaUrl = "https://example.com/live.jpg",
                    createdAt = "2026-12-25T10:00:00Z",
                    expiresAt = "2026-12-26T10:00:00Z",
                ),
            ),
        )

        val result = StoryRepository.normalizeAndSortStoryUsers(
            users = listOf(expiredOnlyUser, mixedUser),
            now = now,
        )

        assertEquals(1, result.size)
        assertEquals("mixed_user", result.first().id)
        assertEquals(listOf("s_mixed_live"), result.first().stories.map { it.id })
    }

    @Test
    fun `createStory preserves activeCacheOwnerUserId so current user bubble stays first`() = runTest {
        val now = java.time.Instant.now()
        val meStory = Story(
            id = "s_me",
            userId = "me",
            mediaUrl = "https://example.com/me.jpg",
            createdAt = now.minusSeconds(300).toString(),
            expiresAt = now.plusSeconds(3600).toString(),
            isViewed = true,
        )
        val otherStory = Story(
            id = "s_other",
            userId = "other",
            mediaUrl = "https://example.com/other.jpg",
            createdAt = now.minusSeconds(60).toString(),
            expiresAt = now.plusSeconds(3600).toString(),
            isViewed = false,
        )
        val orderingApi = object : StoryApi by fakeApi {
            override suspend fun getActiveStories(): ActiveStoriesResponseDto = ActiveStoriesResponseDto(
                users = listOf(
                    StoryUser(id = "other", username = "other", stories = listOf(otherStory)),
                    StoryUser(id = "me", username = "me", stories = listOf(meStory)),
                ),
            )
            override suspend fun createStory(request: CreateStoryRequestDto): Story = meStory
        }
        val repo = StoryRepository(orderingApi)
        repo.refreshActiveStories(currentUserId = "me")
        assertEquals("me", repo.activeStoryUsers.value.first().id)

        repo.createStory(CreateStoryRequestDto(mediaUrl = "https://example.com/me.jpg", mediaType = "image"))
        assertEquals("me", repo.activeStoryUsers.value.first().id)
    }

    @Test
    fun `getStoryViewsPage preserves server total for pagination`() = runTest {
        val pagingApi = object : StoryApi by fakeApi {
            override suspend fun getStoryViews(storyId: String, limit: Int, offset: Int): StoryViewsResponseDto =
                StoryViewsResponseDto(
                    views = listOf(StoryViewDto(viewerId = "v1", username = "viewer_1")),
                    total = 137,
                )
        }
        val repo = StoryRepository(pagingApi)
        val page = repo.getStoryViewsPage("story_1", limit = 50, offset = 0).getOrThrow()
        assertEquals(1, page.views.size)
        assertEquals(137, page.total)
    }

    @Test
    fun `getReplyAccess returns disabled reason when replies are blocked`() = runTest {
        val restrictedApi = object : StoryApi by fakeApi {
            override suspend fun getReplyAccess(storyId: String): StoryReplyAccessDto =
                StoryReplyAccessDto(canReply = false, reason = "فقط دنبال‌کنندگان می‌توانند پاسخ دهند")
        }
        val repo = StoryRepository(restrictedApi)
        val access = repo.getReplyAccess("story_1").getOrThrow()
        assertFalse(access.canReply)
        assertEquals("فقط دنبال‌کنندگان می‌توانند پاسخ دهند", access.reason)
    }

    @Test
    fun `getStoriesByLocation never calls disabled backend endpoint`() = runTest {
        var locationCalls = 0
        val trackingApi = object : StoryApi by fakeApi {
            override suspend fun getStoriesByLocation(location: String): ActiveStoriesResponseDto {
                locationCalls++
                error("should not be called")
            }
        }
        val repo = StoryRepository(trackingApi)
        val result = repo.getStoriesByLocation("تهران", "me").getOrThrow()
        assertEquals(0, locationCalls)
        assertTrue(result.isEmpty())
    }
}
