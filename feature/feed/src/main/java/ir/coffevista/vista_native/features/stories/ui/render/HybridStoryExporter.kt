package ir.coffevista.vista_native.features.stories.ui.render

import android.graphics.Bitmap
import android.net.Uri
import android.os.Trace
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.canvas.LocalStageSize
import ir.coffevista.vista_native.features.stories.ui.canvas.StageSize
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryTransform
import ir.coffevista.vista_native.features.stories.ui.canvas.partitionForPhotoExport
import ir.coffevista.vista_native.features.stories.ui.plugins.StoryStickerPluginRegistry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Result of partitioning a photo story's element stack via the maximal contiguous bottom prefix rule.
 */
internal data class PhotoExportPlan(
    val toBake: List<StoryElement>,
    val toKeepLive: List<StoryElement>,
    val bakedCount: Int,
)

/**
 * Pure-JVM export partitioning helper shared by `StoryEditorScreen` and `HybridExportAndRdpTest`.
 */
internal fun preparePhotoExportPlan(elements: List<StoryElement>): PhotoExportPlan {
    val transformElements = elements.filter { StoryStickerPluginRegistry.isSkippedOverlayType(it.type) }
    val visualElements = elements.filterNot { StoryStickerPluginRegistry.isSkippedOverlayType(it.type) }
    val (toBake, toKeepLive) = partitionForPhotoExport(visualElements) { element ->
        StoryStickerPluginRegistry.renderModeOf(element)
    }
    return PhotoExportPlan(
        toBake = toBake,
        toKeepLive = toKeepLive + transformElements,
        bakedCount = toBake.size,
    )
}

internal data class HybridPhotoExportRequest(
    val id: String,
    val mediaUri: Uri?,
    val mediaTransform: StoryTransform,
    val dominantColors: StoryDominantColors,
    val elementsToRender: List<StoryElement>,
    val outputFile: File,
    val jpegQuality: Int = 94,
)

/**
 * Coordinates foreground Main-thread off-viewport Compose `1080×1920` captures
 * (locked Option b — `GraphicsLayer.toImageBitmap()` with zero editor layout shift).
 */
internal class HybridStoryExportController {
    private val _activeRequest = MutableStateFlow<HybridPhotoExportRequest?>(null)
    val activeRequest: StateFlow<HybridPhotoExportRequest?> = _activeRequest.asStateFlow()

    @Volatile
    private var activeDeferred: CompletableDeferred<Result<File>>? = null

    suspend fun captureOffViewport(request: HybridPhotoExportRequest): Result<File> =
        withContext(Dispatchers.Main.immediate) {
            activeDeferred?.cancel()
            val deferred = CompletableDeferred<Result<File>>()
            activeDeferred = deferred
            _activeRequest.value = request
            try {
                deferred.await()
            } catch (e: CancellationException) {
                runCatching { request.outputFile.delete() }
                throw e
            } finally {
                if (activeDeferred === deferred) {
                    activeDeferred = null
                    _activeRequest.value = null
                }
            }
        }

    fun complete(requestId: String, result: Result<File>) {
        if (_activeRequest.value?.id == requestId) {
            activeDeferred?.complete(result)
        }
    }

    fun cancelActiveExport() {
        val current = _activeRequest.value
        activeDeferred?.cancel()
        activeDeferred = null
        _activeRequest.value = null
        if (current != null) {
            runCatching { current.outputFile.delete() }
        }
    }
}

/**
 * Off-viewport `1080×1920` Compose capture host pinned to `Density(1f, fontScale = 1f)`.
 *
 * Placed outside visible bounds at `alpha = 1f` so Compose always runs draw passes while the
 * visible editor canvas experiences zero flicker or layout shift.
 */
@Composable
internal fun HybridStoryExportHost(
    controller: HybridStoryExportController,
) {
    val request by controller.activeRequest.collectAsState()
    val current = request ?: return
    val context = LocalContext.current
    val captureLayer = rememberGraphicsLayer()

    var loadedBitmap by remember(current.id) { mutableStateOf<Bitmap?>(null) }
    var isBitmapLoaded by remember(current.id) { mutableStateOf(current.mediaUri == null) }

    DisposableEffect(current.id) {
        onDispose {
            loadedBitmap?.let { bmp ->
                if (!bmp.isRecycled) bmp.recycle()
            }
            loadedBitmap = null
        }
    }

    LaunchedEffect(current.id) {
        Trace.beginSection("StoryExport.hybrid")
        try {
            if (current.mediaUri != null) {
                val bmp = StoryRasterizer.loadMediaBitmap(
                    context = context,
                    uri = current.mediaUri,
                    maxWidth = StoryRasterizer.EXPORT_WIDTH,
                    maxHeight = StoryRasterizer.EXPORT_HEIGHT,
                )
                loadedBitmap = bmp
            }
            isBitmapLoaded = true

            // Allow Compose two frames to lay out and draw the off-viewport 1080x1920 tree
            withFrameNanos {}
            withFrameNanos {}

            val captured = captureLayer.toImageBitmap()
            val outFile = current.outputFile
            val quality = current.jpegQuality

            val savedFile = withContext(Dispatchers.IO) {
                outFile.parentFile?.mkdirs()
                val androidBmp = captured.asAndroidBitmap()
                try {
                    FileOutputStream(outFile).use { out ->
                        androidBmp.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    }
                    outFile
                } finally {
                    if (!androidBmp.isRecycled && androidBmp !== loadedBitmap) {
                        androidBmp.recycle()
                    }
                }
            }
            controller.complete(current.id, Result.success(savedFile))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            runCatching { current.outputFile.delete() }
            controller.complete(current.id, Result.failure(e))
        } finally {
            Trace.endSection()
        }
    }

    val exportStage = StageSize(
        width = StoryRasterizer.EXPORT_WIDTH.toFloat(),
        height = StoryRasterizer.EXPORT_HEIGHT.toFloat(),
    )
    CompositionLocalProvider(
        // CRITICAL: Match StoryStage's exact unit density (1080/360 = 3f) and LTR Cartesian
        // coordinate system so baked text, stickers, and cutouts render at exact 1:1 size
        // and position instead of 3x smaller or shifted off the right edge!
        LocalDensity provides Density(density = exportStage.unit, fontScale = 1f),
        LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalStageSize provides exportStage,
        LocalStoryDominantColors provides current.dominantColors,
    ) {
        Box(
            contentAlignment = androidx.compose.ui.Alignment.TopStart,
            modifier = Modifier
                .layout { measurable, _ ->
                    val placeable = measurable.measure(
                        Constraints.fixed(
                            width = StoryRasterizer.EXPORT_WIDTH,
                            height = StoryRasterizer.EXPORT_HEIGHT,
                        ),
                    )
                    layout(0, 0) {
                        placeable.place(-10_000, -10_000)
                    }
                }
                .drawWithContent {
                    captureLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(captureLayer)
                }
                .background(
                    Brush.verticalGradient(
                        listOf(current.dominantColors.topColor, current.dominantColors.bottomColor),
                    ),
                ),
        ) {
            if (isBitmapLoaded) {
                val bmp = loadedBitmap
                if (bmp != null && !bmp.isRecycled) {
                    val t = current.mediaTransform
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                translationX = (t.cx - 0.5f) * StoryRasterizer.EXPORT_WIDTH
                                translationY = (t.cy - 0.5f) * StoryRasterizer.EXPORT_HEIGHT
                                scaleX = t.scale
                                scaleY = t.scale
                                rotationZ = t.rotation
                            },
                    )
                }

                if (current.elementsToRender.isNotEmpty()) {
                    StoryElementLayers(
                        elements = current.elementsToRender,
                        stage = exportStage,
                    )
                }
            }
        }
    }
}
