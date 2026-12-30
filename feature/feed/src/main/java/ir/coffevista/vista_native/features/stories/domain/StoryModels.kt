package ir.coffevista.vista_native.features.stories.domain

import ir.coffevista.vista_native.core.designsystem.component.ResolvedVerificationBadgeType
import ir.coffevista.vista_native.core.designsystem.component.parseVerificationBadgeType
import ir.coffevista.vista_native.core.designsystem.component.resolveVerificationBadgeType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class StoryMediaType {
    @SerialName("image") Image,
    @SerialName("video") Video,
}

enum class StoryPrivacyType {
    @SerialName("everyone") Everyone,
    @SerialName("close_friends") CloseFriends,
    @SerialName("followers") Followers,
    @SerialName("custom") Custom,
}

enum class StoryDurationType {
    @SerialName("hours24") Hours24,
    @SerialName("hours48") Hours48,
}

enum class StoryVerificationType {
    @SerialName("none") None,
    @SerialName("blue") Blue,
    @SerialName("gold") Gold,
    @SerialName("black") Black,
}

@Serializable
data class StoryPollOption(
    val id: String,
    val text: String,
    @SerialName("votes_count") val votesCount: Int = 0,
    @SerialName("is_voted") val isVoted: Boolean = false,
)

@Serializable
data class StoryPoll(
    val id: String,
    val question: String,
    val options: List<StoryPollOption> = emptyList(),
    @SerialName("total_votes") val totalVotes: Int = 0,
    @SerialName("user_voted_option_id") val userVotedOptionId: String? = null,
)

@Serializable
data class StoryLink(
    val url: String,
    val title: String? = null,
)

@Serializable
data class StoryLocation(
    val name: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val address: String? = null,
)

@Serializable
data class StoryMention(
    @SerialName("user_id") val userId: String,
    val username: String,
)

@Serializable
data class StoryMusic(
    @SerialName("music_url") val musicUrl: String,
    val title: String,
    val artist: String,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("start_ms") val startMs: Int = 0,
    @SerialName("end_ms") val endMs: Int = 0,
)

@Serializable
data class StoryElement(
    val id: String,
    val type: String, // "text", "poll", "question", "mention", "location", "link", "drawing", "music"
    val content: String? = null,
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val color: String? = null,
    @SerialName("background_color") val backgroundColor: String? = null,
    val poll: StoryPoll? = null,
    val link: StoryLink? = null,
    val location: StoryLocation? = null,
    val mention: StoryMention? = null,
    val music: StoryMusic? = null,
    val schema: Int = 1,
    @SerialName("x_norm") val xNorm: Float? = null,
    @SerialName("y_norm") val yNorm: Float? = null,
    @SerialName("font_size") val fontSize: Float? = null,
    @SerialName("text_style") val textStyle: String? = null,
    @SerialName("text_bg") val textBackground: String? = null,
    @SerialName("text_align") val textAlign: String? = null,
    @SerialName("text_gradient") val textGradient: String? = null,
    val variant: Int = 0,
)

@Serializable
data class Story(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("media_url") val mediaUrl: String,
    @SerialName("media_type") val mediaType: StoryMediaType = StoryMediaType.Image,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    val caption: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String,
    @SerialName("privacy_type") val privacyType: StoryPrivacyType = StoryPrivacyType.Everyone,
    @SerialName("views_count") val viewsCount: Int = 0,
    @SerialName("reactions_count") val reactionsCount: Int = 0,
    @SerialName("is_viewed") val isViewed: Boolean = false,
    @SerialName("viewer_can_reply") val viewerCanReply: Boolean = true,
    @SerialName("poll") val poll: StoryPoll? = null,
    @SerialName("link") val link: StoryLink? = null,
    @SerialName("location") val location: StoryLocation? = null,
    @SerialName("mentions") val mentions: List<StoryMention> = emptyList(),
    @SerialName("music_url") val musicUrl: String? = null,
    @SerialName("music_title") val musicTitle: String? = null,
    @SerialName("interactive_elements") val interactiveElements: List<StoryElement> = emptyList(),
)

@Serializable
data class StoryUser(
    @SerialName("id") val rawId: String = "",
    @SerialName("user_id") val rawUserId: String = "",
    val username: String = "",
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("is_premium") val isPremium: Boolean = false,
    @SerialName("verification_type") val verificationTypeRaw: String? = null,
    @SerialName("role") val role: String? = null,
    @SerialName("account_type") val accountType: String? = null,
    val stories: List<Story> = emptyList(),
    @SerialName("last_story_at") val lastStoryAt: String? = null,
) {
    val id: String get() = rawId.ifBlank { rawUserId }
    val userId: String get() = rawUserId.ifBlank { rawId }

    val verificationType: StoryVerificationType
        get() = when (
            parseVerificationBadgeType(verificationTypeRaw).takeIf { it != ResolvedVerificationBadgeType.NONE }
                ?: resolveVerificationBadgeType(isVerified, verificationTypeRaw, role ?: accountType)
        ) {
            ResolvedVerificationBadgeType.BLUE_TICK -> StoryVerificationType.Blue
            ResolvedVerificationBadgeType.GOLD_TICK -> StoryVerificationType.Gold
            ResolvedVerificationBadgeType.BLACK_TICK -> StoryVerificationType.Black
            ResolvedVerificationBadgeType.NONE -> StoryVerificationType.None
        }

    constructor(
        id: String,
        username: String = "",
        avatarUrl: String? = null,
        isVerified: Boolean = false,
        isPremium: Boolean = false,
        verificationType: StoryVerificationType = StoryVerificationType.None,
        stories: List<Story> = emptyList(),
        lastStoryAt: String? = null,
    ) : this(
        rawId = id,
        rawUserId = id,
        username = username,
        fullName = null,
        avatarUrl = avatarUrl,
        isVerified = isVerified,
        isPremium = isPremium,
        verificationTypeRaw = when (verificationType) {
            StoryVerificationType.Blue -> "blue"
            StoryVerificationType.Gold -> "gold"
            StoryVerificationType.Black -> "black"
            StoryVerificationType.None -> "none"
        },
        stories = stories,
        lastStoryAt = lastStoryAt,
    )

    val allViewed: Boolean get() = stories.isNotEmpty() && stories.all { it.isViewed }
    val hasUnseenStories: Boolean get() = stories.any { !it.isViewed }
    val unseenCount: Int get() = stories.count { !it.isViewed }
}

@Serializable
data class StoryViewProfileDto(
    val username: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("verification_type") val verificationType: String? = null,
    val role: String? = null,
)

@Serializable
data class StoryViewDto(
    @SerialName("viewer_id") val viewerId: String = "",
    @SerialName("user_id") val legacyUserId: String = "",
    val profiles: StoryViewProfileDto? = null,
    val username: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("verification_type") val verificationType: String? = null,
    @SerialName("role") val role: String? = null,
    @SerialName("viewed_at") val viewedAt: String = "",
    @SerialName("reaction") val reaction: String? = null,
) {
    fun toDomain(): StoryView {
        val resolvedUserId = viewerId.ifBlank { legacyUserId }
        val resolvedUsername = profiles?.username?.ifBlank { null } ?: username
        val resolvedFullName = profiles?.fullName?.ifBlank { null } ?: fullName.ifBlank { resolvedUsername }
        val resolvedAvatarUrl = profiles?.avatarUrl ?: avatarUrl
        val resolvedIsVerified = profiles?.isVerified ?: isVerified
        val resolvedVerificationType = profiles?.verificationType ?: verificationType
        val resolvedRole = profiles?.role ?: role
        return StoryView(
            userId = resolvedUserId,
            username = resolvedUsername,
            fullName = resolvedFullName,
            avatarUrl = resolvedAvatarUrl,
            isVerified = resolvedIsVerified,
            verificationType = resolvedVerificationType,
            role = resolvedRole,
            viewedAt = viewedAt,
            reaction = reaction,
        )
    }
}

@Serializable
data class StoryView(
    @SerialName("user_id") val userId: String = "",
    val username: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("verification_type") val verificationType: String? = null,
    @SerialName("role") val role: String? = null,
    @SerialName("viewed_at") val viewedAt: String = "",
    @SerialName("reaction") val reaction: String? = null,
)

@Serializable
data class ActiveStoriesResponseDto(
    val users: List<StoryUser> = emptyList(),
)

@Serializable
data class UserStoriesResponseDto(
    val stories: List<Story> = emptyList(),
)

@Serializable
data class FollowingStoryUsersResponseDto(
    @SerialName("profiles") val profiles: List<StoryUser> = emptyList(),
    @SerialName("users") val usersLegacy: List<StoryUser> = emptyList(),
) {
    val allUsers: List<StoryUser> get() = profiles.ifEmpty { usersLegacy }
}

@Serializable
data class CloseFriendsUpdateRequestDto(
    @SerialName("friend_ids") val friendIds: List<String>,
)

@Serializable
data class CreateStoryRequestDto(
    @SerialName("media_url") val mediaUrl: String,
    @SerialName("media_type") val mediaType: String,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    val caption: String? = null,
    @SerialName("duration_type") val durationType: String = "hours24",
    @SerialName("privacy_type") val privacyType: String = "everyone",
    @SerialName("allowed_user_ids") val allowedUserIds: List<String> = emptyList(),
    @SerialName("excluded_user_ids") val excludedUserIds: List<String> = emptyList(),
    @SerialName("interactive_elements") val interactiveElements: List<StoryElement> = emptyList(),
    @SerialName("location") val location: StoryLocation? = null,
    @SerialName("music_url") val musicUrl: String? = null,
    @SerialName("music_title") val musicTitle: String? = null,
)

@Serializable
data class StoryViewsResponseDto(
    val views: List<StoryViewDto> = emptyList(),
    val total: Int = 0,
) {
    fun toDomainViews(): List<StoryView> = views.map { it.toDomain() }
}

@Serializable
data class StoryReactRequestDto(
    val reaction: String = "heart",
)

@Serializable
data class StoryReplyRequestDto(
    val message: String,
    val metadata: Map<String, Boolean> = emptyMap(),
)

@Serializable
data class StoryVoteRequestDto(
    @SerialName("option_index") val optionIndex: Int = 0,
    @SerialName("option_id") val legacyOptionId: String? = null,
)

@Serializable
data class StoryReportRequestDto(
    val reason: String,
    val details: String = "",
)

@Serializable
data class StoryReplyAccessDto(
    @SerialName("can_reply") val canReply: Boolean = true,
    val reason: String? = null,
)

@Serializable
data class StoryQuestionAnswerRequestDto(
    val answer: String,
)

@Serializable
data class StoryQuestionAnswerDto(
    val id: String = "",
    @SerialName("story_id") val storyId: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("answerer_id") val answererId: String = "",
    @SerialName("answerer_username") val answererUsername: String? = null,
    @SerialName("answerer_avatar_url") val answererAvatarUrl: String? = null,
    @SerialName("answerer_is_verified") val answererIsVerified: Boolean = false,
    val answer: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val profile: StoryViewProfileDto? = null,
) {
    val resolvedUserId: String get() = userId.ifBlank { answererId }
    val resolvedUsername: String? get() = profile?.username?.ifBlank { null } ?: answererUsername?.ifBlank { null }
    val resolvedAvatarUrl: String? get() = profile?.avatarUrl?.ifBlank { null } ?: answererAvatarUrl?.ifBlank { null }
}

@Serializable
data class StoryQuestionAnswersResponseDto(
    val answers: List<StoryQuestionAnswerDto> = emptyList(),
)

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class StorySettingsDto(
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.ALWAYS)
    @SerialName("reply_permission") val replyPermission: String = "everyone",
)

@Serializable
data class HighlightDto(
    val id: String,
    @SerialName("user_id") val userId: String = "",
    val title: String,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("story_ids") val storyIds: List<String> = emptyList(),
    val stories: List<Story> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class CreateHighlightRequestDto(
    val title: String,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("story_ids") val storyIds: List<String>,
)

@Serializable
data class UpdateHighlightRequestDto(
    val title: String? = null,
    @SerialName("cover_url") val coverUrl: String? = null,
    @SerialName("story_ids") val storyIds: List<String>? = null,
)

@Serializable
data class UserHighlightsResponseDto(
    val highlights: List<HighlightDto> = emptyList(),
)

@Serializable
data class HighlightCountResponseDto(
    val count: Int = 0,
)

@Serializable
data class StoryWeatherContextDto(
    val city: String = "",
    val country: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @SerialName("temp_c") val tempC: Int = 24,
    @SerialName("feels_like_c") val feelsLikeC: Int = 24,
    @SerialName("weather_code") val weatherCode: Int = 0,
    @SerialName("is_day") val isDay: Boolean = true,
    @SerialName("condition_text") val conditionText: String = "آفتابی",
    @SerialName("condition_icon") val conditionIcon: String = "☀️",
)

@Serializable
data class StoryPlaceDto(
    val name: String = "",
    val subtitle: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val category: String? = null,
)

@Serializable
data class StoryPlacesResponseDto(
    val places: List<StoryPlaceDto> = emptyList(),
)

