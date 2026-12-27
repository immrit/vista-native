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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.MusicNote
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors

/**
 * Top frosted-glass floating toolbar for the layered story editor.
 *
 * Calls [onFlushTransient] synchronously before Undo, Redo, or opening tool overlays.
 */
@Composable
internal fun EditorTopToolbar(
    canUndo: Boolean,
    canRedo: Boolean,
    hasMusic: Boolean,
    onFlushTransient: () -> Unit,
    onClose: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenText: () -> Unit,
    onOpenStickers: () -> Unit,
    onOpenDrawing: () -> Unit,
    onOpenCutout: () -> Unit,
    onOpenMusic: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EditorGlassCircleButton(
                icon = Icons.Default.Close,
                contentDescription = "بستن ادیتور",
                onClick = {
                    onFlushTransient()
                    onClose()
                },
            )
            if (canUndo) {
                EditorGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "بازگشت",
                    onClick = {
                        onFlushTransient()
                        onUndo()
                    },
                )
            }
            if (canRedo) {
                EditorGlassCircleButton(
                    icon = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "انجام مجدد",
                    onClick = {
                        onFlushTransient()
                        onRedo()
                    },
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EditorGlassCircleSlot(
                onClick = {
                    onFlushTransient()
                    onOpenText()
                },
            ) {
                Text(
                    text = "Aa",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }

            EditorGlassCircleButton(
                icon = Icons.Default.EmojiEmotions,
                contentDescription = "استیکرها",
                onClick = {
                    onFlushTransient()
                    onOpenStickers()
                },
            )

            EditorGlassCircleButton(
                icon = Icons.Default.Brush,
                contentDescription = "نقاشی",
                onClick = {
                    onFlushTransient()
                    onOpenDrawing()
                },
            )

            EditorGlassCircleButton(
                icon = Icons.Default.AddPhotoAlternate,
                contentDescription = "برش عکس",
                onClick = {
                    onFlushTransient()
                    onOpenCutout()
                },
            )

            EditorGlassCircleButton(
                icon = Icons.Default.MusicNote,
                contentDescription = "موزیک",
                active = hasMusic,
                onClick = {
                    onFlushTransient()
                    onOpenMusic()
                },
            )
        }
    }
}

@Composable
internal fun EditorGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    sizeDp: Int = 40,
    containerColor: Color = Color(0x9E0E1017),
    iconTint: Color = if (active) VistaBrandColors.ViuBlue else Color.White,
) {
    EditorGlassCircleSlot(
        onClick = onClick,
        modifier = modifier,
        active = active,
        sizeDp = sizeDp,
        containerColor = containerColor,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
internal fun EditorGlassCircleSlot(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    sizeDp: Int = 40,
    containerColor: Color = Color(0x9E0E1017),
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "editor_circle_scale",
    )
    val borderBrush = Brush.verticalGradient(
        colors = if (active) {
            listOf(Color.White.copy(alpha = 0.85f), VistaBrandColors.ViuBlue.copy(alpha = 0.55f))
        } else {
            listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
        },
    )

    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.4f
            }
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .border(
                width = if (active) 1.dp else 0.75.dp,
                brush = borderBrush,
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
