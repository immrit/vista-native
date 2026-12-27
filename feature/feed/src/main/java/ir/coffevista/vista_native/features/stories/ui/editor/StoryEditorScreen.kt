package ir.coffevista.vista_native.features.stories.ui.editor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AddLocation
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import ir.coffevista.vista_native.core.common.toJalali
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassDialog
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassPillButton
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassSheet
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTextField
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.data.StorySecurityGuard
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.domain.StoryPoll
import ir.coffevista.vista_native.features.stories.domain.StoryPollOption
import ir.coffevista.vista_native.features.stories.ui.canvas.SnapGuides
import ir.coffevista.vista_native.features.stories.ui.canvas.SnapState
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryHaptics
import ir.coffevista.vista_native.features.stories.ui.render.HybridPhotoExportRequest
import ir.coffevista.vista_native.features.stories.ui.render.HybridStoryExportController
import ir.coffevista.vista_native.features.stories.ui.render.HybridStoryExportHost
import ir.coffevista.vista_native.features.stories.ui.render.LocalStoryDominantColors
import ir.coffevista.vista_native.features.stories.ui.render.StoryCountdownWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryDominantColors
import ir.coffevista.vista_native.features.stories.ui.render.StoryDrawingCodec
import ir.coffevista.vista_native.features.stories.ui.render.StoryPillWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryPollWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryQuestionWidget
import ir.coffevista.vista_native.features.stories.ui.render.StoryRasterizer
import ir.coffevista.vista_native.features.stories.ui.render.StoryTextSpec
import ir.coffevista.vista_native.features.stories.ui.render.preparePhotoExportPlan
import ir.coffevista.vista_native.features.stories.ui.render.toTextSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.UUID

/**
 * Single state machine replacing 20+ scattered modal booleans in [StoryEditorScreen].
 */
internal sealed interface ActiveEditorModal {
    data object None : ActiveEditorModal
    data class TextEditor(val editingElementId: String?, val initialSpec: StoryTextSpec) : ActiveEditorModal
    data object DrawingEditor : ActiveEditorModal
    data object StickerTray : ActiveEditorModal
    data object PublishConfig : ActiveEditorModal
    data object MusicPicker : ActiveEditorModal
    data object PollSheet : ActiveEditorModal
    data object QuestionSheet : ActiveEditorModal
    data object CountdownSheet : ActiveEditorModal
    data object LocationSheet : ActiveEditorModal
    data object WeatherSheet : ActiveEditorModal
    data object MentionSheet : ActiveEditorModal
    data object HashtagSheet : ActiveEditorModal
    data object LinkSheet : ActiveEditorModal
    data object GifSheet : ActiveEditorModal
    data object DiscardConfirm : ActiveEditorModal
}

@OptIn(UnstableApi::class)
@Composable
fun StoryEditorScreen(
    onClose: () -> Unit,
    onStoryPublished: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToPremium: () -> Unit = {},
    initialMediaUri: Uri? = null,
    initialMediaMimeType: String? = null,
    initialSharedContentId: String? = null,
    onInitialSharedContentConsumed: (String) -> Unit = {},
    viewModel: StoryEditorViewModel = hiltViewModel(),
) {
    LaunchedEffect(initialSharedContentId, initialMediaUri, initialMediaMimeType) {
        initialMediaUri?.let { uri ->
            val stickerUri = uri.getQueryParameter("stickerUri")
                ?.takeIf { it.isNotBlank() }
                ?.let(Uri::parse)
            if (stickerUri != null) {
                val baseMediaUri = uri.buildUpon().clearQuery().build()
                viewModel.onMediaSelectedWithSticker(baseMediaUri, stickerUri)
            } else {
                viewModel.onMediaSelected(
                    uri,
                    isVideo = initialMediaMimeType?.startsWith("video/", ignoreCase = true) == true,
                )
            }
            initialSharedContentId?.let(onInitialSharedContentConsumed)
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val view = LocalView.current
    val haptics = remember(view) { StoryHaptics(view) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val isLiveMediaBackdrop = uiState.isVideo

    var loadedMediaBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var dominantColors by remember { mutableStateOf(StoryDominantColors()) }

    DisposableEffect(loadedMediaBitmap) {
        val currentBmp = loadedMediaBitmap
        onDispose {
            if (currentBmp != null && !currentBmp.isRecycled) {
                currentBmp.recycle()
            }
        }
    }

    LaunchedEffect(uiState.mediaUri, uiState.isVideo) {
        val uri = uiState.mediaUri
        if (uri != null && !uiState.isVideo) {
            val bmp = StoryRasterizer.loadMediaBitmap(context, uri)
            dominantColors = StoryRasterizer.extractDominantColors(bmp)
            loadedMediaBitmap = bmp
        } else {
            loadedMediaBitmap = null
            dominantColors = StoryDominantColors()
        }
    }

    val canvasController = remember { EditorCanvasController() }
    val elementSizes = remember { mutableStateMapOf<String, IntSize>() }
    val exportController = remember { HybridStoryExportController() }
    var activeExportJob by remember { mutableStateOf<Job?>(null) }

    var activeModal by remember { mutableStateOf<ActiveEditorModal>(ActiveEditorModal.None) }
    var selectedElementId by remember { mutableStateOf<String?>(null) }
    var activeDraggingId by remember { mutableStateOf<String?>(null) }
    var snapState by remember { mutableStateOf(SnapState.None) }
    var snapGuides by remember { mutableStateOf(SnapGuides.None) }
    var isHoveredTrash by remember { mutableStateOf(false) }
    var trashProximity by remember { mutableFloatStateOf(0f) }

    val trashHoverProgressState = animateFloatAsState(
        targetValue = if (isHoveredTrash) 1f else (trashProximity * 0.45f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "trash_hover_progress",
    )

    // Modal draft fields
    var pollQuestion by remember { mutableStateOf("") }
    var pollOption1 by remember { mutableStateOf("بله") }
    var pollOption2 by remember { mutableStateOf("خیر") }
    var pollVariant by remember { mutableIntStateOf(0) }

    var linkUrl by remember { mutableStateOf("") }
    var linkTitle by remember { mutableStateOf("") }
    var linkVariant by remember { mutableIntStateOf(0) }

    var mentionUsername by remember { mutableStateOf("") }
    var mentionVariant by remember { mutableIntStateOf(1) }

    var locationVariant by remember { mutableIntStateOf(1) }

    var questionText by remember { mutableStateOf("") }
    var questionVariant by remember { mutableIntStateOf(0) }

    var countdownTitle by remember { mutableStateOf("") }
    var countdownHours by remember { mutableIntStateOf(24) }
    var countdownVariant by remember { mutableIntStateOf(1) }

    var hashtagInput by remember { mutableStateOf("") }
    var hashtagVariant by remember { mutableIntStateOf(2) }

    var gifUrlInput by remember { mutableStateOf("") }

    val flushTransient: () -> Unit = {
        canvasController.flushTransientTransform(
            onCommitMediaTransform = viewModel::updateMediaTransform,
            onCommitElementTransform = viewModel::updateElementTransform,
        )
    }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            val mime = context.contentResolver.getType(it).orEmpty()
            viewModel.onMediaSelected(it, isVideo = mime.startsWith("video/", ignoreCase = true))
        }
    }

    val cutoutPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        uri?.let(viewModel::addPhotoCutoutElement)
    }

    val exoPlayer = remember(uiState.mediaUri, uiState.isVideo) {
        if (uiState.isVideo && uiState.mediaUri != null) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(uiState.mediaUri!!))
                repeatMode = Player.REPEAT_MODE_ALL
                prepare()
                playWhenReady = true
            }
        } else null
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer?.pause()
                Lifecycle.Event.ON_RESUME -> if (activeModal == ActiveEditorModal.None) exoPlayer?.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer?.release()
        }
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) {
            onStoryPublished()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.elements) {
        viewModel.refreshPayloadWarning()
    }

    fun startHybridPublish() {
        flushTransient()
        if (uiState.isVideo) {
            viewModel.publishStory()
            return
        }
        if (activeExportJob?.isActive == true) return
        val exportPlan = preparePhotoExportPlan(uiState.elements)
        val uploadsDir = File(context.cacheDir, "story_uploads").apply { mkdirs() }
        val outFile = File(uploadsDir, "story_hybrid_${System.currentTimeMillis()}.jpg")

        activeExportJob = scope.launch {
            viewModel.setExporting(true)
            try {
                val captureRes = exportController.captureOffViewport(
                    HybridPhotoExportRequest(
                        id = UUID.randomUUID().toString(),
                        mediaUri = uiState.mediaUri,
                        mediaTransform = uiState.mediaTransform,
                        dominantColors = dominantColors,
                        elementsToRender = exportPlan.toBake,
                        outputFile = outFile,
                    ),
                )
                captureRes.onSuccess { bakedFile ->
                    viewModel.publishStory(
                        preBakedPhotoFile = bakedFile,
                        bakedElementCount = exportPlan.bakedCount,
                        liveElementsOverride = exportPlan.toKeepLive,
                    )
                }.onFailure { err ->
                    viewModel.setExporting(false)
                    snackbarHostState.showSnackbar(err.message ?: "خطا در آماده‌سازی تصویر استوری")
                }
            } catch (e: CancellationException) {
                viewModel.setExporting(false)
                snackbarHostState.showSnackbar("آماده‌سازی استوری لغو شد")
            }
        }
    }

    fun saveFullCompositeToGallery() {
        flushTransient()
        if (uiState.isVideo) {
            scope.launch { snackbarHostState.showSnackbar("ذخیره ترکیبی فقط برای استوری عکسی فعال است") }
            return
        }
        if (activeExportJob?.isActive == true) return
        val outFile = File(context.cacheDir, "story_save_${System.currentTimeMillis()}.jpg")
        activeExportJob = scope.launch {
            viewModel.setExporting(true)
            try {
                val res = exportController.captureOffViewport(
                    HybridPhotoExportRequest(
                        id = UUID.randomUUID().toString(),
                        mediaUri = uiState.mediaUri,
                        mediaTransform = uiState.mediaTransform,
                        dominantColors = dominantColors,
                        elementsToRender = uiState.elements.filterNot { it.type == "media_transform" },
                        outputFile = outFile,
                    ),
                )
                res.onSuccess { file ->
                    val saved = writeJpegToGallery(context, file)
                    runCatching { file.delete() }
                    snackbarHostState.showSnackbar(
                        if (saved) "استوری با کیفیت کامل در گالری ذخیره شد" else "ذخیره در گالری ناموفق بود",
                    )
                }.onFailure {
                    snackbarHostState.showSnackbar("خطا در تولید تصویر نهایی")
                }
            } catch (_: CancellationException) {
                snackbarHostState.showSnackbar("ذخیره در گالری لغو شد")
            } finally {
                viewModel.setExporting(false)
            }
        }
    }

    BackHandler {
        when {
            activeExportJob?.isActive == true -> {
                exportController.cancelActiveExport()
                activeExportJob?.cancel()
                activeExportJob = null
                viewModel.setExporting(false)
            }
            activeModal != ActiveEditorModal.None -> activeModal = ActiveEditorModal.None
            uiState.mediaUri != null -> activeModal = ActiveEditorModal.DiscardConfirm
            else -> onClose()
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalStoryDominantColors provides dominantColors,
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = Color.Black,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                // Hidden off-viewport 1080x1920 Compose capture slot (Option b)
                HybridStoryExportHost(controller = exportController)

                if (uiState.mediaUri == null && initialMediaUri == null) {
                    StoryCameraStudio(
                        onMediaUriSelected = { uri, isVideo ->
                            viewModel.onMediaSelected(uri, isVideo = isVideo)
                        },
                        onPickSystemVisualMedia = {
                            mediaPickerLauncher.launch(arrayOf("image/*", "video/*"))
                        },
                        onClose = onClose,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    EditorCanvasHost(
                        mediaUri = uiState.mediaUri,
                        isVideo = uiState.isVideo,
                        exoPlayer = exoPlayer,
                        mediaTransform = uiState.mediaTransform,
                        elements = uiState.elements,
                        dominantColors = dominantColors,
                        canvasController = canvasController,
                        elementSizes = elementSizes,
                        selectedElementId = selectedElementId,
                        activeDraggingId = activeDraggingId,
                        snapState = snapState,
                        snapGuides = snapGuides,
                        isHoveredTrash = isHoveredTrash,
                        trashProximity = trashProximity,
                        trashHoverProgressState = trashHoverProgressState,
                        haptics = haptics,
                        onSelectedElementChange = { selectedElementId = it },
                        onActiveDraggingChange = { activeDraggingId = it },
                        onSnapChange = { s, g ->
                            snapState = s
                            snapGuides = g
                        },
                        onTrashStateChange = { hovered, prox ->
                            isHoveredTrash = hovered
                            trashProximity = prox
                        },
                        onBringToFront = viewModel::bringToFront,
                        onCommitMediaTransform = viewModel::updateMediaTransform,
                        onCommitElementTransform = viewModel::updateElementTransform,
                        onRemoveElement = { id ->
                            flushTransient()
                            viewModel.removeElement(id)
                        },
                        onEditTextElement = { el ->
                            activeModal = ActiveEditorModal.TextEditor(el.id, el.toTextSpec())
                        },
                        onCycleWidgetVariant = viewModel::cycleWidgetVariant,
                        onResetMediaTransform = viewModel::resetMediaTransform,
                    )

                    val isFullScreenToolOpen = activeModal is ActiveEditorModal.TextEditor ||
                        activeModal == ActiveEditorModal.DrawingEditor

                    // Top Glass Toolbar
                    AnimatedVisibility(
                        visible = activeDraggingId == null && !isFullScreenToolOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding(),
                    ) {
                        EditorTopToolbar(
                            canUndo = uiState.canUndo,
                            canRedo = uiState.canRedo,
                            hasMusic = uiState.musicTrack != null || uiState.elements.any { it.type == "music" },
                            onFlushTransient = flushTransient,
                            onClose = {
                                if (uiState.elements.isNotEmpty() || uiState.mediaUri != null) {
                                    activeModal = ActiveEditorModal.DiscardConfirm
                                } else {
                                    onClose()
                                }
                            },
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onOpenText = {
                                activeModal = ActiveEditorModal.TextEditor(null, StoryTextSpec(""))
                            },
                            onOpenStickers = { activeModal = ActiveEditorModal.StickerTray },
                            onOpenDrawing = { activeModal = ActiveEditorModal.DrawingEditor },
                            onOpenCutout = { cutoutPickerLauncher.launch("image/*") },
                            onOpenMusic = { activeModal = ActiveEditorModal.MusicPicker },
                        )
                    }

                    // Soft Payload Budget Warning Pill (video JSON 32 KB limit)
                    uiState.payloadWarning?.let { warning ->
                        if (activeDraggingId == null && activeModal == ActiveEditorModal.None) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(top = 58.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xD91A1D28))
                                    .border(0.85.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = warning,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    // Quick Reaction Strip for selected Reaction sticker
                    val selectedReaction = remember(selectedElementId, uiState.elements) {
                        uiState.elements.firstOrNull { it.id == selectedElementId && it.type == "reaction" }
                    }
                    AnimatedVisibility(
                        visible = selectedReaction != null && activeDraggingId == null && !isFullScreenToolOpen,
                        enter = fadeIn() + scaleIn(initialScale = 0.9f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 78.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xD9131520))
                                .border(0.9.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("❤️", "🔥", "😂", "😍", "👏", "😮").forEach { emoji ->
                                Text(
                                    text = emoji,
                                    fontSize = 22.sp,
                                    modifier = Modifier
                                        .clickable {
                                            selectedReaction?.let { viewModel.updateReactionEmoji(it.id, emoji) }
                                        }
                                        .padding(horizontal = 4.dp),
                                )
                            }
                        }
                    }

                    // Bottom Publish Bar
                    AnimatedVisibility(
                        visible = activeDraggingId == null && !isFullScreenToolOpen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding(),
                    ) {
                        EditorBottomPublishBar(
                            privacyType = uiState.privacyType,
                            durationType = uiState.durationType,
                            canPublish = uiState.canPublish,
                            isBusy = uiState.isUploading || uiState.isExporting,
                            onFlushTransient = flushTransient,
                            onOpenPublishConfig = { activeModal = ActiveEditorModal.PublishConfig },
                            onSaveToGallery = ::saveFullCompositeToGallery,
                            onPublish = ::startHybridPublish,
                        )
                    }

                    // Cancelable Off-Viewport Export Progress Pill
                    if (uiState.isExporting) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xF0141722))
                                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                                    .padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = VistaBrandColors.ViuBlue,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "در حال آماده‌سازی خروجی ۱:۱…",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                VistaGlassPillButton(
                                    text = "لغو",
                                    onClick = {
                                        exportController.cancelActiveExport()
                                        activeExportJob?.cancel()
                                        activeExportJob = null
                                        viewModel.setExporting(false)
                                    },
                                )
                            }
                        }
                    }
                }

                // =========================================================================
                // SINGLE STATE MACHINE MODAL DISPATCH (ZERO RAW MATERIAL3 CHROME)
                // =========================================================================
                when (val modal = activeModal) {
                    ActiveEditorModal.None -> Unit

                    is ActiveEditorModal.TextEditor -> {
                        StoryTextEditorOverlay(
                            initialSpec = modal.initialSpec,
                            referenceBitmap = loadedMediaBitmap,
                            onDone = { spec ->
                                viewModel.addOrUpdateTextElement(spec, modal.editingElementId)
                                activeModal = ActiveEditorModal.None
                            },
                            onDismiss = { activeModal = ActiveEditorModal.None },
                        )
                    }

                    ActiveEditorModal.DrawingEditor -> {
                        val currentStrokes = remember(uiState.elements) {
                            StoryDrawingCodec.decode(uiState.elements.firstOrNull { it.type == "drawing" }?.content)
                        }
                        StoryDrawingEditorOverlay(
                            initialStrokes = currentStrokes,
                            referenceBitmap = loadedMediaBitmap,
                            onDone = { strokes ->
                                viewModel.setDrawingStrokes(strokes)
                                activeModal = ActiveEditorModal.None
                            },
                            onDismiss = { activeModal = ActiveEditorModal.None },
                        )
                    }

                    ActiveEditorModal.StickerTray -> {
                        StoryStickerGlassSheet(
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onSelectLocation = { activeModal = ActiveEditorModal.LocationSheet },
                            onSelectReaction = {
                                activeModal = ActiveEditorModal.None
                                viewModel.addReactionElement("❤️")
                            },
                            onSelectLink = { activeModal = ActiveEditorModal.LinkSheet },
                            onSelectPhotoCutout = {
                                activeModal = ActiveEditorModal.None
                                cutoutPickerLauncher.launch("image/*")
                            },
                            onSelectWeather = { activeModal = ActiveEditorModal.WeatherSheet },
                            onSelectMusic = { activeModal = ActiveEditorModal.MusicPicker },
                            onSelectPoll = { activeModal = ActiveEditorModal.PollSheet },
                            onSelectQuestion = { activeModal = ActiveEditorModal.QuestionSheet },
                            onSelectMention = { activeModal = ActiveEditorModal.MentionSheet },
                            onSelectHashtag = { activeModal = ActiveEditorModal.HashtagSheet },
                            onSelectDate = {
                                activeModal = ActiveEditorModal.None
                                val nowJalali = ZonedDateTime.now(ZoneId.of("Asia/Tehran")).toJalali()
                                val persianMonths = listOf(
                                    "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
                                    "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
                                )
                                val mName = persianMonths.getOrElse(nowJalali.month - 1) { "" }
                                viewModel.addDateElement(
                                    "${nowJalali.day.toPersianDigits()} $mName ${nowJalali.year.toPersianDigits()}",
                                )
                            },
                            onSelectCountdown = { activeModal = ActiveEditorModal.CountdownSheet },
                            onSelectGif = { activeModal = ActiveEditorModal.GifSheet },
                            onSelectEmojiSticker = { emoji ->
                                activeModal = ActiveEditorModal.None
                                viewModel.addEmojiStickerElement(emoji)
                            },
                        )
                    }

                    ActiveEditorModal.PublishConfig -> {
                        PublishConfigSheet(
                            privacyType = uiState.privacyType,
                            durationType = uiState.durationType,
                            canUse48Hours = uiState.tierCapabilities.maxStoryHours >= 48,
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            closeFriendCandidates = uiState.closeFriendCandidates,
                            selectedCloseFriendIds = uiState.selectedCloseFriendIds,
                            isLoadingCloseFriends = uiState.isLoadingCloseFriends,
                            closeFriendsError = uiState.closeFriendsError,
                            onSelectPrivacy = viewModel::setPrivacy,
                            onSelectDuration = viewModel::setDuration,
                            onToggleCloseFriend = viewModel::toggleCloseFriend,
                            onSaveCloseFriends = viewModel::saveCloseFriends,
                            onNavigateToPremium = onNavigateToPremium,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                        )
                    }

                    ActiveEditorModal.MusicPicker -> {
                        MusicPickerBottomSheet(
                            musicRepository = viewModel.musicRepository,
                            currentUserId = viewModel.signedInUserId,
                            onMusicSelected = { track ->
                                viewModel.addMusicElement(track)
                                activeModal = ActiveEditorModal.None
                            },
                            onRichMusicSelected = { result ->
                                viewModel.onMusicConfigured(result)
                                activeModal = ActiveEditorModal.None
                            },
                            onDismiss = { activeModal = ActiveEditorModal.None },
                        )
                    }

                    ActiveEditorModal.LocationSheet -> {
                        DynamicLocationPickerBottomSheet(
                            contextService = viewModel.contextService,
                            initialVariant = locationVariant,
                            onConfirm = { place, variant ->
                                locationVariant = variant
                                viewModel.addLocationElement(
                                    name = place.name,
                                    latitude = place.latitude,
                                    longitude = place.longitude,
                                    address = place.subtitle.takeIf { it.isNotBlank() },
                                    variant = variant,
                                )
                                activeModal = ActiveEditorModal.None
                            },
                            onDismiss = { activeModal = ActiveEditorModal.None },
                        )
                    }

                    ActiveEditorModal.WeatherSheet -> {
                        DynamicWeatherPickerBottomSheet(
                            contextService = viewModel.contextService,
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onConfirm = { city, formattedTemp, conditionEmoji, variant ->
                                viewModel.addWeatherElement(
                                    city = city,
                                    temperature = formattedTemp,
                                    conditionEmoji = conditionEmoji,
                                    variant = variant,
                                )
                                activeModal = ActiveEditorModal.None
                            },
                            onDismiss = { activeModal = ActiveEditorModal.None },
                        )
                    }

                    ActiveEditorModal.PollSheet -> {
                        StoryGlassWidgetDialog(
                            title = "نظرسنجی تعاملی",
                            confirmLabel = "افزودن",
                            confirmEnabled = pollQuestion.isNotBlank() && pollOption1.isNotBlank() && pollOption2.isNotBlank(),
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                viewModel.addPollElement(pollQuestion.trim(), pollOption1.trim(), pollOption2.trim(), pollVariant)
                                pollQuestion = ""
                                activeModal = ActiveEditorModal.None
                            },
                        ) {
                            LiveWidgetPreviewStage(onCycleVariant = { pollVariant = (pollVariant + 1) % 4 }) {
                                StoryPollWidget(
                                    poll = StoryPoll(
                                        id = "preview_poll",
                                        question = pollQuestion.ifBlank { "سوال نظرسنجی شما؟" },
                                        options = listOf(
                                            StoryPollOption("1", pollOption1.ifBlank { "بله" }, 0),
                                            StoryPollOption("2", pollOption2.ifBlank { "خیر" }, 0),
                                        ),
                                    ),
                                    variant = pollVariant,
                                )
                            }
                            VistaGlassTextField(pollQuestion, { pollQuestion = it }, "سوال نظرسنجی…")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VistaGlassTextField(pollOption1, { pollOption1 = it }, "گزینه ۱", Modifier.weight(1f))
                                VistaGlassTextField(pollOption2, { pollOption2 = it }, "گزینه ۲", Modifier.weight(1f))
                            }
                        }
                    }

                    ActiveEditorModal.QuestionSheet -> {
                        StoryGlassWidgetDialog(
                            title = "پرسش و پاسخ",
                            confirmLabel = "افزودن",
                            confirmEnabled = questionText.isNotBlank(),
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                viewModel.addQuestionElement(questionText.trim(), questionVariant)
                                questionText = ""
                                activeModal = ActiveEditorModal.None
                            },
                        ) {
                            LiveWidgetPreviewStage(onCycleVariant = { questionVariant = (questionVariant + 1) % 4 }) {
                                StoryQuestionWidget(
                                    prompt = questionText.ifBlank { "از من بپرس!" },
                                    variant = questionVariant,
                                )
                            }
                            VistaGlassTextField(questionText, { questionText = it }, "متن سوال…")
                        }
                    }

                    ActiveEditorModal.CountdownSheet -> {
                        StoryGlassWidgetDialog(
                            title = "شمارش معکوس",
                            confirmLabel = "افزودن",
                            confirmEnabled = countdownTitle.isNotBlank(),
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                val targetMs = System.currentTimeMillis() + countdownHours * 3_600_000L
                                viewModel.addCountdownElement(countdownTitle.trim(), targetMs, countdownVariant)
                                countdownTitle = ""
                                activeModal = ActiveEditorModal.None
                            },
                        ) {
                            LiveWidgetPreviewStage(onCycleVariant = { countdownVariant = (countdownVariant + 1) % 4 }) {
                                StoryCountdownWidget(
                                    title = countdownTitle.ifBlank { "رویداد جدید" },
                                    targetMs = System.currentTimeMillis() + countdownHours * 3_600_000L,
                                    variant = countdownVariant,
                                )
                            }
                            VistaGlassTextField(countdownTitle, { countdownTitle = it }, "عنوان رویداد…")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(6 to "۶ ساعت", 24 to "۱ روز", 72 to "۳ روز").forEach { (h, label) ->
                                    VistaGlassPillButton(
                                        text = label,
                                        selected = countdownHours == h,
                                        accentColor = VistaBrandColors.ViuBlue,
                                        onClick = { countdownHours = h },
                                    )
                                }
                            }
                        }
                    }

                    ActiveEditorModal.MentionSheet -> {
                        StoryGlassWidgetDialog(
                            title = "منشن کاربر",
                            confirmLabel = "افزودن",
                            confirmEnabled = mentionUsername.isNotBlank(),
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                viewModel.addMentionElement(mentionUsername.trim().removePrefix("@"), variant = mentionVariant)
                                mentionUsername = ""
                                activeModal = ActiveEditorModal.None
                            },
                        ) {
                            LiveWidgetPreviewStage(onCycleVariant = { mentionVariant = (mentionVariant + 1) % 4 }) {
                                StoryPillWidget(
                                    text = "@${mentionUsername.trim().removePrefix("@").ifBlank { "vista" }}",
                                    variant = mentionVariant,
                                )
                            }
                            VistaGlassTextField(mentionUsername, { mentionUsername = it }, "نام کاربری بدون @…")
                        }
                    }

                    ActiveEditorModal.HashtagSheet -> {
                        StoryGlassWidgetDialog(
                            title = "افزودن هشتگ",
                            confirmLabel = "افزودن",
                            confirmEnabled = hashtagInput.isNotBlank(),
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                viewModel.addHashtagElement(hashtagInput.trim().removePrefix("#"), variant = hashtagVariant)
                                hashtagInput = ""
                                activeModal = ActiveEditorModal.None
                            },
                        ) {
                            LiveWidgetPreviewStage(onCycleVariant = { hashtagVariant = (hashtagVariant + 1) % 4 }) {
                                StoryPillWidget(
                                    text = "#${hashtagInput.trim().removePrefix("#").ifBlank { "ویستا" }}",
                                    variant = hashtagVariant,
                                )
                            }
                            VistaGlassTextField(hashtagInput, { hashtagInput = it }, "متن هشتگ…")
                        }
                    }

                    ActiveEditorModal.LinkSheet -> {
                        val safeLink = remember(linkUrl) { StorySecurityGuard.normalizeSafeHttpUrl(linkUrl) }
                        StoryGlassWidgetDialog(
                            title = "افزودن پیوند وب",
                            confirmLabel = "افزودن",
                            confirmEnabled = safeLink != null,
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                if (viewModel.addLinkElement(linkUrl.trim(), linkTitle.trim().ifBlank { null }, linkVariant)) {
                                    linkUrl = ""
                                    linkTitle = ""
                                    activeModal = ActiveEditorModal.None
                                }
                            },
                        ) {
                            LiveWidgetPreviewStage(onCycleVariant = { linkVariant = (linkVariant + 1) % 4 }) {
                                StoryPillWidget(
                                    text = linkTitle.ifBlank { linkUrl.ifBlank { "مشاهده لینک" } },
                                    variant = linkVariant,
                                    icon = Icons.Default.Link,
                                )
                            }
                            VistaGlassTextField(linkUrl, { linkUrl = it }, "https://example.com")
                            VistaGlassTextField(linkTitle, { linkTitle = it }, "عنوان نمایشی (اختیاری)")
                        }
                    }

                    ActiveEditorModal.GifSheet -> {
                        val sampleGifs = listOf(
                            "https://media.giphy.com/media/26u4cqiYI30juCOGY/giphy.gif" to "تبریک",
                            "https://media.giphy.com/media/3o7TKMt1VVNkHV2PaE/giphy.gif" to "تشویق",
                        )
                        val safeGif = remember(gifUrlInput) { StorySecurityGuard.normalizeSafeHttpUrl(gifUrlInput) }
                        StoryGlassWidgetDialog(
                            title = "استیکر متحرک (GIF)",
                            confirmLabel = "افزودن",
                            confirmEnabled = safeGif != null,
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                if (viewModel.addGifElement(gifUrlInput.trim())) {
                                    gifUrlInput = ""
                                    activeModal = ActiveEditorModal.None
                                }
                            },
                        ) {
                            VistaGlassTextField(gifUrlInput, { gifUrlInput = it }, "آدرس تصویر متحرک (https://…)")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                sampleGifs.forEach { (url, label) ->
                                    VistaGlassPillButton(
                                        text = label,
                                        selected = gifUrlInput == url,
                                        accentColor = VistaBrandColors.ViuBlue,
                                        onClick = { gifUrlInput = url },
                                    )
                                }
                            }
                        }
                    }

                    ActiveEditorModal.DiscardConfirm -> {
                        StoryGlassWidgetDialog(
                            title = "صرف‌نظر از ویرایش؟",
                            confirmLabel = "حذف تغییرات",
                            confirmColor = Color(0xFFE53935),
                            confirmEnabled = true,
                            isLiveMediaBackdrop = isLiveMediaBackdrop,
                            onDismiss = { activeModal = ActiveEditorModal.None },
                            onConfirm = {
                                activeModal = ActiveEditorModal.None
                                onClose()
                            },
                        ) {
                            Text(
                                text = "در صورت خروج، تغییرات انجام‌شده روی این استوری ذخیره نخواهد شد.",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun writeJpegToGallery(context: Context, sourceFile: File): Boolean =
    withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "vista_story_${System.currentTimeMillis()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Vista")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val targetUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching false
            resolver.openOutputStream(targetUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: return@runCatching false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(targetUri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }

@Composable
private fun StoryGlassWidgetDialog(
    title: String,
    confirmLabel: String,
    confirmEnabled: Boolean,
    isLiveMediaBackdrop: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    confirmColor: Color = VistaBrandColors.ViuBlueDeep,
    content: @Composable () -> Unit,
) {
    VistaGlassDialog(
        onDismiss = onDismiss,
        isLiveMediaBackdrop = isLiveMediaBackdrop,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
                EditorGlassCircleButton(
                    icon = Icons.Default.Close,
                    contentDescription = "بستن",
                    onClick = onDismiss,
                    sizeDp = 32,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                content()
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VistaGlassPillButton(
                    text = "انصراف",
                    onClick = onDismiss,
                )
                VistaGlassPillButton(
                    text = confirmLabel,
                    selected = confirmEnabled,
                    enabled = confirmEnabled,
                    accentColor = confirmColor,
                    onClick = onConfirm,
                )
            }
        }
    }
}

@Composable
private fun LiveWidgetPreviewStage(
    onCycleVariant: () -> Unit,
    content: @Composable () -> Unit,
) {
    val dominant = LocalStoryDominantColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        dominant.topColor.copy(alpha = 0.85f),
                        dominant.bottomColor.copy(alpha = 0.85f),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
            .clickable(onClick = onCycleVariant)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
        Spacer(Modifier.height(8.dp))
        Text(
            text = "برای تغییر تم شیشه‌ای روی پیش‌نمایش بزنید",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.72f),
        )
    }
}

private data class StoryWidgetCardSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color,
    val hero: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun StoryStickerGlassSheet(
    isLiveMediaBackdrop: Boolean,
    onDismiss: () -> Unit,
    onSelectLocation: () -> Unit,
    onSelectReaction: () -> Unit,
    onSelectLink: () -> Unit,
    onSelectPhotoCutout: () -> Unit,
    onSelectWeather: () -> Unit,
    onSelectMusic: () -> Unit,
    onSelectPoll: () -> Unit,
    onSelectQuestion: () -> Unit,
    onSelectMention: () -> Unit,
    onSelectHashtag: () -> Unit,
    onSelectDate: () -> Unit,
    onSelectCountdown: () -> Unit,
    onSelectGif: () -> Unit,
    onSelectEmojiSticker: (String) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }

    val widgetCards = remember {
        listOf(
            StoryWidgetCardSpec("موقعیت مکانی", "تشخیص زنده GPS", Icons.Default.AddLocation, Color(0xFFFF4B55), true, onSelectLocation),
            StoryWidgetCardSpec("واکنش سریع", "قلب و ایموجی", Icons.Default.Favorite, Color(0xFFFF2D55), true, onSelectReaction),
            StoryWidgetCardSpec("پیوند وب", "لینک قابل کلیک", Icons.Default.Link, Color(0xFF4092FF), true, onSelectLink),
            StoryWidgetCardSpec("عکس روی عکس", "قاب دایره، ستاره، قلب", Icons.Default.AddPhotoAlternate, Color(0xFF00E676), true, onSelectPhotoCutout),
            StoryWidgetCardSpec("آب‌وهوا", "دمای زنده هر شهر", Icons.Default.WbSunny, Color(0xFFFFB300), true, onSelectWeather),
            StoryWidgetCardSpec("موزیک", "از گوشی یا ویترین", Icons.Default.MusicNote, VistaBrandColors.Coral, true, onSelectMusic),
            StoryWidgetCardSpec("نظرسنجی", "رای‌گیری تعاملی", Icons.Default.Poll, VistaBrandColors.ViuBlueDeep, true, onSelectPoll),
            StoryWidgetCardSpec("پرسش و پاسخ", "دریافت نظر مخاطب", Icons.Default.ChatBubbleOutline, VistaBrandColors.ViuBlue, true, onSelectQuestion),
            StoryWidgetCardSpec("@منشن", "اشاره", Icons.Default.AlternateEmail, Color(0xFFAB47BC), false, onSelectMention),
            StoryWidgetCardSpec("#هشتگ", "موضوع", Icons.Default.Tag, Color(0xFF29B6F6), false, onSelectHashtag),
            StoryWidgetCardSpec("تاریخ شمسی", "امروز", Icons.Default.CalendarMonth, Color(0xFF26A69A), false, onSelectDate),
            StoryWidgetCardSpec("شمارش معکوس", "تایمر", Icons.Default.AccessTime, Color(0xFFFF7043), false, onSelectCountdown),
            StoryWidgetCardSpec("گیف متحرک", "GIF", Icons.Default.Animation, Color(0xFFFFCA28), false, onSelectGif),
        )
    }

    val filteredWidgets = remember(searchQuery, widgetCards) {
        if (searchQuery.isBlank()) widgetCards
        else widgetCards.filter {
            it.title.contains(searchQuery.trim(), ignoreCase = true) ||
                it.subtitle.contains(searchQuery.trim(), ignoreCase = true)
        }
    }
    val heroWidgets = remember(filteredWidgets) { filteredWidgets.filter { it.hero } }
    val compactWidgets = remember(filteredWidgets) { filteredWidgets.filterNot { it.hero } }

    val emojiStickers = remember {
        listOf(
            "🔥", "❤️", "😍", "😂", "🥳", "✨",
            "🎉", "💯", "🚀", "🌟", "👏", "🙌",
            "💎", "👑", "⚡", "🌈", "😎", "🥹",
            "🤍", "💜", "🌹", "☕", "🎵", "📸",
            "🦋", "🌙", "🍀", "🎯", "🏆", "🫶",
        )
    }

    VistaGlassSheet(
        onDismiss = onDismiss,
        isLiveMediaBackdrop = isLiveMediaBackdrop,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            VistaGlassTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = "جستجوی ویجت یا استیکر…",
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                    )
                },
                accentColor = VistaBrandColors.ViuBlue,
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(0 to "همه", 1 to "ویجت‌های تعاملی", 2 to "ایموجی‌ها").forEach { (idx, label) ->
                    VistaGlassPillButton(
                        text = label,
                        selected = selectedTab == idx,
                        accentColor = VistaBrandColors.ViuBlueDeep,
                        onClick = { selectedTab = idx },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                contentPadding = PaddingValues(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) {
                if (selectedTab == 0 || selectedTab == 1) {
                    items(
                        items = heroWidgets,
                        key = { "hero_${it.title}" },
                        span = { GridItemSpan(3) },
                    ) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(item.accent.copy(alpha = 0.22f), Color.White.copy(alpha = 0.06f)),
                                    ),
                                )
                                .border(1.dp, item.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                                .clickable(onClick = item.onClick)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(item.accent.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = item.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = item.subtitle,
                                    color = Color.White.copy(alpha = 0.6f),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    items(
                        items = compactWidgets,
                        key = { "compact_${it.title}" },
                        span = { GridItemSpan(2) },
                    ) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                .clickable(onClick = item.onClick)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.title,
                                tint = item.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                if (selectedTab == 0 || selectedTab == 2) {
                    item(key = "emoji_header", span = { GridItemSpan(6) }) {
                        Text(
                            text = "ایموجی‌ها و واکنش‌ها",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                        )
                    }

                    items(
                        items = emojiStickers,
                        key = { "emoji_$it" },
                        span = { GridItemSpan(1) },
                    ) { emoji ->
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .clickable { onSelectEmojiSticker(emoji) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = emoji, fontSize = 26.sp)
                        }
                    }
                }
            }
        }
    }
}
