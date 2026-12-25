package ir.coffevista.vista_native.features.feed.data

import ir.coffevista.vista_native.core.database.feed.FeedDao
import ir.coffevista.vista_native.core.database.feed.FeedPageStateEntity
import ir.coffevista.vista_native.core.database.feed.FeedPostEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentRepositorySecurityTest {

    @Test
    fun getReplies_terminatesSafelyOnCyclesAndEnforcesMaxDepth() = runTest {
        val api = RecordingCommentApi(
            comments = listOf(
                dto(id = "c1", parentId = "root", createdAt = "2026-10-01T10:00:00Z"),
                dto(id = "c2", parentId = "c1", createdAt = "2026-10-01T10:01:00Z"),
                // Cycle back to c1 and self-reference on root
                dto(id = "c1", parentId = "c2", createdAt = "2026-10-01T10:02:00Z"),
                dto(id = "root", parentId = "c2", createdAt = "2026-10-01T09:59:00Z"),
            ),
        )
        val dao = RecordingCommentFeedDao()
        val repository = DefaultCommentRepository(api, dao)

        val replies = repository.getReplies(postId = "post-1", parentCommentId = "root")

        assertEquals(listOf("root" to "post-1"), api.replyQueries)
        assertTrue(api.commentListQueries.isEmpty())
        assertEquals(1, replies.size)
        assertEquals("c1", replies.first().id)
        assertEquals(listOf("c2"), replies.first().replies.map(Comment::id))
        assertTrue(replies.first().replies.first().replies.isEmpty())

        // Deep chain exceeding MAX_REPLY_DEPTH (32)
        val deepChain = (1..45).map { idx ->
            val parent = if (idx == 1) "deep-root" else "d-${idx - 1}"
            dto(id = "d-$idx", parentId = parent, createdAt = "2026-10-01T10:%02d:00Z".format(idx % 60))
        }
        val deepRepo = DefaultCommentRepository(RecordingCommentApi(comments = deepChain), dao)
        val deepReplies = deepRepo.getReplies(postId = "post-deep", parentCommentId = "deep-root")

        var depth = 0
        var current: List<Comment> = deepReplies
        while (current.isNotEmpty()) {
            depth += 1
            current = current.first().replies
        }
        assertEquals(32, depth)
    }

    @Test
    fun deleteComment_syncsAuthoritativeServerCount() = runTest {
        val api = RecordingCommentApi(authoritativeCount = 7L)
        val dao = RecordingCommentFeedDao()
        val repository = DefaultCommentRepository(api, dao)

        repository.deleteComment(postId = "post-42", commentId = "c-9")

        assertEquals(listOf("c-9"), api.deletedCommentIds)
        assertEquals(listOf("post-42"), api.countQueries)
        assertEquals(listOf("post-42" to 7L), dao.exactCountsSet)
        assertTrue(dao.deltaUpdates.isEmpty())
    }

    private fun dto(id: String, parentId: String?, createdAt: String) = CommentResponseDto(
        id = id,
        postId = "post-1",
        userId = "user-1",
        content = "comment $id",
        createdAt = createdAt,
        parentCommentId = parentId,
    )
}

private class RecordingCommentApi(
    private val comments: List<CommentResponseDto> = emptyList(),
    private val authoritativeCount: Long = 0L,
) : CommentApi {
    val deletedCommentIds = mutableListOf<String>()
    val countQueries = mutableListOf<String>()
    val replyQueries = mutableListOf<Pair<String, String>>()
    val commentListQueries = mutableListOf<Pair<String, Int>>()

    override suspend fun getComments(postId: String, limit: Int, offset: Int): CommentListResponseDto {
        commentListQueries += postId to limit
        return CommentListResponseDto(comments = comments, hasMore = false)
    }

    override suspend fun getReplies(
        parentCommentId: String,
        postId: String,
        limit: Int,
    ): CommentListResponseDto {
        replyQueries += parentCommentId to postId
        return CommentListResponseDto(comments = comments, hasMore = false)
    }

    override suspend fun getCommentCount(postId: String, count: Boolean): CommentCountResponseDto {
        countQueries += postId
        return CommentCountResponseDto(count = authoritativeCount)
    }

    override suspend fun createComment(request: CreateCommentRequestDto): CommentResponseDto = error("unused")

    override suspend fun deleteComment(commentId: String) {
        deletedCommentIds += commentId
    }

    override suspend fun updateComment(commentId: String, request: UpdateCommentRequestDto): CommentResponseDto =
        error("unused")

    override suspend fun reportComment(commentId: String, request: ReportCommentRequestDto) = Unit

    override suspend fun addMentions(commentId: String, request: CommentMentionsRequestDto) = Unit
}

private class RecordingCommentFeedDao : FeedDao {
    val exactCountsSet = mutableListOf<Pair<String, Long>>()
    val deltaUpdates = mutableListOf<Pair<String, Long>>()

    override fun observeFeed(accountId: String): Flow<List<FeedPostEntity>> = flowOf(emptyList())
    override fun observePageState(accountId: String): Flow<FeedPageStateEntity?> = flowOf(null)
    override suspend fun getPageState(accountId: String): FeedPageStateEntity? = null
    override suspend fun insertPosts(posts: List<FeedPostEntity>) = Unit
    override suspend fun upsertPageState(state: FeedPageStateEntity) = Unit
    override suspend fun deletePosts(accountId: String) = Unit
    override suspend fun deletePageState(accountId: String) = Unit
    override suspend fun deletePostsAndNamespaces(accountId: String, namespacePrefix: String) = Unit
    override suspend fun deletePageStatesAndNamespaces(accountId: String, namespacePrefix: String) = Unit
    override suspend fun getMaxSortOrder(accountId: String): Long? = null
    override suspend fun getPostCount(accountId: String): Int = 0
    override suspend fun getExistingPostIds(accountId: String, postIds: List<String>): List<String> = emptyList()
    override fun observePostById(accountId: String, postId: String): Flow<FeedPostEntity?> = flowOf(null)
    override fun observePostByIdInAccount(
        accountId: String,
        namespacePrefix: String,
        postId: String,
    ): Flow<FeedPostEntity?> = flowOf(null)
    override suspend fun findPostByIdInAccount(
        accountId: String,
        namespacePrefix: String,
        postId: String,
    ): FeedPostEntity? = null
    override fun observeAnyPostById(postId: String): Flow<FeedPostEntity?> = flowOf(null)
    override suspend fun findAnyPostById(postId: String): FeedPostEntity? = null
    override suspend fun updateLikeState(postId: String, isLiked: Boolean, likeCount: Long) = Unit
    override suspend fun updateLikeStateForAccount(
        accountId: String,
        namespacePrefix: String,
        postId: String,
        isLiked: Boolean,
        likeCount: Long,
    ) = Unit
    override suspend fun updateSaveState(postId: String, isSaved: Boolean) = Unit
    override suspend fun updateSaveStateForAccount(
        accountId: String,
        namespacePrefix: String,
        postId: String,
        isSaved: Boolean,
    ) = Unit
    override suspend fun updateCommentCount(postId: String, delta: Long) {
        deltaUpdates += postId to delta
    }
    override suspend fun setCommentCount(postId: String, exactCount: Long) {
        exactCountsSet += postId to exactCount
    }
    override suspend fun updatePostFields(
        postId: String,
        content: String?,
        hideLikeCount: Boolean?,
        hideCommentCount: Boolean?,
    ) = Unit
    override suspend fun updateAuthorFollowStatus(authorId: String, followStatus: String) = Unit
    override suspend fun deletePostEverywhere(postId: String) = Unit
    override suspend fun deletePostForAccount(accountId: String, namespacePrefix: String, postId: String) = Unit
    override suspend fun getPostsWithLocation(
        accountId: String,
        namespacePrefix: String,
        limit: Int,
    ): List<FeedPostEntity> = emptyList()
}
