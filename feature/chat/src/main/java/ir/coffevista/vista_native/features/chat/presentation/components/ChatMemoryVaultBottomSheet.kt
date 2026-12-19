package ir.coffevista.vista_native.features.chat.presentation.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SouthWest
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.icon.VistaIcons
import ir.coffevista.vista_native.core.designsystem.motion.vistaPressScale
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.chat.domain.model.ChatMemoryCategory
import ir.coffevista.vista_native.features.chat.domain.model.ChatMemoryExtractor
import ir.coffevista.vista_native.features.chat.domain.model.ChatMemoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

enum class ChatMemoryFilter(val label: String) {
    ALL("همه"),
    FINANCE("کارت و شبا"),
    ADDRESS_CODE("آدرس و کد"),
    APPOINTMENT("قرارها"),
    CONTACT_LINK("تماس و نقشه"),
}

private fun ChatMemoryCategory.matchesFilter(filter: ChatMemoryFilter): Boolean = when (filter) {
    ChatMemoryFilter.ALL -> true
    ChatMemoryFilter.FINANCE -> this == ChatMemoryCategory.BANK_CARD || this == ChatMemoryCategory.SHEBA
    ChatMemoryFilter.ADDRESS_CODE -> this == ChatMemoryCategory.POSTAL_AND_TRACKING
    ChatMemoryFilter.APPOINTMENT -> this == ChatMemoryCategory.APPOINTMENT
    ChatMemoryFilter.CONTACT_LINK -> this == ChatMemoryCategory.PHONE || this == ChatMemoryCategory.LOCATION_LINK
}

/**
 * شیت حرفه‌ای «حافظه کلیدی گفتگو» به سبک تلگرام:
 * - سطح مات و کالیبره‌شده (بدون نمایش متن پشت صفحه)
 * - نوار جستجوی آنی، کاروسل کارت‌های بانکی گرافیکی، و ردیف‌های گروه‌بندی‌شده با جداکننده‌های ظریف
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatMemoryVaultBottomSheet(
    visible: Boolean,
    partnerName: String,
    items: List<ChatMemoryItem>,
    onJumpToMessage: (messageStableKey: String) -> Unit,
    onDismissItem: (itemId: String) -> Unit,
    onDismiss: () -> Unit,
) {
    if (!visible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val haptics = rememberVistaHaptics()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    var selectedFilter by remember { mutableStateOf(ChatMemoryFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var copiedItemId by remember { mutableStateOf<String?>(null) }
    var copyToastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedItemId) {
        if (copiedItemId != null) {
            delay(1800)
            copiedItemId = null
            copyToastMessage = null
        }
    }

    val filteredItems = remember(items, selectedFilter, searchQuery) {
        val normQuery = ChatMemoryExtractor.normalizeDigits(searchQuery.trim().lowercase())
        items.filter { item ->
            item.category.matchesFilter(selectedFilter) && (
                normQuery.isEmpty() ||
                    ChatMemoryExtractor.normalizeDigits(item.primaryValue.lowercase()).contains(normQuery) ||
                    item.title.lowercase().contains(normQuery) ||
                    item.subtitle.orEmpty().lowercase().contains(normQuery) ||
                    item.rawSnippet.lowercase().contains(normQuery)
                )
        }
    }

    val bankCards = remember(filteredItems) {
        filteredItems.filter { it.category == ChatMemoryCategory.BANK_CARD }
    }
    val groupedRows = remember(filteredItems) {
        filteredItems.filterNot { it.category == ChatMemoryCategory.BANK_CARD }
    }

    // Opaque Telegram-calibrated surfaces (no text bleed-through)
    val sheetSurface = if (isDark) Color(0xFF14171E) else Color(0xFFF2F4F7)
    val groupSurface = if (isDark) Color(0xFF1D212A) else Color(0xFFFFFFFF)
    val inputSurface = if (isDark) Color(0xFF232833) else Color(0xFFE7EBEF)
    val hairlineDivider = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.07f)
    val successColor = MaterialTheme.vistaColors.success

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 4.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)),
            )
        },
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.vistaColors.viuBlueContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = VistaIcons.ChatMemoryVault,
                                contentDescription = null,
                                tint = MaterialTheme.vistaColors.viuBlue,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "حافظه کلیدی با ${partnerName.ifBlank { "مخاطب" }}",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = successColor,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = "استخراج محلی روی گوشی • بدون ارسال به سرور",
                                    fontFamily = VistaFontFamily,
                                    fontSize = 11.sp,
                                    color = successColor,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "بستن",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Telegram pill search bar (when there are items)
                    if (items.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(inputSurface)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "جستجوی کارت، شبا، نام بانک یا متن...",
                                        fontFamily = VistaFontFamily,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = VistaFontFamily,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.vistaColors.viuBlue),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "پاک کردن",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable { searchQuery = "" },
                                )
                            }
                        }
                    }

                    // Filter Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        ChatMemoryFilter.entries.forEach { filter ->
                            val count = remember(items, filter) {
                                items.count { it.category.matchesFilter(filter) }
                            }
                            if (filter == ChatMemoryFilter.ALL || count > 0) {
                                val selected = selectedFilter == filter
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) MaterialTheme.vistaColors.viuBlue else groupSurface,
                                    border = BorderStroke(
                                        0.7.dp,
                                        if (selected) Color.Transparent else hairlineDivider,
                                    ),
                                    modifier = Modifier
                                        .vistaPressScale(0.95f)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            haptics.tap()
                                            selectedFilter = filter
                                        },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = filter.label,
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.vistaColors.onViuBlue else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = count.toPersianDigits(),
                                            fontFamily = VistaFontFamily,
                                            fontSize = 11.sp,
                                            color = if (selected) MaterialTheme.vistaColors.onViuBlue.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 42.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = VistaIcons.ChatMemoryVault,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(42.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "موردی پیدا نشد",
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "شماره کارت، شبا، کد پستی، تماس، لینک نقشه و قرارهای گفتگو به صورت خودکار اینجا دسته‌بندی می‌شوند.",
                                fontFamily = VistaFontFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 480.dp),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // 1. Visual Bank Cards Carousel
                            if (bankCards.isNotEmpty()) {
                                item(key = "bank-cards-carousel") {
                                    Column {
                                        Text(
                                            text = "کارت‌های بانکی",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.vistaColors.viuBlue,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = 16.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            items(bankCards, key = { it.id }) { cardItem ->
                                                VisualBankCardTile(
                                                    item = cardItem,
                                                    isCopied = copiedItemId == cardItem.id,
                                                    onCopy = {
                                                        clipboard.setText(AnnotatedString(cardItem.primaryValue))
                                                        haptics.confirm()
                                                        copiedItemId = cardItem.id
                                                        copyToastMessage = "شماره کارت در حافظه کپی شد"
                                                    },
                                                    onJumpToMessage = {
                                                        haptics.tap()
                                                        onJumpToMessage(cardItem.messageStableKey)
                                                        onDismiss()
                                                    },
                                                    onDismissItem = {
                                                        haptics.tap()
                                                        onDismissItem(cardItem.id)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Telegram Grouped Section for all remaining items
                            if (groupedRows.isNotEmpty()) {
                                item(key = "grouped-memory-rows") {
                                    Column {
                                        Text(
                                            text = "اطلاعات استخراج‌شده",
                                            fontFamily = VistaFontFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.vistaColors.viuBlue,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = groupSurface,
                                            border = BorderStroke(0.6.dp, hairlineDivider),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                groupedRows.forEachIndexed { idx, item ->
                                                    if (idx > 0) {
                                                        HorizontalDivider(
                                                            modifier = Modifier.padding(start = 60.dp),
                                                            thickness = 0.5.dp,
                                                            color = hairlineDivider,
                                                        )
                                                    }
                                                    TelegramMemoryGroupRow(
                                                        item = item,
                                                        isCopied = copiedItemId == item.id,
                                                        onCopy = {
                                                            clipboard.setText(AnnotatedString(item.primaryValue))
                                                            haptics.confirm()
                                                            copiedItemId = item.id
                                                            copyToastMessage = "${item.title} کپی شد"
                                                        },
                                                        onOpenAction = {
                                                            haptics.tap()
                                                            when (item.category) {
                                                                ChatMemoryCategory.PHONE -> runCatching {
                                                                    context.startActivity(
                                                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:${item.primaryValue}")),
                                                                    )
                                                                }
                                                                ChatMemoryCategory.LOCATION_LINK -> runCatching {
                                                                    context.startActivity(
                                                                        Intent(Intent.ACTION_VIEW, Uri.parse(item.primaryValue)),
                                                                    )
                                                                }
                                                                else -> {
                                                                    clipboard.setText(AnnotatedString(item.primaryValue))
                                                                    copiedItemId = item.id
                                                                    copyToastMessage = "${item.title} کپی شد"
                                                                }
                                                            }
                                                        },
                                                        onJumpToMessage = {
                                                            haptics.tap()
                                                            onJumpToMessage(item.messageStableKey)
                                                            onDismiss()
                                                        },
                                                        onDismissItem = {
                                                            haptics.tap()
                                                            onDismissItem(item.id)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Telegram Copy Confirmation Toast
                androidx.compose.animation.AnimatedVisibility(
                    visible = copyToastMessage != null,
                    enter = slideInVertically { -it } + fadeIn(tween(160)),
                    exit = slideOutVertically { -it } + fadeOut(tween(140)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isDark) Color(0xFF0E1116) else Color(0xFF181A1F),
                        shadowElevation = 6.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = successColor,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = copyToastMessage.orEmpty(),
                                fontFamily = VistaFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualBankCardTile(
    item: ChatMemoryItem,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onJumpToMessage: () -> Unit,
    onDismissItem: () -> Unit,
) {
    val gradient = remember(item.subtitle) {
        val bank = item.subtitle.orEmpty()
        when {
            bank.contains("بلوبانک") -> listOf(Color(0xFF0D4E78), Color(0xFF1683BD))
            bank.contains("ملی") -> listOf(Color(0xFF1D2B44), Color(0xFF334766))
            bank.contains("ملت") -> listOf(Color(0xFF5A1622), Color(0xFF8C2538))
            bank.contains("سامان") -> listOf(Color(0xFF0E4769), Color(0xFF176B96))
            bank.contains("پاسارگاد") -> listOf(Color(0xFF23252A), Color(0xFF42454E))
            else -> listOf(Color(0xFF1C2735), Color(0xFF2E3D52))
        }
    }

    Box(
        modifier = Modifier
            .width(264.dp)
            .height(144.dp)
            .vistaPressScale(0.97f)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(gradient))
            .clickable(onClick = onCopy)
            .padding(14.dp),
    ) {
        // Subtle metallic highlight arcs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.height * 0.72f,
                center = Offset(size.width * 0.12f, size.height * 0.15f),
            )
            // Contactless wave arcs at top-left (LTR)
            val cx = 14.dp.toPx()
            val cy = 12.dp.toPx()
            for (r in 1..3) {
                drawArc(
                    color = Color.White.copy(alpha = 0.45f),
                    startAngle = -40f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(cx - r * 4.dp.toPx(), cy - r * 4.dp.toPx()),
                    size = Size(r * 8.dp.toPx(), r * 8.dp.toPx()),
                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CreditCard,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = item.subtitle ?: "کارت بانکی",
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onJumpToMessage),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SouthWest,
                            contentDescription = "نمایش در چت",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable(onClick = onDismissItem),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "مخفی کردن",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }

            // Card Number
            Text(
                text = item.formattedValue,
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.5.sp,
                color = Color.White,
                letterSpacing = 0.8.sp,
                style = TextStyle(
                    textDirection = TextDirection.Ltr,
                    fontFeatureSettings = "tnum",
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.senderName,
                    fontFamily = VistaFontFamily,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
                AnimatedContent(
                    targetState = isCopied,
                    transitionSpec = {
                        (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.85f)) togetherWith
                            (fadeOut(tween(120)) + scaleOut(tween(120)))
                    },
                    label = "card_copy_pill",
                ) { copied ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (copied) Color(0xFF10B981).copy(alpha = 0.90f)
                                else Color.White.copy(alpha = 0.20f),
                            )
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = if (copied) "کپی شد" else "کپی شماره",
                            fontFamily = VistaFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelegramMemoryGroupRow(
    item: ChatMemoryItem,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onOpenAction: () -> Unit,
    onJumpToMessage: () -> Unit,
    onDismissItem: () -> Unit,
) {
    val (icon, accentColor) = remember(item.category) { categoryVisuals(item.category) }
    val successColor = MaterialTheme.vistaColors.success
    val isNumericLtr = item.category == ChatMemoryCategory.SHEBA ||
        item.category == ChatMemoryCategory.PHONE ||
        item.category == ChatMemoryCategory.POSTAL_AND_TRACKING ||
        item.category == ChatMemoryCategory.LOCATION_LINK
    val formattedTime = remember(item.createdAtEpochMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault())
            .format(Date(item.createdAtEpochMillis))
            .toPersianDigits()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = item.title,
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!item.subtitle.isNullOrBlank()) {
                    Text(
                        text = "• ${item.subtitle}",
                        fontFamily = VistaFontFamily,
                        fontSize = 11.sp,
                        color = accentColor,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.formattedValue,
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (item.category == ChatMemoryCategory.LOCATION_LINK) 12.5.sp else 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    textDirection = if (isNumericLtr) TextDirection.Ltr else TextDirection.Rtl,
                    fontFeatureSettings = "tnum",
                ),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${item.senderName} • $formattedTime",
                fontFamily = VistaFontFamily,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
            )
        }
        Spacer(Modifier.width(8.dp))

        // Compact Telegram-style trailing icon buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (item.category == ChatMemoryCategory.PHONE || item.category == ChatMemoryCategory.LOCATION_LINK) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f))
                        .clickable(onClick = onOpenAction),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (item.category == ChatMemoryCategory.PHONE) Icons.Rounded.Phone else Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = if (item.category == ChatMemoryCategory.PHONE) "تماس" else "باز کردن",
                        tint = accentColor,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCopied) successColor.copy(alpha = 0.15f)
                        else MaterialTheme.vistaColors.viuBlueContainer,
                    )
                    .clickable(onClick = onCopy),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                    contentDescription = "کپی",
                    tint = if (isCopied) successColor else MaterialTheme.vistaColors.viuBlue,
                    modifier = Modifier.size(15.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .clickable(onClick = onJumpToMessage),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.SouthWest,
                    contentDescription = "نمایش در چت",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismissItem),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "مخفی کردن",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

private fun categoryVisuals(category: ChatMemoryCategory): Pair<ImageVector, Color> = when (category) {
    ChatMemoryCategory.BANK_CARD -> Icons.Rounded.CreditCard to VistaBrandColors.ViuBlue
    ChatMemoryCategory.SHEBA -> Icons.Rounded.AccountBalance to Color(0xFF10B981)
    ChatMemoryCategory.PHONE -> Icons.Rounded.Phone to Color(0xFF7C5CFF)
    ChatMemoryCategory.POSTAL_AND_TRACKING -> Icons.Rounded.LocalShipping to Color(0xFFF59E0B)
    ChatMemoryCategory.APPOINTMENT -> Icons.Rounded.CalendarMonth to VistaBrandColors.Coral
    ChatMemoryCategory.LOCATION_LINK -> Icons.Rounded.LocationOn to Color(0xFF10B981)
}
