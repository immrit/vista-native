package ir.coffevista.vista_native.features.feed.data

import kotlinx.coroutines.flow.Flow

enum class FeedKind {
    Explore,
    Following,
}

data class FeedTab(
    val id: String,
    val title: String,
    val icon: String = "",
    val kind: String = "topic", // for_you | following | media | topic | tag
    val mediaType: String = "",
    val tags: List<String> = emptyList(),
    val pinnedByDefault: Boolean = true,
    val accentHex: String = "",
    val isCustom: Boolean = false,
    val sortOrder: Int = 0,
    val badgeText: String = "",
    val isChallenge: Boolean = false,
    val startsAt: String = "",
    val endsAt: String = "",
    val aiDescription: String = "",
    val aiBoost: Double = 1.0,
    val autoSortLocked: Boolean = false,
    val aiScore: Double = 0.0,
    val aiReason: String = "",
) {
    fun toLegacyFeedKind(): FeedKind =
        if (kind == "following" || id == "following") FeedKind.Following else FeedKind.Explore

    object Defaults {
        val ForYou = FeedTab(
            id = "for_you",
            title = "برای شما",
            icon = "sparkles",
            kind = "for_you",
            pinnedByDefault = true,
            accentHex = "#38BDF8",
        )
        val Following = FeedTab(
            id = "following",
            title = "دنبال‌شده‌ها",
            icon = "people",
            kind = "following",
            pinnedByDefault = true,
            accentHex = "#60A5FA",
        )
        val Music = FeedTab(
            id = "music",
            title = "موزیک",
            icon = "music_note",
            kind = "media",
            mediaType = "music",
            tags = listOf("موزیک", "آهنگ", "موسیقی", "music"),
            pinnedByDefault = true,
            accentHex = "#A855F7",
        )
        val Video = FeedTab(
            id = "video",
            title = "ویدیو و کلیپ",
            icon = "play_circle",
            kind = "media",
            mediaType = "video",
            tags = listOf("ویدیو", "کلیپ", "فیلم", "video"),
            pinnedByDefault = true,
            accentHex = "#F43F5E",
        )
        val Cinema = FeedTab(
            id = "cinema",
            title = "سینما و فیلم",
            icon = "movie",
            kind = "topic",
            tags = listOf("فیلم", "سینما", "سریال", "انیمه", "cinema", "movie"),
            pinnedByDefault = true,
            accentHex = "#FB923C",
        )
        val Tech = FeedTab(
            id = "tech",
            title = "تکنولوژی",
            icon = "memory",
            kind = "topic",
            tags = listOf("تکنولوژی", "هوش_مصنوعی", "برنامه_نویسی", "موبایل", "tech", "ai"),
            pinnedByDefault = false,
            accentHex = "#22D3EE",
        )
        val Gaming = FeedTab(
            id = "gaming",
            title = "گیمینگ",
            icon = "sports_esports",
            kind = "topic",
            tags = listOf("گیم", "بازی", "گیمینگ", "gaming", "game"),
            pinnedByDefault = false,
            accentHex = "#34D399",
        )
        val Sports = FeedTab(
            id = "sports",
            title = "ورزش",
            icon = "sports_soccer",
            kind = "topic",
            tags = listOf("ورزش", "فوتبال", "بدنسازی", "sport", "football"),
            pinnedByDefault = false,
            accentHex = "#10B981",
        )
        val Art = FeedTab(
            id = "art",
            title = "هنر و طراحی",
            icon = "palette",
            kind = "topic",
            tags = listOf("هنر", "طراحی", "عکاسی", "نقاشی", "art", "design"),
            pinnedByDefault = false,
            accentHex = "#EC4899",
        )

        val All = listOf(ForYou, Following, Music, Video, Cinema, Tech, Gaming, Sports, Art)
    }
}

data class FeedSnapshot(
    val posts: List<FeedPost>,
    val hasMore: Boolean,
    val nextOffset: Int,
)

data class FeedRefreshResult(
    val itemCount: Int,
    val hasMore: Boolean,
)

sealed interface FeedAppendResult {
    data class Appended(
        val newItemCount: Int,
        val hasMore: Boolean,
    ) : FeedAppendResult

    data object EndReached : FeedAppendResult
    data object IgnoredAlreadyLoading : FeedAppendResult
}

interface FeedRepository {
    fun observeFeed(
        accountId: String,
        kind: FeedKind = FeedKind.Explore,
    ): Flow<FeedSnapshot>

    fun observeFeedTab(
        accountId: String,
        tab: FeedTab,
    ): Flow<FeedSnapshot> = observeFeed(accountId, tab.toLegacyFeedKind())

    fun getPostById(accountId: String, postId: String): Flow<FeedPost?>
    fun observeUserPosts(accountId: String, userId: String): Flow<FeedSnapshot>
    suspend fun refreshFeed(
        accountId: String,
        kind: FeedKind = FeedKind.Explore,
    ): FeedRefreshResult

    suspend fun refreshFeedTab(
        accountId: String,
        tab: FeedTab,
    ): FeedRefreshResult = refreshFeed(accountId, tab.toLegacyFeedKind())

    suspend fun loadMoreFeed(
        accountId: String,
        kind: FeedKind = FeedKind.Explore,
    ): FeedAppendResult

    suspend fun loadMoreFeedTab(
        accountId: String,
        tab: FeedTab,
    ): FeedAppendResult = loadMoreFeed(accountId, tab.toLegacyFeedKind())

    suspend fun fetchRemoteFeedTopics(): List<FeedTab> = emptyList()
    suspend fun refreshPost(accountId: String, postId: String): FeedPost
    suspend fun refreshUserPosts(accountId: String, userId: String): FeedRefreshResult
    suspend fun loadMoreUserPosts(accountId: String, userId: String): FeedAppendResult
    suspend fun getHashtagPosts(accountId: String, hashtag: String, offset: Int): FeedSnapshot
    suspend fun getLocationPosts(accountId: String, location: String, offset: Int): FeedSnapshot
    suspend fun clearAccount(accountId: String)
    suspend fun toggleLike(accountId: String, postId: String, ownerId: String, isLiked: Boolean, newLikeCount: Long)
    suspend fun toggleSave(accountId: String, postId: String, isSaved: Boolean)
    suspend fun updatePost(
        accountId: String,
        postId: String,
        content: String? = null,
        hideLikeCount: Boolean? = null,
        hideCommentCount: Boolean? = null,
        moderationReason: String? = null,
        clearContent: Boolean? = null,
        clearImage: Boolean? = null,
        clearVideo: Boolean? = null,
        clearMusic: Boolean? = null,
        notifyUser: Boolean? = null,
    ): FeedPost
    suspend fun deletePost(accountId: String, postId: String)
    suspend fun reportPost(postId: String, reportedUserId: String, reason: String, additionalDetails: String? = null)
    suspend fun submitAppeal(postId: String, reason: String)
    suspend fun trackFeedEvent(postId: String, eventType: String)
    suspend fun trackDetailedFeedEvent(
        postId: String,
        eventType: String,
        dwellMs: Long? = null,
        watchPct: Float? = null,
        sourceSurface: String? = null,
    ) {
        trackFeedEvent(postId, eventType)
    }
    suspend fun trackBehaviorEvent(event: BehaviorEventDto) = Unit
    suspend fun markPostNotInterestedLocal(postId: String) = Unit
    suspend fun updateAuthorFollowStatus(authorId: String, followStatus: String)
    suspend fun analyzePost(postId: String, mode: String = "explain"): Result<SocialPostAnalysisDto> =
        Result.failure(UnsupportedOperationException("تحلیل پست در دسترس نیست"))
    suspend fun summarizePostComments(postId: String): Result<SocialCommentsSummaryDto> =
        Result.failure(UnsupportedOperationException("خلاصه‌سازی نظرات در دسترس نیست"))
    suspend fun askAboutPost(
        postId: String,
        question: String,
        history: List<SocialAiChatTurnDto> = emptyList(),
    ): Result<SocialPostAskResponseDto> =
        Result.failure(UnsupportedOperationException("گفتگو درباره پست در دسترس نیست"))
    suspend fun getPostSprintRoom(postId: String): Result<PostSprintRoomDto?> =
        Result.success(null)
    suspend fun createPostSprintRoom(
        postId: String,
        topic: String,
        postExcerpt: String = "",
        durationMinutes: Int = 60,
    ): Result<PostSprintRoomDto> =
        Result.failure(UnsupportedOperationException("ایجاد اتاق اسپرینت در دسترس نیست"))
    suspend fun joinPostSprintRoom(roomId: String): Result<PostSprintRoomDto> =
        Result.failure(UnsupportedOperationException("پیوستن به اتاق اسپرینت در دسترس نیست"))
}
