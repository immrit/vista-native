package ir.coffevista.vista_native.features.chat.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.material.icons.filled.AddPhotoAlternate
import coil.compose.AsyncImage
import ir.coffevista.vista_native.core.designsystem.component.VistaEmoji
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.chat.data.remote.IranMediaProxy
import ir.coffevista.vista_native.features.chat.domain.model.GifItem
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ChatMediaTab(val title: String) {
    EMOJI("شکلک‌ها"),
    GIFS("گیف‌ها"),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatMediaPickerPanel(
    gifs: List<GifItem>,
    savedGifs: List<GifItem> = emptyList(),
    query: String,
    isLoading: Boolean,
    error: String?,
    onLoadGifs: (Boolean) -> Unit,
    onSearchGifs: (String) -> Unit,
    onEmoji: (String) -> Unit,
    onBackspace: () -> Unit,
    onGif: (String) -> Unit,
    onImportDeviceGif: ((Uri) -> Unit)? = null,
    onSticker: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val recentEmojiStore = remember(context) { RecentEmojiStore(context) }
    val isDark = isSystemInDarkTheme()
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0) { ChatMediaTab.entries.size }
    val accentColor = VistaBrandColors.ViuBlueDeep
    val panelBg = if (isDark) Color(0xFF1B242D) else Color(0xFFF4F6F8)
    val cardBg = if (isDark) Color(0xFF24313E) else Color(0xFFFFFFFF)
    val dividerColor = if (isDark) Color(0xFF2A3746) else Color(0xFFE2E6EA)

    var emojiSearchQuery by remember { mutableStateOf("") }
    var recentEmojis by remember { mutableStateOf(recentEmojiStore.getRecent()) }
    var preferredSkinTones by remember { mutableStateOf(recentEmojiStore.getPreferredSkinTones()) }
    var isEmojiChromeVisible by remember { mutableStateOf(true) }

    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage == ChatMediaTab.GIFS.ordinal && gifs.isEmpty() && !isLoading) {
            onLoadGifs(false)
        }
        if (pagerState.currentPage != ChatMediaTab.EMOJI.ordinal) {
            isEmojiChromeVisible = true
        }
    }

    val bottomChromeProgress by animateFloatAsState(
        targetValue = if (isEmojiChromeVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "emoji_bottom_chrome",
    )
    val density = LocalDensity.current
    val bottomSlidePx = remember(density) { with(density) { 68.dp.toPx() } }

    val floatingPillBg = if (isDark) Color(0xE824313E) else Color(0xF5FFFFFF)
    val floatingPillBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val activePillBg = if (isDark) Color.White.copy(alpha = 0.14f) else accentColor.copy(alpha = 0.12f)
    val textColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val mutedTextColor = if (isDark) Color.White.copy(alpha = 0.62f) else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (modifier == Modifier) Modifier.height(332.dp) else modifier),
        color = panelBg,
    ) {
        Box(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                when (ChatMediaTab.entries[page]) {
                    ChatMediaTab.EMOJI -> EmojiPickerPage(
                        recents = recentEmojis,
                        preferredSkinTones = preferredSkinTones,
                        searchQuery = emojiSearchQuery,
                        onSearchQueryChange = { emojiSearchQuery = it },
                        onEmojiSelected = { emoji ->
                            recentEmojiStore.addRecent(emoji)
                            recentEmojis = recentEmojiStore.getRecent()
                            onEmoji(emoji)
                        },
                        onSkinToneSelected = { base, chosen ->
                            recentEmojiStore.setPreferredSkinTone(base, chosen)
                            preferredSkinTones = recentEmojiStore.getPreferredSkinTones()
                            recentEmojiStore.addRecent(chosen)
                            recentEmojis = recentEmojiStore.getRecent()
                            onEmoji(chosen)
                        },
                        isChromeVisible = isEmojiChromeVisible,
                        onChromeVisibilityChanged = { isEmojiChromeVisible = it },
                        accentColor = accentColor,
                        panelBg = panelBg,
                        cardBg = cardBg,
                        dividerColor = dividerColor,
                        textColor = textColor,
                        mutedTextColor = mutedTextColor,
                        bottomContentPadding = 60.dp,
                    )
                    ChatMediaTab.GIFS -> GifPickerPage(
                        gifs = gifs,
                        savedGifs = savedGifs,
                        query = query,
                        isLoading = isLoading,
                        error = error,
                        onRetry = { onLoadGifs(true) },
                        onSearch = onSearchGifs,
                        onGifSelected = onGif,
                        onImportDeviceGif = onImportDeviceGif,
                        accentColor = accentColor,
                        cardBg = cardBg,
                    )
                }
            }

            // Bottom subtle fade behind Telegram-style floating pill bar (auto-hides on scroll down)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(64.dp)
                    .graphicsLayer {
                        alpha = bottomChromeProgress
                        translationY = (1f - bottomChromeProgress) * bottomSlidePx
                    }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, panelBg.copy(alpha = 0.88f), panelBg),
                        ),
                    ),
            )

            // Telegram-style floating bottom tab pill + circular backspace button (auto-hides on scroll down)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = bottomChromeProgress
                        translationY = (1f - bottomChromeProgress) * bottomSlidePx
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = Color.Black.copy(alpha = 0.14f),
                            spotColor = Color.Black.copy(alpha = 0.18f),
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(floatingPillBg)
                        .border(0.6.dp, floatingPillBorder, RoundedCornerShape(24.dp))
                        .padding(horizontal = 5.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChatMediaTab.entries.forEachIndexed { index, tab ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) activePillBg else Color.Transparent)
                                .clickable {
                                    scope.launch {
                                        pagerState.animateScrollToPage(
                                            page = index,
                                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                                        )
                                    }
                                }
                                .padding(horizontal = 20.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = tab.title,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) (if (isDark) Color.White else accentColor) else mutedTextColor,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(40.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = Color.Black.copy(alpha = 0.12f),
                            spotColor = Color.Black.copy(alpha = 0.16f),
                        )
                        .clip(CircleShape)
                        .background(floatingPillBg)
                        .border(0.6.dp, floatingPillBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BackspaceButton(
                        onBackspace = onBackspace,
                        tint = if (isDark) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChatEmojiPickerPanel(
    onEmoji: (String) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    forceDarkTheme: Boolean = false,
) {
    val context = LocalContext.current
    val recentEmojiStore = remember(context) { RecentEmojiStore(context) }
    val isDark = forceDarkTheme || isSystemInDarkTheme()
    val accentColor = VistaBrandColors.ViuBlueDeep
    val panelBg = if (isDark) Color(0xFF141821) else Color(0xFFF4F6F8)
    val cardBg = if (isDark) Color(0xFF1E232F) else Color(0xFFFFFFFF)
    val dividerColor = if (isDark) Color(0xFF283040) else Color(0xFFE2E6EA)
    val floatingPillBg = if (isDark) Color(0xE81E232F) else Color(0xF5FFFFFF)
    val floatingPillBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    val textColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
    val mutedTextColor = if (isDark) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant

    var emojiSearchQuery by remember { mutableStateOf("") }
    var recentEmojis by remember { mutableStateOf(recentEmojiStore.getRecent()) }
    var preferredSkinTones by remember { mutableStateOf(recentEmojiStore.getPreferredSkinTones()) }
    var isEmojiChromeVisible by remember { mutableStateOf(true) }
    val bottomChromeProgress by animateFloatAsState(
        targetValue = if (isEmojiChromeVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "standalone_emoji_bottom_chrome",
    )
    val density = LocalDensity.current
    val bottomSlidePx = remember(density) { with(density) { 64.dp.toPx() } }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (modifier == Modifier) Modifier.height(324.dp) else modifier),
        color = panelBg,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            EmojiPickerPage(
                recents = recentEmojis,
                preferredSkinTones = preferredSkinTones,
                searchQuery = emojiSearchQuery,
                onSearchQueryChange = { emojiSearchQuery = it },
                onEmojiSelected = { emoji ->
                    recentEmojiStore.addRecent(emoji)
                    recentEmojis = recentEmojiStore.getRecent()
                    onEmoji(emoji)
                },
                onSkinToneSelected = { base, chosen ->
                    recentEmojiStore.setPreferredSkinTone(base, chosen)
                    preferredSkinTones = recentEmojiStore.getPreferredSkinTones()
                    recentEmojiStore.addRecent(chosen)
                    recentEmojis = recentEmojiStore.getRecent()
                    onEmoji(chosen)
                },
                isChromeVisible = isEmojiChromeVisible,
                onChromeVisibilityChanged = { isEmojiChromeVisible = it },
                accentColor = accentColor,
                panelBg = panelBg,
                cardBg = cardBg,
                dividerColor = dividerColor,
                textColor = textColor,
                mutedTextColor = mutedTextColor,
                bottomContentPadding = 56.dp,
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .graphicsLayer {
                        alpha = bottomChromeProgress
                        translationY = (1f - bottomChromeProgress) * bottomSlidePx
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .size(40.dp)
                    .shadow(
                        elevation = 6.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.18f),
                    )
                    .clip(CircleShape)
                    .background(floatingPillBg)
                    .border(0.6.dp, floatingPillBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                BackspaceButton(
                    onBackspace = onBackspace,
                    tint = if (isDark) Color.White.copy(alpha = 0.85f) else mutedTextColor,
                )
            }
        }
    }
}

@Composable
private fun EmojiPickerPage(
    recents: List<String>,
    preferredSkinTones: Map<String, String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onEmojiSelected: (String) -> Unit,
    onSkinToneSelected: (baseEmoji: String, chosenEmoji: String) -> Unit,
    isChromeVisible: Boolean = true,
    onChromeVisibilityChanged: (Boolean) -> Unit = {},
    accentColor: Color,
    panelBg: Color,
    cardBg: Color,
    dividerColor: Color,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    mutedTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    bottomContentPadding: androidx.compose.ui.unit.Dp = 8.dp,
) {
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val isScrolled by remember {
        derivedStateOf { gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 8 }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotEmpty() && !isChromeVisible) {
            onChromeVisibilityChanged(true)
        }
    }

    val nestedScrollConnection = remember(gridState, searchQuery) {
        var accumulated = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (searchQuery.isNotEmpty()) return Offset.Zero
                val atTop = gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset <= 8
                if (atTop) {
                    accumulated = 0f
                    onChromeVisibilityChanged(true)
                    return Offset.Zero
                }
                val dy = consumed.y
                if (dy == 0f) return Offset.Zero
                if ((dy < 0f && accumulated > 0f) || (dy > 0f && accumulated < 0f)) {
                    accumulated = 0f
                }
                accumulated += dy
                if (accumulated < -24f) {
                    onChromeVisibilityChanged(false)
                    accumulated = 0f
                } else if (accumulated > 18f) {
                    onChromeVisibilityChanged(true)
                    accumulated = 0f
                }
                return Offset.Zero
            }
        }
    }

    val topChromeProgress by animateFloatAsState(
        targetValue = if (isChromeVisible || searchQuery.isNotEmpty()) 1f else 0f,
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "emoji_top_chrome",
    )
    val topChromeHeight = 92.dp
    val topChromeSlidePx = remember(density) { with(density) { topChromeHeight.toPx() } }

    val sections = remember(recents) {
        val list = mutableListOf<EmojiSectionItem>()
        if (recents.isNotEmpty()) {
            list.add(EmojiSectionItem.Header("recent", "recent_clock", "پرکاربردترین‌ها"))
            list.addAll(recents.map { EmojiSectionItem.Emoji(it, "recent") })
        }
        EmojiCatalog.categories.forEach { category ->
            list.add(EmojiSectionItem.Header(category.id, category.icon, category.title))
            list.addAll(category.emojis.map { EmojiSectionItem.Emoji(it, category.id) })
        }
        list
    }

    val headerIndices = remember(sections) {
        val map = mutableMapOf<String, Int>()
        sections.forEachIndexed { index, item ->
            if (item is EmojiSectionItem.Header) map[item.id] = index
        }
        map
    }

    val activeCategoryId by remember(sections) {
        derivedStateOf {
            val firstVisibleIndex = gridState.firstVisibleItemIndex
            var currentId = if (recents.isNotEmpty()) "recent" else EmojiCatalog.categories.firstOrNull()?.id ?: "smileys"
            for (item in sections.take(firstVisibleIndex + 1)) {
                if (item is EmojiSectionItem.Header) currentId = item.id
            }
            currentId
        }
    }

    val searchResults = remember(searchQuery) {
        if (searchQuery.isNotBlank()) EmojiCatalog.search(searchQuery) else emptyList()
    }

    val searchBg = if (isDark) Color(0xFF24313E) else Color(0xFFE9EDF1)

    Box(
        Modifier
            .fillMaxSize()
            .background(panelBg)
            .nestedScroll(nestedScrollConnection),
    ) {
        // Full-height Emoji Grid underneath overlay top/bottom chrome for jitter-free Telegram scroll
        if (searchQuery.isNotBlank()) {
            if (searchResults.isEmpty()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(top = topChromeHeight, bottom = bottomContentPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("شکلکی یافت نشد", fontSize = 14.sp, color = mutedTextColor)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = topChromeHeight, bottom = bottomContentPadding),
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(searchResults) { emoji ->
                        val base = remember(emoji) { EmojiCatalog.stripSkinTone(emoji) }
                        val displayed = preferredSkinTones[base] ?: emoji
                        EmojiCell(
                            emoji = displayed,
                            baseEmoji = base,
                            skinVariants = remember(emoji) { EmojiCatalog.skinToneVariants(emoji) },
                            popupBg = cardBg,
                            popupBorder = dividerColor,
                            accentColor = accentColor,
                            onClick = { onEmojiSelected(displayed) },
                            onSkinToneSelected = { chosen -> onSkinToneSelected(base, chosen) },
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Fixed(8),
                contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = topChromeHeight, bottom = bottomContentPadding),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                itemsIndexed(
                    items = sections,
                    key = { index, item ->
                        when (item) {
                            is EmojiSectionItem.Header -> "header_${item.id}"
                            is EmojiSectionItem.Emoji -> "emoji_${item.id}_${item.emoji}_$index"
                        }
                    },
                    span = { _, item ->
                        if (item is EmojiSectionItem.Header) GridItemSpan(8) else GridItemSpan(1)
                    },
                ) { _, item ->
                    when (item) {
                        is EmojiSectionItem.Header -> {
                            Text(
                                text = item.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mutedTextColor.copy(alpha = 0.82f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 3.dp),
                            )
                        }
                        is EmojiSectionItem.Emoji -> {
                            val isRecentSection = item.id == "recent"
                            val base = remember(item.emoji) { EmojiCatalog.stripSkinTone(item.emoji) }
                            val displayed = if (isRecentSection) item.emoji else (preferredSkinTones[base] ?: item.emoji)
                            val variants = remember(item.emoji) { EmojiCatalog.skinToneVariants(item.emoji) }
                            EmojiCell(
                                emoji = displayed,
                                baseEmoji = base,
                                skinVariants = variants,
                                popupBg = cardBg,
                                popupBorder = dividerColor,
                                accentColor = accentColor,
                                onClick = { onEmojiSelected(displayed) },
                                onSkinToneSelected = { chosen -> onSkinToneSelected(base, chosen) },
                            )
                        }
                    }
                }
            }
        }

        // Overlay Top Chrome (Category Strip + Search Pill) — smoothly translates out on scroll down
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = -(1f - topChromeProgress) * topChromeSlidePx
                    alpha = topChromeProgress
                }
                .background(panelBg),
        ) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (recents.isNotEmpty()) {
                    item {
                        CategoryChip(
                            icon = "recent_clock",
                            isSelected = searchQuery.isBlank() && activeCategoryId == "recent",
                            onClick = {
                                if (searchQuery.isNotBlank()) onSearchQueryChange("")
                                onChromeVisibilityChanged(true)
                                headerIndices["recent"]?.let { idx ->
                                    scope.launch { gridState.scrollToItem(idx) }
                                }
                            },
                            accentColor = accentColor,
                            mutedTextColor = mutedTextColor,
                        )
                    }
                }
                items(EmojiCatalog.categories) { category ->
                    CategoryChip(
                        icon = category.icon,
                        isSelected = searchQuery.isBlank() && activeCategoryId == category.id,
                        onClick = {
                            if (searchQuery.isNotBlank()) onSearchQueryChange("")
                            onChromeVisibilityChanged(true)
                            headerIndices[category.id]?.let { idx ->
                                scope.launch { gridState.scrollToItem(idx) }
                            }
                        },
                        accentColor = accentColor,
                        mutedTextColor = mutedTextColor,
                    )
                }
            }

            if (isScrolled) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(0.5.dp)
                        .background(dividerColor),
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(searchBg)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = mutedTextColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(18.dp),
                )
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(color = textColor, fontSize = 13.5.sp),
                        singleLine = true,
                        cursorBrush = SolidColor(accentColor),
                        decorationBox = { innerTextField ->
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "جستجوی شکلک...",
                                    fontSize = 13.5.sp,
                                    color = mutedTextColor.copy(alpha = 0.72f),
                                )
                            }
                            innerTextField()
                        },
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "پاک کردن جستجو",
                        tint = mutedTextColor,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable { onSearchQueryChange("") },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    icon: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    accentColor: Color,
    mutedTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (isSelected) accentColor.copy(alpha = 0.16f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (icon == "recent_clock") {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = "پرکاربردترین‌ها",
                tint = if (isSelected) accentColor else mutedTextColor.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp),
            )
        } else {
            VistaEmoji(emoji = icon, size = if (isSelected) 25.dp else 22.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmojiCell(
    emoji: String,
    baseEmoji: String = emoji,
    skinVariants: List<String>? = null,
    popupBg: Color = MaterialTheme.colorScheme.surface,
    popupBorder: Color = MaterialTheme.colorScheme.outlineVariant,
    accentColor: Color = VistaBrandColors.ViuBlueDeep,
    onClick: () -> Unit,
    onSkinToneSelected: (String) -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var showSkinPopup by remember { mutableStateOf(false) }
    val hasSkinTones = !skinVariants.isNullOrEmpty()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = if (hasSkinTones) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showSkinPopup = true
                    }
                } else null,
            ),
        contentAlignment = Alignment.Center,
    ) {
        VistaEmoji(emoji = emoji, size = 34.dp)

        if (hasSkinTones) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 3.dp, bottom = 3.dp)
                    .size(3.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
            )
        }

        if (showSkinPopup && skinVariants != null) {
            val offsetY = remember(density) { with(density) { -54.dp.roundToPx() } }
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, offsetY),
                onDismissRequest = { showSkinPopup = false },
                properties = PopupProperties(focusable = true),
            ) {
                Row(
                    modifier = Modifier
                        .shadow(
                            elevation = 10.dp,
                            shape = RoundedCornerShape(24.dp),
                            ambientColor = Color.Black.copy(alpha = 0.2f),
                            spotColor = Color.Black.copy(alpha = 0.24f),
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(popupBg)
                        .border(0.6.dp, popupBorder.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    skinVariants.forEach { variant ->
                        val isActiveVariant = variant == emoji ||
                            (variant == baseEmoji && emoji == baseEmoji)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isActiveVariant) accentColor.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable {
                                    showSkinPopup = false
                                    onSkinToneSelected(variant)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            VistaEmoji(emoji = variant, size = 32.dp)
                        }
                    }
                }
            }
        }
    }
}

private sealed interface EmojiSectionItem {
    data class Header(val id: String, val icon: String, val title: String) : EmojiSectionItem
    data class Emoji(val emoji: String, val id: String) : EmojiSectionItem
}

@Composable
private fun GifPickerPage(
    gifs: List<GifItem>,
    savedGifs: List<GifItem> = emptyList(),
    query: String,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onSearch: (String) -> Unit,
    onGifSelected: (String) -> Unit,
    onImportDeviceGif: ((Uri) -> Unit)? = null,
    accentColor: Color,
    cardBg: Color,
) {
    var showInAppGifPicker by remember { mutableStateOf(false) }

    if (showInAppGifPicker) {
        ir.coffevista.vista_native.core.designsystem.component.VistaInAppMediaPickerBottomSheet(
            mode = ir.coffevista.vista_native.core.designsystem.component.VistaInAppPickerMode.GIF_SINGLE,
            onDismiss = { showInAppGifPicker = false },
            onSingleSelected = { uri -> onImportDeviceGif?.invoke(uri) },
        )
    }

    val quickReactions = remember {
        listOf(
            "⭐" to "saved",
            "🔥" to "trending",
            "😂" to "خنده",
            "❤️" to "عشق",
            "👍" to "موافق",
            "😭" to "گریه",
            "🎉" to "جشن",
            "😮" to "تعجب",
            "😴" to "خواب",
            "👏" to "تشویق",
            "💔" to "دل‌شکسته",
            "👋" to "سلام",
            "💃" to "رقص",
            "🤔" to "فکر",
            "😡" to "عصبانی",
        )
    }

    var selectedReaction by remember { mutableStateOf("trending") }
    var searchInput by remember { mutableStateOf(query) }

    Column(Modifier.fillMaxSize()) {
        // GIF Search Box
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 5.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(cardBg)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            BasicTextField(
                value = searchInput,
                onValueChange = {
                    searchInput = it
                    onSearch(it)
                },
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp),
                singleLine = true,
                cursorBrush = SolidColor(accentColor),
                decorationBox = { innerTextField ->
                    if (searchInput.isEmpty()) {
                        Text(
                            text = "جستجو در گیف‌ها...",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        )
                    }
                    innerTextField()
                }
            )
        }

        // Reaction Chips Row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(quickReactions) { (emoji, tag) ->
                val isSelected = selectedReaction == tag
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSelected) accentColor else cardBg)
                        .clickable {
                            selectedReaction = tag
                            if (tag == "trending") onSearch("") else onSearch(tag)
                        }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        VistaEmoji(emoji = emoji, size = 18.dp)
                        Text(
                            text = when (tag) { "saved" -> "ذخیره‌شده‌ها"; "trending" -> "داغ‌ترین‌ها"; else -> tag },
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // GIF Masonry Grid
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val currentList = if (selectedReaction == "saved") savedGifs else gifs
            when {
                selectedReaction == "saved" -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 60.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "add_from_device") {
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cardBg)
                                    .clickable { showInAppGifPicker = true },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.AddPhotoAlternate,
                                        contentDescription = "افزودن گیف از گوشی",
                                        tint = accentColor,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Text(
                                        "افزودن از گوشی",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = accentColor,
                                    )
                                }
                            }
                        }
                        items(savedGifs, key = { it.id }) { gif ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cardBg)
                                    .clickable { onGifSelected(gif.url) },
                            ) {
                                AsyncImage(
                                    model = gif.previewUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
                isLoading -> CircularProgressIndicator(color = accentColor, modifier = Modifier.size(32.dp))
                error != null -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(error, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        Text("تلاش مجدد", fontSize = 13.sp, color = accentColor, modifier = Modifier.clickable(onClick = onRetry))
                    }
                }
                gifs.isEmpty() -> Text("گیفی یافت نشد", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 60.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(gifs, key = { it.id }) { gif ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cardBg)
                                    .clickable { onGifSelected(gif.url) },
                            ) {
                                AsyncImage(
                                    model = gif.previewUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Suppress("unused")
@Composable
private fun StickerPickerPage(
    onStickerSelected: (String) -> Unit,
    accentColor: Color,
    cardBg: Color,
) {
    val defaultStickers = remember {
        listOf(
            "🌟", "🚀", "🎉", "🔥", "💎", "❤️", "😍", "🥳",
            "🐱", "🐶", "🐼", "🦊", "🦁", "🦄", "🐸", "🐻",
            "👏", "🙌", "✨", "💯", "😎", "🤩", "👑", "🌈",
            "☕", "🍕", "🧁", "🍿", "🍔", "🍓", "🍩", "🍦",
        )
    }

    Column(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(10.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(defaultStickers) { sticker ->
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(cardBg)
                        .clickable { onStickerSelected(sticker) }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    VistaEmoji(emoji = sticker, size = 44.dp)
                }
            }
        }
    }
}

@Composable
private fun BackspaceButton(
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            onBackspace()
            delay(400)
            while (isPressed) {
                onBackspace()
                delay(60)
            }
        }
    }

    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.AutoMirrored.Filled.Backspace,
            contentDescription = "حذف",
            tint = if (isPressed) VistaBrandColors.ViuBlueDeep else tint,
            modifier = Modifier.size(20.dp),
        )
    }
}
