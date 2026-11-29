package ir.coffevista.vista_native.features.profile.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.component.VistaGlassScreenScaffold
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaScreenColors
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale

/**
 * Shared Settings Glass Scaffold delegating to [VistaGlassScreenScaffold] with Telegram grouped canvas.
 */
@Composable
fun VistaSettingsGlassScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: (@Composable RowScope.(VistaGlassState, Boolean) -> Unit)? = null,
    snackbarHostState: SnackbarHostState? = null,
    bottomBar: (@Composable (VistaGlassState, Boolean) -> Unit)? = null,
    showMiniPlayer: Boolean = false,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    scrollableState: ScrollableState? = null,
    modifier: Modifier = Modifier,
    content: @Composable (topContentPadding: Dp, bottomContentPadding: Dp, glassState: VistaGlassState) -> Unit,
) {
    VistaGlassScreenScaffold(
        title = title,
        onBack = onBack,
        subtitle = subtitle,
        actions = actions,
        snackbarHostState = snackbarHostState,
        bottomBar = bottomBar,
        showMiniPlayer = showMiniPlayer,
        hideShellBottomBar = true,
        layoutDirection = layoutDirection,
        scrollableState = scrollableState,
        useGroupedCanvas = true,
        modifier = modifier,
        content = content,
    )
}

/**
 * Reusable Section Header for Settings groups (Telegram/iOS grouped list style).
 */
@Composable
fun VistaSettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge.copy(
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 7.dp),
    )
}

/**
 * Reusable Group Container matching AccountDetails / Telegram Passport cards.
 */
@Composable
fun VistaSettingsGroup(
    modifier: Modifier = Modifier,
    backgroundColor: Color? = null,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val screenColors = rememberVistaScreenColors()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp),
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor ?: screenColors.card,
        border = BorderStroke(0.6.dp, screenColors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            content = content,
        )
    }
}

/**
 * Reusable Settings Tile with Telegram press compression and crisp 36.dp tinted icon badge.
 */
@Composable
fun VistaSettingsTile(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconContainerColor: Color? = null,
    titleColor: Color = MaterialTheme.colorScheme.onBackground,
    trailing: @Composable (() -> Unit)? = null,
    showChevron: Boolean = true,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val screenColors = rememberVistaScreenColors()
    val haptics = rememberVistaHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedIconBg = iconContainerColor
        ?: iconColor.copy(alpha = if (screenColors.isDark) 0.14f else 0.10f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (enabled && onClick != null) {
                    Modifier.vistaPressScale(0.985f, enabled = true, interactionSource = interactionSource)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                enabled = enabled && onClick != null,
            ) {
                haptics.tap()
                onClick?.invoke()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(resolvedIconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) iconColor else iconColor.copy(alpha = 0.38f),
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(13.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) titleColor else titleColor.copy(alpha = 0.38f),
                ),
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (trailing != null) {
            trailing()
        } else if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Reusable Settings Switch Tile with tactile VistaSwitch.
 */
@Composable
fun VistaSettingsSwitch(
    title: String,
    value: Boolean,
    onChanged: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    iconContainerColor: Color? = null,
    enabled: Boolean = true,
) {
    val screenColors = rememberVistaScreenColors()
    val haptics = rememberVistaHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val resolvedIconBg = iconContainerColor
        ?: iconColor.copy(alpha = if (screenColors.isDark) 0.14f else 0.10f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (enabled && onChanged != null) {
                    Modifier.vistaPressScale(0.99f, enabled = true, interactionSource = interactionSource)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(bounded = true),
                enabled = enabled && onChanged != null,
            ) {
                haptics.tap()
                onChanged?.invoke(!value)
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(resolvedIconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) iconColor else iconColor.copy(alpha = 0.38f),
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(13.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.38f),
                ),
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        ir.coffevista.vista_native.core.designsystem.component.VistaSwitch(
            checked = value,
            onCheckedChange = if (enabled && onChanged != null) onChanged else null,
            enabled = enabled && onChanged != null,
        )
    }
}

/**
 * Telegram/iOS-style inset hairline divider aligned with leading icon text column.
 */
@Composable
fun VistaSettingsDivider(
    modifier: Modifier = Modifier,
    fullWidth: Boolean = false,
) {
    val screenColors = rememberVistaScreenColors()
    HorizontalDivider(
        modifier = if (fullWidth) {
            modifier.padding(horizontal = 16.dp)
        } else {
            modifier.padding(start = 64.dp, end = 16.dp)
        },
        thickness = 0.5.dp,
        color = screenColors.divider,
    )
}

/**
 * Option data class for Choice Bottom Sheet
 */
data class VistaChoiceOption<T>(
    val value: T,
    val label: String,
    val description: String? = null,
)

/**
 * Reusable Persian RTL Choice Modal Bottom Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> VistaSettingsChoiceBottomSheet(
    title: String,
    options: List<VistaChoiceOption<T>>,
    selectedValue: T,
    onOptionSelected: (T) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState = rememberModalBottomSheetState(),
) {
    val screenColors = rememberVistaScreenColors()
    val haptics = rememberVistaHaptics()
    CompositionLocalProvider(LocalLayoutDirection provides LocalLayoutDirection.current) {
        ModalBottomSheet(
            onDismissRequest = onDismissRequest,
            sheetState = sheetState,
            containerColor = screenColors.card,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier.padding(bottom = 14.dp),
                )

                options.forEachIndexed { index, option ->
                    val isSelected = option.value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .vistaPressScale(0.985f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = if (screenColors.isDark) 0.14f else 0.09f)
                                else Color.Transparent,
                            )
                            .clickable {
                                haptics.tap()
                                onOptionSelected(option.value)
                                onDismissRequest()
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onBackground,
                                ),
                            )
                            if (!option.description.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                )
                            }
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "انتخاب شده",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    if (index < options.size - 1) {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
