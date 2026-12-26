package ir.coffevista.vista_native.features.stories.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import kotlinx.coroutines.delay

/**
 * Bottom translucent glass reply composer and reaction bar for `StoryPlayerScreen`.
 * All micro-interactions run strictly in the GPU `graphicsLayer` phase.
 */
@Composable
internal fun StoryReplyComposer(
    visible: Boolean,
    isOwnStory: Boolean,
    viewCount: Int,
    canReply: Boolean,
    replyDisabledReason: String?,
    replyText: String,
    isSendingReply: Boolean,
    isLiked: Boolean,
    showQuickReactions: Boolean,
    onReplyTextChange: (String) -> Unit,
    onReplyFocusChanged: (Boolean) -> Unit,
    onSendReply: () -> Unit,
    onToggleLike: () -> Unit,
    onQuickReaction: (String) -> Unit,
    onOpenViewers: () -> Unit,
    onOpenHighlight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var likePopTarget by remember { mutableFloatStateOf(1f) }
    val likePopScale by animateFloatAsState(
        targetValue = likePopTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        finishedListener = { likePopTarget = 1f },
        label = "story_like_pop",
    )

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                    ),
                )
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!isOwnStory && showQuickReactions) {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xD9141722))
                        .border(0.9.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    listOf("❤️", "🔥", "😂", "😍", "👏", "😮").forEachIndexed { index, emoji ->
                        val popAnim = remember { Animatable(0f) }
                        LaunchedEffect(Unit) {
                            delay(index * 28L)
                            popAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                            )
                        }
                        Text(
                            text = emoji,
                            fontSize = 22.sp,
                            modifier = Modifier
                                .graphicsLayer {
                                    val p = popAnim.value
                                    val s = if (p < 0.85f) p * 1.18f else 1f + (1f - p) * 0.6f
                                    scaleX = s.coerceAtLeast(0f)
                                    scaleY = s.coerceAtLeast(0f)
                                    translationY = (1f - p) * 8.dp.toPx()
                                    alpha = p.coerceIn(0f, 1f)
                                }
                                .vistaPressScale(pressedScale = 0.84f)
                                .clickable { onQuickReaction(emoji) },
                        )
                    }
                }
            }

            if (isOwnStory) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .vistaPressScale(pressedScale = 0.92f)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xC8101219))
                            .border(0.85.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                            .clickable(onClick = onOpenViewers)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${viewCount.toPersianDigits()} بازدید",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .vistaPressScale(pressedScale = 0.92f)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xC8101219))
                            .border(0.85.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(50))
                            .clickable(onClick = onOpenHighlight)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmark,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "هایلایت",
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (canReply) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xBF12141D))
                                .border(0.9.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                                .padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (replyText.isEmpty()) {
                                    Text(
                                        text = "پاسخ به استوری…",
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 13.sp,
                                    )
                                }
                                BasicTextField(
                                    value = replyText,
                                    onValueChange = { onReplyTextChange(it.take(StoryPlayerViewModel.MAX_REPLY_LENGTH)) },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        textDirection = TextDirection.Content,
                                    ),
                                    cursorBrush = SolidColor(VistaBrandColors.ViuBlue),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { if (replyText.isNotBlank()) onSendReply() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { onReplyFocusChanged(it.isFocused) },
                                )
                            }
                            if (replyText.isNotBlank()) {
                                if (isSendingReply) {
                                    CircularProgressIndicator(
                                        color = VistaBrandColors.ViuBlue,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "ارسال پاسخ",
                                        tint = VistaBrandColors.ViuBlue,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .vistaPressScale(pressedScale = 0.88f)
                                            .clickable(onClick = onSendReply),
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0x9912141D))
                                .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                        ) {
                            Text(
                                text = replyDisabledReason ?: "امکان پاسخ به این استوری غیرفعال است",
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 12.sp,
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            likePopTarget = 1.24f
                            onToggleLike()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .vistaPressScale(pressedScale = 0.90f)
                            .clip(CircleShape)
                            .background(Color(0xBF12141D))
                            .border(0.9.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "لایک",
                            tint = if (isLiked) Color(0xFFFF3B5C) else Color.White,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer {
                                    scaleX = likePopScale
                                    scaleY = likePopScale
                                },
                        )
                    }
                }
            }
        }
    }
}
