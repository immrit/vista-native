package ir.coffevista.vista_native.features.profile.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.luminance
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
import ir.coffevista.vista_native.core.designsystem.glass.rememberVistaGlassBlurSupported
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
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
    val blurSupported = rememberVistaGlassBlurSupported()
    val haptics = rememberVistaHaptics()
    val clipboard = LocalClipboardManager.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val vistaColors = MaterialTheme.vistaColors

    val viuAccent = vistaColors.viuBlue
    val viuDeep = VistaBrandColors.ViuBlueDeep
    val coralAccent = vistaColors.coral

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

    val sheetSurface = if (isDark) {
        Color(0xFF0E1015).copy(alpha = if (blurSupported) 0.96f else 1f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = if (blurSupported) 0.97f else 1f)
    }
    val cardSurface = if (isDark) Color(0xFF161922) else Color(0xFFF3F5F8)
    val subtleBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.85f else 0.9f)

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
                    .fillMaxHeight(0.88f)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            viuDeep,
                                            if (state.mode == "roast") coralAccent else viuAccent,
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            ProfileAiSparkleIcon(tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (!username.isNullOrBlank()) "تحلیل پروفایل \u2066@$username\u2069" else "تحلیل هوشمند پروفایل",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Vista-1 Social · شناخت و گفتگو بر پایه محتوای عمومی",
                                fontFamily = VistaFontFamily,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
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
                            Icon(Icons.Default.Close, contentDescription = "بستن", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Mode Switcher Pills
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardSurface,
                    border = BorderStroke(0.8.dp, subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        ProfileModeSegmentTab(
                            label = "پرسونا",
                            selected = state.mode == "insight",
                            accent = viuAccent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tap()
                                onSelectMode("insight")
                            },
                        )
                        ProfileModeSegmentTab(
                            label = "شوخی / Roast",
                            selected = state.mode == "roast",
                            accent = coralAccent,
                            isDark = isDark,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.tap()
                                onSelectMode("roast")
                            },
                        )
                        if (!isOwnProfile) {
                            ProfileModeSegmentTab(
                                label = "تفاهم",
                                selected = state.mode == "compatibility",
                                accent = viuDeep,
                                isDark = isDark,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.tap()
                                    onSelectMode("compatibility")
                                },
                            )
                        }
                    }
                }

                val activeModeAccent = when (state.mode) {
                    "roast" -> coralAccent
                    "compatibility" -> viuDeep
                    else -> viuAccent
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "profile-card-${state.mode}") {
                        when {
                            state.isLoading -> {
                                ProfileAiShimmerCard(
                                    cardSurface = cardSurface,
                                    subtleBorder = subtleBorder,
                                    accent = activeModeAccent,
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
                                            state.error,
                                            fontFamily = VistaFontFamily,
                                            color = MaterialTheme.colorScheme.error,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp,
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

                            state.result != null -> {
                                val res = state.result
                                val iceCopied = copiedId == "icebreaker"
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, activeModeAccent.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = res.title.ifBlank { "تحلیل پروفایل" },
                                                    fontFamily = VistaFontFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 16.sp,
                                                    lineHeight = 22.sp,
                                                )
                                            }
                                            res.compatibilityScore?.let { score ->
                                                Spacer(Modifier.width(12.dp))
                                                CompatibilityGaugeBadge(score = score, accent = viuAccent, deepAccent = viuDeep)
                                            }
                                        }

                                        if (res.summary.isNotBlank()) {
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = res.summary,
                                                fontFamily = VistaFontFamily,
                                                fontSize = 13.5.sp,
                                                lineHeight = 23.sp,
                                            )
                                        }

                                        if (res.highlights.isNotEmpty()) {
                                            Spacer(Modifier.height(12.dp))
                                            HorizontalDivider(color = subtleBorder, thickness = 0.8.dp)
                                            Spacer(Modifier.height(10.dp))
                                            res.highlights.forEach { hl ->
                                                Row(
                                                    modifier = Modifier.padding(vertical = 3.5.dp),
                                                    verticalAlignment = Alignment.Top,
                                                ) {
                                                    Text("✦", color = activeModeAccent, fontSize = 13.sp)
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = hl,
                                                        fontFamily = VistaFontFamily,
                                                        fontSize = 12.5.sp,
                                                        lineHeight = 20.sp,
                                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                                    )
                                                }
                                            }
                                        }

                                        if (res.icebreaker.isNotBlank()) {
                                            Spacer(Modifier.height(12.dp))
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = vistaColors.viuBlueContainer.copy(alpha = if (isDark) 0.55f else 0.78f),
                                                border = BorderStroke(1.dp, viuAccent.copy(alpha = 0.25f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        haptics.confirm()
                                                        clipboard.setText(AnnotatedString(res.icebreaker))
                                                        copiedId = "icebreaker"
                                                    },
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(
                                                            text = "پیشنهاد شروع گفتگو",
                                                            fontFamily = VistaFontFamily,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = viuAccent,
                                                        )
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                imageVector = if (iceCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                                                contentDescription = null,
                                                                tint = if (iceCopied) vistaColors.success else viuAccent,
                                                                modifier = Modifier.size(12.dp),
                                                            )
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(
                                                                text = if (iceCopied) "کپی شد" else "کپی",
                                                                fontFamily = VistaFontFamily,
                                                                fontSize = 10.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (iceCopied) vistaColors.success else viuAccent,
                                                            )
                                                        }
                                                    }
                                                    Spacer(Modifier.height(5.dp))
                                                    Text(
                                                        text = res.icebreaker,
                                                        fontFamily = VistaFontFamily,
                                                        fontSize = 12.5.sp,
                                                        lineHeight = 20.sp,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Conversational follow-up messages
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
                                            ProfileAiSparkleIcon(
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
                        item(key = "profile-sending") {
                            ProfileAiShimmerCard(
                                cardSurface = cardSurface,
                                subtleBorder = subtleBorder,
                                accent = viuAccent,
                                statusLabel = "در حال نوشتن پاسخ…",
                            )
                        }
                    }
                }

                // Sticky bottom chips + ask input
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
                    val placeholder = if (!username.isNullOrBlank()) {
                        "درباره \u2066@$username\u2069 بپرس..."
                    } else {
                        "هر سوالی درباره این پروفایل داری بپرس..."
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
                                    text = placeholder,
                                    fontFamily = VistaFontFamily,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            text = "فقط بر اساس بیو و پست‌های عمومی — چت‌ها و ارتباطات خصوصی هرگز بررسی نمی‌شوند.",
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
private fun CompatibilityGaugeBadge(
    score: Int,
    accent: Color,
    deepAccent: Color,
) {
    val clamped = score.coerceIn(0, 100)
    val animatedSweep by animateFloatAsState(
        targetValue = clamped / 100f * 360f,
        animationSpec = tween(durationMillis = 850),
        label = "compatSweep",
    )
    Box(
        modifier = Modifier.size(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(56.dp)) {
            val strokeWidth = 5.dp.toPx()
            drawArc(
                color = accent.copy(alpha = 0.18f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(deepAccent, accent, deepAccent)),
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped٪",
                fontFamily = VistaFontFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
            )
            Text(
                text = "تفاهم",
                fontFamily = VistaFontFamily,
                fontSize = 8.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProfileModeSegmentTab(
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
                .padding(vertical = 8.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontFamily = VistaFontFamily,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProfileAiShimmerCard(
    cardSurface: Color,
    subtleBorder: Color,
    accent: Color,
    statusLabel: String = "در حال بررسی بیو و پست‌های عمومی…",
) {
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
                ProfileAiSparkleIcon(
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
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(shimmerBrush),
            )
            Spacer(Modifier.height(9.dp))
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
                    .fillMaxWidth(0.82f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush),
            )
        }
    }
}
