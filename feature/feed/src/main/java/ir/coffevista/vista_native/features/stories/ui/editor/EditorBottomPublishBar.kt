package ir.coffevista.vista_native.features.stories.ui.editor

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.stories.domain.StoryDurationType
import ir.coffevista.vista_native.features.stories.domain.StoryPrivacyType

/**
 * Airy, modern floating bottom action bar for the layered story editor.
 *
 * Uses translucent dark glass controls with subtle tinted icon accents and a crisp white
 * primary Publish capsule (zero bulky solid-colored pill clutter).
 *
 * Calls [onFlushTransient] synchronously before Publish or Save-to-Gallery.
 */
@Composable
internal fun EditorBottomPublishBar(
    privacyType: StoryPrivacyType,
    durationType: StoryDurationType,
    canPublish: Boolean,
    isBusy: Boolean,
    onFlushTransient: () -> Unit,
    onOpenPublishConfig: () -> Unit,
    onSaveToGallery: () -> Unit,
    onPublish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val isCloseFriends = privacyType == StoryPrivacyType.CloseFriends
        val is48h = durationType == StoryDurationType.Hours48

        EditorCompactGlassAction(
            text = if (isCloseFriends) "دوستان نزدیک" else "همه",
            icon = if (isCloseFriends) Icons.Default.Star else Icons.Default.People,
            iconTint = if (isCloseFriends) Color(0xFF22C55E) else Color.White.copy(alpha = 0.92f),
            rimTint = if (isCloseFriends) Color(0x6622C55E) else Color.White.copy(alpha = 0.22f),
            onClick = {
                onFlushTransient()
                onOpenPublishConfig()
            },
        )

        EditorCompactGlassAction(
            text = if (is48h) "۴۸س" else "۲۴س",
            icon = Icons.Default.AccessTime,
            iconTint = if (is48h) VistaBrandColors.ViuBlue else Color.White.copy(alpha = 0.92f),
            rimTint = if (is48h) VistaBrandColors.ViuBlue.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.22f),
            onClick = {
                onFlushTransient()
                onOpenPublishConfig()
            },
        )

        EditorGlassCircleButton(
            icon = Icons.Default.Download,
            contentDescription = "ذخیره در گالری",
            onClick = {
                if (!isBusy) {
                    onFlushTransient()
                    onSaveToGallery()
                }
            },
            sizeDp = 42,
            containerColor = Color(0xB812141C),
        )

        EditorPrimaryPublishCta(
            text = if (isBusy) "در حال ارسال…" else "انتشار",
            enabled = canPublish && !isBusy,
            onClick = {
                onFlushTransient()
                onPublish()
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EditorCompactGlassAction(
    text: String,
    icon: ImageVector,
    iconTint: Color,
    rimTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "editor_action_scale",
    )
    val shape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Color(0xB812141C), shape)
            .border(
                width = 0.75.dp,
                brush = Brush.verticalGradient(
                    listOf(rimTint, rimTint.copy(alpha = 0.22f)),
                ),
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun EditorPrimaryPublishCta(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "editor_publish_scale",
    )
    val shape = RoundedCornerShape(50)
    val contentColor = if (enabled) Color(0xFF0E1016) else Color.White.copy(alpha = 0.52f)

    Row(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                color = if (enabled) Color.White else Color(0x88141720),
                shape = shape,
            )
            .border(
                width = if (enabled) 0.dp else 0.75.dp,
                color = if (enabled) Color.Transparent else Color.White.copy(alpha = 0.16f),
                shape = shape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(15.dp),
        )
    }
}
