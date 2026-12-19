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
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Lock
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
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassBlurSupported
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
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
    val blurSupported = rememberVistaGlassBlurSupported()
    val haptics = rememberVistaHaptics()
    val clipboard = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val vistaColors = MaterialTheme.vistaColors

    val viuAccent = vistaColors.viuBlue
    val viuDeep = VistaBrandColors.ViuBlueDeep
    val sheetSurface = if (isDark) {
        Color(0xFF0E1015).copy(alpha = if (blurSupported) 0.96f else 1f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = if (blurSupported) 0.97f else 1f)
    }
    val cardSurface = if (isDark) Color(0xFF161922) else Color(0xFFF3F5F8)
    val subtleBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.85f else 0.9f)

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
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
            )
        },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.90f)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                // Top Bar (Grok-style clean header)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(viuDeep, viuAccent),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            VistaAiSparkleIcon(tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "ویستا AI",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.5.sp,
                                    ),
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = vistaColors.viuBlueContainer,
                                ) {
                                    Text(
                                        text = "Vista-1",
                                        fontFamily = VistaFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = viuAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = "دستیار هوشمند پست و گفتگو",
                                fontFamily = VistaFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (state.messages.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onResetChat()
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(cardSurface),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "گفتگوی جدید",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cardSurface),
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "بستن",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Pinned compact post context snippet
                val snippetText = post.content?.trim().orEmpty()
                val previewImg = post.imageUrl?.takeIf { it.isNotBlank() }
                    ?: post.imageUrls.firstOrNull()?.takeIf { it.isNotBlank() }
                if (snippetText.isNotBlank() || !post.authorUsername.isNullOrBlank() || previewImg != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardSurface,
                        border = BorderStroke(0.8.dp, subtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.verticalGradient(listOf(viuAccent, viuDeep)),
                                    ),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                post.authorUsername?.takeIf { it.isNotBlank() }?.let { uname ->
                                    Text(
                                        text = "\u2066@$uname\u2069",
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = viuAccent,
                                    )
                                }
                                if (snippetText.isNotBlank()) {
                                    Text(
                                        text = snippetText,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 18.sp,
                                    )
                                } else if (previewImg != null) {
                                    Text(
                                        text = "پست تصویری",
                                        fontFamily = VistaFontFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (previewImg != null) {
                                Spacer(Modifier.width(8.dp))
                                AsyncImage(
                                    model = previewImg,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                        }
                    }
                }

                // 3-way Grok Mode Pills
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardSurface,
                    border = BorderStroke(0.8.dp, subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        PostAiSegmentTab(
                            label = "توضیح پست",
                            selected = state.mode == "explain",
                            accent = viuAccent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tap()
                                onSelectMode("explain")
                            },
                        )
                        PostAiSegmentTab(
                            label = "راستی‌آزمایی",
                            selected = state.mode == "fact_check",
                            accent = viuAccent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tap()
                                onSelectMode("fact_check")
                            },
                        )
                        PostAiSegmentTab(
                            label = "جمع‌بندی نظرات",
                            selected = state.mode == "comments_summary",
                            accent = viuAccent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tap()
                                onSelectMode("comments_summary")
                            },
                        )
                    }
                }

                // Scrollable Body: Mode Result Card + Multi-Turn Chat Thread
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "mode-card-${state.mode}") {
                        when {
                            state.isLoading -> {
                                PostAiShimmerCard(
                                    cardSurface = cardSurface,
                                    subtleBorder = subtleBorder,
                                    accent = viuAccent,
                                    statusLabel = when (state.mode) {
                                        "fact_check" -> "در حال راستی‌آزمایی ادعا و بررسی شواهد…"
                                        "comments_summary" -> "در حال تحلیل و جمع‌بندی دیدگاه‌های عمومی…"
                                        else -> "در حال رمزگشایی و تحلیل متن پست…"
                                    },
                                )
                            }

                            state.error != null -> {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.25f else 0.55f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = state.error,
                                            fontFamily = VistaFontFamily,
                                            color = MaterialTheme.colorScheme.error,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            onClick = {
                                                haptics.tap()
                                                onRetry()
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = viuDeep,
                                                contentColor = Color.White,
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                        ) {
                                            Text(
                                                "تلاش مجدد",
                                                fontFamily = VistaFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }

                            state.mode == "comments_summary" && state.commentsSummary != null -> {
                                val sum = state.commentsSummary
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, viuAccent.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = "جمع‌بندی ${sum.commentCount} دیدگاه عمومی",
                                                fontFamily = VistaFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.sp,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (sum.overallMood.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = vistaColors.viuBlueContainer,
                                                ) {
                                                    Text(
                                                        text = sum.overallMood,
                                                        fontFamily = VistaFontFamily,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = viuAccent,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }

                                        if (sum.summary.isNotBlank()) {
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = sum.summary,
                                                fontFamily = VistaFontFamily,
                                                fontSize = 13.5.sp,
                                                lineHeight = 23.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }

                                        if (sum.viewpoints.isNotEmpty()) {
                                            Spacer(Modifier.height(12.dp))
                                            HorizontalDivider(color = subtleBorder, thickness = 0.8.dp)
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "دیدگاه‌های شاخص",
                                                fontFamily = VistaFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            sum.viewpoints.forEachIndexed { idx, vp ->
                                                NumberedPointRow(
                                                    index = idx + 1,
                                                    text = vp,
                                                    accent = viuAccent,
                                                    accentBg = vistaColors.viuBlueContainer,
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(12.dp))
                                        CardFooterCopyRow(
                                            providerLabel = sum.providerUsed?.takeIf { it.isNotBlank() } ?: "Vista-1 Social",
                                            copied = copiedId == "comments_summary",
                                            subtleBorder = subtleBorder,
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
                            }

                            state.result != null -> {
                                val res = state.result
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, viuAccent.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = res.headline.ifBlank { "تحلیل هوشمند پست" },
                                                fontFamily = VistaFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 15.5.sp,
                                                lineHeight = 22.sp,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            VerdictBadge(res.verdict, viuAccent)
                                        }

                                        if (res.summary.isNotBlank()) {
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = res.summary,
                                                fontFamily = VistaFontFamily,
                                                fontSize = 13.5.sp,
                                                lineHeight = 23.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }

                                        if (res.keyPoints.isNotEmpty()) {
                                            Spacer(Modifier.height(12.dp))
                                            HorizontalDivider(color = subtleBorder, thickness = 0.8.dp)
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "نکات کلیدی",
                                                fontFamily = VistaFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            res.keyPoints.forEachIndexed { idx, pt ->
                                                NumberedPointRow(
                                                    index = idx + 1,
                                                    text = pt,
                                                    accent = viuAccent,
                                                    accentBg = vistaColors.viuBlueContainer,
                                                )
                                            }
                                        }

                                        if (res.contextNote.isNotBlank()) {
                                            Spacer(Modifier.height(12.dp))
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = vistaColors.viuBlueContainer.copy(alpha = if (isDark) 0.55f else 0.75f),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Text(
                                                    text = res.contextNote,
                                                    fontFamily = VistaFontFamily,
                                                    fontSize = 12.sp,
                                                    lineHeight = 19.sp,
                                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(12.dp))
                                        CardFooterCopyRow(
                                            providerLabel = res.providerUsed?.takeIf { it.isNotBlank() } ?: "Vista-1 Social",
                                            copied = copiedId == "main_${res.mode}",
                                            subtleBorder = subtleBorder,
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
                    }

                    // Follow-up Conversation Messages
                    items(state.messages, key = { it.id }) { msg ->
                        if (msg.isUser) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(
                                        topStart = 18.dp,
                                        topEnd = 4.dp,
                                        bottomStart = 18.dp,
                                        bottomEnd = 18.dp,
                                    ),
                                    color = if (isDark) VistaBrandColors.ViuBlueSurfaceDark else VistaBrandColors.ViuBlueSurfaceLight,
                                    border = BorderStroke(0.8.dp, viuAccent.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth(0.84f),
                                ) {
                                    Text(
                                        text = msg.text,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (msg.isError) {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isDark) 0.25f else 0.55f)
                                } else {
                                    cardSurface
                                },
                                border = BorderStroke(
                                    0.8.dp,
                                    if (msg.isError) MaterialTheme.colorScheme.error.copy(alpha = 0.35f) else subtleBorder,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            VistaAiSparkleIcon(
                                                tint = if (msg.isError) MaterialTheme.colorScheme.error else viuAccent,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "ویستا AI",
                                                fontFamily = VistaFontFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (msg.isError) MaterialTheme.colorScheme.error else viuAccent,
                                            )
                                            if (msg.usedWeb) {
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = vistaColors.viuBlueContainer,
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Public,
                                                            contentDescription = null,
                                                            tint = viuAccent,
                                                            modifier = Modifier.size(11.dp),
                                                        )
                                                        Spacer(Modifier.width(3.dp))
                                                        Text(
                                                            text = "بررسی‌شده با وب",
                                                            fontFamily = VistaFontFamily,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = viuAccent,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        if (!msg.isError) {
                                            val isCopied = copiedId == msg.id
                                            Icon(
                                                imageVector = if (isCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                contentDescription = "کپی پاسخ",
                                                tint = if (isCopied) vistaColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier
                                                    .size(15.dp)
                                                    .clickable {
                                                        haptics.confirm()
                                                        clipboard.setText(AnnotatedString(msg.text))
                                                        copiedId = msg.id
                                                    },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = msg.text,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 23.sp,
                                        color = if (msg.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    if (state.isSendingMessage) {
                        item(key = "sending-indicator") {
                            PostAiShimmerCard(
                                cardSurface = cardSurface,
                                subtleBorder = subtleBorder,
                                accent = viuAccent,
                                statusLabel = "در حال نوشتن پاسخ…",
                                compact = true,
                            )
                        }
                    }
                }

                // Sticky Bottom: Suggested Chips + Ask Capsule + Privacy Note
                HorizontalDivider(color = subtleBorder, thickness = 0.6.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sheetSurface)
                        .padding(top = 8.dp, bottom = 10.dp),
                ) {
                    if (state.suggestedQuestions.isNotEmpty() && !state.isSendingMessage) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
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
                                    color = cardSurface,
                                    border = BorderStroke(0.8.dp, viuAccent.copy(alpha = 0.35f)),
                                ) {
                                    Text(
                                        text = suggestion,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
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
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(cardSurface)
                            .border(1.dp, subtleBorder, RoundedCornerShape(24.dp))
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 6.dp),
                        ) {
                            if (draft.isEmpty()) {
                                Text(
                                    text = "هر سوالی درباره این پست داری بپرس...",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textDirection = TextDirection.Content,
                                ),
                                cursorBrush = SolidColor(viuAccent),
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
                            color = if (canSend) viuDeep else subtleBorder,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "ارسال سوال",
                                    tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(11.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "فقط براساس محتوای عمومی پست و نظرات عمومی — بدون انتشار در کامنت‌ها",
                            fontFamily = VistaFontFamily,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberedPointRow(
    index: Int,
    text: String,
    accent: Color,
    accentBg: Color,
) {
    Row(
        modifier = Modifier.padding(vertical = 3.5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 3.dp)
                .size(18.dp)
                .clip(CircleShape)
                .background(accentBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$index",
                fontFamily = VistaFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            fontFamily = VistaFontFamily,
            fontSize = 12.5.sp,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CardFooterCopyRow(
    providerLabel: String,
    copied: Boolean,
    subtleBorder: Color,
    onCopy: () -> Unit,
) {
    val successColor = MaterialTheme.vistaColors.success
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = providerLabel,
            fontFamily = VistaFontFamily,
            fontSize = 10.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(
            onClick = onCopy,
            shape = RoundedCornerShape(10.dp),
            color = if (copied) successColor.copy(alpha = 0.16f) else subtleBorder,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = null,
                    tint = if (copied) successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (copied) "کپی شد" else "کپی",
                    fontFamily = VistaFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (copied) successColor else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PostAiSegmentTab(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val activeBg = if (isDark) Color(0xFF232834) else Color.White
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) activeBg else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.45f)) else null,
        shadowElevation = if (selected && !isDark) 1.5.dp else 0.dp,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontFamily = VistaFontFamily,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PostAiShimmerCard(
    cardSurface: Color,
    subtleBorder: Color,
    accent: Color,
    statusLabel: String,
    compact: Boolean = false,
) {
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
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )
    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.08f),
            accent.copy(alpha = 0.24f),
            accent.copy(alpha = 0.08f),
        ),
        start = Offset(shift * 600f - 200f, 0f),
        end = Offset(shift * 600f + 200f, 120f),
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardSurface,
        border = BorderStroke(0.8.dp, subtleBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VistaAiSparkleIcon(
                    tint = accent,
                    modifier = Modifier
                        .size(17.dp)
                        .graphicsLayer(scaleX = pulse, scaleY = pulse),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = statusLabel,
                    fontFamily = VistaFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            if (!compact) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(shimmerBrush),
                )
                Spacer(Modifier.height(9.dp))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush),
            )
            Spacer(Modifier.height(7.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush),
            )
        }
    }
}

@Composable
private fun VerdictBadge(verdict: String, defaultAccent: Color) {
    val vistaColors = MaterialTheme.vistaColors
    val (label, tint) = when (verdict.lowercase()) {
        "verified" -> "تاییدشده" to vistaColors.success
        "misleading" -> "نیازمند دقت" to vistaColors.warning
        "context_needed", "needs_context" -> "نیازمند زمینه" to vistaColors.warning
        "opinion" -> "دیدگاه شخصی" to defaultAccent
        "unverified" -> "نیازمند منبع" to vistaColors.coral
        else -> "توضیح" to defaultAccent
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.35f)),
    ) {
        Text(
            text = label,
            fontFamily = VistaFontFamily,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
internal fun CommentsSummaryBanner(
    state: CommentsSummaryUiState,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val vistaColors = MaterialTheme.vistaColors
    val accent = vistaColors.viuBlue
    val cardSurface = if (isDark) Color(0xFF161922) else Color(0xFFF3F5F8)

    AnimatedVisibility(
        visible = state.isVisible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cardSurface,
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VistaAiSparkleIcon(tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "جمع‌بندی نظرات",
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                        )
                        state.result?.overallMood?.takeIf { it.isNotBlank() }?.let { mood ->
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = vistaColors.viuBlueContainer,
                            ) {
                                Text(
                                    text = mood,
                                    fontFamily = VistaFontFamily,
                                    fontSize = 10.5.sp,
                                    color = accent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "بستن خلاصه",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable(onClick = onDismiss),
                    )
                }

                when {
                    state.isLoading -> {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "در حال جمع‌بندی دیدگاه‌های عمومی…",
                            fontFamily = VistaFontFamily,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    state.error != null -> {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                state.error,
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Text(
                                text = "تلاش مجدد",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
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
                                fontSize = 12.5.sp,
                                lineHeight = 20.sp,
                            )
                        }
                        if (state.result.viewpoints.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            state.result.viewpoints.forEach { vp ->
                                Text(
                                    text = "• $vp",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 18.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 1.5.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
