package ir.coffevista.vista_native.features.profile.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.features.profile.data.SocialProfileAnalysisDto
import kotlinx.coroutines.delay
import java.util.UUID

data class ProfileAiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false,
)

data class ProfileAiUiState(
    val isVisible: Boolean = false,
    val mode: String = "insight",
    val isLoading: Boolean = false,
    val result: SocialProfileAnalysisDto? = null,
    val messages: List<ProfileAiChatMessage> = emptyList(),
    val isSendingMessage: Boolean = false,
    val suggestedQuestions: List<String> = emptyList(),
    val error: String? = null,
)

@Composable
internal fun ProfileAiSparkleIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = VistaIcons.VistaAi,
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileAiVibeBottomSheet(
    username: String?,
    isOwnProfile: Boolean,
    state: ProfileAiUiState,
    onSelectMode: (String) -> Unit,
    onSendQuestion: (String) -> Unit = {},
    onRetry: () -> Unit,
    onResetChat: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    if (!state.isVisible) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val clipboard = LocalClipboardManager.current

    val sheetSurface = MaterialTheme.colorScheme.surface
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var copiedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            delay(1800)
            copiedId = null
        }
    }

    var draft by rememberSaveable(username) { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.isSendingMessage) {
        if (state.messages.isNotEmpty() || state.isSendingMessage) {
            val targetIdx = listState.layoutInfo.totalItemsCount - 1
            if (targetIdx >= 0) {
                runCatching { listState.animateScrollToItem(targetIdx) }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(inkSecondary.copy(alpha = 0.28f)),
            )
        },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                // Minimal native header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        ProfileAiSparkleIcon(tint = inkPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (!username.isNullOrBlank()) "تحلیل \u2066@$username\u2069" else "تحلیل پروفایل",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            ),
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.messages.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onResetChat()
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "گفتگوی جدید",
                                    tint = inkSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onDismiss()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "بستن",
                                tint = inkSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }

                // Flat native underline tab bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    ProfileModeUnderlineTab(
                        label = "پرسونا",
                        selected = state.mode == "insight",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tap()
                            onSelectMode("insight")
                        },
                    )
                    ProfileModeUnderlineTab(
                        label = "شوخی / Roast",
                        selected = state.mode == "roast",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tap()
                            onSelectMode("roast")
                        },
                    )
                    if (!isOwnProfile) {
                        ProfileModeUnderlineTab(
                            label = "تفاهم",
                            selected = state.mode == "compatibility",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tap()
                                onSelectMode("compatibility")
                            },
                        )
                    }
                }
                HorizontalDivider(color = hairline, thickness = 0.5.dp)

                // Borderless editorial body + chat thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item(key = "profile-body-${state.mode}") {
                        when {
                            state.isLoading -> {
                                ProfileAiShimmerBlock(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                )
                            }

                            state.error != null -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp),
                                ) {
                                    Text(
                                        text = state.error,
                                        fontFamily = VistaFontFamily,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 13.5.sp,
                                        lineHeight = 22.sp,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            haptics.tap()
                                            onRetry()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = "تلاش مجدد",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }

                            state.result != null -> {
                                val res = state.result
                                val iceCopied = copiedId == "icebreaker"
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = res.title.ifBlank { "تحلیل پروفایل" },
                                            fontFamily = VistaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            lineHeight = 24.sp,
                                            color = inkPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        res.compatibilityScore?.let { score ->
                                            Spacer(Modifier.width(12.dp))
                                            MinimalCompatibilityRing(score = score)
                                        }
                                    }

                                    if (res.summary.isNotBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = res.summary,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 14.5.sp,
                                            lineHeight = 25.sp,
                                            color = inkPrimary.copy(alpha = 0.92f),
                                        )
                                    }

                                    if (res.highlights.isNotEmpty()) {
                                        Spacer(Modifier.height(14.dp))
                                        res.highlights.forEach { hl ->
                                            Row(
                                                modifier = Modifier.padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .padding(top = 9.dp)
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(inkSecondary.copy(alpha = 0.55f)),
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Text(
                                                    text = hl,
                                                    fontFamily = VistaFontFamily,
                                                    fontSize = 14.sp,
                                                    lineHeight = 23.sp,
                                                    color = inkPrimary.copy(alpha = 0.90f),
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }

                                    if (res.icebreaker.isNotBlank()) {
                                        Spacer(Modifier.height(16.dp))
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = tonalSurface,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    haptics.confirm()
                                                    clipboard.setText(AnnotatedString(res.icebreaker))
                                                    copiedId = "icebreaker"
                                                },
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = "پیشنهاد شروع گفتگو",
                                                        fontFamily = VistaFontFamily,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = inkSecondary,
                                                    )
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = if (iceCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                            contentDescription = null,
                                                            tint = if (iceCopied) MaterialTheme.vistaColors.success else inkSecondary,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                            text = if (iceCopied) "کپی شد" else "کپی",
                                                            fontFamily = VistaFontFamily,
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = if (iceCopied) MaterialTheme.vistaColors.success else inkSecondary,
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(6.dp))
                                                Text(
                                                    text = res.icebreaker,
                                                    fontFamily = VistaFontFamily,
                                                    fontSize = 13.5.sp,
                                                    lineHeight = 22.sp,
                                                    color = inkPrimary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Natural follow-up messages
                    items(state.messages, key = { it.id }) { msg ->
                        if (msg.isUser) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.Start,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = tonalSurface,
                                    modifier = Modifier.widthIn(max = 280.dp),
                                ) {
                                    Text(
                                        text = msg.text,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = 22.sp,
                                        color = inkPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp),
                            ) {
                                ProfileAiSparkleIcon(
                                    tint = if (msg.isError) MaterialTheme.colorScheme.error else inkSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = msg.text,
                                    fontFamily = VistaFontFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 25.sp,
                                    color = if (msg.isError) MaterialTheme.colorScheme.error else inkPrimary.copy(alpha = 0.92f),
                                )
                                if (!msg.isError) {
                                    val isCopied = copiedId == msg.id
                                    val successColor = MaterialTheme.vistaColors.success
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptics.confirm()
                                                clipboard.setText(AnnotatedString(msg.text))
                                                copiedId = msg.id
                                            }
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = if (isCopied) "کپی شد" else "کپی",
                                            tint = if (isCopied) successColor else inkSecondary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isCopied) "کپی شد" else "کپی",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isCopied) successColor else inkSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.isSendingMessage) {
                        item(key = "profile-sending") {
                            ProfileAiShimmerBlock(
                                statusLabel = "در حال پاسخ…",
                                compact = true,
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                        }
                    }
                }

                // Clean monochrome bottom composer
                HorizontalDivider(color = hairline, thickness = 0.5.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sheetSurface)
                        .padding(top = 8.dp, bottom = 10.dp),
                ) {
                    if (state.suggestedQuestions.isNotEmpty() && !state.isSendingMessage) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            items(state.suggestedQuestions, key = { it }) { suggestion ->
                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        onSendQuestion(suggestion)
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = tonalSurface,
                                ) {
                                    Text(
                                        text = suggestion,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = inkPrimary.copy(alpha = 0.88f),
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }

                    val canSend = draft.trim().isNotEmpty() && !state.isSendingMessage
                    val submitAction = {
                        val q = draft.trim()
                        if (q.isNotEmpty() && !state.isSendingMessage) {
                            haptics.confirm()
                            draft = ""
                            onSendQuestion(q)
                        }
                    }
                    val placeholder = if (!username.isNullOrBlank()) {
                        "درباره \u2066@$username\u2069 بپرس…"
                    } else {
                        "سوالی درباره این پروفایل…"
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(tonalSurface)
                            .padding(start = 16.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp),
                        ) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    fontFamily = VistaFontFamily,
                                    fontSize = 13.5.sp,
                                    color = inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = draft,
                                onValueChange = { if (it.length <= 1500) draft = it },
                                modifier = Modifier.fillMaxWidth(),
                                textStyle = TextStyle(
                                    fontFamily = VistaFontFamily,
                                    fontSize = 14.sp,
                                    color = inkPrimary,
                                    textDirection = TextDirection.Content,
                                ),
                                cursorBrush = SolidColor(inkPrimary),
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { submitAction() }),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            onClick = { if (canSend) submitAction() },
                            enabled = canSend,
                            shape = CircleShape,
                            color = if (canSend) MaterialTheme.colorScheme.primary else inkPrimary.copy(alpha = 0.10f),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "ارسال سوال",
                                    tint = if (canSend) MaterialTheme.colorScheme.onPrimary else inkSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalCompatibilityRing(score: Int) {
    val clamped = score.coerceIn(0, 100)
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val animatedSweep by animateFloatAsState(
        targetValue = clamped / 100f * 360f,
        animationSpec = tween(durationMillis = 700),
        label = "compatSweep",
    )
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(48.dp)) {
            val strokeWidth = 3.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = inkPrimary,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "$clamped٪",
            fontFamily = VistaFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = inkPrimary,
        )
    }
}

@Composable
private fun ProfileModeUnderlineTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) inkPrimary else inkSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .height(2.dp)
                .clip(CircleShape)
                .background(if (selected) inkPrimary else Color.Transparent),
        )
    }
}

@Composable
private fun ProfileAiShimmerBlock(
    modifier: Modifier = Modifier,
    statusLabel: String = "در حال تحلیل پروفایل…",
    compact: Boolean = false,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val transition = rememberInfiniteTransition(label = "profAiShimmer")
    val shift by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shift",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            ink.copy(alpha = 0.06f),
            ink.copy(alpha = 0.13f),
            ink.copy(alpha = 0.06f),
        ),
        start = Offset(shift * 600f - 200f, 0f),
        end = Offset(shift * 600f + 200f, 120f),
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProfileAiSparkleIcon(
                tint = inkSecondary,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer(alpha = pulse),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = statusLabel,
                fontFamily = VistaFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = inkSecondary,
            )
        }
        Spacer(Modifier.height(14.dp))
        if (!compact) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(15.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(shimmerBrush),
            )
            Spacer(Modifier.height(12.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush),
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush),
        )
        if (!compact) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush),
            )
        }
    }
}
