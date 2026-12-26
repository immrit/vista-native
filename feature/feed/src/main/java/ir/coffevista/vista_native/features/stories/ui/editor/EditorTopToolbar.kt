package ir.coffevista.vista_native.features.stories.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Top glassmorphic toolbar for the layered story editor.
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
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                    sizeDp = 36,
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
                    sizeDp = 36,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xB8101219))
                    .border(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
                        ),
                        shape = CircleShape,
                    )
                    .clickable {
                        onFlushTransient()
                        onOpenText()
                    },
                contentAlignment = Alignment.Center,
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
                sizeDp = 38,
            )

            EditorGlassCircleButton(
                icon = Icons.Default.Brush,
                contentDescription = "نقاشی",
                onClick = {
                    onFlushTransient()
                    onOpenDrawing()
                },
                sizeDp = 38,
            )

            EditorGlassCircleButton(
                icon = Icons.Default.AddPhotoAlternate,
                contentDescription = "برش عکس",
                onClick = {
                    onFlushTransient()
                    onOpenCutout()
                },
                sizeDp = 38,
            )

            EditorGlassCircleButton(
                icon = Icons.Default.MusicNote,
                contentDescription = "موزیک",
                active = hasMusic,
                onClick = {
                    onFlushTransient()
                    onOpenMusic()
                },
                sizeDp = 38,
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
) {
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(if (active) Color(0xFF0097C7) else Color(0xB8101219))
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f)),
                ),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(19.dp),
        )
    }
}
