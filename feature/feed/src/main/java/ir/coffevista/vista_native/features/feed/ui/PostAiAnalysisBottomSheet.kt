package ir.coffevista.vista_native.features.feed.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Public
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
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
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import kotlinx.coroutines.delay

@Composable
internal fun VistaAiSparkleIcon(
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
fun PostAiAnalysisBottomSheet(
    state: PostAiUiState,
    onSelectMode: (String) -> Unit,
    onSendQuestion: (String) -> Unit = {},
    onRetry: () -> Unit,
    onResetChat: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val post = state.post ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val clipboard = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    val sheetSurface = MaterialTheme.colorScheme.surface
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    var draft by rememberSaveable(post.id) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    var copiedId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(copiedId) {
        if (copiedId != null) {
            delay(1800)
            copiedId = null
        }
    }

    LaunchedEffect(post.id, state.focusInputOnOpen) {
        if (state.focusInputOnOpen) {
            delay(180)
            runCatching { focusRequester.requestFocus() }
        }
    }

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
                    .fillMaxHeight(0.88f)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VistaAiSparkleIcon(tint = inkPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "ویستا AI",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            ),
                            color = inkPrimary,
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
                    PostAiUnderlineTab(
                        label = "توضیح پست",
                        selected = state.mode == "explain",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tap()
                            onSelectMode("explain")
                        },
                    )
                    PostAiUnderlineTab(
                        label = "راستی‌آزمایی",
                        selected = state.mode == "fact_check",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tap()
                            onSelectMode("fact_check")
                        },
                    )
                    PostAiUnderlineTab(
                        label = "جمع‌بندی نظرات",
                        selected = state.mode == "comments_summary",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.tap()
                            onSelectMode("comments_summary")
                        },
                    )
                }
                HorizontalDivider(color = hairline, thickness = 0.5.dp)

                // Scrollable editorial body + conversation thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Compact Telegram-style quote strip
                    val snippetText = post.content?.trim().orEmpty()
                    val previewImg = post.imageUrl?.takeIf { it.isNotBlank() }
                        ?: post.imageUrls.firstOrNull()?.takeIf { it.isNotBlank() }
                    if (snippetText.isNotBlank() || !post.authorUsername.isNullOrBlank() || previewImg != null) {
                        item(key = "post-context-quote") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tonalSurface.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height(30.dp)
                                            .clip(CircleShape)
                                            .background(inkSecondary.copy(alpha = 0.4f)),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        post.authorUsername?.takeIf { it.isNotBlank() }?.let { uname ->
                                            Text(
                                                text = "\u2066@$uname\u2069",
                                                fontFamily = VistaFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = inkSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                        val line = snippetText.ifBlank { "پست تصویری" }
                                        Text(
                                            text = line,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.5.sp,
                                            color = inkPrimary.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (previewImg != null) {
                                        Spacer(Modifier.width(10.dp))
                                        AsyncImage(
                                            model = previewImg,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Main borderless editorial analysis / summary
                    item(key = "mode-body-${state.mode}") {
                        when {
                            state.isLoading -> {
                                PostAiShimmerBlock(
                                    statusLabel = when (state.mode) {
                                        "fact_check" -> "در حال راستی‌آزمایی…"
                                        "comments_summary" -> "در حال جمع‌بندی نظرات…"
                                        else -> "در حال تحلیل پست…"
                                    },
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

                            state.mode == "comments_summary" && state.commentsSummary != null -> {
                                val sum = state.commentsSummary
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
                                            text = "جمع‌بندی ${sum.commentCount} دیدگاه",
                                            fontFamily = VistaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = inkPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (sum.overallMood.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = tonalSurface,
                                            ) {
                                                Text(
                                                    text = sum.overallMood,
                                                    fontFamily = VistaFontFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = inkSecondary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (sum.summary.isNotBlank()) {
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            text = sum.summary,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 14.5.sp,
                                            lineHeight = 25.sp,
                                            color = inkPrimary.copy(alpha = 0.92f),
                                        )
                                    }

                                    if (sum.viewpoints.isNotEmpty()) {
                                        Spacer(Modifier.height(16.dp))
                                        Text(
                                            text = "دیدگاه‌های شاخص",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = inkSecondary,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        sum.viewpoints.forEach { vp ->
                                            EditorialBulletRow(text = vp)
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    InlineCopyAction(
                                        copied = copiedId == "comments_summary",
                                        onCopy = {
                                            haptics.confirm()
                                            val txt = buildString {
                                                append(sum.summary)
                                                if (sum.viewpoints.isNotEmpty()) {
                                                    append("\n")
                                                    sum.viewpoints.forEach { append("\n• $it") }
                                                }
                                            }
                                            clipboard.setText(AnnotatedString(txt))
                                            copiedId = "comments_summary"
                                        },
                                    )
                                }
                            }

                            state.result != null -> {
                                val res = state.result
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
                                            text = res.headline.ifBlank { "تحلیل پست" },
                                            fontFamily = VistaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            lineHeight = 24.sp,
                                            color = inkPrimary,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (state.mode == "fact_check" && res.verdict.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            VerdictPill(res.verdict)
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

                                    if (res.keyPoints.isNotEmpty()) {
                                        Spacer(Modifier.height(16.dp))
                                        Text(
                                            text = "نکات کلیدی",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = inkSecondary,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        res.keyPoints.forEach { pt ->
                                            EditorialBulletRow(text = pt)
                                        }
                                    }

                                    if (res.contextNote.isNotBlank()) {
                                        Spacer(Modifier.height(12.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = tonalSurface,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = res.contextNote,
                                                fontFamily = VistaFontFamily,
                                                fontSize = 13.sp,
                                                lineHeight = 21.sp,
                                                color = inkPrimary.copy(alpha = 0.85f),
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    InlineCopyAction(
                                        copied = copiedId == "main_${res.mode}",
                                        onCopy = {
                                            haptics.confirm()
                                            val copyText = buildString {
                                                append(res.headline)
                                                if (res.summary.isNotBlank()) {
                                                    append("\n")
                                                    append(res.summary)
                                                }
                                            }
                                            clipboard.setText(AnnotatedString(copyText))
                                            copiedId = "main_${res.mode}"
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Natural multi-turn chat stream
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    VistaAiSparkleIcon(
                                        tint = if (msg.isError) MaterialTheme.colorScheme.error else inkSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    if (msg.usedWeb && !msg.isError) {
                                        Icon(
                                            imageVector = Icons.Default.Public,
                                            contentDescription = null,
                                            tint = inkSecondary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = "بررسی‌شده با وب",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 11.sp,
                                            color = inkSecondary,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = msg.text,
                                    fontFamily = VistaFontFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 25.sp,
                                    color = if (msg.isError) MaterialTheme.colorScheme.error else inkPrimary.copy(alpha = 0.92f),
                                )
                                if (!msg.isError) {
                                    Spacer(Modifier.height(6.dp))
                                    InlineCopyAction(
                                        copied = copiedId == msg.id,
                                        onCopy = {
                                            haptics.confirm()
                                            clipboard.setText(AnnotatedString(msg.text))
                                            copiedId = msg.id
                                        },
                                    )
                                }
                            }
                        }
                    }

                    if (state.isSendingMessage) {
                        item(key = "sending-indicator") {
                            PostAiShimmerBlock(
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
                                    text = "سوالی درباره این پست…",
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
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
                                    tint = if (canSend) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        inkSecondary.copy(alpha = if (isDark) 0.7f else 0.8f)
                                    },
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
private fun PostAiUnderlineTab(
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
private fun EditorialBulletRow(text: String) {
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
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
            text = text,
            fontFamily = VistaFontFamily,
            fontSize = 14.sp,
            lineHeight = 23.sp,
            color = inkPrimary.copy(alpha = 0.90f),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun InlineCopyAction(
    copied: Boolean,
    onCopy: () -> Unit,
) {
    val successColor = MaterialTheme.vistaColors.success
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onCopy)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
            contentDescription = if (copied) "کپی شد" else "کپی",
            tint = if (copied) successColor else inkSecondary,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = if (copied) "کپی شد" else "کپی",
            fontFamily = VistaFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = if (copied) successColor else inkSecondary,
        )
    }
}

@Composable
private fun PostAiShimmerBlock(
    statusLabel: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val ink = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val transition = rememberInfiniteTransition(label = "postAiShimmer")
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
            VistaAiSparkleIcon(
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
                    .fillMaxWidth(0.52f)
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
                .fillMaxWidth(0.86f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush),
        )
        if (!compact) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.64f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush),
            )
        }
    }
}

@Composable
private fun VerdictPill(verdict: String) {
    val vistaColors = MaterialTheme.vistaColors
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val (label, tint) = when (verdict.lowercase()) {
        "verified" -> "تاییدشده" to vistaColors.success
        "misleading" -> "نیازمند دقت" to vistaColors.warning
        "context_needed", "needs_context" -> "نیازمند زمینه" to vistaColors.warning
        "opinion" -> "دیدگاه شخصی" to MaterialTheme.colorScheme.onSurfaceVariant
        "unverified" -> "نیازمند منبع" to vistaColors.coral
        else -> return
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tonalSurface,
    ) {
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
internal fun CommentsSummaryBanner(
    state: CommentsSummaryUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant

    AnimatedVisibility(
        visible = state.isVisible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tonalSurface)
                .border(0.5.dp, hairline, RoundedCornerShape(14.dp))
                .padding(14.dp),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VistaAiSparkleIcon(tint = inkPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "جمع‌بندی نظرات",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = inkPrimary,
                        )
                        state.result?.overallMood?.takeIf { it.isNotBlank() }?.let { mood ->
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "· $mood",
                                fontFamily = VistaFontFamily,
                                fontSize = 11.5.sp,
                                color = inkSecondary,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "بستن خلاصه",
                        tint = inkSecondary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onDismiss),
                    )
                }

                when {
                    state.isLoading -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "در حال جمع‌بندی دیدگاه‌ها…",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.5.sp,
                            color = inkSecondary,
                        )
                    }
                    state.error != null -> {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                state.error,
                                fontFamily = VistaFontFamily,
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = "تلاش مجدد",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkPrimary,
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .clickable(onClick = onRetry),
                            )
                        }
                    }
                    state.result != null -> {
                        if (state.result.summary.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = state.result.summary,
                                fontFamily = VistaFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 21.sp,
                                color = inkPrimary.copy(alpha = 0.92f),
                            )
                        }
                        if (state.result.viewpoints.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            state.result.viewpoints.forEach { vp ->
                                EditorialBulletRow(text = vp)
                            }
                        }
                    }
                }
            }
        }
    }
}
