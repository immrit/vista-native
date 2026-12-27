package ir.coffevista.vista_native.features.chat

import ir.coffevista.vista_native.core.common.ConnectionTransport
import ir.coffevista.vista_native.core.datastore.SettingsPreferenceStore
import ir.coffevista.vista_native.core.datastore.SettingsPreferences
import ir.coffevista.vista_native.core.model.auth.AuthPayload
import ir.coffevista.vista_native.core.network.NetworkMonitor
import ir.coffevista.vista_native.core.network.NetworkState
import ir.coffevista.vista_native.core.security.SessionStore
import ir.coffevista.vista_native.core.security.StoredSession
import ir.coffevista.vista_native.core.testing.MainDispatcherRule
import ir.coffevista.vista_native.features.chat.domain.model.Attachment
import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import ir.coffevista.vista_native.features.chat.domain.model.BlockStatus
import ir.coffevista.vista_native.features.chat.domain.model.ChatAttachmentDraft
import ir.coffevista.vista_native.features.chat.domain.model.ChatUser
import ir.coffevista.vista_native.features.chat.domain.model.Conversation
import ir.coffevista.vista_native.features.chat.domain.model.ConversationType
import ir.coffevista.vista_native.features.chat.domain.model.DownloadState
import ir.coffevista.vista_native.features.chat.domain.model.DownloadTask
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.domain.model.MessageContent
import ir.coffevista.vista_native.features.chat.domain.model.MessageStatus
import ir.coffevista.vista_native.features.chat.domain.model.ModerationReason
import ir.coffevista.vista_native.features.chat.domain.model.Page
import ir.coffevista.vista_native.features.chat.domain.model.PaginationCursor
import ir.coffevista.vista_native.features.chat.domain.model.ProfileNote
import ir.coffevista.vista_native.features.chat.domain.model.RealtimeConnectionState
import ir.coffevista.vista_native.features.chat.domain.model.TransferState
import ir.coffevista.vista_native.features.chat.domain.repository.ChatRepository
import ir.coffevista.vista_native.features.chat.domain.repository.ChatResult
import ir.coffevista.vista_native.features.chat.presentation.messages.MessagesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MessagesViewModelBindTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `switching conversations within same account preserves init fields`() =
        runTest(mainDispatcherRule.dispatcher) {
            val session = FakeSessionStore(
                StoredSession(
                    accessToken = "tok-a",
                    refreshToken = "ref-a",
                    userId = "user-a",
                    expiresAtEpochSeconds = 9999L,
                    profileCompleted = true,
                    passwordRequired = false,
                    displayName = "علی",
                ),
            )
            val prefs = SettingsPreferences(locale = "fa", autoDownloadWifi = true, autoDownloadCellular = false)
            val settings = FakeSettingsStore(prefs)
            val network = FakeNetworkMonitor(ConnectionTransport.CELLULAR)
            val repo = BindTestRepository()
            val vm = MessagesViewModel(
                repository = repo,
                sessionStore = session,
                settingsPreferenceStore = settings,
                networkMonitor = network,
            )
            advanceUntilIdle()

            vm.bind("conv-1")
            advanceUntilIdle()
            vm.bind("conv-2")
            advanceUntilIdle()

            val state = vm.state.value
            assertEquals("user-a", state.currentUserId)
            assertEquals("علی", state.currentUserDisplayName)
            assertEquals(prefs, state.settingsPreferences)
            assertEquals(ConnectionTransport.CELLULAR, state.connectionTransport)
        }

    @Test
    fun `switching account resets init-scoped fields to new account`() =
        runTest(mainDispatcherRule.dispatcher) {
            val session = FakeSessionStore(
                StoredSession(
                    accessToken = "tok-a",
                    refreshToken = "ref-a",
                    userId = "user-a",
                    expiresAtEpochSeconds = 9999L,
                    profileCompleted = true,
                    passwordRequired = false,
                    displayName = "کاربر الف",
                ),
            )
            val customPrefs = SettingsPreferences(autoDownloadCellular = false)
            val settings = FakeSettingsStore(customPrefs)
            val network = FakeNetworkMonitor(ConnectionTransport.CELLULAR)
            val repo = BindTestRepository()
            val vm = MessagesViewModel(
                repository = repo,
                sessionStore = session,
                settingsPreferenceStore = settings,
                networkMonitor = network,
            )
            advanceUntilIdle()

            vm.bind("conv-a")
            advanceUntilIdle()

            session.current = StoredSession(
                accessToken = "tok-b",
                refreshToken = "ref-b",
                userId = "user-b",
                expiresAtEpochSeconds = 9999L,
                profileCompleted = true,
                passwordRequired = false,
                displayName = "کاربر ب",
            )
            vm.bind("conv-b")
            advanceUntilIdle()

            val state = vm.state.value
            assertEquals("user-b", state.currentUserId)
            assertEquals("کاربر ب", state.currentUserDisplayName)
            assertEquals(SettingsPreferences(), state.settingsPreferences)
            assertEquals(ConnectionTransport.WIFI, state.connectionTransport)
        }

    @Test
    fun `optimistic pending messages survive canonical redirect but do not leak to unrelated chat`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repo = BindTestRepository()
            repo.canonicalMap["peer-1"] = Conversation(
                accountId = "user-a",
                id = "canonical-1",
                type = ConversationType.PRIVATE,
                title = "دوست",
                avatarUrl = null,
                peerId = "peer-1",
                lastMessage = "",
                lastMessageAtEpochMillis = 1L,
                unreadCount = 0,
                isArchived = false,
                isPinned = false,
                isMuted = false,
                requestStatus = null,
            )
            repo.sendDeferred = true
            val vm = MessagesViewModel(repository = repo)
            vm.bind("peer-1")
            advanceUntilIdle()

            vm.send("در حال ارسال") {}
            advanceUntilIdle()
            assertTrue(vm.state.value.messages.any { (it.content as? MessageContent.Text)?.value == "در حال ارسال" })

            // Switch to unrelated chat -> pending message must NOT leak.
            vm.bind("unrelated-conv")
            advanceUntilIdle()
            assertFalse(vm.state.value.messages.any { (it.content as? MessageContent.Text)?.value == "در حال ارسال" })
        }

    @Test
    fun `download progress ticks do not re-emit state messages or rerun auto-download`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repo = BindTestRepository()
            val mediaMessage = Message(
                accountId = "user-a",
                conversationId = "conv-1",
                clientId = "c-media",
                serverId = "s-media",
                senderId = "peer",
                content = MessageContent.Text(""),
                createdAtEpochMillis = 10L,
                status = MessageStatus.SENT,
                isMine = false,
                attachment = Attachment(
                    kind = AttachmentKind.IMAGE,
                    remoteUrl = "https://cdn.example.com/a.jpg",
                    localUri = null,
                    fileName = "a.jpg",
                    mimeType = "image/jpeg",
                    sizeBytes = 1024L,
                    transferState = TransferState.COMPLETE,
                ),
            )
            repo.messagesFlowFor("conv-1").value = listOf(mediaMessage)
            val vm = MessagesViewModel(
                repository = repo,
                settingsPreferenceStore = FakeSettingsStore(SettingsPreferences(autoDownloadWifi = true)),
                networkMonitor = FakeNetworkMonitor(ConnectionTransport.WIFI),
            )
            vm.bind("conv-1")
            advanceUntilIdle()

            val initialStartCalls = repo.startDownloadCalls
            val messagesRefBefore = vm.state.value.messages

            repo.downloadsFlowFor("conv-1").value = listOf(
                DownloadTask(
                    accountId = "user-a",
                    conversationId = "conv-1",
                    messageId = "s-media",
                    localUri = null,
                    mimeType = "image/jpeg",
                    fileName = "a.jpg",
                    receivedBytes = 256L,
                    totalBytes = 1024L,
                    state = DownloadState.DOWNLOADING,
                    attempts = 1,
                ),
            )
            advanceUntilIdle()
            repo.downloadsFlowFor("conv-1").value = listOf(
                DownloadTask(
                    accountId = "user-a",
                    conversationId = "conv-1",
                    messageId = "s-media",
                    localUri = null,
                    mimeType = "image/jpeg",
                    fileName = "a.jpg",
                    receivedBytes = 768L,
                    totalBytes = 1024L,
                    state = DownloadState.DOWNLOADING,
                    attempts = 1,
                ),
            )
            advanceUntilIdle()

            assertTrue(vm.state.value.messages === messagesRefBefore)
            assertEquals(initialStartCalls, repo.startDownloadCalls)
            assertEquals(0.75f, vm.downloadsFlow.value["s-media"]?.progress)
        }

    @Test
    fun `forwardTargetsObserver is active only between start and stop`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repo = BindTestRepository()
            val vm = MessagesViewModel(repository = repo)
            vm.bind("conv-1")
            advanceUntilIdle()

            assertEquals(0, repo.activeConversationSubscribers)

            vm.startObservingForwardTargets()
            advanceUntilIdle()
            assertEquals(1, repo.activeConversationSubscribers)

            vm.stopObservingForwardTargets()
            advanceUntilIdle()
            assertEquals(0, repo.activeConversationSubscribers)
        }

    @Test
    fun `acknowledgeVisibleUnread handles conversation unreadCount and suppresses stale msg to conv race`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repo = BindTestRepository()
            val convFlow = repo.conversationFlowFor("conv-unread")
            val msgFlow = repo.messagesFlowFor("conv-unread")
            val baseConv = Conversation(
                accountId = "user-a",
                id = "conv-unread",
                type = ConversationType.PRIVATE,
                title = "دوست",
                avatarUrl = null,
                peerId = "peer-u",
                lastMessage = "سلام",
                lastMessageAtEpochMillis = 100L,
                unreadCount = 2,
                isArchived = false,
                isPinned = false,
                isMuted = false,
                requestStatus = null,
            )
            // Loaded messages are already READ, yet conversation.unreadCount > 0.
            convFlow.value = baseConv
            msgFlow.value = listOf(
                Message(
                    accountId = "user-a",
                    conversationId = "conv-unread",
                    clientId = "m-1",
                    serverId = "s-1",
                    senderId = "peer-u",
                    content = MessageContent.Text("سلام"),
                    createdAtEpochMillis = 100L,
                    status = MessageStatus.READ,
                    isMine = false,
                ),
            )
            val vm = MessagesViewModel(repository = repo)
            vm.bind("conv-unread")
            vm.setConversationVisible("conv-unread", true)
            advanceUntilIdle()
            assertEquals(1, repo.markReadCalls)

            // Same unread snapshot must NOT fire duplicate markRead.
            convFlow.value = baseConv.copy(unreadCount = 2)
            advanceUntilIdle()
            assertEquals(1, repo.markReadCalls)

            // Reset to 0 then new unread arrives in same visible session -> re-fires!
            convFlow.value = baseConv.copy(unreadCount = 0)
            advanceUntilIdle()
            convFlow.value = baseConv.copy(unreadCount = 1, lastMessageAtEpochMillis = 200L)
            advanceUntilIdle()
            assertEquals(2, repo.markReadCalls)

            // Pure signature check: stale conversation timestamp (T0 < T1) suppressed while msg: snapshot armed
            assertEquals(
                null,
                MessagesViewModel.computeUnreadSignature(
                    conversationId = "conv-unread",
                    messages = msgFlow.value,
                    conversation = baseConv.copy(unreadCount = 1, lastMessageAtEpochMillis = 150L),
                    armedMsgSnapshot = "conv-unread" to 200L,
                ),
            )
        }

    @Test
    fun `re-entering chat and forced refresh during in-flight fetch never drop sync`() =
        runTest(mainDispatcherRule.dispatcher) {
            val repo = BindTestRepository()
            val firstFetchGate = kotlinx.coroutines.CompletableDeferred<Unit>()
            repo.refreshGate = firstFetchGate
            val vm = MessagesViewModel(repository = repo)

            vm.bind("conv-notif")
            testScheduler.runCurrent()
            // First refresh is in-flight behind firstFetchGate
            assertEquals(1, repo.refreshCalls)

            // Re-entering via notification tap / ON_RESUME while first refresh is in flight
            vm.bind("conv-notif")
            vm.setConversationVisible("conv-notif", true)
            testScheduler.runCurrent()
            assertEquals(1, repo.refreshCalls)

            // Release gate -> chained follow-up refresh MUST fire automatically!
            repo.refreshGate = null
            firstFetchGate.complete(Unit)
            advanceUntilIdle()
            assertEquals(2, repo.refreshCalls)

            // Going background then returning to foreground MUST refresh immediately (ignoring TTL)
            vm.setConversationVisible("conv-notif", false)
            vm.setConversationVisible("conv-notif", true)
            advanceUntilIdle()
            assertEquals(3, repo.refreshCalls)
        }

    private class FakeSessionStore(var current: StoredSession?) : SessionStore {
        override fun read(): StoredSession? = current
        override fun save(payload: AuthPayload) = Unit
        override fun markPasswordConfigured() = Unit
        override fun markProfileCompleted() = Unit
        override fun isBiometricEnabled(): Boolean = false
        override fun setBiometricEnabled(enabled: Boolean) = Unit
        override fun clear() {
            current = null
        }
    }

    private class FakeSettingsStore(initial: SettingsPreferences) : SettingsPreferenceStore {
        private val flow = MutableStateFlow(initial)
        override val preferences: Flow<SettingsPreferences> = flow
        override suspend fun update(transform: (SettingsPreferences) -> SettingsPreferences) {
            flow.value = transform(flow.value)
        }
    }

    private class FakeNetworkMonitor(initial: ConnectionTransport) : NetworkMonitor {
        override val state: StateFlow<NetworkState> = MutableStateFlow(NetworkState.ONLINE)
        override val transport: StateFlow<ConnectionTransport> = MutableStateFlow(initial)
        override fun currentState(): NetworkState = state.value
        override fun currentTransport(): ConnectionTransport = transport.value
    }

    private class BindTestRepository : ChatRepository {
        override val realtimeState: StateFlow<RealtimeConnectionState> =
            MutableStateFlow(RealtimeConnectionState.CONNECTED)
        private val messagesByConv = mutableMapOf<String, MutableStateFlow<List<Message>>>()
        private val downloadsByConv = mutableMapOf<String, MutableStateFlow<List<DownloadTask>>>()
        private val conversationsFlow = MutableStateFlow<List<Conversation>>(emptyList())
        private val conversationFlows = mutableMapOf<String, MutableStateFlow<Conversation?>>()
        val canonicalMap = mutableMapOf<String, Conversation>()
        var sendDeferred = false
        var startDownloadCalls = 0
        var markReadCalls = 0
        var refreshCalls = 0
        var refreshGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null
        var activeConversationSubscribers = 0

        fun conversationFlowFor(convId: String): MutableStateFlow<Conversation?> =
            conversationFlows.getOrPut(convId) {
                MutableStateFlow(canonicalMap.values.firstOrNull { it.id == convId })
            }

        fun messagesFlowFor(convId: String): MutableStateFlow<List<Message>> =
            messagesByConv.getOrPut(convId) { MutableStateFlow(emptyList()) }

        fun downloadsFlowFor(convId: String): MutableStateFlow<List<DownloadTask>> =
            downloadsByConv.getOrPut(convId) { MutableStateFlow(emptyList()) }

        override fun observeConversations(includeArchived: Boolean): Flow<List<Conversation>> =
            conversationsFlow
                .onStart { activeConversationSubscribers++ }
                .onCompletion { activeConversationSubscribers-- }

        override suspend fun refreshConversations(reset: Boolean) =
            ChatResult.Success(Page(emptyList<Conversation>(), PaginationCursor(null), false))

        override suspend fun loadMoreConversations() =
            ChatResult.Success(Page(emptyList<Conversation>(), PaginationCursor(null), false))

        override fun observeSuggestedUsers(): Flow<List<ChatUser>> = flowOf(emptyList())
        override suspend fun searchUsers(query: String) = ChatResult.Success(emptyList<ChatUser>())
        override suspend fun createConversation(peerId: String, isSecret: Boolean) =
            ChatResult.Failure("n/a", false)

        override suspend fun findConversationByPeer(peerId: String, isSecret: Boolean): Conversation? =
            canonicalMap[peerId]

        override fun observeProfileNotes(): Flow<List<ProfileNote>> = flowOf(emptyList())
        override suspend fun refreshProfileNotes() = ChatResult.Success(Unit)
        override suspend fun upsertOwnProfileNote(content: String) = ChatResult.Failure("n/a", false)
        override suspend fun deleteOwnProfileNote() = ChatResult.Success(Unit)
        override fun observeMessages(conversationId: String): Flow<List<Message>> = messagesFlowFor(conversationId)
        override fun observeConversation(conversationId: String): Flow<Conversation?> =
            conversationFlowFor(conversationId)

        override suspend fun refreshMessages(conversationId: String): ChatResult<Page<Message>> {
            refreshCalls++
            refreshGate?.await()
            return ChatResult.Success(Page(emptyList<Message>(), PaginationCursor(null), false))
        }

        override suspend fun loadOlderMessages(conversationId: String) =
            ChatResult.Success(Page(emptyList<Message>(), PaginationCursor(null), false))

        override suspend fun searchMessages(conversationId: String, query: String) =
            ChatResult.Success(emptyList<Message>())

        override suspend fun sendText(conversationId: String, text: String, clientId: String?): ChatResult<Message> {
            if (sendDeferred) {
                return ChatResult.Failure("deferred", retryable = true)
            }
            return ChatResult.Success(
                Message(
                    accountId = "user-a",
                    conversationId = conversationId,
                    clientId = clientId ?: "c-1",
                    serverId = "s-1",
                    senderId = "user-a",
                    content = MessageContent.Text(text),
                    createdAtEpochMillis = 1L,
                    status = MessageStatus.SENT,
                    isMine = true,
                ),
            )
        }

        override suspend fun sendAttachment(conversationId: String, draft: ChatAttachmentDraft) =
            ChatResult.Failure("n/a", false)

        override suspend fun sendRemoteGif(conversationId: String, url: String) =
            ChatResult.Failure("n/a", false)

        override suspend fun retryMessage(conversationId: String, clientId: String) =
            ChatResult.Failure("n/a", false)

        override suspend fun cancelTransfer(conversationId: String, clientId: String) = ChatResult.Success(Unit)

        override fun observeDownloads(conversationId: String): Flow<List<DownloadTask>> =
            downloadsFlowFor(conversationId)

        override suspend fun startDownload(message: Message): ChatResult<DownloadTask> {
            startDownloadCalls++
            return ChatResult.Failure("n/a", false)
        }

        override suspend fun markRead(conversationId: String): ChatResult<Unit> {
            markReadCalls++
            return ChatResult.Success(Unit)
        }
        override suspend fun sendTyping(conversationId: String) = ChatResult.Success(Unit)
        override suspend fun setConversationActive(conversationId: String, active: Boolean) = ChatResult.Success(Unit)
        override suspend fun toggleConversationFlag(conversationId: String, flag: String) =
            ChatResult.Failure("n/a", false)

        override suspend fun acceptMessageRequest(conversationId: String) = ChatResult.Success(Unit)
        override suspend fun rejectMessageRequest(conversationId: String) = ChatResult.Success(Unit)
        override suspend fun editMessage(message: Message, content: String) = ChatResult.Success(Unit)
        override suspend fun deleteMessage(message: Message, forEveryone: Boolean) = ChatResult.Success(Unit)
        override suspend fun forwardMessage(messageId: String, targetConversationId: String) =
            ChatResult.Failure("n/a", false)

        override suspend fun toggleReaction(message: Message, emoji: String) = ChatResult.Success(Unit)
        override suspend fun getPinnedMessages(conversationId: String) = ChatResult.Success(emptyList<Message>())
        override fun observeSharedMedia(conversationId: String): Flow<List<Message>> = flowOf(emptyList())
        override suspend fun pinMessage(conversationId: String, messageId: String) = ChatResult.Success(Unit)
        override suspend fun unpinMessage(conversationId: String, messageId: String) = ChatResult.Success(Unit)
        override suspend fun blockUser(userId: String) = ChatResult.Success(Unit)
        override suspend fun unblockUser(userId: String) = ChatResult.Success(Unit)
        override suspend fun getBlockStatus(userId: String, forceRefresh: Boolean) =
            ChatResult.Success(BlockStatus(isBlocked = false, isBlockedBy = false))

        override suspend fun reportUser(userId: String, reason: ModerationReason, additionalDetails: String?) =
            ChatResult.Success(Unit)

        override suspend fun setForeground(foreground: Boolean) = Unit
        override suspend fun reconcileNotification(payload: Map<String, String>) = ChatResult.Success(Unit)
        override suspend fun clearAccount(accountId: String) = Unit
    }
}
