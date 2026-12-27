package ir.coffevista.vista_native.features.stories.ui.player

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * smoothly with zero black SurfaceView holes, reads optional `media_transform`, keeps the
 * thumbnail visible until `onRenderedFirstFrame()`, and renders a sleek diagonal shimmer
 * shader overlay while attached story music buffers.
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
    isMusicLoading: Boolean = false,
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

                    if (isActivePage && isBuffering && !videoFailed && !isMusicLoading) {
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

            // Sleek diagonal shimmer shader overlay while attached music (or initial media+music) loads
            AnimatedVisibility(
                visible = isActivePage && isMusicLoading,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(220)),
                modifier = Modifier.fillMaxSize(),
            ) {
                StoryLoadingShimmerShader(
                    label = "در حال بارگذاری موزیک…",
                )
            }

            if (isActivePage) {
                overlayContent()
            }
        }
    }
}

@Composable
private fun StoryLoadingShimmerShader(
    label: String,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "story_music_shimmer")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_shift",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer_pulse",
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            Color(0x8A0A0C12),
            Color(0x42FFFFFF),
            Color(0x8A0A0C12),
        ),
        start = Offset(x = shift * 700f, y = 0f),
        end = Offset(x = shift * 700f + 520f, y = 1100f),
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(shimmerBrush),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .graphicsLayer { alpha = pulse }
                .clip(RoundedCornerShape(50))
                .background(Color(0xCC11131C), RoundedCornerShape(50))
                .border(0.8.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
