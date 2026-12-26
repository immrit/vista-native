package ir.coffevista.vista_native.features.feed.ui

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import ir.coffevista.vista_native.features.feed.ui.components.SoundCloudMusicBubble
import ir.coffevista.vista_native.core.designsystem.component.isBackgroundMusicPost
import ir.coffevista.vista_native.core.designsystem.component.resolveMusicRange
import ir.coffevista.vista_native.core.designsystem.component.PostHeaderTimeOrMusicBadge
import ir.coffevista.vista_native.core.designsystem.component.LocalBottomBarVisibility
import ir.coffevista.vista_native.core.designsystem.component.LocalMiniPlayerSlot
import ir.coffevista.vista_native.core.designsystem.component.VistaActionItem
import ir.coffevista.vista_native.core.designsystem.component.VistaActionMenuSheet
import ir.coffevista.vista_native.core.designsystem.component.VistaMiniPlayerHost
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaShimmerBrush
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.tokens.VistaRadii
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateIllustration
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.component.inferVistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.audio.VistaAudioPlayer
import ir.coffevista.vista_native.core.designsystem.component.LocalMusicPlaylist
import ir.coffevista.vista_native.core.designsystem.component.vistaPostMusicTrack
import androidx.compose.runtime.collectAsState
import ir.coffevista.vista_native.core.designsystem.component.VistaGlassCircleAction
import ir.coffevista.vista_native.core.designsystem.component.VistaSwitch
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors
import ir.coffevista.vista_native.core.designsystem.glass.LocalVistaGlassSourceRegistrar
import ir.coffevista.vista_native.core.designsystem.glass.VISTA_GLASS_ROUTE_FEED_ROOT
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassScrollSync
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTokens
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlass
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassHalo
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassSource
import ir.coffevista.vista_native.core.designsystem.motion.VistaRollingCount
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.features.feed.data.FeedTab
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Tune
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.core.network.RemoteBrandOrnament
import ir.coffevista.vista_native.core.network.RemoteCopyOverrides
import ir.coffevista.vista_native.core.network.SystemGateMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.rounded.LocationOn
import ir.coffevista.vista_native.core.database.profile.hasBlueBadge
import ir.coffevista.vista_native.core.database.profile.hasPremiumPrivileges
import ir.coffevista.vista_native.core.database.profile.tierCapabilities
import ir.coffevista.vista_native.core.designsystem.component.VistaPremiumPromptDialog
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.ClickableText
import ir.coffevista.vista_native.features.feed.ui.components.EditPostDialog
import ir.coffevista.vista_native.features.feed.ui.components.PostModerationBanner
import ir.coffevista.vista_native.features.feed.ui.components.ReportReasonDialog
import ir.coffevista.vista_native.core.designsystem.component.VistaBadgedBox
import ir.coffevista.vista_native.core.designsystem.component.VistaEmojiText
import ir.coffevista.vista_native.core.designsystem.component.VistaFloatingActionButton
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.component.VistaNotificationBadge
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.ripple
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.TextButton
import ir.coffevista.vista_native.features.feed.data.PostUploadState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import ir.coffevista.vista_native.core.designsystem.glass.LocalVistaGlassState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR
import ir.coffevista.vista_native.features.feed.data.FeedKind
import ir.coffevista.vista_native.features.feed.data.FeedPost
import java.time.Duration
import java.time.Instant
import ir.coffevista.vista_native.core.designsystem.component.LocalHomeTabClick
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    onPostClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    viewModel: FeedViewModel,
    commentsViewModel: CommentsViewModel,
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
    onAppealClick: (String) -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onStoryClick: () -> Unit = {},
    onCreatePostClick: () -> Unit = {},
    onOpenStoryPlayer: (Int) -> Unit = {},
    onOpenStoryUser: ((String) -> Unit)? = null,
    onCreateStory: () -> Unit = {},
    onSendDirectMessage: (FeedPost) -> Unit = {},
    onNavigateToStoryEditor: (android.net.Uri) -> Unit = {},
    onNavigateToPremium: () -> Unit = {},
    onVideoClick: (String) -> Unit = onPostClick,
    onBottomBarVisibilityChange: ((Boolean) -> Unit)? = null,
    homeTabClickFlow: SharedFlow<Unit>? = null,
) {
    val bottomBarVisibilityCallback = onBottomBarVisibilityChange ?: LocalBottomBarVisibility.current
    val feedLifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(feedLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                viewModel.refreshNotificationsIfStale()
            }
        }
        feedLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            feedLifecycleOwner.lifecycle.removeObserver(observer)
            bottomBarVisibilityCallback(true)
        }
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedKind by viewModel.selectedKind.collectAsStateWithLifecycle()
    val selectedTabId by viewModel.selectedTabId.collectAsStateWithLifecycle()
    val visibleTabs by viewModel.visibleTabs.collectAsStateWithLifecycle()
    val availableTopics by viewModel.availableTopics.collectAsStateWithLifecycle()
    val tabStates by viewModel.tabStates.collectAsStateWithLifecycle()
    val hasNewPostsBanner by viewModel.hasNewPostsBanner.collectAsStateWithLifecycle()
    val viewerUserId by viewModel.viewerUserId.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    var showCommentsForPostId by remember { mutableStateOf<String?>(null) }
    var showShareForPost by remember { mutableStateOf<FeedPost?>(null) }
    var reportPostTarget by remember { mutableStateOf<FeedPost?>(null) }
    var isReporting by remember { mutableStateOf(false) }
    var editPostTarget by remember { mutableStateOf<FeedPost?>(null) }
    var isEditing by remember { mutableStateOf(false) }

    val storyUsers by viewModel.activeStoryUsers.collectAsStateWithLifecycle()
    val ownProfile by viewModel.ownProfile.collectAsStateWithLifecycle()
    val postUploadState by viewModel.postUploadState.collectAsStateWithLifecycle()
    val storyUploadState by viewModel.storyUploadState.collectAsStateWithLifecycle()
    val preferences by viewModel.settingsPreferences.collectAsStateWithLifecycle()
    val postAiState by viewModel.postAiState.collectAsStateWithLifecycle()
    val isViewerBlueTick = ownProfile?.hasBlueBadge == true
    val viewerHasPremiumEdit = ownProfile?.hasPremiumPrivileges == true
    var premiumPromptFeature by remember { mutableStateOf<String?>(null) }

    FeedScreenContent(
        uiState = uiState,
        viewerUserId = viewerUserId,
        isViewerBlueTick = isViewerBlueTick,
        viewerHasPremiumEdit = viewerHasPremiumEdit,
        onPremiumPrompt = { feature -> premiumPromptFeature = feature },
        currentUserAvatar = ownProfile?.avatarUrl,
        unreadNotificationCount = unreadNotificationCount,
        selectedKind = selectedKind,
        visibleTabs = visibleTabs,
        availableTopics = availableTopics,
        selectedTabId = selectedTabId,
        tabStates = tabStates,
        hasNewPostsBanner = hasNewPostsBanner,
        onTabSelected = viewModel::selectTab,
        onEnsureTabLoaded = viewModel::ensureTabLoaded,
        onRefreshTab = viewModel::refreshTab,
        onLoadMoreTab = viewModel::loadMoreTab,
        onToggleTopicPinned = viewModel::toggleTopicPinned,
        onAddCustomHashtagTopic = viewModel::addCustomHashtagTopic,
        onMovePinnedTopic = viewModel::movePinnedTopic,
        aiAutoSortFeedTabs = preferences.aiAutoSortFeedTabs,
        onToggleAiAutoSortFeedTabs = viewModel::setAiAutoSortFeedTabs,
        onDismissNewPostsBanner = viewModel::dismissNewPostsBanner,
        onScrolledPastTopChanged = viewModel::setScrolledPastTop,
        autoplayMedia = preferences.autoplayMedia,
        videoDataSaver = preferences.videoDataSaver,
        autoplayPostMusic = preferences.autoplayPostMusic,
        onFollowClick = viewModel::toggleFollowAuthor,
        storyUsers = storyUsers,
        postUploadState = postUploadState,
        storyUploadState = storyUploadState,
        onRetryUpload = viewModel::retryPostUpload,
        onCancelUpload = viewModel::cancelPostUpload,
        onDismissUpload = viewModel::dismissPostUpload,
        onUploadBannerDisplayed = viewModel::markPostUploadBannerDisplayed,
        onRetryStoryUpload = viewModel::retryStoryUpload,
        onCancelStoryUpload = viewModel::cancelStoryUpload,
        onDismissStoryUpload = viewModel::dismissStoryUpload,
        onKindSelected = viewModel::selectKind,
        onRefresh = viewModel::refresh,
        onLoadMore = viewModel::loadMore,
        onPostClick = { postId ->
            viewModel.trackEvent(postId, "open")
            onPostClick(postId)
        },
        onVideoClick = { postId ->
            viewModel.trackEvent(postId, "open")
            onVideoClick(postId)
        },
        onAuthorClick = { authorId ->
            viewModel.trackBehavior(
                eventType = "profile_visit",
                targetType = "user",
                targetId = authorId,
                sourceSurface = "feed",
            )
            onAuthorClick(authorId)
        },
        onLikeClick = viewModel::toggleLike,
        onSaveClick = viewModel::toggleSave,
        onCommentClick = { postId ->
            viewModel.trackEvent(postId, "comment")
            showCommentsForPostId = postId
        },
        onShareClick = { post -> showShareForPost = post },
        onAiAnalyzeClick = { post -> viewModel.requestPostAnalysis(post) },
        onEditPost = { post -> editPostTarget = post },
        onDeletePost = viewModel::deletePost,
        onReportPost = { post -> reportPostTarget = post },
        onNotInterested = viewModel::markNotInterested,
        onVisibilityChange = viewModel::updateEngagementVisibility,
        onHashtagClick = { tag ->
            val clean = tag.trim().trimStart('#')
            if (clean.isNotEmpty()) {
                viewModel.trackBehavior(
                    eventType = "hashtag_click",
                    targetType = "tag",
                    targetId = clean,
                    queryText = "#$clean",
                    tags = listOf(clean),
                    sourceSurface = "feed",
                )
            }
            onHashtagClick(tag)
        },
        onMentionClick = onMentionClick,
        onLocationClick = onLocationClick,
        onAppealClick = onAppealClick,
        onNotificationClick = onNotificationClick,
        onStoryClick = onStoryClick,
        onCreatePostClick = onCreatePostClick,
        onOpenStoryPlayer = onOpenStoryPlayer,
        onOpenStoryUser = onOpenStoryUser,
        onCreateStory = onCreateStory,
        onBarsVisibilityChange = bottomBarVisibilityCallback,
        homeTabClickFlow = homeTabClickFlow,
        onTrackEvent = viewModel::trackEvent,
        onTrackPostEvent = { postId, eventType, dwellMs ->
            viewModel.trackPostEvent(
                postId = postId,
                eventType = eventType,
                dwellMs = dwellMs,
                sourceSurface = "feed",
            )
        },
        onTrackMusicPlay = { postId, tags ->
            viewModel.trackBehavior(
                eventType = "music_play",
                targetType = "post",
                targetId = postId,
                tags = tags,
                sourceSurface = "feed",
            )
        },
    )

    showCommentsForPostId?.let { postId ->
        val targetPost = (uiState as? FeedUiState.Content)?.posts?.firstOrNull { it.id == postId }
        CommentsBottomSheet(
            postId = postId,
            onDismissRequest = { showCommentsForPostId = null },
            viewModel = commentsViewModel,
            postOwnerId = targetPost?.userId,
            onAuthorClick = onAuthorClick,
            onHashtagClick = onHashtagClick,
            onNavigateToPremium = onNavigateToPremium,
            onAskVistaAi = targetPost?.let { post ->
                {
                    showCommentsForPostId = null
                    viewModel.requestPostAnalysis(post, mode = "explain", focusInput = true)
                }
            },
        )
    }
    showShareForPost?.let { post ->
        PostShareBottomSheet(
            post = post,
            onDismiss = { showShareForPost = null },
            onShared = { viewModel.trackEvent(post.id, "share") },
            onSendDirectMessage = onSendDirectMessage,
            onNavigateToStoryEditor = onNavigateToStoryEditor,
        )
    }
    reportPostTarget?.let { target ->
        ReportReasonDialog(
            isSubmitting = isReporting,
            onDismiss = { if (!isReporting) reportPostTarget = null },
            onSubmit = { reason, details ->
                isReporting = true
                viewModel.reportPost(target, reason, details) {
                    isReporting = false
                    reportPostTarget = null
                }
            },
        )
    }
    editPostTarget?.let { target ->
        val isModeratorEdit = isViewerBlueTick && target.userId != viewerUserId
        if (isModeratorEdit) {
            ir.coffevista.vista_native.core.designsystem.component.VistaAdminEditPostDialog(
                initialContent = target.content.orEmpty(),
                hasImage = !target.imageUrl.isNullOrBlank() || target.imageUrls.isNotEmpty(),
                hasVideo = !target.videoUrl.isNullOrBlank(),
                hasMusic = !target.musicUrl.isNullOrBlank(),
                isSubmitting = isEditing,
                onDismiss = { if (!isEditing) editPostTarget = null },
                onConfirm = { result ->
                    isEditing = true
                    viewModel.updatePostContent(
                        postId = target.id,
                        newContent = result.content,
                        moderationReason = result.moderationReason,
                        clearContent = result.clearContent,
                        clearImage = result.clearImage,
                        clearVideo = result.clearVideo,
                        clearMusic = result.clearMusic,
                        notifyUser = result.notifyUser,
                    ) {
                        isEditing = false
                        editPostTarget = null
                    }
                },
            )
        } else {
            val maxLen = ownProfile?.tierCapabilities?.maxPostChars ?: 300
            EditPostDialog(
                initialContent = target.content.orEmpty(),
                maxCharLength = maxLen,
                title = "ویرایش پست",
                isSubmitting = isEditing,
                onDismiss = { if (!isEditing) editPostTarget = null },
                onConfirm = { newContent ->
                    isEditing = true
                    viewModel.updatePostContent(target.id, newContent) {
                        isEditing = false
                        editPostTarget = null
                    }
                },
            )
        }
    }
    premiumPromptFeature?.let { feature ->
        VistaPremiumPromptDialog(
            feature = feature,
            onDismiss = { premiumPromptFeature = null },
            onUpgradeClick = {
                premiumPromptFeature = null
                onNavigateToPremium()
            },
        )
    }
    PostAiAnalysisBottomSheet(
        state = postAiState,
        onSelectMode = { mode ->
            postAiState.post?.let { post -> viewModel.requestPostAnalysis(post, mode) }
        },
        onSendQuestion = viewModel::askPostQuestion,
        onRetry = viewModel::retryPostAnalysis,
        onResetChat = viewModel::resetPostAiChat,
        onDismiss = viewModel::dismissPostAnalysis,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FeedScreenContent(
    uiState: FeedUiState,
    viewerUserId: String? = null,
    isViewerBlueTick: Boolean = false,
    viewerHasPremiumEdit: Boolean = false,
    onPremiumPrompt: (String) -> Unit = {},
    currentUserAvatar: String? = null,
    storyUsers: List<ir.coffevista.vista_native.features.stories.domain.StoryUser> = emptyList(),
    unreadNotificationCount: Int = 0,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onPostClick: (String) -> Unit,
    onVideoClick: (String) -> Unit = onPostClick,
    onAuthorClick: (String) -> Unit = {},
    onLikeClick: (String, Boolean, Long) -> Unit = { _, _, _ -> },
    onSaveClick: (String, Boolean) -> Unit = { _, _ -> },
    onCommentClick: (String) -> Unit = {},
    onShareClick: (FeedPost) -> Unit = {},
    onAiAnalyzeClick: (FeedPost) -> Unit = {},
    onEditPost: (FeedPost) -> Unit = {},
    onDeletePost: (String) -> Unit = {},
    onReportPost: (FeedPost) -> Unit = {},
    onNotInterested: (String) -> Unit = {},
    onVisibilityChange: (FeedPost, Boolean?, Boolean?) -> Unit = { _, _, _ -> },
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
    onAppealClick: (String) -> Unit = {},
    onNotificationClick: () -> Unit = {},
    onStoryClick: () -> Unit = {},
    onCreatePostClick: () -> Unit = {},
    onOpenStoryPlayer: (Int) -> Unit = {},
    onOpenStoryUser: ((String) -> Unit)? = null,
    onCreateStory: () -> Unit = {},
    postUploadState: PostUploadState = PostUploadState(),
    storyUploadState: ir.coffevista.vista_native.features.stories.data.StoryUploadState = ir.coffevista.vista_native.features.stories.data.StoryUploadState(),
    onRetryUpload: () -> Unit = {},
    onCancelUpload: () -> Unit = {},
    onDismissUpload: () -> Unit = {},
    onUploadBannerDisplayed: (String?) -> Unit = {},
    onRetryStoryUpload: () -> Unit = {},
    onCancelStoryUpload: () -> Unit = {},
    onDismissStoryUpload: () -> Unit = {},
    selectedKind: FeedKind = FeedKind.Explore,
    onKindSelected: (FeedKind) -> Unit = {},
    visibleTabs: List<FeedTab> = listOf(FeedTab.Defaults.ForYou, FeedTab.Defaults.Following),
    availableTopics: List<FeedTab> = visibleTabs,
    selectedTabId: String = if (selectedKind == FeedKind.Following) FeedTab.Defaults.Following.id else FeedTab.Defaults.ForYou.id,
    tabStates: Map<String, FeedUiState> = emptyMap(),
    hasNewPostsBanner: Boolean = false,
    onTabSelected: ((String) -> Unit)? = null,
    onEnsureTabLoaded: ((String) -> Unit)? = null,
    onRefreshTab: ((String) -> Unit)? = null,
    onLoadMoreTab: ((String) -> Unit)? = null,
    onToggleTopicPinned: (String) -> Unit = {},
    onAddCustomHashtagTopic: (String) -> Unit = {},
    onMovePinnedTopic: (String, Int) -> Unit = { _, _ -> },
    aiAutoSortFeedTabs: Boolean = true,
    onToggleAiAutoSortFeedTabs: (Boolean) -> Unit = {},
    onDismissNewPostsBanner: () -> Unit = {},
    onScrolledPastTopChanged: (Boolean) -> Unit = {},
    onBarsVisibilityChange: (Boolean) -> Unit = {},
    homeTabClickFlow: SharedFlow<Unit>? = null,
    onTrackEvent: (String, String) -> Unit = { _, _ -> },
    onTrackPostEvent: (String, String, Long?) -> Unit = { id, ev, _ -> onTrackEvent(id, ev) },
    onTrackMusicPlay: (String, List<String>) -> Unit = { _, _ -> },
    autoplayMedia: Boolean = true,
    videoDataSaver: Boolean = false,
    autoplayPostMusic: Boolean = true,
    onFollowClick: (String) -> Unit = {},
) {
    val safeTabs = remember(visibleTabs) {
        visibleTabs.ifEmpty { listOf(FeedTab.Defaults.ForYou, FeedTab.Defaults.Following) }
    }
    val activeTabIndex = remember(safeTabs, selectedTabId) {
        safeTabs.indexOfFirst { it.id == selectedTabId }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = activeTabIndex) { safeTabs.size }
    val listStatesByTab = remember { androidx.compose.runtime.mutableStateMapOf<String, LazyListState>() }
    val fallbackListState = rememberLazyListState()
    val activeTab = safeTabs.getOrElse(pagerState.currentPage) { safeTabs.first() }
    val listState = listStatesByTab[activeTab.id] ?: fallbackListState

    LaunchedEffect(selectedTabId, safeTabs.size) {
        val idx = safeTabs.indexOfFirst { it.id == selectedTabId }
        if (idx >= 0 && pagerState.currentPage != idx) {
            pagerState.animateScrollToPage(idx)
        }
    }

    LaunchedEffect(pagerState, safeTabs) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { page ->
                val tab = safeTabs.getOrNull(page) ?: return@collect
                if (tab.id != selectedTabId) {
                    if (onTabSelected != null) {
                        onTabSelected(tab.id)
                    } else {
                        onKindSelected(tab.toLegacyFeedKind())
                    }
                }
                onEnsureTabLoaded?.invoke(tab.id)
            }
    }

    var isBarsVisible by rememberSaveable { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()
    var idleJob by remember { mutableStateOf<Job?>(null) }
    var fullscreenMedia by remember { mutableStateOf<Triple<List<String>, Int, Rect?>?>(null) }
    var showCustomizeTopicsSheet by remember { mutableStateOf(false) }
    val remoteConfig by SystemGateMonitor.remoteConfig.collectAsState()

    fun updateBarsVisibility(visible: Boolean) {
        if (isBarsVisible != visible) {
            isBarsVisible = visible
            onBarsVisibilityChange(visible)
        }
    }

    val homeTabFlow = homeTabClickFlow ?: LocalHomeTabClick.current
    LaunchedEffect(homeTabFlow) {
        homeTabFlow.collect {
            idleJob?.cancel()
            updateBarsVisibility(true)
            onDismissNewPostsBanner()
            coroutineScope.launch {
                val targetList = listStatesByTab[activeTab.id] ?: fallbackListState
                if (targetList.firstVisibleItemIndex > 10) {
                    targetList.scrollToItem(10)
                }
                targetList.animateScrollToItem(0)
            }
            if (onRefreshTab != null) {
                onRefreshTab(activeTab.id)
            } else {
                onRefresh()
            }
        }
    }

    val nestedScrollConnection = remember(activeTab.id, listState) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                if (delta < -4f) {
                    updateBarsVisibility(false)
                    idleJob?.cancel()
                    idleJob = coroutineScope.launch {
                        delay(1200)
                        updateBarsVisibility(true)
                    }
                } else if (delta > 4f) {
                    idleJob?.cancel()
                    updateBarsVisibility(true)
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(activeTab.id, listState) {
        var previousIndex = listState.firstVisibleItemIndex
        var previousOffset = listState.firstVisibleItemScrollOffset
        var previousScrolledPastTop = previousIndex > 1
        snapshotFlow {
            val idx = listState.firstVisibleItemIndex
            val off = listState.firstVisibleItemScrollOffset
            val scrollingFlag = if (listState.isScrollInProgress) (1L shl 62) else 0L
            scrollingFlag or ((idx.toLong() and 0x3FFF_FFFFL) shl 32) or (off.toLong() and 0xFFFF_FFFFL)
        }
            .distinctUntilChanged()
            .collect { packed ->
                val isScrolling = (packed and (1L shl 62)) != 0L
                val index = ((packed ushr 32) and 0x3FFF_FFFFL).toInt()
                val offset = (packed and 0xFFFF_FFFFL).toInt()
                val scrolledPastTop = index > 1
                if (scrolledPastTop != previousScrolledPastTop) {
                    previousScrolledPastTop = scrolledPastTop
                    onScrolledPastTopChanged(scrolledPastTop)
                }
                if (index == 0 && offset == 0) {
                    idleJob?.cancel()
                    updateBarsVisibility(true)
                } else if (isScrolling) {
                    val delta = if (index != previousIndex) {
                        (index - previousIndex) * 1000 + (offset - previousOffset)
                    } else {
                        offset - previousOffset
                    }

                    if (delta > 4) {
                        idleJob?.cancel()
                        updateBarsVisibility(false)
                        idleJob = coroutineScope.launch {
                            delay(1200)
                            updateBarsVisibility(true)
                        }
                    } else if (delta < -4) {
                        idleJob?.cancel()
                        updateBarsVisibility(true)
                    }
                }
                previousIndex = index
                previousOffset = offset
            }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val miniPlayerExtra = LocalMiniPlayerSlot.current.extraHeight
    val topHeaderHeight = statusBarTop + 54.dp + 50.dp + miniPlayerExtra
    val feedGlassState = rememberVistaGlassState()
    val shellGlassRegistrar = LocalVistaGlassSourceRegistrar.current
    DisposableEffect(shellGlassRegistrar, feedGlassState) {
        shellGlassRegistrar?.register(VISTA_GLASS_ROUTE_FEED_ROOT, feedGlassState)
        onDispose {
            shellGlassRegistrar?.unregister(VISTA_GLASS_ROUTE_FEED_ROOT, feedGlassState)
        }
    }
    VistaGlassScrollSync(feedGlassState, listState)
    val screenColors = rememberVistaScreenColors(useGroupedCanvas = false)
    val isDarkFeed = screenColors.isDark
    val activeStateForQueue = tabStates[activeTab.id] ?: uiState
    val feedMusicQueue = remember((activeStateForQueue as? FeedUiState.Content)?.posts) {
        (activeStateForQueue as? FeedUiState.Content)?.posts.orEmpty().mapNotNull { p ->
            val url = p.musicUrl?.trim().orEmpty()
            if (url.isEmpty() || isBackgroundMusicPost(url)) null
            else vistaPostMusicTrack(
                postId = p.id,
                musicUrl = url,
                title = resolveMusicTitle(p),
                artist = p.authorUsername?.takeIf { it.isNotBlank() } ?: p.authorFullName,
                artworkUrl = p.imageUrl,
                playlistTitle = "موسیقی پست‌ها",
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        CompositionLocalProvider(
            LocalVistaGlassState provides feedGlassState,
            LocalMusicPlaylist provides feedMusicQueue,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .vistaGlassSource(feedGlassState)
                    .background(MaterialTheme.colorScheme.background)
                    .nestedScroll(nestedScrollConnection),
            ) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    key = { page -> safeTabs[page].id },
                    modifier = Modifier.fillMaxSize(),
                ) { pageIndex ->
                    val tab = safeTabs[pageIndex]
                    val pageListState = rememberLazyListState()
                    androidx.compose.runtime.SideEffect {
                        listStatesByTab[tab.id] = pageListState
                    }
                    val isActivePage = pagerState.currentPage == pageIndex
                    LaunchedEffect(tab.id, isActivePage) {
                        if (isActivePage) {
                            onEnsureTabLoaded?.invoke(tab.id)
                        }
                    }

                    val pageState = tabStates[tab.id] ?: if (tab.id == selectedTabId) uiState else FeedUiState.Loading
                    val refreshAction = {
                        if (onRefreshTab != null) onRefreshTab(tab.id) else onRefresh()
                    }
                    val loadMoreAction = {
                        if (onLoadMoreTab != null) onLoadMoreTab(tab.id) else onLoadMore()
                    }

                    when (val state = pageState) {
                        FeedUiState.Loading -> FeedSkeletonList(topPadding = topHeaderHeight + 8.dp)
                        is FeedUiState.Error -> Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topHeaderHeight),
                        ) {
                            FeedInitialError(
                                message = state.message,
                                onRetry = refreshAction,
                            )
                        }
                        is FeedUiState.Content -> {
                            val pullToRefreshState = rememberPullToRefreshState()
                            val pageMusicTracks = remember(state.posts, tab.id) {
                                if (tab.mediaType != "music") emptyList()
                                else state.posts.mapNotNull { p ->
                                    val url = p.musicUrl?.trim().orEmpty()
                                    if (url.isEmpty() || isBackgroundMusicPost(url)) null
                                    else vistaPostMusicTrack(
                                        postId = p.id,
                                        musicUrl = url,
                                        title = resolveMusicTitle(p),
                                        artist = p.authorUsername?.takeIf { it.isNotBlank() } ?: p.authorFullName,
                                        artworkUrl = p.imageUrl,
                                        playlistTitle = tab.title,
                                    )
                                }
                            }
                            PullToRefreshBox(
                                isRefreshing = state.isRefreshing,
                                onRefresh = refreshAction,
                                state = pullToRefreshState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag(FeedTestTags.PullToRefresh),
                                indicator = {
                                    PullToRefreshDefaults.Indicator(
                                        state = pullToRefreshState,
                                        isRefreshing = state.isRefreshing,
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = topHeaderHeight),
                                    )
                                },
                            ) {
                                FeedContent(
                                    state = state,
                                    listState = pageListState,
                                    viewerUserId = viewerUserId,
                                    isViewerBlueTick = isViewerBlueTick,
                                    viewerHasPremiumEdit = viewerHasPremiumEdit,
                                    onPremiumPrompt = onPremiumPrompt,
                                    selectedKind = tab.toLegacyFeedKind(),
                                    onLoadMore = loadMoreAction,
                                    onPostClick = onPostClick,
                                    onVideoClick = onVideoClick,
                                    onMediaWithBoundsClick = { imgs, idx, bounds -> fullscreenMedia = Triple(imgs, idx, bounds) },
                                    onAuthorClick = onAuthorClick,
                                    onLikeClick = onLikeClick,
                                    onSaveClick = onSaveClick,
                                    onCommentClick = onCommentClick,
                                    onShareClick = onShareClick,
                                    onAiAnalyzeClick = onAiAnalyzeClick,
                                    onEditPost = onEditPost,
                                    onDeletePost = onDeletePost,
                                    onReportPost = onReportPost,
                                    onNotInterested = onNotInterested,
                                    onVisibilityChange = onVisibilityChange,
                                    onHashtagClick = onHashtagClick,
                                    onMentionClick = onMentionClick,
                                    onLocationClick = onLocationClick,
                                    onAppealClick = onAppealClick,
                                    onTrackEvent = onTrackEvent,
                                    onTrackPostEvent = onTrackPostEvent,
                                    onTrackMusicPlay = onTrackMusicPlay,
                                    autoplayMedia = autoplayMedia && isActivePage,
                                    videoDataSaver = videoDataSaver,
                                    autoplayPostMusic = autoplayPostMusic && isActivePage,
                                    onFollowClick = onFollowClick,
                                    topPadding = topHeaderHeight,
                                    topHeaderItem = {
                                        if (tab.id == FeedTab.Defaults.ForYou.id) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                remoteConfig?.feedBanner?.let { banner ->
                                                    VistaRemoteFeedBannerCard(banner = banner)
                                                }
                                                FeedStoryUploadBanner(
                                                    uploadState = storyUploadState,
                                                    onRetry = onRetryStoryUpload,
                                                    onCancel = onCancelStoryUpload,
                                                    onDismiss = onDismissStoryUpload,
                                                )
                                                ir.coffevista.vista_native.features.stories.ui.tray.StoryTray(
                                                    storyUsers = storyUsers,
                                                    currentUserId = viewerUserId.orEmpty(),
                                                    currentUserAvatar = currentUserAvatar,
                                                    onOpenStoryPlayer = onOpenStoryPlayer,
                                                    onOpenStoryUser = onOpenStoryUser,
                                                    onCreateStory = onCreateStory,
                                                    isStoryUploading = storyUploadState.isUploading,
                                                    storyUploadProgress = storyUploadState.progress,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(115.dp),
                                                )
                                                HorizontalDivider(
                                                    thickness = 0.5.dp,
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                                )
                                            }
                                        } else if (tab.mediaType == "music" && pageMusicTracks.isNotEmpty()) {
                                            FeedMusicTabPlaylistBar(
                                                trackCount = pageMusicTracks.size,
                                                accentColor = parseTopicColor(tab.accentHex, Color(0xFFA855F7)),
                                                onPlayAll = {
                                                    pageMusicTracks.firstOrNull()?.let { first ->
                                                        VistaAudioPlayer.play(first, pageMusicTracks)
                                                    }
                                                },
                                            )
                                        }
                                    },
                                    postUploadBannerItem = {
                                        FeedPostUploadBanner(
                                            uploadState = postUploadState,
                                            onRetry = onRetryUpload,
                                            onCancel = onCancelUpload,
                                            onDismiss = onDismissUpload,
                                            onBannerDisplayed = onUploadBannerDisplayed,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = hasNewPostsBanner,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = topHeaderHeight + 10.dp),
        ) {
            Surface(
                onClick = {
                    onDismissNewPostsBanner()
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                },
                shape = CircleShape,
                color = VistaBrandColors.ViuBlueDeep,
                shadowElevation = 6.dp,
                modifier = Modifier.vistaPressScale(pressedScale = 0.94f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "پست‌های جدید",
                        fontFamily = VistaFontFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }

        CompositionLocalProvider(LocalVistaGlassState provides feedGlassState) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isBarsVisible,
                enter = scaleIn(animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy)) + fadeIn(),
                exit = scaleOut(animationSpec = tween(200)) + fadeOut(),
                modifier = Modifier.align(AbsoluteAlignment.BottomRight),
            ) {
                VistaFloatingActionButton(
                    onClick = onCreatePostClick,
                    contentDescription = "ارسال پست جدید",
                ) {
                    Icon(
                        imageVector = Icons.Filled.PostAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isBarsVisible,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ) + fadeIn(animationSpec = tween(200)),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = tween(250),
            ) + fadeOut(animationSpec = tween(150)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(topHeaderHeight + 26.dp)
                        .vistaGlassHalo(
                            state = feedGlassState,
                            isDark = isDarkFeed,
                            tint = MaterialTheme.colorScheme.background,
                            blurRadius = 26.dp,
                            startOffsetFraction = 0f,
                            maxAlpha = 0.94f,
                            fromTop = true,
                        ),
                )
                ir.coffevista.vista_native.core.designsystem.component.VistaAppBarAmbientOverlay(
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                ) {
                    FeedAppBar(
                        onNotificationClick = onNotificationClick,
                        onCustomizeTopicsClick = { showCustomizeTopicsSheet = true },
                        unreadNotificationCount = unreadNotificationCount,
                        ornament = remoteConfig?.brandOrnament ?: RemoteBrandOrnament(),
                        glassState = feedGlassState,
                        isDark = isDarkFeed,
                    )
                    FeedTopicsTabBar(
                        tabs = safeTabs,
                        selectedTabId = activeTab.id,
                        glassState = feedGlassState,
                        isDark = isDarkFeed,
                        onTabSelected = { tab ->
                            updateBarsVisibility(true)
                            if (onTabSelected != null) {
                                onTabSelected(tab.id)
                            } else {
                                onKindSelected(tab.toLegacyFeedKind())
                                coroutineScope.launch {
                                    val targetIdx = safeTabs.indexOfFirst { it.id == tab.id }
                                    if (targetIdx >= 0 && pagerState.currentPage != targetIdx) {
                                        pagerState.animateScrollToPage(targetIdx)
                                    }
                                }
                            }
                        },
                        onCustomizeClick = { showCustomizeTopicsSheet = true },
                    )
                    VistaMiniPlayerHost(glassState = feedGlassState)
                }
            }
        }

        if (showCustomizeTopicsSheet) {
            CustomizeFeedTopicsBottomSheet(
                availableTopics = availableTopics,
                visibleTabs = safeTabs,
                aiAutoSortEnabled = aiAutoSortFeedTabs,
                onToggleAiAutoSort = onToggleAiAutoSortFeedTabs,
                onTogglePin = onToggleTopicPinned,
                onMovePinned = onMovePinnedTopic,
                onAddHashtag = onAddCustomHashtagTopic,
                onDismiss = { showCustomizeTopicsSheet = false },
            )
        }

        fullscreenMedia?.let { (images, initialIndex, sourceBounds) ->
            ir.coffevista.vista_native.features.feed.ui.components.VistaFullscreenImageViewer(
                images = images,
                initialIndex = initialIndex,
                sourceBounds = sourceBounds,
                onDismiss = { fullscreenMedia = null },
            )
        }
    }
}

@Composable
private fun FeedAppBar(
    onNotificationClick: () -> Unit,
    onCustomizeTopicsClick: () -> Unit,
    unreadNotificationCount: Int = 0,
    ornament: RemoteBrandOrnament = RemoteBrandOrnament(),
    glassState: ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState,
    isDark: Boolean,
) {
    val logoId = if (isDark) {
        DesignSystemR.drawable.vista_auth_logo_dark
    } else {
        DesignSystemR.drawable.vista_auth_logo_light
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .padding(horizontal = 12.dp)
            .testTag(FeedTestTags.AppBar),
        contentAlignment = Alignment.Center,
    ) {
        VistaGlassCircleAction(
            glassState = glassState,
            isDark = isDark,
            onClick = onCustomizeTopicsClick,
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "تنظیم موضوعات فید",
                modifier = Modifier.size(19.dp),
            )
        }
        VistaBrandedFeedLogo(
            dark = isDark,
            defaultLogoRes = logoId,
            ornament = ornament,
        )
        VistaGlassCircleAction(
            glassState = glassState,
            isDark = isDark,
            onClick = onNotificationClick,
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            NotificationBell(
                unreadCount = unreadNotificationCount,
                onClick = null,
            )
        }
    }
}

@Composable
private fun FeedTopicsTabBar(
    tabs: List<FeedTab>,
    selectedTabId: String,
    glassState: ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState,
    isDark: Boolean,
    onTabSelected: (FeedTab) -> Unit,
    onCustomizeClick: () -> Unit,
) {
    val rowState = rememberLazyListState()
    val selectedIndex = remember(tabs, selectedTabId) {
        tabs.indexOfFirst { it.id == selectedTabId }.coerceAtLeast(0)
    }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex in tabs.indices) {
            rowState.animateScrollToItem((selectedIndex - 1).coerceAtLeast(0))
        }
    }

    LazyRow(
        state = rowState,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .testTag(FeedTestTags.Tabs),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(tabs, key = { it.id }) { tab ->
            val selected = tab.id == selectedTabId
            val accent = parseTopicColor(tab.accentHex, VistaBrandColors.ViuBlue)
            val pillTint by animateColorAsState(
                targetValue = when {
                    selected -> accent
                    isDark -> Color(0xFF171B22)
                    else -> Color.White
                },
                animationSpec = spring(stiffness = 520f, dampingRatio = 0.85f),
                label = "feed-topic-pill",
            )
            val textColor by animateColorAsState(
                targetValue = when {
                    selected && isDark -> Color.White
                    selected -> accent
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "feed-topic-fg",
            )
            val legacyTag = when (tab.id) {
                FeedTab.Defaults.ForYou.id -> FeedTestTags.tab(FeedKind.Explore)
                FeedTab.Defaults.Following.id -> FeedTestTags.tab(FeedKind.Following)
                else -> "feed-tab-${tab.id}"
            }
            val icon = feedTopicIcon(tab.icon, tab.kind)
            Row(
                modifier = Modifier
                    .vistaPressScale(pressedScale = 0.94f)
                    .vistaGlass(
                        state = glassState,
                        shape = CircleShape,
                        tint = pillTint,
                        isDark = isDark,
                        blurRadius = VistaGlassTokens.PillBlur,
                        tintAlphaOverride = if (selected) {
                            if (isDark) 0.24f else 0.14f
                        } else {
                            0.56f
                        },
                        rimWidth = if (selected) 1.dp else 0.55.dp,
                        shadowElevation = if (selected) 3.dp else 1.dp,
                    )
                    .border(
                        width = if (selected) 1.dp else 0.dp,
                        color = if (selected) accent.copy(alpha = if (isDark) 0.65f else 0.45f) else Color.Transparent,
                        shape = CircleShape,
                    )
                    .clip(CircleShape)
                    .clickable { onTabSelected(tab) }
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .testTag(legacyTag),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = tab.title,
                    fontFamily = VistaFontFamily,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                )
                if (tab.isChallenge || tab.badgeText.isNotBlank()) {
                    val badgeLabel = tab.badgeText.ifBlank { "چالش" }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (isDark) 0.28f else 0.16f))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = badgeLabel,
                            fontFamily = VistaFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected && isDark) Color.White else accent,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        item(key = "customize-topics-chip") {
            VistaGlassCircleAction(
                glassState = glassState,
                isDark = isDark,
                onClick = onCustomizeClick,
                modifier = Modifier.size(34.dp),
            ) {
                Text(
                    text = "+",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FeedMusicTabPlaylistBar(
    trackCount: Int,
    accentColor: Color,
    onPlayAll: () -> Unit,
) {
    val colors = rememberVistaScreenColors(useGroupedCanvas = false)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = accentColor.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, accentColor.copy(alpha = 0.32f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column {
                    Text(
                        text = "پلی‌لیست موزیک‌های فید",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "$trackCount قطعه آماده پخش",
                        fontFamily = VistaFontFamily,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                onClick = onPlayAll,
                shape = CircleShape,
                color = accentColor,
                modifier = Modifier.vistaPressScale(pressedScale = 0.94f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "پخش همه",
                        fontFamily = VistaFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomizeFeedTopicsBottomSheet(
    availableTopics: List<FeedTab>,
    visibleTabs: List<FeedTab>,
    aiAutoSortEnabled: Boolean = true,
    onToggleAiAutoSort: (Boolean) -> Unit = {},
    onTogglePin: (String) -> Unit,
    onMovePinned: (String, Int) -> Unit,
    onAddHashtag: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val screenColors = rememberVistaScreenColors()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var customTagText by remember { mutableStateOf("") }
    val pinnedIds = remember(visibleTabs) { visibleTabs.mapTo(mutableSetOf()) { it.id } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = screenColors.card,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "موضوعات فید شما",
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                )
                androidx.compose.material3.IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "بستن")
                }
            }
            Text(
                text = "تب‌های مورد علاقه را پین کنید تا با یک سوایپ بین آن‌ها جابه‌جا شوید.",
                fontFamily = VistaFontFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VistaBrandColors.ViuBlue.copy(alpha = if (aiAutoSortEnabled) 0.10f else 0.04f),
                border = androidx.compose.foundation.BorderStroke(
                    0.8.dp,
                    VistaBrandColors.ViuBlue.copy(alpha = if (aiAutoSortEnabled) 0.35f else 0.16f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(VistaBrandColors.ViuBlue.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VistaIcons.VistaAi,
                            contentDescription = null,
                            tint = VistaBrandColors.ViuBlue,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مرتب‌سازی هوشمند با Vista AI",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                        )
                        Text(
                            text = "چیدمان خودکار تب‌ها بر اساس علایق شما (چالش‌ها ثابت می‌مانند)",
                            fontFamily = VistaFontFamily,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    VistaSwitch(
                        checked = aiAutoSortEnabled,
                        onCheckedChange = onToggleAiAutoSort,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = customTagText,
                    onValueChange = { customTagText = it },
                    placeholder = { Text("افزودن هشتگ دلخواه (#پادکست)", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                )
                androidx.compose.material3.Button(
                    onClick = {
                        if (customTagText.isNotBlank()) {
                            onAddHashtag(customTagText)
                            customTagText = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("افزودن", fontFamily = VistaFontFamily, fontSize = 12.sp)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(availableTopics, key = { it.id }) { topic ->
                    val isCore = topic.id == FeedTab.Defaults.ForYou.id || topic.id == FeedTab.Defaults.Following.id
                    val isPinned = isCore || topic.id in pinnedIds
                    val accent = parseTopicColor(topic.accentHex, VistaBrandColors.ViuBlue)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isPinned) accent.copy(alpha = 0.08f) else screenColors.canvas.copy(alpha = 0.65f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.75.dp,
                            if (isPinned) accent.copy(alpha = 0.35f) else screenColors.cardBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = feedTopicIcon(topic.icon, topic.kind) ?: Icons.Rounded.Tag,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = topic.title,
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    )
                                    if (topic.isChallenge || topic.badgeText.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.18f))
                                                .padding(horizontal = 6.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                text = topic.badgeText.ifBlank { "چالش" },
                                                fontFamily = VistaFontFamily,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accent,
                                            )
                                        }
                                    }
                                }
                                val subtitle = topic.aiReason.takeIf { it.isNotBlank() }
                                    ?: topic.tags.take(3).takeIf { it.isNotEmpty() }?.joinToString(" • ") { "#$it" }
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (isCore) {
                                Text(
                                    text = "ثابت",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                if (isPinned) {
                                    androidx.compose.material3.IconButton(
                                        onClick = { onMovePinned(topic.id, -1) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "بالا", modifier = Modifier.size(16.dp))
                                    }
                                    androidx.compose.material3.IconButton(
                                        onClick = { onMovePinned(topic.id, 1) },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "پایین", modifier = Modifier.size(16.dp))
                                    }
                                }
                                VistaSwitch(
                                    checked = isPinned,
                                    onCheckedChange = { onTogglePin(topic.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val FEED_PREFETCH_AHEAD_COUNT = 6
private const val FEED_PREFETCH_CACHE_CAP = 250
private val NON_POST_ITEM_KEYS = setOf(
    "story-tray",
    "offline-banner",
    "post-upload-banner",
    "empty",
    "append-loading",
    "append-error",
    "end-reached",
)
private val HASHTAG_MENTION_REGEX = Regex("""(?<![^\s\n])@([\u0600-\u06FF\w_]+)|#([\u0600-\u06FF\w_]+)""")

private fun feedTopicIcon(iconKey: String, kind: String): androidx.compose.ui.graphics.vector.ImageVector? =
    when (iconKey.trim().lowercase()) {
        "sparkles", "ai", "vista_ai" -> VistaIcons.VistaAi
        "people" -> Icons.Rounded.People
        "music_note" -> Icons.Rounded.MusicNote
        "play_circle" -> Icons.Rounded.PlayCircle
        "movie" -> Icons.Rounded.Movie
        "memory" -> Icons.Rounded.Memory
        "sports_esports" -> Icons.Rounded.SportsEsports
        "sports_soccer" -> Icons.Rounded.SportsSoccer
        "palette" -> Icons.Rounded.Palette
        "tag" -> Icons.Rounded.Tag
        else -> when (kind) {
            "for_you" -> VistaIcons.VistaAi
            "following" -> Icons.Rounded.People
            "media" -> Icons.Rounded.PlayCircle
            "tag" -> Icons.Rounded.Tag
            else -> null
        }
    }

private fun parseTopicColor(hex: String?, fallback: Color): Color {
    val clean = hex?.trim()?.removePrefix("#").orEmpty()
    if (clean.length != 6 && clean.length != 8) return fallback
    val value = clean.toLongOrNull(16) ?: return fallback
    val argb = if (clean.length == 6) (0xFF000000L or value) else value
    return Color(argb.toInt())
}

@Composable
internal fun FeedContent(
    state: FeedUiState.Content,
    viewerUserId: String? = null,
    isViewerBlueTick: Boolean = false,
    viewerHasPremiumEdit: Boolean = false,
    onPremiumPrompt: (String) -> Unit = {},
    onLoadMore: () -> Unit,
    onPostClick: (String) -> Unit,
    onVideoClick: (String) -> Unit = onPostClick,
    onMediaClick: ((List<String>, Int) -> Unit)? = null,
    onMediaWithBoundsClick: ((List<String>, Int, Rect?) -> Unit)? = null,
    onAuthorClick: (String) -> Unit,
    onLikeClick: (String, Boolean, Long) -> Unit,
    onSaveClick: (String, Boolean) -> Unit,
    onCommentClick: (String) -> Unit,
    onShareClick: (FeedPost) -> Unit,
    onAiAnalyzeClick: (FeedPost) -> Unit = {},
    onEditPost: (FeedPost) -> Unit = {},
    onDeletePost: (String) -> Unit,
    onReportPost: (FeedPost) -> Unit,
    onNotInterested: (String) -> Unit,
    onVisibilityChange: (FeedPost, Boolean?, Boolean?) -> Unit,
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
    onAppealClick: (String) -> Unit = {},
    selectedKind: FeedKind = FeedKind.Explore,
    listState: LazyListState = rememberLazyListState(),
    onTrackEvent: (String, String) -> Unit = { _, _ -> },
    onTrackPostEvent: (String, String, Long?) -> Unit = { id, ev, _ -> onTrackEvent(id, ev) },
    onTrackMusicPlay: (String, List<String>) -> Unit = { _, _ -> },
    autoplayMedia: Boolean = true,
    videoDataSaver: Boolean = false,
    autoplayPostMusic: Boolean = true,
    onFollowClick: (String) -> Unit = {},
    topPadding: androidx.compose.ui.unit.Dp = 8.dp,
    topHeaderItem: (@Composable () -> Unit)? = null,
    postUploadBannerItem: (@Composable () -> Unit)? = null,
) {
    val navigationBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val viewedPostIds = remember { mutableSetOf<String>() }
    val engagedPostIds = remember { mutableSetOf<String>() }
    val postVisibilityStartTimes = remember { mutableMapOf<String, Long>() }

    LaunchedEffect(state.posts) {
        for (p in state.posts) {
            if (p.isLiked || p.isSaved) {
                engagedPostIds.add(p.id)
            }
        }
    }

    val context = LocalContext.current
    val backgroundMusicPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }
    DisposableEffect(backgroundMusicPlayer) {
        onDispose {
            backgroundMusicPlayer.stop()
            backgroundMusicPlayer.release()
        }
    }

    var activeMusicPostId by remember { mutableStateOf<String?>(null) }
    val globalAudioState by VistaAudioPlayer.state.collectAsState()
    val postsById = remember(state.posts) { state.posts.associateBy(FeedPost::id) }

    // Smart Coil prefetching: warm upcoming media & avatars ahead of fast scrolling.
    val prefetchedUrls = remember { HashSet<String>() }
    val imageLoader = remember(context) { context.imageLoader }
    LaunchedEffect(listState, state.posts) {
        if (state.posts.isEmpty()) return@LaunchedEffect
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        }
            .distinctUntilChanged()
            .collect { lastVisibleIdx ->
                if (prefetchedUrls.size > FEED_PREFETCH_CACHE_CAP) {
                    prefetchedUrls.clear()
                }
                val startIdx = (lastVisibleIdx - 1).coerceAtLeast(0)
                val endIdx = (lastVisibleIdx + FEED_PREFETCH_AHEAD_COUNT).coerceAtMost(state.posts.lastIndex)
                for (i in startIdx..endIdx) {
                    val post = state.posts[i]
                    val mediaUrl = post.videoThumbnailUrl ?: post.primaryImageUrl
                    if (!mediaUrl.isNullOrBlank() && prefetchedUrls.add(mediaUrl)) {
                        imageLoader.enqueue(
                            ImageRequest.Builder(context)
                                .data(mediaUrl)
                                .build(),
                        )
                    }
                    val avatarUrl = post.authorAvatarUrl
                    if (!avatarUrl.isNullOrBlank() && prefetchedUrls.add(avatarUrl)) {
                        imageLoader.enqueue(
                            ImageRequest.Builder(context)
                                .data(avatarUrl)
                                .build(),
                        )
                    }
                }
            }
    }

    LaunchedEffect(listState, postsById, autoplayPostMusic, globalAudioState.isPlaying) {
        if (!autoplayPostMusic || globalAudioState.isPlaying) {
            activeMusicPostId = null
            if (backgroundMusicPlayer.isPlaying) {
                backgroundMusicPlayer.pause()
            }
            return@LaunchedEffect
        }
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val visibleItems = layoutInfo.visibleItemsInfo
            var bestKey: String? = null
            var bestDist = Int.MAX_VALUE
            for (i in visibleItems.indices) {
                val item = visibleItems[i]
                val key = item.key as? String ?: continue
                if (key in NON_POST_ITEM_KEYS) continue
                val dist = kotlin.math.abs((item.offset + item.size / 2) - viewportCenter)
                if (dist < bestDist) {
                    bestDist = dist
                    bestKey = key
                }
            }
            bestKey
        }
            .distinctUntilChanged()
            .collect { centerPostId ->
                val post = centerPostId?.let(postsById::get)
                val musicUrl = post?.musicUrl?.trim()
                if (!musicUrl.isNullOrBlank() && isBackgroundMusicPost(musicUrl)) {
                    if (activeMusicPostId != centerPostId) {
                        activeMusicPostId = centerPostId
                        onTrackMusicPlay(post.id, post.tags)
                        val range = resolveMusicRange(musicUrl)
                        val startMs = if (post.musicStartMs > 0) post.musicStartMs else range.first
                        val endMs = post.musicEndMs ?: range.second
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
                        backgroundMusicPlayer.setMediaItem(mediaItem)
                        backgroundMusicPlayer.prepare()
                        backgroundMusicPlayer.playWhenReady = true
                    }
                } else {
                    if (activeMusicPostId != null) {
                        activeMusicPostId = null
                        backgroundMusicPlayer.pause()
                    }
                }
            }
    }

    LaunchedEffect(listState, state.posts) {
        val activeJobs = mutableMapOf<String, Job>()
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val viewportStart = layoutInfo.viewportStartOffset
            val viewportEnd = layoutInfo.viewportEndOffset
            val visibleItems = layoutInfo.visibleItemsInfo
            buildSet(visibleItems.size) {
                for (i in visibleItems.indices) {
                    val itemInfo = visibleItems[i]
                    val postId = itemInfo.key as? String ?: continue
                    if (postId in NON_POST_ITEM_KEYS) continue
                    val itemTop = itemInfo.offset
                    val itemBottom = itemTop + itemInfo.size
                    val visibleTop = maxOf(viewportStart, itemTop)
                    val visibleBottom = minOf(viewportEnd, itemBottom)
                    val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)
                    val fraction = if (itemInfo.size > 0) visibleHeight.toFloat() / itemInfo.size else 0f
                    if (fraction >= 0.60f) add(postId)
                }
            }
        }
            .distinctUntilChanged()
            .collect { currentlyVisibleIds ->
            val now = System.currentTimeMillis()

            val leftIds = if (postVisibilityStartTimes.isEmpty()) {
                emptyList()
            } else {
                postVisibilityStartTimes.keys.filter { it !in currentlyVisibleIds }
            }
            for (leftId in leftIds) {
                activeJobs[leftId]?.cancel()
                activeJobs.remove(leftId)
                val startTime = postVisibilityStartTimes.remove(leftId)
                if (startTime != null) {
                    val dwellTime = now - startTime
                    if (dwellTime >= 1500L) {
                        onTrackPostEvent(leftId, "dwell", dwellTime)
                    } else if (dwellTime in 180L..1499L && leftId !in engagedPostIds) {
                        onTrackPostEvent(leftId, "skip", dwellTime)
                    }
                }
            }

            for (visibleId in currentlyVisibleIds) {
                if (!postVisibilityStartTimes.containsKey(visibleId)) {
                    postVisibilityStartTimes[visibleId] = now
                }
                if (!viewedPostIds.contains(visibleId) && !activeJobs.containsKey(visibleId)) {
                    activeJobs[visibleId] = launch {
                        delay(800L)
                        viewedPostIds.add(visibleId)
                        onTrackPostEvent(visibleId, "view", null)
                    }
                }
            }
        }
    }

    LaunchedEffect(listState, state.posts.size, state.hasMore) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            state.posts.isNotEmpty() &&
                state.hasMore &&
                lastVisibleItem >= totalItems - 4
        }
            .distinctUntilChanged()
            .filter { it }
            .collect { onLoadMore() }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag(FeedTestTags.List),
        contentPadding = PaddingValues(top = topPadding, bottom = 110.dp + navigationBarInset),
    ) {
        if (topHeaderItem != null) {
            item(key = "story-tray") {
                topHeaderItem()
            }
        }
        if (state.isOffline || state.isStale) {
            item(key = "offline-banner") {
                OfflineBanner()
            }
        }
        if (postUploadBannerItem != null) {
            item(key = "post-upload-banner") {
                postUploadBannerItem()
            }
        }
        items(state.posts, key = { it.id }) { post ->
            VistaFeedPostCard(
                post = post,
                isOwnPost = !viewerUserId.isNullOrBlank() && post.userId.equals(viewerUserId, ignoreCase = true),
                isBlueTick = isViewerBlueTick,
                hasPremiumEdit = viewerHasPremiumEdit,
                autoplayVideo = autoplayMedia,
                videoDataSaver = videoDataSaver,
                showFollowState = selectedKind == FeedKind.Explore,
                onFollowClick = onFollowClick,
                onPostClick = {
                    engagedPostIds.add(post.id)
                    onPostClick(post.id)
                },
                onVideoClick = {
                    engagedPostIds.add(post.id)
                    onVideoClick(post.id)
                },
                onMediaClick = onMediaClick,
                onMediaWithBoundsClick = onMediaWithBoundsClick,
                onAuthorClick = {
                    engagedPostIds.add(post.id)
                    onAuthorClick(post.userId)
                },
                onLikeClick = { id, liked, count ->
                    engagedPostIds.add(id)
                    onLikeClick(id, liked, count)
                },
                onSaveClick = { id, saved ->
                    engagedPostIds.add(id)
                    onSaveClick(id, saved)
                },
                onCommentClick = {
                    engagedPostIds.add(post.id)
                    onCommentClick(post.id)
                },
                onShareClick = {
                    engagedPostIds.add(post.id)
                    onShareClick(post)
                },
                onAiAnalyzeClick = {
                    engagedPostIds.add(post.id)
                    onAiAnalyzeClick(post)
                },
                onEditPost = { onEditPost(post) },
                onDeletePost = { onDeletePost(post.id) },
                onReportPost = { onReportPost(post) },
                onNotInterested = {
                    engagedPostIds.add(post.id)
                    onNotInterested(post.id)
                },
                onVisibilityChange = { hideLike, hideComment -> onVisibilityChange(post, hideLike, hideComment) },
                onPremiumPrompt = onPremiumPrompt,
                onHashtagClick = onHashtagClick,
                onMentionClick = onMentionClick,
                onLocationClick = onLocationClick,
                onAppealClick = onAppealClick,
            )
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
        if (state.posts.isEmpty() && !state.isRefreshing) {
            item(key = "empty") {
                FeedEmptyState()
            }
        }
        if (state.isAppending) {
            item(key = "append-loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .size(24.dp)
                            .testTag(FeedTestTags.Appending),
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
        state.appendError?.let { message ->
            item(key = "append-error") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.testTag(FeedTestTags.AppendError),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                    )
                    Text(
                        text = "تلاش دوباره",
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clickable(onClick = onLoadMore),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }
            }
        }
        if (!state.hasMore && state.posts.isNotEmpty()) {
            item(key = "end-reached") {
                Text(
                    text = "همهٔ پست‌ها نمایش داده شد",
                    modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(FeedTestTags.EndReached),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }
}


@Composable
fun VistaFeedPostCard(
    post: FeedPost,
    isOwnPost: Boolean = false,
    isBlueTick: Boolean = false,
    hasPremiumEdit: Boolean = false,
    verticalMenu: Boolean = false,
    onPostClick: () -> Unit,
    onVideoClick: (() -> Unit)? = null,
    onMediaClick: ((List<String>, Int) -> Unit)? = null,
    onMediaWithBoundsClick: ((List<String>, Int, Rect?) -> Unit)? = null,
    onAuthorClick: () -> Unit,
    onLikeClick: (String, Boolean, Long) -> Unit = { _, _, _ -> },
    onSaveClick: (String, Boolean) -> Unit = { _, _ -> },
    onCommentClick: (String) -> Unit = {},
    onShareClick: () -> Unit = {},
    onAiAnalyzeClick: () -> Unit = {},
    onStartSprintClick: (() -> Unit)? = null,
    onEditPost: () -> Unit = {},
    onDeletePost: () -> Unit = {},
    onReportPost: () -> Unit = {},
    onNotInterested: () -> Unit = {},
    onVisibilityChange: (Boolean?, Boolean?) -> Unit = { _, _ -> },
    onPremiumPrompt: (String) -> Unit = {},
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
    onAppealClick: (String) -> Unit = {},
    showFollowState: Boolean = false,
    onFollowClick: (String) -> Unit = {},
    autoplayVideo: Boolean = true,
    videoDataSaver: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(post.id) { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .clickable(onClick = onPostClick)
            .testTag(FeedTestTags.post(post.id)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.clickable(onClick = onAuthorClick)) {
                    PostAvatar(post)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier
                            .clickable(onClick = onAuthorClick)
                            .testTag(FeedTestTags.author(post.userId)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VistaEmojiText(
                            text = post.authorUsername?.takeIf { it.isNotBlank() } ?: post.authorFullName,
                            modifier = Modifier.weight(1.2f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        if (post.authorIsVerified) {
                            VerifiedMark(
                                modifier = Modifier.padding(start = 4.dp),
                                verificationType = post.authorVerificationType,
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
                                timeLabel = relativeTime(post.createdAt),
                                musicTitle = resolveMusicTitle(post),
                                musicUrl = post.musicUrl,
                                modifier = Modifier.weight(1f, fill = false),
                                badgeColor = MaterialTheme.vistaColors.viuBlue,
                            )
                        } else {
                            Text(
                                text = relativeTime(post.createdAt),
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
            val isAuthorFollowed = post.authorFollowStatus?.equals("following", ignoreCase = true) == true
            val followState = post.authorFollowStatus?.lowercase()
            if (!isOwnPost && showFollowState && !isAuthorFollowed) {
                Surface(
                    onClick = { onFollowClick(post.userId) },
                    modifier = Modifier
                        .width(112.dp)
                        .height(28.dp)
                        .testTag(FeedTestTags.follow(post.id)),
                    shape = RoundedCornerShape(14.dp),
                    color = if (followState == "requested") {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (followState == "requested") {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                ) {
                    ScaleDownSingleLineText(
                        text = if (followState == "requested") {
                            "در انتظار تأیید"
                        } else {
                            "دنبال کردن"
                        },
                    )
                }
            }
        }

        PostModerationBanner(
            post = post,
            isOwner = isOwnPost,
            onAppealClick = onAppealClick,
            modifier = Modifier.padding(horizontal = 16.dp),
        )

        post.content?.takeIf(String::isNotBlank)?.let { caption ->
            HashtagMentionCaption(
                text = caption,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .then(if (verticalMenu) Modifier.testTag(PostDetailTestTags.Caption) else Modifier),
                style = TextStyle(
                    fontSize = 15.sp,
                    lineHeight = 21.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                maxLines = if (expanded) Int.MAX_VALUE else 6,
                overflow = TextOverflow.Ellipsis,
                onHashtagClick = onHashtagClick,
                onMentionClick = onMentionClick,
                onPostClick = onPostClick,
            )
            if (!expanded && caption.length > 180) {
                Text(
                    text = "بیشتر",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp).clickable { expanded = true },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        PostMedia(
            post = post,
            onMediaClick = onMediaClick,
            onMediaWithBoundsClick = onMediaWithBoundsClick,
            autoplayVideo = autoplayVideo,
            videoDataSaver = videoDataSaver,
            onClick = {
                if (!post.videoUrl.isNullOrBlank() && onVideoClick != null) {
                    onVideoClick()
                } else {
                    onPostClick()
                }
            },
            onDoubleTap = {
                if (!post.isLiked) {
                    onLikeClick(post.id, post.isLiked, post.likeCount)
                }
            },
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .then(if (verticalMenu) Modifier.testTag(PostDetailTestTags.Media) else Modifier),
        )
        PostMusicBubble(post)
        Spacer(Modifier.height(4.dp))
        PostActionRow(
            post = post,
            onPostClick = onPostClick,
            onLikeClick = { onLikeClick(post.id, post.isLiked, post.likeCount) },
            onSaveClick = { onSaveClick(post.id, post.isSaved) },
            onCommentClick = { onCommentClick(post.id) },
            onShareClick = onShareClick,
            onAiAnalyzeClick = onAiAnalyzeClick,
            onStartSprintClick = onStartSprintClick,
            onEditPost = onEditPost,
            onDeletePost = onDeletePost,
            onReportPost = onReportPost,
            onNotInterested = onNotInterested,
            onVisibilityChange = onVisibilityChange,
            onPremiumPrompt = onPremiumPrompt,
            isOwnPost = isOwnPost,
            isBlueTick = isBlueTick,
            hasPremiumEdit = hasPremiumEdit,
            verticalMenu = verticalMenu,
        )
    }
}

/** Mirrors Flutter's FittedBox(scaleDown): normal 12sp unless the fixed CTA cannot contain it. */
@Composable
private fun ScaleDownSingleLineText(text: String) {
    BoxWithConstraints(contentAlignment = Alignment.Center) {
        val style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold)
        val measurer = rememberTextMeasurer()
        val measured = measurer.measure(text = text, style = style, maxLines = 1)
        val density = LocalDensity.current
        val scale = with(density) {
            minOf(
                1f,
                maxWidth.toPx() / measured.size.width.coerceAtLeast(1),
                maxHeight.toPx() / measured.size.height.coerceAtLeast(1),
            )
        }
        Text(
            text = text,
            style = style,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentSize(unbounded = true)
                .graphicsLayer(scaleX = scale, scaleY = scale),
        )
    }
}

@Composable
private fun PostAvatar(post: FeedPost) {
    val modifier = Modifier
        .size(44.dp)
        .clip(CircleShape)
    if (!post.authorAvatarUrl.isNullOrBlank()) {
        AsyncImage(
            model = post.authorAvatarUrl,
            contentDescription = "تصویر نمایه ${post.authorFullName}",
            modifier = modifier,
            placeholder = painterResource(DesignSystemR.drawable.vista_default_avatar),
            error = painterResource(DesignSystemR.drawable.vista_default_avatar),
            contentScale = ContentScale.Crop,
        )
    } else {
        Image(
            painter = painterResource(DesignSystemR.drawable.vista_default_avatar),
            contentDescription = "تصویر پیش‌فرض نمایه ${post.authorFullName}",
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    }
}

private fun parseAspectRatio(ratioStr: String?): Float {
    if (ratioStr.isNullOrBlank() || ratioStr.equals("auto", ignoreCase = true)) return 1f
    val parts = ratioStr.split(":")
    if (parts.size == 2) {
        val w = parts[0].trim().toFloatOrNull()
        val h = parts[1].trim().toFloatOrNull()
        if (w != null && h != null && h > 0f) {
            return (w / h).coerceIn(0.55f, 1.91f)
        }
    }
    return ratioStr.toFloatOrNull()?.coerceIn(0.55f, 1.91f) ?: 1f
}

@Composable
private fun PostMedia(
    post: FeedPost,
    onClick: () -> Unit,
    onDoubleTap: () -> Unit,
    onMediaClick: ((List<String>, Int) -> Unit)? = null,
    onMediaWithBoundsClick: ((List<String>, Int, Rect?) -> Unit)? = null,
    autoplayVideo: Boolean = true,
    videoDataSaver: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val mediaUrl = post.videoThumbnailUrl ?: post.primaryImageUrl
    if (mediaUrl == null && post.videoUrl == null) return
    val ratio = parseAspectRatio(post.aspectRatio)
    var heartBurstKey by remember(post.id) { mutableStateOf(0) }
    var showHeartBurst by remember(post.id) { mutableStateOf(false) }
    val mediaCoordinatesHolder = remember(post.id) { arrayOfNulls<LayoutCoordinates>(1) }
    val pagerState = if (post.imageUrls.size > 1) {
        rememberPagerState(pageCount = { post.imageUrls.size })
    } else {
        null
    }
    LaunchedEffect(heartBurstKey) {
        if (heartBurstKey > 0) {
            showHeartBurst = true
            delay(620)
            showHeartBurst = false
        }
    }
    val vistaHaptics = rememberVistaHaptics()
    val latestPost by rememberUpdatedState(post)
    val latestMediaUrl by rememberUpdatedState(mediaUrl)
    val latestPagerState by rememberUpdatedState(pagerState)
    val latestOnDoubleTap by rememberUpdatedState(onDoubleTap)
    val latestOnClick by rememberUpdatedState(onClick)
    val latestOnMediaClick by rememberUpdatedState(onMediaClick)
    val latestOnMediaWithBounds by rememberUpdatedState(onMediaWithBoundsClick)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { mediaCoordinatesHolder[0] = it }
            .clip(RoundedCornerShape(VistaRadii.Large))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .pointerInput(post.id) {
                detectTapGestures(
                    onDoubleTap = {
                        heartBurstKey += 1
                        vistaHaptics.confirm()
                        latestOnDoubleTap()
                    },
                    onTap = {
                        val currentPost = latestPost
                        val currentMediaWithBounds = latestOnMediaWithBounds
                        val currentMediaClick = latestOnMediaClick
                        if (currentPost.videoUrl.isNullOrBlank()) {
                            val images = currentPost.imageUrls.ifEmpty { listOfNotNull(latestMediaUrl) }
                            if (images.isNotEmpty()) {
                                val page = latestPagerState?.currentPage ?: 0
                                if (currentMediaWithBounds != null) {
                                    val bounds = mediaCoordinatesHolder[0]?.takeIf { it.isAttached }?.boundsInRoot()
                                    currentMediaWithBounds(images, page, bounds)
                                    return@detectTapGestures
                                } else if (currentMediaClick != null) {
                                    currentMediaClick(images, page)
                                    return@detectTapGestures
                                }
                            }
                        }
                        latestOnClick()
                    },
                )
            }
            .testTag(FeedTestTags.media(post.id)),
    ) {
        if (!post.videoUrl.isNullOrBlank()) {
            ir.coffevista.vista_native.features.feed.ui.components.VistaFeedVideoPlayer(
                videoUrl = post.videoUrl,
                thumbnailUrl = mediaUrl,
                aspectRatio = ratio,
                autoPlay = autoplayVideo,
                dataSaver = videoDataSaver,
                initiallyMuted = true,
                showMuteToggle = true,
                onVideoClick = onClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            val mediaHeight = (maxWidth / ratio).coerceIn(180.dp, 560.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mediaHeight),
            ) {
                if (post.imageUrls.size > 1 && pagerState != null) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize(),
                    ) { page ->
                        AsyncImage(
                            model = post.imageUrls[page],
                            contentDescription = "تصویر ${page + 1} از پست",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.62f),
                        contentColor = Color.White,
                    ) {
                        Text(
                            text = "${pagerState.currentPage + 1}/${post.imageUrls.size}".toPersianDigits(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontSize = 12.sp,
                        )
                    }
                } else if (mediaUrl != null) {
                    AsyncImage(
                        model = mediaUrl,
                        contentDescription = "تصویر پست",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = showHeartBurst,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(animationSpec = tween(100)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ),
            exit = fadeOut(animationSpec = tween(280)) +
                slideOutVertically(targetOffsetY = { -it / 3 }, animationSpec = tween(280)) +
                scaleOut(targetScale = 1.08f, animationSpec = tween(280)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = VistaIcons.HeartFilled,
                    contentDescription = null,
                    tint = VistaBrandColors.Coral.copy(alpha = 0.42f),
                    modifier = Modifier.size(94.dp),
                )
                Icon(
                    imageVector = VistaIcons.HeartFilled,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.96f),
                    modifier = Modifier.size(82.dp),
                )
            }
        }
    }
}

@Composable
internal fun HashtagMentionCaption(
    text: String,
    style: TextStyle,
    maxLines: Int,
    overflow: TextOverflow,
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onPostClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val entityStyle = SpanStyle(
        color = MaterialTheme.vistaColors.viuBlue,
        fontWeight = FontWeight.Bold,
    )
    val annotated = remember(text, entityStyle) {
        buildAnnotatedString {
            var cursor = 0
            HASHTAG_MENTION_REGEX.findAll(text).forEach { match ->
                if (match.range.first > cursor) {
                    append(text.substring(cursor, match.range.first))
                }
                val start = length
                append(match.value)
                addStyle(entityStyle, start, length)
                if (match.value.startsWith("#")) {
                    addStringAnnotation(
                        tag = "HASHTAG",
                        annotation = match.value,
                        start = start,
                        end = length,
                    )
                } else if (match.value.startsWith("@")) {
                    addStringAnnotation(
                        tag = "MENTION",
                        annotation = match.value.removePrefix("@"),
                        start = start,
                        end = length,
                    )
                }
                cursor = match.range.last + 1
            }
            if (cursor < text.length) {
                append(text.substring(cursor))
            }
        }
    }
    ClickableText(
        text = annotated,
        modifier = modifier,
        style = style,
        maxLines = maxLines,
        overflow = overflow,
        onClick = { offset ->
            val hashtag = annotated.getStringAnnotations(tag = "HASHTAG", start = offset, end = offset).firstOrNull()
            if (hashtag != null) {
                onHashtagClick(hashtag.item)
                return@ClickableText
            }
            val mention = annotated.getStringAnnotations(tag = "MENTION", start = offset, end = offset).firstOrNull()
            if (mention != null) {
                onMentionClick(mention.item)
                return@ClickableText
            }
            onPostClick()
        },
    )
}

internal fun resolveMusicRange(musicUrl: String): Pair<Long, Long?> {
    val fragment = musicUrl.substringAfter('#', "").trim()
    if (fragment.startsWith("t=")) {
        val parts = fragment.removePrefix("t=").split(',')
        val start = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val end = parts.getOrNull(1)?.toLongOrNull()
        return Pair(start, end)
    }
    val uri = runCatching { Uri.parse(musicUrl) }.getOrNull()
    val startParam = uri?.getQueryParameter("startMs")?.toLongOrNull()
        ?: uri?.getQueryParameter("t")?.substringBefore(',')?.toLongOrNull()
        ?: 0L
    val endParam = uri?.getQueryParameter("endMs")?.toLongOrNull()
        ?: uri?.getQueryParameter("t")?.substringAfter(',', "")?.toLongOrNull()
    return Pair(startParam, endParam)
}

@Composable
private fun PostMusicBubble(post: FeedPost) {
    val musicUrl = post.musicUrl?.trim().orEmpty()
    if (musicUrl.isEmpty() || isBackgroundMusicPost(musicUrl)) return

    SoundCloudMusicBubble(
        musicUrl = musicUrl,
        musicTitle = resolveMusicTitle(post),
        subtitle = "موسیقی پست",
        postId = post.id,
        artist = post.authorUsername?.takeIf { it.isNotBlank() } ?: post.authorFullName,
        artworkUrl = post.imageUrl,
        playlistTitle = "موسیقی پست‌ها",
    )
}

@Composable
private fun PostActionRow(
    post: FeedPost,
    isOwnPost: Boolean,
    isBlueTick: Boolean = false,
    hasPremiumEdit: Boolean = false,
    verticalMenu: Boolean,
    onPostClick: () -> Unit,
    onLikeClick: () -> Unit,
    onSaveClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit,
    onAiAnalyzeClick: () -> Unit = {},
    onStartSprintClick: (() -> Unit)? = null,
    onEditPost: () -> Unit,
    onDeletePost: () -> Unit,
    onReportPost: () -> Unit,
    onNotInterested: () -> Unit,
    onVisibilityChange: (Boolean?, Boolean?) -> Unit,
    onPremiumPrompt: (String) -> Unit = {},
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val actionTint = if (isDark) {
        Color.White.copy(alpha = 0.70f)
    } else {
        Color.Black.copy(alpha = 0.54f)
    }
    val heartTint = if (isDark) actionTint else Color.Black.copy(alpha = 0.87f)
    val clipboard = LocalClipboardManager.current
    val vistaHaptics = rememberVistaHaptics()
    var menuExpanded by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    var likeScale by remember { mutableStateOf(1f) }
    val animatedLikeScaleState = animateFloatAsState(
        targetValue = likeScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        finishedListener = { likeScale = 1f },
        label = "likeScale",
    )
    var likeRippleTrigger by remember { mutableStateOf(0) }
    val likeRippleAnim = remember { Animatable(0f) }
    LaunchedEffect(likeRippleTrigger) {
        if (likeRippleTrigger > 0) {
            likeRippleAnim.snapTo(0f)
            likeRippleAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
            )
        }
    }

    var bookmarkScale by remember { mutableStateOf(1f) }
    val animatedBookmarkScaleState = animateFloatAsState(
        targetValue = bookmarkScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        finishedListener = { bookmarkScale = 1f },
        label = "bookmarkScale",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .vistaPressScale(pressedScale = 0.88f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 22.dp),
                    onClick = {
                        likeScale = 1.18f
                        if (!post.isLiked) {
                            likeRippleTrigger += 1
                        }
                        vistaHaptics.confirm()
                        onLikeClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            HeartIcon(
                filled = post.isLiked,
                inactiveColor = heartTint,
                rippleProgress = likeRippleAnim.value,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        val s = animatedLikeScaleState.value
                        scaleX = s
                        scaleY = s
                    },
            )
        }
        if (!post.hideLikeCount) {
            VistaRollingCount(
                count = post.likeCount,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                color = actionTint,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag(FeedTestTags.likeCount(post.id)),
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .vistaPressScale(pressedScale = 0.90f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 22.dp),
                    onClick = {
                        vistaHaptics.tap()
                        onCommentClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VistaIcons.Comment,
                contentDescription = "دیدگاه‌ها",
                tint = actionTint,
                modifier = Modifier.size(20.dp),
            )
        }
        if (!post.hideCommentCount) {
            VistaRollingCount(
                count = post.commentCount,
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium),
                color = actionTint,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .testTag(FeedTestTags.commentCount(post.id)),
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .vistaPressScale(pressedScale = 0.92f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 22.dp),
                    onClick = {
                        bookmarkScale = 1.22f
                        vistaHaptics.confirm()
                        onSaveClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            BookmarkIcon(
                filled = post.isSaved,
                inactiveColor = actionTint,
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer {
                        val s = animatedBookmarkScaleState.value
                        scaleX = s
                        scaleY = s
                    },
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .vistaPressScale(pressedScale = 0.92f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 22.dp),
                    onClick = {
                        vistaHaptics.tap()
                        onShareClick()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VistaIcons.Share,
                contentDescription = "ارسال",
                tint = actionTint,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(40.dp)
                .vistaPressScale(pressedScale = 0.90f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = false, radius = 22.dp),
                    onClick = {
                        vistaHaptics.tap()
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
        Spacer(Modifier.weight(1f))
        Box {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .vistaPressScale(pressedScale = 0.92f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = false, radius = 22.dp),
                        onClick = {
                            vistaHaptics.tap()
                            menuExpanded = true
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (verticalMenu) VistaIcons.MoreVertical else VistaIcons.MoreHorizontal,
                    contentDescription = "گزینه‌های بیشتر",
                    tint = actionTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            val feedPostMenuItems = if (!menuExpanded) emptyList() else buildList {
                add(
                    VistaActionItem(
                        label = "از ویستا AI بپرس",
                        icon = VistaIcons.VistaAi,
                        iconTint = MaterialTheme.vistaColors.viuBlue,
                        onClick = onAiAnalyzeClick,
                    ),
                )
                if (onStartSprintClick != null) {
                    add(
                        VistaActionItem(
                            label = "شروع اتاق اسپرینت گفتگو",
                            icon = Icons.Rounded.Bolt,
                            iconTint = Color(0xFFF0543B),
                            onClick = onStartSprintClick,
                        ),
                    )
                }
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
                        onClick = { clipboard.setText(AnnotatedString(post.content.orEmpty())) },
                    ),
                )
                if (!isOwnPost) {
                    add(
                        VistaActionItem(
                            label = "کمتر نشان بده",
                            icon = VistaIcons.Hide,
                            iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onNotInterested,
                        ),
                    )
                }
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
                visible = menuExpanded,
                items = feedPostMenuItems,
                onDismiss = { menuExpanded = false },
            )
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("حذف پست") },
        text = { Text("آیا مطمئن هستید که می‌خواهید این پست را حذف کنید؟") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDeletePost() }) { Text("حذف", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("انصراف") } },
    )
}

@Composable
private fun FeedSkeletonList(
    topPadding: androidx.compose.ui.unit.Dp = 8.dp,
) {
    val shimmerBrush = rememberVistaShimmerBrush()

    LazyColumn(
        contentPadding = PaddingValues(top = topPadding, bottom = 110.dp),
        userScrollEnabled = false,
    ) {
        items(4) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(shimmerBrush),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Box(
                            Modifier
                                .width(120.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(shimmerBrush),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            Modifier
                                .width(82.dp)
                                .height(11.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(shimmerBrush),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(VistaRadii.Large))
                        .background(shimmerBrush),
                )
            }
        }
    }
}

@Composable
private fun FeedInitialError(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag(FeedTestTags.InitialError),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VistaViuStateIllustration(
            kind = inferVistaViuStateKind(message, isError = true),
            size = 152.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text("دریافت فید ناموفق بود", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            text = message,
            modifier = Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
        Text(
            text = "تلاش دوباره",
            modifier = Modifier
                .padding(top = 16.dp)
                .clickable(onClick = onRetry),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun FeedEmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 56.dp)
            .testTag(FeedTestTags.Empty),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VistaViuStateIllustration(
            kind = VistaViuStateKind.Empty,
            size = 156.dp,
        )
        Text(
            text = "هنوز پستی برای نمایش نیست",
            modifier = Modifier.padding(top = 12.dp),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = "بعداً دوباره سر بزنید.",
            modifier = Modifier.padding(top = 6.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
    }
}

@Composable
private fun OfflineBanner() {
    Text(
        text = "نمایش نسخه ذخیره‌شده",
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFEF6C00))
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(FeedTestTags.Offline),
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
internal fun VerifiedMark(
    modifier: Modifier = Modifier,
    verificationType: String? = null,
    role: String? = null,
    isDarkSurface: Boolean? = null,
) {
    if (isDarkSurface != null) {
        ir.coffevista.vista_native.core.designsystem.component.VistaVerificationBadge(
            isVerified = true,
            verificationType = verificationType,
            role = role,
            size = 16.dp,
            isDarkSurface = isDarkSurface,
            modifier = modifier,
        )
    } else {
        ir.coffevista.vista_native.core.designsystem.component.VistaVerificationBadge(
            isVerified = true,
            verificationType = verificationType,
            role = role,
            size = 16.dp,
            modifier = modifier,
        )
    }
}

@Composable
private fun VideoIndicator(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(30.dp),
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.62f),
        contentColor = Color.White,
    ) {
        Canvas(Modifier.padding(8.dp)) {
            val path = Path().apply {
                moveTo(size.width * 0.25f, size.height * 0.12f)
                lineTo(size.width * 0.88f, size.height * 0.5f)
                lineTo(size.width * 0.25f, size.height * 0.88f)
                close()
            }
            drawPath(path, Color.White)
        }
    }
}

@Composable
private fun HeartIcon(
    filled: Boolean,
    inactiveColor: Color,
    rippleProgress: Float = 0f,
    modifier: Modifier = Modifier,
) {
    val targetColor = if (filled) MaterialTheme.vistaColors.coral else inactiveColor
    val color by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 220),
        label = "heartColor",
    )
    val coral = MaterialTheme.vistaColors.coral
    Canvas(
        modifier.semantics {
            contentDescription = if (filled) "پسندیده شده" else "پسندیده نشده"
            role = Role.Image
        },
    ) {
        if (rippleProgress > 0f && rippleProgress < 1f) {
            val radius = size.minDimension * (0.35f + rippleProgress * 0.80f)
            val strokePx = ((1f - rippleProgress) * 1.8f + 0.35f).dp.toPx()
            val alpha = (1f - rippleProgress) * 0.65f
            drawCircle(
                color = coral.copy(alpha = alpha),
                radius = radius,
                style = Stroke(width = strokePx),
            )
        }
        val path = Path().apply {
            moveTo(size.width * .5f, size.height * .9f)
            cubicTo(
                size.width * .42f, size.height * .82f,
                size.width * .08f, size.height * .58f,
                size.width * .08f, size.height * .32f,
            )
            cubicTo(
                size.width * .08f, size.height * .08f,
                size.width * .37f, size.height * .02f,
                size.width * .5f, size.height * .22f,
            )
            cubicTo(
                size.width * .63f, size.height * .02f,
                size.width * .92f, size.height * .08f,
                size.width * .92f, size.height * .32f,
            )
            cubicTo(
                size.width * .92f, size.height * .58f,
                size.width * .58f, size.height * .82f,
                size.width * .5f, size.height * .9f,
            )
            close()
        }
        if (filled) drawPath(path, color) else {
            drawPath(path, color, style = Stroke(width = size.minDimension * .09f))
        }
    }
}

@Composable
private fun BookmarkIcon(
    filled: Boolean,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    val targetColor = if (filled) MaterialTheme.vistaColors.viuBlue else inactiveColor
    val color by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 220),
        label = "bookmarkColor",
    )
    Canvas(
        modifier.semantics {
            contentDescription = if (filled) "ذخیره شده" else "ذخیره نشده"
            role = Role.Image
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

@Composable
private fun MoreDots(color: Color, vertical: Boolean = false, modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "گزینه‌های بیشتر" }) {
        val radius = size.minDimension * .08f
        drawCircle(color, radius, if (vertical) Offset(size.width * .5f, size.height * .22f) else Offset(size.width * .22f, size.height * .5f))
        drawCircle(color, radius, Offset(size.width * .5f, size.height * .5f))
        drawCircle(color, radius, if (vertical) Offset(size.width * .5f, size.height * .78f) else Offset(size.width * .78f, size.height * .5f))
    }
}

@Composable
private fun NotificationBell(
    unreadCount: Int = 0,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val iconColor = MaterialTheme.colorScheme.onBackground
    val surfaceColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, radius = 22.dp),
                        onClick = onClick,
                    )
                } else Modifier
            )
            .semantics { contentDescription = "اعلان‌ها" },
        contentAlignment = Alignment.Center,
    ) {
        VistaBadgedBox(
            badge = {
                if (unreadCount > 0) {
                    VistaNotificationBadge(
                        count = unreadCount,
                        borderColor = surfaceColor,
                        modifier = Modifier.testTag("feed-notification-badge"),
                    )
                }
            }
        ) {
            Icon(
                imageVector = VistaIcons.BellOutline,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private fun relativeTime(raw: String): String = feedRelativeTime(raw)

private fun resolveMusicTitle(post: FeedPost): String {
    val direct = post.musicTitle?.trim().orEmpty()
    if (direct.isNotEmpty()) return direct

    val url = post.musicUrl?.trim().orEmpty()
    if (url.isEmpty()) return "موزیک"

    val lastSegment = runCatching {
        Uri.parse(url).pathSegments.lastOrNull()
    }.getOrNull().takeUnless { it.isNullOrBlank() } ?: url.substringAfterLast('/')
    val withoutExtension = lastSegment.replace(Regex("""\.[^.]+$"""), "")
    val normalized = withoutExtension
        .replace(Regex("""^[^_]+_[0-9]+_"""), "")
        .replace('_', ' ')
        .trim()
    return normalized.ifEmpty { "موزیک" }
}

private fun String.toPersianDigits(): String = buildString(length) {
    this@toPersianDigits.forEach { character ->
        append(
            when (character) {
                '0' -> '۰'
                '1' -> '۱'
                '2' -> '۲'
                '3' -> '۳'
                '4' -> '۴'
                '5' -> '۵'
                '6' -> '۶'
                '7' -> '۷'
                '8' -> '۸'
                '9' -> '۹'
                else -> character
            }
        )
    }
}

internal object FeedTestTags {
    const val AppBar = "feed-app-bar"
    const val Tabs = "feed-tabs"
    const val PullToRefresh = "feed-pull-to-refresh"
    const val List = "feed-list"
    const val Offline = "feed-offline"
    const val Empty = "feed-empty"
    const val Appending = "feed-appending"
    const val AppendError = "feed-append-error"
    const val InitialError = "feed-initial-error"
    const val EndReached = "feed-end-reached"
    const val PostUploadBanner = "feed-post-upload-banner"
    fun post(id: String) = "feed-post-$id"
    fun media(id: String) = "feed-media-$id"
    fun author(userId: String) = "feed-author-$userId"
    fun tab(kind: FeedKind) = "feed-tab-${kind.name.lowercase()}"
    fun follow(id: String) = "feed-follow-$id"
    fun likeCount(id: String) = "feed-like-count-$id"
    fun commentCount(id: String) = "feed-comment-count-$id"
}

@Composable
private fun FeedPostUploadBanner(
    uploadState: PostUploadState,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onBannerDisplayed: (String?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val isTerminalVisible = uploadState.isSuccess || uploadState.errorMessage != null
    LaunchedEffect(uploadState.workId, isTerminalVisible) {
        if (isTerminalVisible && !uploadState.workId.isNullOrBlank()) {
            onBannerDisplayed(uploadState.workId)
        }
    }
    val isError = uploadState.errorMessage != null
    val isSuccess = uploadState.isSuccess
    FeedUploadStatusStrip(
        visible = uploadState.isUploading || isError || isSuccess,
        isUploading = uploadState.isUploading,
        isSuccess = isSuccess,
        isError = isError,
        progress = uploadState.progress,
        statusText = when {
            isSuccess -> "پست با موفقیت منتشر شد"
            isError -> "خطا در ارسال پست"
            else -> uploadState.statusMessage ?: "در حال انتشار پست…"
        },
        errorSubtitle = uploadState.errorMessage,
        thumbnailModel = uploadState.pendingUpload?.images?.firstOrNull(),
        onRetry = onRetry,
        onDismiss = onDismiss,
        modifier = modifier.testTag(FeedTestTags.PostUploadBanner),
    )
}

@Composable
private fun FeedStoryUploadBanner(
    uploadState: ir.coffevista.vista_native.features.stories.data.StoryUploadState,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isError = uploadState.errorMessage != null
    val isSuccess = uploadState.isSuccess
    val pending = uploadState.pendingUpload
    FeedUploadStatusStrip(
        visible = uploadState.isUploading || isError || isSuccess,
        isUploading = uploadState.isUploading,
        isSuccess = isSuccess,
        isError = isError,
        progress = uploadState.progress,
        statusText = when {
            isSuccess -> "استوری با موفقیت منتشر شد"
            isError -> "خطا در انتشار استوری"
            else -> uploadState.statusMessage ?: "در حال انتشار استوری…"
        },
        errorSubtitle = uploadState.errorMessage,
        thumbnailModel = pending?.mediaFile ?: pending?.mediaUri ?: pending?.musicTrack?.coverUrl,
        onRetry = onRetry,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}

@Composable
private fun FeedUploadStatusStrip(
    visible: Boolean,
    isUploading: Boolean,
    isSuccess: Boolean,
    isError: Boolean,
    progress: Float,
    statusText: String,
    errorSubtitle: String?,
    thumbnailModel: Any?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(220)) + fadeOut(animationSpec = tween(150)),
        modifier = modifier,
    ) {
        val colorScheme = MaterialTheme.colorScheme
        val vistaColors = MaterialTheme.vistaColors
        val isDark = colorScheme.background.luminance() < 0.5f
        val containerColor = when {
            isError -> colorScheme.error.copy(alpha = if (isDark) 0.08f else 0.07f)
            isSuccess -> vistaColors.success.copy(alpha = if (isDark) 0.08f else 0.07f)
            else -> colorScheme.surface.copy(alpha = if (isDark) 0.65f else 0.92f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(containerColor),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (thumbnailModel != null) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(0.5.dp, colorScheme.outlineVariant, RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = thumbnailModel,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                        if (isUploading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.28f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.6.dp,
                                    color = Color.White,
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                } else if (isUploading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 1.8.dp,
                        color = colorScheme.primary,
                        trackColor = colorScheme.primary.copy(alpha = 0.16f),
                        strokeCap = StrokeCap.Round,
                    )
                } else if (isSuccess) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = vistaColors.success,
                        modifier = Modifier.size(17.dp),
                    )
                } else if (isError) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        tint = colorScheme.error,
                        modifier = Modifier.size(17.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isError && !errorSubtitle.isNullOrBlank()) {
                        Text(
                            text = errorSubtitle,
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (isUploading) {
                    Text(
                        text = "${(progress * 100).toInt()}%".toPersianDigits(),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.primary,
                    )
                } else if (isError) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colorScheme.primary.copy(alpha = 0.12f))
                                .clickable(onClick = onRetry)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "تلاش مجدد",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colorScheme.primary,
                            )
                        }
                        androidx.compose.material3.IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            if (isUploading) {
                val animatedProgress by animateFloatAsState(
                    targetValue = progress.coerceIn(0.03f, 1f),
                    animationSpec = tween(durationMillis = 280),
                    label = "feedUploadProgress",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(colorScheme.outlineVariant.copy(alpha = 0.35f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        VistaBrandColors.ViuBlueDeep,
                                        VistaBrandColors.ViuBlue,
                                    ),
                                ),
                            ),
                    )
                }
            } else {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
            }
        }
    }
}


