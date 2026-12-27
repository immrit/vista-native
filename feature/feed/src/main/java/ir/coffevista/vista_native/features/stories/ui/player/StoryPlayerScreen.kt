package ir.coffevista.vista_native.features.stories.ui.player

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import ir.coffevista.vista_native.core.designsystem.component.VistaReportReasonDialog
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassDialog
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassPillButton
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassSheet
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTextField
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.feed.ui.components.FeedVideoPlaybackCoordinator
import ir.coffevista.vista_native.features.stories.data.StorySecurityGuard
import ir.coffevista.vista_native.features.stories.domain.HighlightDto
import ir.coffevista.vista_native.features.stories.domain.Story
import ir.coffevista.vista_native.features.stories.domain.StoryMediaType
import ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswerDto
import ir.coffevista.vista_native.features.stories.domain.StoryReplyAccessDto
import ir.coffevista.vista_native.features.stories.domain.StoryUser
import ir.coffevista.vista_native.features.stories.ui.tray.LocalStoryRingAnchorRegistry
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(
    androidx.media3.common.util.UnstableApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)
@Composable
fun StoryPlayerScreen(
    initialUserIndex: Int,
    customStoryUsers: List<StoryUser>? = null,
    onClose: () -> Unit,
    onOpenProfile: (userId: String) -> Unit,
    onOpenLink: (url: String) -> Unit,
    onOpenHashtag: (String) -> Unit = {},
    onOpenLocation: (name: String, lat: Double?, lon: Double?) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
    initialUserId: String? = null,
    onMirrorStoryReply: (suspend (story: Story, owner: StoryUser, message: String) -> Boolean)? = null,
    viewModel: StoryPlayerViewModel = androidx.hilt.navigation.compose.hiltViewModel(),
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val anchorRegistry = LocalStoryRingAnchorRegistry.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeStoryUsersFlow by viewModel.activeStoryUsers.collectAsStateWithLifecycle()
    val liveSourceUsers = customStoryUsers ?: activeStoryUsersFlow
    val currentUserId = viewModel.currentUserId
    val repository = viewModel.repository

    // Guarantee feed hardware decoders are released & viewed reorder is deferred for ALL entry points
    DisposableEffect(repository) {
        FeedVideoPlaybackCoordinator.suspendForOverlay()
        repository.setPlayerOverlayActive(true)
        onDispose {
            anchorRegistry?.activePlayerUserId = null
            FeedVideoPlaybackCoordinator.resumeAfterOverlay()
            repository.setPlayerOverlayActive(false)
            repository.commitPendingViewedReorder(currentUserId)
        }
    }

    val sessionUserOrder = remember(customStoryUsers != null) {
        liveSourceUsers.map { it.id }.distinct()
    }
    val orderedUsers = remember(sessionUserOrder, liveSourceUsers) {
        val byId = liveSourceUsers.associateBy { it.id }
        val frozen = sessionUserOrder.mapNotNull { byId[it]?.takeIf { u -> u.stories.isNotEmpty() } }
        frozen.ifEmpty { liveSourceUsers.filter { it.stories.isNotEmpty() }.distinctBy { it.id } }
    }

    if (orderedUsers.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val resolvedInitialPage = remember(initialUserId, initialUserIndex) {
        val byId = initialUserId?.takeIf { it.isNotBlank() }?.let { id ->
            orderedUsers.indexOfFirst { it.id == id }
        } ?: -1
        if (byId >= 0) byId
        else initialUserIndex.coerceIn(0, (orderedUsers.size - 1).coerceAtLeast(0))
    }

    val pagerState = rememberPagerState(
        initialPage = resolvedInitialPage.coerceIn(0, (orderedUsers.size - 1).coerceAtLeast(0)),
        pageCount = { orderedUsers.size },
    )

    val storyIndicesByUser = remember { mutableStateMapOf<String, Int>() }
    val pendingLastStoryUserId = remember { mutableStateOf<String?>(null) }

    val activeUser = orderedUsers.getOrNull(pagerState.currentPage)
    if (activeUser == null || activeUser.stories.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val currentStoryIndex = remember(activeUser.id, activeUser.stories, storyIndicesByUser[activeUser.id]) {
        val saved = storyIndicesByUser[activeUser.id]
        if (saved != null) {
            saved.coerceIn(0, activeUser.stories.lastIndex)
        } else {
            val firstUnseen = activeUser.stories.indexOfFirst { !it.isViewed }
            (if (firstUnseen >= 0) firstUnseen else 0).coerceIn(0, activeUser.stories.lastIndex)
        }
    }

    LaunchedEffect(activeUser.id, pendingLastStoryUserId.value) {
        anchorRegistry?.activePlayerUserId = activeUser.id
        if (pendingLastStoryUserId.value == activeUser.id) {
            storyIndicesByUser[activeUser.id] = activeUser.stories.lastIndex
            pendingLastStoryUserId.value = null
        } else if (storyIndicesByUser[activeUser.id] == null) {
            val firstUnseen = activeUser.stories.indexOfFirst { !it.isViewed }
            storyIndicesByUser[activeUser.id] = if (firstUnseen >= 0) firstUnseen else 0
        }
    }

    val activeStory = activeUser.stories.getOrNull(currentStoryIndex) ?: activeUser.stories.first()
    val isOwnStory = currentUserId.isNotBlank() && activeUser.id == currentUserId

    var isHoldPaused by remember { mutableStateOf(false) }
    var isUiHiddenForHold by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isImageReady by remember(activeStory.id) { mutableStateOf(false) }
    var imageFailed by remember(activeStory.id) { mutableStateOf(false) }
    var videoFailed by remember(activeStory.id) { mutableStateOf(false) }
    var isBuffering by remember(activeStory.id) { mutableStateOf(false) }
    var hasRenderedFirstFrame by remember(activeStory.id) { mutableStateOf(false) }
    var isAppInForeground by remember { mutableStateOf(true) }
    var lastSwipeDirection by remember { mutableIntStateOf(1) }

    var isQuestionDialogOpen by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showAddToHighlightDialog by remember { mutableStateOf(false) }
    var showNewHighlightDialog by remember { mutableStateOf(false) }
    var newHighlightTitle by remember { mutableStateOf("") }
    var userHighlights by remember { mutableStateOf<List<HighlightDto>>(emptyList()) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showQuestionAnswersSheet by remember { mutableStateOf(false) }
    var questionAnswers by remember { mutableStateOf<List<StoryQuestionAnswerDto>>(emptyList()) }
    var questionAnswersError by remember { mutableStateOf<String?>(null) }
    var isLoadingQuestionAnswers by remember { mutableStateOf(false) }

    var replyText by remember(activeStory.id) { mutableStateOf("") }
    var isReplyFocused by remember { mutableStateOf(false) }
    var isSendingReply by remember { mutableStateOf(false) }
    var replyAccess by remember(activeStory.id) {
        mutableStateOf(StoryReplyAccessDto(canReply = activeStory.viewerCanReply, reason = null))
    }

    val likedByStoryId = remember { mutableStateMapOf<String, Boolean>() }
    val isLiked = likedByStoryId[activeStory.id] == true
    var floatingReaction by remember(activeStory.id) { mutableStateOf<String?>(null) }
    val burstProgress = remember { Animatable(0f) }

    val currentProgressState = remember(activeStory.id) { mutableFloatStateOf(0f) }
    val isImeOpen = WindowInsets.isImeVisible

    // Drag-to-dismiss animation state
    val dismissProgress = remember { Animatable(0f) } // 0 = open, 1 = dismissed
    val dragOffsetY = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(activeStory.id) {
        if (!isOwnStory) {
            viewModel.checkReplyAccess(activeStory.id, activeStory.viewerCanReply) { access ->
                replyAccess = access
            }
        }
    }

    LaunchedEffect(floatingReaction) {
        if (floatingReaction != null) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(800, easing = FastOutSlowInEasing))
            floatingReaction = null
        }
    }

    val isPlaybackPaused = isHoldPaused ||
        pagerState.isScrollInProgress ||
        isQuestionDialogOpen ||
        showOptionsSheet ||
        showDeleteDialog ||
        showReportDialog ||
        showViewersSheet ||
        showAddToHighlightDialog ||
        showNewHighlightDialog ||
        showQuestionAnswersSheet ||
        isReplyFocused ||
        isImeOpen ||
        isSendingReply ||
        replyText.isNotBlank() ||
        isDismissing ||
        !isAppInForeground

    val safeMediaUrl = remember(activeStory.mediaUrl) {
        StorySecurityGuard.normalizeSafeHttpUrl(activeStory.mediaUrl)
    }
    val musicElement = remember(activeStory.id, activeStory.interactiveElements) {
        activeStory.interactiveElements.firstOrNull { it.type == "music" }?.music
    }
    val safeMusicUrl = remember(activeStory.musicUrl, musicElement?.musicUrl) {
        StorySecurityGuard.normalizeSafeHttpUrl(activeStory.musicUrl ?: musicElement?.musicUrl)
    }
    val musicStartMs = musicElement?.startMs ?: 0
    val musicEndMs = musicElement?.endMs ?: 0
    val hasMusic = safeMusicUrl != null
    val hasAudio = hasMusic || activeStory.mediaType == StoryMediaType.Video
    val musicLabel = remember(activeStory.musicTitle, musicElement) {
        activeStory.musicTitle?.takeIf { it.isNotBlank() }
            ?: musicElement?.let { "${it.title} — ${it.artist}" }
    }
    val expectedMusicKey = remember(activeStory.id, safeMusicUrl, musicStartMs, musicEndMs) {
        if (safeMusicUrl != null) {
            val (s, e) = StoryVideoPoolController.computeExactClipWindow(musicStartMs, musicEndMs)
            "${activeStory.id}|$safeMusicUrl|$s|$e"
        } else null
    }
    val latestExpectedMusicKey by rememberUpdatedState(expectedMusicKey)

    var isMusicReady by remember(activeStory.id, expectedMusicKey) { mutableStateOf(!hasMusic) }
    var isMusicBuffering by remember(activeStory.id, expectedMusicKey) { mutableStateOf(hasMusic) }
    var musicFailed by remember(activeStory.id, expectedMusicKey) { mutableStateOf(false) }
    var musicClipDurationMs by remember(activeStory.id, expectedMusicKey) {
        val (s, e) = StoryVideoPoolController.computeExactClipWindow(musicStartMs, musicEndMs)
        mutableStateOf(if (e > s) e - s else 0L)
    }

    val isWaitingForMusic = hasMusic && !isMusicReady && !musicFailed
    val isMediaPausedOrLoading = isPlaybackPaused || isWaitingForMusic || (hasMusic && isMusicBuffering && !musicFailed)

    // Safety timeout so a stalled/unreachable audio URL never freezes a story permanently
    LaunchedEffect(activeStory.id, expectedMusicKey, isMusicReady, musicFailed) {
        if (hasMusic && !isMusicReady && !musicFailed) {
            delay(10_000L)
            if (!isMusicReady) {
                isMusicBuffering = false
                musicFailed = true
            }
        }
    }

    // Bounded 2-slot video pool + dedicated music audio player
    val videoPool = remember(context) {
        StoryVideoPlayerPool(
            context = context,
            onFirstFrameRendered = { url ->
                if (url == safeMediaUrl) hasRenderedFirstFrame = true
            },
            onBufferingChanged = { url, buffering ->
                if (url == safeMediaUrl) isBuffering = buffering
            },
            onVideoError = { url, _ ->
                if (url == safeMediaUrl) videoFailed = true
            },
            onMusicBufferingChanged = { key, buffering ->
                if (key == latestExpectedMusicKey) isMusicBuffering = buffering
            },
            onMusicReady = { key, clipDur ->
                if (key == latestExpectedMusicKey) {
                    isMusicBuffering = false
                    isMusicReady = true
                    if (clipDur > 0L) musicClipDurationMs = clipDur
                }
            },
            onMusicError = { key, _ ->
                if (key == latestExpectedMusicKey) {
                    isMusicBuffering = false
                    musicFailed = true
                }
            },
        )
    }

    val activeVideoPlayer = remember(activeStory.id, safeMediaUrl, activeStory.mediaType) {
        if (activeStory.mediaType == StoryMediaType.Video && safeMediaUrl != null) {
            videoFailed = false
            hasRenderedFirstFrame = false
            videoPool.bindActiveVideo(
                url = safeMediaUrl,
                volume = if (isMuted || hasMusic) 0f else 1f,
                playWhenReady = !isMediaPausedOrLoading,
            )
        } else {
            videoPool.pauseActiveVideo()
            null
        }
    }

    LaunchedEffect(activeStory.id, safeMusicUrl, musicStartMs, musicEndMs, isMuted, isPlaybackPaused) {
        if (safeMusicUrl != null) {
            videoPool.prepareMusic(
                storyId = activeStory.id,
                url = safeMusicUrl,
                startMs = musicStartMs,
                endMs = musicEndMs,
                muted = isMuted,
                playWhenReady = !isPlaybackPaused,
            )
        } else {
            videoPool.releaseMusic()
        }
    }

    LaunchedEffect(isMuted, hasMusic, activeVideoPlayer) {
        videoPool.setActiveVolume(if (isMuted || hasMusic) 0f else 1f)
        videoPool.setMusicMuted(isMuted)
    }

    LaunchedEffect(isPlaybackPaused, isWaitingForMusic, isMusicBuffering, musicFailed, activeVideoPlayer) {
        if (isPlaybackPaused) {
            videoPool.pauseActiveVideo()
            videoPool.setMusicPlaying(false)
        } else {
            videoPool.setMusicPlaying(true)
            if (isWaitingForMusic || (hasMusic && isMusicBuffering && !musicFailed)) {
                videoPool.pauseActiveVideo()
            } else {
                activeVideoPlayer?.playWhenReady = true
            }
        }
    }

    DisposableEffect(lifecycleOwner, videoPool) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppInForeground = false
                    videoPool.pauseAll()
                }
                Lifecycle.Event.ON_RESUME -> isAppInForeground = true
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            videoPool.releaseAll()
        }
    }

    // Directional standby pre-warming (video neighbors only) + image Coil preload
    LaunchedEffect(activeUser.id, currentStoryIndex, pagerState.currentPage, orderedUsers, lastSwipeDirection) {
        val nextUserFirst = orderedUsers.getOrNull(pagerState.currentPage + 1)?.stories?.firstOrNull()
        val prevUserLast = orderedUsers.getOrNull(pagerState.currentPage - 1)?.stories?.lastOrNull()

        val standbyUrl = StoryVideoPoolController.selectStandbyCandidate(
            currentUserStories = activeUser.stories,
            currentStoryIndex = currentStoryIndex,
            nextUserFirstStory = nextUserFirst,
            prevUserLastStory = prevUserLast,
            swipeDirection = lastSwipeDirection,
        )
        videoPool.prewarmStandbyVideo(standbyUrl)

        val candidates = listOfNotNull(
            activeUser.stories.getOrNull(currentStoryIndex + 1),
            nextUserFirst,
        )
        for (candidate in candidates) {
            StorySecurityGuard.normalizeSafeHttpUrl(candidate.thumbnailUrl)?.let { thumb ->
                context.imageLoader.enqueue(ImageRequest.Builder(context).data(thumb).build())
            }
            val url = StorySecurityGuard.normalizeSafeHttpUrl(candidate.mediaUrl) ?: continue
            if (candidate.mediaType != StoryMediaType.Video) {
                context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).build())
            } else {
                videoPool.preloadVideoBytes(url)
            }
            val candidateMusicUrl = StorySecurityGuard.normalizeSafeHttpUrl(
                candidate.musicUrl ?: candidate.interactiveElements.firstOrNull { it.type == "music" }?.music?.musicUrl,
            )
            if (candidateMusicUrl != null) {
                videoPool.preloadMusicBytes(candidateMusicUrl)
            }
        }
    }

    LaunchedEffect(activeStory.id) {
        repository.markStoryAsViewed(activeStory.id, currentUserId)
    }

    fun triggerAnimatedClose(viewportWidthPx: Float, viewportHeightPx: Float) {
        if (isDismissing) return
        isDismissing = true
        videoPool.pauseAll()
        val anchor = anchorRegistry?.resolveAnchor(activeUser.id)
        val mode = StoryPlayerGestures.resolveDismissMode(anchor, viewportWidthPx, viewportHeightPx)
        coroutineScope.launch {
            if (mode == DismissTransitionMode.ReturnToAnchor) {
                dismissProgress.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
            } else {
                dismissProgress.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
            }
            onClose()
        }
    }

    fun goToNextStory(viewportWidthPx: Float, viewportHeightPx: Float) {
        lastSwipeDirection = 1
        val currentList = orderedUsers.getOrNull(pagerState.currentPage)?.stories.orEmpty()
        if (currentStoryIndex < currentList.lastIndex) {
            storyIndicesByUser[activeUser.id] = currentStoryIndex + 1
            currentProgressState.floatValue = 0f
        } else if (pagerState.currentPage < orderedUsers.lastIndex) {
            val targetPage = pagerState.currentPage + 1
            coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
            currentProgressState.floatValue = 0f
        } else {
            triggerAnimatedClose(viewportWidthPx, viewportHeightPx)
        }
    }

    fun goToPreviousStory() {
        lastSwipeDirection = -1
        if (currentStoryIndex > 0) {
            storyIndicesByUser[activeUser.id] = currentStoryIndex - 1
            currentProgressState.floatValue = 0f
        } else if (pagerState.currentPage > 0) {
            val prevPage = pagerState.currentPage - 1
            val prevUser = orderedUsers.getOrNull(prevPage)
            if (prevUser != null) pendingLastStoryUserId.value = prevUser.id
            coroutineScope.launch { pagerState.animateScrollToPage(prevPage) }
            currentProgressState.floatValue = 0f
        } else {
            currentProgressState.floatValue = 0f
        }
    }

    // Smooth auto-advance timer synced to exact video or clipped music window;
    // holds cleanly at 0% until attached music finishes buffering.
    val storyDurationMs = when {
        activeStory.mediaType == StoryMediaType.Video -> 15_000L
        hasMusic -> (musicClipDurationMs.takeIf { it > 0L } ?: 15_000L).coerceIn(1_000L, 60_000L)
        else -> 5_000L
    }
    LaunchedEffect(activeStory.id, isMediaPausedOrLoading, activeVideoPlayer, hasMusic, musicClipDurationMs, musicFailed) {
        if (isMediaPausedOrLoading) return@LaunchedEffect
        var lastTick = System.currentTimeMillis()
        var lastMusicPosMs = 0L
        while (isActive) {
            delay(32L)
            val now = System.currentTimeMillis()
            val dt = (now - lastTick).coerceAtLeast(0L)
            lastTick = now
            var musicCompletedWindow = false
            val next = when {
                activeVideoPlayer != null && activeVideoPlayer.duration > 0L ->
                    (activeVideoPlayer.currentPosition.toFloat() / activeVideoPlayer.duration.toFloat()).coerceIn(0f, 1f)
                hasMusic && !musicFailed && videoPool.musicClipDurationMs() > 0L -> {
                    val effectiveDur = videoPool.musicClipDurationMs().coerceIn(1_000L, 60_000L)
                    val curPos = videoPool.musicCurrentPositionMs()
                    if (curPos >= effectiveDur - 120L || (lastMusicPosMs > 1_000L && curPos + 1_000L < lastMusicPosMs)) {
                        musicCompletedWindow = true
                        1f
                    } else {
                        lastMusicPosMs = curPos
                        (curPos.toFloat() / effectiveDur.toFloat()).coerceIn(0f, 1f)
                    }
                }
                else ->
                    (currentProgressState.floatValue + dt.toFloat() / storyDurationMs.toFloat()).coerceIn(0f, 1f)
            }
            currentProgressState.floatValue = next
            if (musicCompletedWindow || next >= 1f) {
                goToNextStory(1080f, 1920f)
                break
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = ((1f - dismissProgress.value) * (1f - (dragOffsetY.value / 900f).coerceIn(0f, 0.55f))).coerceIn(0f, 1f))),
    ) {
        val viewportWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val viewportHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val anchorRect = anchorRegistry?.resolveAnchor(activeUser.id)
        val dismissMode = StoryPlayerGestures.resolveDismissMode(anchorRect, viewportWidthPx, viewportHeightPx)
        val velocityTracker = remember { VelocityTracker() }

        BackHandler {
            when {
                showOptionsSheet -> showOptionsSheet = false
                showViewersSheet -> showViewersSheet = false
                showQuestionAnswersSheet -> showQuestionAnswersSheet = false
                showAddToHighlightDialog -> showAddToHighlightDialog = false
                showNewHighlightDialog -> showNewHighlightDialog = false
                showDeleteDialog -> showDeleteDialog = false
                showReportDialog -> showReportDialog = false
                else -> triggerAnimatedClose(viewportWidthPx, viewportHeightPx)
            }
        }

        val latestGoNext by rememberUpdatedState { goToNextStory(viewportWidthPx, viewportHeightPx) }
        val latestGoPrev by rememberUpdatedState { goToPreviousStory() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val dragFraction = (dragOffsetY.value / viewportHeightPx).coerceIn(0f, 1f)
                    val p = maxOf(dismissProgress.value, dragFraction)
                    if (dismissMode == DismissTransitionMode.ReturnToAnchor && anchorRect != null) {
                        val targetScale = (anchorRect.width / viewportWidthPx).coerceIn(0.08f, 0.35f)
                        val s = 1f + (targetScale - 1f) * p
                        scaleX = s
                        scaleY = s
                        translationX = (anchorRect.center.x - viewportWidthPx * 0.5f) * p
                        translationY = dragOffsetY.value * (1f - dismissProgress.value) +
                            (anchorRect.center.y - viewportHeightPx * 0.5f) * dismissProgress.value
                        alpha = (1f - p * 0.85f).coerceIn(0f, 1f)
                    } else {
                        val s = (1f - dragFraction * 0.14f).coerceIn(0.86f, 1f)
                        scaleX = s
                        scaleY = s
                        translationY = dragOffsetY.value + dismissProgress.value * viewportHeightPx
                        alpha = (1f - dismissProgress.value).coerceIn(0f, 1f)
                    }
                }
                .pointerInput(activeStory.id, showOptionsSheet, isReplyFocused) {
                    if (showOptionsSheet || isReplyFocused) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { velocityTracker.resetTracking() },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount > 0f || dragOffsetY.value > 0f) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                coroutineScope.launch {
                                    dragOffsetY.snapTo((dragOffsetY.value + dragAmount).coerceAtLeast(0f))
                                }
                            }
                        },
                        onDragEnd = {
                            val vyPx = velocityTracker.calculateVelocity().y
                            val offsetDp = dragOffsetY.value / density.density
                            val vyDp = vyPx / density.density
                            if (StoryPlayerGestures.shouldCommitDragDismiss(offsetDp, vyDp)) {
                                triggerAnimatedClose(viewportWidthPx, viewportHeightPx)
                            } else {
                                coroutineScope.launch {
                                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                            }
                        },
                    )
                },
        ) {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { _ ->
                Box(modifier = Modifier.fillMaxSize()) {
                    val hostLayoutDirection = LocalLayoutDirection.current
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            key = { idx -> orderedUsers.getOrNull(idx)?.id ?: "page_$idx" },
                        ) { page ->
                            val pageUser = orderedUsers.getOrNull(page) ?: return@HorizontalPager
                            val pageStoryIdx = (storyIndicesByUser[pageUser.id] ?: pageUser.stories.indexOfFirst { !it.isViewed }.coerceAtLeast(0))
                                .coerceIn(0, pageUser.stories.lastIndex)
                            val pageStory = pageUser.stories[pageStoryIdx]
                            val isActivePage = page == pagerState.currentPage

                            StoryCubePageFrame(
                                pagerState = pagerState,
                                page = page,
                                story = pageStory,
                                isActivePage = isActivePage,
                                videoPlayer = if (isActivePage) activeVideoPlayer else null,
                                hasRenderedFirstFrame = isActivePage && hasRenderedFirstFrame,
                                isBuffering = isActivePage && isBuffering,
                                isImageReady = isActivePage && isImageReady,
                                imageFailed = isActivePage && imageFailed,
                                videoFailed = isActivePage && videoFailed,
                                onImageSuccess = { isImageReady = true },
                                onImageError = { imageFailed = true },
                                isMusicLoading = isActivePage && (isWaitingForMusic || (hasMusic && isMusicBuffering && !musicFailed)),
                                overlayContent = {
                                    // Gesture arbitration layer: hold (>=200ms) pauses & hides HUD;
                                    // taps follow standard Instagram/Telegram mapping (left 32% = Previous, right 68% = Next).
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerInput(pageStory.id, viewportWidthPx) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    val downX = down.position.x
                                                    val downTime = System.currentTimeMillis()
                                                    var pausedByHold = false
                                                    val holdJob = coroutineScope.launch {
                                                        delay(StoryPlayerGestures.HOLD_PAUSE_THRESHOLD_MS)
                                                        pausedByHold = true
                                                        isHoldPaused = true
                                                        isUiHiddenForHold = true
                                                    }
                                                    try {
                                                        while (true) {
                                                            val ev = awaitPointerEvent()
                                                            if (ev.changes.all { !it.pressed }) break
                                                        }
                                                    } finally {
                                                        holdJob.cancel()
                                                        if (pausedByHold) {
                                                            isHoldPaused = false
                                                            isUiHiddenForHold = false
                                                        } else if (System.currentTimeMillis() - downTime < StoryPlayerGestures.HOLD_PAUSE_THRESHOLD_MS) {
                                                            when (StoryPlayerGestures.resolveTapAction(downX, size.width.toFloat())) {
                                                                StoryTapAction.Next -> latestGoNext()
                                                                StoryTapAction.Previous -> latestGoPrev()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                    )

                                    CompositionLocalProvider(LocalLayoutDirection provides hostLayoutDirection) {
                                        StoryElementsOverlay(
                                            elements = pageStory.interactiveElements,
                                            isAuthor = isOwnStory,
                                            onPollVote = { elemId, optIdx ->
                                                viewModel.votePoll(pageStory.id, elemId, optIdx)
                                            },
                                            onQuestionAnswer = { elemId, ans ->
                                                viewModel.answerQuestion(pageStory.id, elemId, ans) { ok, msg ->
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(msg ?: if (ok) "پاسخ ارسال شد" else "خطا")
                                                    }
                                                }
                                            },
                                            onViewQuestionAnswers = { _ ->
                                                showQuestionAnswersSheet = true
                                                isLoadingQuestionAnswers = true
                                                questionAnswersError = null
                                                viewModel.loadQuestionAnswers(pageStory.id) { res ->
                                                    isLoadingQuestionAnswers = false
                                                    res.onSuccess { questionAnswers = it }
                                                        .onFailure { questionAnswersError = it.message }
                                                }
                                            },
                                            onLinkClick = { url -> onOpenLink(url) },
                                            onMentionClick = { uid -> onOpenProfile(uid) },
                                            onHashtagClick = { tag -> onOpenHashtag(tag) },
                                            onLocationClick = { loc -> onOpenLocation(loc.name, loc.latitude, loc.longitude) },
                                            onReactionClick = { emoji ->
                                                floatingReaction = emoji
                                                viewModel.reactToStory(pageStory.id, emoji)
                                            },
                                            onDialogVisibilityChanged = { isQuestionDialogOpen = it },
                                        )

                                        if (isActivePage && videoFailed) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                VistaGlassPillButton(
                                                    text = "تلاش مجدد پخش ویدیو",
                                                    icon = Icons.Default.Refresh,
                                                    selected = true,
                                                    accentColor = VistaBrandColors.ViuBlue,
                                                    onClick = {
                                                        safeMediaUrl?.let { url ->
                                                            videoFailed = false
                                                            hasRenderedFirstFrame = false
                                                            videoPool.retryActiveVideo(url, if (isMuted || hasMusic) 0f else 1f, true)
                                                        }
                                                    },
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        }
                    }

                    // Top Glass HUD
                    StoryPlayerHud(
                        visible = !isUiHiddenForHold,
                        user = activeUser,
                        activeStory = activeStory,
                        storyCount = activeUser.stories.size,
                        currentStoryIndex = currentStoryIndex,
                        progressProvider = { currentProgressState.floatValue },
                        hasAudio = hasAudio,
                        isMuted = isMuted,
                        musicLabel = musicLabel,
                        onProfileClick = { onOpenProfile(activeUser.id) },
                        onToggleMute = { isMuted = !isMuted },
                        onMoreClick = { showOptionsSheet = true },
                        onClose = { triggerAnimatedClose(viewportWidthPx, viewportHeightPx) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    // Floating Reaction Burst
                    AnimatedVisibility(
                        visible = floatingReaction != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        Text(
                            text = floatingReaction.orEmpty(),
                            fontSize = 84.sp,
                            modifier = Modifier.graphicsLayer {
                                val p = burstProgress.value
                                val s = 0.7f + p * 0.6f
                                scaleX = s
                                scaleY = s
                                translationY = -p * 120f
                                alpha = (1f - p).coerceIn(0f, 1f)
                            },
                        )
                    }

                    // Bottom Reply Composer & Reaction Strip
                    StoryReplyComposer(
                        visible = !isUiHiddenForHold,
                        isOwnStory = isOwnStory,
                        viewCount = activeStory.viewsCount,
                        canReply = replyAccess.canReply,
                        replyDisabledReason = replyAccess.reason,
                        replyText = replyText,
                        isSendingReply = isSendingReply,
                        isLiked = isLiked,
                        showQuickReactions = isReplyFocused && replyText.isBlank(),
                        onReplyTextChange = { replyText = it },
                        onReplyFocusChanged = { isReplyFocused = it },
                        onSendReply = {
                            val msg = replyText.trim()
                            val targetStory = activeStory
                            val targetOwner = activeUser
                            if (msg.isNotEmpty() && !isSendingReply) {
                                isSendingReply = true
                                val hasDmMirror = onMirrorStoryReply != null
                                viewModel.replyToStory(
                                    storyId = targetStory.id,
                                    message = msg,
                                    dmMirrored = hasDmMirror,
                                ) { ok, err ->
                                    if (!ok) {
                                        isSendingReply = false
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(err ?: "خطا در ارسال پاسخ")
                                        }
                                    } else {
                                        coroutineScope.launch {
                                            val mirrored = onMirrorStoryReply?.invoke(targetStory, targetOwner, msg) ?: true
                                            isSendingReply = false
                                            replyText = ""
                                            focusManager.clearFocus()
                                            snackbarHostState.showSnackbar(
                                                if (mirrored) "پاسخ ارسال شد" else "پاسخ ارسال شد، اما در چت ثبت نشد",
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        onToggleLike = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val nextLiked = !isLiked
                            likedByStoryId[activeStory.id] = nextLiked
                            if (nextLiked) {
                                floatingReaction = "❤️"
                                viewModel.reactToStory(activeStory.id, "heart")
                            } else {
                                viewModel.removeReaction(activeStory.id)
                            }
                        },
                        onQuickReaction = { emoji ->
                            floatingReaction = emoji
                            viewModel.reactToStory(activeStory.id, emoji)
                            focusManager.clearFocus()
                        },
                        onOpenViewers = { showViewersSheet = true },
                        onOpenHighlight = {
                            viewModel.loadUserHighlights { list ->
                                userHighlights = list
                                showAddToHighlightDialog = true
                            }
                        },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }

    // =========================================================================
    // LIQUID GLASS SHEETS & DIALOGS (ZERO RAW MATERIAL3 CHROME)
    // =========================================================================
    if (showOptionsSheet) {
        VistaGlassSheet(
            onDismiss = { showOptionsSheet = false },
            isLiveMediaBackdrop = true,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (isOwnStory) {
                        VistaGlassPillButton(
                            text = "افزودن به هایلایت",
                            icon = Icons.Default.Bookmark,
                            fillMaxWidth = true,
                            onClick = {
                                showOptionsSheet = false
                                viewModel.loadUserHighlights {
                                    userHighlights = it
                                    showAddToHighlightDialog = true
                                }
                            },
                        )
                        VistaGlassPillButton(
                            text = "حذف استوری",
                            icon = Icons.Default.Delete,
                            selected = true,
                            accentColor = Color(0xFFE53935),
                            fillMaxWidth = true,
                            onClick = {
                                showOptionsSheet = false
                                showDeleteDialog = true
                            },
                        )
                    } else {
                        VistaGlassPillButton(
                            text = "اشتراک‌گذاری لینک",
                            icon = Icons.Default.Share,
                            fillMaxWidth = true,
                            onClick = {
                                showOptionsSheet = false
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, activeStory.mediaUrl)
                                }
                                runCatching { context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری")) }
                            },
                        )
                        VistaGlassPillButton(
                            text = "گزارش تخلف",
                            icon = Icons.Default.Report,
                            selected = true,
                            accentColor = Color(0xFFE53935),
                            fillMaxWidth = true,
                            onClick = {
                                showOptionsSheet = false
                                showReportDialog = true
                            },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }
    }

    if (showDeleteDialog) {
        VistaGlassDialog(
            onDismiss = { showDeleteDialog = false },
            isLiveMediaBackdrop = true,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("حذف استوری؟", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "این استوری به‌صورت دائمی حذف خواهد شد.",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        VistaGlassPillButton("انصراف", onClick = { showDeleteDialog = false })
                        VistaGlassPillButton(
                            text = "حذف",
                            selected = true,
                            accentColor = Color(0xFFE53935),
                            onClick = {
                                showDeleteDialog = false
                                viewModel.deleteStory(activeStory.id) { ok, err ->
                                    if (ok) onClose()
                                    else coroutineScope.launch {
                                        snackbarHostState.showSnackbar(err ?: "خطا در حذف")
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        VistaReportReasonDialog(
            title = "گزارش استوری",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                viewModel.reportStory(activeStory.id, reason, details.orEmpty()) { ok, err ->
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(err ?: if (ok) "گزارش ثبت شد" else "خطا")
                    }
                }
            },
        )
    }

    if (showViewersSheet) {
        StoryViewersBottomSheet(
            storyId = activeStory.id,
            repository = repository,
            onDismiss = { showViewersSheet = false },
            onUserClick = { uid ->
                showViewersSheet = false
                onOpenProfile(uid)
            },
        )
    }

    if (showAddToHighlightDialog) {
        VistaGlassDialog(
            onDismiss = { showAddToHighlightDialog = false },
            isLiveMediaBackdrop = true,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("افزودن به هایلایت", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Column(
                        modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        userHighlights.forEach { hl ->
                            VistaGlassPillButton(
                                text = hl.title,
                                fillMaxWidth = true,
                                onClick = {
                                    showAddToHighlightDialog = false
                                    viewModel.addToHighlight(hl, activeStory.id) { ok ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(if (ok) "به هایلایت اضافه شد" else "خطا")
                                        }
                                    }
                                },
                            )
                        }
                    }
                    VistaGlassPillButton(
                        text = "هایلایت جدید",
                        icon = Icons.Default.Add,
                        selected = true,
                        accentColor = VistaBrandColors.ViuBlue,
                        fillMaxWidth = true,
                        onClick = {
                            showAddToHighlightDialog = false
                            showNewHighlightDialog = true
                        },
                    )
                }
            }
        }
    }

    if (showNewHighlightDialog) {
        VistaGlassDialog(
            onDismiss = { showNewHighlightDialog = false },
            isLiveMediaBackdrop = true,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("ایجاد هایلایت جدید", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    VistaGlassTextField(
                        value = newHighlightTitle,
                        onValueChange = { newHighlightTitle = it },
                        placeholder = "نام هایلایت…",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    ) {
                        VistaGlassPillButton("انصراف", onClick = { showNewHighlightDialog = false })
                        VistaGlassPillButton(
                            text = "ایجاد",
                            selected = newHighlightTitle.isNotBlank(),
                            enabled = newHighlightTitle.isNotBlank(),
                            accentColor = VistaBrandColors.ViuBlue,
                            onClick = {
                                val title = newHighlightTitle.trim()
                                showNewHighlightDialog = false
                                newHighlightTitle = ""
                                viewModel.createHighlight(title, activeStory.thumbnailUrl ?: activeStory.mediaUrl, activeStory.id) { ok ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(if (ok) "هایلایت ساخته شد" else "خطا")
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showQuestionAnswersSheet) {
        VistaGlassSheet(
            onDismiss = { showQuestionAnswersSheet = false },
            isLiveMediaBackdrop = true,
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("پاسخ‌های مخاطبان", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    when {
                        isLoadingQuestionAnswers -> Box(
                            Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator(color = VistaBrandColors.ViuBlue) }
                        questionAnswersError != null -> Text(questionAnswersError.orEmpty(), color = VistaBrandColors.Coral)
                        questionAnswers.isEmpty() -> Text("هنوز پاسخی ثبت نشده است.", color = Color.White.copy(alpha = 0.65f))
                        else -> questionAnswers.forEach { ans ->
                            val ansAvatar = ans.answererAvatarUrl ?: ans.profile?.avatarUrl
                            val ansUsername = ans.answererUsername ?: ans.profile?.username.orEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (!ansAvatar.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ansAvatar,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(32.dp).clip(CircleShape),
                                    )
                                } else {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White)
                                }
                                Spacer(Modifier.width(2.dp))
                                Column {
                                    Text(ansUsername, color = Color.White.copy(alpha = 0.72f), fontSize = 11.5.sp)
                                    Text(ans.answer, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
