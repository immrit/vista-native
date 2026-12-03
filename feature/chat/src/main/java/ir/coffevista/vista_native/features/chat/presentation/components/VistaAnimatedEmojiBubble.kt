package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import ir.coffevista.vista_native.core.designsystem.component.VistaEmoji
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Detects whether a message consists strictly of a single emoji with no other content.
 */
object SingleEmojiDetector {
    fun extractSingleEmoji(
        text: String,
        hasAttachment: Boolean,
        isForwarded: Boolean,
        hasReply: Boolean,
        hasSharedPost: Boolean,
        isDeleted: Boolean,
    ): String? {
        if (isDeleted || hasAttachment || isForwarded || hasReply || hasSharedPost) {
            return null
        }
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        if (isKeycapEmoji(trimmed)) return trimmed

        var baseEmojiCount = 0
        var pendingRegionalIndicator = false
        var i = 0
        val len = trimmed.length

        while (i < len) {
            val cp = trimmed.codePointAt(i)
            val charCount = Character.charCount(cp)

            when {
                cp == 0x200D || cp == 0xFE0F || cp == 0xFE0E || (cp in 0x1F3FB..0x1F3FF) -> {
                    if (pendingRegionalIndicator) return null
                }
                cp in 0x1F1E6..0x1F1FF -> {
                    if (pendingRegionalIndicator) {
                        // Second regional indicator completes the single flag emoji.
                        pendingRegionalIndicator = false
                    } else {
                        pendingRegionalIndicator = true
                        baseEmojiCount++
                    }
                }
                isEmojiCodePoint(cp) -> {
                    if (pendingRegionalIndicator) return null
                    if (i > 0) {
                        val prevCp = Character.codePointBefore(trimmed, i)
                        if (prevCp != 0x200D) {
                            baseEmojiCount++
                        }
                    } else {
                        baseEmojiCount++
                    }
                }
                else -> {
                    // Non-emoji character encountered!
                    return null
                }
            }
            i += charCount
        }

        if (pendingRegionalIndicator) return null
        return if (baseEmojiCount == 1) trimmed else null
    }

    private fun isKeycapEmoji(value: String): Boolean {
        val cps = mutableListOf<Int>()
        var i = 0
        while (i < value.length) {
            val cp = value.codePointAt(i)
            cps += cp
            i += Character.charCount(cp)
        }
        val validBase = cps.firstOrNull()?.let {
            it in '0'.code..'9'.code || it == '#'.code || it == '*'.code
        } ?: false
        if (!validBase) return false
        return when (cps.size) {
            2 -> cps[1] == 0x20E3
            3 -> cps[1] == 0xFE0F && cps[2] == 0x20E3
            else -> false
        }
    }

    private fun isEmojiCodePoint(cp: Int): Boolean {
        return (cp in 0x1F000..0x1FAFF) || // Supplementary emoji blocks (Unicode 6.0 through 16.0)
            (cp in 0x2600..0x27BF) ||     // Miscellaneous Symbols, Dingbats
            (cp in 0x2300..0x23FF) ||     // Miscellaneous Technical
            (cp in 0x2B50..0x2B55) ||     // Stars and symbols
            (cp == 0x203C || cp == 0x2049) ||
            (cp in 0x2194..0x21AA) ||
            (cp == 0x2934 || cp == 0x2935) ||
            (cp in 0x25AA..0x25FE) ||
            (cp == 0x3030 || cp == 0x303D || cp == 0x3297 || cp == 0x3299)
    }
}

private fun resolveTapGlowColor(emoji: String): Color = when (emoji) {
    "❤️", "❤", "🩷", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎",
    "💔", "❤️‍🔥", "❤️‍🩹", "💖", "💗", "💓", "💞", "💕", "❣️", "💘", "💝",
    "😍", "🥰", "😘", "😻", "😚", "😙",
    -> Color(0xFFFF2D55)

    "🔥", "💥", "⚡", "🎉", "🥳", "✨", "⭐", "🌟", "🎈", "🎲", "🎯", "🎳",
    -> Color(0xFFFF9F0A)

    else -> Color(0xFF4BA3E3)
}

/**
 * Large standalone Telegram animated emoji (.tgs Lottie). Non-animated emoji are
 * excluded upstream via [AnimatedEmojiCatalog.hasAnimation] and stay in normal
 * chat bubbles rather than being upscaled.
 */
@Composable
fun VistaAnimatedEmojiBubble(
    emoji: String,
    isMine: Boolean,
    modifier: Modifier = Modifier,
    emojiSize: Dp = 112.dp,
    seedKey: String = "",
    metaFooter: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val assetPath = remember(emoji, seedKey) {
        AnimatedEmojiCatalog.assetPathFor(context, emoji, seedKey)
    }
    if (assetPath != null) {
        val playOnceAndSettle = remember(emoji) { AnimatedEmojiCatalog.isOutcomeEmoji(emoji) }
        LottieEmojiBubble(
            emoji = emoji,
            assetPath = assetPath,
            playOnceAndSettle = playOnceAndSettle,
            modifier = modifier,
            emojiSize = emojiSize,
            metaFooter = metaFooter,
        )
    } else {
        // Defensive fallback: never enlarge or fake-animate non-animated emoji.
        Box(
            modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            VistaEmoji(emoji = emoji, size = 28.dp)
        }
    }
}

@Composable
private fun LottieEmojiBubble(
    emoji: String,
    assetPath: String,
    playOnceAndSettle: Boolean,
    modifier: Modifier,
    emojiSize: Dp,
    metaFooter: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tapGlowColor = remember(emoji) { resolveTapGlowColor(emoji) }

    val initialComposition = remember(assetPath) { AnimatedEmojiCatalog.cachedComposition(assetPath) }
    val composition by produceState(initialValue = initialComposition, key1 = assetPath) {
        if (value == null) {
            value = AnimatedEmojiCatalog.loadComposition(context, assetPath)
        }
    }

    var playToken by remember(assetPath) { mutableIntStateOf(0) }
    val progress = remember(assetPath) { Animatable(0f) }
    val tapScale = remember(assetPath) { Animatable(1f) }
    val burstProgress = remember(assetPath) { Animatable(1f) }

    // Outcome emojis (dice, darts, bowling) roll/throw once and rest on the landed face;
    // regular animated emojis loop gently like Telegram and replay on tap.
    LaunchedEffect(composition, playToken, playOnceAndSettle) {
        val loaded = composition ?: return@LaunchedEffect
        val durationMs = loaded.duration.toInt().coerceIn(800, 6000)
        if (playOnceAndSettle) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = LinearEasing,
                ),
            )
        } else {
            while (isActive) {
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = durationMs,
                        easing = LinearEasing,
                    ),
                )
                delay(900L)
            }
        }
    }

    Box(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(emojiSize + 10.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        playToken++
                        scope.launch {
                            tapScale.snapTo(0.92f)
                            tapScale.animateTo(
                                targetValue = 1.18f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                            tapScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                        scope.launch {
                            burstProgress.snapTo(0f)
                            burstProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = 480,
                                    easing = FastOutSlowInEasing,
                                ),
                            )
                        }
                    },
                )
                .drawBehind {
                    val b = burstProgress.value
                    if (b < 0.99f) {
                        val alpha = (1f - b) * 0.42f
                        val radius = size.minDimension * (0.34f + b * 0.34f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tapGlowColor.copy(alpha = alpha),
                                    tapGlowColor.copy(alpha = alpha * 0.35f),
                                    Color.Transparent,
                                ),
                                radius = radius,
                            ),
                            radius = radius,
                        )
                    }
                }
                .graphicsLayer {
                    scaleX = tapScale.value
                    scaleY = tapScale.value
                },
            contentAlignment = Alignment.Center,
        ) {
            val loaded = composition
            if (loaded == null) {
                // Keep a clean placeholder slot at normal emoji scale while decoding .tgs on IO.
                VistaEmoji(emoji = emoji, size = 36.dp)
            } else {
                LottieAnimation(
                    composition = loaded,
                    progress = { progress.value },
                    modifier = Modifier.size(emojiSize),
                )
            }
        }

        Box(
            modifier = Modifier
                .align(AbsoluteAlignment.BottomRight)
                .clip(RoundedCornerShape(10.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            CompositionLocalProvider(
                LocalContentColor provides Color.White,
                LocalTextStyle provides TextStyle(color = Color.White),
            ) {
                metaFooter()
            }
        }
    }
}
