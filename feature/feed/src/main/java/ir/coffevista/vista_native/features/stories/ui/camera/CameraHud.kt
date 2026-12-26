package ir.coffevista.vista_native.features.stories.ui.camera

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashAuto
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors

/**
 * Calibrated translucent camera HUD (`isLiveMediaBackdrop = true` semantics: dark glass scrim
 * + crisp specular hairline rim instead of SurfaceFlinger blur over live camera frames).
 */
@Composable
internal fun CameraTopHud(
    isRecording: Boolean,
    recordingElapsedMs: Long,
    flashMode: Int,
    onClose: () -> Unit,
    onCycleFlash: () -> Unit,
    onFlipCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CameraGlassIconButton(
            icon = Icons.Default.Close,
            contentDescription = "بستن دوربین",
            onClick = onClose,
        )

        AnimatedVisibility(
            visible = isRecording,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            val totalSeconds = (recordingElapsedMs / 1000L).coerceAtLeast(0L)
            val min = totalSeconds / 60L
            val sec = totalSeconds % 60L
            val label = "%02d:%02d".format(min, sec).toPersianDigits()
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xD912141B))
                    .border(0.9.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(VistaBrandColors.Coral),
                )
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val flashIcon = when (flashMode) {
                1 -> Icons.Default.FlashOn
                2 -> Icons.Default.FlashAuto
                else -> Icons.Default.FlashOff
            }
            CameraGlassIconButton(
                icon = flashIcon,
                contentDescription = "تغییر وضعیت فلش",
                active = flashMode != 0,
                onClick = onCycleFlash,
            )
            CameraGlassIconButton(
                icon = Icons.Default.Cameraswitch,
                contentDescription = "تعویض دوربین",
                onClick = onFlipCamera,
            )
        }
    }
}

@Composable
internal fun CameraBottomHud(
    latestGalleryUri: Uri?,
    isRecording: Boolean,
    isLocked: Boolean,
    recordingProgress: Float,
    shutterEnabled: Boolean,
    onOpenGallery: () -> Unit,
    onFlipCamera: () -> Unit,
    onTapPhoto: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onLockRecording: () -> Unit,
    onZoomFractionChange: (Float) -> Unit,
    onLockHaptic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = !isRecording,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenGallery)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.84f),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "بکشید بالا برای گالری",
                    color = Color.White.copy(alpha = 0.84f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xD612141B))
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.4f), Color.White.copy(alpha = 0.14f)),
                        ),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable(onClick = onOpenGallery),
                contentAlignment = Alignment.Center,
            ) {
                if (latestGalleryUri != null) {
                    AsyncImage(
                        model = latestGalleryUri,
                        contentDescription = "گالری",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = "گالری",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            TelegramShutterButton(
                isRecording = isRecording,
                isLocked = isLocked,
                recordingProgress = recordingProgress,
                enabled = shutterEnabled,
                onTapPhoto = onTapPhoto,
                onStartRecording = onStartRecording,
                onStopRecording = onStopRecording,
                onLockRecording = onLockRecording,
                onZoomFractionChange = onZoomFractionChange,
                onLockHaptic = onLockHaptic,
            )

            CameraGlassIconButton(
                icon = Icons.Default.Cameraswitch,
                contentDescription = "تعویض دوربین",
                onClick = onFlipCamera,
                sizeDp = 48,
            )
        }
    }
}

@Composable
internal fun CameraGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    sizeDp: Int = 42,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (active) VistaBrandColors.Coral.copy(alpha = 0.9f) else Color(0xC8101219))
            .border(
                width = 0.9.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
                ),
                shape = CircleShape,
            ),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}
