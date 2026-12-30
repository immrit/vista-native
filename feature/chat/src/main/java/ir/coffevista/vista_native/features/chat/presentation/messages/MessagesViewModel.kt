package ir.coffevista.vista_native.features.chat.presentation.messages

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.coffevista.vista_native.core.common.ConnectionTransport
import ir.coffevista.vista_native.core.common.toSafeUserError
import ir.coffevista.vista_native.core.datastore.MediaDataPolicy
import ir.coffevista.vista_native.core.datastore.SettingsPreferenceStore
import ir.coffevista.vista_native.core.datastore.SettingsPreferences
import ir.coffevista.vista_native.core.network.NetworkMonitor
import ir.coffevista.vista_native.core.security.SessionStore
import ir.coffevista.vista_native.features.chat.domain.model.AudioPinRange
import ir.coffevista.vista_native.features.chat.domain.model.AudioPinReplyCodec
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractCodec
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload
import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import ir.coffevista.vista_native.features.chat.domain.model.ChatAttachmentDraft
import ir.coffevista.vista_native.features.chat.domain.model.TransferState
import ir.coffevista.vista_native.features.chat.domain.model.ChatPartnerProfile
import ir.coffevista.vista_native.features.chat.domain.model.ChatUser
import ir.coffevista.vista_native.features.chat.domain.model.BlockStatus
import ir.coffevista.vista_native.features.chat.domain.model.Conversation
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.domain.model.MessageContent
import ir.coffevista.vista_native.features.chat.domain.model.MessageStatus
import ir.coffevista.vista_native.features.chat.domain.model.ConversationType
import ir.coffevista.vista_native.features.chat.domain.model.GroupInfo
import ir.coffevista.vista_native.features.chat.domain.model.GroupMember
import ir.coffevista.vista_native.features.chat.domain.model.GifItem
import ir.coffevista.vista_native.features.chat.data.local.SavedGifStore
import android.content.ContentResolver
import android.net.Uri
import ir.coffevista.vista_native.features.chat.data.local.TransferProgressRow
import ir.coffevista.vista_native.features.chat.domain.model.DownloadState
import ir.coffevista.vista_native.features.chat.domain.model.DownloadTask
import ir.coffevista.vista_native.features.chat.domain.model.DuelInviteParser
import ir.coffevista.vista_native.features.chat.domain.model.DuelPreview
import ir.coffevista.vista_native.features.chat.domain.model.ModerationReason
import ir.coffevista.vista_native.features.chat.domain.model.RealtimeConnectionState
import ir.coffevista.vista_native.features.chat.domain.model.StructuredMessageFormatter
import ir.coffevista.vista_native.features.chat.domain.model.SharedPostParser
import ir.coffevista.vista_native.features.chat.domain.repository.ChatRepository
import ir.coffevista.vista_native.features.chat.domain.repository.ChatResult
import ir.coffevista.vista_native.features.chat.domain.repository.GifCatalog
import ir.coffevista.vista_native.features.chat.presentation.components.DuelPreviewLoadStatus
import java.util.UUID
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DuelPreviewUiState(
    val status: DuelPreviewLoadStatus = DuelPreviewLoadStatus.IDLE,
    val preview: DuelPreview? = null,
)

data class MessagesUiState(
    val conversationId: String? = null,
    val conversation: Conversation? = null,
    val forwardTargets: List<Conversation> = emptyList(),
    val messages: List<Message> = emptyList(),
    val firstUnreadMessageId: String? = null,
    val searchResults: List<Message> = emptyList(),
    val searchQuery: String = "",
    val isSearching: Boolean = false,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isAppending: Boolean = false,
    val hasMore: Boolean = true,
    val connectionState: RealtimeConnectionState = RealtimeConnectionState.DISCONNECTED,
    val error: String? = null,
    val groupInfo: GroupInfo? = null,
    val groupMembers: List<GroupMember> = emptyList(),
    val groupJoinRequests: List<ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequest> = emptyList(),
    val isJoinRequestsLoading: Boolean = false,
    val pendingJoinRequestActionIds: Set<String> = emptySet(),
    val groupUserQuery: String = "",
    val groupUserResults: List<ChatUser>? = null,
    val isGroupUserSearching: Boolean = false,
    val groupUserSearchError: String? = null,
    val isGroupLoading: Boolean = false,
    val groupError: String? = null,
    val pinnedMessages: List<Message> = emptyList(),
    val sharedMedia: List<Message> = emptyList(),
    val blockStatus: BlockStatus? = null,
    val isModerationLoading: Boolean = false,
    val moderationError: String? = null,
    val presence: ir.coffevista.vista_native.features.chat.domain.model.PresenceState? = null,
    val partnerProfile: ChatPartnerProfile? = null,
    val isPartnerProfileLoading: Boolean = false,
    val gifs: List<GifItem> = emptyList(),
    val savedGifs: List<GifItem> = emptyList(),
    val gifQuery: String = "",
    val isLoadingGifs: Boolean = false,
    val gifError: String? = null,
    val secretAutoDeleteSeconds: Int = 0,
    val secretSafetyNumber: String? = null,
    val isSafetyNumberLoading: Boolean = false,
    val duelPreviews: Map<String, DuelPreviewUiState> = emptyMap(),
    val pendingSessionAlertActions: Set<String> = emptySet(),
    val isRequestActionInFlight: Boolean = false,
    val settingsPreferences: SettingsPreferences = SettingsPreferences(),
    val connectionTransport: ConnectionTransport = ConnectionTransport.WIFI,
    val serverSprintRoom: ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload? = null,
    val isSprintBusy: Boolean = false,
    val currentUserId: String = "",
    val currentUserDisplayName: String = "",
    val contractEvents: Map<String, List<ir.coffevista.vista_native.features.chat.domain.model.MicroContractEvent>> = emptyMap(),
) {
    val isSecret: Boolean get() = conversation?.type == ConversationType.SECRET
}

@HiltViewModel
class MessagesViewModel @Inject constructor(
    private val repository: ChatRepository,
    private val sessionStore: SessionStore? = null,
    private val gifCatalog: GifCatalog = EmptyGifCatalog,
    private val savedGifStore: SavedGifStore? = null,
    private val settingsPreferenceStore: SettingsPreferenceStore? = null,
    private val networkMonitor: NetworkMonitor? = null,
) : ViewModel() {
    private val mutableState = MutableStateFlow(MessagesUiState())
    val state: StateFlow<MessagesUiState> = mutableState.asStateFlow()
    private val mutableDownloads = MutableStateFlow<Map<String, DownloadTask>>(emptyMap())
    val downloadsFlow: StateFlow<Map<String, DownloadTask>> = mutableDownloads.asStateFlow()
    private val mutableCompletedDownloadUris = MutableStateFlow<Map<String, String>>(emptyMap())
    val completedDownloadUrisFlow: StateFlow<Map<String, String>> = mutableCompletedDownloadUris.asStateFlow()
    private val mutableTransferProgress = MutableStateFlow<Map<String, TransferProgressRow>>(emptyMap())
    val transferProgressFlow: StateFlow<Map<String, TransferProgressRow>> = mutableTransferProgress.asStateFlow()
    private var prevDownloadStates: Map<String, DownloadState> = emptyMap()
    private var forwardTargetsRefCount = 0
    private var observer: Job? = null
    private var conversationObserver: Job? = null
    private var forwardTargetsObserver: Job? = null
    private var searchJob: Job? = null
    private var groupUserSearchJob: Job? = null
    private var gifSearchJob: Job? = null
    private var sharedMediaObserver: Job? = null
    private var downloadsObserver: Job? = null
    private var transferProgressObserver: Job? = null
    private var readAcknowledgement: Job? = null
    private var duelPreviewPollingJob: Job? = null
    private var isConversationVisible = false
    private var lastReadAttemptedUnreadSignature: String? = null
    private var lastMsgReadArmedConvSnapshot: Pair<String, Long>? = null
    private var lastTypingAt = 0L
    private var lastRealtimeState = repository.realtimeState.value
    private var pendingForceRefresh = false
    private var loadedGroupId: String? = null
    private var loadedBlockPeerId: String? = null
    private var loadedPartnerProfilePeerId: String? = null
    private val autoDeleteJobs = java.util.concurrent.ConcurrentHashMap<String, Job>()
    private var autoDeleteEnabledAtEpochMillis: Long = 0L
    private val messageReadOrShownTimestamps = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val optimisticPendingMessages = java.util.concurrent.ConcurrentHashMap<String, Message>()
    private val lastRefreshedAtByConversation = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val messageWindowLimit = MutableStateFlow(INITIAL_MESSAGE_WINDOW)
    private val failedContractActions = java.util.concurrent.ConcurrentHashMap<String, Pair<MicroContractPayload, String>>()
    private val inFlightDuelPreviews = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val autoDownloadAttemptedKeys = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    init {
        sessionStore?.read()?.let { sess ->
            mutableState.update {
                it.copy(
                    currentUserId = sess.userId,
                    currentUserDisplayName = sess.displayName,
                )
            }
        }
        settingsPreferenceStore?.let { store ->
            viewModelScope.launch {
                store.preferences.collect { prefs ->
                    mutableState.update { it.copy(settingsPreferences = prefs) }
                    evaluateAutoDownloads()
                }
            }
        }
        networkMonitor?.let { monitor ->
            viewModelScope.launch {
                monitor.transport.collect { transport ->
                    mutableState.update { it.copy(connectionTransport = transport) }
                    evaluateAutoDownloads()
                }
            }
        }
        savedGifStore?.let { store ->
            viewModelScope.launch {
                store.savedGifs.collect { list ->
                    mutableState.update { it.copy(savedGifs = list) }
                }
            }
        }
        viewModelScope.launch {
            repository.realtimeState.collectLatest { connection ->
                val reconnected = lastRealtimeState != RealtimeConnectionState.CONNECTED &&
                    connection == RealtimeConnectionState.CONNECTED
                lastRealtimeState = connection
                mutableState.update { it.copy(connectionState = connection) }
                if (reconnected && mutableState.value.conversationId != null) refresh()
            }
        }
    }

    fun bind(conversationId: String) {
        if (mutableState.value.conversationId == conversationId && observer?.isActive == true) {
            // Re-entering or tapping a notification for an already-bound conversation must
            // never stay on a stale Room snapshot.
            refresh(force = true)
            return
        }
        val previousConversationId = mutableState.value.conversationId
        val previousConversation = mutableState.value.conversation
        val isCanonicalSameChat = previousConversationId != null &&
            previousConversation?.peerId?.equals(conversationId, ignoreCase = true) == true ||
            (previousConversationId != null && previousConversationId != conversationId &&
                optimisticPendingMessages.values.any { it.conversationId == conversationId })
        observer?.cancel()
        conversationObserver?.cancel()
        forwardTargetsObserver?.cancel()
        forwardTargetsObserver = null
        searchJob?.cancel()
        groupUserSearchJob?.cancel()
        gifSearchJob?.cancel()
        sharedMediaObserver?.cancel()
        downloadsObserver?.cancel()
        transferProgressObserver?.cancel()
        readAcknowledgement?.cancel()
        duelPreviewPollingJob?.cancel()
        lastReadAttemptedUnreadSignature = null
        lastMsgReadArmedConvSnapshot = null
        autoDeleteJobs.values.forEach { it.cancel() }
        autoDeleteJobs.clear()
        autoDeleteEnabledAtEpochMillis = 0L
        messageReadOrShownTimestamps.clear()
        loadedGroupId = null
        loadedBlockPeerId = null
        loadedPartnerProfilePeerId = null
        failedContractActions.clear()
        inFlightDuelPreviews.clear()
        autoDownloadAttemptedKeys.clear()
        prevDownloadStates = emptyMap()
        mutableDownloads.value = emptyMap()
        mutableCompletedDownloadUris.value = emptyMap()
        mutableTransferProgress.value = emptyMap()
        if (!isCanonicalSameChat) {
            optimisticPendingMessages.clear()
        } else {
            // Re-key pending messages belonging to the previous alias ID to the canonical conversation ID.
            optimisticPendingMessages.entries.forEach { entry ->
                if (entry.value.conversationId == previousConversationId) {
                    optimisticPendingMessages[entry.key] = entry.value.copy(conversationId = conversationId)
                } else if (entry.value.conversationId != conversationId) {
                    optimisticPendingMessages.remove(entry.key)
                }
            }
        }
        val activeSession = sessionStore?.read()
        val prevState = mutableState.value
        val sameAccount = activeSession == null ||
            (prevState.currentUserId.isNotBlank() && prevState.currentUserId == activeSession.userId)
        val nextUserId = activeSession?.userId ?: if (sameAccount) prevState.currentUserId else ""
        val nextDisplayName = activeSession?.displayName ?: if (sameAccount) prevState.currentUserDisplayName else ""
        if (!sameAccount) {
            lastRefreshedAtByConversation.clear()
        }
        messageWindowLimit.value = INITIAL_MESSAGE_WINDOW
        mutableState.value = MessagesUiState(
            conversationId = conversationId,
            connectionState = repository.realtimeState.value,
            currentUserId = nextUserId,
            currentUserDisplayName = nextDisplayName,
            settingsPreferences = if (sameAccount) prevState.settingsPreferences else SettingsPreferences(),
            connectionTransport = if (sameAccount) prevState.connectionTransport else ConnectionTransport.WIFI,
            savedGifs = if (sameAccount) prevState.savedGifs else emptyList(),
        )
        if (forwardTargetsRefCount > 0) {
            ensureForwardTargetsObserver(conversationId)
        }
        @OptIn(ExperimentalCoroutinesApi::class)
        observer = viewModelScope.launch {
            messageWindowLimit
                .flatMapLatest { limit -> repository.observeMessages(conversationId, limit) }
                .collectLatest { messages ->
                val persistedClientIds = messages.map { it.clientId }.toSet()
                persistedClientIds.forEach { optimisticPendingMessages.remove(it) }
                val remainingPending = optimisticPendingMessages.values
                    .filter { it.conversationId == conversationId }
                val mergedMessages = remainingPending + messages.filterNot { m -> remainingPending.any { it.clientId == m.clientId } }
                val initialUnreadId = mutableState.value.firstUnreadMessageId ?: run {
                    mergedMessages.filter { !it.isMine && it.status != MessageStatus.READ }
                        .lastOrNull()?.stableKey
                }
                mutableState.update { current ->
                    current.copy(
                        messages = mergedMessages,
                        pinnedMessages = mergedMessages.filter(Message::isPinned),
                        firstUnreadMessageId = current.firstUnreadMessageId ?: initialUnreadId,
                        isInitialLoading = false,
                    )
                }
                acknowledgeVisibleUnread()
                evaluateAutoDownloads()
                val autoDelete = mutableState.value.secretAutoDeleteSeconds
                if (autoDelete > 0) {
                    scheduleSecretAutoDelete(mergedMessages, autoDelete)
                }
            }
        }
        conversationObserver = viewModelScope.launch {
            repository.observeConversation(conversationId).collectLatest { conversation ->
                if (conversation?.type == ConversationType.SECRET) {
                    runCatching { repository.ensureSecretChatHandshake(conversationId) }
                    val autoDelete = runCatching { repository.getSecretAutoDeleteSeconds(conversationId) }.getOrDefault(0)
                    if (autoDelete > 0) {
                        val persistedEnabledAt = runCatching {
                            repository.getSecretAutoDeleteEnabledAtMillis(conversationId)
                        }.getOrDefault(0L)
                        // Never allow 0L when timer is active: fallback to now so older
                        // historical messages before timer activation are never retroactively wiped.
                        autoDeleteEnabledAtEpochMillis = if (persistedEnabledAt > 0L) {
                            persistedEnabledAt
                        } else {
                            System.currentTimeMillis()
                        }
                    } else {
                        autoDeleteEnabledAtEpochMillis = 0L
                    }
                    mutableState.update { it.copy(conversation = conversation, secretAutoDeleteSeconds = autoDelete) }
                    if (autoDelete > 0) {
                        scheduleSecretAutoDelete(mutableState.value.messages, autoDelete)
                    }
                } else {
                    mutableState.update { it.copy(conversation = conversation) }
                }
                if (conversation?.type == ConversationType.GROUP && loadedGroupId != conversationId) {
                    loadedGroupId = conversationId
                    loadGroupDetails()
                    loadConversationSprintRoom(conversationId)
                }
                val peerId = conversation?.peerId
                if (conversation?.type != ConversationType.GROUP && !peerId.isNullOrBlank() && loadedBlockPeerId != peerId) {
                    loadedBlockPeerId = peerId
                    loadBlockStatus(peerId)
                    loadPresence(peerId)
                    loadPartnerProfile(peerId)
                }
                when {
                    conversation == null -> Unit
                    conversation.unreadCount == 0 -> {
                        lastReadAttemptedUnreadSignature = null
                        lastMsgReadArmedConvSnapshot = null
                    }
                    conversation.unreadCount > 0 -> acknowledgeVisibleUnread()
                }
            }
        }
        sharedMediaObserver = repository.observeSharedMedia(conversationId)
            .onEach { media -> mutableState.update { it.copy(sharedMedia = media) } }
            .launchIn(viewModelScope)
        downloadsObserver = repository.observeDownloads(conversationId)
            .onEach { tasks ->
                val map = tasks.associateBy(DownloadTask::messageId)
                mutableDownloads.value = map
                val completedUris = map.mapNotNull { (key, task) ->
                    if (task.state == DownloadState.COMPLETE && !task.localUri.isNullOrBlank()) {
                        key to task.localUri
                    } else null
                }.toMap()
                if (mutableCompletedDownloadUris.value != completedUris) {
                    mutableCompletedDownloadUris.value = completedUris
                }
                val nextStates = map.mapValues { it.value.state }
                if (nextStates != prevDownloadStates) {
                    prevDownloadStates = nextStates
                    evaluateAutoDownloads()
                }
            }
            .launchIn(viewModelScope)
        transferProgressObserver = repository.observeTransferProgress(conversationId)
            .onEach { progressMap -> mutableTransferProgress.value = progressMap }
            .launchIn(viewModelScope)
        // Always perform a fresh sync when entering a conversation so messages that arrived
        // via push/background right after a previous visit are never hidden behind a TTL cache.
        refresh(force = true)
        loadPinnedMessages()
        viewModelScope.launch {
            if (isConversationVisible) {
                repository.setConversationActive(conversationId, true)
            }
            acknowledgeVisibleUnread()
            val current = mutableState.value.conversation
            if (current?.type != ConversationType.GROUP) {
                val isSecret = current?.type == ConversationType.SECRET
                val canonical = repository.findConversationByPeer(conversationId, isSecret = isSecret)
                if (canonical != null && canonical.id != conversationId) {
                    bind(canonical.id)
                }
            }
        }
    }

    fun startObservingForwardTargets() {
        forwardTargetsRefCount += 1
        val conversationId = mutableState.value.conversationId ?: return
        ensureForwardTargetsObserver(conversationId)
    }

    fun stopObservingForwardTargets() {
        if (forwardTargetsRefCount > 0) forwardTargetsRefCount -= 1
        if (forwardTargetsRefCount == 0) {
            forwardTargetsObserver?.cancel()
            forwardTargetsObserver = null
        }
    }

    private fun ensureForwardTargetsObserver(conversationId: String) {
        if (forwardTargetsObserver?.isActive == true) return
        forwardTargetsObserver = viewModelScope.launch {
            repository.observeConversations(includeArchived = false).collectLatest { conversations ->
                mutableState.update {
                    it.copy(forwardTargets = conversations.filterNot { candidate -> candidate.id == conversationId })
                }
            }
        }
    }

    fun setConversationVisible(conversationId: String, visible: Boolean) {
        if (mutableState.value.conversationId != conversationId) {
            if (visible) isConversationVisible = true
            return
        }
        val visibilityChanged = isConversationVisible != visible
        isConversationVisible = visible
        if (visible) {
            refreshWaitingDuelPreviews()
            startDuelPreviewPolling(conversationId)
        } else {
            duelPreviewPollingJob?.cancel()
            lastReadAttemptedUnreadSignature = null
            lastMsgReadArmedConvSnapshot = null
        }
        if (!visibilityChanged) return
        viewModelScope.launch { repository.setConversationActive(conversationId, visible) }
        if (visible) {
            // Returning from background (including tapping a notification) must immediately
            // sync latest messages even if the WebSocket appeared connected before Doze.
            refresh(force = true)
            acknowledgeVisibleUnread()
        }
    }

    fun sendConversationHeartbeat(conversationId: String) {
        if (!isConversationVisible || mutableState.value.conversationId != conversationId) return
        if (!ir.coffevista.vista_native.core.common.NotificationRuntimeCoordinator.isAppForeground) return
        viewModelScope.launch {
            repository.heartbeatConversation(conversationId)
        }
    }

    private fun acknowledgeVisibleUnread() {
        val current = mutableState.value
        val conversationId = current.conversationId ?: return
        if (!isConversationVisible || readAcknowledgement?.isActive == true) return
        val signature = computeUnreadSignature(
            conversationId = conversationId,
            messages = current.messages,
            conversation = current.conversation,
            armedMsgSnapshot = lastMsgReadArmedConvSnapshot,
        ) ?: return
        if (signature == lastReadAttemptedUnreadSignature) return
        val newestUnread = current.messages.firstOrNull { !it.isMine && it.status != MessageStatus.READ }
        val convTimestamp = current.conversation?.lastMessageAtEpochMillis ?: 0L
        lastReadAttemptedUnreadSignature = signature
        if (signature.startsWith("msg:") && newestUnread != null) {
            lastMsgReadArmedConvSnapshot = conversationId to maxOf(convTimestamp, newestUnread.createdAtEpochMillis)
        }
        readAcknowledgement = viewModelScope.launch {
            val result = repository.markRead(conversationId)
            if (result is ChatResult.Failure) {
                lastMsgReadArmedConvSnapshot = null
            }
        }.also { job ->
            job.invokeOnCompletion { cause ->
                if (cause != null) {
                    lastMsgReadArmedConvSnapshot = null
                    return@invokeOnCompletion
                }
                if (!isConversationVisible) return@invokeOnCompletion
                viewModelScope.launch {
                    val latest = mutableState.value
                    val latestConvId = latest.conversationId ?: return@launch
                    val nextSignature = computeUnreadSignature(
                        conversationId = latestConvId,
                        messages = latest.messages,
                        conversation = latest.conversation,
                        armedMsgSnapshot = lastMsgReadArmedConvSnapshot,
                    )
                    if (nextSignature != null && nextSignature != signature) {
                        acknowledgeVisibleUnread()
                    }
                }
            }
        }
    }

    internal companion object {
        private const val TYPING_THROTTLE_MILLIS = 2_000L
        private const val GROUP_USER_SEARCH_DEBOUNCE_MILLIS = 500L
        private const val INITIAL_MESSAGE_WINDOW = 80
        private const val MESSAGE_WINDOW_STEP = 50
        private const val MAX_MESSAGE_WINDOW = 1000
        fun computeUnreadSignature(
            conversationId: String,
            messages: List<Message>,
            conversation: Conversation?,
            armedMsgSnapshot: Pair<String, Long>?,
        ): String? {
            val newestUnread = messages.firstOrNull { !it.isMine && it.status != MessageStatus.READ }
            if (newestUnread != null) {
                return "msg:$conversationId:${newestUnread.clientId}"
            }
            val unreadCount = conversation?.unreadCount ?: 0
            if (unreadCount > 0) {
                val convTimestamp = conversation?.lastMessageAtEpochMillis ?: 0L
                if (armedMsgSnapshot != null &&
                    armedMsgSnapshot.first == conversationId &&
                    convTimestamp <= armedMsgSnapshot.second
                ) {
                    return null
                }
                return "conv:$conversationId:$unreadCount:$convTimestamp"
            }
            return null
        }
    }

    private fun loadPresence(peerId: String) {
        viewModelScope.launch {
            val value = (repository.presence(peerId) as? ChatResult.Success)?.value ?: return@launch
            mutableState.update { it.copy(presence = value) }
        }
    }

    fun loadPartnerProfile(peerId: String) {
        val current = mutableState.value
        if (current.isPartnerProfileLoading || (loadedPartnerProfilePeerId == peerId && current.partnerProfile != null)) return
        loadedPartnerProfilePeerId = peerId
        viewModelScope.launch {
            mutableState.update { it.copy(isPartnerProfileLoading = true) }
            when (val result = repository.partnerProfile(peerId)) {
                is ChatResult.Success -> mutableState.update {
                    it.copy(partnerProfile = result.value, isPartnerProfileLoading = false)
                }
                is ChatResult.Failure -> {
                    loadedPartnerProfilePeerId = null
                    mutableState.update { it.copy(isPartnerProfileLoading = false) }
                }
            }
        }
    }

    fun startSecretChat(onOpened: (Conversation) -> Unit = {}) {
        val current = mutableState.value
        val peerId = current.conversation?.peerId?.trim()?.takeIf(String::isNotEmpty)
            ?: current.partnerProfile?.userId?.trim()?.takeIf(String::isNotEmpty)
            ?: ""
        if (peerId.isEmpty() || current.conversation?.type != ConversationType.PRIVATE) return
        viewModelScope.launch {
            val existing = repository.findConversationByPeer(peerId, isSecret = true)
            if (existing != null) {
                withContext(Dispatchers.Main.immediate) {
                    onOpened(existing)
                }
                return@launch
            }
            when (val result = repository.createConversation(peerId, isSecret = true)) {
                is ChatResult.Success -> withContext(Dispatchers.Main.immediate) {
                    onOpened(result.value)
                }
                is ChatResult.Failure -> mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun refresh(force: Boolean = false) {
        val conversationId = mutableState.value.conversationId ?: return
        if (mutableState.value.isRefreshing) {
            if (force) pendingForceRefresh = true
            return
        }
        viewModelScope.launch {
            mutableState.update { it.copy(isRefreshing = true, error = null) }
            when (val result = repository.refreshMessages(conversationId)) {
                is ChatResult.Success -> {
                    lastRefreshedAtByConversation[conversationId] = System.currentTimeMillis()
                    mutableState.update {
                        it.copy(isRefreshing = false, isInitialLoading = false, hasMore = result.value.hasMore)
                    }
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isRefreshing = false, isInitialLoading = false)
                }
            }
            if (pendingForceRefresh && mutableState.value.conversationId == conversationId) {
                pendingForceRefresh = false
                refresh(force = false)
            } else {
                pendingForceRefresh = false
            }
        }
    }

    fun clearError() {
        mutableState.update { it.copy(error = null) }
    }

    private fun waitingDuelMatchIds(): List<String> =
        mutableState.value.duelPreviews.entries
            .filter { (_, entry) ->
                val p = entry.preview
                entry.status == DuelPreviewLoadStatus.LOADED &&
                    p != null &&
                    p.player2 == null &&
                    !p.isEffectivelyExpired() &&
                    (p.status == "waiting" || p.status == "waiting_for_opponent")
            }
            .map { it.key }

    private fun startDuelPreviewPolling(conversationId: String) {
        if (waitingDuelMatchIds().isEmpty()) {
            duelPreviewPollingJob?.cancel()
            return
        }
        if (duelPreviewPollingJob?.isActive == true) return
        duelPreviewPollingJob = viewModelScope.launch {
            while (
                isConversationVisible &&
                mutableState.value.conversationId == conversationId &&
                waitingDuelMatchIds().isNotEmpty()
            ) {
                delay(6_000L)
                if (!isConversationVisible || mutableState.value.conversationId != conversationId) break
                val ids = waitingDuelMatchIds()
                if (ids.isEmpty()) break
                ids.forEach { matchId -> loadDuelPreview(matchId, forceRefresh = true) }
            }
        }
    }

    private fun refreshWaitingDuelPreviews() {
        val waitingMatchIds = waitingDuelMatchIds()
        waitingMatchIds.forEach { matchId ->
            loadDuelPreview(matchId, forceRefresh = true)
        }
    }

    fun loadDuelPreview(matchId: String, forceRefresh: Boolean = false) {
        val cleanId = matchId.trim().lowercase()
        if (cleanId.isEmpty()) return
        val existing = mutableState.value.duelPreviews[cleanId]
        if (!forceRefresh && (
                existing?.status == DuelPreviewLoadStatus.LOADED ||
                    existing?.status == DuelPreviewLoadStatus.EXPIRED_OR_NOT_FOUND ||
                    existing?.status == DuelPreviewLoadStatus.LOADING
                )
        ) {
            return
        }
        if (!inFlightDuelPreviews.add(cleanId)) return
        if (existing?.preview == null) {
            mutableState.update { current ->
                current.copy(
                    duelPreviews = current.duelPreviews + (cleanId to DuelPreviewUiState(
                        status = DuelPreviewLoadStatus.LOADING,
                        preview = existing?.preview,
                    )),
                )
            }
        }
        viewModelScope.launch {
            try {
                when (val result = repository.getDuelPreview(cleanId, forceRefresh)) {
                    is ChatResult.Success -> {
                        mutableState.update { current ->
                            current.copy(
                                duelPreviews = current.duelPreviews + (cleanId to DuelPreviewUiState(
                                    status = DuelPreviewLoadStatus.LOADED,
                                    preview = result.value,
                                )),
                            )
                        }
                        if (isConversationVisible) {
                            mutableState.value.conversationId?.let(::startDuelPreviewPolling)
                        }
                    }
                    is ChatResult.Failure -> {
                        val nextStatus = when {
                            !result.retryable -> DuelPreviewLoadStatus.EXPIRED_OR_NOT_FOUND
                            existing?.preview != null -> DuelPreviewLoadStatus.LOADED
                            else -> DuelPreviewLoadStatus.IDLE
                        }
                        mutableState.update { current ->
                            current.copy(
                                duelPreviews = current.duelPreviews + (cleanId to DuelPreviewUiState(
                                    status = nextStatus,
                                    preview = existing?.preview,
                                )),
                            )
                        }
                    }
                }
            } finally {
                inFlightDuelPreviews.remove(cleanId)
            }
        }
    }

    fun loadPinnedMessages() {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            val result = repository.getPinnedMessages(conversationId)
            if (result is ChatResult.Success) {
                mutableState.update { it.copy(pinnedMessages = result.value) }
            }
        }
    }

    fun loadOlder() {
        val current = mutableState.value
        val conversationId = current.conversationId ?: return
        val canExpandLocalWindow = messageWindowLimit.value < MAX_MESSAGE_WINDOW &&
            current.messages.size >= messageWindowLimit.value
        if (current.isAppending || (!current.hasMore && !canExpandLocalWindow)) return
        if (messageWindowLimit.value < MAX_MESSAGE_WINDOW) {
            messageWindowLimit.value = (messageWindowLimit.value + MESSAGE_WINDOW_STEP).coerceAtMost(MAX_MESSAGE_WINDOW)
        }
        if (!current.hasMore) return
        viewModelScope.launch {
            mutableState.update { it.copy(isAppending = true) }
            when (val result = repository.loadOlderMessages(conversationId)) {
                is ChatResult.Success -> mutableState.update {
                    it.copy(isAppending = false, hasMore = result.value.hasMore)
                }
                is ChatResult.Failure -> mutableState.update { it.copy(isAppending = false) }
            }
        }
    }

    fun send(text: String, onAccepted: () -> Unit) {
        val conversationId = mutableState.value.conversationId ?: return
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        onAccepted()
        val clientId = UUID.randomUUID().toString()
        val myUserId = sessionStore?.read()?.userId
            ?: mutableState.value.messages.firstOrNull { it.isMine }?.senderId.orEmpty()
        val optimistic = Message(
            accountId = myUserId,
            conversationId = conversationId,
            clientId = clientId,
            serverId = null,
            senderId = myUserId,
            content = MessageContent.Text(trimmed),
            createdAtEpochMillis = System.currentTimeMillis(),
            status = MessageStatus.PENDING,
            isMine = true,
        )
        optimisticPendingMessages[clientId] = optimistic
        mutableState.update { current ->
            current.copy(
                messages = listOf(optimistic) + current.messages.filterNot { it.clientId == clientId },
                error = null,
            )
        }
        viewModelScope.launch {
            when (val result = repository.sendText(conversationId, trimmed, clientId)) {
                is ChatResult.Failure -> {
                    optimisticPendingMessages.remove(clientId)
                    mutableState.update { current ->
                        current.copy(
                            messages = current.messages.map {
                                if (it.clientId == clientId) it.copy(status = MessageStatus.FAILED) else it
                            },
                            error = result.message,
                        )
                    }
                }
                is ChatResult.Success -> Unit
            }
        }
    }

    fun sendReply(text: String, replyTo: Message, onAccepted: () -> Unit) {
        sendReplyInternal(text = text, replyTo = replyTo, audioPinRange = null, onAccepted = onAccepted)
    }

    fun sendAudioPinReply(
        text: String,
        replyTo: Message,
        audioPinRange: AudioPinRange?,
        onAccepted: () -> Unit,
    ) {
        sendReplyInternal(text = text, replyTo = replyTo, audioPinRange = audioPinRange, onAccepted = onAccepted)
    }

    private fun sendReplyInternal(
        text: String,
        replyTo: Message,
        audioPinRange: AudioPinRange?,
        onAccepted: () -> Unit,
    ) {
        val conversationId = mutableState.value.conversationId ?: return
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        onAccepted()
        val clientId = UUID.randomUUID().toString()
        val myUserId = sessionStore?.read()?.userId
            ?: mutableState.value.messages.firstOrNull { it.isMine }?.senderId.orEmpty()
        val replyContent = if (audioPinRange != null) {
            AudioPinReplyCodec.formatPreviewLabel(audioPinRange)
        } else {
            val rawReplyContent = when (val c = replyTo.content) {
                is MessageContent.Text -> c.value
                is MessageContent.Structured -> c.payload
                MessageContent.Deleted -> "این پیام حذف شده است"
                MessageContent.EncryptedUnavailable -> "پیام محرمانه"
            }
            (StructuredMessageFormatter.formatStructuredOrJsonPreview(
                raw = rawReplyContent,
                transportType = replyTo.transportType,
                sharedPostWithColon = true,
            ) ?: rawReplyContent).take(500)
        }
        val replyKind = if (audioPinRange != null) {
            AudioPinReplyCodec.encode(
                startMs = audioPinRange.startMs,
                endMs = audioPinRange.endMs,
                isMusic = audioPinRange.isMusic,
            )
        } else {
            replyTo.attachment?.kind?.name?.lowercase()
                ?: (replyTo.content as? MessageContent.Structured)?.kind
                ?: "text"
        }
        val optimistic = Message(
            accountId = myUserId,
            conversationId = conversationId,
            clientId = clientId,
            serverId = null,
            senderId = myUserId,
            content = MessageContent.Text(trimmed),
            createdAtEpochMillis = System.currentTimeMillis(),
            status = MessageStatus.PENDING,
            replyToMessageId = replyTo.serverId ?: replyTo.clientId,
            replyToContent = replyContent,
            replyToSenderName = if (replyTo.isMine) "شما" else mutableState.value.conversation?.title.orEmpty().ifBlank { "کاربر" },
            replyToKind = replyKind,
            isMine = true,
        )
        optimisticPendingMessages[clientId] = optimistic
        mutableState.update { current ->
            current.copy(
                messages = listOf(optimistic) + current.messages.filterNot { it.clientId == clientId },
                error = null,
            )
        }
        viewModelScope.launch {
            val result = if (audioPinRange != null) {
                repository.sendAudioPinReply(
                    conversationId = conversationId,
                    text = trimmed,
                    replyTo = replyTo,
                    range = audioPinRange,
                    clientId = clientId,
                )
            } else {
                repository.sendReply(conversationId, trimmed, replyTo, clientId)
            }
            when (result) {
                is ChatResult.Failure -> {
                    optimisticPendingMessages.remove(clientId)
                    mutableState.update { current ->
                        current.copy(
                            messages = current.messages.map {
                                if (it.clientId == clientId) it.copy(status = MessageStatus.FAILED) else it
                            },
                            error = result.message,
                        )
                    }
                }
                is ChatResult.Success -> Unit
            }
        }
    }

    fun retry(message: Message) {
        val failedContract = failedContractActions.remove(message.clientId)
        if (failedContract != null) {
            optimisticPendingMessages.remove(message.clientId)
            mutableState.update { current ->
                current.copy(messages = current.messages.filterNot { it.clientId == message.clientId })
            }
            sendMicroContract(failedContract.first, failedContract.second)
            return
        }
        viewModelScope.launch {
            when (val result = repository.retryMessage(message.conversationId, message.clientId)) {
                is ChatResult.Success -> Unit
                is ChatResult.Failure -> mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun sendAttachment(draft: ChatAttachmentDraft) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            when (val result = repository.sendAttachment(conversationId, draft)) {
                is ChatResult.Success -> Unit
                is ChatResult.Failure -> mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun sendMicroContract(
        contract: MicroContractPayload,
        action: String = "create",
    ) {
        val conversationId = mutableState.value.conversationId ?: return
        val clientId = UUID.randomUUID().toString()
        val myUserId = sessionStore?.read()?.userId
            ?: mutableState.value.messages.firstOrNull { it.isMine }?.senderId.orEmpty()
        val payloadJson = MicroContractCodec.serialize(contract)
        val optimistic = Message(
            accountId = myUserId,
            conversationId = conversationId,
            clientId = clientId,
            serverId = null,
            senderId = myUserId,
            content = MessageContent.Structured(MicroContractPayload.TYPE_MICRO_CONTRACT, payloadJson),
            transportType = MicroContractPayload.TYPE_MICRO_CONTRACT,
            createdAtEpochMillis = System.currentTimeMillis(),
            status = MessageStatus.PENDING,
            isMine = true,
        )
        optimisticPendingMessages[clientId] = optimistic
        mutableState.update { current ->
            current.copy(
                messages = listOf(optimistic) + current.messages.filterNot { it.clientId == clientId },
                error = null,
            )
        }
        viewModelScope.launch {
            when (val result = repository.sendMicroContract(conversationId, contract, action)) {
                is ChatResult.Failure -> {
                    val failedOptimistic = optimistic.copy(status = MessageStatus.FAILED)
                    failedContractActions[clientId] = contract to action
                    optimisticPendingMessages[clientId] = failedOptimistic
                    mutableState.update { current ->
                        current.copy(
                            messages = current.messages.map {
                                if (it.clientId == clientId) failedOptimistic else it
                            },
                            error = result.message,
                        )
                    }
                }
                is ChatResult.Success -> {
                    failedContractActions.remove(clientId)
                    optimisticPendingMessages.remove(clientId)
                    mutableState.update { current ->
                        current.copy(
                            messages = current.messages.filterNot { it.clientId == clientId },
                        )
                    }
                }
            }
        }
    }

    fun loadContractEvents(contractId: String) {
        viewModelScope.launch {
            when (val res = repository.getContractEvents(contractId)) {
                is ChatResult.Success -> mutableState.update { current ->
                    current.copy(contractEvents = current.contractEvents + (contractId to res.value))
                }
                is ChatResult.Failure -> Unit
            }
        }
    }

    fun openContractWebPrint(contractId: String, onUrlReady: (String) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.getContractWebViewUrl(contractId)) {
                is ChatResult.Success -> onUrlReady(res.value)
                is ChatResult.Failure -> mutableState.update { it.copy(error = res.message) }
            }
        }
    }

    fun fetchContractTerminationCanonical(contractId: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.getContractTerminationCanonical(contractId)) {
                is ChatResult.Success -> onResult(res.value)
                is ChatResult.Failure -> onResult(null)
            }
        }
    }

    fun loadConversationSprintRoom(conversationId: String? = mutableState.value.conversationId) {
        val targetId = conversationId?.takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            when (val res = repository.getConversationSprintRoom(targetId)) {
                is ChatResult.Success -> mutableState.update { it.copy(serverSprintRoom = res.value) }
                is ChatResult.Failure -> Unit
            }
        }
    }

    fun startGroupSprint(topic: String, postExcerpt: String, durationMinutes: Int) {
        val conversationId = mutableState.value.conversationId ?: return
        if (mutableState.value.conversation?.type != ConversationType.GROUP) {
            mutableState.update { it.copy(error = "اسپرینت گفتگو فقط در گروه‌ها فعال است.") }
            return
        }
        viewModelScope.launch {
            mutableState.update { it.copy(isSprintBusy = true) }
            when (val res = repository.createGroupSprintRoom(conversationId, topic, postExcerpt, durationMinutes)) {
                is ChatResult.Success -> mutableState.update { it.copy(serverSprintRoom = res.value, isSprintBusy = false) }
                is ChatResult.Failure -> mutableState.update { it.copy(error = res.message, isSprintBusy = false) }
            }
        }
    }

    fun synthesizeSprintRoom(room: ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            mutableState.update { it.copy(isSprintBusy = true) }
            when (val res = repository.synthesizeSprintRoom(conversationId, room.id)) {
                is ChatResult.Success -> mutableState.update { it.copy(serverSprintRoom = res.value, isSprintBusy = false) }
                is ChatResult.Failure -> {
                    // Fallback to local sprint-window synthesis if server room record wasn't created yet
                    val localSummary = ir.coffevista.vista_native.features.chat.domain.model.SprintRoomCodec
                        .synthesizeSummary(room, mutableState.value.messages)
                    repository.sendSprintSummaryCard(conversationId, localSummary)
                    mutableState.update {
                        it.copy(
                            serverSprintRoom = it.serverSprintRoom?.copy(
                                status = ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload.STATUS_ARCHIVED,
                            ),
                            isSprintBusy = false,
                        )
                    }
                }
            }
        }
    }

    fun sendSprintRoom(room: ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            when (val res = repository.sendSprintRoomCard(conversationId, room)) {
                is ChatResult.Failure -> mutableState.update { it.copy(error = res.message) }
                is ChatResult.Success -> Unit
            }
        }
    }

    fun sendSprintSummary(summary: ir.coffevista.vista_native.features.chat.domain.model.SprintSummaryPayload) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            when (val res = repository.sendSprintSummaryCard(conversationId, summary)) {
                is ChatResult.Failure -> mutableState.update { it.copy(error = res.message) }
                is ChatResult.Success -> Unit
            }
        }
    }

    fun loadTrendingGifs(force: Boolean = false) {
        if (!force && (mutableState.value.gifs.isNotEmpty() || mutableState.value.isLoadingGifs)) return
        gifSearchJob?.cancel()
        gifSearchJob = viewModelScope.launch {
            mutableState.update { it.copy(gifQuery = "", isLoadingGifs = true, gifError = null) }
            runCatching { gifCatalog.trending() }
                .onSuccess { gifs -> mutableState.update { it.copy(gifs = gifs, isLoadingGifs = false) } }
                .onFailure { mutableState.update { it.copy(gifs = emptyList(), isLoadingGifs = false, gifError = "خطا در بارگذاری گیف‌ها") } }
        }
    }

    fun searchGifs(query: String) {
        gifSearchJob?.cancel()
        mutableState.update { it.copy(gifQuery = query, gifError = null) }
        if (query.trim().isEmpty()) {
            loadTrendingGifs(force = true)
            return
        }
        gifSearchJob = viewModelScope.launch {
            kotlinx.coroutines.delay(500)
            mutableState.update { it.copy(isLoadingGifs = true, gifs = emptyList()) }
            runCatching { gifCatalog.search(query) }
                .onSuccess { gifs ->
                    mutableState.update { current ->
                        if (current.gifQuery == query) current.copy(gifs = gifs, isLoadingGifs = false) else current
                    }
                }
                .onFailure {
                    mutableState.update { current ->
                        if (current.gifQuery == query) current.copy(isLoadingGifs = false, gifError = "خطا در بارگذاری گیف‌ها") else current
                    }
                }
        }
    }

    fun toggleSaveGif(url: String, previewUrl: String? = null) {
        val store = savedGifStore ?: return
        if (store.isSaved(url)) {
            store.removeGif(url)
        } else {
            store.saveGif(url, previewUrl)
        }
    }

    fun isGifSaved(url: String): Boolean = savedGifStore?.isSaved(url) == true

    fun importAndSendCustomGif(uri: Uri, resolver: ContentResolver) {
        val store = savedGifStore ?: return
        viewModelScope.launch {
            runCatching {
                val item = store.importFromDevice(uri, resolver)
                sendGif(item.url)
            }.onFailure { err ->
                mutableState.update { it.copy(error = err.toSafeUserError("خطا در بارگذاری گیف")) }
            }
        }
    }

    fun sendGif(url: String) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            when (val result = repository.sendRemoteGif(conversationId, url)) {
                is ChatResult.Success -> Unit
                is ChatResult.Failure -> mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun startDownload(message: Message) = downloadMutation { repository.startDownload(message) }

    private fun evaluateAutoDownloads() {
        val store = settingsPreferenceStore ?: return
        val snapshot = mutableState.value
        if (snapshot.isSecret) return
        val transport = networkMonitor?.currentTransport() ?: snapshot.connectionTransport
        val prefs = snapshot.settingsPreferences
        val downloads = mutableDownloads.value
        snapshot.messages.forEach { message ->
            val att = message.attachment ?: return@forEach
            val remoteUrl = att.remoteUrl?.trim()?.takeIf(String::isNotEmpty) ?: return@forEach
            if (!att.localUri.isNullOrBlank()) return@forEach
            if (att.transferState != TransferState.COMPLETE) return@forEach
            val downloadKey = message.serverId ?: message.clientId
            if (downloads.containsKey(downloadKey)) return@forEach
            val isImageOrGifOrVoice = att.kind in setOf(
                AttachmentKind.IMAGE,
                AttachmentKind.GIF,
                AttachmentKind.VOICE,
            )
            if (!MediaDataPolicy.shouldAutoDownloadAttachment(
                    transport = transport,
                    isImageOrGifOrVoice = isImageOrGifOrVoice,
                    sizeBytes = att.sizeBytes,
                    prefs = prefs,
                )
            ) return@forEach
            if (autoDownloadAttemptedKeys.add(downloadKey)) {
                viewModelScope.launch { repository.startDownload(message) }
            }
        }
    }

    fun pauseDownload(messageId: String) = downloadMutation { repository.pauseDownload(messageId) }

    fun resumeDownload(messageId: String) = downloadMutation { repository.resumeDownload(messageId) }

    fun cancelDownload(messageId: String) = downloadMutation { repository.cancelDownload(messageId) }

    fun saveAttachment(message: Message, onResult: (Boolean, String) -> Unit = { _, _ -> }) {
        if (mutableState.value.isSecret) {
            onResult(false, "ذخیره رسانه در گفتگوی محرمانه مجاز نیست")
            return
        }
        viewModelScope.launch {
            when (val result = repository.saveAttachmentToDevice(message)) {
                is ChatResult.Success -> onResult(true, result.value)
                is ChatResult.Failure -> onResult(false, result.message)
            }
        }
    }

    suspend fun saveAttachmentDirect(message: Message): ChatResult<String> {
        if (mutableState.value.isSecret) {
            return ChatResult.Failure("ذخیره رسانه در گفتگوی محرمانه مجاز نیست", false)
        }
        return repository.saveAttachmentToDevice(message)
    }

    suspend fun saveExternalMediaDirect(
        sourceUrl: String,
        fallbackUrl: String? = null,
        kind: AttachmentKind,
        fileName: String? = null,
        mimeType: String? = null,
    ): ChatResult<String> {
        if (mutableState.value.isSecret) {
            return ChatResult.Failure("ذخیره رسانه در گفتگوی محرمانه مجاز نیست", false)
        }
        return repository.saveMediaUrlToDevice(
            sourceUrl = sourceUrl,
            fallbackUrl = fallbackUrl,
            kind = kind,
            fileName = fileName,
            mimeType = mimeType,
        )
    }

    private fun downloadMutation(block: suspend () -> ChatResult<*>) {
        viewModelScope.launch {
            val result = block()
            if (result is ChatResult.Failure) {
                mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun composerChanged(value: String) {
        if (value.isBlank()) return
        val conversationId = mutableState.value.conversationId ?: return
        val current = System.currentTimeMillis()
        if (current - lastTypingAt < TYPING_THROTTLE_MILLIS) return
        lastTypingAt = current
        viewModelScope.launch { repository.sendTyping(conversationId) }
    }

    fun search(query: String) {
        val conversationId = mutableState.value.conversationId ?: return
        val normalized = query.trim()
        searchJob?.cancel()
        mutableState.update { it.copy(searchQuery = query, error = null) }
        if (normalized.length < 2) {
            mutableState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            mutableState.update { it.copy(isSearching = true) }
            kotlinx.coroutines.delay(300)
            when (val result = repository.searchMessages(conversationId, normalized)) {
                is ChatResult.Success -> mutableState.update {
                    if (it.searchQuery.trim() == normalized) {
                        it.copy(searchResults = result.value, isSearching = false)
                    } else it
                }
                is ChatResult.Failure -> mutableState.update {
                    if (it.searchQuery.trim() == normalized) {
                        it.copy(isSearching = false)
                    } else it
                }
            }
        }
    }

    fun edit(message: Message, content: String) {
        viewModelScope.launch {
            val result = repository.editMessage(message, content)
            if (result is ChatResult.Failure) {
                mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun delete(message: Message, forEveryone: Boolean) {
        val targetId = message.serverId ?: message.clientId
        val wasOptimisticFailed = message.status == MessageStatus.FAILED &&
            optimisticPendingMessages.containsKey(message.clientId)
        optimisticPendingMessages.remove(message.clientId)
        failedContractActions.remove(message.clientId)
        mutableState.update { current ->
            current.copy(
                messages = current.messages.filterNot { (it.serverId ?: it.clientId) == targetId },
                pinnedMessages = current.pinnedMessages.filterNot { (it.serverId ?: it.clientId) == targetId },
            )
        }
        if (wasOptimisticFailed) return
        viewModelScope.launch {
            val result = repository.deleteMessage(message, forEveryone)
            if (result is ChatResult.Failure) {
                mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun deleteConversation(conversationId: String, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            val result = repository.deleteConversation(conversationId)
            onComplete(result is ChatResult.Success)
        }
    }

    fun react(message: Message, emoji: String) {
        viewModelScope.launch {
            val result = repository.toggleReaction(message, emoji)
            if (result is ChatResult.Failure) {
                val userMessage = if (result.message.contains("اتصال برقرار نشد")) {
                    "ثبت واکنش انجام نشد؛ اتصال اینترنت را بررسی کنید"
                } else {
                    result.message
                }
                mutableState.update { it.copy(error = userMessage) }
            }
        }
    }

    fun respondToSessionAlert(message: Message, sessionId: String, action: String) {
        val cleanId = sessionId.trim()
        if (cleanId.isEmpty() || cleanId in mutableState.value.pendingSessionAlertActions) return
        mutableState.update {
            it.copy(pendingSessionAlertActions = it.pendingSessionAlertActions + cleanId, error = null)
        }
        viewModelScope.launch {
            val result = repository.respondToSessionAlert(message, cleanId, action)
            mutableState.update { current ->
                current.copy(
                    pendingSessionAlertActions = current.pendingSessionAlertActions - cleanId,
                    error = (result as? ChatResult.Failure)?.message ?: current.error,
                )
            }
        }
    }

    fun forward(message: Message, targetConversationId: String) {
        val messageId = message.serverId ?: return
        viewModelScope.launch {
            val result = repository.forwardMessage(messageId, targetConversationId)
            if (result is ChatResult.Failure) {
                mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun loadGroupDetails() {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            mutableState.update { it.copy(isGroupLoading = true, groupError = null) }
            val info = repository.groupInfo(conversationId)
            val members = repository.groupMembers(conversationId)
            val resolvedInfo = (info as? ChatResult.Success)?.value ?: mutableState.value.groupInfo
            mutableState.update { current ->
                current.copy(
                    groupInfo = resolvedInfo,
                    groupMembers = (members as? ChatResult.Success)?.value ?: current.groupMembers,
                    isGroupLoading = false,
                    groupError = (info as? ChatResult.Failure)?.message
                        ?: (members as? ChatResult.Failure)?.message,
                )
            }
            val isAdmin = resolvedInfo?.isAdmin == true ||
                (resolvedInfo?.currentUserId != null && resolvedInfo.currentUserId == resolvedInfo.createdByUserId)
            if (isAdmin) {
                loadGroupJoinRequests(conversationId)
            } else {
                mutableState.update { it.copy(groupJoinRequests = emptyList(), isJoinRequestsLoading = false) }
            }
        }
    }

    private fun loadGroupJoinRequests(conversationId: String) {
        viewModelScope.launch {
            mutableState.update { it.copy(isJoinRequestsLoading = true) }
            when (val res = repository.groupJoinRequests(conversationId)) {
                is ChatResult.Success -> mutableState.update {
                    it.copy(groupJoinRequests = res.value, isJoinRequestsLoading = false)
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isJoinRequestsLoading = false)
                }
            }
        }
    }

    fun approveGroupJoinRequest(userId: String) {
        val conversationId = mutableState.value.conversationId ?: return
        if (userId in mutableState.value.pendingJoinRequestActionIds) return
        viewModelScope.launch {
            mutableState.update {
                it.copy(pendingJoinRequestActionIds = it.pendingJoinRequestActionIds + userId, groupError = null)
            }
            when (val res = repository.approveGroupJoinRequest(conversationId, userId)) {
                is ChatResult.Success -> {
                    mutableState.update {
                        it.copy(
                            groupJoinRequests = it.groupJoinRequests.filterNot { r -> r.userId == userId },
                            pendingJoinRequestActionIds = it.pendingJoinRequestActionIds - userId,
                        )
                    }
                    loadGroupDetails()
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(
                        pendingJoinRequestActionIds = it.pendingJoinRequestActionIds - userId,
                        groupError = res.message,
                    )
                }
            }
        }
    }

    fun rejectGroupJoinRequest(userId: String) {
        val conversationId = mutableState.value.conversationId ?: return
        if (userId in mutableState.value.pendingJoinRequestActionIds) return
        viewModelScope.launch {
            mutableState.update {
                it.copy(pendingJoinRequestActionIds = it.pendingJoinRequestActionIds + userId, groupError = null)
            }
            when (val res = repository.rejectGroupJoinRequest(conversationId, userId)) {
                is ChatResult.Success -> mutableState.update {
                    it.copy(
                        groupJoinRequests = it.groupJoinRequests.filterNot { r -> r.userId == userId },
                        pendingJoinRequestActionIds = it.pendingJoinRequestActionIds - userId,
                    )
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(
                        pendingJoinRequestActionIds = it.pendingJoinRequestActionIds - userId,
                        groupError = res.message,
                    )
                }
            }
        }
    }

    fun updateGroupName(name: String) = groupMutation {
        val conversationId = mutableState.value.conversationId ?: return@groupMutation ChatResult.Failure("گروه یافت نشد", false)
        repository.updateGroup(conversationId, name = name)
    }

    fun addGroupMembers(userIds: List<String>) = groupMutation {
        val conversationId = mutableState.value.conversationId ?: return@groupMutation ChatResult.Failure("گروه یافت نشد", false)
        repository.addGroupMembers(conversationId, userIds)
    }

    fun searchGroupUsers(value: String) {
        groupUserSearchJob?.cancel()
        val query = value.trim()
        mutableState.update {
            it.copy(
                groupUserQuery = value,
                groupUserResults = null,
                isGroupUserSearching = query.isNotEmpty(),
                groupUserSearchError = null,
            )
        }
        if (query.isEmpty()) return

        groupUserSearchJob = viewModelScope.launch {
            delay(GROUP_USER_SEARCH_DEBOUNCE_MILLIS)
            when (val result = repository.searchUsers(query)) {
                is ChatResult.Success -> mutableState.update {
                    if (it.groupUserQuery.trim() == query) {
                        it.copy(
                            groupUserResults = result.value,
                            isGroupUserSearching = false,
                            groupUserSearchError = null,
                        )
                    } else {
                        it
                    }
                }
                is ChatResult.Failure -> mutableState.update {
                    if (it.groupUserQuery.trim() == query) {
                        it.copy(
                            isGroupUserSearching = false,
                            groupUserSearchError = result.message,
                        )
                    } else {
                        it
                    }
                }
            }
        }
    }

    fun removeGroupMember(userId: String) = groupMutation {
        val conversationId = mutableState.value.conversationId ?: return@groupMutation ChatResult.Failure("گروه یافت نشد", false)
        repository.removeGroupMember(conversationId, userId)
    }

    fun setGroupAdmin(userId: String, makeAdmin: Boolean) = groupMutation {
        val conversationId = mutableState.value.conversationId ?: return@groupMutation ChatResult.Failure("گروه یافت نشد", false)
        repository.setGroupAdmin(conversationId, userId, makeAdmin)
    }

    fun setGroupInviteEnabled(enabled: Boolean) = groupMutation {
        val conversationId = mutableState.value.conversationId ?: return@groupMutation ChatResult.Failure("گروه یافت نشد", false)
        repository.setGroupInviteEnabled(conversationId, enabled)
    }

    fun regenerateGroupInvite() = groupMutation {
        val conversationId = mutableState.value.conversationId ?: return@groupMutation ChatResult.Failure("گروه یافت نشد", false)
        repository.regenerateGroupInvite(conversationId)
    }

    fun leaveGroup(onComplete: (Boolean) -> Unit) = terminalGroupMutation(onComplete) { conversationId ->
        repository.leaveGroup(conversationId)
    }

    fun deleteGroup(onComplete: (Boolean) -> Unit) = terminalGroupMutation(onComplete) { conversationId ->
        repository.deleteGroup(conversationId)
    }

    private fun groupMutation(block: suspend () -> ChatResult<*>) {
        if (mutableState.value.isGroupLoading) return
        viewModelScope.launch {
            mutableState.update { it.copy(isGroupLoading = true, groupError = null) }
            when (val result = block()) {
                is ChatResult.Success -> {
                    mutableState.update { it.copy(isGroupLoading = false) }
                    loadedGroupId = null
                    loadGroupDetails()
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isGroupLoading = false, groupError = result.message)
                }
            }
        }
    }

    private fun terminalGroupMutation(
        onComplete: (Boolean) -> Unit,
        block: suspend (String) -> ChatResult<Unit>,
    ) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            mutableState.update { it.copy(isGroupLoading = true, groupError = null) }
            when (val result = block(conversationId)) {
                is ChatResult.Success -> onComplete(true)
                is ChatResult.Failure -> {
                    mutableState.update { it.copy(isGroupLoading = false, groupError = result.message) }
                    onComplete(false)
                }
            }
        }
    }

    fun cancelTransfer(message: Message) {
        viewModelScope.launch {
            when (val result = repository.cancelTransfer(message.conversationId, message.clientId)) {
                is ChatResult.Success -> Unit
                is ChatResult.Failure -> mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun setForeground(active: Boolean) {
        viewModelScope.launch {
            repository.setForeground(active)
            val convId = mutableState.value.conversationId
            if (convId != null) {
                repository.setConversationActive(convId, active && isConversationVisible)
            }
        }
    }

    fun loadBlockStatus(userId: String, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            when (val result = repository.getBlockStatus(userId, forceRefresh)) {
                is ChatResult.Success -> mutableState.update {
                    it.copy(blockStatus = result.value, isModerationLoading = false, moderationError = null)
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isModerationLoading = false, moderationError = result.message)
                }
            }
        }
    }

    fun toggleBlock(userId: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            mutableState.update { it.copy(isModerationLoading = true, moderationError = null) }
            val result = if (mutableState.value.blockStatus?.isBlocked == true) {
                repository.unblockUser(userId)
            } else {
                repository.blockUser(userId)
            }
            when (result) {
                is ChatResult.Success -> {
                    loadBlockStatus(userId, forceRefresh = true)
                    onComplete(true)
                }
                is ChatResult.Failure -> {
                    mutableState.update { it.copy(isModerationLoading = false, moderationError = result.message) }
                    onComplete(false)
                }
            }
        }
    }

    fun reportUser(
        userId: String,
        reason: ModerationReason,
        additionalDetails: String?,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            mutableState.update { it.copy(isModerationLoading = true, moderationError = null) }
            when (val result = repository.reportUser(userId, reason, additionalDetails)) {
                is ChatResult.Success -> {
                    mutableState.update { it.copy(isModerationLoading = false) }
                    onComplete(true)
                }
                is ChatResult.Failure -> {
                    mutableState.update { it.copy(isModerationLoading = false, moderationError = result.message) }
                    onComplete(false)
                }
            }
        }
    }

    fun acceptMessageRequest() {
        val conversationId = mutableState.value.conversationId ?: return
        if (mutableState.value.isRequestActionInFlight) return
        viewModelScope.launch {
            mutableState.update { it.copy(isRequestActionInFlight = true, error = null) }
            when (val result = repository.acceptMessageRequest(conversationId)) {
                is ChatResult.Success -> {
                    mutableState.update { cur ->
                        cur.copy(
                            isRequestActionInFlight = false,
                            conversation = cur.conversation?.copy(
                                isMessageRequest = false,
                                requestStatus = "accepted",
                                canSendMessage = true,
                                lockReason = null,
                            ),
                        )
                    }
                    refresh()
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isRequestActionInFlight = false, error = result.message)
                }
            }
        }
    }

    fun rejectMessageRequest(onRejected: () -> Unit = {}) {
        val conversationId = mutableState.value.conversationId ?: return
        if (mutableState.value.isRequestActionInFlight) return
        viewModelScope.launch {
            mutableState.update { it.copy(isRequestActionInFlight = true, error = null) }
            when (val result = repository.rejectMessageRequest(conversationId)) {
                is ChatResult.Success -> {
                    mutableState.update { it.copy(isRequestActionInFlight = false) }
                    onRejected()
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isRequestActionInFlight = false, error = result.message)
                }
            }
        }
    }

    fun rejectAndBlockMessageRequest(onDone: () -> Unit = {}) {
        val conversationId = mutableState.value.conversationId ?: return
        if (mutableState.value.isRequestActionInFlight) return
        viewModelScope.launch {
            mutableState.update { it.copy(isRequestActionInFlight = true, error = null) }
            when (val result = repository.rejectAndBlockMessageRequest(conversationId)) {
                is ChatResult.Success -> {
                    mutableState.update { it.copy(isRequestActionInFlight = false) }
                    onDone()
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isRequestActionInFlight = false, error = result.message)
                }
            }
        }
    }

    fun cancelMessageRequest() {
        val conversationId = mutableState.value.conversationId ?: return
        if (mutableState.value.isRequestActionInFlight) return
        viewModelScope.launch {
            mutableState.update { it.copy(isRequestActionInFlight = true, error = null) }
            when (val result = repository.cancelMessageRequest(conversationId)) {
                is ChatResult.Success -> {
                    mutableState.update { cur ->
                        cur.copy(
                            isRequestActionInFlight = false,
                            conversation = cur.conversation?.copy(
                                requestStatus = "cancelled",
                                canSendMessage = false,
                                lockReason = "request_cancelled",
                            ),
                        )
                    }
                    refresh()
                }
                is ChatResult.Failure -> mutableState.update {
                    it.copy(isRequestActionInFlight = false, error = result.message)
                }
            }
        }
    }

    fun toggleMute() {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            when (val result = repository.toggleConversationFlag(conversationId, "mute")) {
                is ChatResult.Success -> mutableState.update { it.copy(conversation = result.value) }
                is ChatResult.Failure -> mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun togglePinned(message: Message) {
        val conversationId = mutableState.value.conversationId ?: return
        val messageId = message.serverId ?: return
        viewModelScope.launch {
            val result = if (message.isPinned) {
                repository.unpinMessage(conversationId, messageId)
            } else {
                repository.pinMessage(conversationId, messageId)
            }
            when (result) {
                is ChatResult.Success -> loadPinnedMessages()
                is ChatResult.Failure -> mutableState.update { it.copy(error = result.message) }
            }
        }
    }

    fun setSecretAutoDelete(seconds: Int) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            repository.setSecretAutoDeleteSeconds(conversationId, seconds)
            autoDeleteEnabledAtEpochMillis = if (seconds > 0) System.currentTimeMillis() else 0L
            mutableState.update { it.copy(secretAutoDeleteSeconds = seconds) }
            scheduleSecretAutoDelete(mutableState.value.messages, seconds)
        }
    }

    fun computeSafetyNumber(onResult: (String?) -> Unit = {}) {
        val conversationId = mutableState.value.conversationId ?: return
        viewModelScope.launch {
            mutableState.update { it.copy(isSafetyNumberLoading = true) }
            val number = repository.computeSecretSafetyNumber(conversationId)
            mutableState.update { it.copy(isSafetyNumberLoading = false, secretSafetyNumber = number) }
            onResult(number)
        }
    }

    private fun scheduleSecretAutoDelete(messages: List<Message>, seconds: Int) {
        if (seconds <= 0) {
            autoDeleteJobs.values.forEach { it.cancel() }
            autoDeleteJobs.clear()
            return
        }
        val conversationId = mutableState.value.conversationId ?: return
        val enabledAt = autoDeleteEnabledAtEpochMillis
        if (enabledAt <= 0L) return
        val now = System.currentTimeMillis()

        for (message in messages) {
            val targetId = message.serverId ?: message.clientId
            // Strictly apply auto-delete ONLY to messages created after the timer was enabled
            if (message.createdAtEpochMillis < enabledAt) continue
            if (message.status == MessageStatus.PENDING || message.status == MessageStatus.FAILED) continue

            // Auto-delete countdown starts when the message is read (MessageStatus.READ) or displayed
            val isReadOrSeen = message.status == MessageStatus.READ || !message.isMine
            if (!isReadOrSeen) continue

            viewModelScope.launch {
                val expiresAt = repository.getOrSetSecretMessageExpiresAtMillis(
                    conversationId = conversationId,
                    messageId = targetId,
                    seconds = seconds,
                    nowMillis = now,
                )
                if (expiresAt <= 0L) return@launch
                val delayMs = (expiresAt - System.currentTimeMillis()).coerceAtLeast(0L)
                // Delegate deletion timer to repository scope so navigating away from
                // the chat screen does NOT cancel self-destruct countdowns.
                repository.scheduleSecretMessageDeletion(message, delayMs)
            }
        }
    }

    override fun onCleared() {
        autoDeleteJobs.values.forEach { it.cancel() }
        autoDeleteJobs.clear()
        autoDeleteEnabledAtEpochMillis = 0L
        messageReadOrShownTimestamps.clear()
        mutableState.value.conversationId?.let { conversationId ->
            viewModelScope.launch { repository.setConversationActive(conversationId, false) }
        }
        super.onCleared()
    }
}

private object EmptyGifCatalog : GifCatalog {
    override suspend fun trending(limit: Int): List<GifItem> = emptyList()
    override suspend fun search(query: String, limit: Int): List<GifItem> = emptyList()
}
