package ir.coffevista.vista_native.features.stories.ui.player

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import ir.coffevista.vista_native.features.feed.R
import ir.coffevista.vista_native.features.stories.data.StorySecurityGuard
import ir.coffevista.vista_native.features.stories.domain.Story
import ir.coffevista.vista_native.features.stories.domain.StoryMediaType
import ir.coffevista.vista_native.features.stories.ui.canvas.StoryStage
import kotlin.math.absoluteValue

/**
 * 3D cube-transition page renderer for the story viewer.
 *
 * Uses `TextureView`-backed [PlayerView] (`story_texture_player_view.xml`) so videos rotate
 * smoothly with zero black SurfaceView holes, reads optional `media_transform`, and keeps the
 * thumbnail visible until `onRenderedFirstFrame()`.
 */
@OptIn(UnstableApi::class)
@Composable
internal fun StoryCubePageFrame(
    pagerState: PagerState,
    page: Int,
    story: Story,
    isActivePage: Boolean,
    videoPlayer: ExoPlayer?,
    hasRenderedFirstFrame: Boolean,
    isBuffering: Boolean,
    isImageReady: Boolean,
    imageFailed: Boolean,
    videoFailed: Boolean,
    onImageSuccess: () -> Unit,
    onImageError: () -> Unit,
    overlayContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val mediaTransform = remember(story.id, story.interactiveElements) {
        story.interactiveElements.firstOrNull { it.type == "media_transform" }
    }
    val safeMediaUrl = remember(story.mediaUrl) {
        StorySecurityGuard.normalizeSafeHttpUrl(story.mediaUrl)
    }
    val safeThumbnailUrl = remember(story.thumbnailUrl) {
        StorySecurityGuard.normalizeSafeHttpUrl(story.thumbnailUrl)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                cameraDistance = 16f * density
                rotationY = pageOffset * 28f
                transformOrigin = TransformOrigin(
                    pivotFractionX = if (pageOffset > 0f) 1f else 0f,
                    pivotFractionY = 0.5f,
                )
                alpha = (1f - pageOffset.absoluteValue * 0.25f).coerceIn(0.65f, 1f)
            }
            .background(Color.Black),
    ) {
        StoryStage(modifier = Modifier.fillMaxSize()) { stage ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (mediaTransform != null) {
                            val tx = ((mediaTransform.xNorm ?: 0.5f) - 0.5f) * stage.width
                            val ty = ((mediaTransform.yNorm ?: 0.5f) - 0.5f) * stage.height
                            translationX = tx
                            translationY = ty
                            scaleX = mediaTransform.scale.coerceIn(0.35f, 4f)
                            scaleY = mediaTransform.scale.coerceIn(0.35f, 4f)
                            rotationZ = mediaTransform.rotation
                        }
                    },
            ) {
                if (story.mediaType == StoryMediaType.Video) {
                    if (isActivePage && videoPlayer != null && !videoFailed) {
                        AndroidView(
                            factory = { ctx ->
                                (LayoutInflater.from(ctx).inflate(R.layout.story_texture_player_view, null) as PlayerView).apply {
                                    player = videoPlayer
                                    useController = false
                                }
                            },
                            update = { pv ->
                                if (pv.player !== videoPlayer) {
                                    pv.player = videoPlayer
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Keep thumbnail frame visible until onRenderedFirstFrame() eliminates black flash
                    val showThumbnail = !isActivePage || videoPlayer == null || !hasRenderedFirstFrame || videoFailed
                    if (showThumbnail && safeThumbnailUrl != null) {
                        AsyncImage(
                            model = safeThumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (isActivePage && isBuffering && !videoFailed) {
                        CircularProgressIndicator(
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                } else {
                    if (safeMediaUrl != null && !imageFailed) {
                        AsyncImage(
                            model = safeMediaUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            onSuccess = { if (isActivePage) onImageSuccess() },
                            onError = { if (isActivePage) onImageError() },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (!isImageReady && safeThumbnailUrl != null && !imageFailed) {
                        AsyncImage(
                            model = safeThumbnailUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            if (isActivePage) {
                overlayContent()
            }
        }
    }
}
