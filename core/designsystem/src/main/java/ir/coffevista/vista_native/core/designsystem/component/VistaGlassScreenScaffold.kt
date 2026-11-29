package ir.coffevista.vista_native.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassScrollSync
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.VistaGlassTokens
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassState
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlass
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassHalo
import ir.coffevista.vista_native.core.designsystem.glass.vistaGlassSource
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale

@Immutable
data class VistaScreenColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val cardBorder: Color,
    val divider: Color,
    val glassPillTint: Color,
)

@Composable
fun rememberVistaScreenColors(useGroupedCanvas: Boolean = true): VistaScreenColors {
    val bg = MaterialTheme.colorScheme.background
    val isDark = bg.luminance() < 0.5f
    return remember(isDark, bg, useGroupedCanvas) {
        VistaScreenColors(
            isDark = isDark,
            canvas = if (useGroupedCanvas) {
                if (isDark) Color(0xFF0B0D11) else Color(0xFFF3F4F6)
            } else {
                bg
            },
            card = if (isDark) Color(0xFF15181E) else Color(0xFFFFFFFF),
            cardBorder = if (isDark) Color(0x18FFFFFF) else Color(0x0D000000),
            divider = if (isDark) Color(0x14FFFFFF) else Color(0x0D000000),
            glassPillTint = if (isDark) Color(0xFF16191E) else Color(0xFFFFFFFF),
        )
    }
}

/**
 * Floating 40.dp circular Liquid Glass action button matching Telegram/Vista headers.
 */
@Composable
fun VistaGlassCircleAction(
    glassState: VistaGlassState,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    pillTint: Color = if (isDark) Color(0xFF16191E) else Color(0xFFFFFFFF),
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptics = rememberVistaHaptics()
    val glassAlpha = if (isDark) 0.56f else 0.68f
    Box(
        modifier = modifier
            .size(40.dp)
            .vistaPressScale(pressedScale = 0.92f, enabled = enabled, interactionSource = interactionSource)
            .vistaGlass(
                state = glassState,
                shape = CircleShape,
                tint = pillTint,
                isDark = isDark,
                blurRadius = VistaGlassTokens.PillBlur,
                tintAlphaOverride = glassAlpha,
                rimWidth = 0.65.dp,
                shadowElevation = 2.dp,
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
            ) {
                haptics.tap()
                onClick()
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/**
 * Unified Telegram + Liquid Glass screen scaffold used across Settings, Pricing, EditProfile, and feature subscreens.
 */
@Composable
fun VistaGlassScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: (@Composable RowScope.(VistaGlassState, Boolean) -> Unit)? = null,
    snackbarHostState: SnackbarHostState? = null,
    bottomBar: (@Composable (VistaGlassState, Boolean) -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    showMiniPlayer: Boolean = false,
    hideShellBottomBar: Boolean = true,
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    scrollableState: ScrollableState? = null,
    useGroupedCanvas: Boolean = true,
    content: @Composable (topContentPadding: Dp, bottomContentPadding: Dp, glassState: VistaGlassState) -> Unit,
) {
    if (hideShellBottomBar) {
        val bottomBarVisibility = LocalBottomBarVisibility.current
        DisposableEffect(Unit) {
            bottomBarVisibility(false)
            onDispose {
                bottomBarVisibility(true)
            }
        }
    }

    val colors = rememberVistaScreenColors(useGroupedCanvas = useGroupedCanvas)
    val glassState = rememberVistaGlassState()
    if (scrollableState != null) {
        VistaGlassScrollSync(glassState, scrollableState)
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val miniPlayerExtra = if (showMiniPlayer) LocalMiniPlayerSlot.current.extraHeight else 0.dp
    val topContentPadding = statusBarTop + 60.dp + miniPlayerExtra
    val bottomContentPadding = navBarBottom + if (bottomBar != null) 88.dp else 28.dp

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.canvas),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .vistaGlassSource(glassState)
                    .background(colors.canvas),
            ) {
                content(topContentPadding, bottomContentPadding, glassState)
            }

            // Pinned Telegram Floating Glass Top Bar + Smooth Top Halo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(topContentPadding + 30.dp)
                        .vistaGlassHalo(
                            state = glassState,
                            isDark = colors.isDark,
                            tint = colors.canvas,
                            blurRadius = 26.dp,
                            startOffsetFraction = 0f,
                            maxAlpha = 0.95f,
                            fromTop = true,
                        ),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 14.dp),
                    ) {
                        if (onBack != null) {
                            VistaGlassCircleAction(
                                glassState = glassState,
                                isDark = colors.isDark,
                                pillTint = colors.glassPillTint,
                                onClick = onBack,
                                modifier = Modifier.align(Alignment.CenterStart),
                            ) {
                                Icon(
                                    imageVector = VistaIcons.ChevronBack,
                                    contentDescription = "بازگشت",
                                    modifier = Modifier.size(21.dp),
                                    tint = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 56.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (actions != null) {
                            Row(
                                modifier = Modifier.align(Alignment.CenterEnd),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                content = { actions(glassState, colors.isDark) },
                            )
                        }
                    }
                    if (showMiniPlayer) {
                        VistaMiniPlayerHost(glassState = glassState)
                    }
                }
            }

            if (bottomBar != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .vistaGlassHalo(
                            state = glassState,
                            isDark = colors.isDark,
                            tint = colors.canvas,
                            blurRadius = 24.dp,
                            startOffsetFraction = 0.0f,
                            maxAlpha = 0.98f,
                            fromTop = false,
                        )
                        .navigationBarsPadding(),
                ) {
                    bottomBar(glassState, colors.isDark)
                }
            }

            if (floatingActionButton != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(16.dp),
                ) {
                    floatingActionButton()
                }
            }

            if (snackbarHostState != null) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(
                            bottom = if (bottomBar != null) 78.dp else 12.dp,
                            start = 16.dp,
                            end = 16.dp,
                        ),
                )
            }
        }
    }
}
