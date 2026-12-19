package ir.coffevista.vista_native.features.profile.ui.follow

import ir.coffevista.vista_native.features.profile.data.FollowActionRequestDto
import ir.coffevista.vista_native.features.profile.data.FollowActionResponseDto
import ir.coffevista.vista_native.features.profile.data.FollowListResponseDto
import ir.coffevista.vista_native.features.profile.data.FollowUserDto
import ir.coffevista.vista_native.features.profile.data.ProfileHighlightsResponseDto
import ir.coffevista.vista_native.features.profile.data.PublicProfileApi
import ir.coffevista.vista_native.features.profile.data.PublicProfileDto
import ir.coffevista.vista_native.features.profile.data.ReportProfileRequestDto
import ir.coffevista.vista_native.features.profile.data.UnfollowResponseDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

@OptIn(ExperimentalCoroutinesApi::class)
class FollowersFollowingViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    private class FakePublicProfileApi : PublicProfileApi {
        val sampleFollower = FollowUserDto(
            userId = "u1",
            username = "ali_vista",
            fullName = "علی ویستا",
            isFollowing = false,
            isFollower = true,
        )

        val sampleFollowing = FollowUserDto(
            userId = "u2",
            username = "sara_design",
            fullName = "سارا",
            isFollowing = true,
            isFollower = false,
        )

        var lastFollowTarget: String? = null
        var lastUnfollowTarget: String? = null

        override suspend fun fetchPublicProfile(userId: String): Response<PublicProfileDto> =
            error("unused")

        override suspend fun fetchProfileByUsername(username: String): Response<PublicProfileDto> =
            error("unused")

        override suspend fun follow(request: FollowActionRequestDto): Response<FollowActionResponseDto> {
            lastFollowTarget = request.targetUserId
            return Response.success(FollowActionResponseDto(status = "following", message = "ok"))
        }

        override suspend fun unfollow(request: FollowActionRequestDto): Response<UnfollowResponseDto> {
            lastUnfollowTarget = request.targetUserId
            return Response.success(UnfollowResponseDto(status = "unfollowed"))
        }

        override suspend fun getFollowers(userId: String, limit: Int, offset: Int): Response<FollowListResponseDto> {
            return Response.success(FollowListResponseDto(profiles = listOf(sampleFollower), total = 1))
        }

        override suspend fun getFollowing(userId: String, limit: Int, offset: Int): Response<FollowListResponseDto> {
            return Response.success(FollowListResponseDto(profiles = listOf(sampleFollowing), total = 1))
        }

        override suspend fun getUserHighlights(userId: String): Response<ProfileHighlightsResponseDto> {
            return Response.success(ProfileHighlightsResponseDto())
        }

        override suspend fun createHighlight(request: ir.coffevista.vista_native.features.profile.data.CreateProfileHighlightRequestDto): Response<ir.coffevista.vista_native.features.profile.data.ProfileHighlightDto> =
            Response.success(ir.coffevista.vista_native.features.profile.data.ProfileHighlightDto(id = "hl_1", title = request.title))

        override suspend fun updateHighlight(highlightId: String, request: ir.coffevista.vista_native.features.profile.data.UpdateProfileHighlightRequestDto): Response<ir.coffevista.vista_native.features.profile.data.ProfileHighlightDto> =
            Response.success(ir.coffevista.vista_native.features.profile.data.ProfileHighlightDto(id = highlightId, title = request.title.orEmpty()))

        override suspend fun deleteHighlight(highlightId: String): Response<Unit> =
            Response.success(Unit)

        override suspend fun getOwnNote(): Response<ir.coffevista.vista_native.features.profile.data.ProfileNoteDto?> =
            Response.success(null)

        override suspend fun upsertNote(request: ir.coffevista.vista_native.features.profile.data.UpsertNoteRequestDto): Response<ir.coffevista.vista_native.features.profile.data.ProfileNoteDto> =
            Response.success(ir.coffevista.vista_native.features.profile.data.ProfileNoteDto(content = request.content))

        override suspend fun deleteNote(): Response<Unit> =
            Response.success(Unit)

        override suspend fun getBatchNotes(request: ir.coffevista.vista_native.features.profile.data.BatchNotesRequestDto): Response<Map<String, ir.coffevista.vista_native.features.profile.data.ProfileNoteDto>> =
            Response.success(emptyMap())

        override suspend fun reportProfile(request: ReportProfileRequestDto): Response<Unit> {
            return Response.success(Unit)
        }

        override suspend fun analyzePublicProfile(
            userId: String,
            request: ir.coffevista.vista_native.features.profile.data.SocialProfileAnalyzeRequestDto,
        ): Response<ir.coffevista.vista_native.features.profile.data.SocialProfileAnalysisDto> =
            Response.success(
                ir.coffevista.vista_native.features.profile.data.SocialProfileAnalysisDto(
                    targetUserId = userId,
                    mode = request.mode,
                ),
            )

        override suspend fun askAboutPublicProfile(
            userId: String,
            request: ir.coffevista.vista_native.features.profile.data.SocialProfileAskRequestDto,
        ): Response<ir.coffevista.vista_native.features.profile.data.SocialProfileAskResponseDto> =
            Response.success(
                ir.coffevista.vista_native.features.profile.data.SocialProfileAskResponseDto(
                    targetUserId = userId,
                    answer = "پاسخ آزمایشی",
                ),
            )
    }

    private lateinit var fakeApi: FakePublicProfileApi
    private lateinit var viewModel: FollowersFollowingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        fakeApi = FakePublicProfileApi()
        viewModel = FollowersFollowingViewModel(fakeApi)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `bind loads followers and following correctly`() = runTest(dispatcher) {
        viewModel.bind("target_user", initialTab = 0)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(0, state.selectedTab)
        assertEquals(1, state.followers.size)
        assertEquals(1, state.following.size)
        assertEquals("ali_vista", state.followers.first().username)
        assertEquals("sara_design", state.following.first().username)
        assertFalse(state.isLoading)
    }

    @Test
    fun `search query filters list by username or full name`() = runTest(dispatcher) {
        viewModel.bind("target_user", initialTab = 0)
        advanceUntilIdle()

        viewModel.onSearchQueryChanged("sara")
        assertEquals(0, viewModel.uiState.value.filteredFollowers.size)
        assertEquals(1, viewModel.uiState.value.filteredFollowing.size)

        viewModel.onSearchQueryChanged("ali")
        assertEquals(1, viewModel.uiState.value.filteredFollowers.size)
        assertEquals(0, viewModel.uiState.value.filteredFollowing.size)
    }

    @Test
    fun `toggleFollow optimistic updates state and triggers api`() = runTest(dispatcher) {
        viewModel.bind("target_user", initialTab = 0)
        advanceUntilIdle()

        val follower = viewModel.uiState.value.followers.first()
        assertFalse(follower.isFollowing)

        viewModel.toggleFollow(follower)
        advanceUntilIdle()

        assertEquals("u1", fakeApi.lastFollowTarget)
        assertTrue(viewModel.uiState.value.followers.first().isFollowing)
    }
}
