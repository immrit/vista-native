package ir.coffevista.vista_native.features.feed.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.luminance
import ir.coffevista.vista_native.core.designsystem.component.LocalMiniPlayerSlot
import ir.coffevista.vista_native.core.designsystem.component.VistaGlassCircleAction
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassScrollSync
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTokens
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlass
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassHalo
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassSource
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import ir.coffevista.vista_native.core.designsystem.audio.VistaAudioPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import ir.coffevista.vista_native.core.designsystem.component.isBackgroundMusicPost
import ir.coffevista.vista_native.core.designsystem.component.resolveMusicRange
import ir.coffevista.vista_native.core.designsystem.component.VistaMiniPlayerHost
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.coffevista.vista_native.core.designsystem.component.VistaPremiumPromptDialog
import ir.coffevista.vista_native.features.feed.ui.components.EditPostDialog
import ir.coffevista.vista_native.features.feed.ui.components.ReportReasonDialog
import ir.coffevista.vista_native.features.feed.ui.components.VistaFullscreenImageViewer
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR

@Composable
fun PostDetailScreen(
    onBack: () -> Unit,
    onAuthorClick: (String) -> Unit = {},
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
    onAppealClick: (String) -> Unit = {},
    onSendDirectMessage: (FeedPost) -> Unit = {},
    onOpenChat: (conversationId: String, title: String) -> Unit = { _, _ -> },
    onNavigateToStoryEditor: (android.net.Uri) -> Unit = {},
    onNavigateToPremium: () -> Unit = {},
    viewModel: PostDetailViewModel,
    commentsViewModel: CommentsViewModel,
) {
    BackHandler(onBack = onBack)
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val commentsState by commentsViewModel.uiState.collectAsStateWithLifecycle()
    val postAiState by viewModel.postAiState.collectAsStateWithLifecycle()
    val postSprintState by viewModel.postSprintState.collectAsStateWithLifecycle()
    val currentPost = (uiState as? PostDetailUiState.Content)?.post
    val postId = currentPost?.id
    var showShareSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showCreateSprintSheet by remember { mutableStateOf(false) }
    var reportCommentTargetId by remember { mutableStateOf<String?>(null) }
    var isReporting by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(false) }
    var premiumPromptFeature by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(postId) { postId?.let(commentsViewModel::loadComments) }
    PostDetailContent(
        uiState = uiState,
        commentsState = commentsState,
        sprintState = postSprintState,
        onOpenCreateSprintSheet = {
            viewModel.clearPostSprintError()
            showCreateSprintSheet = true
        },
        onJoinPostSprint = { room -> viewModel.joinPostSprint(room, onOpenChat) },
        onRefresh = {
            viewModel.refresh()
            postId?.let(commentsViewModel::loadComments)
        },
        onBack = onBack,
        onAuthorClick = onAuthorClick,
        onLikeClick = { _, isLiked, count -> viewModel.toggleLike(isLiked, count) },
        onSaveClick = { _, isSaved -> viewModel.toggleSave(isSaved) },
        onShareClick = { showShareSheet = true },
        onAiAnalyzeClick = { post -> viewModel.requestPostAnalysis(post) },
        onAskVistaAi = { post -> viewModel.requestPostAnalysis(post, mode = "explain", focusInput = true) },
        onSummarizeCommentsAi = { post -> viewModel.requestPostAnalysis(post, mode = "comments_summary") },
        onEditPost = { showEditDialog = true },
        onDeletePost = viewModel::deletePost,
        onReportPost = { showReportDialog = true },
        onNotInterested = viewModel::markNotInterested,
        onVisibilityChange = viewModel::updateEngagementVisibility,
        onPremiumPrompt = { feature -> premiumPromptFeature = feature },
        onHashtagClick = onHashtagClick,
        onMentionClick = onMentionClick,
        onLocationClick = onLocationClick,
        onAppealClick = onAppealClick,
        onLoadMoreComments = commentsViewModel::loadMore,
        onLoadReplies = commentsViewModel::loadReplies,
        onRetryComments = commentsViewModel::retry,
        onReplyComment = commentsViewModel::setReplyingTo,
        onEditComment = { comment, newContent -> commentsViewModel.updateComment(comment.id, newContent) },
        onDeleteComment = commentsViewModel::deleteComment,
        onReportComment = { commentId -> reportCommentTargetId = commentId },
        canEdit = commentsViewModel::canEdit,
        canDelete = { commentsViewModel.canDelete(it, (uiState as? PostDetailUiState.Content)?.post?.userId) },
        canReport = commentsViewModel::canReport,
        isCommentAuthor = { commentsViewModel.isCurrentUser(it.authorUserId) },
        onSubmitComment = { draft ->
            commentsViewModel.submitComment(
                content = draft.content,
                mentionedUserIds = draft.mentionedUserIds,
            )
        },
        onCancelReplyOrEdit = {
            commentsViewModel.setReplyingTo(null)
            commentsViewModel.setEditingComment(null)
        },
    )
    currentPost?.takeIf { showShareSheet }?.let { post ->
        PostShareBottomSheet(
            post = post,
            onDismiss = { showShareSheet = false },
            onShared = viewModel::trackShare,
            onSendDirectMessage = onSendDirectMessage,
            onNavigateToStoryEditor = onNavigateToStoryEditor,
        )
    }
    if (showReportDialog) {
        ReportReasonDialog(
            isSubmitting = isReporting,
            onDismiss = { if (!isReporting) showReportDialog = false },
            onSubmit = { reason, details ->
                isReporting = true
                viewModel.reportPost(reason, details) {
                    isReporting = false
                    showReportDialog = false
                }
            },
        )
    }
    reportCommentTargetId?.let { commentId ->
        ReportReasonDialog(
            title = "گزارش نظر",
            onDismiss = { reportCommentTargetId = null },
            onSubmit = { reason, details ->
                commentsViewModel.reportComment(commentId, reason, details)
                reportCommentTargetId = null
            },
        )
    }
    if (showEditDialog) {
        val content = uiState as? PostDetailUiState.Content
        val isBlue = content?.viewerIsBlueTick == true
        val isModEdit = isBlue && currentPost?.userId != content?.viewerUserId
        if (isModEdit) {
            ir.coffevista.vista_native.core.designsystem.component.VistaAdminEditPostDialog(
                initialContent = currentPost?.content.orEmpty(),
                hasImage = !currentPost?.imageUrl.isNullOrBlank() || (currentPost?.imageUrls?.isNotEmpty() == true),
                hasVideo = !currentPost?.videoUrl.isNullOrBlank(),
                hasMusic = !currentPost?.musicUrl.isNullOrBlank(),
                isSubmitting = isEditing,
                onDismiss = { if (!isEditing) showEditDialog = false },
                onConfirm = { result ->
                    isEditing = true
                    viewModel.updatePostContent(
                        newContent = result.content,
                        moderationReason = result.moderationReason,
                        clearContent = result.clearContent,
                        clearImage = result.clearImage,
                        clearVideo = result.clearVideo,
                        clearMusic = result.clearMusic,
                        notifyUser = result.notifyUser,
                    ) {
                        isEditing = false
                        showEditDialog = false
                    }
                },
            )
        } else {
            val maxLen = content?.viewerMaxPostChars ?: 300
            EditPostDialog(
                initialContent = currentPost?.content.orEmpty(),
                maxCharLength = maxLen,
                title = "ویرایش پست",
                isSubmitting = isEditing,
                onDismiss = { if (!isEditing) showEditDialog = false },
                onConfirm = { newContent ->
                    isEditing = true
                    viewModel.updatePostContent(newContent) {
                        isEditing = false
                        showEditDialog = false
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
    if (showCreateSprintSheet && currentPost != null) {
        CreatePostSprintSheet(
            initialExcerpt = currentPost.content.orEmpty(),
            isSubmitting = postSprintState.isSubmitting,
            error = postSprintState.error,
            onDismiss = {
                viewModel.clearPostSprintError()
                showCreateSprintSheet = false
            },
            onSubmit = { topic, excerpt, dur ->
                viewModel.createPostSprint(topic, excerpt, dur) { convId, title ->
                    viewModel.clearPostSprintError()
                    showCreateSprintSheet = false
                    onOpenChat(convId, title)
                }
            },
        )
    }
}

@Composable
internal fun PostDetailContent(
    uiState: PostDetailUiState,
    commentsState: CommentsUiState = CommentsUiState(),
    sprintState: PostSprintUiState = PostSprintUiState(),
    onOpenCreateSprintSheet: () -> Unit = {},
    onJoinPostSprint: (ir.coffevista.vista_native.features.feed.data.PostSprintRoomDto) -> Unit = {},
    onRefresh: () -> Unit = {},
    onBack: () -> Unit,
    onAuthorClick: (String) -> Unit = {},
    onLikeClick: (String, Boolean, Long) -> Unit = { _, _, _ -> },
    onSaveClick: (String, Boolean) -> Unit = { _, _ -> },
    onShareClick: (FeedPost) -> Unit = {},
    onAiAnalyzeClick: (FeedPost) -> Unit = {},
    onAskVistaAi: (FeedPost) -> Unit = {},
    onSummarizeCommentsAi: (FeedPost) -> Unit = {},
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
    onLoadMoreComments: () -> Unit = {},
    onLoadReplies: (String) -> Unit = {},
    onRetryComments: () -> Unit = {},
    onReplyComment: (ir.coffevista.vista_native.features.feed.data.Comment) -> Unit = {},
    onEditComment: (ir.coffevista.vista_native.features.feed.data.Comment, String) -> Unit = { _, _ -> },
    onDeleteComment: (String) -> Unit = {},
    onReportComment: (String) -> Unit = {},
    canEdit: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean = { false },
    canDelete: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean = { false },
    canReport: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean = { false },
    isCommentAuthor: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean = { false },
    onSubmitComment: (CommentDraft) -> Unit = {},
    onCancelReplyOrEdit: () -> Unit = {},
) {
    var fullscreenMedia by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    val postDetailGlassState = rememberVistaGlassState()
    val detailListState = rememberLazyListState()
    VistaGlassScrollSync(postDetailGlassState, detailListState)
    val isDarkDetail = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topHeaderHeight = statusBarTop + 56.dp + LocalMiniPlayerSlot.current.extraHeight

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .vistaGlassSource(postDetailGlassState)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when (val state = uiState) {
                PostDetailUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(30.dp),
                        strokeWidth = 2.5.dp,
                    )
                }
                is PostDetailUiState.Error -> PostUnavailable(
                    message = state.message,
                    onBack = onBack,
                )
                is PostDetailUiState.Content -> {
                    ReadOnlyPostDetail(
                        state = state,
                        sprintState = sprintState,
                        onOpenCreateSprintSheet = onOpenCreateSprintSheet,
                        onJoinPostSprint = onJoinPostSprint,
                        listState = detailListState,
                        topContentPadding = topHeaderHeight,
                        bottomContentPadding = 96.dp,
                        onRefresh = onRefresh,
                        onMediaClick = { imgs, idx -> fullscreenMedia = imgs to idx },
                        onAuthorClick = { onAuthorClick(state.post.userId) },
                        onCommentAuthorClick = onAuthorClick,
                        onLikeClick = onLikeClick,
                        onSaveClick = onSaveClick,
                        onShareClick = onShareClick,
                        onAiAnalyzeClick = onAiAnalyzeClick,
                        onSummarizeCommentsAi = onSummarizeCommentsAi,
                        onEditPost = onEditPost,
                        onDeletePost = onDeletePost,
                        onReportPost = onReportPost,
                        onNotInterested = onNotInterested,
                        onVisibilityChange = onVisibilityChange,
                        onHashtagClick = onHashtagClick,
                        onMentionClick = onMentionClick,
                        onLocationClick = onLocationClick,
                        onAppealClick = onAppealClick,
                        commentsState = commentsState,
                        onLoadMoreComments = onLoadMoreComments,
                        onLoadReplies = onLoadReplies,
                        onRetryComments = onRetryComments,
                        onReplyComment = onReplyComment,
                        onEditComment = onEditComment,
                        onDeleteComment = onDeleteComment,
                        onReportComment = onReportComment,
                        canEdit = canEdit,
                        canDelete = canDelete,
                        canReport = canReport,
                        isCommentAuthor = isCommentAuthor,
                    )
                }
            }
        }

        val detailBg = MaterialTheme.colorScheme.background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(138.dp)
                    .vistaGlassHalo(
                        state = postDetailGlassState,
                        isDark = isDarkDetail,
                        tint = detailBg,
                        blurRadius = 24.dp,
                        startOffsetFraction = 0f,
                        maxAlpha = 0.94f,
                        fromTop = true,
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
            ) {
                PostDetailAppBar(
                    onBack = onBack,
                    onAiClick = (uiState as? PostDetailUiState.Content)?.let { content ->
                        { onAskVistaAi(content.post) }
                    },
                    glassState = postDetailGlassState,
                    isDark = isDarkDetail,
                )
                VistaMiniPlayerHost(glassState = postDetailGlassState)
            }
        }

        if (uiState is PostDetailUiState.Content) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
            ) {
                CommentComposer(
                    replyingTo = commentsState.replyingTo,
                    editingComment = commentsState.editingComment,
                    mentionCandidates = commentMentionCandidates(commentsState.comments),
                    onSubmit = onSubmitComment,
                    onCancelReplyOrEdit = onCancelReplyOrEdit,
                    isSubmitting = commentsState.isSubmitting,
                    error = commentsState.error,
                    glassState = postDetailGlassState,
                    onAskVistaAi = { onAskVistaAi(uiState.post) },
                )
            }
        }

        fullscreenMedia?.let { (images, initialIndex) ->
            VistaFullscreenImageViewer(
                images = images,
                initialIndex = initialIndex,
                onDismiss = { fullscreenMedia = null },
            )
        }
    }
}

@Composable
private fun PostDetailAppBar(
    onBack: () -> Unit,
    onAiClick: (() -> Unit)? = null,
    glassState: VistaGlassState,
    isDark: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 12.dp),
    ) {
        Text(
            text = "جزئیات پست",
            modifier = Modifier.align(Alignment.Center),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        VistaGlassCircleAction(
            glassState = glassState,
            isDark = isDark,
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .testTag(PostDetailTestTags.Back),
        ) {
            BackArrow(modifier = Modifier.size(20.dp))
        }
        if (onAiClick != null) {
            VistaGlassCircleAction(
                glassState = glassState,
                isDark = isDark,
                onClick = onAiClick,
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                Icon(
                    imageVector = VistaIcons.VistaAi,
                    contentDescription = "از ویستا AI بپرس",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReadOnlyPostDetail(
    state: PostDetailUiState.Content,
    sprintState: PostSprintUiState = PostSprintUiState(),
    onOpenCreateSprintSheet: () -> Unit = {},
    onJoinPostSprint: (ir.coffevista.vista_native.features.feed.data.PostSprintRoomDto) -> Unit = {},
    listState: LazyListState,
    topContentPadding: androidx.compose.ui.unit.Dp,
    bottomContentPadding: androidx.compose.ui.unit.Dp,
    onRefresh: () -> Unit = {},
    onMediaClick: ((List<String>, Int) -> Unit)? = null,
    onAuthorClick: () -> Unit,
    onCommentAuthorClick: (String) -> Unit,
    onLikeClick: (String, Boolean, Long) -> Unit,
    onSaveClick: (String, Boolean) -> Unit,
    onShareClick: (FeedPost) -> Unit,
    onAiAnalyzeClick: (FeedPost) -> Unit = {},
    onSummarizeCommentsAi: (FeedPost) -> Unit = {},
    onEditPost: () -> Unit = {},
    onDeletePost: () -> Unit,
    onReportPost: () -> Unit = {},
    onNotInterested: () -> Unit,
    onVisibilityChange: (Boolean?, Boolean?) -> Unit,
    onPremiumPrompt: (String) -> Unit = {},
    onHashtagClick: (String) -> Unit = {},
    onMentionClick: (String) -> Unit = {},
    onLocationClick: (String) -> Unit = {},
    onAppealClick: (String) -> Unit = {},
    commentsState: CommentsUiState,
    onLoadMoreComments: () -> Unit,
    onLoadReplies: (String) -> Unit,
    onRetryComments: () -> Unit,
    onReplyComment: (ir.coffevista.vista_native.features.feed.data.Comment) -> Unit,
    onEditComment: (ir.coffevista.vista_native.features.feed.data.Comment, String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onReportComment: (String) -> Unit,
    canEdit: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean,
    canDelete: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean,
    canReport: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean,
    isCommentAuthor: (ir.coffevista.vista_native.features.feed.data.Comment) -> Boolean,
) {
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

    val postMusicUrl = state.post.musicUrl?.trim()
    val globalAudioState by VistaAudioPlayer.state.collectAsState()
    LaunchedEffect(postMusicUrl, globalAudioState.isPlaying) {
        if (!globalAudioState.isPlaying && !postMusicUrl.isNullOrBlank() && isBackgroundMusicPost(postMusicUrl)) {
            val range = resolveMusicRange(postMusicUrl)
            val startMs = if (state.post.musicStartMs > 0) state.post.musicStartMs else range.first
            val endMs = state.post.musicEndMs ?: range.second
            val cleanUri = postMusicUrl.substringBefore('#')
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
        } else {
            if (backgroundMusicPlayer.isPlaying) {
                backgroundMusicPlayer.pause()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag(PostDetailTestTags.Content),
    ) {
        if (state.isStale) {
            Text(
                text = "نمایش نسخه ذخیره‌شده",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = topContentPadding)
                    .background(androidx.compose.ui.graphics.Color(0xFFEF6C00))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                color = androidx.compose.ui.graphics.Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium,
            )
        }
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = if (state.isStale) 0.dp else topContentPadding,
                    bottom = bottomContentPadding,
                ),
            ) {
              item {
                VistaFeedPostCard(
                    post = state.post,
                    isOwnPost = state.post.userId == state.viewerUserId,
                    isBlueTick = state.viewerIsBlueTick,
                    hasPremiumEdit = state.viewerHasPremiumEdit,
                    onPremiumPrompt = onPremiumPrompt,
                    onPostClick = {},
                    onMediaClick = onMediaClick,
                    onAuthorClick = onAuthorClick,
                    onLikeClick = onLikeClick,
                    onSaveClick = onSaveClick,
                    onCommentClick = {},
                    onShareClick = { onShareClick(state.post) },
                    onAiAnalyzeClick = { onAiAnalyzeClick(state.post) },
                    onStartSprintClick = if (sprintState.room?.status != "active") onOpenCreateSprintSheet else null,
                    onEditPost = onEditPost,
                    onDeletePost = onDeletePost,
                    onReportPost = onReportPost,
                    onNotInterested = onNotInterested,
                    onVisibilityChange = onVisibilityChange,
                    onHashtagClick = onHashtagClick,
                    onMentionClick = onMentionClick,
                    onLocationClick = onLocationClick,
                    onAppealClick = onAppealClick,
                    verticalMenu = true,
                    modifier = Modifier.testTag(PostDetailTestTags.Author),
                )
              }
              if (sprintState.room != null) {
                item {
                  PostSprintRoomSection(
                      sprintState = sprintState,
                      onOpenCreateSheet = onOpenCreateSprintSheet,
                      onJoinRoom = onJoinPostSprint,
                  )
                }
              }
          item {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            val showSummarizeComments = commentsState.comments.size >= 2 || state.post.commentCount >= 2L
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(DesignSystemR.drawable.vista_post_comment),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onBackground),
                )
                Spacer(Modifier.width(8.dp))
                Text("نظرات", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showSummarizeComments) {
                        val viuAccent = VistaBrandColors.ViuBlue
                        Surface(
                            onClick = { onSummarizeCommentsAi(state.post) },
                            shape = RoundedCornerShape(999.dp),
                            color = viuAccent.copy(alpha = 0.12f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                VistaAiSparkleIcon(tint = viuAccent, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "خلاصه نظرات",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = viuAccent,
                                )
                            }
                        }
                    }
                    if (sprintState.room == null) {
                        Surface(
                            onClick = onOpenCreateSprintSheet,
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            border = BorderStroke(
                                0.5.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = Color(0xFFF0543B),
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (showSummarizeComments) "اسپرینت" else "اتاق اسپرینت",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
          }
          when {
            commentsState.isLoading -> item { Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            commentsState.error != null && commentsState.comments.isEmpty() -> item {
              Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(commentsState.error, color = MaterialTheme.colorScheme.error)
                Text("تلاش دوباره", modifier = Modifier.padding(top = 8.dp).clickable(onClick = onRetryComments), color = MaterialTheme.colorScheme.primary)
              }
            }
            commentsState.comments.isEmpty() -> item { ReadOnlyCommentsSummary(state.post) }
            else -> items(commentsState.comments, key = { "detail-comment-${it.id}" }) { comment ->
              CommentThread(
                  comment = comment,
                  onReply = onReplyComment,
                  onLoadReplies = onLoadReplies,
                  isLoadingReplies = comment.id in commentsState.loadingReplyIds,
                  onEdit = onEditComment,
                  onDelete = onDeleteComment,
                  onReport = onReportComment,
                  canEdit = canEdit,
                  canDelete = canDelete,
                  canReport = canReport,
                  isCommentAuthor = isCommentAuthor,
                  onAuthorClick = onCommentAuthorClick,
                  onHashtagClick = onHashtagClick,
                  onLockedEditClick = { onPremiumPrompt("ویرایش کامنت") },
                  depth = 0,
              )
            }
          }
          if (commentsState.hasMore) item { Text("نمایش دیدگاه‌های بیشتر", Modifier.fillMaxWidth().clickable(onClick = onLoadMoreComments).padding(16.dp), color = MaterialTheme.colorScheme.primary) }
          if (state.isRefreshing) item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                }
          }
        }
        }
    }
}

@Composable
private fun ReadOnlyCommentsSummary(post: FeedPost) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(PostDetailTestTags.Counts),
    ) {
        Image(
            painter = painterResource(DesignSystemR.drawable.vista_post_comment),
            contentDescription = null,
            modifier = Modifier.align(Alignment.CenterHorizontally).size(48.dp),
            colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
        )
        Text(
            text = if (post.hideCommentCount) "تعداد نظرات نمایش داده نمی‌شود."
            else if (post.commentCount == 0L) "هنوز نظری ثبت نشده\nاولین نفری باش که نظر میدی!"
            else "${post.commentCount} نظر",
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun PostUnavailable(message: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag(PostDetailTestTags.Error),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .background(
                    MaterialTheme.colorScheme.errorContainer,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text("×", color = MaterialTheme.colorScheme.error, fontSize = 42.sp)
        }
        Text(
            text = "این پست در دسترس نیست",
            modifier = Modifier.padding(top = 18.dp),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = message,
            modifier = Modifier.padding(top = 7.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
        )
        Text(
            text = "بازگشت",
            modifier = Modifier
                .padding(top = 18.dp)
                .clickable(onClick = onBack),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun BackArrow(modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.onBackground
    Canvas(modifier) {
        drawLine(
            color,
            Offset(size.width * .2f, size.height * .5f),
            Offset(size.width * .82f, size.height * .5f),
            strokeWidth = size.minDimension * .09f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * .2f, size.height * .5f),
            Offset(size.width * .48f, size.height * .22f),
            strokeWidth = size.minDimension * .09f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * .2f, size.height * .5f),
            Offset(size.width * .48f, size.height * .78f),
            strokeWidth = size.minDimension * .09f,
            cap = StrokeCap.Round,
        )
    }
}

internal object PostDetailTestTags {
    const val Back = "post-detail-back"
    const val Content = "post-detail-content"
    const val Error = "post-detail-error"
    const val Author = "post-detail-author"
    const val Caption = "post-detail-caption"
    const val Media = "post-detail-media"
    const val Counts = "post-detail-counts"
}

