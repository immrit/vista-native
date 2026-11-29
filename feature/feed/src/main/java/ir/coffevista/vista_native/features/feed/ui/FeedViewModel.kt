package ir.coffevista.vista_native.features.feed.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.feed.data.BehaviorEventDto
import ir.coffevista.vista_native.features.feed.data.FeedAppendResult
import ir.coffevista.vista_native.features.feed.data.FeedKind
import ir.coffevista.vista_native.features.feed.data.FeedPost
import ir.coffevista.vista_native.features.feed.data.FeedRepository
import ir.coffevista.vista_native.features.feed.data.FeedSnapshot
import ir.coffevista.vista_native.features.feed.data.FeedTab
import ir.coffevista.vista_native.features.feed.data.NotificationRepository
import ir.coffevista.vista_native.core.network.SystemGateMonitor
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import ir.coffevista.vista_native.core.database.profile.OwnProfileDao
import ir.coffevista.vista_native.core.database.profile.OwnProfileEntity
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FeedViewModel @Inject constructor(
    private val feedRepository: FeedRepository,
    private val storyRepository: ir.coffevista.vista_native.features.stories.data.StoryRepository,
    private val notificationRepository: NotificationRepository,
    private val authStateProvider: AuthenticationStateProvider,
    private val ownProfileDao: OwnProfileDao? = null,
    private val postUploadManager: ir.coffevista.vista_native.features.feed.data.PostUploadManager? = null,
    private val storyUploadManager: ir.coffevista.vista_native.features.stories.data.StoryUploadManager? = null,
    private val feedApi: ir.coffevista.vista_native.features.feed.data.FeedApi? = null,
    private val settingsStore: ir.coffevista.vista_native.core.datastore.SettingsPreferenceStore? = null,
) : ViewModel() {

    // Test constructor
    constructor(
        feedRepository: FeedRepository,
        storyRepository: ir.coffevista.vista_native.features.stories.data.StoryRepository,
        authStateProvider: AuthenticationStateProvider,
        settingsStore: ir.coffevista.vista_native.core.datastore.SettingsPreferenceStore? = null,
    ) : this(
        feedRepository = feedRepository,
        storyRepository = storyRepository,
        notificationRepository = object : NotificationRepository {
            override val notifications = MutableStateFlow<List<ir.coffevista.vista_native.features.feed.data.VistaNotification>>(emptyList())
            override val isLoading = MutableStateFlow(false)
            override val hasMore = MutableStateFlow(false)
            override val unreadCount = flowOf(0)
            override val unreadCountsByFilter = flowOf(emptyMap<String, Int>())
            override suspend fun refresh() = Unit
            override suspend fun fetchMore() = Unit
            override suspend fun markAllAsRead() = Unit
            override suspend fun markAsRead(notificationId: String) = Unit
            override suspend fun markAsRead(notificationIds: List<String>) = Unit
            override suspend fun deleteAll() = Unit
            override suspend fun deleteNotification(notificationId: String) = Unit
            override suspend fun respondToFollowRequest(
                requesterId: String,
                accept: Boolean,
                notificationId: String?,
            ) = ir.coffevista.vista_native.features.feed.data.FollowRequestActionResult(
                state = ir.coffevista.vista_native.features.feed.data.FollowRequestActionState.Success,
                message = "",
            )
        },
        authStateProvider = authStateProvider,
        ownProfileDao = null,
        settingsStore = settingsStore,
    )

    val activeStoryUsers = storyRepository.activeStoryUsers
    val postUploadState: StateFlow<ir.coffevista.vista_native.features.feed.data.PostUploadState> =
        postUploadManager?.uploadState ?: MutableStateFlow(ir.coffevista.vista_native.features.feed.data.PostUploadState())
    val storyUploadState: StateFlow<ir.coffevista.vista_native.features.stories.data.StoryUploadState> =
        storyUploadManager?.uploadState ?: MutableStateFlow(ir.coffevista.vista_native.features.stories.data.StoryUploadState())

    private val _postAiState = MutableStateFlow(PostAiUiState())
    val postAiState: StateFlow<PostAiUiState> = _postAiState.asStateFlow()

    fun requestPostAnalysis(post: FeedPost, mode: String = "explain") {
        _postAiState.value = PostAiUiState(
            post = post,
            mode = mode,
            isLoading = true,
        )
        viewModelScope.launch {
            feedRepository.analyzePost(post.id, mode)
                .onSuccess { dto ->
                    _postAiState.update { current ->
                        if (current.post?.id == post.id && current.mode == mode) {
                            current.copy(isLoading = false, result = dto, error = null)
                        } else {
                            current
                        }
                    }
                }
                .onFailure { err ->
                    _postAiState.update { current ->
                        if (current.post?.id == post.id && current.mode == mode) {
                            current.copy(
                                isLoading = false,
                                error = err.message ?: "تحلیل هوشمند پست با خطا مواجه شد",
                            )
                        } else {
                            current
                        }
                    }
                }
        }
    }

    fun dismissPostAnalysis() {
        _postAiState.value = PostAiUiState()
    }

    fun retryPostUpload() {
        postUploadManager?.retry()
    }

    fun cancelPostUpload() {
        postUploadManager?.cancel()
    }

    fun dismissPostUpload() {
        postUploadManager?.dismiss()
    }

    fun markPostUploadBannerDisplayed(workId: String?) {
        postUploadManager?.markBannerDisplayed(workId)
    }

    fun retryStoryUpload() {
        storyUploadManager?.retry()
    }

    fun cancelStoryUpload() {
        storyUploadManager?.cancel()
    }

    fun dismissStoryUpload() {
        storyUploadManager?.dismiss()
    }

    val unreadNotificationCount: StateFlow<Int> = notificationRepository.unreadCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = 0,
    )

    private val _uiState = MutableStateFlow<FeedUiState>(FeedUiState.Loading)
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private val _selectedKind = MutableStateFlow(FeedKind.Explore)
    val selectedKind: StateFlow<FeedKind> = _selectedKind.asStateFlow()

    private val _selectedTabId = MutableStateFlow(FeedTab.Defaults.ForYou.id)
    val selectedTabId: StateFlow<String> = _selectedTabId.asStateFlow()

    private val _tabStates = MutableStateFlow<Map<String, FeedUiState>>(emptyMap())
    val tabStates: StateFlow<Map<String, FeedUiState>> = _tabStates.asStateFlow()

    private val _remoteTopics = MutableStateFlow<List<FeedTab>>(emptyList())

    private val _hasNewPostsBanner = MutableStateFlow(false)
    val hasNewPostsBanner: StateFlow<Boolean> = _hasNewPostsBanner.asStateFlow()

    private val _viewerUserId = MutableStateFlow<String?>(null)
    val viewerUserId: StateFlow<String?> = _viewerUserId.asStateFlow()

    val settingsPreferences: StateFlow<ir.coffevista.vista_native.core.datastore.SettingsPreferences> =
        settingsStore?.preferences?.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ir.coffevista.vista_native.core.datastore.SettingsPreferences(),
        ) ?: MutableStateFlow(ir.coffevista.vista_native.core.datastore.SettingsPreferences())

    val availableTopics: StateFlow<List<FeedTab>> = combine(
        SystemGateMonitor.remoteConfig,
        _remoteTopics,
        settingsPreferences,
    ) { remoteCfg, endpointTopics, prefs ->
        buildAvailableTopics(remoteCfg, endpointTopics, prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = FeedTab.Defaults.All,
    )

    val visibleTabs: StateFlow<List<FeedTab>> = combine(
        availableTopics,
        settingsPreferences,
    ) { allTopics, prefs ->
        resolveVisibleTabs(allTopics, prefs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = FeedTab.Defaults.All.filter { it.pinnedByDefault },
    )

    fun toggleFollowAuthor(authorUserId: String) {
        if (authorUserId.isBlank()) return
        val currentViewer = _viewerUserId.value
        if (currentViewer != null && authorUserId.equals(currentViewer, ignoreCase = true)) return

        viewModelScope.launch {
            feedRepository.updateAuthorFollowStatus(authorUserId, "following")
            if (feedApi != null) {
                runCatching {
                    feedApi.follow(ir.coffevista.vista_native.features.feed.data.FollowActionRequestDto(authorUserId))
                }.onFailure {
                    feedRepository.updateAuthorFollowStatus(authorUserId, "none")
                }
            }
        }
    }

    val ownProfile: StateFlow<OwnProfileEntity?> = _viewerUserId
        .flatMapLatest { userId ->
            if (userId != null && ownProfileDao != null) {
                ownProfileDao.getOwnProfile(userId)
            } else {
                flowOf(null)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    private var currentUserId: String? = null
    private val tabJobs = mutableMapOf<String, Job>()
    private val tabInitialRefreshPending = mutableMapOf<String, Boolean>()
    private var lastNotificationRefreshAtMillis: Long = 0L
    private var isScrolledDown: Boolean = false

    init {
        viewModelScope.launch {
            launch { storyRepository.refreshActiveStories() }
            launch { refreshNotificationsNow() }
            launch {
                val remote = feedRepository.fetchRemoteFeedTopics()
                if (remote.isNotEmpty()) {
                    _remoteTopics.value = remote
                }
            }
            launch {
                ir.coffevista.vista_native.core.common.NotificationRuntimeCoordinator.socialPushArrivals.collectLatest {
                    refreshNotificationsIfStale(minIntervalMillis = 3_000L)
                }
            }
            authStateProvider.state.collectLatest { authState ->
                if (authState is AuthenticationState.SignedIn) {
                    val userId = authState.context.userId
                    if (currentUserId != userId) {
                        cancelAllTabJobs()
                        _tabStates.value = emptyMap()
                        currentUserId = userId
                    }
                    _viewerUserId.value = userId
                    ensureTabLoaded(_selectedTabId.value)
                    launch { refreshNotificationsIfStale(minIntervalMillis = 10_000L) }
                } else {
                    cancelAllTabJobs()
                    currentUserId = null
                    _viewerUserId.value = null
                    _tabStates.value = emptyMap()
                    _hasNewPostsBanner.value = false
                    _uiState.value = FeedUiState.Content(
                        posts = emptyList(),
                        hasMore = true,
                    )
                }
            }
        }
    }

    private fun cancelAllTabJobs() {
        tabJobs.values.forEach { it.cancel() }
        tabJobs.clear()
        tabInitialRefreshPending.clear()
    }

    private fun buildAvailableTopics(
        remoteConfig: ir.coffevista.vista_native.core.network.RemoteConfigSnapshot?,
        endpointTopics: List<FeedTab>,
        prefs: ir.coffevista.vista_native.core.datastore.SettingsPreferences,
    ): List<FeedTab> {
        val base = when {
            endpointTopics.isNotEmpty() -> endpointTopics
            remoteConfig?.feedTopics?.isNotEmpty() == true -> {
                remoteConfig.feedTopics
                    .filter { it.enabled }
                    .sortedBy { it.sortOrder }
                    .map { t ->
                        FeedTab(
                            id = t.key,
                            title = t.title.ifBlank { t.key },
                            icon = t.icon,
                            kind = t.kind.ifBlank { "topic" },
                            mediaType = t.mediaType,
                            tags = t.tags,
                            pinnedByDefault = t.pinnedByDefault,
                            accentHex = t.accentHex,
                            sortOrder = t.sortOrder,
                            badgeText = t.badgeText,
                            isChallenge = t.isChallenge,
                            startsAt = t.startsAt,
                            endsAt = t.endsAt,
                            aiDescription = t.aiDescription,
                            aiBoost = t.aiBoost,
                            autoSortLocked = t.autoSortLocked,
                        )
                    }
            }
            else -> FeedTab.Defaults.All
        }
        val orderedBase = if (prefs.aiAutoSortFeedTabs) {
            base
        } else {
            val core = listOfNotNull(
                base.firstOrNull { it.id == FeedTab.Defaults.ForYou.id },
                base.firstOrNull { it.id == FeedTab.Defaults.Following.id },
            )
            val rest = base
                .filter { it.id != FeedTab.Defaults.ForYou.id && it.id != FeedTab.Defaults.Following.id }
                .sortedWith(compareByDescending<FeedTab> { it.autoSortLocked }.thenBy { it.sortOrder })
            core + rest
        }
        val copy = remoteConfig?.copyOverrides
        val withCopy = orderedBase.map { tab ->
            when {
                tab.id == FeedTab.Defaults.ForYou.id && !copy?.feedForYouTab.isNullOrBlank() ->
                    tab.copy(title = copy!!.feedForYouTab.trim())
                tab.id == FeedTab.Defaults.Following.id && !copy?.feedFollowingTab.isNullOrBlank() ->
                    tab.copy(title = copy!!.feedFollowingTab.trim())
                else -> tab
            }
        }
        val baseIds = withCopy.mapTo(mutableSetOf()) { it.id }
        val customTags = prefs.pinnedFeedTopics
            .asSequence()
            .filter { it.startsWith("tag:") && it !in baseIds }
            .distinct()
            .map { key ->
                val cleanTag = key.removePrefix("tag:").trim().removePrefix("#")
                FeedTab(
                    id = key,
                    title = "#$cleanTag",
                    icon = "tag",
                    kind = "tag",
                    tags = listOf(cleanTag),
                    pinnedByDefault = true,
                    accentHex = "#38BDF8",
                    isCustom = true,
                )
            }
            .toList()
        return withCopy + customTags
    }

    private fun resolveVisibleTabs(
        allTopics: List<FeedTab>,
        prefs: ir.coffevista.vista_native.core.datastore.SettingsPreferences,
    ): List<FeedTab> {
        val core = listOfNotNull(
            allTopics.firstOrNull { it.id == FeedTab.Defaults.ForYou.id },
            allTopics.firstOrNull { it.id == FeedTab.Defaults.Following.id },
        )
        val nonCore = allTopics.filter {
            it.id != FeedTab.Defaults.ForYou.id && it.id != FeedTab.Defaults.Following.id
        }
        if (!prefs.feedTopicsCustomized) {
            return core + nonCore.filter { it.pinnedByDefault }
        }
        val byId = nonCore.associateBy { it.id }
        val pinnedNonCore = prefs.pinnedFeedTopics.mapNotNull { byId[it] }
        return core + pinnedNonCore
    }

    private fun resolveTabById(tabId: String): FeedTab {
        availableTopics.value.firstOrNull { it.id == tabId }?.let { return it }
        FeedTab.Defaults.All.firstOrNull { it.id == tabId }?.let { return it }
        if (tabId.startsWith("tag:")) {
            val clean = tabId.removePrefix("tag:").trim().removePrefix("#")
            return FeedTab(
                id = tabId,
                title = "#$clean",
                icon = "tag",
                kind = "tag",
                tags = listOf(clean),
                pinnedByDefault = true,
                accentHex = "#38BDF8",
                isCustom = true,
            )
        }
        return if (tabId == FeedTab.Defaults.Following.id) FeedTab.Defaults.Following else FeedTab.Defaults.ForYou
    }

    private fun updateTabUiState(tabId: String, state: FeedUiState) {
        _tabStates.update { current -> current + (tabId to state) }
        if (_selectedTabId.value == tabId) {
            _uiState.value = state
        }
    }

    fun selectKind(kind: FeedKind) {
        val tabId = if (kind == FeedKind.Following) {
            FeedTab.Defaults.Following.id
        } else {
            FeedTab.Defaults.ForYou.id
        }
        selectTab(tabId)
    }

    fun selectTab(tabId: String) {
        val tab = resolveTabById(tabId)
        val legacyKind = tab.toLegacyFeedKind()
        _selectedKind.value = legacyKind
        val tabChanged = _selectedTabId.value != tab.id
        if (tabChanged) {
            _selectedTabId.value = tab.id
            _hasNewPostsBanner.value = false
            _uiState.value = _tabStates.value[tab.id] ?: FeedUiState.Loading
            if (tab.id != FeedTab.Defaults.ForYou.id && tab.id != FeedTab.Defaults.Following.id) {
                trackBehavior(
                    eventType = "topic_tab_open",
                    targetType = "feed_topic",
                    targetId = tab.id,
                    tags = tab.tags,
                    sourceSurface = "feed",
                )
            }
        }
        ensureTabLoaded(tab.id)
    }

    fun ensureTabLoaded(tabId: String) {
        val userId = currentUserId ?: return
        val tab = resolveTabById(tabId)
        if (tab.id in tabJobs) {
            if (_selectedTabId.value == tab.id) {
                _uiState.value = _tabStates.value[tab.id] ?: FeedUiState.Loading
            }
            return
        }
        startTab(userId, tab)
    }

    private fun startTab(userId: String, tab: FeedTab) {
        tabJobs[tab.id]?.cancel()
        tabInitialRefreshPending[tab.id] = true
        updateTabUiState(tab.id, _tabStates.value[tab.id] ?: FeedUiState.Loading)
        tabJobs[tab.id] = viewModelScope.launch {
            coroutineScope {
                launch { observeTabFeed(userId, tab) }
                launch {
                    yield()
                    refreshFeedTabInternal(userId, tab)
                }
            }
        }
    }

    private suspend fun observeTabFeed(userId: String, tab: FeedTab) {
        feedRepository.observeFeedTab(userId, tab)
            .catch { error ->
                if (currentUserId == userId) {
                    updateTabUiState(
                        tab.id,
                        FeedUiState.Error(error.message ?: "خطا در خواندن فید"),
                    )
                }
            }
            .collectLatest { snapshot ->
                if (currentUserId == userId) applyTabSnapshot(tab.id, snapshot)
            }
    }

    private fun applyTabSnapshot(tabId: String, snapshot: FeedSnapshot) {
        val pending = tabInitialRefreshPending[tabId] == true
        when (val current = _tabStates.value[tabId] ?: FeedUiState.Loading) {
            FeedUiState.Loading -> {
                if (snapshot.posts.isNotEmpty() || !pending) {
                    updateTabUiState(
                        tabId,
                        FeedUiState.Content(
                            posts = snapshot.posts,
                            hasMore = snapshot.hasMore,
                        ),
                    )
                }
            }
            is FeedUiState.Content -> {
                val previousHead = current.posts.firstOrNull()?.id
                val nextHead = snapshot.posts.firstOrNull()?.id
                if (
                    tabId == _selectedTabId.value &&
                    isScrolledDown &&
                    previousHead != null &&
                    nextHead != null &&
                    previousHead != nextHead
                ) {
                    _hasNewPostsBanner.value = true
                }
                updateTabUiState(
                    tabId,
                    current.copy(
                        posts = snapshot.posts,
                        hasMore = snapshot.hasMore,
                    ),
                )
            }
            is FeedUiState.Error -> {
                if (snapshot.posts.isNotEmpty()) {
                    updateTabUiState(
                        tabId,
                        FeedUiState.Content(
                            posts = snapshot.posts,
                            isOffline = true,
                            isStale = true,
                            hasMore = snapshot.hasMore,
                            refreshError = current.message,
                        ),
                    )
                }
            }
        }
    }

    fun setScrolledPastTop(scrolledDown: Boolean) {
        isScrolledDown = scrolledDown
        if (!scrolledDown) {
            _hasNewPostsBanner.value = false
        }
    }

    fun dismissNewPostsBanner() {
        _hasNewPostsBanner.value = false
    }

    fun setAiAutoSortFeedTabs(enabled: Boolean) {
        val store = settingsStore ?: return
        viewModelScope.launch {
            store.update { prefs ->
                prefs.copy(aiAutoSortFeedTabs = enabled)
            }
        }
    }

    fun toggleTopicPinned(tabId: String) {
        if (tabId == FeedTab.Defaults.ForYou.id || tabId == FeedTab.Defaults.Following.id) return
        val store = settingsStore ?: return
        viewModelScope.launch {
            store.update { prefs ->
                val basePinned = if (prefs.feedTopicsCustomized) {
                    prefs.pinnedFeedTopics
                } else {
                    availableTopics.value
                        .filter {
                            it.pinnedByDefault &&
                                it.id != FeedTab.Defaults.ForYou.id &&
                                it.id != FeedTab.Defaults.Following.id
                        }
                        .map { it.id }
                }
                val nextPinned = if (tabId in basePinned) {
                    basePinned.filterNot { it == tabId }
                } else {
                    basePinned + tabId
                }
                prefs.copy(
                    pinnedFeedTopics = nextPinned,
                    feedTopicsCustomized = true,
                )
            }
            if (_selectedTabId.value == tabId && tabId !in visibleTabs.value.map { it.id }) {
                selectTab(FeedTab.Defaults.ForYou.id)
            }
        }
    }

    fun addCustomHashtagTopic(rawTag: String) {
        val clean = rawTag.trim().removePrefix("#").trim()
        if (clean.isEmpty()) return
        val key = "tag:$clean"
        val userId = currentUserId
        if (settingsStore != null) {
            viewModelScope.launch {
                settingsStore.update { prefs ->
                    val basePinned = if (prefs.feedTopicsCustomized) {
                        prefs.pinnedFeedTopics
                    } else {
                        availableTopics.value
                            .filter {
                                it.pinnedByDefault &&
                                    it.id != FeedTab.Defaults.ForYou.id &&
                                    it.id != FeedTab.Defaults.Following.id
                            }
                            .map { it.id }
                    }
                    val nextPinned = if (key in basePinned) basePinned else basePinned + key
                    prefs.copy(
                        pinnedFeedTopics = nextPinned,
                        feedTopicsCustomized = true,
                    )
                }
                selectTab(key)
            }
        } else {
            val customTab = resolveTabById(key)
            if (_remoteTopics.value.none { it.id == key }) {
                _remoteTopics.update { list ->
                    (list.ifEmpty { availableTopics.value }) + customTab
                }
            }
            if (userId != null) {
                selectTab(key)
            } else {
                _selectedTabId.value = key
            }
        }
    }

    fun movePinnedTopic(tabId: String, delta: Int) {
        if (tabId == FeedTab.Defaults.ForYou.id || tabId == FeedTab.Defaults.Following.id) return
        val store = settingsStore ?: return
        viewModelScope.launch {
            store.update { prefs ->
                val basePinned = (if (prefs.feedTopicsCustomized) {
                    prefs.pinnedFeedTopics
                } else {
                    availableTopics.value
                        .filter {
                            it.pinnedByDefault &&
                                it.id != FeedTab.Defaults.ForYou.id &&
                                it.id != FeedTab.Defaults.Following.id
                        }
                        .map { it.id }
                }).toMutableList()
                val idx = basePinned.indexOf(tabId)
                val target = idx + delta
                if (idx in basePinned.indices && target in basePinned.indices) {
                    val moved = basePinned.removeAt(idx)
                    basePinned.add(target, moved)
                }
                prefs.copy(
                    pinnedFeedTopics = basePinned,
                    feedTopicsCustomized = true,
                )
            }
        }
    }

    fun refreshNotificationsIfStale(minIntervalMillis: Long = 30_000L) {
        val now = System.currentTimeMillis()
        if (now - lastNotificationRefreshAtMillis < minIntervalMillis) return
        viewModelScope.launch {
            refreshNotificationsNow()
        }
    }

    private suspend fun refreshNotificationsNow() {
        lastNotificationRefreshAtMillis = System.currentTimeMillis()
        runCatching { notificationRepository.refresh() }
    }

    fun refresh() {
        refreshTab(_selectedTabId.value)
    }

    fun refreshTab(tabId: String) {
        val userId = currentUserId ?: return
        val tab = resolveTabById(tabId)
        val currentState = _tabStates.value[tab.id] ?: FeedUiState.Loading
        if (currentState is FeedUiState.Content) {
            if (currentState.isRefreshing) return
            updateTabUiState(
                tab.id,
                currentState.copy(
                    isRefreshing = true,
                    refreshError = null,
                ),
            )
        } else {
            updateTabUiState(tab.id, FeedUiState.Loading)
        }
        viewModelScope.launch {
            if (tab.id == FeedTab.Defaults.ForYou.id || tab.id == FeedTab.Defaults.Following.id) {
                launch { runCatching { storyRepository.refreshActiveStories() } }
                launch { runCatching { notificationRepository.refresh() } }
            }
            refreshFeedTabInternal(userId, tab)
        }
    }

    private suspend fun refreshFeedTabInternal(userId: String, tab: FeedTab) {
        try {
            val result = feedRepository.refreshFeedTab(userId, tab)
            if (currentUserId != userId) return
            tabInitialRefreshPending[tab.id] = false
            when (val current = _tabStates.value[tab.id] ?: FeedUiState.Loading) {
                FeedUiState.Loading -> {
                    updateTabUiState(
                        tab.id,
                        FeedUiState.Content(
                            posts = emptyList(),
                            hasMore = result.hasMore,
                        ),
                    )
                }
                is FeedUiState.Content -> {
                    updateTabUiState(
                        tab.id,
                        current.copy(
                            isRefreshing = false,
                            isOffline = false,
                            isStale = false,
                            hasMore = result.hasMore,
                            refreshError = null,
                        ),
                    )
                }
                is FeedUiState.Error -> Unit
            }
        } catch (error: Exception) {
            if (currentUserId != userId) return
            tabInitialRefreshPending[tab.id] = false
            val message = localizedFeedError(error)
            val current = _tabStates.value[tab.id]
            if (current is FeedUiState.Content && current.posts.isNotEmpty()) {
                updateTabUiState(
                    tab.id,
                    current.copy(
                        isRefreshing = false,
                        isOffline = true,
                        isStale = true,
                        refreshError = message,
                    ),
                )
            } else {
                updateTabUiState(tab.id, FeedUiState.Error(message))
            }
        }
    }

    private fun localizedFeedError(error: Throwable): String {
        val raw = error.message.orEmpty()
        return when {
            raw.contains("Unable to resolve host", ignoreCase = true) ||
                raw.contains("No address associated with hostname", ignoreCase = true) ->
                "اتصال اینترنت برقرار نیست؛ نسخه ذخیره‌شده نمایش داده می‌شود."
            raw.contains("timeout", ignoreCase = true) ->
                "زمان دریافت فید به پایان رسید. دوباره تلاش کنید."
            else -> "به‌روزرسانی فید ناموفق بود"
        }
    }

    fun loadMore() {
        loadMoreTab(_selectedTabId.value)
    }

    fun loadMoreTab(tabId: String) {
        val userId = currentUserId ?: return
        val tab = resolveTabById(tabId)
        val currentState = _tabStates.value[tab.id]
        if (
            currentState !is FeedUiState.Content ||
            currentState.isRefreshing ||
            currentState.isAppending ||
            !currentState.hasMore
        ) return

        updateTabUiState(
            tab.id,
            currentState.copy(
                isAppending = true,
                appendError = null,
            ),
        )
        viewModelScope.launch {
            try {
                val result = feedRepository.loadMoreFeedTab(userId, tab)
                if (currentUserId != userId) return@launch
                val latest = (_tabStates.value[tab.id] as? FeedUiState.Content) ?: return@launch
                val updated = when (result) {
                    is FeedAppendResult.Appended -> latest.copy(
                        isAppending = false,
                        hasMore = result.hasMore,
                        appendError = null,
                    )
                    FeedAppendResult.EndReached -> latest.copy(
                        isAppending = false,
                        hasMore = false,
                        appendError = null,
                    )
                    FeedAppendResult.IgnoredAlreadyLoading ->
                        latest.copy(isAppending = false)
                }
                updateTabUiState(tab.id, updated)
            } catch (error: Exception) {
                if (currentUserId != userId) return@launch
                val latest = (_tabStates.value[tab.id] as? FeedUiState.Content) ?: return@launch
                updateTabUiState(
                    tab.id,
                    latest.copy(
                        isAppending = false,
                        appendError = error.message ?: "بارگذاری ادامه فید ناموفق بود",
                    ),
                )
            }
        }
    }

    fun toggleLike(postId: String, isLiked: Boolean, currentLikeCount: Long) {
        val userId = currentUserId ?: return
        if (!isLiked) {
            trackEvent(postId, "like")
        }
        viewModelScope.launch {
            try {
                val newCount = if (isLiked) currentLikeCount - 1 else currentLikeCount + 1
                val ownerId = (_uiState.value as? FeedUiState.Content)
                    ?.posts?.firstOrNull { it.id == postId }?.userId ?: return@launch
                feedRepository.toggleLike(userId, postId, ownerId, !isLiked, maxOf(0L, newCount))
            } catch (e: Exception) {
                e.printStackTrace()
                // Ignored, repository handles rollback
            }
        }
    }

    fun toggleSave(postId: String, isSaved: Boolean) {
        val userId = currentUserId ?: return
        if (!isSaved) {
            trackEvent(postId, "save")
        }
        viewModelScope.launch {
            try {
                feedRepository.toggleSave(userId, postId, !isSaved)
            } catch (e: Exception) {
                // Ignored, repository handles rollback
            }
        }
    }

    fun deletePost(postId: String) {
        val userId = currentUserId ?: return
        viewModelScope.launch {
            runCatching { feedRepository.deletePost(userId, postId) }
        }
    }

    fun updatePostContent(
        postId: String,
        newContent: String?,
        moderationReason: String? = null,
        clearContent: Boolean? = null,
        clearImage: Boolean? = null,
        clearVideo: Boolean? = null,
        clearMusic: Boolean? = null,
        notifyUser: Boolean? = null,
        onResult: (Boolean) -> Unit,
    ) {
        val userId = currentUserId ?: return
        viewModelScope.launch {
            try {
                feedRepository.updatePost(
                    accountId = userId,
                    postId = postId,
                    content = newContent,
                    moderationReason = moderationReason,
                    clearContent = clearContent,
                    clearImage = clearImage,
                    clearVideo = clearVideo,
                    clearMusic = clearMusic,
                    notifyUser = notifyUser,
                )
                onResult(true)
            } catch (e: Exception) {
                onResult(false)
            }
        }
    }

    fun reportPost(
        post: FeedPost,
        reason: String,
        additionalDetails: String? = null,
        onResult: ((Boolean) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            try {
                feedRepository.reportPost(
                    postId = post.id,
                    reportedUserId = post.userId,
                    reason = reason,
                    additionalDetails = additionalDetails,
                )
                onResult?.invoke(true)
            } catch (e: Exception) {
                onResult?.invoke(false)
            }
        }
    }

    fun markNotInterested(postId: String) {
        trackPostEvent(postId, "not_interested", sourceSurface = "feed")
        viewModelScope.launch {
            runCatching { feedRepository.markPostNotInterestedLocal(postId) }
        }
        _tabStates.update { map ->
            map.mapValues { (_, st) ->
                if (st is FeedUiState.Content) {
                    st.copy(posts = st.posts.filterNot { it.id == postId })
                } else st
            }
        }
        _uiState.update { state ->
            val content = state as? FeedUiState.Content ?: return@update state
            content.copy(posts = content.posts.filterNot { it.id == postId })
        }
    }

    fun updateEngagementVisibility(
        post: FeedPost,
        hideLikeCount: Boolean?,
        hideCommentCount: Boolean?,
    ) {
        val userId = currentUserId ?: return
        viewModelScope.launch {
            runCatching {
                feedRepository.updatePost(
                    accountId = userId,
                    postId = post.id,
                    hideLikeCount = hideLikeCount,
                    hideCommentCount = hideCommentCount,
                )
            }
        }
    }

    fun trackEvent(postId: String, eventType: String) {
        trackPostEvent(postId = postId, eventType = eventType)
    }

    fun trackPostEvent(
        postId: String,
        eventType: String,
        dwellMs: Long? = null,
        watchPct: Float? = null,
        sourceSurface: String = "feed",
    ) {
        viewModelScope.launch {
            runCatching {
                feedRepository.trackDetailedFeedEvent(
                    postId = postId,
                    eventType = eventType,
                    dwellMs = dwellMs,
                    watchPct = watchPct,
                    sourceSurface = sourceSurface,
                )
            }
        }
    }

    fun trackBehavior(
        eventType: String,
        targetType: String? = null,
        targetId: String? = null,
        queryText: String? = null,
        tags: List<String> = emptyList(),
        dwellMs: Long? = null,
        sourceSurface: String = "feed",
    ) {
        viewModelScope.launch {
            runCatching {
                feedRepository.trackBehaviorEvent(
                    BehaviorEventDto(
                        eventType = eventType,
                        targetType = targetType,
                        targetId = targetId,
                        queryText = queryText,
                        tags = tags,
                        dwellMs = dwellMs,
                        sourceSurface = sourceSurface,
                    ),
                )
            }
        }
    }
}
