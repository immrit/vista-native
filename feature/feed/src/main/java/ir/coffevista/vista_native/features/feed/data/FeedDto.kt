package ir.coffevista.vista_native.features.feed.data

import ir.coffevista.vista_native.core.database.feed.FeedPostEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FeedResponseDto(
    @SerialName("posts")
    val posts: List<FeedPostDto>,
    @SerialName("has_more")
    val hasMore: Boolean,
    @SerialName("next_cursor")
    val nextCursor: String? = null,
)

@Serializable
data class HashtagSuggestionsResponseDto(
    @SerialName("hashtags") val hashtags: List<HashtagSuggestionDto> = emptyList(),
)

@Serializable
data class HashtagSuggestionDto(
    @SerialName("tag") val tag: String = "",
    @SerialName("usage_count") val usageCount: Long = 0,
)

@Serializable
data class FeedPostDto(
    @SerialName("id")
    val id: String,
    @SerialName("user_id")
    val userId: String,
    @SerialName("content")
    val content: String? = null,
    @SerialName("image_url")
    val imageUrl: String? = null,
    @SerialName("image_urls")
    val imageUrls: List<String> = emptyList(),
    @SerialName("video_url")
    val videoUrl: String? = null,
    @SerialName("music_url")
    val musicUrl: String? = null,
    @SerialName("music_start_ms")
    val musicStartMs: Int? = null,
    @SerialName("music_end_ms")
    val musicEndMs: Int? = null,
    @SerialName("aspect_ratio")
    val aspectRatio: String? = null,
    @SerialName("music_title")
    val musicTitle: String? = null,
    @SerialName("tags")
    val tags: List<String> = emptyList(),
    @SerialName("like_count")
    val likeCount: Long = 0,
    @SerialName("comment_count")
    val commentCount: Long = 0,
    @SerialName("is_liked")
    val isLiked: Boolean = false,
    @SerialName("is_saved")
    val isSaved: Boolean = false,
    @SerialName("feed_source")
    val feedSource: String? = null,
    @SerialName("feed_score")
    val feedScore: Double? = null,
    @SerialName("author_follow_status")
    val authorFollowStatus: String? = null,
    @SerialName("moderator_id")
    val moderatorId: String? = null,
    @SerialName("moderator_username")
    val moderatorUsername: String? = null,
    @SerialName("moderated_at")
    val moderatedAt: String? = null,
    @SerialName("moderation_reason")
    val moderationReason: String? = null,
    @SerialName("edited_by_vista")
    val editedByVista: Boolean = false,
    @SerialName("comments_disabled")
    val commentsDisabled: Boolean = false,
    @SerialName("hide_like_count")
    val hideLikeCount: Boolean = false,
    @SerialName("hide_comment_count")
    val hideCommentCount: Boolean = false,
    @SerialName("location")
    val location: String? = null,
    @SerialName("author")
    val author: AuthorInfoDto,
    @SerialName("created_at")
    val createdAt: String,
    @SerialName("updated_at")
    val updatedAt: String,
)

@Serializable
data class AuthorInfoDto(
    @SerialName("user_id")
    val userId: String,
    @SerialName("username")
    val username: String? = null,
    @SerialName("full_name")
    val fullName: String,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("is_verified")
    val isVerified: Boolean = false,
    @SerialName("verification_type")
    val verificationType: String? = null,
)

private const val MEDIA_CDN_BASE = "https://s3.coffevista.ir"

internal fun String?.resolvedCdnUrl(): String? {
    val value = this?.trim()?.takeIf(String::isNotEmpty) ?: return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (value.startsWith("//")) return "https:$value"
    if (value.startsWith("asset://") || value.startsWith("lib/") || value.startsWith("assets/")) return value
    return "$MEDIA_CDN_BASE/${value.removePrefix("/")}"
}

internal fun FeedPostDto.asEntity(
    accountId: String,
    sortOrder: Long,
) = FeedPostEntity(
    accountId = accountId,
    id = id,
    userId = userId,
    content = content,
    imageUrl = imageUrl.resolvedCdnUrl(),
    imageUrls = imageUrls.mapNotNull { it.resolvedCdnUrl() },
    videoUrl = videoUrl.resolvedCdnUrl(),
    musicUrl = run {
        val url = musicUrl.resolvedCdnUrl() ?: return@run null
        val start = musicStartMs ?: 0
        val end = musicEndMs ?: 0
        if ((start > 0 || end > start) && !url.contains("#t=")) {
            "$url#t=$start,$end"
        } else {
            url
        }
    },
    aspectRatio = aspectRatio,
    musicTitle = musicTitle,
    tags = tags,
    likeCount = likeCount,
    commentCount = commentCount,
    isLiked = isLiked,
    isSaved = isSaved,
    hideLikeCount = hideLikeCount,
    hideCommentCount = hideCommentCount,
    authorId = author.userId,
    authorUsername = author.username,
    authorFullName = author.fullName,
    authorAvatarUrl = author.avatarUrl.resolvedCdnUrl(),
    authorIsVerified = author.isVerified,
    authorVerificationType = author.verificationType,
    authorFollowStatus = authorFollowStatus,
    feedSource = feedSource,
    editedByVista = editedByVista,
    moderationReason = moderationReason,
    commentsDisabled = commentsDisabled,
    location = location?.trim()?.takeIf { it.isNotBlank() },
    createdAt = createdAt,
    updatedAt = updatedAt,
    sortOrder = sortOrder,
)

@Serializable
data class LikeRequestDto(
    @SerialName("owner_id")
    val ownerId: String,
)

@Serializable
data class LikeResponseDto(
    @SerialName("is_liked")
    val isLiked: Boolean,
    @SerialName("like_count")
    val likeCount: Long,
)

@Serializable
data class SaveResponseDto(
    @SerialName("is_saved")
    val isSaved: Boolean,
)

@Serializable
data class UpdatePostRequestDto(
    @SerialName("content") val content: String? = null,
    @SerialName("hide_like_count") val hideLikeCount: Boolean? = null,
    @SerialName("hide_comment_count") val hideCommentCount: Boolean? = null,
    @SerialName("moderation_reason") val moderationReason: String? = null,
    @SerialName("clear_content") val clearContent: Boolean? = null,
    @SerialName("clear_image") val clearImage: Boolean? = null,
    @SerialName("clear_video") val clearVideo: Boolean? = null,
    @SerialName("clear_music") val clearMusic: Boolean? = null,
    @SerialName("notify_user") val notifyUser: Boolean? = null,
)

@Serializable
data class ReportPostRequestDto(
    @SerialName("post_id") val postId: String,
    @SerialName("reported_user_id") val reportedUserId: String,
    @SerialName("reason") val reason: String,
    @SerialName("additional_details") val additionalDetails: String? = null,
)

@Serializable
data class FeedEventRequestDto(
    @SerialName("post_id") val postId: String,
    @SerialName("event_type") val eventType: String,
    @SerialName("dwell_ms") val dwellMs: Long? = null,
    @SerialName("watch_pct") val watchPct: Float? = null,
    @SerialName("source_surface") val sourceSurface: String? = null,
)

@Serializable
data class BehaviorEventDto(
    @SerialName("event_type") val eventType: String,
    @SerialName("target_type") val targetType: String? = null,
    @SerialName("target_id") val targetId: String? = null,
    @SerialName("query_text") val queryText: String? = null,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("dwell_ms") val dwellMs: Long? = null,
    @SerialName("watch_pct") val watchPct: Float? = null,
    @SerialName("source_surface") val sourceSurface: String? = null,
)

@Serializable
data class BehaviorEventsBatchRequestDto(
    @SerialName("events") val events: List<BehaviorEventDto>,
)

@Serializable
data class PostPresignRequestDto(
    @SerialName("object_key") val objectKey: String,
    @SerialName("content_type") val contentType: String,
    @SerialName("file_size") val fileSize: Long,
)

@Serializable
data class PostPresignResponseDto(
    val url: String,
    val method: String = "PUT",
    val headers: Map<String, String> = emptyMap(),
    @SerialName("object_key") val objectKey: String,
    @SerialName("object_url") val objectUrl: String,
)

@Serializable
data class CreatePostRequestDto(
    @SerialName("content") val content: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("image_urls") val imageUrls: List<String> = emptyList(),
    @SerialName("video_url") val videoUrl: String? = null,
    @SerialName("music_url") val musicUrl: String? = null,
    @SerialName("music_title") val musicTitle: String? = null,
    @SerialName("music_start_ms") val musicStartMs: Int? = null,
    @SerialName("music_end_ms") val musicEndMs: Int? = null,
    @SerialName("aspect_ratio") val aspectRatio: String? = null,
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("location") val location: String? = null,
    @SerialName("hide_like_count") val hideLikeCount: Boolean = false,
    @SerialName("hide_comment_count") val hideCommentCount: Boolean = false,
    @SerialName("comments_disabled") val commentsDisabled: Boolean = false,
    @SerialName("video_duration_ms") val videoDurationMs: Int? = null,
)

@Serializable
data class CreatePostResponseDto(
    @SerialName("post") val post: FeedPostDto? = null,
    @SerialName("success") val success: Boolean = true,
    @SerialName("message") val message: String? = null,
    @SerialName("id") val id: String? = null,
)
@Serializable
data class SubmitAppealRequestDto(
    @SerialName("post_id") val postId: String,
    val reason: String,
)

@Serializable
data class DeleteUploadRequestDto(
    @SerialName("object_key") val objectKey: String,
)

@Serializable
data class DeleteUploadResponseDto(
    @SerialName("success") val success: Boolean = true,
)

@Serializable
data class FollowActionRequestDto(
    @SerialName("target_user_id") val targetUserId: String,
)

@Serializable
data class FollowActionResponseDto(
    @SerialName("status") val status: String? = null,
)

@Serializable
data class SocialPostAnalyzeRequestDto(
    val mode: String = "explain",
)

@Serializable
data class SocialPostAnalysisDto(
    @SerialName("post_id") val postId: String = "",
    val mode: String = "explain",
    val headline: String = "",
    val verdict: String = "explained",
    val summary: String = "",
    @SerialName("key_points") val keyPoints: List<String> = emptyList(),
    @SerialName("context_note") val contextNote: String = "",
    @SerialName("suggested_questions") val suggestedQuestions: List<String> = emptyList(),
    val cached: Boolean = false,
    @SerialName("provider_used") val providerUsed: String? = null,
)

@Serializable
data class SocialCommentsSummaryDto(
    @SerialName("post_id") val postId: String = "",
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("overall_mood") val overallMood: String = "",
    val summary: String = "",
    val viewpoints: List<String> = emptyList(),
    val cached: Boolean = false,
    @SerialName("provider_used") val providerUsed: String? = null,
)

@Serializable
data class SocialAiChatTurnDto(
    val role: String,
    val content: String,
)

@Serializable
data class SocialPostAskRequestDto(
    val question: String,
    val history: List<SocialAiChatTurnDto> = emptyList(),
)

@Serializable
data class SocialPostAskResponseDto(
    @SerialName("post_id") val postId: String = "",
    val answer: String = "",
    @SerialName("suggested_questions") val suggestedQuestions: List<String> = emptyList(),
    @SerialName("used_web") val usedWeb: Boolean = false,
    @SerialName("provider_used") val providerUsed: String? = null,
)

@Serializable
data class FeedTopicDto(
    @SerialName("key") val key: String,
    @SerialName("title") val title: String = "",
    @SerialName("icon") val icon: String = "",
    @SerialName("kind") val kind: String = "topic",
    @SerialName("media_type") val mediaType: String = "",
    @SerialName("tags") val tags: List<String> = emptyList(),
    @SerialName("enabled") val enabled: Boolean = true,
    @SerialName("pinned_by_default") val pinnedByDefault: Boolean = true,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("accent_hex") val accentHex: String = "",
    @SerialName("badge_text") val badgeText: String = "",
    @SerialName("is_challenge") val isChallenge: Boolean = false,
    @SerialName("starts_at") val startsAt: String = "",
    @SerialName("ends_at") val endsAt: String = "",
    @SerialName("ai_description") val aiDescription: String = "",
    @SerialName("ai_boost") val aiBoost: Double = 1.0,
    @SerialName("auto_sort_locked") val autoSortLocked: Boolean = false,
    @SerialName("ai_score") val aiScore: Double = 0.0,
    @SerialName("ai_reason") val aiReason: String = "",
)

@Serializable
data class FeedTopicsResponseDto(
    @SerialName("topics") val topics: List<FeedTopicDto> = emptyList(),
    @SerialName("auto_sorted") val autoSorted: Boolean = false,
)

@Serializable
data class PostSprintSummaryDto(
    val topic: String = "",
    val overview: String = "",
    @SerialName("consensus_points") val consensusPoints: List<String> = emptyList(),
    @SerialName("key_quotes") val keyQuotes: List<String> = emptyList(),
    @SerialName("action_items") val actionItems: List<String> = emptyList(),
    @SerialName("message_count") val messageCount: Int = 0,
    @SerialName("participant_count") val participantCount: Int = 1,
    @SerialName("used_ai") val usedAi: Boolean = false,
)

@Serializable
data class PostSprintRoomDto(
    val id: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("conversation_id") val conversationId: String = "",
    @SerialName("creator_id") val creatorId: String = "",
    val scope: String = "post",
    val topic: String = "",
    @SerialName("post_excerpt") val postExcerpt: String = "",
    val status: String = "active",
    @SerialName("duration_minutes") val durationMinutes: Int = 60,
    @SerialName("participant_count") val participantCount: Int = 1,
    @SerialName("remaining_seconds") val remainingSeconds: Long = 0,
    val summary: PostSprintSummaryDto? = null,
)

@Serializable
data class CreatePostSprintRoomRequestDto(
    @SerialName("post_id") val postId: String,
    val topic: String,
    @SerialName("post_excerpt") val postExcerpt: String = "",
    @SerialName("duration_minutes") val durationMinutes: Int = 60,
)
