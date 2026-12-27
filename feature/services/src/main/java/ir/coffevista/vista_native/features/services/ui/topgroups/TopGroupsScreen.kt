package ir.coffevista.vista_native.features.services.ui.topgroups

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import ir.coffevista.vista_native.core.common.toSafeUserError
import ir.coffevista.vista_native.core.designsystem.component.VistaGlassCircleAction
import ir.coffevista.vista_native.core.designsystem.component.VistaGlassScreenScaffold
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateIllustration
import ir.coffevista.vista_native.core.designsystem.component.VistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.component.inferVistaViuStateKind
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaHaptics
import ir.coffevista.vista_native.core.designsystem.component.rememberVistaShimmerBrush
import ir.coffevista.vista_native.core.designsystem.theme.VistaFontFamily
import ir.coffevista.vista_native.core.designsystem.theme.vistaColors
import ir.coffevista.vista_native.core.designsystem.tokens.VistaBrandColors
import ir.coffevista.vista_native.features.services.data.ServicesRepository
import ir.coffevista.vista_native.features.services.data.TopGroup
import ir.coffevista.vista_native.features.services.data.TopGroupJoinStatus
import ir.coffevista.vista_native.features.services.data.TopGroupPreview
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

sealed interface TopGroupsUiState {
    data object Loading : TopGroupsUiState
    data object Empty : TopGroupsUiState
    data class Success(val groups: List<TopGroup>) : TopGroupsUiState
    data class Error(val message: String) : TopGroupsUiState
}

private enum class GroupFilter(val label: String) {
    ALL("همه"),
    TOP_SCORE("پرامتیازترین"),
    VERIFIED_PREMIUM("ویژه و تأییدشده"),
}

private val GoldAccent = Color(0xFFF5B727)
private val SilverAccent = Color(0xFFB8C2CC)
private val BronzeAccent = Color(0xFFD98B5F)
private val VerifiedBlue = Color(0xFF3898FF)

private val AvatarGradients = listOf(
    listOf(Color(0xFF0097C7), Color(0xFF1FB6E8)),
    listOf(Color(0xFF4F46E5), Color(0xFF7C3AED)),
    listOf(Color(0xFF059669), Color(0xFF10B981)),
    listOf(Color(0xFFD97706), Color(0xFFF59E0B)),
    listOf(Color(0xFFE11D48), Color(0xFFF43F5E)),
    listOf(Color(0xFF0D9488), Color(0xFF2DD4BF)),
)

private fun Int.toFaDigits(): String = toString().toFaDigits()
private fun String.toFaDigits(): String = buildString(length) {
    for (ch in this@toFaDigits) {
        append(
            when (ch) {
                '0' -> '۰'
                '1' -> '۱'
                '2' -> '۲'
                '3' -> '۳'
                '4' -> '۴'
                '5' -> '۵'
                '6' -> '۶'
                '7' -> '۷'
                '8' -> '۸'
                '9' -> '۹'
                else -> ch
            },
        )
    }
}

private fun Modifier.vistaGroupPress(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val haptics = rememberVistaHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "vista_group_press_scale",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(bounded = true),
            role = Role.Button,
        ) {
            haptics.tap()
            onClick()
        }
}

private fun rankColorFor(rankIndex: Int, fallback: Color): Color = when (rankIndex) {
    0 -> GoldAccent
    1 -> SilverAccent
    2 -> BronzeAccent
    else -> fallback
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopGroupsScreen(
    repository: ServicesRepository,
    onBack: () -> Unit,
    onOpenGroupChat: (conversationId: String, title: String) -> Unit,
    memberGroupIds: Set<String> = emptySet(),
    onCreateGroup: () -> Unit = {},
    onLoadMyRequestStatuses: suspend () -> Map<String, TopGroupJoinStatus> = { emptyMap() },
    onRequestJoinGroup: suspend (groupId: String, message: String) -> Result<TopGroupJoinStatus> = { _, _ ->
        Result.failure(IllegalStateException("ارسال درخواست عضویت در دسترس نیست"))
    },
    onCancelJoinRequest: suspend (groupId: String) -> Result<Unit> = {
        Result.failure(IllegalStateException("لغو درخواست عضویت در دسترس نیست"))
    },
    onPreviewInvite: suspend (inviteCode: String) -> Result<TopGroupPreview> = {
        Result.failure(IllegalStateException("پیش‌نمایش گروه در دسترس نیست"))
    },
    onJoinByInvite: suspend (inviteCode: String) -> Result<Pair<String, String>> = {
        Result.failure(IllegalStateException("عضویت در گروه در دسترس نیست"))
    },
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<TopGroupsUiState>(TopGroupsUiState.Loading) }
    var isRefreshing by remember { mutableStateOf(false) }
    var loadAttempt by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(GroupFilter.ALL) }
    var requestStatuses by remember { mutableStateOf<Map<String, TopGroupJoinStatus>>(emptyMap()) }

    var selectedGroupSheet by remember { mutableStateOf<Pair<TopGroup, Int>?>(null) }
    var showInviteLinkSheet by remember { mutableStateOf(false) }

    val loadGroups: (Boolean) -> Unit = { pullToRefresh ->
        scope.launch {
            if (pullToRefresh) {
                isRefreshing = true
            } else {
                state = TopGroupsUiState.Loading
            }
            val statusesJob = launch {
                runCatching { onLoadMyRequestStatuses() }
                    .onSuccess { fetched ->
                        if (fetched.isNotEmpty() || pullToRefresh) {
                            requestStatuses = fetched
                        }
                    }
            }
            runCatching {
                repository.getTopGroups()
            }.onSuccess { groups ->
                state = if (groups.isEmpty()) TopGroupsUiState.Empty else TopGroupsUiState.Success(groups)
                isRefreshing = false
            }.onFailure { error ->
                if (!pullToRefresh || state !is TopGroupsUiState.Success) {
                    state = TopGroupsUiState.Error(error.toSafeUserError("خطا در دریافت لیست گروه‌ها"))
                }
                isRefreshing = false
            }
            statusesJob.join()
        }
    }

    LaunchedEffect(loadAttempt) {
        loadGroups(false)
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val listState = rememberLazyListState()

    VistaGlassScreenScaffold(
        title = "گروه‌های برتر",
        onBack = onBack,
        scrollableState = listState,
        layoutDirection = LayoutDirection.Rtl,
        actions = { glassState, actionIsDark ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VistaGlassCircleAction(
                    glassState = glassState,
                    isDark = actionIsDark,
                    onClick = { showInviteLinkSheet = true },
                    modifier = Modifier.semantics { contentDescription = "ورود با لینک دعوت" },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = "ورود با لینک دعوت",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(19.dp),
                    )
                }
                VistaGlassCircleAction(
                    glassState = glassState,
                    isDark = actionIsDark,
                    onClick = onCreateGroup,
                    modifier = Modifier.semantics { contentDescription = "ساخت گروه جدید" },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "ساخت گروه جدید",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        modifier = modifier,
    ) { topPadding, bottomPadding, _ ->
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = { loadGroups(true) },
            modifier = Modifier.fillMaxSize(),
        ) {
            AnimatedContent(
                targetState = state,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "top_groups_state",
            ) { uiState ->
                when (uiState) {
                    is TopGroupsUiState.Loading -> {
                        TopGroupsLoadingSkeleton(
                            topPadding = topPadding,
                            bottomPadding = bottomPadding,
                        )
                    }

                    is TopGroupsUiState.Empty -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topPadding, bottom = bottomPadding),
                        ) {
                            EmptyTopGroupsState(
                                onCreateGroup = onCreateGroup,
                                onOpenInvite = { showInviteLinkSheet = true },
                            )
                        }
                    }

                    is TopGroupsUiState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topPadding, bottom = bottomPadding),
                        ) {
                            ErrorTopGroupsState(
                                message = uiState.message,
                                onRetry = { loadAttempt += 1 },
                            )
                        }
                    }

                    is TopGroupsUiState.Success -> {
                        val totalMembers = remember(uiState.groups) {
                            uiState.groups.sumOf { it.memberCount }
                        }
                        val rankById = remember(uiState.groups) {
                            uiState.groups.mapIndexed { idx, g -> g.id to idx }.toMap()
                        }
                        val filteredGroups = remember(uiState.groups, searchQuery, selectedFilter) {
                            uiState.groups
                                .filter { group ->
                                    searchQuery.isBlank() ||
                                        group.name.contains(searchQuery.trim(), ignoreCase = true)
                                }
                                .let { list ->
                                    when (selectedFilter) {
                                        GroupFilter.ALL -> list
                                        GroupFilter.TOP_SCORE -> list.sortedByDescending { it.score }
                                        GroupFilter.VERIFIED_PREMIUM -> list
                                            .filter { it.premiumCount > 0 || it.verifiedCount > 0 }
                                            .sortedByDescending { it.premiumCount + it.verifiedCount }
                                    }
                                }
                        }

                        val showShowcase = searchQuery.isBlank() &&
                            selectedFilter == GroupFilter.ALL &&
                            filteredGroups.isNotEmpty()
                        val podiumGroups = remember(showShowcase, filteredGroups) {
                            if (showShowcase && filteredGroups.size >= 3) filteredGroups.take(3)
                            else emptyList()
                        }
                        val listGroups = remember(showShowcase, podiumGroups, filteredGroups) {
                            if (podiumGroups.isNotEmpty()) filteredGroups.drop(3)
                            else filteredGroups
                        }

                        val handleGroupClick: (TopGroup, Int) -> Unit = { group, rankIndex ->
                            if (group.id in memberGroupIds) {
                                onOpenGroupChat(group.id, group.name)
                            } else {
                                selectedGroupSheet = group to rankIndex
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = topPadding + 6.dp,
                                bottom = bottomPadding + 28.dp,
                            ),
                        ) {
                            item(key = "hero") {
                                ModernGroupsHeroCard(
                                    groupCount = uiState.groups.size,
                                    totalMembers = totalMembers,
                                    isDark = isDark,
                                    onCreateGroup = onCreateGroup,
                                    onJoinWithLink = { showInviteLinkSheet = true },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                )
                            }

                            item(key = "search") {
                                ModernSearchField(
                                    query = searchQuery,
                                    onQueryChange = { searchQuery = it },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }

                            item(key = "filters") {
                                GroupFilterRow(
                                    selected = selectedFilter,
                                    onSelect = { selectedFilter = it },
                                    isDark = isDark,
                                )
                            }

                            if (podiumGroups.size == 3) {
                                item(key = "podium_heading") {
                                    ListSectionHeader(
                                        title = "سکوی برترین‌ها",
                                        subtitle = "پرامتیازترین گروه‌های عمومی ویستا",
                                    )
                                }
                                item(key = "podium") {
                                    TopThreePodium(
                                        groups = podiumGroups,
                                        memberGroupIds = memberGroupIds,
                                        requestStatuses = requestStatuses,
                                        isDark = isDark,
                                        onGroupClick = { group, idx -> handleGroupClick(group, idx) },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            if (filteredGroups.isEmpty()) {
                                item(key = "filtered_empty") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 32.dp, vertical = 40.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.vistaColors.contentSecondary.copy(alpha = 0.5f),
                                            modifier = Modifier.size(38.dp),
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "گروهی با این مشخصات پیدا نشد",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = VistaFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onBackground,
                                            ),
                                            textAlign = TextAlign.Center,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "فیلتر را تغییر دهید یا با لینک دعوت به گروه بپیوندید.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = VistaFontFamily,
                                                color = MaterialTheme.vistaColors.contentSecondary,
                                            ),
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            } else if (listGroups.isNotEmpty()) {
                                item(key = "ranking_heading") {
                                    ListSectionHeader(
                                        title = if (podiumGroups.isNotEmpty()) "سایر گروه‌ها" else "رده‌بندی گروه‌ها",
                                        subtitle = "${listGroups.size.toFaDigits()} گروه",
                                    )
                                }
                                itemsIndexed(
                                    items = listGroups,
                                    key = { _, group -> group.id },
                                ) { _, group ->
                                    val originalRank = rankById[group.id] ?: 0
                                    val joinStatus = if (group.id in memberGroupIds) TopGroupJoinStatus.MEMBER
                                    else requestStatuses[group.id] ?: TopGroupJoinStatus.NONE
                                    ModernGroupRowCard(
                                        group = group,
                                        rankIndex = originalRank,
                                        joinStatus = joinStatus,
                                        isDark = isDark,
                                        onClick = { handleGroupClick(group, originalRank) },
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                                    )
                                }
                            }

                            item(key = "scoring_note") {
                                ScoringHintCard(
                                    isDark = isDark,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedGroupSheet?.let { (group, rankIndex) ->
        val currentStatus = if (group.id in memberGroupIds) TopGroupJoinStatus.MEMBER
        else requestStatuses[group.id] ?: TopGroupJoinStatus.NONE
        GroupPreviewBottomSheet(
            group = group,
            rankIndex = rankIndex,
            initialStatus = currentStatus,
            isDark = isDark,
            onDismiss = { selectedGroupSheet = null },
            onRequestJoin = { note ->
                onRequestJoinGroup(group.id, note).onSuccess { newStatus ->
                    requestStatuses = requestStatuses + (group.id to newStatus)
                }
            },
            onCancelRequest = {
                onCancelJoinRequest(group.id).onSuccess {
                    requestStatuses = requestStatuses - group.id
                }
            },
            onOpenGroupChat = { conversationId, title ->
                selectedGroupSheet = null
                onOpenGroupChat(conversationId, title)
            },
        )
    }

    if (showInviteLinkSheet) {
        InviteCodeBottomSheet(
            isDark = isDark,
            onDismiss = { showInviteLinkSheet = false },
            onPreviewInvite = onPreviewInvite,
            onJoinByInvite = onJoinByInvite,
            onOpenGroupChat = { conversationId, title ->
                showInviteLinkSheet = false
                onOpenGroupChat(conversationId, title)
            },
        )
    }
}

@Composable
private fun ModernGroupsHeroCard(
    groupCount: Int,
    totalMembers: Int,
    isDark: Boolean,
    onCreateGroup: () -> Unit,
    onJoinWithLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.vistaColors.viuBlue
    val surfaceColor = MaterialTheme.colorScheme.surface
    val ambientBrush = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = if (isDark) 0.17f else 0.10f),
            GoldAccent.copy(alpha = if (isDark) 0.08f else 0.05f),
            Color.Transparent,
        ),
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = surfaceColor,
        border = BorderStroke(
            width = 0.9.dp,
            color = if (isDark) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(ambientBrush)
                .padding(18.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = GoldAccent.copy(alpha = if (isDark) 0.16f else 0.14f),
                        border = BorderStroke(0.75.dp, GoldAccent.copy(alpha = 0.35f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = GoldAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "رقابت محبوب‌ترین‌ها",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = if (isDark) GoldAccent else Color(0xFFB47800),
                                ),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(accent.copy(alpha = if (isDark) 0.18f else 0.12f), RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "جمع‌های فعال ویستا را کشف کن",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                        letterSpacing = (-0.3).sp,
                    ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "گروه خود را بسازید و با جذب اعضای فعال و ویژه به صدر جدول برسید.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = VistaFontFamily,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.vistaColors.contentSecondary,
                        lineHeight = 19.sp,
                    ),
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    HeroStatPill(
                        icon = Icons.Rounded.Groups,
                        text = "${groupCount.toFaDigits()} گروه",
                        isDark = isDark,
                    )
                    HeroStatPill(
                        icon = Icons.Rounded.People,
                        text = "${totalMembers.toFaDigits()} عضو فعال",
                        isDark = isDark,
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onCreateGroup,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = MaterialTheme.vistaColors.onViuBlue,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GroupAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ساخت گروه",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                            ),
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        onClick = onJoinWithLink,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) Color.White.copy(alpha = 0.14f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            containerColor = if (isDark) Color.White.copy(alpha = 0.04f) else Color.Transparent,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).height(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "کد دعوت",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    isDark: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isDark) Color.White.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.vistaColors.contentSecondary,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

@Composable
private fun ModernSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.vistaColors.contentSecondary,
                modifier = Modifier.size(19.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = VistaFontFamily,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 13.5.sp,
                ),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.vistaColors.viuBlue),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = "جستجوی نام گروه...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = VistaFontFamily,
                                color = MaterialTheme.vistaColors.contentSecondary.copy(alpha = 0.72f),
                                fontSize = 13.5.sp,
                            ),
                        )
                    }
                    innerTextField()
                },
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(22.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Clear,
                        contentDescription = "پاک کردن",
                        tint = MaterialTheme.vistaColors.contentSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupFilterRow(
    selected: GroupFilter,
    onSelect: (GroupFilter) -> Unit,
    isDark: Boolean,
) {
    val accent = MaterialTheme.vistaColors.viuBlue
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(GroupFilter.entries) { _, filter ->
            val isSelected = selected == filter
            val icon = when (filter) {
                GroupFilter.ALL -> null
                GroupFilter.TOP_SCORE -> Icons.Rounded.Whatshot
                GroupFilter.VERIFIED_PREMIUM -> Icons.Rounded.WorkspacePremium
            }
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .vistaGroupPress { onSelect(filter) },
                shape = CircleShape,
                color = if (isSelected) {
                    accent.copy(alpha = if (isDark) 0.20f else 0.13f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isSelected) 1.dp else 0.75.dp,
                    color = if (isSelected) {
                        accent.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) accent else MaterialTheme.vistaColors.contentSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = filter.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = VistaFontFamily,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ListSectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground,
            ),
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = VistaFontFamily,
                fontSize = 11.5.sp,
                color = MaterialTheme.vistaColors.contentSecondary,
            ),
        )
    }
}

@Composable
private fun TopThreePodium(
    groups: List<TopGroup>,
    memberGroupIds: Set<String>,
    requestStatuses: Map<String, TopGroupJoinStatus>,
    isDark: Boolean,
    onGroupClick: (TopGroup, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    fun statusFor(group: TopGroup): TopGroupJoinStatus =
        if (group.id in memberGroupIds) TopGroupJoinStatus.MEMBER
        else requestStatuses[group.id] ?: TopGroupJoinStatus.NONE

    // Visual order in RTL: #2 (right), #1 (center elevated), #3 (left)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        PodiumTile(
            group = groups[1],
            rankIndex = 1,
            joinStatus = statusFor(groups[1]),
            isDark = isDark,
            avatarSize = 54.dp,
            onClick = { onGroupClick(groups[1], 1) },
            modifier = Modifier.weight(1f),
        )
        PodiumTile(
            group = groups[0],
            rankIndex = 0,
            joinStatus = statusFor(groups[0]),
            isDark = isDark,
            avatarSize = 66.dp,
            onClick = { onGroupClick(groups[0], 0) },
            modifier = Modifier.weight(1.12f),
        )
        PodiumTile(
            group = groups[2],
            rankIndex = 2,
            joinStatus = statusFor(groups[2]),
            isDark = isDark,
            avatarSize = 50.dp,
            onClick = { onGroupClick(groups[2], 2) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PodiumTile(
    group: TopGroup,
    rankIndex: Int,
    joinStatus: TopGroupJoinStatus,
    isDark: Boolean,
    avatarSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isFirst = rankIndex == 0
    val medal = rankColorFor(rankIndex, MaterialTheme.vistaColors.contentSecondary)
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .vistaGroupPress(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isFirst) 1.25.dp else 0.85.dp,
            color = medal.copy(alpha = if (isFirst) 0.55f else 0.30f),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            medal.copy(alpha = if (isDark) (if (isFirst) 0.14f else 0.08f) else (if (isFirst) 0.10f else 0.05f)),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(horizontal = 8.dp, vertical = if (isFirst) 16.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(contentAlignment = Alignment.BottomCenter) {
                Box(
                    modifier = Modifier
                        .size(avatarSize + 6.dp)
                        .border(2.dp, medal, CircleShape)
                        .padding(3.dp),
                ) {
                    GroupAvatar(
                        id = group.id,
                        name = group.name,
                        imageUrl = group.image,
                        size = avatarSize,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = medal,
                    modifier = Modifier.padding(top = avatarSize - 4.dp),
                ) {
                    Text(
                        text = (rankIndex + 1).toFaDigits(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            color = Color(0xFF1A1405),
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = group.name.ifBlank { "گروه بدون نام" },
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isFirst) 13.sp else 11.5.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = group.score.toFaDigits(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isDark) GoldAccent else Color(0xFFB47800),
                    ),
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = when (joinStatus) {
                    TopGroupJoinStatus.MEMBER -> "عضو هستید"
                    TopGroupJoinStatus.PENDING -> "در انتظار تأیید"
                    else -> "${group.memberCount.toFaDigits()} عضو"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontSize = 10.5.sp,
                    color = when (joinStatus) {
                        TopGroupJoinStatus.MEMBER -> MaterialTheme.vistaColors.success
                        TopGroupJoinStatus.PENDING -> if (isDark) GoldAccent else Color(0xFFB47800)
                        else -> MaterialTheme.vistaColors.contentSecondary
                    },
                    fontWeight = if (joinStatus == TopGroupJoinStatus.MEMBER || joinStatus == TopGroupJoinStatus.PENDING) {
                        FontWeight.SemiBold
                    } else FontWeight.Normal,
                ),
            )
        }
    }
}

@Composable
private fun ModernGroupRowCard(
    group: TopGroup,
    rankIndex: Int,
    joinStatus: TopGroupJoinStatus,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTop3 = rankIndex < 3
    val rankColor = rankColorFor(rankIndex, MaterialTheme.vistaColors.contentSecondary)
    val accent = MaterialTheme.vistaColors.viuBlue

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .vistaGroupPress(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isTop3) 1.dp else 0.75.dp,
            color = if (isTop3) {
                rankColor.copy(alpha = if (isDark) 0.42f else 0.36f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isTop3) {
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                rankColor.copy(alpha = if (isDark) 0.08f else 0.05f),
                            ),
                        )
                    } else {
                        SolidColor(Color.Transparent)
                    },
                )
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Rank pill
            Box(
                modifier = Modifier
                    .width(34.dp)
                    .height(34.dp)
                    .background(
                        color = if (isTop3) rankColor.copy(alpha = if (isDark) 0.16f else 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = (rankIndex + 1).toFaDigits(),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isTop3) 15.sp else 13.5.sp,
                        color = if (isTop3) {
                            if (isDark) rankColor else rankColor.copy(alpha = 0.95f)
                        } else {
                            MaterialTheme.vistaColors.contentSecondary
                        },
                    ),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Avatar with safe fallback & top-3 ring
            Box(
                modifier = if (isTop3) {
                    Modifier
                        .size(54.dp)
                        .border(1.75.dp, rankColor.copy(alpha = 0.75f), CircleShape)
                        .padding(2.dp)
                } else {
                    Modifier.size(50.dp)
                },
                contentAlignment = Alignment.Center,
            ) {
                GroupAvatar(
                    id = group.id,
                    name = group.name,
                    imageUrl = group.image,
                    size = 50.dp,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Name & Stats
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.name.ifBlank { "گروه بدون نام" },
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CompactStatTag(
                        icon = Icons.Rounded.People,
                        text = "${group.memberCount.toFaDigits()} عضو",
                        tint = MaterialTheme.vistaColors.contentSecondary,
                    )
                    CompactStatTag(
                        icon = Icons.Rounded.Star,
                        text = group.score.toFaDigits(),
                        tint = if (isDark) GoldAccent else Color(0xFFB47800),
                        bold = true,
                    )
                    if (group.verifiedCount > 0) {
                        CompactStatTag(
                            icon = Icons.Rounded.Verified,
                            text = group.verifiedCount.toFaDigits(),
                            tint = VerifiedBlue,
                        )
                    }
                    if (group.premiumCount > 0) {
                        CompactStatTag(
                            icon = Icons.Rounded.WorkspacePremium,
                            text = group.premiumCount.toFaDigits(),
                            tint = accent,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Action indicator
            val pillLabel = when (joinStatus) {
                TopGroupJoinStatus.MEMBER -> "باز کردن"
                TopGroupJoinStatus.PENDING -> "در انتظار"
                TopGroupJoinStatus.REJECTED -> "درخواست مجدد"
                TopGroupJoinStatus.NONE -> "درخواست"
            }
            val pillColor = when (joinStatus) {
                TopGroupJoinStatus.MEMBER -> MaterialTheme.vistaColors.success
                TopGroupJoinStatus.PENDING -> if (isDark) GoldAccent else Color(0xFFB47800)
                else -> accent
            }
            Surface(
                shape = CircleShape,
                color = pillColor.copy(alpha = if (isDark) 0.16f else 0.11f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (joinStatus == TopGroupJoinStatus.PENDING) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassTop,
                            contentDescription = null,
                            tint = pillColor,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = VistaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = pillColor,
                        ),
                    )
                    if (joinStatus != TopGroupJoinStatus.PENDING) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = null,
                            tint = pillColor,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactStatTag(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
    bold: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = VistaFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp,
                color = tint,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun GroupAvatar(
    id: String,
    name: String,
    imageUrl: String?,
    size: Dp,
    modifier: Modifier = Modifier,
) {
    val gradientColors = remember(id, name) {
        val seed = (id + name).hashCode().absoluteValue
        AvatarGradients[seed % AvatarGradients.size]
    }
    val initial = remember(name) {
        name.trim().firstOrNull()?.uppercaseChar()?.toString().orEmpty()
    }

    val fallbackContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradientColors), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (initial.isNotBlank()) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (size.value * 0.40f).sp,
                        color = Color.White,
                    ),
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Groups,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.48f),
                )
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (!imageUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = imageUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { fallbackContent() },
                error = { fallbackContent() },
            )
        } else {
            fallbackContent()
        }
    }
}

@Composable
private fun ScoringHintCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.9f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.vistaColors.viuBlue,
                modifier = Modifier.size(18.dp).padding(top = 1.dp),
            )
            Text(
                text = "رتبه‌بندی هر ۱۰ دقیقه بر اساس تعداد اعضا، مدیران، کاربران ویژه (×۵) و کاربران تأییدشده (×۱۰) به‌روزرسانی می‌شود.",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = VistaFontFamily,
                    fontSize = 11.5.sp,
                    color = MaterialTheme.vistaColors.contentSecondary,
                    lineHeight = 18.sp,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupPreviewBottomSheet(
    group: TopGroup,
    rankIndex: Int,
    initialStatus: TopGroupJoinStatus,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onRequestJoin: suspend (message: String) -> Result<TopGroupJoinStatus>,
    onCancelRequest: suspend () -> Result<Unit>,
    onOpenGroupChat: (conversationId: String, title: String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.vistaColors.viuBlue
    val rankColor = rankColorFor(rankIndex, MaterialTheme.vistaColors.contentSecondary)

    var status by remember(group.id, initialStatus) { mutableStateOf(initialStatus) }
    var requestNote by remember(group.id) { mutableStateOf("") }
    var isSubmitting by remember(group.id) { mutableStateOf(false) }
    var errorMessage by remember(group.id) { mutableStateOf<String?>(null) }

    val effectiveName = group.name.ifBlank { "گروه" }
    val effectiveMembers = group.memberCount
    val effectiveMaxMembers = group.maxMembers
    val effectiveIsFull = effectiveMaxMembers > 0 && effectiveMembers >= effectiveMaxMembers

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF14171D) else Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.BottomCenter) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .border(2.dp, rankColor.copy(alpha = 0.7f), CircleShape)
                            .padding(4.dp),
                    ) {
                        GroupAvatar(
                            id = group.id,
                            name = effectiveName,
                            imageUrl = group.image,
                            size = 76.dp,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (rankIndex < 3) rankColor else MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "رتبه ${(rankIndex + 1).toFaDigits()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = VistaFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.5.sp,
                                color = if (rankIndex < 3) Color(0xFF1A1405) else MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = effectiveName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 3-stat strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SheetStatBox(
                        label = "اعضا",
                        value = effectiveMembers.toFaDigits(),
                        icon = Icons.Rounded.People,
                        tint = accent,
                        isDark = isDark,
                        modifier = Modifier.weight(1f),
                    )
                    SheetStatBox(
                        label = "امتیاز",
                        value = group.score.toFaDigits(),
                        icon = Icons.Rounded.Star,
                        tint = GoldAccent,
                        isDark = isDark,
                        modifier = Modifier.weight(1f),
                    )
                    SheetStatBox(
                        label = "ویژه / تأیید",
                        value = (group.premiumCount + group.verifiedCount).toFaDigits(),
                        icon = Icons.Rounded.Verified,
                        tint = VerifiedBlue,
                        isDark = isDark,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (effectiveMaxMembers > 0) {
                    Spacer(modifier = Modifier.height(14.dp))
                    val ratio = (effectiveMembers.toFloat() / effectiveMaxMembers.toFloat()).coerceIn(0f, 1f)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "ظرفیت گروه",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = VistaFontFamily,
                                    color = MaterialTheme.vistaColors.contentSecondary,
                                ),
                            )
                            Text(
                                text = "${effectiveMembers.toFaDigits()} از ${effectiveMaxMembers.toFaDigits()} عضو",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (effectiveIsFull) MaterialTheme.colorScheme.error else accent,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = VistaFontFamily,
                                    color = MaterialTheme.colorScheme.error,
                                ),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                when (status) {
                    TopGroupJoinStatus.MEMBER -> {
                        Button(
                            onClick = { onOpenGroupChat(group.id, effectiveName) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.vistaColors.onViuBlue,
                            ),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ورود به گروه",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    TopGroupJoinStatus.PENDING -> {
                        StatusBanner(
                            icon = Icons.Rounded.HourglassTop,
                            text = "درخواست عضویت شما ثبت شده و در انتظار تأیید مدیران یا ناظران گروه است.",
                            color = if (isDark) GoldAccent else Color(0xFFB47800),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    isSubmitting = true
                                    errorMessage = null
                                    onCancelRequest()
                                        .onSuccess { status = TopGroupJoinStatus.NONE }
                                        .onFailure { err ->
                                            errorMessage = err.toSafeUserError("لغو درخواست انجام نشد")
                                        }
                                    isSubmitting = false
                                }
                            },
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            } else {
                                Text(
                                    text = "لغو درخواست عضویت",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }

                    TopGroupJoinStatus.NONE, TopGroupJoinStatus.REJECTED -> {
                        if (effectiveIsFull) {
                            StatusBanner(
                                icon = Icons.Rounded.Groups,
                                text = "ظرفیت این گروه در حال حاضر تکمیل شده است.",
                                color = MaterialTheme.colorScheme.error,
                            )
                        } else {
                            if (status == TopGroupJoinStatus.REJECTED) {
                                StatusBanner(
                                    icon = Icons.Rounded.Info,
                                    text = "درخواست قبلی شما توسط مدیران گروه رد شده است. در صورت تمایل می‌توانید دوباره درخواست ارسال کنید.",
                                    color = MaterialTheme.vistaColors.warning,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            } else {
                                StatusBanner(
                                    icon = Icons.Rounded.Info,
                                    text = "پس از ارسال درخواست، مدیران یا ناظران گروه آن را بررسی و تأیید می‌کنند.",
                                    color = accent,
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }

                            OutlinedTextField(
                                value = requestNote,
                                onValueChange = { if (it.length <= 200) requestNote = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                maxLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                placeholder = {
                                    Text(
                                        text = "یادداشت اختیاری برای مدیر گروه...",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = VistaFontFamily,
                                            color = MaterialTheme.vistaColors.contentSecondary.copy(alpha = 0.72f),
                                        ),
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                ),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    scope.launch {
                                        isSubmitting = true
                                        errorMessage = null
                                        onRequestJoin(requestNote.trim())
                                            .onSuccess { newStatus ->
                                                if (newStatus == TopGroupJoinStatus.MEMBER) {
                                                    onOpenGroupChat(group.id, effectiveName)
                                                } else {
                                                    status = newStatus
                                                }
                                            }
                                            .onFailure { err ->
                                                errorMessage = err.toSafeUserError("ارسال درخواست عضویت انجام نشد")
                                            }
                                        isSubmitting = false
                                    }
                                },
                                enabled = !isSubmitting,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = MaterialTheme.vistaColors.onViuBlue,
                                ),
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.vistaColors.onViuBlue,
                                    )
                                } else {
                                    Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (status == TopGroupJoinStatus.REJECTED) "ارسال مجدد درخواست" else "ارسال درخواست عضویت",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = VistaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                        ),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InviteCodeBottomSheet(
    isDark: Boolean,
    onDismiss: () -> Unit,
    onPreviewInvite: suspend (inviteCode: String) -> Result<TopGroupPreview>,
    onJoinByInvite: suspend (inviteCode: String) -> Result<Pair<String, String>>,
    onOpenGroupChat: (conversationId: String, title: String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = MaterialTheme.vistaColors.viuBlue

    var input by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<TopGroupPreview?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var isJoining by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val checkCode: () -> Unit = {
        val raw = input.trim()
        if (raw.isNotEmpty()) {
            scope.launch {
                isLoading = true
                errorMessage = null
                preview = null
                onPreviewInvite(raw)
                    .onSuccess { preview = it }
                    .onFailure { errorMessage = it.toSafeUserError("لینک یا کد دعوت معتبر نیست") }
                isLoading = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (isDark) Color(0xFF14171D) else Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "عضویت با لینک یا کد دعوت",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = VistaFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "لینک دعوت گروه (مثلاً vista://group/... یا کد دعوت) را وارد کنید.",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = VistaFontFamily,
                        color = MaterialTheme.vistaColors.contentSecondary,
                    ),
                )
                Spacer(modifier = Modifier.height(14.dp))

                InviteInputField(
                    value = input,
                    onValueChange = {
                        input = it
                        preview = null
                        errorMessage = null
                    },
                    onPaste = {
                        val pasted = clipboard.getText()?.text.orEmpty()
                        if (pasted.isNotBlank()) {
                            input = pasted
                            preview = null
                            errorMessage = null
                        }
                    },
                    onSubmit = checkCode,
                )

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = VistaFontFamily,
                            color = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                preview?.let { p ->
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) Color.White.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            GroupAvatar(
                                id = p.id,
                                name = p.name,
                                imageUrl = p.imageUrl,
                                size = 48.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = p.name,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (p.maxMembers > 0) {
                                        "${p.memberCount.toFaDigits()} از ${p.maxMembers.toFaDigits()} عضو"
                                    } else {
                                        "${p.memberCount.toFaDigits()} عضو"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = VistaFontFamily,
                                        color = MaterialTheme.vistaColors.contentSecondary,
                                    ),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                val currentPreview = preview
                when {
                    currentPreview == null -> {
                        Button(
                            onClick = checkCode,
                            enabled = input.trim().isNotEmpty() && !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.vistaColors.onViuBlue,
                            ),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.vistaColors.onViuBlue,
                                )
                            } else {
                                Text(
                                    text = "بررسی گروه",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }

                    currentPreview.isMember -> {
                        Button(
                            onClick = { onOpenGroupChat(currentPreview.id, currentPreview.name) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.vistaColors.onViuBlue,
                            ),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            Text(
                                text = "ورود به گروه",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = VistaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                        }
                    }

                    !currentPreview.inviteEnabled -> {
                        StatusBanner(
                            icon = Icons.Rounded.Lock,
                            text = "لینک دعوت این گروه غیرفعال است.",
                            color = MaterialTheme.vistaColors.warning,
                        )
                    }

                    currentPreview.isFull -> {
                        StatusBanner(
                            icon = Icons.Rounded.Groups,
                            text = "ظرفیت این گروه تکمیل است.",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    else -> {
                        Button(
                            onClick = {
                                scope.launch {
                                    isJoining = true
                                    errorMessage = null
                                    onJoinByInvite(input.trim())
                                        .onSuccess { (conversationId, title) ->
                                            onOpenGroupChat(
                                                conversationId,
                                                title.ifBlank { currentPreview.name },
                                            )
                                        }
                                        .onFailure { errorMessage = it.toSafeUserError("عضویت در گروه انجام نشد") }
                                    isJoining = false
                                }
                            },
                            enabled = !isJoining,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = MaterialTheme.vistaColors.onViuBlue,
                            ),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) {
                            if (isJoining) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.vistaColors.onViuBlue,
                                )
                            } else {
                                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "عضویت در گروه",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = VistaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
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
private fun InviteInputField(
    value: String,
    onValueChange: (String) -> Unit,
    onPaste: () -> Unit,
    onSubmit: () -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        placeholder = {
            Text(
                text = "کد یا لینک دعوت...",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = VistaFontFamily,
                    color = MaterialTheme.vistaColors.contentSecondary.copy(alpha = 0.7f),
                ),
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "پاک کردن", modifier = Modifier.size(18.dp))
                }
            } else {
                IconButton(onClick = onPaste) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "جای‌گذاری",
                        tint = MaterialTheme.vistaColors.viuBlue,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.vistaColors.viuBlue,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}

@Composable
private fun SheetStatBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color.White.copy(alpha = 0.05f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = VistaFontFamily,
                    fontSize = 10.5.sp,
                    color = MaterialTheme.vistaColors.contentSecondary,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.11f),
        border = BorderStroke(0.75.dp, color.copy(alpha = 0.28f)),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = VistaFontFamily,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp,
                ),
            )
        }
    }
}

@Composable
private fun TopGroupsLoadingSkeleton(
    topPadding: Dp,
    bottomPadding: Dp,
) {
    val brush = rememberVistaShimmerBrush()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        userScrollEnabled = false,
        contentPadding = PaddingValues(
            top = topPadding + 14.dp,
            bottom = bottomPadding + 24.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(brush),
            )
        }
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(brush),
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .width(92.dp)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(brush),
                    )
                }
            }
        }
        itemsIndexed(List(4) { it }) { _, _ ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(brush),
            )
        }
    }
}

@Composable
private fun EmptyTopGroupsState(
    onCreateGroup: () -> Unit,
    onOpenInvite: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        VistaViuStateIllustration(
            kind = VistaViuStateKind.SearchEmpty,
            size = 148.dp,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "هنوز گروه عمومی‌ای ثبت نشده",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "اولین گروه محبوب ویستا را بسازید یا با کد دعوت وارد شوید.",
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = VistaFontFamily,
                color = MaterialTheme.vistaColors.contentSecondary,
                textAlign = TextAlign.Center,
            ),
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onCreateGroup,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.vistaColors.viuBlue,
                    contentColor = MaterialTheme.vistaColors.onViuBlue,
                ),
            ) {
                Icon(Icons.Rounded.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ساخت گروه", style = MaterialTheme.typography.labelLarge.copy(fontFamily = VistaFontFamily))
            }
            OutlinedButton(
                onClick = onOpenInvite,
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("کد دعوت", style = MaterialTheme.typography.labelLarge.copy(fontFamily = VistaFontFamily))
            }
        }
    }
}

@Composable
private fun ErrorTopGroupsState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        VistaViuStateIllustration(
            kind = inferVistaViuStateKind(message, isError = true),
            size = 148.dp,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "خطا در دریافت لیست گروه‌ها",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = VistaFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            ),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = VistaFontFamily,
                color = MaterialTheme.vistaColors.contentSecondary,
                textAlign = TextAlign.Center,
            ),
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.vistaColors.viuBlue,
                contentColor = MaterialTheme.vistaColors.onViuBlue,
            ),
        ) {
            Text(
                text = "تلاش مجدد",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = VistaFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}
