package ir.coffevista.vista_native.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors

/**
 * Signature Switch used across Vista design system.
 * Features Telegram/iOS tactile thumb stretch during press and smooth spring travel.
 */
@Composable
fun VistaSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    checkedTrackColor: Color = MaterialTheme.vistaColors.viuBlue,
    uncheckedTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    checkedThumbBorderColor: Color = MaterialTheme.vistaColors.viuBlue,
    uncheckedThumbBorderColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    thumbInnerColor: Color = MaterialTheme.colorScheme.surface,
    trackWidth: Dp = 44.dp,
    trackHeight: Dp = 24.dp,
    thumbSize: Dp = 18.dp,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptics = rememberVistaHaptics()

    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> (if (checked) checkedTrackColor else uncheckedTrackColor).copy(alpha = 0.38f)
            checked -> checkedTrackColor
            else -> uncheckedTrackColor
        },
        label = "VistaSwitchTrackColor",
    )

    val thumbBorderColor by animateColorAsState(
        targetValue = when {
            !enabled -> (if (checked) checkedThumbBorderColor else uncheckedThumbBorderColor).copy(alpha = 0.25f)
            checked -> checkedThumbBorderColor.copy(alpha = 0.2f)
            else -> uncheckedThumbBorderColor.copy(alpha = 0.35f)
        },
        label = "VistaSwitchThumbBorderColor",
    )

    val thumbInnerAnimatedColor by animateColorAsState(
        targetValue = when {
            !enabled -> thumbInnerColor.copy(alpha = 0.45f)
            checked -> Color.White
            else -> Color.White.copy(alpha = 0.94f)
        },
        label = "VistaSwitchThumbInnerColor",
    )

    val stretchExtra by animateDpAsState(
        targetValue = if (enabled && pressed) 4.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "VistaSwitchThumbStretch",
    )
    val thumbWidth = thumbSize + stretchExtra
    val trackPadding = ((trackHeight - thumbSize) / 2f).coerceAtLeast(2.dp)
    val maxOffset = (trackWidth - thumbWidth - trackPadding).coerceAtLeast(trackPadding)
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) maxOffset else trackPadding,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "VistaSwitchThumbOffset",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 22.dp),
                enabled = enabled && onCheckedChange != null,
                role = Role.Switch,
            ) {
                haptics.tap()
                onCheckedChange?.invoke(!checked)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .clip(RoundedCornerShape(percent = 50))
                .background(trackColor),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(width = thumbWidth, height = thumbSize)
                    .shadow(elevation = 1.5.dp, shape = CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(thumbInnerAnimatedColor)
                    .border(width = 0.75.dp, color = thumbBorderColor, shape = CircleShape),
            )
        }
    }
}
