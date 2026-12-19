package ir.coffevista.vista_native.features.feed.ui

import ir.coffevista.vista_native.features.feed.data.FeedAppendResult
import ir.coffevista.vista_native.features.feed.data.FeedKind
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRefreshResult
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import ir.coffevista.vista_native.features.feed.data.FeedSnapshot
import ir.coffevista.vista_native.features.feed.data.SocialAiChatTurnDto
import ir.coffevista.vista_native.features.feed.data.SocialCommentsSummaryDto
import ir.coffevista.vista_native.features.feed.data.SocialPostAnalysisDto
import ir.coffevista.vista_native.features.feed.data.SocialPostAskResponseDto
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PostAiControllerTest {

    private fun samplePost(id: String = "post-1", commentCount: Long = 4L) = FeedPost(
        id = id,
        userId = "user-1",
        content = "امروز نسخه جدید ویستا AI منتشر شد",
        imageUrl = null,
        imageUrls = emptyList(),
        videoUrl = null,
        musicUrl = null,
        aspectRatio = null,
        musicTitle = null,
        tags = listOf("ویستا"),
        likeCount = 12,
        commentCount = commentCount,
        isLiked = false,
        isSaved = false,
        hideLikeCount = false,
        hideCommentCount = false,
        authorUsername = "ali",
        authorFullName = "علی",
        authorAvatarUrl = null,
        authorIsVerified = true,
        authorVerificationType = "blueTick",
        createdAt = "2026-12-19T10:00:00Z",
    )

    private class FakeFeedRepository : FeedRepository {
        val analyzeCalls = mutableListOf<Pair<String, String>>()
        val commentsCalls = mutableListOf<String>()
        val askCalls = mutableListOf<Triple<String, String, List<SocialAiChatTurnDto>>>()

        var analyzeResult: (String, String) -> Result<SocialPostAnalysisDto> = { postId, mode ->
            Result.success(
                SocialPostAnalysisDto(
                    postId = postId,
                    mode = mode,
                    headline = "تیتر $mode",
                    verdict = if (mode == "fact_check") "verified" else "explained",
                    summary = "خلاصه $mode برای $postId",
                    keyPoints = listOf("نکته ۱"),
                    suggestedQuestions = listOf("پیشنهاد $mode ۱", "پیشنهاد $mode ۲"),
                ),
            )
        }
        var commentsResult: (String) -> Result<SocialCommentsSummaryDto> = { postId ->
            Result.success(
                SocialCommentsSummaryDto(
                    postId = postId,
                    commentCount = 4,
                    overallMood = "مثبت",
                    summary = "جمع‌بندی نظرات $postId",
                    viewpoints = listOf("دیدگاه اول"),
                ),
            )
        }
        var askHandler: suspend (String, String, List<SocialAiChatTurnDto>) -> Result<SocialPostAskResponseDto> =
            { postId, question, _ ->
                Result.success(
                    SocialPostAskResponseDto(
                        postId = postId,
                        answer = "پاسخ به: $question",
                        suggestedQuestions = listOf("سوال بعدی"),
                        usedWeb = question.contains("منبع"),
                    ),
                )
            }

        override suspend fun analyzePost(postId: String, mode: String): Result<SocialPostAnalysisDto> {
            analyzeCalls += postId to mode
            return analyzeResult(postId, mode)
        }

        override suspend fun summarizePostComments(postId: String): Result<SocialCommentsSummaryDto> {
            commentsCalls += postId
            return commentsResult(postId)
        }

        override suspend fun askAboutPost(
            postId: String,
            question: String,
            history: List<SocialAiChatTurnDto>,
        ): Result<SocialPostAskResponseDto> {
            askCalls += Triple(postId, question, history)
            return askHandler(postId, question, history)
        }

        override fun observeFeed(accountId: String, kind: FeedKind): Flow<FeedSnapshot> = emptyFlow()
        override fun getPostById(accountId: String, postId: String): Flow<FeedPost?> = emptyFlow()
        override fun observeUserPosts(accountId: String, userId: String): Flow<FeedSnapshot> = emptyFlow()
        override suspend fun refreshFeed(accountId: String, kind: FeedKind): FeedRefreshResult = FeedRefreshResult(0, hasMore = false)
        override suspend fun loadMoreFeed(accountId: String, kind: FeedKind): FeedAppendResult = FeedAppendResult.EndReached
        override suspend fun refreshPost(accountId: String, postId: String): FeedPost = error("unused")
        override suspend fun refreshUserPosts(accountId: String, userId: String): FeedRefreshResult = FeedRefreshResult(0, hasMore = false)
        override suspend fun loadMoreUserPosts(accountId: String, userId: String): FeedAppendResult = FeedAppendResult.EndReached
        override suspend fun getHashtagPosts(accountId: String, hashtag: String, offset: Int): FeedSnapshot = error("unused")
        override suspend fun getLocationPosts(accountId: String, location: String, offset: Int): FeedSnapshot = error("unused")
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
    }

    @Test
    fun openCachesPerModeAndPreservesMessagesAcrossModeSwitches() = runTest {
        val repo = FakeFeedRepository()
        val controller = PostAiController(TestScope(StandardTestDispatcher(testScheduler)), repo)
        val post = samplePost("post-1")

        controller.open(post, mode = "explain", focusInput = true)
        advanceUntilIdle()

        assertEquals(1, repo.analyzeCalls.size)
        assertEquals("تیتر explain", controller.state.value.result?.headline)
        assertEquals(listOf("پیشنهاد explain ۱", "پیشنهاد explain ۲"), controller.state.value.suggestedQuestions)
        assertTrue(controller.state.value.focusInputOnOpen)

        controller.askQuestion("منبع این خبر چیه؟")
        advanceUntilIdle()

        assertEquals(2, controller.state.value.messages.size)
        assertTrue(controller.state.value.messages[0].isUser)
        assertTrue(controller.state.value.messages[1].usedWeb)
        // First turn seeds summary into history
        assertEquals(
            listOf(SocialAiChatTurnDto("assistant", "خلاصه explain برای post-1")),
            repo.askCalls.single().third,
        )

        // Switch to comments_summary and back to explain -> explain is cached, messages stay!
        controller.selectMode("comments_summary")
        advanceUntilIdle()
        assertEquals("جمع‌بندی نظرات post-1", controller.state.value.commentsSummary?.summary)
        assertEquals(2, controller.state.value.messages.size)

        controller.selectMode("explain")
        advanceUntilIdle()
        assertEquals(1, repo.analyzeCalls.size)
        assertEquals(1, repo.commentsCalls.size)
        assertEquals(2, controller.state.value.messages.size)
    }

    @Test
    fun askQuestionCapsHistoryAt8ExcludesErrorsAndHandlesResetOrNewPost() = runTest {
        val repo = FakeFeedRepository()
        val gate = CompletableDeferred<Result<SocialPostAskResponseDto>>()
        var failNext = false
        repo.askHandler = { postId, question, _ ->
            if (question == "منتظر بمان") {
                gate.await()
            } else if (failNext) {
                failNext = false
                Result.failure(IllegalStateException("خطای موقت"))
            } else {
                Result.success(
                    SocialPostAskResponseDto(
                        postId = postId,
                        answer = "پاسخ: $question",
                        suggestedQuestions = listOf("بعدی؟"),
                    ),
                )
            }
        }

        val controller = PostAiController(TestScope(StandardTestDispatcher(testScheduler)), repo)
        val post1 = samplePost("post-1")
        controller.open(post1, mode = "explain")
        advanceUntilIdle()

        // Blank question ignored
        controller.askQuestion("   ")
        advanceUntilIdle()
        assertTrue(controller.state.value.messages.isEmpty())

        // Error bubble added, then skipped from subsequent history
        failNext = true
        controller.askQuestion("سوال خطادار")
        advanceUntilIdle()
        assertTrue(controller.state.value.messages.last().isError)

        for (i in 1..6) {
            controller.askQuestion("سوال $i")
            advanceUntilIdle()
        }
        val lastHistory = repo.askCalls.last().third
        assertEquals(8, lastHistory.size)
        assertFalse(lastHistory.any { it.content.contains("خطای موقت") })

        // Concurrent send is ignored while isSendingMessage == true
        controller.askQuestion("منتظر بمان")
        assertTrue(controller.state.value.isSendingMessage)
        val countBeforeConcurrent = repo.askCalls.size
        controller.askQuestion("سوال تکراری حین ارسال")
        assertEquals(countBeforeConcurrent, repo.askCalls.size)
        gate.complete(Result.success(SocialPostAskResponseDto(postId = "post-1", answer = "تمام")))
        advanceUntilIdle()
        assertFalse(controller.state.value.isSendingMessage)

        // Reset clears messages but keeps analysis
        controller.resetChat()
        assertTrue(controller.state.value.messages.isEmpty())
        assertEquals("تیتر explain", controller.state.value.result?.headline)

        // Opening another post clears old chat and dismiss clears state
        controller.askQuestion("سوال قبل از تعویض")
        advanceUntilIdle()
        controller.open(samplePost("post-2"), mode = "fact_check")
        advanceUntilIdle()
        assertTrue(controller.state.value.messages.isEmpty())
        assertEquals("post-2", controller.state.value.post?.id)

        controller.dismiss()
        assertNull(controller.state.value.post)
    }

    @Test
    fun retryRecoversAfterFailure() = runTest {
        val repo = FakeFeedRepository()
        var shouldFail = true
        repo.commentsResult = { postId ->
            if (shouldFail) {
                shouldFail = false
                Result.failure(IllegalStateException("خطای شبکه"))
            } else {
                Result.success(SocialCommentsSummaryDto(postId = postId, commentCount = 3, overallMood = "مثبت", summary = "عالی"))
            }
        }
        val controller = PostAiController(TestScope(StandardTestDispatcher(testScheduler)), repo)
        controller.open(samplePost("post-9"), mode = "comments_summary")
        advanceUntilIdle()
        assertEquals("خطای شبکه", controller.state.value.error)

        controller.retry()
        advanceUntilIdle()
        assertNull(controller.state.value.error)
        assertEquals("عالی", controller.state.value.commentsSummary?.summary)
    }
}
