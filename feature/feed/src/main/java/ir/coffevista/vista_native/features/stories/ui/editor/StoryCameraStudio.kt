package ir.coffevista.vista_native.features.stories.ui.editor

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.view.TextureView
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import ir.coffevista.vista_native.core.designsystem.component.VistaGalleryAccessState
import ir.coffevista.vista_native.core.designsystem.component.VistaGalleryFilter
import ir.coffevista.vista_native.core.designsystem.component.getVistaGalleryAccessState
import ir.coffevista.vista_native.core.designsystem.component.requiredVistaGalleryPermissions
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassPillButton
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.ui.camera.CameraBottomHud
import ir.coffevista.vista_native.features.stories.ui.camera.CameraCaptureEngine
import ir.coffevista.vista_native.features.stories.ui.camera.CameraEngineState
import ir.coffevista.vista_native.features.stories.ui.camera.CameraTopHud
import ir.coffevista.vista_native.features.stories.ui.camera.SwipeUpGalleryDrawer
import ir.coffevista.vista_native.features.stories.ui.camera.queryMergedGalleryMedia
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryHaptics
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryStage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal data class StoryGalleryMediaItem(
    val id: Long,
    val uri: Uri,
    val isVideo: Boolean,
    val durationMs: Long = 0L,
    val dateAddedSec: Long = 0L,
)

/**
 * Thin coordinator wiring the modular Camera2 studio:
 * - [CameraCaptureEngine]: single-threaded Camera2 state machine on `HandlerThread("StoryCamera2")`
 * - [CameraTopHud] / [CameraBottomHud]: dark translucent glass controls (`isLiveMediaBackdrop = true`)
 * - [SwipeUpGalleryDrawer]: velocity-driven MediaStore gallery drawer
 */
@Composable
internal fun StoryCameraStudio(
    onMediaUriSelected: (Uri, Boolean) -> Unit,
    onPickSystemVisualMedia: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val density = LocalDensity.current
    val haptics = remember(view) { StoryHaptics(view) }
    val coroutineScope = rememberCoroutineScope()

    val latestOnMediaSelected by rememberUpdatedState(onMediaUriSelected)
    val cameraEngine = remember(context) { CameraCaptureEngine(context) }
    val engineState by cameraEngine.engineState.collectAsState()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashMode by remember { mutableIntStateOf(0) } // 0 = off, 1 = on, 2 = auto
    var showScreenFlash by remember { mutableStateOf(false) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    var isRecordingLocked by remember { mutableStateOf(false) }
    var recordingStartMs by remember { mutableLongStateOf(0L) }
    var recordingElapsedMs by remember { mutableLongStateOf(0L) }
    var currentZoom by remember { mutableFloatStateOf(0f) }
    var focusReticlePos by remember { mutableStateOf<Offset?>(null) }

    var selectedAlbumFilter by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var permissionRequestCount by remember { mutableIntStateOf(0) }
    var galleryItems by remember { mutableStateOf<List<StoryGalleryMediaItem>>(emptyList()) }
    var isLoadingGallery by remember { mutableStateOf(false) }
    var isGalleryOpen by remember { mutableStateOf(false) }

    val activeGalleryFilter = when (selectedAlbumFilter) {
        1 -> VistaGalleryFilter.IMAGES
        2 -> VistaGalleryFilter.VIDEOS
        else -> VistaGalleryFilter.ALL
    }
    val mediaAccessState = remember(activeGalleryFilter, refreshTick, permissionRequestCount) {
        getVistaGalleryAccessState(context, activeGalleryFilter)
    }
    val hasMediaPermission = mediaAccessState != VistaGalleryAccessState.DENIED

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasCameraPermission = result[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        hasAudioPermission = result[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        permissionRequestCount++
    }

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permissionRequestCount++
        refreshTick++
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
            )
        }
    }

    LaunchedEffect(hasMediaPermission, selectedAlbumFilter, refreshTick) {
        if (hasMediaPermission) {
            isLoadingGallery = true
            galleryItems = queryMergedGalleryMedia(context, selectedAlbumFilter)
            isLoadingGallery = false
        } else {
            galleryItems = emptyList()
        }
    }

    LaunchedEffect(hasCameraPermission) {
        if (hasCameraPermission) {
            cameraEngine.start()
        }
    }

    DisposableEffect(lifecycleOwner, cameraEngine) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    hasCameraPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA,
                    ) == PackageManager.PERMISSION_GRANTED
                    hasAudioPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    refreshTick++
                    if (hasCameraPermission) cameraEngine.onResume()
                }
                Lifecycle.Event.ON_STOP -> {
                    isRecordingLocked = false
                    recordingElapsedMs = 0L
                    cameraEngine.onStop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            cameraEngine.release()
        }
    }

    val isRecording = engineState == CameraEngineState.Recording
    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingStartMs = System.currentTimeMillis()
            while (true) {
                val elapsed = System.currentTimeMillis() - recordingStartMs
                recordingElapsedMs = elapsed
                if (elapsed >= CameraCaptureEngine.MAX_VIDEO_DURATION_MS) {
                    isRecordingLocked = false
                    cameraEngine.stopVideoRecording()
                    break
                }
                delay(50L)
            }
        } else {
            recordingElapsedMs = 0L
            isRecordingLocked = false
        }
    }

    LaunchedEffect(focusReticlePos) {
        if (focusReticlePos != null) {
            delay(900L)
            focusReticlePos = null
        }
    }

    val sheetOffsetY = remember { Animatable(1f) } // 1f = closed, 0f = open

    fun openGallery() {
        isGalleryOpen = true
        coroutineScope.launch {
            sheetOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
        }
    }

    fun closeGallery() {
        coroutineScope.launch {
            sheetOffsetY.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
            isGalleryOpen = false
        }
    }

    fun takePhoto() {
        if (isCapturingPhoto || isRecording || !hasCameraPermission) return
        isCapturingPhoto = true
        coroutineScope.launch {
            try {
                val useFlash = flashMode == 1
                if (useFlash) {
                    if (useFrontCamera) {
                        showScreenFlash = true
                        delay(120L)
                    } else {
                        cameraEngine.setTorchTemporary(true)
                        delay(180L)
                    }
                }
                val file = cameraEngine.captureWysiwygPhotoFile()
                if (useFlash) {
                    if (useFrontCamera) showScreenFlash = false
                    else cameraEngine.setTorchTemporary(false)
                }
                if (file != null && file.exists()) {
                    haptics.snap()
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.files",
                        file,
                    )
                    latestOnMediaSelected(uri, false)
                }
            } finally {
                showScreenFlash = false
                isCapturingPhoto = false
            }
        }
    }

    fun startRecording() {
        if (isRecording || !hasCameraPermission) return
        haptics.snap()
        val enableTorch = flashMode == 1 && !useFrontCamera
        cameraEngine.startVideoRecording(
            enableAudio = hasAudioPermission,
            enableTorch = enableTorch,
        ) { file ->
            if (file != null && file.exists() && file.length() > 0L) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.files",
                    file,
                )
                latestOnMediaSelected(uri, true)
            }
        }
    }

    fun flipCamera() {
        useFrontCamera = !useFrontCamera
        currentZoom = 0f
        cameraEngine.setLensFacing(useFrontCamera)
    }

    BackHandler {
        when {
            isGalleryOpen -> closeGallery()
            isRecording -> cameraEngine.stopVideoRecording()
            else -> onClose()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val fullHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val velocityTracker = remember { VelocityTracker() }

        StoryStage(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(hasCameraPermission, isRecording) {
                    if (!hasCameraPermission) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downTime = System.currentTimeMillis()
                        var didPinch = false
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.size >= 2) {
                                val zoomChange = event.calculateZoom()
                                if (zoomChange != 1f) {
                                    didPinch = true
                                    currentZoom = (currentZoom + (zoomChange - 1f) * 0.55f).coerceIn(0f, 1f)
                                    cameraEngine.setLinearZoom(currentZoom)
                                }
                                event.changes.forEach { it.consume() }
                            } else if (event.changes.all { !it.pressed }) {
                                if (!didPinch && System.currentTimeMillis() - downTime < 220L) {
                                    val nx = (down.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                                    val ny = (down.position.y / size.height.toFloat()).coerceIn(0.05f, 0.95f)
                                    focusReticlePos = down.position
                                    cameraEngine.focusAt(nx, ny)
                                }
                                break
                            }
                        }
                    }
                }
                .pointerInput(isGalleryOpen, isRecording) {
                    if (isRecording || isGalleryOpen) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { velocityTracker.resetTracking() },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount < 0f || sheetOffsetY.value < 1f) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val next = (sheetOffsetY.value + dragAmount / fullHeightPx).coerceIn(0f, 1f)
                                coroutineScope.launch { sheetOffsetY.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            val vy = velocityTracker.calculateVelocity().y
                            if (sheetOffsetY.value < 0.72f || vy < -900f) {
                                openGallery()
                            } else {
                                closeGallery()
                            }
                        },
                        onDragCancel = { closeGallery() },
                    )
                },
        ) { _ ->
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            cameraEngine.attachTextureView(this)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0E1017))
                        .padding(horizontal = 32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.size(52.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "برای ثبت عکس و ویدیو، دسترسی به دوربین را مجاز کنید.",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    VistaGlassPillButton(
                        text = "فعال‌سازی دوربین",
                        selected = true,
                        accentColor = VistaBrandColors.ViuBlue,
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
                            )
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    VistaGlassPillButton(
                        text = "انتخاب از گالری",
                        onClick = { openGallery() },
                    )
                }
            }

            focusReticlePos?.let { pos ->
                Box(
                    modifier = Modifier
                        .offset { IntOffset((pos.x - 28.dp.toPx()).roundToInt(), (pos.y - 28.dp.toPx()).roundToInt()) }
                        .size(56.dp)
                        .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                )
            }
        }

        AnimatedVisibility(
            visible = showScreenFlash,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.92f)),
            )
        }

        CameraTopHud(
            isRecording = isRecording,
            recordingElapsedMs = recordingElapsedMs,
            flashMode = flashMode,
            onClose = {
                if (isRecording) cameraEngine.stopVideoRecording()
                onClose()
            },
            onCycleFlash = { flashMode = (flashMode + 1) % 3 },
            onFlipCamera = { flipCamera() },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        CameraBottomHud(
            latestGalleryUri = galleryItems.firstOrNull()?.uri,
            isRecording = isRecording,
            isLocked = isRecordingLocked,
            recordingProgress = (recordingElapsedMs.toFloat() / CameraCaptureEngine.MAX_VIDEO_DURATION_MS.toFloat())
                .coerceIn(0f, 1f),
            shutterEnabled = hasCameraPermission && !isCapturingPhoto,
            onOpenGallery = { openGallery() },
            onFlipCamera = { flipCamera() },
            onTapPhoto = { takePhoto() },
            onStartRecording = { startRecording() },
            onStopRecording = {
                isRecordingLocked = false
                cameraEngine.stopVideoRecording()
            },
            onLockRecording = { isRecordingLocked = true },
            onZoomFractionChange = { z ->
                currentZoom = z
                cameraEngine.setLinearZoom(z)
            },
            onLockHaptic = { haptics.snap() },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (isGalleryOpen || sheetOffsetY.value < 0.99f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset { IntOffset(0, (sheetOffsetY.value * fullHeightPx).roundToInt()) }
                    .pointerInput(isGalleryOpen) {
                        detectVerticalDragGestures(
                            onDragStart = { velocityTracker.resetTracking() },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0f || sheetOffsetY.value > 0f) {
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val next = (sheetOffsetY.value + dragAmount / fullHeightPx).coerceIn(0f, 1f)
                                    coroutineScope.launch { sheetOffsetY.snapTo(next) }
                                }
                            },
                            onDragEnd = {
                                val vy = velocityTracker.calculateVelocity().y
                                if (sheetOffsetY.value > 0.28f || vy > 900f) {
                                    closeGallery()
                                } else {
                                    openGallery()
                                }
                            },
                            onDragCancel = { openGallery() },
                        )
                    },
            ) {
                SwipeUpGalleryDrawer(
                    items = galleryItems,
                    selectedAlbumFilter = selectedAlbumFilter,
                    hasMediaPermission = hasMediaPermission,
                    isLoading = isLoadingGallery,
                    onSelectAlbumFilter = { selectedAlbumFilter = it },
                    onMediaSelected = { uri, isVideo ->
                        closeGallery()
                        latestOnMediaSelected(uri, isVideo)
                    },
                    onRequestMediaPermission = {
                        mediaPermissionLauncher.launch(requiredVistaGalleryPermissions(activeGalleryFilter))
                    },
                    onPickSystemVisualMedia = {
                        closeGallery()
                        onPickSystemVisualMedia()
                    },
                    onClose = { closeGallery() },
                )
            }
        }
    }
}
