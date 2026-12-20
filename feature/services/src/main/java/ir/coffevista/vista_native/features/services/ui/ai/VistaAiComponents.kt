package ir.coffevista.vista_native.features.services.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.features.services.data.ai.VISTA_AI_HOST
import ir.coffevista.vista_native.features.services.data.ai.VistaAiConversationSummary
import ir.coffevista.vista_native.features.services.data.ai.VistaAiModelOption
import ir.coffevista.vista_native.features.services.data.ai.VistaAiPlanStatus
import ir.coffevista.vista_native.features.services.data.ai.VistaAiUsage
import kotlinx.coroutines.delay

/**
 * Lightweight native Markdown renderer supporting headings, **bold**, `inline code`,
 * fenced ```code blocks``` with 1-tap copy, and bullet lists — zero WebView overhead.
 */
@Composable
internal fun VistaAiMarkdownText(
    markdown: String,
    modifier: Modifier = Modifier,
) {
    val segments = remember(markdown) { splitMarkdownSegments(markdown) }
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val clipboard = LocalClipboardManager.current
    val haptics = rememberVistaHaptics()
    var copiedBlockIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(copiedBlockIndex) {
        if (copiedBlockIndex != null) {
            delay(1600)
            copiedBlockIndex = null
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        segments.forEachIndexed { segIdx, segment ->
            when (segment) {
                is MarkdownSegment.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tonalSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = segment.language.ifBlank { "code" },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = inkSecondary,
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            haptics.confirm()
                                            clipboard.setText(AnnotatedString(segment.code))
                                            copiedBlockIndex = segIdx
                                        }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (copiedBlockIndex == segIdx) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                        contentDescription = "کپی کد",
                                        tint = inkSecondary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (copiedBlockIndex == segIdx) "کپی شد" else "کپی",
                                        fontFamily = VistaFontFamily,
                                        fontSize = 11.sp,
                                        color = inkSecondary,
                                    )
                                }
                            }
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = segment.code,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                    color = inkPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp),
                                )
                            }
                        }
                    }
                }

                is MarkdownSegment.Prose -> {
                    val lines = remember(segment.text) { segment.text.lines() }
                    lines.forEach { rawLine ->
                        val trimmed = rawLine.trim()
                        if (trimmed.isEmpty()) {
                            Spacer(Modifier.height(2.dp))
                        } else if (trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ")) {
                            val title = trimmed.trimStart('#').trim()
                            Text(
                                text = parseInlineMarkdown(title, tonalSurface),
                                fontFamily = VistaFontFamily,
                                fontSize = if (trimmed.startsWith("# ")) 16.5.sp else 15.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 24.sp,
                                color = inkPrimary,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        } else if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ")) {
                            val content = trimmed.drop(2).trim()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 10.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(inkSecondary.copy(alpha = 0.55f)),
                                )
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    text = parseInlineMarkdown(content, tonalSurface),
                                    fontFamily = VistaFontFamily,
                                    fontSize = 14.5.sp,
                                    lineHeight = 24.sp,
                                    color = inkPrimary.copy(alpha = 0.92f),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Text(
                                text = parseInlineMarkdown(rawLine, tonalSurface),
                                fontFamily = VistaFontFamily,
                                fontSize = 14.5.sp,
                                lineHeight = 25.sp,
                                color = inkPrimary.copy(alpha = 0.92f),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MarkdownSegment {
    data class Prose(val text: String) : MarkdownSegment
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment
}

private fun splitMarkdownSegments(raw: String): List<MarkdownSegment> {
    if (!raw.contains("```")) return listOf(MarkdownSegment.Prose(raw))
    val result = mutableListOf<MarkdownSegment>()
    val regex = Regex("```([^\\n`]*)\\n?([\\s\\S]*?)```")
    var cursor = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > cursor) {
            val before = raw.substring(cursor, match.range.first).trim('\n')
            if (before.isNotEmpty()) result.add(MarkdownSegment.Prose(before))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd('\n')
        result.add(MarkdownSegment.CodeBlock(language = lang, code = code))
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val after = raw.substring(cursor).trim('\n')
        if (after.isNotEmpty()) result.add(MarkdownSegment.Prose(after))
    }
    return result.ifEmpty { listOf(MarkdownSegment.Prose(raw)) }
}

private fun parseInlineMarkdown(text: String, codeBg: androidx.compose.ui.graphics.Color): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end > i + 2) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(text.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        append("**")
                        i += 2
                    }
                }

                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) {
                        pushStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = codeBg,
                                fontSize = 13.sp,
                            ),
                        )
                        append(" ${text.substring(i + 1, end)} ")
                        pop()
                        i = end + 1
                    } else {
                        append('`')
                        i += 1
                    }
                }

                else -> {
                    append(text[i])
                    i += 1
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VistaAiModelPickerSheet(
    models: List<VistaAiModelOption>,
    selectedModelId: String,
    onSelectModel: (VistaAiModelOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val haptics = rememberVistaHaptics()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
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
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "انتخاب مدل",
                        fontFamily = VistaFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = inkSecondary)
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = hairline)
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 6.dp),
                ) {
                    items(models, key = { it.id }) { model ->
                        val isSelected = model.id == selectedModelId && !model.locked
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptics.tap()
                                    onSelectModel(model)
                                    onDismiss()
                                }
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = model.label.ifBlank { model.id },
                                    fontFamily = VistaFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (model.locked) inkSecondary else inkPrimary,
                                )
                                val subtitle = if (model.locked) {
                                    "نیاز به اشتراک ${model.minRoleLabel.ifBlank { "بالاتر" }} (خرید در سایت)"
                                } else {
                                    model.description
                                }
                                if (subtitle.isNotBlank()) {
                                    Text(
                                        text = subtitle,
                                        fontFamily = VistaFontFamily,
                                        fontSize = 12.sp,
                                        color = inkSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            when {
                                model.locked -> Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "نیاز به اشتراک",
                                    tint = inkSecondary,
                                    modifier = Modifier.size(18.dp),
                                )

                                isSelected -> Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "انتخاب شده",
                                    tint = inkPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VistaAiHistorySheet(
    conversations: List<VistaAiConversationSummary>,
    activeConversationId: String?,
    planStatus: VistaAiPlanStatus?,
    usage: VistaAiUsage?,
    onNewChat: () -> Unit,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onOpenPlanSheet: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val haptics = rememberVistaHaptics()

    val roleLabel = planStatus?.roleDisplayName?.ifBlank { "رایگان" } ?: "رایگان"
    val usedPct = (usage?.fiveHUsedPct ?: planStatus?.fiveHourUsedPct ?: 0).coerceIn(0, 100)
    val isExceeded = usage?.exceeded == true

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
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
                    .fillMaxHeight(0.78f)
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "تاریخچه گفتگوها",
                        fontFamily = VistaFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = inkSecondary)
                    }
                }

                Surface(
                    onClick = {
                        haptics.tap()
                        onNewChat()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = tonalSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = inkPrimary, modifier = Modifier.size(19.dp))
                        Text(
                            text = "گفتگوی جدید",
                            fontFamily = VistaFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkPrimary,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))
                HorizontalDivider(thickness = 0.5.dp, color = hairline)

                if (conversations.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "هنوز گفتگویی ذخیره نشده است",
                            fontFamily = VistaFontFamily,
                            fontSize = 13.5.sp,
                            color = inkSecondary,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 6.dp),
                    ) {
                        items(conversations, key = { it.id }) { conv ->
                            val isActive = conv.id == activeConversationId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isActive) tonalSurface.copy(alpha = 0.65f) else androidx.compose.ui.graphics.Color.Transparent)
                                    .clickable {
                                        haptics.tap()
                                        onSelectConversation(conv.id)
                                        onDismiss()
                                    }
                                    .padding(start = 18.dp, end = 8.dp, top = 11.dp, bottom = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conv.title.ifBlank { "گفتگوی جدید" },
                                        fontFamily = VistaFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                        color = inkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (conv.lastMessagePreview.isNotBlank()) {
                                        Text(
                                            text = conv.lastMessagePreview,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.sp,
                                            color = inkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.tap()
                                        onDeleteConversation(conv.id)
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "حذف گفتگو",
                                        tint = inkSecondary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean monochrome Plan / Quota footer bar
                HorizontalDivider(thickness = 0.5.dp, color = hairline)
                Surface(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                        onOpenPlanSheet()
                    },
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "پلن فعلی: $roleLabel",
                                fontFamily = VistaFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = inkPrimary,
                            )
                            Text(
                                text = if (isExceeded) "سهمیه تکمیل • ارتقا در سایت" else "مدیریت در سایت",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isExceeded) MaterialTheme.colorScheme.error else inkSecondary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { usedPct / 100f },
                            color = if (isExceeded) MaterialTheme.colorScheme.error else inkPrimary,
                            trackColor = tonalSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean monochrome bottom sheet explaining quota/subscription limits and directing
 * users to purchase/upgrade on https://ai.cafevista.ir (zero CafeBazaar IAP).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VistaAiLimitBottomSheet(
    notice: VistaAiLimitNotice,
    planStatus: VistaAiPlanStatus?,
    usage: VistaAiUsage?,
    onOpenWebsite: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val inkPrimary = MaterialTheme.colorScheme.onSurface
    val inkSecondary = MaterialTheme.colorScheme.onSurfaceVariant
    val tonalSurface = MaterialTheme.colorScheme.surfaceVariant
    val clipboard = LocalClipboardManager.current
    val haptics = rememberVistaHaptics()
    var copiedUrl by remember { mutableStateOf(false) }

    LaunchedEffect(copiedUrl) {
        if (copiedUrl) {
            delay(1800)
            copiedUrl = false
        }
    }

    val usedPct = (usage?.fiveHUsedPct ?: planStatus?.fiveHourUsedPct ?: 0).coerceIn(0, 100)
    val roleLabel = planStatus?.roleDisplayName?.ifBlank { "رایگان" } ?: "رایگان"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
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
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = notice.title,
                        fontFamily = VistaFontFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = inkPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن", tint = inkSecondary)
                    }
                }

                Text(
                    text = notice.message,
                    fontFamily = VistaFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 23.sp,
                    color = inkPrimary.copy(alpha = 0.90f),
                )

                // Compact monochrome quota status
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tonalSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "پلن فعلی: $roleLabel",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkPrimary,
                            )
                            Text(
                                text = "مصرف ${usedPct.toString().toPersianDigits()}٪",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (notice.reasonType == VistaAiLimitReason.QuotaExceeded) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    inkSecondary
                                },
                            )
                        }
                        LinearProgressIndicator(
                            progress = { usedPct / 100f },
                            color = if (notice.reasonType == VistaAiLimitReason.QuotaExceeded) {
                                MaterialTheme.colorScheme.error
                            } else {
                                inkPrimary
                            },
                            trackColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape),
                        )
                    }
                }

                // Clear website purchase note (zero CafeBazaar IAP)
                Text(
                    text = "برای افزایش سقف استفاده و تهیه اشتراک یا اعتبار بدون کارمزد فروشگاه، خرید را از سایت رسمی ویستا AI انجام دهید.",
                    fontFamily = VistaFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 20.sp,
                    color = inkSecondary,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tonalSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.confirm()
                            clipboard.setText(AnnotatedString(notice.websiteUrl))
                            copiedUrl = true
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = VISTA_AI_HOST,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = inkPrimary,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (copiedUrl) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                tint = inkSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (copiedUrl) "کپی شد" else "کپی آدرس",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                color = inkSecondary,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        haptics.confirm()
                        onOpenWebsite(notice.websiteUrl)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ورود به سایت $VISTA_AI_HOST",
                        fontFamily = VistaFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "بستن",
                        fontFamily = VistaFontFamily,
                        fontSize = 13.sp,
                        color = inkSecondary,
                    )
                }
            }
        }
    }
}
