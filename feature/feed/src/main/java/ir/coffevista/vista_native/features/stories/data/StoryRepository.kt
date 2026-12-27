package ir.coffevista.vista_native.features.stories.data

import ir.coffevista.vista_native.features.stories.domain.CreateHighlightRequestDto
import ir.coffevista.vista_native.features.stories.domain.CreateStoryRequestDto
import ir.coffevista.vista_native.features.stories.domain.CloseFriendsUpdateRequestDto
import ir.coffevista.vista_native.features.stories.domain.HighlightDto
import ir.coffevista.vista_native.features.stories.domain.Story
import ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswerDto
import ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswerRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryReactRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryReplyAccessDto
import ir.coffevista.vista_native.features.stories.domain.StoryReplyRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryReportRequestDto
import ir.coffevista.vista_native.features.stories.domain.StorySettingsDto
import ir.coffevista.vista_native.features.stories.domain.StoryUser
import ir.coffevista.vista_native.features.stories.domain.StoryView
import ir.coffevista.vista_native.features.stories.domain.StoryVoteRequestDto
import ir.coffevista.vista_native.features.stories.domain.UpdateHighlightRequestDto
import ir.coffevista.vista_native.features.feed.data.LocationMatcher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StoryRepository internal constructor(
    private val api: StoryApi,
    private val ioDispatcher: CoroutineDispatcher,
) {
    @Inject
    constructor(api: StoryApi) : this(api, Dispatchers.IO)

    private val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + ioDispatcher)
    private val _activeStoryUsers = MutableStateFlow<List<StoryUser>>(emptyList())
    val activeStoryUsers: StateFlow<List<StoryUser>> = _activeStoryUsers.asStateFlow()
    @Volatile
    private var activeCacheOwnerUserId: String? = null
    @Volatile
    private var isPlayerOverlayActive: Boolean = false
    @Volatile
    private var hasPendingViewedReorder: Boolean = false
    @Volatile
    private var lastKnownCurrentUserId: String = ""

    fun setPlayerOverlayActive(active: Boolean) {
        isPlayerOverlayActive = active
    }

    /**
     * Applies any viewed-to-end reordering deferred while the story player overlay was open.
     * Safe to invoke immediately after the dismiss animation completes.
     */
    fun commitPendingViewedReorder(currentUserId: String = lastKnownCurrentUserId) {
        val ownerId = currentUserId.ifBlank { lastKnownCurrentUserId }
        if (ownerId.isNotBlank()) {
            lastKnownCurrentUserId = ownerId
        }
        if (!hasPendingViewedReorder) return
        hasPendingViewedReorder = false
        _activeStoryUsers.update { users ->
            normalizeAndSortStoryUsers(users, ownerId)
        }
    }

    fun clearSessionCache() {
        activeCacheOwnerUserId = null
        isPlayerOverlayActive = false
        hasPendingViewedReorder = false
        lastKnownCurrentUserId = ""
        _activeStoryUsers.value = emptyList()
    }

    suspend fun refreshActiveStories(currentUserId: String = ""): Result<List<StoryUser>> = withContext(ioDispatcher) {
        if (currentUserId.isNotBlank()) {
            lastKnownCurrentUserId = currentUserId
        }
        if (currentUserId.isNotBlank() &&
            activeCacheOwnerUserId != null &&
            activeCacheOwnerUserId != currentUserId
        ) {
            _activeStoryUsers.value = emptyList()
        }
        try {
            val response = api.getActiveStories()
            val normalized = normalizeAndSortStoryUsers(response.users, currentUserId)
            if (currentUserId.isNotBlank()) {
                activeCacheOwnerUserId = currentUserId
            }
            if (isPlayerOverlayActive && _activeStoryUsers.value.isNotEmpty()) {
                val previousOrder = _activeStoryUsers.value.map { it.id }
                val byId = normalized.associateBy { it.id }
                val mergedInOrder = previousOrder.mapNotNull { byId[it] } +
                    normalized.filter { it.id !in previousOrder }
                hasPendingViewedReorder = true
                _activeStoryUsers.value = mergedInOrder
            } else {
                _activeStoryUsers.value = normalized
            }
            Result.success(normalized)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStoriesByLocation(
        location: String,
        currentUserId: String = "",
    ): Result<List<StoryUser>> = withContext(ioDispatcher) {
        val trimmed = location.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())

        val remote = try {
            api.getStoriesByLocation(trimmed).users
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (!remote.isNullOrEmpty()) {
            return@withContext Result.success(normalizeAndSortStoryUsers(remote, currentUserId))
        }

        val activeUsers = _activeStoryUsers.value.ifEmpty {
            refreshActiveStories(currentUserId).getOrDefault(emptyList())
        }
        val filtered = activeUsers.mapNotNull { user ->
            val matchingStories = user.stories.filter { story ->
                LocationMatcher.matches(story.location?.name, trimmed) ||
                    story.interactiveElements.any { el ->
                        el.type == "location" && LocationMatcher.matches(el.location?.name, trimmed)
                    }
            }
            if (matchingStories.isEmpty()) null else user.copy(stories = matchingStories)
        }
        Result.success(normalizeAndSortStoryUsers(filtered, currentUserId))
    }

    suspend fun getUserStories(userId: String): Result<List<Story>> = withContext(ioDispatcher) {
        try {
            val response = api.getUserStories(userId)
            Result.success(sortStoriesChronologically(response.stories))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getFollowingUsers(userId: String): Result<List<StoryUser>> = withContext(ioDispatcher) {
        runCatching {
            api.getFollowingUsers(userId).allUsers.map { u ->
                val resolved = u.id.ifBlank { u.userId }
                u.copy(rawId = resolved, rawUserId = resolved)
            }
        }
    }

    suspend fun getCloseFriendIds(): Result<List<String>> = withContext(ioDispatcher) {
        runCatching { api.getCloseFriends() }
    }

    suspend fun updateCloseFriends(friendIds: List<String>): Result<Unit> = withContext(ioDispatcher) {
        runCatching { api.updateCloseFriends(CloseFriendsUpdateRequestDto(friendIds.distinct())) }
    }

    suspend fun createStory(request: CreateStoryRequestDto): Result<Story> = withContext(ioDispatcher) {
        try {
            val story = api.createStory(request)
            refreshActiveStories(activeCacheOwnerUserId.orEmpty())
            Result.success(story)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            api.deleteStory(storyId)
            _activeStoryUsers.update { users ->
                users.map { user ->
                    user.copy(stories = user.stories.filterNot { it.id == storyId })
                }.filter { it.stories.isNotEmpty() }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun markStoryAsViewed(storyId: String, currentUserId: String = "") {
        val ownerId = currentUserId.ifBlank { lastKnownCurrentUserId }
        if (ownerId.isNotBlank()) {
            lastKnownCurrentUserId = ownerId
        }
        var isOwnStory = false
        var markedAny = false
        // 1. Update state immediately in-memory for zero latency; defer queue reordering while overlay is open
        _activeStoryUsers.update { users ->
            val updated = users.map { user ->
                var userChanged = false
                val updatedStories = user.stories.map { story ->
                    if (story.id == storyId) {
                        if (ownerId.isNotBlank() && (story.userId == ownerId || user.id == ownerId)) {
                            isOwnStory = true
                        }
                        if (!story.isViewed) {
                            userChanged = true
                            markedAny = true
                        }
                        story.copy(isViewed = true)
                    } else {
                        story
                    }
                }
                if (userChanged) user.copy(stories = updatedStories) else user
            }
            if (isPlayerOverlayActive) {
                if (markedAny) hasPendingViewedReorder = true
                updated
            } else {
                normalizeAndSortStoryUsers(updated, ownerId)
            }
        }
        if (isOwnStory) return
        // 2. Track on backend asynchronously for non-owner viewers
        scope.launch {
            try {
                api.trackView(storyId)
            } catch (_: Exception) {
                // Non-critical network tracking failure
            }
        }
    }

    suspend fun reactToStory(storyId: String, reaction: String = "heart"): Result<Unit> = withContext(ioDispatcher) {
        try {
            if (reaction.equals("unlike", ignoreCase = true) || reaction.equals("none", ignoreCase = true)) {
                api.removeStoryReaction(storyId)
            } else {
                api.reactToStory(storyId, StoryReactRequestDto(reaction))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeReaction(storyId: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            api.removeStoryReaction(storyId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun replyToStory(
        storyId: String,
        message: String,
        dmMirrored: Boolean = false,
    ): Result<Unit> = withContext(ioDispatcher) {
        try {
            api.replyToStory(
                storyId,
                StoryReplyRequestDto(
                    message = message,
                    metadata = if (dmMirrored) mapOf("dm_mirrored" to true) else emptyMap(),
                ),
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun votePoll(storyId: String, elementId: String, optionIndex: Int): Result<Unit> = withContext(ioDispatcher) {
        val previousSnapshot = _activeStoryUsers.value
        val alreadyVoted = previousSnapshot.asSequence()
            .flatMap { it.stories.asSequence() }
            .firstOrNull { it.id == storyId }
            ?.let { story ->
                val topVoted = story.poll?.let { it.userVotedOptionId != null || it.options.any { opt -> opt.isVoted } } == true
                val elemVoted = story.interactiveElements.any { elem ->
                    (elem.id == elementId || elem.type == "poll") &&
                        elem.poll?.let { it.userVotedOptionId != null || it.options.any { opt -> opt.isVoted } } == true
                }
                topVoted || elemVoted
            } == true
        if (alreadyVoted) {
            return@withContext Result.success(Unit)
        }
        // Optimistic in-memory update
        _activeStoryUsers.update { users ->
            users.map { user ->
                user.copy(
                    stories = user.stories.map { story ->
                        if (story.id == storyId) {
                            val updatedPoll = story.poll?.let { poll ->
                                if (poll.userVotedOptionId != null || poll.options.any { it.isVoted }) {
                                    poll
                                } else {
                                    val updatedOptions = poll.options.mapIndexed { idx, opt ->
                                        if (idx == optionIndex) opt.copy(votesCount = opt.votesCount + 1, isVoted = true)
                                        else opt
                                    }
                                    poll.copy(
                                        options = updatedOptions,
                                        totalVotes = poll.totalVotes + 1,
                                        userVotedOptionId = poll.options.getOrNull(optionIndex)?.id,
                                    )
                                }
                            }
                            val updatedElements = story.interactiveElements.map { elem ->
                                if ((elem.id == elementId || elem.type == "poll") && elem.poll != null) {
                                    val poll = elem.poll
                                    if (poll.userVotedOptionId != null || poll.options.any { it.isVoted }) {
                                        elem
                                    } else {
                                        val updatedOptions = poll.options.mapIndexed { idx, opt ->
                                            if (idx == optionIndex) opt.copy(votesCount = opt.votesCount + 1, isVoted = true)
                                            else opt
                                        }
                                        elem.copy(
                                            poll = poll.copy(
                                                options = updatedOptions,
                                                totalVotes = poll.totalVotes + 1,
                                                userVotedOptionId = poll.options.getOrNull(optionIndex)?.id,
                                            ),
                                        )
                                    }
                                } else elem
                            }
                            story.copy(
                                poll = updatedPoll ?: story.poll,
                                interactiveElements = updatedElements,
                            )
                        } else story
                    },
                )
            }
        }
        try {
            api.votePoll(storyId, elementId, StoryVoteRequestDto(optionIndex))
            Result.success(Unit)
        } catch (e: Exception) {
            // Rollback optimistic vote increment when backend request fails
            _activeStoryUsers.value = previousSnapshot
            Result.failure(e)
        }
    }

    suspend fun votePoll(storyId: String, optionId: String): Result<Unit> =
        votePoll(storyId, elementId = "poll", optionIndex = optionId.toIntOrNull() ?: 0)

    suspend fun reportStory(storyId: String, reason: String, details: String = ""): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            api.reportStory(storyId, StoryReportRequestDto(reason = reason, details = details))
        }
    }

    suspend fun getReplyAccess(storyId: String): Result<StoryReplyAccessDto> = withContext(ioDispatcher) {
        runCatching {
            api.getReplyAccess(storyId)
        }
    }

    suspend fun answerQuestion(storyId: String, elementId: String, answer: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            api.answerQuestion(storyId, elementId, StoryQuestionAnswerRequestDto(answer))
        }
    }

    suspend fun getQuestionAnswers(storyId: String): Result<List<StoryQuestionAnswerDto>> = withContext(ioDispatcher) {
        runCatching {
            api.getQuestionAnswers(storyId).answers
        }
    }

    suspend fun getStorySettings(): Result<StorySettingsDto> = withContext(ioDispatcher) {
        runCatching {
            api.getStorySettings()
        }
    }

    suspend fun updateStorySettings(replyPermission: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            api.updateStorySettings(StorySettingsDto(replyPermission))
        }
    }

    suspend fun getUserHighlights(userId: String): Result<List<HighlightDto>> = withContext(ioDispatcher) {
        runCatching {
            api.getUserHighlights(userId).highlights.map { hl ->
                hl.copy(stories = sortStoriesChronologically(hl.stories))
            }
        }
    }

    suspend fun getHighlightCount(userId: String): Result<Int> = withContext(ioDispatcher) {
        runCatching {
            api.getHighlightCount(userId).count
        }
    }

    suspend fun createHighlight(title: String, coverUrl: String?, storyIds: List<String>): Result<HighlightDto> = withContext(ioDispatcher) {
        runCatching {
            api.createHighlight(CreateHighlightRequestDto(title = title, coverUrl = coverUrl, storyIds = storyIds))
        }
    }

    suspend fun updateHighlight(
        highlightId: String,
        title: String? = null,
        coverUrl: String? = null,
        storyIds: List<String>? = null,
    ): Result<HighlightDto> = withContext(ioDispatcher) {
        runCatching {
            api.updateHighlight(
                highlightId = highlightId,
                request = UpdateHighlightRequestDto(title = title, coverUrl = coverUrl, storyIds = storyIds),
            )
        }
    }

    suspend fun deleteHighlight(highlightId: String): Result<Unit> = withContext(ioDispatcher) {
        runCatching {
            api.deleteHighlight(highlightId)
        }
    }

    suspend fun getStoryById(storyId: String): Result<Story> = withContext(ioDispatcher) {
        runCatching {
            api.getStoryById(storyId)
        }
    }

    suspend fun getStoryViewsPage(
        storyId: String,
        limit: Int = 50,
        offset: Int = 0,
    ): Result<ir.coffevista.vista_native.features.stories.domain.StoryViewsResponseDto> = withContext(ioDispatcher) {
        try {
            Result.success(api.getStoryViews(storyId, limit, offset))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getStoryViews(storyId: String, limit: Int = 50, offset: Int = 0): Result<List<StoryView>> =
        getStoryViewsPage(storyId, limit, offset).map { it.toDomainViews() }

    companion object {
        private fun parseEpochMillis(iso: String?): Long =
            iso?.let { runCatching { Instant.parse(it).toEpochMilli() }.getOrNull() } ?: 0L

        fun sortStoriesChronologically(stories: List<Story>): List<Story> =
            stories.sortedWith(
                compareBy<Story> { story -> parseEpochMillis(story.createdAt) }
                    .thenBy { it.id },
            )

        private fun mergeStoriesById(stories: List<Story>): List<Story> {
            val byId = LinkedHashMap<String, Story>(stories.size)
            for (incoming in stories) {
                val existing = byId[incoming.id]
                if (existing == null) {
                    byId[incoming.id] = incoming
                } else {
                    val existingTs = parseEpochMillis(existing.createdAt)
                    val incomingTs = parseEpochMillis(incoming.createdAt)
                    val winner = if (incomingTs >= existingTs) incoming else existing
                    byId[incoming.id] = winner.copy(isViewed = existing.isViewed || incoming.isViewed)
                }
            }
            return byId.values.toList()
        }

        fun normalizeAndSortStoryUsers(
            users: List<StoryUser>,
            currentUserId: String = "",
            now: Instant = Instant.now(),
        ): List<StoryUser> {
            val mergedUsers = LinkedHashMap<String, StoryUser>(users.size)
            for (rawUser in users) {
                val resolvedId = rawUser.id.ifBlank { rawUser.userId }
                if (resolvedId.isBlank()) continue
                val existing = mergedUsers[resolvedId]
                if (existing == null) {
                    mergedUsers[resolvedId] = rawUser.copy(rawId = resolvedId, rawUserId = resolvedId)
                } else {
                    val combinedStories = existing.stories + rawUser.stories
                    val latestAt = listOfNotNull(existing.lastStoryAt, rawUser.lastStoryAt)
                        .maxByOrNull { parseEpochMillis(it) }
                    mergedUsers[resolvedId] = existing.copy(
                        rawId = resolvedId,
                        rawUserId = resolvedId,
                        username = existing.username.ifBlank { rawUser.username },
                        fullName = existing.fullName?.takeIf { it.isNotBlank() } ?: rawUser.fullName,
                        avatarUrl = existing.avatarUrl?.takeIf { it.isNotBlank() } ?: rawUser.avatarUrl,
                        isVerified = existing.isVerified || rawUser.isVerified,
                        isPremium = existing.isPremium || rawUser.isPremium,
                        verificationTypeRaw = existing.verificationTypeRaw ?: rawUser.verificationTypeRaw,
                        role = existing.role ?: rawUser.role,
                        accountType = existing.accountType ?: rawUser.accountType,
                        lastStoryAt = latestAt,
                        stories = combinedStories,
                    )
                }
            }

            return mergedUsers.values
                .mapNotNull { user ->
                    val dedupedStories = mergeStoriesById(user.stories)
                    val activeStories = dedupedStories.filter { story ->
                        story.expiresAt.isBlank() ||
                            runCatching { Instant.parse(story.expiresAt).isAfter(now) }.getOrDefault(true)
                    }
                    if (activeStories.isEmpty()) null
                    else user.copy(stories = sortStoriesChronologically(activeStories))
                }
                .sortedWith(
                    compareByDescending<StoryUser> { user ->
                        currentUserId.isNotBlank() && user.id == currentUserId
                    }
                        .thenByDescending { it.hasUnseenStories }
                        .thenByDescending { user ->
                            maxOf(
                                parseEpochMillis(user.lastStoryAt),
                                user.stories.maxOfOrNull { parseEpochMillis(it.createdAt) } ?: 0L,
                            )
                        },
                )
        }
    }
}
