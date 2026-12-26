package ir.coffevista.vista_native.features.stories.ui.player

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import ir.coffevista.vista_native.features.feed.ui.components.FeedVideoPlaybackCoordinator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.common.toSafeUserError
import ir.coffevista.vista_native.core.designsystem.component.VistaReportReasonDialog
import ir.coffevista.vista_native.core.designsystem.component.VistaVerificationBadge
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.data.StorySecurityGuard
import ir.coffevista.vista_native.features.stories.domain.HighlightDto
import ir.coffevista.vista_native.features.stories.domain.StoryMediaType
import ir.coffevista.vista_native.features.stories.domain.StoryPrivacyType
import ir.coffevista.vista_native.features.stories.domain.StoryQuestionAnswerDto
import ir.coffevista.vista_native.features.stories.domain.StoryReplyAccessDto
import ir.coffevista.vista_native.features.stories.domain.StoryUser
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryStage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

@OptIn(
    UnstableApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
    ExperimentalLayoutApi::class,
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
    viewModel: StoryPlayerViewModel = androidx.hilt.navigation.compose.hiltViewModel(),
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeStoryUsersFlow by viewModel.activeStoryUsers.collectAsStateWithLifecycle()
    val liveSourceUsers = customStoryUsers ?: activeStoryUsersFlow
    val currentUserId = viewModel.currentUserId
    val repository = viewModel.repository

    // Freeze user order by userId at session entry so background refreshes (e.g. an upload
    // finishing) NEVER shift the viewer onto a different person mid-story!
    val sessionUserOrder = remember(customStoryUsers != null) {
        liveSourceUsers.map { it.id }
    }
    val orderedUsers = remember(sessionUserOrder, liveSourceUsers) {
        val byId = liveSourceUsers.associateBy { it.id }
        val frozen = sessionUserOrder.mapNotNull { byId[it]?.takeIf { u -> u.stories.isNotEmpty() } }
        frozen.ifEmpty { liveSourceUsers.filter { it.stories.isNotEmpty() } }
    }

    if (orderedUsers.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val initialTargetUserId = remember {
        liveSourceUsers.getOrNull(initialUserIndex.coerceIn(0, (liveSourceUsers.size - 1).coerceAtLeast(0)))?.id
    }
    val resolvedInitialPage = remember(initialTargetUserId) {
        orderedUsers.indexOfFirst { it.id == initialTargetUserId }
            .takeIf { it >= 0 }
            ?: initialUserIndex.coerceIn(0, (orderedUsers.size - 1).coerceAtLeast(0))
    }

    val pagerState = rememberPagerState(
        initialPage = resolvedInitialPage.coerceIn(0, (orderedUsers.size - 1).coerceAtLeast(0)),
        pageCount = { orderedUsers.size },
    )

    // Per-user story index map so switching users back/forth is clean and predictable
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
    var videoRetryKey by remember(activeStory.id) { mutableIntStateOf(0) }
    var isBuffering by remember(activeStory.id) { mutableStateOf(false) }
    var isAppInForeground by remember { mutableStateOf(true) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    var isQuestionDialogOpen by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showAddToHighlightDialog by remember { mutableStateOf(false) }
    var showNewHighlightDialog by remember { mutableStateOf(false) }
    var newHighlightTitle by remember { mutableStateOf("") }
    var userHighlights by remember { mutableStateOf<List<HighlightDto>>(emptyList()) }
    val currentProgressState = remember(activeStory.id) { mutableFloatStateOf(0f) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var showQuestionAnswersSheet by remember { mutableStateOf(false) }
    var questionAnswers by remember { mutableStateOf<List<StoryQuestionAnswerDto>>(emptyList()) }
    var questionAnswersError by remember { mutableStateOf<String?>(null) }
    var isLoadingQuestionAnswers by remember { mutableStateOf(false) }
    var isCaptionExpanded by remember(activeStory.id) { mutableStateOf(false) }

    // Story Reply State (fully hardened: focus pauses timer, text survives failures, server access check)
    var replyText by remember(activeStory.id) { mutableStateOf("") }
    var isReplyFocused by remember { mutableStateOf(false) }
    var isSendingReply by remember { mutableStateOf(false) }
    var showQuickReactionsBar by remember { mutableStateOf(false) }
    var replyAccess by remember(activeStory.id) {
        mutableStateOf(StoryReplyAccessDto(canReply = activeStory.viewerCanReply, reason = null))
    }
    var replyFeedbackMessage by remember { mutableStateOf<String?>(null) }
    var replyFeedbackIsError by remember { mutableStateOf(false) }

    val likedByStoryId = remember { mutableStateMapOf<String, Boolean>() }
    val isLiked = likedByStoryId[activeStory.id] == true

    var floatingReaction by remember(activeStory.id) { mutableStateOf<String?>(null) }
    var floatingReactionBurstKey by remember { mutableIntStateOf(0) }
    val burstProgress = remember { Animatable(0f) }

    val isImeOpen = WindowInsets.isImeVisible

    LaunchedEffect(activeStory.id) {
        if (!isOwnStory) {
            viewModel.checkReplyAccess(activeStory.id, activeStory.viewerCanReply) { access ->
                replyAccess = access
            }
        }
    }

    LaunchedEffect(replyFeedbackMessage) {
        if (replyFeedbackMessage != null) {
            delay(2600L)
            replyFeedbackMessage = null
        }
    }

    LaunchedEffect(floatingReactionBurstKey) {
        if (floatingReactionBurstKey > 0 && floatingReaction != null) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            )
            floatingReaction = null
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isAppInForeground = false
                Lifecycle.Event.ON_RESUME -> isAppInForeground = true
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val isPagerScrolling = pagerState.isScrollInProgress
    val isPlaybackPaused = isHoldPaused ||
        isPagerScrolling ||
        isQuestionDialogOpen ||
        showOptionsSheet ||
        showDeleteDialog ||
        showReportDialog ||
        showViewersSheet ||
        showAddToHighlightDialog ||
        showNewHighlightDialog ||
        showQuestionAnswersSheet ||
        isCaptionExpanded ||
        isReplyFocused ||
        isImeOpen ||
        isSendingReply ||
        replyText.isNotBlank() ||
        !isAppInForeground

    val safeMediaUrl = remember(activeStory.mediaUrl) {
        StorySecurityGuard.normalizeSafeHttpUrl(activeStory.mediaUrl)
    }
    val safeThumbnailUrl = remember(activeStory.thumbnailUrl) {
        StorySecurityGuard.normalizeSafeHttpUrl(activeStory.thumbnailUrl)
    }
    val musicElement = remember(activeStory.id) {
        activeStory.interactiveElements.firstOrNull { it.type == "music" }?.music
    }
    val safeMusicUrl = remember(activeStory.musicUrl, musicElement?.musicUrl) {
        StorySecurityGuard.normalizeSafeHttpUrl(activeStory.musicUrl ?: musicElement?.musicUrl)
    }
    val hasMusic = safeMusicUrl != null
    val hasVisibleMusicSticker = remember(activeStory.interactiveElements) {
        activeStory.interactiveElements.any { it.type == "music" }
    }

    val mediaCacheDataSourceFactory = remember(context) {
        FeedVideoPlaybackCoordinator.buildCacheDataSourceFactory(context)
    }

    // Smart preload: warm next story (and next user's first story) — images via Coil and
    // videos via Media3 CacheWriter into the shared 250MB SimpleCache for instant switching.
    val preloadedVideoUrls = remember { mutableSetOf<String>() }
    LaunchedEffect(activeUser.id, currentStoryIndex, pagerState.currentPage, orderedUsers) {
        val candidates = buildList {
            activeUser.stories.getOrNull(currentStoryIndex + 1)?.let(::add)
            val nextUserFirst = orderedUsers.getOrNull(pagerState.currentPage + 1)?.stories?.firstOrNull()
            if (nextUserFirst != null && none { it.id == nextUserFirst.id }) {
                add(nextUserFirst)
            }
        }
        for (candidate in candidates) {
            val thumbUrl = StorySecurityGuard.normalizeSafeHttpUrl(candidate.thumbnailUrl)
            if (thumbUrl != null) {
                context.imageLoader.enqueue(
                    ImageRequest.Builder(context).data(thumbUrl).build(),
                )
            }
            val url = StorySecurityGuard.normalizeSafeHttpUrl(candidate.mediaUrl) ?: continue
            if (candidate.mediaType != StoryMediaType.Video) {
                context.imageLoader.enqueue(
                    ImageRequest.Builder(context).data(url).build(),
                )
            } else if (preloadedVideoUrls.add(url)) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        val cacheDs = (mediaCacheDataSourceFactory as? CacheDataSource.Factory)
                            ?.createDataSource() ?: return@runCatching
                        val dataSpec = DataSpec.Builder()
                            .setUri(Uri.parse(url))
                            .setPosition(0L)
                            .setLength(STORY_VIDEO_PRELOAD_BYTES)
                            .build()
                        val writer = CacheWriter(cacheDs, dataSpec, null, null)
                        writer.cache()
                    }.onFailure {
                        preloadedVideoUrls.remove(url)
                    }
                }
            }
        }
    }

    // Video Player backed by shared Media3 SimpleCache, proper error handling & FIT scaling
    val exoPlayer = remember(activeStory.id, videoRetryKey, safeMediaUrl) {
        if (activeStory.mediaType == StoryMediaType.Video && safeMediaUrl != null) {
            videoFailed = false
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(mediaCacheDataSourceFactory))
                .build()
                .apply {
                    setMediaItem(MediaItem.fromUri(Uri.parse(safeMediaUrl)))
                    videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                    volume = if (isMuted || hasMusic) 0f else 1f
                    addListener(object : Player.Listener {
                        override fun onPlaybackStateChanged(state: Int) {
                            isBuffering = state == Player.STATE_BUFFERING
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            isBuffering = false
                            videoFailed = true
                        }
                    })
                    prepare()
                    playWhenReady = isAppInForeground
                }
        } else null
    }

    // Music Audio Player backed by shared Media3 SimpleCache with safe URL validation & error fallback
    val musicPlayer = remember(activeStory.id, safeMusicUrl) {
        if (safeMusicUrl != null) {
            val baseItem = MediaItem.fromUri(Uri.parse(safeMusicUrl))
            val startMs = musicElement?.startMs ?: 0
            val endMs = musicElement?.endMs ?: 0
            val clippedItem = if (startMs > 0 || endMs > startMs) {
                val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs.coerceAtLeast(0).toLong())
                if (endMs > startMs) {
                    clipBuilder.setEndPositionMs(endMs.toLong())
                }
                baseItem.buildUpon()
                    .setClippingConfiguration(clipBuilder.build())
                    .build()
            } else {
                baseItem
            }
            ExoPlayer.Builder(context)
                .setMediaSourceFactory(DefaultMediaSourceFactory(mediaCacheDataSourceFactory))
                .build()
                .apply {
                    setMediaItem(clippedItem)
                    volume = if (isMuted) 0f else 1f
                    repeatMode = Player.REPEAT_MODE_ONE
                    addListener(object : Player.Listener {
                        override fun onPlayerError(error: PlaybackException) {
                            // Silently degrade music track without blocking visual story playback
                        }
                    })
                    prepare()
                    playWhenReady = isAppInForeground
                }
        } else null
    }

    LaunchedEffect(isMuted, exoPlayer, musicPlayer, hasMusic) {
        exoPlayer?.volume = if (isMuted || hasMusic) 0f else 1f
        musicPlayer?.volume = if (isMuted) 0f else 1f
    }

    // Synchronous pause on backgrounding & clean stop/release on dispose so audio/decoders never leak
    DisposableEffect(lifecycleOwner, exoPlayer, musicPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                runCatching { exoPlayer?.pause() }
                runCatching { musicPlayer?.pause() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                exoPlayer?.volume = 0f
                exoPlayer?.stop()
                exoPlayer?.clearMediaItems()
                exoPlayer?.release()
            }
            runCatching {
                musicPlayer?.volume = 0f
                musicPlayer?.stop()
                musicPlayer?.clearMediaItems()
                musicPlayer?.release()
            }
        }
    }

    // Mark as viewed
    LaunchedEffect(activeStory.id) {
        repository.markStoryAsViewed(activeStory.id, currentUserId)
    }

    fun goToNextStory() {
        val currentList = orderedUsers.getOrNull(pagerState.currentPage)?.stories.orEmpty()
        if (currentStoryIndex < currentList.lastIndex) {
            storyIndicesByUser[activeUser.id] = currentStoryIndex + 1
            currentProgressState.floatValue = 0f
        } else if (pagerState.currentPage < orderedUsers.lastIndex) {
            val targetPage = pagerState.currentPage + 1
            coroutineScope.launch {
                pagerState.animateScrollToPage(targetPage)
            }
            currentProgressState.floatValue = 0f
        } else {
            onClose()
        }
    }

    fun goToPreviousStory() {
        if (currentStoryIndex > 0) {
            storyIndicesByUser[activeUser.id] = currentStoryIndex - 1
            currentProgressState.floatValue = 0f
        } else if (pagerState.currentPage > 0) {
            val prevPage = pagerState.currentPage - 1
            val prevUser = orderedUsers.getOrNull(prevPage)
            if (prevUser != null) {
                pendingLastStoryUserId.value = prevUser.id
            }
            coroutineScope.launch {
                pagerState.animateScrollToPage(prevPage)
            }
            currentProgressState.floatValue = 0f
        } else {
            currentProgressState.floatValue = 0f
        }
    }

    fun sendReply() {
        val trimmed = replyText.trim()
        if (trimmed.isEmpty() || isSendingReply || !replyAccess.canReply) return
        isSendingReply = true
        val targetStoryId = activeStory.id
        viewModel.replyToStory(targetStoryId, trimmed) { success, err ->
            isSendingReply = false
            if (success) {
                if (activeStory.id == targetStoryId) {
                    replyText = ""
                }
                focusManager.clearFocus(force = true)
                replyFeedbackIsError = false
                replyFeedbackMessage = "پاسخ شما ارسال شد"
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                // Keep replyText intact so user never loses their message on failure!
                replyFeedbackIsError = true
                replyFeedbackMessage = err ?: "خطا در ارسال پاسخ"
            }
        }
    }

    fun triggerReactionBurst(emoji: String, apiValue: String) {
        floatingReaction = emoji
        floatingReactionBurstKey++
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.reactToStory(activeStory.id, apiValue) { success, err ->
            if (!success) {
                replyFeedbackIsError = true
                replyFeedbackMessage = err ?: "خطا در ثبت واکنش"
            }
        }
    }

    val updatedGoToNext by rememberUpdatedState(::goToNextStory)
    val updatedGoToPrevious by rememberUpdatedState(::goToPreviousStory)

    // Timer & Progress Engine
    LaunchedEffect(activeStory.id, isPlaybackPaused, videoFailed, imageFailed, pagerState.currentPage, currentStoryIndex) {
        if (isPlaybackPaused) {
            exoPlayer?.pause()
            musicPlayer?.pause()
            return@LaunchedEffect
        } else {
            if (!videoFailed) exoPlayer?.play()
            musicPlayer?.play()
        }

        val isVideo = activeStory.mediaType == StoryMediaType.Video
        if (isVideo) {
            if (exoPlayer == null || videoFailed) {
                // Do not spin forever on broken video URL or playback error
                return@LaunchedEffect
            }
            while (isActive && !isPlaybackPaused && !videoFailed) {
                if (exoPlayer.playbackState == Player.STATE_READY && exoPlayer.duration > 0L) {
                    val duration = exoPlayer.duration.coerceAtLeast(1L)
                    currentProgressState.floatValue = (exoPlayer.currentPosition.toFloat() / duration).coerceIn(0f, 1f)
                }
                if (exoPlayer.playbackState == Player.STATE_ENDED || currentProgressState.floatValue >= 1f) {
                    updatedGoToNext()
                    break
                }
                delay(30)
            }
        } else {
            if (safeMediaUrl == null) {
                imageFailed = true
                return@LaunchedEffect
            }
            while (!isImageReady && !imageFailed && isActive && !isPlaybackPaused) {
                delay(40)
            }
            if (imageFailed) return@LaunchedEffect

            val totalDurationMs = if (hasMusic) 10_000L else 5_000L
            val stepMs = 30L
            var elapsed = (currentProgressState.floatValue * totalDurationMs).toLong()

            while (isActive && !isPlaybackPaused && elapsed < totalDurationMs) {
                delay(stepMs)
                elapsed += stepMs
                currentProgressState.floatValue = (elapsed.toFloat() / totalDurationMs).coerceIn(0f, 1f)
            }

            if (currentProgressState.floatValue >= 1f && !isPlaybackPaused) {
                updatedGoToNext()
            }
        }
    }

    val holdScaleState = animateFloatAsState(
        targetValue = if (isHoldPaused) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "story-hold-scale",
    )
    var likeBounceTarget by remember { mutableFloatStateOf(1f) }
    val likePopScaleState = animateFloatAsState(
        targetValue = likeBounceTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        finishedListener = { likeBounceTarget = 1f },
        label = "story-like-pop",
    )

    val dragBackdropAlpha = (1f - (dragOffsetY.coerceAtLeast(0f) / 480f)).coerceIn(0.3f, 1f)
    val dynamicCornerRadius = ((dragOffsetY.coerceAtLeast(0f) / 14f).coerceIn(0f, 28f)).dp

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .navigationBarsPadding()
                        .imePadding(),
                )
            },
            containerColor = Color.Black.copy(alpha = dragBackdropAlpha),
            modifier = modifier.fillMaxSize(),
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .pointerInput(isOwnStory) {
                        detectDragGestures(
                            onDragStart = { dragOffsetY = 0f },
                            onDragCancel = { dragOffsetY = 0f },
                            onDragEnd = {
                                when {
                                    dragOffsetY > 140f -> onClose()
                                    dragOffsetY < -140f && isOwnStory -> {
                                        dragOffsetY = 0f
                                        showViewersSheet = true
                                    }
                                    else -> dragOffsetY = 0f
                                }
                            },
                        ) { _, dragAmount ->
                            if (!isImeOpen) {
                                dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-280f, 400f)
                            }
                        }
                    },
            ) {
                // HorizontalPager with 3D Cube Transition across Story Users
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationY = dragOffsetY
                            val s = (1f - (dragOffsetY.absoluteValue / 1400f)).coerceIn(0.75f, 1f) * holdScaleState.value
                            scaleX = s
                            scaleY = s
                        },
                    beyondViewportPageCount = 1,
                ) { page ->
                    val pageUser = orderedUsers.getOrNull(page) ?: return@HorizontalPager
                    val pageStoryIdx = (storyIndicesByUser[pageUser.id]
                        ?: pageUser.stories.indexOfFirst { !it.isViewed }.takeIf { it >= 0 }
                        ?: 0).coerceIn(0, (pageUser.stories.size - 1).coerceAtLeast(0))
                    val pageStory = pageUser.stories.getOrNull(pageStoryIdx) ?: return@HorizontalPager
                    val isCurrentPage = page == pagerState.currentPage
                    val pageMediaUrl = StorySecurityGuard.normalizeSafeHttpUrl(pageStory.mediaUrl)
                    val pageThumbUrl = StorySecurityGuard.normalizeSafeHttpUrl(pageStory.thumbnailUrl)
                    val videoTransformElement = remember(pageStory.id) {
                        pageStory.interactiveElements.firstOrNull { it.type == "media_transform" }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                cameraDistance = 16f * density
                                transformOrigin = TransformOrigin(
                                    pivotFractionX = if (pageOffset > 0f) 1f else 0f,
                                    pivotFractionY = 0.5f,
                                )
                                rotationY = (-pageOffset * 32f).coerceIn(-38f, 38f)
                                alpha = (1f - pageOffset.absoluteValue * 0.25f).coerceIn(0.6f, 1f)
                            },
                    ) {
                        StoryStage(
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = (16.dp + dynamicCornerRadius),
                        ) { stage ->
                            // Instant blurred thumbnail backdrop while full media loads
                            if (pageThumbUrl != null && (!isCurrentPage || (!isImageReady && pageStory.mediaType != StoryMediaType.Video) || isBuffering)) {
                                AsyncImage(
                                    model = pageThumbUrl,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .blur(18.dp),
                                    contentScale = ContentScale.Crop,
                                )
                            }

                            if (isCurrentPage && pageStory.mediaType == StoryMediaType.Video && exoPlayer != null && !videoFailed) {
                                val tScale = videoTransformElement?.scale ?: 1f
                                val tRot = videoTransformElement?.rotation ?: 0f
                                val tCx = videoTransformElement?.xNorm ?: 0.5f
                                val tCy = videoTransformElement?.yNorm ?: 0.5f
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            player = exoPlayer
                                            useController = false
                                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                            layoutParams = FrameLayout.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            translationX = (tCx - 0.5f) * stage.width
                                            translationY = (tCy - 0.5f) * stage.height
                                            scaleX = tScale
                                            scaleY = tScale
                                            rotationZ = tRot
                                        },
                                )
                            } else if (pageMediaUrl != null && !(isCurrentPage && (imageFailed || videoFailed))) {
                                AsyncImage(
                                    model = if (pageStory.mediaType == StoryMediaType.Video && !isCurrentPage) pageThumbUrl ?: pageMediaUrl else pageMediaUrl,
                                    contentDescription = "استوری",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                    onSuccess = { if (isCurrentPage) { isImageReady = true; imageFailed = false } },
                                    onError = { if (isCurrentPage) { imageFailed = true; isImageReady = false } },
                                )
                            }

                            if (isCurrentPage && (imageFailed || videoFailed || pageMediaUrl == null)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color(0xFF0E1016)),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = if (pageStory.mediaType == StoryMediaType.Video) {
                                            "پخش این ویدیو با خطا مواجه شد"
                                        } else {
                                            "بارگذاری تصویر استوری ناموفق بود"
                                        },
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 14.sp,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    TextButton(
                                        onClick = {
                                            if (pageStory.mediaType == StoryMediaType.Video) {
                                                videoFailed = false
                                                videoRetryKey++
                                            } else {
                                                imageFailed = false
                                                isImageReady = false
                                            }
                                        },
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, tint = VistaBrandColors.ViuBlue)
                                        Spacer(Modifier.width(6.dp))
                                        Text("تلاش مجدد", color = VistaBrandColors.ViuBlue, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else if (isCurrentPage && (isBuffering || (pageStory.mediaType != StoryMediaType.Video && !isImageReady))) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(36.dp),
                                        strokeWidth = 3.dp,
                                    )
                                }
                            }
                        }

                        // Tap Areas (only active on the current page) with 200ms delayed UI hide so normal taps never flicker!
                        if (isCurrentPage) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.32f)
                                        .fillMaxSize()
                                        .pointerInput(activeStory.id) {
                                            detectTapGestures(
                                                onPress = {
                                                    isHoldPaused = true
                                                    val hideJob = coroutineScope.launch {
                                                        delay(200L)
                                                        isUiHiddenForHold = true
                                                    }
                                                    tryAwaitRelease()
                                                    hideJob.cancel()
                                                    isHoldPaused = false
                                                    isUiHiddenForHold = false
                                                },
                                                onTap = {
                                                    if (isImeOpen) {
                                                        focusManager.clearFocus(force = true)
                                                    } else {
                                                        updatedGoToPrevious()
                                                    }
                                                },
                                            )
                                        },
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(0.68f)
                                        .fillMaxSize()
                                        .pointerInput(activeStory.id) {
                                            detectTapGestures(
                                                onPress = {
                                                    isHoldPaused = true
                                                    val hideJob = coroutineScope.launch {
                                                        delay(200L)
                                                        isUiHiddenForHold = true
                                                    }
                                                    tryAwaitRelease()
                                                    hideJob.cancel()
                                                    isHoldPaused = false
                                                    isUiHiddenForHold = false
                                                },
                                                onTap = {
                                                    if (isImeOpen) {
                                                        focusManager.clearFocus(force = true)
                                                    } else {
                                                        updatedGoToNext()
                                                    }
                                                },
                                            )
                                        },
                                )
                            }

                            if (pageStory.interactiveElements.isNotEmpty()) {
                                StoryElementsOverlay(
                                    elements = pageStory.interactiveElements,
                                    isAuthor = isOwnStory || (currentUserId.isNotBlank() && pageStory.userId == currentUserId),
                                    onPollVote = { elementId, optionIndex ->
                                        coroutineScope.launch {
                                            repository.votePoll(pageStory.id, elementId, optionIndex)
                                        }
                                    },
                                    onQuestionAnswer = { elementId, answer ->
                                        viewModel.answerQuestion(pageStory.id, elementId, answer) { success, err ->
                                            replyFeedbackIsError = !success
                                            replyFeedbackMessage = if (success) "پاسخ شما با موفقیت ثبت شد"
                                            else (err ?: "خطا در ثبت پاسخ")
                                        }
                                    },
                                    onViewQuestionAnswers = { _ ->
                                        isLoadingQuestionAnswers = true
                                        questionAnswersError = null
                                        showQuestionAnswersSheet = true
                                        viewModel.loadQuestionAnswers(pageStory.id) { res ->
                                            res.onSuccess { list ->
                                                questionAnswers = list
                                                questionAnswersError = null
                                            }.onFailure { err ->
                                                questionAnswersError = err.toSafeUserError("خطا در دریافت پاسخ‌ها")
                                            }
                                            isLoadingQuestionAnswers = false
                                        }
                                    },
                                    onLinkClick = onOpenLink,
                                    onMentionClick = onOpenProfile,
                                    onHashtagClick = onOpenHashtag,
                                    onLocationClick = { loc ->
                                        onOpenLocation(loc.name, loc.latitude, loc.longitude)
                                    },
                                    onReactionClick = { emoji ->
                                        triggerReactionBurst(emoji, emoji)
                                    },
                                    onDialogVisibilityChanged = { visible ->
                                        isQuestionDialogOpen = visible
                                    },
                                )
                            }
                        }
                    }
                }

                // Animated Floating Reaction Burst (rises and fades cleanly over the stage)
                val activeBurstEmoji = floatingReaction
                if (activeBurstEmoji != null) {
                    val bp = burstProgress.value
                    Text(
                        text = activeBurstEmoji,
                        fontSize = 68.sp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                translationY = -180f * bp
                                val sc = if (bp < 0.25f) 0.5f + (bp / 0.25f) * 0.75f else 1.25f - (bp - 0.25f) * 0.35f
                                scaleX = sc
                                scaleY = sc
                                alpha = (1f - (bp - 0.45f).coerceAtLeast(0f) / 0.55f).coerceIn(0f, 1f)
                            },
                    )
                }

                // Top Gradient Scrim & Header
                AnimatedVisibility(
                    visible = !isUiHiddenForHold,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(160)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    val isCloseFriendsStory = activeStory.privacyType == StoryPrivacyType.CloseFriends
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                                ),
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        StoryProgressBar(
                            totalCount = activeUser.stories.size,
                            currentIndex = currentStoryIndex,
                            progressProvider = { currentProgressState.floatValue },
                            activeColor = if (isCloseFriendsStory) Color(0xFF2ECC71) else Color.White,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenProfile(activeUser.id) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .border(
                                            width = 2.dp,
                                            color = if (isCloseFriendsStory) Color(0xFF2ECC71) else Color.White,
                                            shape = CircleShape,
                                        )
                                        .clip(CircleShape)
                                        .background(Color(0xFF2B2F3C)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!activeUser.avatarUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = activeUser.avatarUrl,
                                            contentDescription = activeUser.username,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            contentScale = ContentScale.Crop,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = activeUser.username,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (activeUser.isVerified || activeUser.isPremium) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            StoryVerificationBadge(
                                                isVerified = activeUser.isVerified,
                                                verificationTypeRaw = activeUser.verificationTypeRaw,
                                                role = activeUser.role ?: activeUser.accountType,
                                                isPremium = activeUser.isPremium,
                                                size = 14.dp,
                                            )
                                        }
                                        if (isCloseFriendsStory) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF1F8B4C))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp),
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = "نزدیک",
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = formatStoryTimeAgo(activeStory.createdAt),
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 11.5.sp,
                                        )
                                        val storyLocation = activeStory.location
                                            ?: activeStory.interactiveElements.firstOrNull { it.type == "location" }?.location
                                        if (storyLocation != null && storyLocation.name.isNotBlank()) {
                                            Text(" • ", color = Color.White.copy(alpha = 0.6f), fontSize = 11.5.sp)
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        onOpenLocation(
                                                            storyLocation.name,
                                                            storyLocation.latitude,
                                                            storyLocation.longitude,
                                                        )
                                                    }
                                                    .padding(horizontal = 3.dp, vertical = 1.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = "موقعیت مکانی",
                                                    tint = Color.White.copy(alpha = 0.9f),
                                                    modifier = Modifier.size(12.dp),
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = storyLocation.name,
                                                    color = Color.White.copy(alpha = 0.9f),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    val headerMusicTitle = activeStory.musicTitle?.takeIf { it.isNotBlank() && hasMusic && !hasVisibleMusicSticker }
                                    if (headerMusicTitle != null) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp),
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = headerMusicTitle,
                                                color = Color.White.copy(alpha = 0.92f),
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (activeStory.mediaType == StoryMediaType.Video || hasMusic) {
                                    IconButton(onClick = { isMuted = !isMuted }) {
                                        Icon(
                                            imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                            contentDescription = if (isMuted) "صدادار کردن" else "بی‌صدا کردن",
                                            tint = Color.White,
                                        )
                                    }
                                }
                                IconButton(onClick = { showOptionsSheet = true }) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "گزینه‌ها",
                                        tint = Color.White,
                                    )
                                }
                                IconButton(onClick = onClose) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "بستن",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Gradient Scrim, Caption, Glass Feedback Pill, and Reply / Viewers Bar
                AnimatedVisibility(
                    visible = !isUiHiddenForHold,
                    enter = fadeIn(tween(160)),
                    exit = fadeOut(tween(160)),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f)),
                                ),
                            )
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Floating Feedback Pill (always visible ABOVE the keyboard!)
                        AnimatedVisibility(
                            visible = replyFeedbackMessage != null,
                            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                            exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (replyFeedbackIsError) Color(0xE63D1719)
                                        else Color(0xE6142A20),
                                    )
                                    .border(
                                        1.dp,
                                        if (replyFeedbackIsError) Color(0xFFFF8A80).copy(alpha = 0.45f)
                                        else Color(0xFF2ECC71).copy(alpha = 0.5f),
                                        RoundedCornerShape(20.dp),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (!replyFeedbackIsError) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF2ECC71),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = replyFeedbackMessage.orEmpty(),
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        // Story Caption (previously ignored in UI)
                        val storyCaption = activeStory.caption?.trim()?.takeIf { it.isNotBlank() }
                        if (storyCaption != null && !isImeOpen) {
                            Text(
                                text = storyCaption,
                                color = Color.White.copy(alpha = 0.94f),
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                maxLines = if (isCaptionExpanded) 8 else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black.copy(alpha = 0.36f))
                                    .clickable { isCaptionExpanded = !isCaptionExpanded }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }

                        if (isOwnStory) {
                            // Glass Own-Story Actions Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                                        .clickable { showViewersSheet = true }
                                        .padding(vertical = 12.dp, horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "بازدیدکنندگان (${activeStory.viewsCount.toPersianDigits()})",
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.loadUserHighlights { userHighlights = it }
                                        showAddToHighlightDialog = true
                                    },
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bookmark,
                                        contentDescription = "افزودن به هایلایت",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                IconButton(
                                    onClick = { showDeleteDialog = true },
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x55E53935))
                                        .border(0.8.dp, Color(0x88FF8A80), CircleShape),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "حذف استوری",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        } else {
                            // Collapsible Quick Reactions (shown when replying or toggled, never obstructing clean media)
                            AnimatedVisibility(
                                visible = isReplyFocused || showQuickReactionsBar || isImeOpen,
                                enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.92f),
                                exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(Color(0xC012141E))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    STORY_QUICK_REACTIONS.forEach { reaction ->
                                        IconButton(
                                            onClick = {
                                                showQuickReactionsBar = false
                                                if (reaction.apiValue == "heart") {
                                                    likedByStoryId[activeStory.id] = true
                                                }
                                                triggerReactionBurst(reaction.emoji, reaction.apiValue)
                                            },
                                            modifier = Modifier
                                                .size(40.dp)
                                                .vistaPressScale(pressedScale = 0.88f),
                                        ) {
                                            Text(reaction.emoji, fontSize = 23.sp)
                                        }
                                    }
                                }
                            }

                            // Modern Glass Reply Capsule & Heart Button
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (replyAccess.canReply) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(Color(0x88141722))
                                            .border(
                                                width = 1.dp,
                                                color = if (isReplyFocused) Color.White.copy(alpha = 0.72f)
                                                else Color.White.copy(alpha = 0.28f),
                                                shape = RoundedCornerShape(24.dp),
                                            )
                                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.weight(1f),
                                            contentAlignment = Alignment.CenterStart,
                                        ) {
                                            if (replyText.isEmpty()) {
                                                Text(
                                                    text = "پاسخ به ${activeUser.username}…",
                                                    color = Color.White.copy(alpha = 0.62f),
                                                    fontSize = 13.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            BasicTextField(
                                                value = replyText,
                                                onValueChange = { next ->
                                                    replyText = next.take(StoryPlayerViewModel.MAX_REPLY_LENGTH)
                                                },
                                                singleLine = true,
                                                enabled = !isSendingReply,
                                                textStyle = TextStyle(
                                                    color = Color.White,
                                                    fontSize = 13.5.sp,
                                                ),
                                                cursorBrush = SolidColor(VistaBrandColors.Coral),
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                                keyboardActions = KeyboardActions(onSend = { sendReply() }),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .onFocusChanged { focusState ->
                                                        isReplyFocused = focusState.isFocused
                                                    },
                                            )
                                        }

                                        if (isSendingReply) {
                                            Box(
                                                modifier = Modifier.size(36.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                CircularProgressIndicator(
                                                    color = VistaBrandColors.Coral,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        } else if (replyText.isNotBlank()) {
                                            IconButton(
                                                onClick = ::sendReply,
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(VistaBrandColors.Coral),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                                    contentDescription = "ارسال پاسخ",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(24.dp))
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = replyAccess.reason?.takeIf { it.isNotBlank() }
                                                ?: "امکان ارسال پاسخ برای این استوری غیرفعال است",
                                            color = Color.White.copy(alpha = 0.68f),
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .vistaPressScale(pressedScale = 0.90f)
                                        .clip(CircleShape)
                                        .background(Color(0x88141722))
                                        .border(0.8.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                        .pointerInput(activeStory.id, isLiked) {
                                            detectTapGestures(
                                                onLongPress = {
                                                    showQuickReactionsBar = !showQuickReactionsBar
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onTap = {
                                                    val previous = isLiked
                                                    val next = !previous
                                                    likedByStoryId[activeStory.id] = next
                                                    if (next) {
                                                        likeBounceTarget = 1.24f
                                                        floatingReaction = "❤️"
                                                        floatingReactionBurstKey++
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        viewModel.reactToStory(activeStory.id, "heart") { success, err ->
                                                            if (!success) {
                                                                likedByStoryId[activeStory.id] = previous
                                                                replyFeedbackIsError = true
                                                                replyFeedbackMessage = err ?: "خطا در ثبت لایک"
                                                            }
                                                        }
                                                    } else {
                                                        viewModel.removeReaction(activeStory.id) { success, err ->
                                                            if (!success) {
                                                                likedByStoryId[activeStory.id] = previous
                                                                replyFeedbackIsError = true
                                                                replyFeedbackMessage = err ?: "خطا در حذف لایک"
                                                            }
                                                        }
                                                    }
                                                },
                                            )
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "لایک",
                                        tint = if (isLiked) VistaBrandColors.Coral else Color.White,
                                        modifier = Modifier
                                            .size(23.dp)
                                            .graphicsLayer {
                                                val s = likePopScaleState.value
                                                scaleX = s
                                                scaleY = s
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Viewers Bottom Sheet
            if (showViewersSheet) {
                StoryViewersBottomSheet(
                    storyId = activeStory.id,
                    repository = repository,
                    onDismiss = { showViewersSheet = false },
                    onUserClick = { userId ->
                        showViewersSheet = false
                        onOpenProfile(userId)
                    },
                )
            }

            // Question Answers Bottom Sheet for Author (with real error state + retry)
            if (showQuestionAnswersSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showQuestionAnswersSheet = false },
                    containerColor = Color(0xF5151722),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(20.dp),
                    ) {
                        Text(
                            text = "پاسخ‌های دریافتی به سوال",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            thickness = 0.6.dp,
                            color = Color.White.copy(alpha = 0.1f),
                        )
                        when {
                            isLoadingQuestionAnswers -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = VistaBrandColors.ViuBlue)
                            }
                            questionAnswersError != null -> Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(questionAnswersError.orEmpty(), color = Color(0xFFFF8A80), fontSize = 13.5.sp)
                                Spacer(Modifier.height(8.dp))
                                TextButton(
                                    onClick = {
                                        isLoadingQuestionAnswers = true
                                        questionAnswersError = null
                                        viewModel.loadQuestionAnswers(activeStory.id) { res ->
                                            res.onSuccess {
                                                questionAnswers = it
                                                questionAnswersError = null
                                            }.onFailure { err ->
                                                questionAnswersError = err.toSafeUserError("خطا در دریافت پاسخ‌ها")
                                            }
                                            isLoadingQuestionAnswers = false
                                        }
                                    },
                                ) {
                                    Text("تلاش مجدد", color = VistaBrandColors.ViuBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                            questionAnswers.isEmpty() -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "هنوز پاسخی برای این سوال ثبت نشده است",
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 13.5.sp,
                                )
                            }
                            else -> Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 340.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                questionAnswers.forEach { item ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.6.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp)),
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = item.resolvedUserId.isNotBlank()) {
                                                        showQuestionAnswersSheet = false
                                                        onOpenProfile(item.resolvedUserId)
                                                    },
                                            ) {
                                                val avatarUrl = item.resolvedAvatarUrl
                                                if (!avatarUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = avatarUrl,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(28.dp).clip(CircleShape),
                                                        contentScale = ContentScale.Crop,
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                }
                                                Text(
                                                    text = item.resolvedUsername?.let { "@$it" } ?: "کاربر ناشناس",
                                                    color = Color.White,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = item.answer,
                                                color = Color.White.copy(alpha = 0.9f),
                                                fontSize = 14.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Options Bottom Sheet
            if (showOptionsSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showOptionsSheet = false },
                    containerColor = Color(0xF5151722),
                    contentColor = Color.White,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(vertical = 8.dp),
                    ) {
                        if (isOwnStory) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOptionsSheet = false
                                        showViewersSheet = true
                                    }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("مشاهده‌کنندگان", color = Color.White, fontSize = 15.sp)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOptionsSheet = false
                                        viewModel.loadUserHighlights { userHighlights = it }
                                        showAddToHighlightDialog = true
                                    }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Bookmark, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("افزودن به هایلایت", color = Color.White, fontSize = 15.sp)
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOptionsSheet = false
                                        showDeleteDialog = true
                                    }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFF6B6B))
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("حذف استوری", color = Color(0xFFFF6B6B), fontSize = 15.sp)
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showOptionsSheet = false
                                        showReportDialog = true
                                    }
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Report, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.width(16.dp))
                                Text("گزارش", color = Color.White, fontSize = 15.sp)
                            }
                        }

                        // Security: Never leak raw CDN media URLs for Close Friends stories outside the app!
                        val canShareExternally = activeStory.privacyType != StoryPrivacyType.CloseFriends && safeMediaUrl != null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showOptionsSheet = false
                                    if (!canShareExternally) {
                                        replyFeedbackIsError = true
                                        replyFeedbackMessage = "استوری‌های دوستان نزدیک قابل اشتراک‌گذاری خارجی نیستند"
                                    } else {
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, safeMediaUrl)
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "اشتراک‌گذاری استوری"))
                                    }
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = null,
                                tint = if (canShareExternally) Color.White else Color.White.copy(alpha = 0.4f),
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = if (canShareExternally) "اشتراک‌گذاری" else "اشتراک‌گذاری (غیرفعال برای دوستان نزدیک)",
                                color = if (canShareExternally) Color.White else Color.White.copy(alpha = 0.45f),
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            }

            // Add to Highlight Dialog
            if (showAddToHighlightDialog) {
                AlertDialog(
                    onDismissRequest = { showAddToHighlightDialog = false },
                    containerColor = Color(0xF5151722),
                    shape = RoundedCornerShape(22.dp),
                    title = { Text("افزودن به هایلایت", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showAddToHighlightDialog = false
                                        newHighlightTitle = ""
                                        showNewHighlightDialog = true
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = VistaBrandColors.Coral)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("هایلایت جدید…", color = VistaBrandColors.Coral, fontWeight = FontWeight.Bold)
                            }
                            userHighlights.forEach { highlight ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            showAddToHighlightDialog = false
                                            viewModel.addToHighlight(highlight, activeStory.id) { success ->
                                                replyFeedbackIsError = !success
                                                replyFeedbackMessage = if (success) "به هایلایت «${highlight.title}» اضافه شد"
                                                else "خطا در افزودن به هایلایت"
                                            }
                                        }
                                        .padding(vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(highlight.title, color = Color.White, fontSize = 14.sp)
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(onClick = { showAddToHighlightDialog = false }) {
                            Text("انصراف", color = Color.White.copy(alpha = 0.8f))
                        }
                    },
                )
            }

            // New Highlight Dialog
            if (showNewHighlightDialog) {
                AlertDialog(
                    onDismissRequest = { showNewHighlightDialog = false },
                    containerColor = Color(0xF5151722),
                    shape = RoundedCornerShape(22.dp),
                    title = { Text("عنوان هایلایت جدید", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = {
                        OutlinedTextField(
                            value = newHighlightTitle,
                            onValueChange = { newHighlightTitle = it.take(40) },
                            placeholder = { Text("مثلاً: خاطرات، سفر، کار…", color = Color.White.copy(alpha = 0.5f)) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VistaBrandColors.ViuBlue,
                                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val title = newHighlightTitle.trim()
                                if (title.isNotEmpty()) {
                                    showNewHighlightDialog = false
                                    viewModel.createHighlight(
                                        title = title,
                                        coverUrl = safeThumbnailUrl ?: safeMediaUrl,
                                        storyId = activeStory.id,
                                    ) { success ->
                                        replyFeedbackIsError = !success
                                        replyFeedbackMessage = if (success) "هایلایت «$title» ایجاد شد"
                                        else "خطا در ایجاد هایلایت"
                                    }
                                }
                            },
                        ) {
                            Text("ایجاد", color = VistaBrandColors.Coral, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNewHighlightDialog = false }) {
                            Text("انصراف", color = Color.White.copy(alpha = 0.8f))
                        }
                    },
                )
            }

            // Delete Confirmation Dialog (checks Result before advancing!)
            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    containerColor = Color(0xF5151722),
                    shape = RoundedCornerShape(22.dp),
                    title = { Text("حذف استوری", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = { Text("آیا از حذف این استوری مطمئن هستید؟", color = Color.White.copy(alpha = 0.78f)) },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                showDeleteDialog = false
                                val deletingStoryId = activeStory.id
                                val ownerId = activeUser.id
                                val prevIndex = currentStoryIndex
                                val hadMultipleStories = activeUser.stories.size > 1
                                viewModel.deleteStory(deletingStoryId) { success, err ->
                                    if (success) {
                                        if (hadMultipleStories) {
                                            storyIndicesByUser[ownerId] = prevIndex.coerceAtLeast(0)
                                            currentProgressState.floatValue = 0f
                                        } else if (orderedUsers.size <= 1) {
                                            onClose()
                                        } else {
                                            currentProgressState.floatValue = 0f
                                        }
                                        replyFeedbackIsError = false
                                        replyFeedbackMessage = "استوری حذف شد"
                                    } else {
                                        replyFeedbackIsError = true
                                        replyFeedbackMessage = err ?: "خطا در حذف استوری"
                                    }
                                }
                            },
                        ) {
                            Text("حذف", color = Color(0xFFFF6B6B), fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteDialog = false }) {
                            Text("انصراف", color = Color.White.copy(alpha = 0.85f))
                        }
                    },
                )
            }

            // Report Dialog
            if (showReportDialog) {
                VistaReportReasonDialog(
                    title = "گزارش استوری",
                    onDismiss = { showReportDialog = false },
                    onSubmit = { reason, details ->
                        showReportDialog = false
                        viewModel.reportStory(activeStory.id, reason, details ?: "") { success, err ->
                            replyFeedbackIsError = !success
                            replyFeedbackMessage = if (success) "گزارش شما با موفقیت ثبت شد"
                            else (err ?: "خطا در ثبت گزارش")
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun StoryVerificationBadge(
    isVerified: Boolean,
    verificationTypeRaw: String?,
    role: String?,
    isPremium: Boolean,
    size: Dp = 14.dp,
) {
    if (!isVerified && !isPremium) return
    val resolvedTypeRaw = verificationTypeRaw ?: if (!isVerified && isPremium) "gold" else null
    VistaVerificationBadge(
        isVerified = true,
        verificationType = resolvedTypeRaw,
        role = role,
        size = size,
        isDarkSurface = true,
    )
}

private fun formatStoryTimeAgo(createdAt: String?): String {
    if (createdAt.isNullOrBlank()) return "به‌تازگی"
    return ir.coffevista.vista_native.core.common.persianRelativeTime(createdAt).ifEmpty { "به‌تازگی" }
}

private data class StoryQuickReaction(val apiValue: String, val emoji: String)

private const val STORY_VIDEO_PRELOAD_BYTES = 1_572_864L

private val STORY_QUICK_REACTIONS = listOf(
    StoryQuickReaction("heart", "❤️"),
    StoryQuickReaction("laugh", "😂"),
    StoryQuickReaction("wow", "😮"),
    StoryQuickReaction("sad", "😢"),
    StoryQuickReaction("fire", "🔥"),
)
