package ir.coffevista.vista_native.features.profile.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.offset
import ir.coffevista.vista_native.features.profile.data.ProfileNoteDto
import ir.coffevista.vista_native.features.profile.ui.components.SoundCloudMusicBubble
import ir.coffevista.vista_native.core.designsystem.component.isBackgroundMusicPost
import ir.coffevista.vista_native.core.designsystem.audio.VistaAudioPlayer
import ir.coffevista.vista_native.core.designsystem.component.LocalMusicPlaylist
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateIllustration
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.component.inferVistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.component.vistaPostMusicTrack
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import ir.coffevista.vista_native.core.designsystem.component.resolveMusicRange
import ir.coffevista.vista_native.core.designsystem.component.PostHeaderTimeOrMusicBadge
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.pager.HorizontalPager
import ir.coffevista.vista_native.core.designsystem.component.VistaActionItem
import ir.coffevista.vista_native.core.designsystem.component.VistaActionMenuSheet
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import android.widget.Toast
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import ir.coffevista.vista_native.core.model.note.ProfileNotePrompts
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import ir.coffevista.vista_native.features.profile.data.ProfileHighlightDto
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import ir.coffevista.vista_native.core.designsystem.component.VistaEmojiText
import ir.coffevista.vista_native.core.designsystem.component.VistaFloatingActionButton
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTokens
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlass
import ir.coffevista.vista_native.core.designsystem.motion.VistaRollingCount
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.coffevista.vista_native.features.profile.R
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

internal data class ProfileHeaderModel(
    val fullName: String,
    val username: String?,
    val bio: String?,
    val avatarUrl: String?,
    val isVerified: Boolean,
    val verificationType: String? = null,
    val role: String? = null,
    val isPremium: Boolean,
    val isPrivate: Boolean,
    val postCount: Long,
    val followerCount: Long,
    val followingCount: Long,
    val joinOrder: Long,
    val createdAt: String? = null,
    val isOwnProfile: Boolean = false,
)

@Composable
internal fun ProfileParityList(
    header: ProfileHeaderModel,
    postsState: ProfilePostsPresentationState,
    actionContent: @Composable () -> Unit,
    privatePosts: Boolean,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onPostClick: (String) -> Unit,
    onReelClick: (String) -> Unit = onPostClick,
    onLikeClick: (String, Boolean, Long) -> Unit,
    onSaveClick: (String, Boolean) -> Unit,
    onCommentClick: (String) -> Unit = onPostClick,
    onShareClick: (ProfilePostUiModel) -> Unit = {},
    onEditPost: (ProfilePostUiModel) -> Unit = {},
    onDeletePost: (String) -> Unit = {},
    onReportPost: (ProfilePostUiModel) -> Unit = {},
    onVisibilityChange: (ProfilePostUiModel, Boolean?, Boolean?) -> Unit = { _, _, _ -> },
    onAiAnalyzePost: ((ProfilePostUiModel) -> Unit)? = null,
    onPremiumPrompt: (String) -> Unit = {},
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit = {},
    activeNote: ProfileNoteDto? = null,
    hasActiveStory: Boolean = false,
    hasUnseenStory: Boolean = false,
    isCloseFriendsStory: Boolean = false,
    onAvatarClick: (() -> Unit)? = null,
    onAvatarStoryClick: (() -> Unit)? = null,
    onAvatarAddClick: (() -> Unit)? = null,
    onNoteClick: (() -> Unit)? = null,
    onMemberBadgeClick: (() -> Unit)? = null,
    onFollowersClick: (() -> Unit)? = null,
    onFollowingClick: (() -> Unit)? = null,
    highlightsContent: (@Composable () -> Unit)? = null,
    topContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(
        listState,
        postsState.posts.size,
        postsState.hasMore,
        postsState.isAppending,
    ) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            postsState.posts.isNotEmpty() &&
                postsState.hasMore &&
                !postsState.isAppending &&
                last >= info.totalItemsCount - 4
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { onLoadMore() }
    }

    val context = LocalContext.current
    var backgroundMusicPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    fun ensureBackgroundMusicPlayer(): ExoPlayer {
        return backgroundMusicPlayer ?: ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }.also { backgroundMusicPlayer = it }
    }
    DisposableEffect(Unit) {
        onDispose {
            backgroundMusicPlayer?.run {
                stop()
                release()
            }
            backgroundMusicPlayer = null
        }
    }

    var activeMusicPostId by remember { mutableStateOf<String?>(null) }
    val globalAudioState by VistaAudioPlayer.state.collectAsState()

    LaunchedEffect(listState, postsState.posts, selectedTab, globalAudioState.isPlaying) {
        if (selectedTab != 0 || globalAudioState.isPlaying) {
            activeMusicPostId = null
            backgroundMusicPlayer?.takeIf { it.isPlaying }?.pause()
            return@LaunchedEffect
        }
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val visibleItems = layoutInfo.visibleItemsInfo
            visibleItems
                .filter { it.key is String && it.key != "profile-header" && it.key != "posts-empty" }
                .minByOrNull { item ->
                    val itemCenter = item.offset + item.size / 2
                    kotlin.math.abs(itemCenter - viewportCenter)
                }?.key as? String
        }
            .distinctUntilChanged()
            .collect { centerPostId ->
                val post = postsState.posts.firstOrNull { it.id == centerPostId }
                val musicUrl = post?.musicUrl?.trim()
                if (!musicUrl.isNullOrBlank() && isBackgroundMusicPost(musicUrl)) {
                    if (activeMusicPostId != centerPostId) {
                        activeMusicPostId = centerPostId
                        val range = resolveMusicRange(musicUrl)
                        val startMs = range.first
                        val endMs = range.second
                        val cleanUri = musicUrl.substringBefore('#')
                        val mediaItem = MediaItem.Builder()
                            .setUri(cleanUri)
                            .apply {
                                if (startMs > 0 || endMs != null) {
                                    setClippingConfiguration(
                                        MediaItem.ClippingConfiguration.Builder()
                                            .setStartPositionMs(startMs)
                                            .apply {
                                                if (endMs != null && endMs > startMs) {
                                                    setEndPositionMs(endMs)
                                                }
                                            }
                                            .build()
                                    )
                                }
                            }
                            .build()
                        ensureBackgroundMusicPlayer().apply {
                            setMediaItem(mediaItem)
                            prepare()
                            playWhenReady = true
                        }
                    }
                } else {
                    if (activeMusicPostId != null) {
                        activeMusicPostId = null
                        backgroundMusicPlayer?.pause()
                    }
                }
            }
    }

    val profilePlaylistTitle = remember(header.username, header.fullName) {
        header.username?.takeIf { it.isNotBlank() }?.let { "موسیقی @$it" }
            ?: header.fullName.takeIf { it.isNotBlank() }?.let { "موسیقی $it" }
            ?: "موسیقی پروفایل"
    }
    val profileMusicQueue = remember(postsState.posts, profilePlaylistTitle, header.avatarUrl) {
        postsState.posts.mapNotNull { p ->
            val url = p.musicUrl?.trim().orEmpty()
            if (url.isEmpty() || isBackgroundMusicPost(url)) null
            else vistaPostMusicTrack(
                postId = p.id,
                musicUrl = url,
                title = p.musicTitle,
                artist = p.authorUsername?.takeIf { it.isNotBlank() } ?: p.authorFullName,
                artworkUrl = p.imageUrl ?: header.avatarUrl,
                playlistTitle = profilePlaylistTitle,
            )
        }
    }
    CompositionLocalProvider(LocalMusicPlaylist provides profileMusicQueue) {
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag(ProfileParityTestTags.List),
        contentPadding = PaddingValues(top = topContentPadding, bottom = 110.dp),
    ) {
        item(key = "profile-header") {
            ProfileHeader(
                header = header,
                activeNote = activeNote,
                hasActiveStory = hasActiveStory,
                hasUnseenStory = hasUnseenStory,
                isCloseFriendsStory = isCloseFriendsStory,
                onAvatarClick = onAvatarClick,
                onAvatarStoryClick = onAvatarStoryClick,
                onAvatarAddClick = onAvatarAddClick,
                onNoteClick = onNoteClick,
                onMemberBadgeClick = onMemberBadgeClick,
                onFollowersClick = onFollowersClick,
                onFollowingClick = onFollowingClick,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
                actionContent()
            }
            if (highlightsContent != null) {
                highlightsContent()
            }
            ProfileTabStrip(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
            )
        }

        if (privatePosts) {
            item(key = "private-posts") {
                ProfileLockedState()
            }
        } else if (postsState.isInitialLoading) {
            profilePostsSkeleton()
        } else if (postsState.posts.isEmpty() && postsState.error != null) {
            item(key = "posts-error") {
                ProfilePostsError(
                    message = postsState.error,
                    onRetry = onRefresh,
                )
            }
        } else {
            when (selectedTab) {
                0 -> {
                    // Posts Tab
                    if (postsState.posts.isEmpty()) {
                        item(key = "posts-empty") {
                            ProfileEmptyView(
                                iconRes = DesignSystemR.drawable.vista_post_send,
                                title = "هنوز پستی نیست",
                                subtitle = "اولین پست خود را به اشتراک بگذارید",
                                tag = ProfileParityTestTags.Empty,
                            )
                        }
                    } else {
                        items(
                            count = postsState.posts.size,
                            key = { postsState.posts[it].id },
                        ) { index ->
                            val post = postsState.posts[index]
                            val isOwn = post.userId == postsState.viewerUserId || header.isOwnProfile
                            val isBlue = postsState.viewerIsBlueTick
                            val hasPrem = postsState.viewerHasPremiumEdit
                            ProfilePostCard(
                                post = post,
                                isOwnPost = isOwn,
                                isBlueTick = isBlue,
                                hasPremiumEdit = hasPrem,
                                onClick = { onPostClick(post.id) },
                                onLikeClick = { onLikeClick(post.id, post.isLiked, post.likeCount) },
                                onSaveClick = { onSaveClick(post.id, post.isSaved) },
                                onCommentClick = { onCommentClick(post.id) },
                                onShareClick = { onShareClick(post) },
                                onEditPost = { onEditPost(post) },
                                onDeletePost = { onDeletePost(post.id) },
                                onReportPost = { onReportPost(post) },
                                onVisibilityChange = { hideLike, hideComment -> onVisibilityChange(post, hideLike, hideComment) },
                                onAiAnalyzeClick = onAiAnalyzePost?.let { cb -> { cb(post) } },
                                onPremiumPrompt = onPremiumPrompt,
                                onHashtagClick = onHashtagClick,
                                onMentionClick = onMentionClick,
                                onLocationClick = onLocationClick,
                            )
                            HorizontalDivider(
                                thickness = .5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
                1 -> {
                    // Reels Tab (3-Column Grid)
                    val reels = postsState.posts.filter { it.videoUrl != null }
                    if (reels.isEmpty()) {
                        item(key = "reels-empty") {
                            ProfileEmptyView(
                                iconVector = ImageVector.vectorResource(R.drawable.ic_profile_play),
                                title = "هنوز کلیپی نیست",
                                subtitle = "اولین کلیپ و ویدیوی خود را به اشتراک بگذارید",
                                tag = "profile-reels-empty",
                            )
                        }
                    } else {
                        item(key = "reels-grid") {
                            ProfileReelsInlineGrid(
                                reels = reels,
                                onReelClick = onReelClick,
                            )
                        }
                    }
                }
                2 -> {
                    // Music Tab
                    val musicPosts = postsState.posts.filter { !it.musicUrl.isNullOrBlank() || !it.musicTitle.isNullOrBlank() }
                    if (musicPosts.isEmpty()) {
                        item(key = "music-empty") {
                            ProfileEmptyView(
                                iconVector = ImageVector.vectorResource(R.drawable.ic_profile_music),
                                title = "هنوز موزیکی نیست",
                                subtitle = "برای پست‌ها و ویدیوهایتان موزیک اضافه کنید",
                                tag = "profile-music-empty",
                            )
                        }
                    } else {
                        items(
                            count = musicPosts.size,
                            key = { "music-${musicPosts[it].id}" },
                        ) { index ->
                            val post = musicPosts[index]
                            ProfileMusicListItem(
                                title = post.musicTitle ?: "موزیک پست",
                                subtitle = post.authorUsername ?: post.authorFullName,
                                musicUrl = post.musicUrl,
                                postId = post.id,
                                artworkUrl = post.imageUrl ?: header.avatarUrl,
                                playlistTitle = profilePlaylistTitle,
                                onClick = { onPostClick(post.id) },
                            )
                            HorizontalDivider(
                                thickness = .5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }

        if (postsState.isAppending) {
            item(key = "posts-appending") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
        }
        postsState.appendError?.let { message ->
            item(key = "posts-append-error") {
                Text(
                    text = message,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                )
            }
        }
    }
    }
}

@Composable
internal fun ProfileGlassCircleButton(
    glassState: VistaGlassState,
    isDark: Boolean,
    pillTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val glassAlpha = if (isDark) 0.56f else 0.68f
    Box(
        modifier = modifier
            .size(40.dp)
            .vistaGlass(
                state = glassState,
                shape = CircleShape,
                tint = pillTint,
                isDark = isDark,
                blurRadius = VistaGlassTokens.PillBlur,
                tintAlphaOverride = glassAlpha,
                rimWidth = 0.65.dp,
                shadowElevation = 2.dp,
            )
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
internal fun ProfileHeader(
    header: ProfileHeaderModel,
    activeNote: ProfileNoteDto? = null,
    hasActiveStory: Boolean = false,
    hasUnseenStory: Boolean = false,
    isCloseFriendsStory: Boolean = false,
    onAvatarClick: (() -> Unit)? = null,
    onAvatarStoryClick: (() -> Unit)? = null,
    onAvatarAddClick: (() -> Unit)? = null,
    onNoteClick: (() -> Unit)? = null,
    onMemberBadgeClick: (() -> Unit)? = null,
    onFollowersClick: (() -> Unit)? = null,
    onFollowingClick: (() -> Unit)? = null,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 10.dp),
    ) {
        // Editorial Threads/X RTL Hero: Name + Handle + Member Pill on Start (right), Avatar + Note on End (left)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 14.dp, top = 4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VistaEmojiText(
                        text = header.fullName.ifBlank { header.username ?: "" },
                        modifier = Modifier.weight(1f, fill = false),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            fontSize = 20.sp,
                            lineHeight = 25.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground,
                        ),
                    )
                    if (header.isVerified) {
                        VerificationBadgeIcon(
                            isVerified = true,
                            verificationType = header.verificationType,
                            role = header.role,
                            size = 18.dp,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    if (header.isPremium) {
                        Box(
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (isDark) Color(0x1FFBBF24) else Color(0x18D97706),
                                )
                                .border(
                                    0.75.dp,
                                    if (isDark) Color(0x52FBBF24) else Color(0x4AD97706),
                                    RoundedCornerShape(6.dp),
                                )
                                .padding(horizontal = 5.dp, vertical = 1.5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "V+",
                                color = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(textDirection = TextDirection.Ltr),
                            )
                        }
                    }
                    if (header.isPrivate) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "حساب خصوصی",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(start = 5.dp)
                                .size(14.dp),
                        )
                    }
                }

                // @username + compact Member Order Pill
                val handle = header.username?.takeIf { it.isNotBlank() }
                if (handle != null || header.joinOrder > 0) {
                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (handle != null) {
                            Text(
                                text = "\u200E@$handle",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = if (onMemberBadgeClick != null) {
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onMemberBadgeClick)
                                } else {
                                    Modifier
                                },
                            )
                        }
                        if (header.joinOrder > 0) {
                            if (handle != null) {
                                Spacer(Modifier.width(8.dp))
                            }
                            MemberOrderBadge(
                                joinOrder = header.joinOrder,
                                onClick = onMemberBadgeClick,
                            )
                        }
                    }
                }
            }

            ProfileAvatar(
                header = header,
                activeNote = activeNote,
                hasActiveStory = hasActiveStory,
                hasUnseenStory = hasUnseenStory,
                isCloseFriendsStory = isCloseFriendsStory,
                onAvatarClick = onAvatarClick,
                onAvatarStoryClick = onAvatarStoryClick,
                onAvatarAddClick = onAvatarAddClick,
                onNoteClick = onNoteClick,
            )
        }

        // Bio
        header.bio?.takeIf(String::isNotBlank)?.let { bioText ->
            VistaEmojiText(
                text = bioText,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    fontSize = 14.5.sp,
                    lineHeight = 21.sp,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.92f),
                ),
            )
        }

        // Inline Editorial Stats Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileStat(header.followerCount, "دنبال‌کننده", onClick = onFollowersClick)
            ProfileStat(header.followingCount, "دنبال‌شونده", onClick = onFollowingClick)
            ProfileStat(header.postCount, "پست")
        }
    }
}

@Composable
internal fun MemberOrderBadge(
    joinOrder: Long,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val (accentColor, tierDescription) = when {
        joinOrder <= 100 -> (if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)) to "عضو بنیان‌گذار ویستا"
        joinOrder <= 1000 -> (if (isDark) Color(0xFF56CCF2) else Color(0xFF0088CC)) to "از اولین هزار نفر"
        joinOrder <= 10000 -> (if (isDark) Color(0xFF34D399) else Color(0xFF059669)) to "عضو پیشگام"
        else -> MaterialTheme.colorScheme.onSurfaceVariant to "عضو ویستا"
    }

    val interactionSource = remember { MutableInteractionSource() }
    val surfaceColor = if (isDark) Color(0xFF171A21) else Color(0xFFF2F4F7)
    val hairlineColor = if (isDark) Color(0x22FFFFFF) else Color(0x14000000)

    Row(
        modifier = modifier
            .then(
                if (onClick != null) {
                    Modifier.vistaPressScale(0.95f, interactionSource = interactionSource)
                } else {
                    Modifier
                },
            )
            .clip(RoundedCornerShape(100.dp))
            .background(surfaceColor)
            .border(BorderStroke(0.6.dp, hairlineColor), RoundedCornerShape(100.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            )
            .semantics {
                contentDescription = "$tierDescription \u200E#$joinOrder"
            }
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor),
        )
        Text(
            text = "عضو \u200E#$joinOrder",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (onClick != null) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                modifier = Modifier.size(13.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            )
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E,
)

@Composable
fun ProfileNoteBubble(
    note: ProfileNoteDto?,
    isOwnProfile: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (note == null && !isOwnProfile) return

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val noteContent = note?.content?.trim().orEmpty()
    val hasContent = noteContent.isNotBlank()
    val randomPrompt = remember { ProfileNotePrompts.randomPrompt() }
    val surfaceColor = if (isDark) Color(0xFF1A1E25) else Color(0xFFFFFFFF)
    val hairlineColor = if (isDark) Color(0x28FFFFFF) else Color(0x16000000)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = surfaceColor,
            shadowElevation = if (isDark) 3.dp else 4.dp,
            border = BorderStroke(0.75.dp, hairlineColor),
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 48.dp, max = 114.dp)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (hasContent) {
                    val (fontSize, lineHeight, maxLines) = when {
                        noteContent.length <= 14 -> Triple(11.sp, 14.5.sp, 2)
                        noteContent.length <= 34 -> Triple(10.5.sp, 14.sp, 2)
                        else -> Triple(10.sp, 13.5.sp, 2)
                    }
                    Text(
                        text = noteContent,
                        style = TextStyle(
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                            textDirection = TextDirection.ContentOrRtl,
                        ),
                        maxLines = maxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = randomPrompt,
                            style = TextStyle(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                textDirection = TextDirection.ContentOrRtl,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(surfaceColor)
                .border(0.5.dp, hairlineColor, CircleShape),
        )
        Spacer(modifier = Modifier.height(1.5.dp))
        Box(
            modifier = Modifier
                .size(3.5.dp)
                .clip(CircleShape)
                .background(surfaceColor)
                .border(0.5.dp, hairlineColor, CircleShape),
        )
    }
}

@Composable
internal fun ProfileAvatar(
    header: ProfileHeaderModel,
    activeNote: ProfileNoteDto? = null,
    hasActiveStory: Boolean = false,
    hasUnseenStory: Boolean = false,
    isCloseFriendsStory: Boolean = false,
    onAvatarClick: (() -> Unit)? = null,
    onAvatarStoryClick: (() -> Unit)? = null,
    onAvatarAddClick: (() -> Unit)? = null,
    onNoteClick: (() -> Unit)? = null,
) {
    val showNote = activeNote != null || header.isOwnProfile
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showNote) {
            ProfileNoteBubble(
                note = activeNote,
                isOwnProfile = header.isOwnProfile,
                onClick = { onNoteClick?.invoke() },
                modifier = Modifier
                    .offset(y = 6.dp)
                    .zIndex(1f),
            )
        }

        val showColoredStoryRing = hasActiveStory && hasUnseenStory

        Box(
            modifier = Modifier.size(if (showColoredStoryRing) 86.dp else 80.dp),
            contentAlignment = Alignment.Center,
        ) {
            val storyRingModifier = if (showColoredStoryRing) {
                val ringBrush = if (isCloseFriendsStory) {
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF2ECC71), Color(0xFF00C853)),
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            VistaBrandColors.Coral,
                            VistaBrandColors.CoralSoft,
                            VistaBrandColors.ViuBlue,
                        ),
                    )
                }
                Modifier
                    .size(86.dp)
                    .clip(CircleShape)
                    .border(2.25.dp, ringBrush, CircleShape)
                    .padding(3.dp)
            } else {
                Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .border(
                        1.dp,
                        if (isDark) Color(0x26FFFFFF) else Color(0x16000000),
                        CircleShape,
                    )
            }

            val imageModifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .clickable {
                    if (hasActiveStory && onAvatarStoryClick != null) {
                        onAvatarStoryClick.invoke()
                    } else {
                        onAvatarClick?.invoke()
                    }
                }

            Box(
                modifier = storyRingModifier,
                contentAlignment = Alignment.Center,
            ) {
                if (header.avatarUrl.isNullOrBlank()) {
                    Image(
                        painter = painterResource(DesignSystemR.drawable.vista_default_avatar),
                        contentDescription = "تصویر پیش‌فرض ${header.fullName}",
                        modifier = imageModifier,
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    AsyncImage(
                        model = header.avatarUrl,
                        contentDescription = "تصویر نمایه ${header.fullName}",
                        modifier = imageModifier,
                        placeholder = painterResource(DesignSystemR.drawable.vista_default_avatar),
                        error = painterResource(DesignSystemR.drawable.vista_default_avatar),
                        contentScale = ContentScale.Crop,
                    )
                }
            }

            // Crisp monochrome Add Story button for own profile
            if (header.isOwnProfile) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFFF3F4F6) else Color(0xFF111318))
                        .border(BorderStroke(2.dp, MaterialTheme.colorScheme.background), CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onAvatarAddClick?.invoke() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "افزودن استوری",
                        tint = if (isDark) Color(0xFF0E1115) else Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileStat(value: Long, label: String, onClick: (() -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
    ) {
        VistaRollingCount(
            count = value,
            style = TextStyle(
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

@Composable
internal fun ProfileTabStrip(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            val tabWidth = maxWidth / 3f
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedTab,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = 0.85f,
                ),
                label = "profile-tab-indicator",
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ProfileTabItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_profile_grid),
                    label = "پست‌ها",
                    isSelected = selectedTab == 0,
                    onClick = { onTabSelected(0) },
                    modifier = Modifier.weight(1f),
                )
                ProfileTabItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_profile_play),
                    label = "کلیپ‌ها",
                    isSelected = selectedTab == 1,
                    onClick = { onTabSelected(1) },
                    modifier = Modifier.weight(1f),
                )
                ProfileTabItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_profile_music),
                    label = "موزیک",
                    isSelected = selectedTab == 2,
                    onClick = { onTabSelected(2) },
                    modifier = Modifier.weight(1f),
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = indicatorOffset + tabWidth * 0.24f)
                    .width(tabWidth * 0.52f)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onBackground),
            )
        }
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
        )
    }
}

@Composable
private fun ProfileTabItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onBackground
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        },
        label = "profile-tab-color",
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = contentColor,
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun ProfilePostCard(
    post: ProfilePostUiModel,
    isOwnPost: Boolean = false,
    isBlueTick: Boolean = false,
    hasPremiumEdit: Boolean = false,
    onClick: () -> Unit,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit,
    onCommentClick: () -> Unit = onClick,
    onShareClick: () -> Unit = {},
    onAiAnalyzeClick: (() -> Unit)? = null,
    onEditPost: () -> Unit = {},
    onDeletePost: () -> Unit = {},
    onReportPost: () -> Unit = {},
    onVisibilityChange: (Boolean?, Boolean?) -> Unit = { _, _ -> },
    onPremiumPrompt: (String) -> Unit = {},
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    var showMenu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val actionTint = if (isDark) {
        Color.White.copy(alpha = 0.70f)
    } else {
        Color.Black.copy(alpha = 0.54f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(ProfileParityTestTags.post(post.id)),
    ) {
        // Author Row
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (post.authorAvatarUrl.isNullOrBlank()) {
                Image(
                    painterResource(DesignSystemR.drawable.vista_default_avatar),
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                AsyncImage(
                    model = post.authorAvatarUrl,
                    contentDescription = null,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = post.authorFullName.ifBlank { post.authorUsername ?: "" },
                        modifier = Modifier.weight(1.2f, fill = false),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (post.authorIsVerified) {
                        VerificationBadgeIcon(
                            isVerified = true,
                            verificationType = post.authorVerificationType,
                            role = post.authorRole,
                            size = 16.dp,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    Text(
                        text = "•",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    if (!post.musicUrl.isNullOrBlank()) {
                        PostHeaderTimeOrMusicBadge(
                            timeLabel = profileRelativeTime(post.createdAt),
                            musicTitle = post.musicTitle,
                            musicUrl = post.musicUrl,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    } else {
                        Text(
                            text = profileRelativeTime(post.createdAt),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                }
                post.location?.trim()?.takeIf { it.isNotBlank() }?.let { location ->
                    Row(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onLocationClick(location) }
                            .padding(end = 4.dp, top = 1.dp, bottom = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "موقعیت مکانی",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = location,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Post Text
        post.content?.takeIf(String::isNotBlank)?.let { contentText ->
            val hasEntities = remember(contentText) { contentText.contains('#') || contentText.contains('@') }
            if (hasEntities) {
                val entityStyle = SpanStyle(
                    color = Color(0xFF1FB6E8),
                    fontWeight = FontWeight.Bold,
                )
                val annotated = remember(contentText) {
                    buildAnnotatedString {
                        val pattern = Regex("""(?<![^\s\n])@([\u0600-\u06FF\w_]+)|#([\u0600-\u06FF\w_]+)""")
                        var cursor = 0
                        pattern.findAll(contentText).forEach { match ->
                            if (match.range.first > cursor) {
                                append(contentText.substring(cursor, match.range.first))
                            }
                            val start = length
                            append(match.value)
                            addStyle(entityStyle, start, length)
                            if (match.value.startsWith("#")) {
                                addStringAnnotation("HASHTAG", match.value.removePrefix("#"), start, length)
                            } else if (match.value.startsWith("@")) {
                                addStringAnnotation("MENTION", match.value.removePrefix("@"), start, length)
                            }
                            cursor = match.range.last + 1
                        }
                        if (cursor < contentText.length) {
                            append(contentText.substring(cursor))
                        }
                    }
                }
                ClickableText(
                    text = annotated,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    style = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    onClick = { offset ->
                        val hashtag = annotated.getStringAnnotations("HASHTAG", offset, offset).firstOrNull()
                        if (hashtag != null) {
                            onHashtagClick(hashtag.item)
                            return@ClickableText
                        }
                        val mention = annotated.getStringAnnotations("MENTION", offset, offset).firstOrNull()
                        if (mention != null) {
                            onMentionClick(mention.item)
                            return@ClickableText
                        }
                        onClick()
                    },
                )
            } else {
                Text(
                    text = contentText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Post Media
        val images = if (post.imageUrls.isNotEmpty()) post.imageUrls else listOfNotNull(post.imageUrl)
        if (images.isNotEmpty() || !post.videoUrl.isNullOrBlank()) {
            val ratio = post.aspectRatio?.coerceIn(0.75f, 1.91f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .then(
                        if (ratio != null) Modifier.aspectRatio(ratio)
                        else Modifier.height(260.dp)
                    )
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onClick() },
                contentAlignment = Alignment.Center,
            ) {
                if (images.size > 1) {
                    val pagerState = rememberPagerState(pageCount = { images.size })
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        AsyncImage(
                            model = images[page],
                            contentDescription = "تصویر ${page + 1}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                    ) {
                        Text(
                            text = "${(pagerState.currentPage + 1).toString().toPersianDigits()} / ${images.size.toString().toPersianDigits()}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                } else if (images.isNotEmpty()) {
                    AsyncImage(
                        model = images.first(),
                        contentDescription = if (post.videoUrl == null) "تصویر پست" else "ویدیو",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
                if (!post.videoUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "پخش ویدیو",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }

        if (!post.musicUrl.isNullOrBlank() && !isBackgroundMusicPost(post.musicUrl)) {
            SoundCloudMusicBubble(
                musicUrl = post.musicUrl,
                musicTitle = post.musicTitle ?: "موسیقی پست",
                subtitle = "موسیقی پست",
                postId = post.id,
                artist = post.authorUsername?.takeIf { it.isNotBlank() } ?: post.authorFullName,
                artworkUrl = post.imageUrl,
                playlistTitle = post.authorUsername?.takeIf { it.isNotBlank() }?.let { "موسیقی @$it" } ?: "موسیقی پروفایل",
            )
        }

        // Action Buttons Row (Placed exactly like Feed: Like, Comment, Bookmark, Share, Spacer, 3-dots)
        val actionHaptics = rememberVistaHaptics()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp),
                        onClick = {
                            actionHaptics.confirm()
                            onLikeClick()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ProfileHeart(
                    filled = post.isLiked,
                    modifier = Modifier.size(19.dp),
                )
            }
            if (!post.hideLikeCount) {
                Text(
                    text = post.likeCount.toString().toPersianDigits(),
                    modifier = Modifier.padding(end = 6.dp),
                    fontSize = 13.sp,
                    color = actionTint,
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp),
                        onClick = {
                            actionHaptics.tap()
                            onCommentClick()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(DesignSystemR.drawable.vista_post_comment),
                    contentDescription = "دیدگاه",
                    modifier = Modifier.size(19.dp),
                    colorFilter = ColorFilter.tint(actionTint),
                )
            }
            if (!post.hideCommentCount) {
                Text(
                    text = post.commentCount.toString().toPersianDigits(),
                    modifier = Modifier.padding(end = 6.dp),
                    fontSize = 13.sp,
                    color = actionTint,
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp),
                        onClick = {
                            actionHaptics.confirm()
                            onSaveClick()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                BookmarkIcon(
                    filled = post.isSaved,
                    inactiveColor = actionTint,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp),
                        onClick = {
                            actionHaptics.tap()
                            onShareClick()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(DesignSystemR.drawable.vista_post_send),
                    contentDescription = "اشتراک‌گذاری",
                    modifier = Modifier.size(19.dp),
                    colorFilter = ColorFilter.tint(actionTint),
                )
            }
            if (onAiAnalyzeClick != null) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 22.dp),
                            onClick = {
                                actionHaptics.tap()
                                onAiAnalyzeClick()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VistaIcons.VistaAi,
                        contentDescription = "از ویستا AI بپرس",
                        tint = actionTint,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box {
                IconButton(
                    onClick = {
                        actionHaptics.tap()
                        showMenu = true
                    },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreHoriz,
                        contentDescription = "گزینه‌های بیشتر",
                        tint = actionTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                val postMenuItems = buildList {
                    if (onAiAnalyzeClick != null) {
                        add(
                            VistaActionItem(
                                label = "از ویستا AI بپرس",
                                icon = VistaIcons.VistaAi,
                                iconTint = ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors.ViuBlue,
                                onClick = onAiAnalyzeClick,
                            ),
                        )
                    }
                    add(
                        VistaActionItem(
                            label = "اشتراک‌گذاری پست",
                            icon = VistaIcons.Share,
                            onClick = onShareClick,
                        ),
                    )
                    if (!isOwnPost) {
                        add(
                            VistaActionItem(
                                label = "گزارش پست",
                                icon = VistaIcons.Flag,
                                iconTint = Color(0xFFFF9800),
                                onClick = onReportPost,
                            ),
                        )
                    }
                    add(
                        VistaActionItem(
                            label = "کپی متن",
                            icon = VistaIcons.Copy,
                            onClick = {
                                clipboardManager.setText(AnnotatedString(post.content.orEmpty()))
                                Toast.makeText(context, "متن پست کپی شد", Toast.LENGTH_SHORT).show()
                            },
                        ),
                    )
                    if (isOwnPost || isBlueTick) {
                        add(
                            VistaActionItem(
                                label = "حذف پست",
                                icon = VistaIcons.Delete,
                                isDestructive = true,
                                onClick = { confirmDelete = true },
                            ),
                        )
                    }
                    if (isBlueTick || (isOwnPost && hasPremiumEdit)) {
                        add(
                            VistaActionItem(
                                label = if (isBlueTick && !isOwnPost) "ویرایش ناظر" else "ویرایش پست",
                                icon = if (isBlueTick && !isOwnPost) Icons.Default.AdminPanelSettings else VistaIcons.Edit,
                                iconTint = MaterialTheme.colorScheme.primary,
                                onClick = onEditPost,
                            ),
                        )
                    } else if (isOwnPost) {
                        add(
                            VistaActionItem(
                                label = "ویرایش پست",
                                icon = VistaIcons.Lock,
                                iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                trailing = {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = null,
                                        tint = Color(0xFFFFB800),
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                onClick = { onPremiumPrompt("ویرایش پست") },
                            ),
                        )
                    }
                    if (isOwnPost) {
                        if (hasPremiumEdit) {
                            add(
                                VistaActionItem(
                                    label = if (post.hideLikeCount) "نمایش تعداد لایک" else "مخفی کردن تعداد لایک",
                                    icon = if (post.hideLikeCount) VistaIcons.Visibility else VistaIcons.VisibilityOff,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    onClick = { onVisibilityChange(!post.hideLikeCount, null) },
                                ),
                            )
                            add(
                                VistaActionItem(
                                    label = if (post.hideCommentCount) "نمایش تعداد دیدگاه" else "مخفی کردن تعداد دیدگاه",
                                    icon = if (post.hideCommentCount) VistaIcons.Visibility else VistaIcons.VisibilityOff,
                                    iconTint = MaterialTheme.colorScheme.primary,
                                    onClick = { onVisibilityChange(null, !post.hideCommentCount) },
                                ),
                            )
                        } else {
                            add(
                                VistaActionItem(
                                    label = "کنترل آمار لایک/کامنت",
                                    icon = VistaIcons.Lock,
                                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    trailing = {
                                        Icon(
                                            imageVector = Icons.Default.WorkspacePremium,
                                            contentDescription = null,
                                            tint = Color(0xFFFFB800),
                                            modifier = Modifier.size(18.dp),
                                        )
                                    },
                                    onClick = { onPremiumPrompt("مخفی‌سازی آمار لایک و کامنت") },
                                ),
                            )
                        }
                    }
                }
                VistaActionMenuSheet(
                    visible = showMenu,
                    items = postMenuItems,
                    onDismiss = { showMenu = false },
                )
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف پست") },
            text = { Text("آیا مطمئن هستید که می‌خواهید این پست را حذف کنید؟") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeletePost()
                    },
                ) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("انصراف")
                }
            },
        )
    }
}

@Composable
internal fun ProfileReelsInlineGrid(
    reels: List<ProfilePostUiModel>,
    onReelClick: (String) -> Unit,
) {
    val chunked = reels.chunked(3)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        chunked.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                rowItems.forEach { reel ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(9f / 16f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { onReelClick(reel.id) },
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        if (!reel.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = reel.imageUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        // Gradient shadow at bottom for view count readability
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = ImageVector.vectorResource(R.drawable.ic_profile_play),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = Color.White,
                            )
                            Text(
                                text = if (reel.viewsCount > 0) reel.viewsCount.toString() else "۰",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                // Fill empty slots in row if less than 3 items
                if (rowItems.size < 3) {
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ProfileMusicListItem(
    title: String,
    subtitle: String,
    musicUrl: String? = null,
    postId: String? = null,
    artworkUrl: String? = null,
    playlistTitle: String? = null,
    onClick: () -> Unit,
) {
    if (!musicUrl.isNullOrBlank()) {
        SoundCloudMusicBubble(
            musicUrl = musicUrl,
            musicTitle = title,
            subtitle = subtitle,
            postId = postId,
            artist = subtitle,
            artworkUrl = artworkUrl,
            playlistTitle = playlistTitle,
        )
    } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Music icon container (46x46dp rounded)
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ImageVector.vectorResource(R.drawable.ic_profile_music),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_profile_play),
                contentDescription = "پخش",
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProfileOptionsBottomSheet(
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onCopyLink: () -> Unit,
    onReport: (() -> Unit)? = null,
    onBlock: (() -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            ProfileBottomSheetItem(
                icon = ImageVector.vectorResource(R.drawable.ic_profile_share),
                title = "اشتراک‌گذاری پروفایل",
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = {
                    onDismiss()
                    onShare()
                },
            )
            ProfileBottomSheetItem(
                icon = ImageVector.vectorResource(R.drawable.ic_profile_link),
                title = "کپی لینک پروفایل",
                tint = MaterialTheme.colorScheme.onSurface,
                onClick = {
                    onDismiss()
                    onCopyLink()
                },
            )
            if (onReport != null) {
                ProfileBottomSheetItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_profile_report),
                    title = "گزارش کاربر",
                    tint = Color(0xFFE53935),
                    onClick = {
                        onDismiss()
                        onReport()
                    },
                )
            }
            if (onBlock != null) {
                ProfileBottomSheetItem(
                    icon = ImageVector.vectorResource(R.drawable.ic_profile_report),
                    title = "مسدود کردن کاربر",
                    tint = Color(0xFFE53935),
                    onClick = {
                        onDismiss()
                        onBlock()
                    },
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProfileBottomSheetItem(
    icon: ImageVector,
    title: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = tint,
        )
    }
}

@Composable
internal fun ProfileFAB(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VistaFloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        contentDescription = "ایجاد پست جدید",
    ) {
        Icon(
            imageVector = Icons.Filled.PostAdd,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(26.dp),
        )
    }
}

typealias ResolvedVerificationBadgeType = ir.coffevista.vista_native.core.designsystem.component.ResolvedVerificationBadgeType

fun parseVerificationBadgeType(raw: String?): ResolvedVerificationBadgeType =
    ir.coffevista.vista_native.core.designsystem.component.parseVerificationBadgeType(raw)

fun resolveVerificationBadgeType(
    isVerified: Boolean,
    verificationType: String? = null,
    role: String? = null,
): ResolvedVerificationBadgeType =
    ir.coffevista.vista_native.core.designsystem.component.resolveVerificationBadgeType(isVerified, verificationType, role)

@Composable
internal fun VerificationBadgeIcon(
    isVerified: Boolean,
    verificationType: String? = null,
    role: String? = null,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 18.dp,
) {
    ir.coffevista.vista_native.core.designsystem.component.VistaVerificationBadge(
        isVerified = isVerified,
        verificationType = verificationType,
        role = role,
        modifier = modifier,
        size = size,
    )
}

@Composable
private fun ProfileHeart(filled: Boolean, modifier: Modifier = Modifier) {
    val color = if (filled) Color(0xFFF0543B) else MaterialTheme.colorScheme.onBackground
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * .5f, size.height * .9f)
            cubicTo(
                size.width * .08f, size.height * .62f,
                size.width * .02f, size.height * .2f,
                size.width * .28f, size.height * .12f,
            )
            cubicTo(
                size.width * .42f, size.height * .08f,
                size.width * .5f, size.height * .22f,
                size.width * .5f, size.height * .22f,
            )
            cubicTo(
                size.width * .5f, size.height * .22f,
                size.width * .58f, size.height * .08f,
                size.width * .72f, size.height * .12f,
            )
            cubicTo(
                size.width * .98f, size.height * .2f,
                size.width * .92f, size.height * .62f,
                size.width * .5f, size.height * .9f,
            )
            close()
        }
        if (filled) drawPath(path, color) else {
            drawPath(path, color, style = Stroke(width = size.minDimension * .09f))
        }
    }
}

private val TehranZone: ZoneId = ZoneId.of("Asia/Tehran")
private const val PersianDigits = "۰۱۲۳۴۵۶۷۸۹"

private fun Long.toPersianDigits(): String = toString().toPersianDigits()
private fun String.toPersianDigits(): String = buildString(length) {
    this@toPersianDigits.forEach { character ->
        append(if (character in '0'..'9') PersianDigits[character - '0'] else character)
    }
}

private fun profileRelativeTime(raw: String): String = ir.coffevista.vista_native.core.common.persianRelativeTime(raw)

internal object ProfileParityTestTags {
    const val List = "profile-parity-list"
    const val Empty = "profile-posts-empty"
    const val Private = "profile-posts-private"
    const val Error = "profile-posts-error"
    fun post(id: String) = "profile-post-$id"
}

@Composable
private fun BookmarkIcon(
    filled: Boolean,
    modifier: Modifier = Modifier,
    inactiveColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onBackground,
) {
    val color = if (filled) MaterialTheme.colorScheme.onBackground else inactiveColor
    Canvas(
        modifier.semantics {
            this.contentDescription = if (filled) "ذخیره شده" else "ذخیره نشده"
            this.role = Role.Image
        },
    ) {
        val path = Path().apply {
            moveTo(size.width * .22f, size.height * .08f)
            lineTo(size.width * .78f, size.height * .08f)
            lineTo(size.width * .78f, size.height * .92f)
            lineTo(size.width * .5f, size.height * .7f)
            lineTo(size.width * .22f, size.height * .92f)
            close()
        }
        if (filled) drawPath(path, color) else {
            drawPath(path, color, style = Stroke(width = size.minDimension * .09f))
        }
    }
}

private fun LazyListScope.profilePostsSkeleton() {
    items(3) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(44.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
                )
                Spacer(Modifier.width(12.dp))
                Box(
                    Modifier
                        .width(120.dp)
                        .height(14.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(5.dp),
                        ),
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(14.dp),
                    ),
            )
        }
    }
}

@Composable
private fun ProfileLockedState() = ProfileEmptyView(
    iconVector = null,
    iconText = "🔒",
    title = "این حساب خصوصی است",
    subtitle = "برای دیدن پست‌ها باید این حساب را دنبال کنید.",
    tag = ProfileParityTestTags.Private,
)

@Composable
private fun ProfilePostsError(
    message: String,
    onRetry: (() -> Unit)? = null,
) = ProfileEmptyView(
    iconVector = null,
    iconText = "!",
    title = "دریافت پست‌ها ناموفق بود",
    subtitle = message,
    tag = ProfileParityTestTags.Error,
    action = if (onRetry != null) {
        {
            Button(
                onClick = onRetry,
                modifier = Modifier.padding(top = 16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    text = "تلاش مجدد",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    } else null,
)

@Composable
private fun ProfileEmptyView(
    title: String,
    subtitle: String,
    tag: String,
    iconVector: ImageVector? = null,
    iconRes: Int? = null,
    iconText: String? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val stateKind = when (tag) {
        ProfileParityTestTags.Private -> VistaViuStateKind.Locked
        ProfileParityTestTags.Error -> inferVistaViuStateKind(subtitle, isError = true)
        else -> VistaViuStateKind.Empty
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VistaViuStateIllustration(
            kind = stateKind,
            size = 136.dp,
        )
        Text(
            text = title,
            modifier = Modifier.padding(top = 12.dp),
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = subtitle,
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        if (action != null) {
            action()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProfileHighlightsRow(
    highlights: List<ProfileHighlightDto>,
    isOwnProfile: Boolean,
    onAddClick: () -> Unit = {},
    onHighlightClick: (ProfileHighlightDto) -> Unit = {},
    onHighlightLongClick: ((ProfileHighlightDto) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (highlights.isEmpty() && !isOwnProfile) return

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        contentPadding = PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isOwnProfile) {
            item(key = "new_highlight_btn") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable { onAddClick() },
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF171A20) else Color(0xFFF3F4F6))
                            .border(
                                0.75.dp,
                                if (isDark) Color(0x24FFFFFF) else Color(0x16000000),
                                CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "هایلایت جدید",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "جدید",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        items(
            items = highlights,
            key = { it.id },
        ) { highlight ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.combinedClickable(
                    onClick = { onHighlightClick(highlight) },
                    onLongClick = onHighlightLongClick?.let { { it(highlight) } },
                ),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .border(
                            1.25.dp,
                            if (isDark) Color(0x36FFFFFF) else Color(0x22000000),
                            CircleShape,
                        )
                        .padding(2.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!highlight.coverUrl.isNullOrBlank()) {
                        coil.compose.AsyncImage(
                            model = highlight.coverUrl,
                            contentDescription = highlight.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = highlight.title,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Normal,
                    modifier = Modifier.widthIn(max = 64.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}



