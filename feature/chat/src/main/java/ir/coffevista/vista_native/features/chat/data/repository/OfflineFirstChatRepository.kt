package ir.coffevista.vista_native.features.chat.data.repository

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import ir.coffevista.vista_native.core.model.note.ProfileNoteBridge
import ir.coffevista.vista_native.core.model.note.SharedProfileNote
import ir.coffevista.vista_native.core.common.looksLikeJsonPayload
import ir.coffevista.vista_native.core.common.toSafeUserError
import ir.coffevista.vista_native.core.network.BackendErrorParser
import ir.coffevista.vista_native.core.network.RemoteFailure
import ir.coffevista.vista_native.core.common.NotificationRuntimeCoordinator
import ir.coffevista.vista_native.features.chat.data.local.ChatDao
import ir.coffevista.vista_native.features.chat.data.local.ConversationEntity
import ir.coffevista.vista_native.features.chat.data.local.FrequentShareConversationRow
import ir.coffevista.vista_native.features.chat.data.local.MessageEntity
import ir.coffevista.vista_native.features.chat.data.local.PendingOperationEntity
import ir.coffevista.vista_native.features.chat.data.local.ProfileNoteEntity
import ir.coffevista.vista_native.features.chat.data.local.RemoteKeyEntity
import ir.coffevista.vista_native.features.chat.data.local.TombstoneEntity
import ir.coffevista.vista_native.features.chat.data.local.TransferProgressRow
import ir.coffevista.vista_native.features.chat.data.local.TransferTaskEntity
import ir.coffevista.vista_native.features.chat.data.mapper.toDomain
import ir.coffevista.vista_native.features.chat.data.mapper.toEntity
import ir.coffevista.vista_native.features.chat.data.mapper.toReactionMap
import ir.coffevista.vista_native.features.chat.data.mapper.toReactionsStorageString
import ir.coffevista.vista_native.features.chat.data.mapper.epochMillisOrNull
import ir.coffevista.vista_native.features.chat.data.mapper.resolvedAvatarUrl
import ir.coffevista.vista_native.features.chat.data.mapper.wireName
import ir.coffevista.vista_native.features.chat.data.realtime.ChatRealtimeCoordinator
import ir.coffevista.vista_native.features.chat.data.realtime.RealtimeEvent
import ir.coffevista.vista_native.features.chat.data.remote.ActiveConversationRequest
import ir.coffevista.vista_native.features.chat.data.remote.BatchReactionsRequest
import ir.coffevista.vista_native.features.chat.data.remote.BlockStatusDto
import ir.coffevista.vista_native.features.chat.data.remote.ChatApi
import ir.coffevista.vista_native.features.chat.data.remote.ChatMediaUploader
import ir.coffevista.vista_native.features.chat.data.remote.ChatMediaDownloader
import ir.coffevista.vista_native.features.chat.data.remote.CreateConversationRequest
import ir.coffevista.vista_native.features.chat.data.remote.CreateGroupRequest
import ir.coffevista.vista_native.features.chat.data.remote.EditMessageRequest
import ir.coffevista.vista_native.features.chat.data.remote.ForwardMessageRequest
import ir.coffevista.vista_native.features.chat.data.remote.GroupInviteRequest
import ir.coffevista.vista_native.features.chat.data.remote.GroupInviteDto
import ir.coffevista.vista_native.features.chat.data.remote.GroupInfoDto
import ir.coffevista.vista_native.features.chat.data.remote.GroupJoinRequestBody
import ir.coffevista.vista_native.features.chat.data.remote.GroupMembersRequest
import ir.coffevista.vista_native.features.chat.data.remote.OneTimePreKeyDto
import ir.coffevista.vista_native.features.chat.data.remote.hasMoreForPagination
import ir.coffevista.vista_native.features.chat.data.remote.isAdminFor
import ir.coffevista.vista_native.features.chat.data.remote.ReactionRequest
import ir.coffevista.vista_native.features.chat.data.remote.ReportUserRequest
import ir.coffevista.vista_native.features.chat.data.remote.ProfileBatchRequest
import ir.coffevista.vista_native.features.chat.data.remote.ProfileDto
import ir.coffevista.vista_native.features.chat.data.remote.ProfileNoteDto
import ir.coffevista.vista_native.features.chat.data.remote.ReactionDto
import ir.coffevista.vista_native.features.chat.data.remote.ReactionUpdateDto
import ir.coffevista.vista_native.features.chat.data.remote.SendMessageRequest
import ir.coffevista.vista_native.features.chat.data.remote.SetGroupAdminRequest
import ir.coffevista.vista_native.features.chat.data.remote.TargetUserRequest
import ir.coffevista.vista_native.features.chat.data.remote.UnpinMessageRequest
import ir.coffevista.vista_native.features.chat.data.remote.UpdateGroupRequest
import ir.coffevista.vista_native.features.chat.data.remote.UploadPreKeysRequest
import ir.coffevista.vista_native.features.chat.data.remote.UpsertProfileNoteRequest
import ir.coffevista.vista_native.features.chat.data.security.wipeDecryptedMediaCache
import ir.coffevista.vista_native.features.chat.domain.model.Attachment
import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import ir.coffevista.vista_native.features.chat.domain.model.BlockStatus
import ir.coffevista.vista_native.features.chat.domain.model.ChatAttachmentDraft
import ir.coffevista.vista_native.features.chat.domain.model.ChatUser
import ir.coffevista.vista_native.features.chat.domain.model.ChatPartnerProfile
import ir.coffevista.vista_native.features.chat.domain.model.Conversation
import ir.coffevista.vista_native.features.chat.domain.model.ConversationType
import ir.coffevista.vista_native.features.chat.domain.model.DownloadState
import ir.coffevista.vista_native.features.chat.domain.model.DownloadTask
import ir.coffevista.vista_native.features.chat.domain.model.DuelInviteParser
import ir.coffevista.vista_native.features.chat.domain.model.DuelPreview
import ir.coffevista.vista_native.features.chat.domain.model.DuelPreviewPlayer
import ir.coffevista.vista_native.features.chat.domain.model.MergeSource
import ir.coffevista.vista_native.features.chat.domain.model.GroupInfo
import ir.coffevista.vista_native.features.chat.domain.model.GroupInvitePreview
import ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequest
import ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestState
import ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestStatus
import ir.coffevista.vista_native.features.chat.domain.model.GroupMember
import ir.coffevista.vista_native.features.chat.domain.model.MyGroupJoinRequest
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.domain.model.MessageContent
import ir.coffevista.vista_native.features.chat.domain.model.MessageStatus
import ir.coffevista.vista_native.features.chat.domain.model.ModerationReason
import ir.coffevista.vista_native.features.chat.domain.model.Page
import ir.coffevista.vista_native.features.chat.domain.model.ProfileNote
import ir.coffevista.vista_native.features.chat.domain.model.SharedPostParser
import ir.coffevista.vista_native.features.chat.domain.model.PresenceState
import ir.coffevista.vista_native.features.chat.domain.model.PaginationCursor
import ir.coffevista.vista_native.features.chat.domain.model.RealtimeConnectionState
import ir.coffevista.vista_native.features.chat.domain.model.StructuredMessageFormatter
import ir.coffevista.vista_native.features.chat.domain.model.TransferState
import ir.coffevista.vista_native.features.chat.domain.model.inboxPreviewText
import ir.coffevista.vista_native.features.chat.domain.repository.ChatContentCipher
import ir.coffevista.vista_native.features.chat.presentation.components.isSecretLocalUri
import ir.coffevista.vista_native.features.chat.presentation.components.saveChatAttachmentToDevice
import ir.coffevista.vista_native.features.chat.domain.repository.ChatRepository
import ir.coffevista.vista_native.features.chat.domain.repository.ChatResult
import ir.coffevista.vista_native.features.chat.domain.repository.ChatSessionProvider
import java.util.UUID
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import retrofit2.HttpException

class OfflineFirstChatRepository(
    private val context: Context,
    private val api: ChatApi,
    private val dao: ChatDao,
    private val cipher: ChatContentCipher,
    private val sessionProvider: ChatSessionProvider,
    private val realtime: ChatRealtimeCoordinator,
    private val mediaUploader: ChatMediaUploader,
    private val mediaDownloader: ChatMediaDownloader,
    private val e2eeService: ir.coffevista.vista_native.features.chat.data.security.ChatE2EEService,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : ChatRepository {
    private val typing = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private val typingExpiry = ConcurrentHashMap<String, Job>()
    private val pendingRetryMutex = Mutex()
    // Refresh and prepend pagination share the same cursor. Striped mutexes
    // serialize them per account/conversation with strictly bounded memory and
    // zero map-eviction race between concurrent coroutines.
    private val messageFetchMutexStripes = Array(MUTEX_STRIPE_COUNT) { Mutex() }
    private val reactionMutexStripes = Array(MUTEX_STRIPE_COUNT) { Mutex() }
    private val secretHandshakeFramesInFlight = ConcurrentHashMap.newKeySet<String>()
    private val secretRedecryptionInFlight = ConcurrentHashMap.newKeySet<String>()
    private val secretRedecryptionKeyFingerprints = ConcurrentHashMap<String, Int>()
    private val preKeysSyncedAccounts = ConcurrentHashMap.newKeySet<String>()
    private val recoveredAccounts = ConcurrentHashMap.newKeySet<String>()
    private val cancelledTransfers = ConcurrentHashMap.newKeySet<String>()
    private val blockStatusCache = ConcurrentHashMap<String, CachedBlockStatus>()
    private val duelPreviewCache = ConcurrentHashMap<String, Pair<Long, DuelPreview>>()
    private val sessionGeneration = SessionGenerationGuard()
    private val pendingJson = Json { ignoreUnknownKeys = true }
    private val cachedFollowSuggestedUsers = MutableStateFlow<List<ChatUser>>(emptyList())
    private var activeConversationId: String? = null

    override val realtimeState: StateFlow<RealtimeConnectionState> = realtime.state

    init {
        sessionProvider.synchronize()
        scope.launch(Dispatchers.IO) {
            runCatching {
                wipeDecryptedMediaCache(context.cacheDir)
                wipeDecryptedMediaCache(context.filesDir)
            }
        }
        sessionProvider.account.value?.accountId?.let { accId ->
            if (recoveredAccounts.add(accId)) {
                mediaDownloader.recover(accId)
            }
            scope.launch { purgeDuplicateConversations(accId) }
            scope.launch(Dispatchers.IO) {
                runCatching {
                    dao.purgeLegacySystemNotices(accId)
                    dao.purgeSecurityNoticesFromNonSecretConversations(accId)
                }
                syncPreKeysBestEffort(accId)
            }
        }
        realtime.setSyncCheckHandler {
            syncFromNetwork()
        }
        realtime.setPresenceHandler { online ->
            val status = if (online) "online" else "offline"
            runCatching { api.updatePresence(ir.coffevista.vista_native.features.chat.data.remote.PresenceUpdateRequest(status)) }
        }
        realtime.start()
        ir.coffevista.vista_native.core.common.AppCacheClearNotifier.registerChatDownloadsListener {
            sessionProvider.account.value?.accountId?.let { accId ->
                scope.launch(Dispatchers.IO) {
                    runCatching { mediaDownloader.reconcileMissingFiles(accId) }
                }
            }
        }
        scope.launch {
            realtime.events.collect { event ->
                runCatching { applyRealtimeEvent(event) }
                    .onFailure { err ->
                        android.util.Log.e("ChatRepo", "Error applying realtime event ${event::class.simpleName}: ${err::class.simpleName}")
                    }
            }
        }
    }

    private suspend fun syncFromNetwork(): Boolean {
        val account = sessionProvider.account.value ?: return false
        return try {
            val convResult = refreshConversations(reset = true)
            val currentActive = activeConversationId
            val msgResult = if (currentActive != null) {
                refreshMessages(currentActive)
            } else {
                null
            }
            convResult is ChatResult.Success || msgResult is ChatResult.Success
        } catch (t: Throwable) {
            if (t is CancellationException) throw t
            false
        }
    }

    override fun observeConversations(includeArchived: Boolean): Flow<List<Conversation>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyList())
        val mappedConversations = dao.observeConversations(accountId, includeArchived)
            .distinctUntilChanged { previous, current ->
                previous.size == current.size && previous.indices.all { index ->
                    areConversationEntitiesEqual(previous[index], current[index])
                }
            }
            .map { rows ->
                val groups = rows
                    .groupBy { row ->
                        conversationPeerKey(row.type, row.peerId, row.title, row.id)
                    }
                val deduplicatedRows = groups
                    .values
                    .map { duplicates ->
                        duplicates.maxWithOrNull(
                            compareBy<ConversationEntity> { it.lastMessageAtEpochMillis ?: 0L }
                                .thenBy { it.id }
                        ) ?: duplicates.first()
                    }
                    .filter { row ->
                        row.type.equals(ConversationType.GROUP.name, ignoreCase = true) ||
                            row.lastMessageCiphertext != null ||
                            !row.lastMessageType.isNullOrBlank() ||
                            row.unreadCount > 0
                    }
                    .sortedWith(
                        compareByDescending<ConversationEntity> { it.isPinned }
                            .thenByDescending { it.lastMessageAtEpochMillis ?: 0L }
                            .thenByDescending { it.id }
                    )

                deduplicatedRows.map { row -> row.toDomain(cipher) }
            }
        return combine(mappedConversations, typing) { conversations, typingByConversation ->
            conversations.map { conversation ->
                val typingIds = typingByConversation[conversation.id].orEmpty()
                if (conversation.typingUserIds == typingIds) conversation
                else conversation.copy(typingUserIds = typingIds)
            }
        }.flowOn(Dispatchers.Default)
    }

    override suspend fun refreshConversations(reset: Boolean): ChatResult<Page<Conversation>> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val generation = sessionGeneration.snapshot()
        return remoteCall {
            var cursor = if (reset) null else dao.remoteKey(account.accountId, CONVERSATIONS)?.nextCursor
            val seenCursors = mutableSetOf<String>()
            val rowsById = linkedMapOf<String, ConversationEntity>()
            val remoteDtosById = linkedMapOf<String, ir.coffevista.vista_native.features.chat.data.remote.ConversationDto>()
            val timestamp = now()
            var nextCursor: String? = cursor
            var hasMore = true
            var pages = 0
            val pageLimit = if (reset) MAX_CONVERSATION_PAGES_PER_REFRESH else 1

            while (pages < pageLimit && hasMore) {
                val response = api.conversations(PAGE_SIZE_CONVERSATIONS, cursor)
                response.conversations.forEach { remoteDtosById[it.id] = it }
                val mapped = response.conversations.map { it.toEntity(account.accountId, cipher, timestamp) }
                enrichMissingProfiles(mapped).forEach { rowsById[it.id] = it }
                pages += 1
                nextCursor = response.nextCursor?.trim()?.takeIf(String::isNotEmpty)
                hasMore = response.hasMore && nextCursor != null
                if (!hasMore) {
                    break
                }
                if (!seenCursors.add(nextCursor!!)) {
                    hasMore = false
                    break
                }
                cursor = nextCursor
            }

            val existingById = dao.conversations(account.accountId).associateBy { it.id }
            val pendingConvIds = activeLocalPendingConversationIds(account.accountId)
            val mergedRows = rowsById.values.map { incoming ->
                mergeRemoteConversationSummary(
                    existing = existingById[incoming.id],
                    incoming = incoming,
                    remoteDto = remoteDtosById[incoming.id],
                    hasLocalPendingOperation = incoming.id in pendingConvIds,
                )
            }
            val deduplicatedEntities = mergedRows
                .groupBy { row ->
                    conversationPeerKey(row.type, row.peerId, row.title, row.id)
                }
                .values
                .map { duplicates ->
                    duplicates.maxWithOrNull(
                        compareBy<ConversationEntity> { it.lastMessageAtEpochMillis ?: 0L }
                            .thenBy { it.id }
                    ) ?: duplicates.first()
                }

            val redundantIdsFromRemote = rowsById.keys - deduplicatedEntities.map { it.id }.toSet()
            if (redundantIdsFromRemote.isNotEmpty()) {
                dao.deleteConversations(account.accountId, redundantIdsFromRemote.toList())
            }

            val key = RemoteKeyEntity(
                account.accountId,
                CONVERSATIONS,
                nextCursor,
                hasMore,
                timestamp,
            )
            check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
            dao.upsertConversations(deduplicatedEntities)
            purgeDuplicateConversations(account.accountId)
            val entities = deduplicatedEntities
            // Some backend deployments keep the deleted message as the
            // conversation preview for a short period. A local delete
            // tombstone is stronger evidence than that stale projection;
            // rebuild the preview from the newest non-tombstoned message.
            entities.forEach { entity ->
                val tombstoneAt = dao.latestTombstoneAt(account.accountId, entity.id)
                if (tombstoneAt != null &&
                    (entity.lastMessageAtEpochMillis == null || entity.lastMessageAtEpochMillis <= tombstoneAt)
                ) {
                    refreshConversationPreview(account.accountId, entity.id)
                }
            }
            recoverOrphanedConversations(account.accountId, timestamp)
            dao.upsertRemoteKey(key)
            Page(
                items = entities.map { it.toDomain(cipher) },
                nextCursor = PaginationCursor(nextCursor),
                hasMore = hasMore,
            )
        }
    }

    override suspend fun loadMoreConversations(): ChatResult<Page<Conversation>> {
        val account = sessionProvider.account.value ?: return loggedOut()
        val key = dao.remoteKey(account.accountId, CONVERSATIONS)
        if (key?.hasMore == false) return ChatResult.Success(Page(emptyList(), PaginationCursor(null), false))
        return refreshConversations(reset = false)
    }

    override fun observeSuggestedUsers(): Flow<List<ChatUser>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyList())
        return dao.observeConversations(accountId, includeArchived = true).map { rows ->
            rows.toSuggestedUsers(accountId)
        }
    }

    override fun observeFrequentShareTargets(limit: Int): Flow<List<ChatUser>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyList())
        return combine(
            dao.observeFrequentShareConversations(accountId, (limit * 2).coerceAtLeast(18)),
            cachedFollowSuggestedUsers,
        ) { frequentRows, followUsers ->
            val seenKeys = linkedSetOf<String>()
            val merged = ArrayList<ChatUser>(limit)
            for (row in frequentRows) {
                val user = row.toChatUserOrNull() ?: continue
                val dedupKey = user.id.ifBlank { row.conversationId }
                if (seenKeys.add(dedupKey)) {
                    merged.add(user)
                    if (merged.size >= limit) return@combine merged
                }
            }
            for (user in followUsers) {
                if (user.id.isNotBlank() && seenKeys.add(user.id)) {
                    merged.add(user)
                    if (merged.size >= limit) break
                }
            }
            merged
        }
    }

    override suspend fun refreshSuggestedUsers(): ChatResult<List<ChatUser>> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val cached = dao.conversations(account.accountId).toSuggestedUsers(account.accountId)
        val conversationCandidates = remoteCall {
            val timestamp = now()
            val remoteList = api.conversations(SUGGESTED_USERS_CONVERSATION_LIMIT, null).conversations
            val remoteDtosById = remoteList.associateBy { it.id }
            val existingById = dao.conversations(account.accountId).associateBy { it.id }
            val pendingConvIds = activeLocalPendingConversationIds(account.accountId)
            val rawRows = remoteList
                .map { it.toEntity(account.accountId, cipher, timestamp) }
                .let { enrichMissingProfiles(it) }
                .map { incoming ->
                    mergeRemoteConversationSummary(
                        existing = existingById[incoming.id],
                        incoming = incoming,
                        remoteDto = remoteDtosById[incoming.id],
                        hasLocalPendingOperation = incoming.id in pendingConvIds,
                    )
                }
            val deduplicated = rawRows.groupBy { conversationPeerKey(it.type, it.peerId, it.title, it.id) }
                .values
                .map { duplicates ->
                    duplicates.maxWithOrNull(
                        compareBy<ConversationEntity> { it.lastMessageAtEpochMillis ?: 0L }
                            .thenBy { it.id }
                    ) ?: duplicates.first()
                }
            dao.upsertConversations(deduplicated)
            deduplicated.toSuggestedUsers(account.accountId)
        }
        if (conversationCandidates is ChatResult.Success && conversationCandidates.value.isNotEmpty()) {
            return conversationCandidates
        }
        if (conversationCandidates is ChatResult.Failure && cached.isNotEmpty()) {
            return ChatResult.Success(cached)
        }

        val following = remoteCall { api.followingProfiles(account.accountId).resolvedProfiles }
        val followers = remoteCall { api.followerProfiles(account.accountId).resolvedProfiles }
        val merged = linkedMapOf<String, ChatUser>()
        var fallbackSucceeded = false
        var fallbackFailure: ChatResult.Failure? = null
        listOf(following, followers).forEach { result ->
            when (result) {
                is ChatResult.Success -> {
                    fallbackSucceeded = true
                    result.value.asSequence()
                        .mapNotNull { it.toChatUserOrNull(account.accountId) }
                        .forEach { user -> merged[user.id] = user }
                }
                is ChatResult.Failure -> if (fallbackFailure == null) fallbackFailure = result
            }
        }
        if (fallbackSucceeded) {
            val followList = merged.values.toList()
            cachedFollowSuggestedUsers.value = followList
            return ChatResult.Success(followList)
        }
        return (conversationCandidates as? ChatResult.Failure)
            ?: fallbackFailure
            ?: ChatResult.Failure("بارگذاری کاربران پیشنهادی انجام نشد", retryable = true)
    }

    override suspend fun searchUsers(query: String): ChatResult<List<ChatUser>> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalized = query.trim()
        if (normalized.isEmpty()) return ChatResult.Success(emptyList())
        return remoteCall {
            api.searchProfiles(normalized).resolvedProfiles
                .asSequence()
                .mapNotNull { it.toChatUserOrNull(account.accountId) }
                .toList()
        }
    }

    override suspend fun createConversation(peerId: String, isSecret: Boolean): ChatResult<Conversation> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedPeerId = peerId.trim()
        if (normalizedPeerId.isEmpty() || normalizedPeerId.equals(account.accountId, ignoreCase = true)) {
            return ChatResult.Failure("کاربر انتخاب‌شده معتبر نیست", retryable = false)
        }
        purgeDuplicateConversations(account.accountId)
        val existing = findConversationByPeer(normalizedPeerId, isSecret)
        if (existing != null &&
            existing.requestStatus?.trim()?.lowercase() !in setOf("rejected", "cancelled", "blocked")
        ) {
            if (isSecret) {
                runCatching { ensureSecretChatHandshake(existing.id) }
            }
            return ChatResult.Success(existing)
        }
        return remoteCall {
            val base = api.createConversation(CreateConversationRequest(normalizedPeerId, isSecret))
                .toEntity(account.accountId, cipher, now())
            val entity = enrichMissingProfiles(listOf(base)).single()
            dao.upsertConversations(listOf(entity))
            if (!isSecret && entity.id != normalizedPeerId) {
                runCatching { migrateMessagesWithReencryption(account.accountId, normalizedPeerId, entity.id) }
            }
            if (isSecret) {
                runCatching { ensureSecretChatHandshake(entity.id) }
            }
            entity.toDomain(cipher)
        }
    }

    override suspend fun findConversationByPeer(peerId: String, isSecret: Boolean): Conversation? {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return null
        val normalizedPeerId = peerId.trim().lowercase()
        if (normalizedPeerId.isEmpty() || normalizedPeerId == account.accountId.lowercase()) return null
        val expectedType = if (isSecret) ConversationType.SECRET.name else ConversationType.PRIVATE.name

        fun matches(it: ConversationEntity): Boolean {
            if (!it.type.equals(expectedType, ignoreCase = true)) return false
            val candidatePeer = it.peerId?.trim()?.lowercase()
            if (candidatePeer != null) {
                if (candidatePeer == normalizedPeerId) return true
                if (candidatePeer.replace("-", "") == normalizedPeerId.replace("-", "")) return true
            }
            if (it.id.trim().lowercase() == normalizedPeerId) return true
            if (it.id.trim().lowercase().replace("-", "") == normalizedPeerId.replace("-", "")) return true
            return it.title.trim().equals(normalizedPeerId, ignoreCase = true)
        }

        var candidates = dao.conversations(account.accountId).filter(::matches)
        if (candidates.isEmpty()) {
            runCatching {
                val remoteResponse = api.conversations(PAGE_SIZE_CONVERSATIONS, null)
                val mapped = remoteResponse.conversations.map { it.toEntity(account.accountId, cipher, now()) }
                val enriched = enrichMissingProfiles(mapped)
                dao.upsertConversations(enriched)
                candidates = dao.conversations(account.accountId).filter(::matches)
            }
        }
        if (candidates.isEmpty() && !isSecret) {
            val existingDirect = dao.conversation(account.accountId, normalizedPeerId)
            if (existingDirect != null) {
                if (existingDirect.type.equals(expectedType, ignoreCase = true)) {
                    return existingDirect.toDomain(cipher)
                }
                // It is a GROUP, SECRET, or other conversation type; do not overwrite it with a dummy private chat.
                return null
            }
            val localMessages = dao.messages(account.accountId, normalizedPeerId)
            val plainMessages = localMessages.filter {
                it.contentKind == "text" || (it.messageType != "exchange_key" && it.messageType != "exchange_key_reply" && !it.contentKind.contains("encrypted"))
            }
            if (plainMessages.isNotEmpty()) {
                val latest = plainMessages.first()
                val preview = latest.toDomain(cipher).inboxPreviewText()
                val peerConv = dao.conversations(account.accountId).firstOrNull {
                    it.peerId?.trim()?.lowercase() == normalizedPeerId && it.title != "کاربر" && it.title.isNotBlank()
                }
                val recovered = ConversationEntity(
                    accountId = account.accountId,
                    id = normalizedPeerId,
                    type = ConversationType.PRIVATE.name,
                    title = peerConv?.title ?: "کاربر",
                    avatarUrl = peerConv?.avatarUrl,
                    peerId = normalizedPeerId,
                    lastMessageCiphertext = cipher.encrypt(
                        account.accountId,
                        normalizedPeerId,
                        "conversation-preview",
                        preview,
                    ),
                    lastMessageAtEpochMillis = latest.createdAtEpochMillis,
                    unreadCount = 0,
                    isArchived = false,
                    isPinned = false,
                    isMuted = false,
                    requestStatus = null,
                    lastSyncedAtEpochMillis = now(),
                    isVerified = peerConv?.isVerified ?: false,
                    verificationType = peerConv?.verificationType,
                    role = peerConv?.role,
                )
                dao.upsertConversations(enrichMissingProfiles(listOf(recovered)))
                candidates = dao.conversations(account.accountId).filter(::matches)
            }
        }
        if (candidates.size > 1) {
            scope.launch { purgeDuplicateConversations(account.accountId) }
        }
        val best = candidates.maxWithOrNull(
            compareBy<ConversationEntity> { it.lastMessageAtEpochMillis ?: 0L }
                .thenBy { it.id }
        )
        return best?.toDomain(cipher)
    }

    private fun conversationPeerKey(type: String, peerId: String?, title: String, id: String): String {
        if (type.equals(ConversationType.GROUP.name, ignoreCase = true)) {
            return "GROUP:$id"
        }
        val cleanPeer = peerId?.trim()?.lowercase()?.takeIf(String::isNotEmpty)
        val identity = cleanPeer ?: id
        return "${type.uppercase()}:$identity"
    }

    private suspend fun purgeDuplicateConversations(accountId: String) {
        val rows = dao.conversations(accountId)
        val duplicates = rows
            .filter { it.type != ConversationType.GROUP.name }
            .groupBy { conversationPeerKey(it.type, it.peerId, it.title, it.id) }
            .filterValues { it.size > 1 }

        if (duplicates.isEmpty()) return

        for ((_, group) in duplicates) {
            val best = group.maxWithOrNull(
                compareBy<ConversationEntity> { it.lastMessageAtEpochMillis ?: 0L }
                    .thenBy { it.id }
            ) ?: continue
            val redundant = group.filter { it.id != best.id }
            val redundantIds = redundant.map { it.id }
            dao.deleteConversations(accountId, redundantIds)
            for (redId in redundantIds) {
                runCatching { migrateMessagesWithReencryption(accountId, redId, best.id) }
            }
        }
    }

    override fun observeProfileNotes(): Flow<List<ProfileNote>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyList())
        return dao.observeProfileNotes(accountId).map { rows ->
            rows.mapNotNull { row -> runCatching { row.toDomainNote() }.getOrNull() }
        }
    }

    override suspend fun refreshProfileNotes(): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val generation = sessionGeneration.snapshot()
        return remoteCall {
            val own = try {
                api.ownProfileNote()
            } catch (error: HttpException) {
                if (error.code() == 404) null else throw error
            }
            if (own != null) {
                ProfileNoteBridge.updateOwnNote(
                    SharedProfileNote(
                        userId = own.userId,
                        content = own.content,
                        createdAt = own.createdAt,
                        expiresAt = own.expiresAt,
                    )
                )
            } else {
                ProfileNoteBridge.updateOwnNote(null)
            }
            val peerIds = dao.conversations(account.accountId).asSequence()
                .filter { it.type != ConversationType.GROUP.name }
                .mapNotNull { it.peerId?.trim()?.takeIf(String::isNotEmpty) }
                .filter { it != account.accountId }
                .distinct()
                .take(PROFILE_NOTES_BATCH_SIZE)
                .toList()
            val others = if (peerIds.isEmpty()) {
                emptyList()
            } else {
                api.profileNotesBatch(ProfileBatchRequest(peerIds)).values.toList()
            }
            val timestamp = now()
            val notes = (listOfNotNull(own) + others)
                .distinctBy { it.userId }
                .map { it.toNoteEntity(account.accountId, timestamp, it.userId == account.accountId) }
                .filter { it.expiresAtEpochMillis > timestamp }
            check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
            dao.deleteProfileNotes(account.accountId)
            if (notes.isNotEmpty()) dao.upsertProfileNotes(notes)
        }
    }

    override suspend fun upsertOwnProfileNote(content: String): ChatResult<ProfileNote> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalized = content.trim()
        if (normalized.isEmpty() || normalized.length > PROFILE_NOTE_MAX_LENGTH) {
            return ChatResult.Failure("یادداشت باید بین ۱ تا ۶۰ کاراکتر باشد", retryable = false)
        }
        return remoteCall {
            val entity = api.upsertOwnProfileNote(UpsertProfileNoteRequest(normalized))
                .toNoteEntity(account.accountId, now(), isMine = true)
            dao.upsertProfileNotes(listOf(entity))
            ProfileNoteBridge.updateOwnNote(
                SharedProfileNote(
                    userId = account.accountId,
                    content = normalized,
                    createdAt = entity.createdAtEpochMillis.toString(),
                    expiresAt = entity.expiresAtEpochMillis.toString(),
                )
            )
            entity.toDomainNote()
        }
    }

    override suspend fun deleteOwnProfileNote(): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        return remoteCall {
            api.deleteOwnProfileNote()
            dao.deleteProfileNote(account.accountId, account.accountId)
            ProfileNoteBridge.updateOwnNote(null)
        }
    }

    override fun observeMessages(conversationId: String): Flow<List<Message>> =
        observeMessages(conversationId, DEFAULT_MESSAGE_WINDOW)

    override fun observeMessages(conversationId: String, limit: Int): Flow<List<Message>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyList())
        if (recoveredAccounts.add(accountId)) {
            mediaDownloader.recover(accountId)
        }
        return dao.observeMessages(accountId, conversationId, limit.coerceAtLeast(PAGE_SIZE_MESSAGES))
            // Room invalidates this query for every write to the shared message
            // table, including realtime activity in unrelated conversations.
            // Reject identical entity snapshots before the expensive secret-chat
            // decrypt/map pass so those invalidations cannot stall the UI thread.
            .distinctUntilChanged { previous, current ->
                previous.size == current.size && previous.indices.all { index ->
                    areMessageEntitiesEqual(previous[index], current[index])
                }
            }
            .map { rows ->
                rows.map { it.toDomain(cipher).hideOpaqueEncryptedPayload() }
                    // Key-exchange messages remain persisted for restart-safe E2EE,
                    // but are protocol frames rather than user-visible transcript rows.
                    // This also suppresses the synthetic legacy notice emitted by
                    // older Native builds before the transport type was retained.
                    .filterNot(Message::isSecretHandshakeFrame)
            }
            .flowOn(Dispatchers.Default)
    }

    override fun observeTransferProgress(conversationId: String): Flow<Map<String, TransferProgressRow>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyMap())
        return dao.observeTransfers(accountId, conversationId)
            .map { rows -> rows.associateBy(TransferProgressRow::clientId) }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)
    }

    override fun observeDownloads(conversationId: String): Flow<List<DownloadTask>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyList())
        if (recoveredAccounts.add(accountId)) {
            mediaDownloader.recover(accountId)
        }
        return dao.observeDownloads(accountId, conversationId)
            .map { rows -> rows.map { row -> row.toDownloadTask() } }
            .flowOn(Dispatchers.IO)
    }

    override suspend fun startDownload(message: Message): ChatResult<DownloadTask> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val attachment = message.attachment ?: return ChatResult.Failure("این پیام فایل ندارد", false)
        val remoteUrl = attachment.remoteUrl?.trim()?.takeIf(String::isNotEmpty)
            ?: return ChatResult.Failure("نشانی دانلود فایل موجود نیست", false)
        return try {
            val row = mediaDownloader.start(
                accountId = account.accountId,
                conversationId = message.conversationId,
                messageId = message.serverId ?: message.clientId,
                remoteUrl = remoteUrl,
                fileName = attachment.fileName ?: "file",
                mimeType = attachment.mimeType,
            )
            ChatResult.Success(row.toDownloadTask(attachment.fileName))
        } catch (error: Throwable) {
            ChatResult.Failure(error.message ?: "شروع دانلود ممکن نیست", true)
        }
    }

    override suspend fun pauseDownload(messageId: String): ChatResult<Unit> = downloadMutation {
        mediaDownloader.pause(it, messageId)
    }

    override suspend fun resumeDownload(messageId: String): ChatResult<Unit> = downloadMutation {
        mediaDownloader.resume(it, messageId)
    }

    override suspend fun cancelDownload(messageId: String): ChatResult<Unit> = downloadMutation {
        mediaDownloader.cancel(it, messageId)
    }

    override suspend fun saveAttachmentToDevice(message: Message): ChatResult<String> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val attachment = message.attachment ?: return ChatResult.Failure("این پیام فایلی ندارد", false)
        val secretConv = dao.conversationByType(account.accountId, message.conversationId, ConversationType.SECRET.name)
        val conv = dao.conversation(account.accountId, message.conversationId)
        val isSecretMessage = (secretConv != null && secretConv.id == message.conversationId) ||
            conv?.type.equals(ConversationType.SECRET.name, ignoreCase = true) ||
            message.transportType.equals("secret", ignoreCase = true) ||
            isSecretLocalUri(attachment.localUri)
        if (isSecretMessage) {
            return ChatResult.Failure("ذخیره رسانه در گفتگوی محرمانه مجاز نیست", false)
        }
        val downloadKey = message.serverId ?: message.clientId
        val downloadedPath = dao.download(account.accountId, downloadKey)?.localPath
            ?.takeIf { path -> File(path).let { it.isFile && it.canRead() } }
        val localSource = downloadedPath ?: attachment.localUri?.trim()?.takeIf { candidate ->
            when {
                candidate.startsWith("content://") -> true
                candidate.startsWith("file://") -> Uri.parse(candidate).path?.let(::File)?.let { it.isFile && it.canRead() } == true
                candidate.startsWith("/") -> File(candidate).let { it.isFile && it.canRead() }
                else -> false
            }
        }
        val remoteUrl = attachment.remoteUrl?.trim()?.takeIf(String::isNotEmpty)
        val cachedOrDownloadedPath = localSource ?: if (remoteUrl != null && (remoteUrl.startsWith("http://") || remoteUrl.startsWith("https://"))) {
            mediaDownloader.ensureDownloadedFile(
                accountId = account.accountId,
                conversationId = message.conversationId,
                messageId = downloadKey,
                remoteUrl = remoteUrl,
                fileName = attachment.fileName ?: "file",
                mimeType = attachment.mimeType,
            )?.absolutePath
        } else null
        val source = cachedOrDownloadedPath ?: remoteUrl
            ?: return ChatResult.Failure("منبع فایل برای ذخیره در دسترس نیست", false)
        return saveMediaUrlToDevice(
            sourceUrl = source,
            fallbackUrl = remoteUrl,
            kind = attachment.kind,
            fileName = attachment.fileName,
            mimeType = attachment.mimeType,
        )
    }

    override suspend fun saveMediaUrlToDevice(
        sourceUrl: String,
        fallbackUrl: String?,
        kind: AttachmentKind,
        fileName: String?,
        mimeType: String?,
    ): ChatResult<String> {
        if (isSecretLocalUri(sourceUrl) || isSecretLocalUri(fallbackUrl)) {
            return ChatResult.Failure("ذخیره رسانه در گفتگوی محرمانه مجاز نیست", false)
        }
        val result = saveChatAttachmentToDevice(
            context = context,
            sourceUriOrUrl = sourceUrl,
            fallbackUrl = fallbackUrl,
            kind = kind,
            fileName = fileName,
            mimeType = mimeType,
            httpClient = mediaDownloader.httpClient(),
        )
        return result.fold(
            onSuccess = { ChatResult.Success(it) },
            onFailure = { err -> ChatResult.Failure(err.message ?: "ذخیره فایل انجام نشد", true) },
        )
    }

    override fun observeConversation(conversationId: String): Flow<Conversation?> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(null)
        return dao.observeConversation(accountId, conversationId)
            .distinctUntilChanged { previous, current ->
                when {
                    previous === current -> true
                    previous == null || current == null -> false
                    else -> {
                        val previousPreview = previous.lastMessageCiphertext
                        val currentPreview = current.lastMessageCiphertext
                        val samePreview = previousPreview === currentPreview ||
                            (previousPreview != null && currentPreview != null &&
                                previousPreview.contentEquals(currentPreview))
                        samePreview &&
                            previous.copy(lastMessageCiphertext = currentPreview) == current
                    }
                }
            }
            .map { it?.toDomain(cipher) }
            .flowOn(Dispatchers.Default)
    }

    override suspend fun refreshMessages(conversationId: String): ChatResult<Page<Message>> =
        fetchMessages(conversationId, reset = true)

    override suspend fun loadOlderMessages(conversationId: String): ChatResult<Page<Message>> =
        fetchMessages(conversationId, reset = false)

    override suspend fun searchMessages(conversationId: String, query: String): ChatResult<List<Message>> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalized = query.trim()
        if (normalized.length < 2) return ChatResult.Success(emptyList())
        return remoteCall {
            val isSecretConversation =
                dao.conversation(account.accountId, conversationId)?.type == ConversationType.SECRET.name
            api.searchMessages(conversationId, normalized).messages.map { dto ->
                decryptAndMapMessageDto(dto, account.accountId, isSecretConversation)
            }
        }
    }

    override suspend fun presence(userId: String): ChatResult<PresenceState> = remoteCall {
        val dto = api.presence(userId)
        PresenceState(
            userId = dto.userId,
            isOnline = dto.status.equals("online", ignoreCase = true),
            lastOnlineAtEpochMillis = dto.lastOnlineAt.epochMillisOrNull(),
            canViewLastSeen = dto.canViewLastSeen,
        )
    }

    override suspend fun partnerProfile(userId: String): ChatResult<ChatPartnerProfile> = remoteCall {
        val profile = api.profile(userId)
        val resolvedId = profile.resolvedUserId.ifBlank { userId }
        val resolvedVerified = profile.resolvedIsVerified == true
        val resolvedType = if (resolvedVerified) {
            profile.verificationType?.trim()?.takeIf(String::isNotEmpty)
        } else null
        val resolvedRole = if (resolvedVerified) profile.resolvedRole else null
        val resolvedAvatar = profile.avatarUrl.resolvedAvatarUrl()
        if (profile.resolvedIsVerified != null) {
            sessionProvider.account.value?.accountId?.let { accountId ->
                val normalizedPeer = resolvedId.trim().lowercase()
                val matching = dao.conversations(accountId).filter { entity ->
                    entity.type != ConversationType.GROUP.name &&
                        entity.peerId?.trim()?.lowercase() == normalizedPeer
                }
                if (matching.isNotEmpty()) {
                    val refreshed = matching.map { entity ->
                        entity.copy(
                            avatarUrl = resolvedAvatar ?: entity.avatarUrl,
                            isVerified = resolvedVerified,
                            verificationType = resolvedType,
                            role = resolvedRole,
                            lastSyncedAtEpochMillis = now(),
                        )
                    }
                    runCatching { dao.upsertConversations(refreshed) }
                }
            }
        }
        ChatPartnerProfile(
            userId = resolvedId,
            username = profile.username?.trim()?.takeIf(String::isNotEmpty),
            fullName = profile.fullName?.trim()?.takeIf(String::isNotEmpty),
            avatarUrl = resolvedAvatar,
            bio = profile.bio?.trim()?.takeIf(String::isNotEmpty),
            isVerified = resolvedVerified,
            verificationType = resolvedType,
            role = resolvedRole,
        )
    }

    private suspend fun syncPreKeysBestEffort(accountId: String) {
        if (!preKeysSyncedAccounts.add(accountId)) return
        val ok = runCatching {
            val count = api.preKeyCount().count
            if (count < 5) {
                val bundle = e2eeService.generatePreKeyBundle(accountId, oneTimeCount = 20)
                api.uploadPreKeys(
                    UploadPreKeysRequest(
                        identityKey = bundle.identityKey,
                        signingKey = bundle.signingKey,
                        signedPreKeyId = bundle.signedPreKeyId,
                        signedPreKey = bundle.signedPreKey,
                        signedPreKeySig = bundle.signedPreKeySig,
                        oneTimePreKeys = bundle.oneTimePreKeys.map { (id, pub) ->
                            OneTimePreKeyDto(keyId = id, publicKey = pub)
                        },
                    ),
                )
            }
        }.isSuccess
        if (!ok) {
            preKeysSyncedAccounts.remove(accountId)
        }
    }

    private fun decryptSecretPayloadWithKey(
        accountId: String,
        payload: String,
        myPrivateKey: ByteArray,
        peerPublicKey: ByteArray,
        sharedSecret: ByteArray,
        conversationId: String,
        senderId: String,
        messageId: String,
        isMine: Boolean = false,
        field: String = "content",
    ): String? {
        if (payload.startsWith(ir.coffevista.vista_native.features.chat.data.security.ChatE2EEService.PREFIX_V5)) {
            val v5Attempt = runCatching {
                e2eeService.decryptMessageV5(
                    encrypted = payload,
                    userId = accountId,
                    myPrivateKey = myPrivateKey,
                    peerPublicKey = peerPublicKey,
                    conversationId = conversationId,
                    senderId = senderId,
                    messageId = messageId,
                    isMine = isMine,
                    field = field,
                )
            }.getOrNull() ?: if (field != "content") {
                runCatching {
                    e2eeService.decryptMessageV5(
                        encrypted = payload,
                        userId = accountId,
                        myPrivateKey = myPrivateKey,
                        peerPublicKey = peerPublicKey,
                        conversationId = conversationId,
                        senderId = senderId,
                        messageId = messageId,
                        isMine = isMine,
                        field = "content",
                    )
                }.getOrNull()
            } else {
                null
            }
            return v5Attempt?.takeUnless { e2eeService.isEncryptedPayload(it) }
        }
        if (payload.startsWith(ir.coffevista.vista_native.features.chat.data.security.ChatE2EEService.PREFIX_V4)) {
            val v4Attempt = runCatching {
                e2eeService.decryptMessageV4(
                    encrypted = payload,
                    myPrivateKey = myPrivateKey,
                    peerPublicKey = peerPublicKey,
                    conversationId = conversationId,
                    senderId = senderId,
                    messageId = messageId,
                    isMine = isMine,
                    field = field,
                )
            }.getOrNull() ?: if (field != "content") {
                runCatching {
                    e2eeService.decryptMessageV4(
                        encrypted = payload,
                        myPrivateKey = myPrivateKey,
                        peerPublicKey = peerPublicKey,
                        conversationId = conversationId,
                        senderId = senderId,
                        messageId = messageId,
                        isMine = isMine,
                        field = "content",
                    )
                }.getOrNull()
            } else {
                null
            }
            return v4Attempt?.takeUnless { e2eeService.isEncryptedPayload(it) }
        }
        if (payload.startsWith(ir.coffevista.vista_native.features.chat.data.security.ChatE2EEService.PREFIX_V3)) {
            val v3Attempt = runCatching {
                e2eeService.decryptMessageV3(
                    encrypted = payload,
                    myPrivateKey = myPrivateKey,
                    peerPublicKey = peerPublicKey,
                    conversationId = conversationId,
                    senderId = senderId,
                    messageId = messageId,
                    field = field,
                )
            }.getOrNull() ?: if (field != "content") {
                runCatching {
                    e2eeService.decryptMessageV3(
                        encrypted = payload,
                        myPrivateKey = myPrivateKey,
                        peerPublicKey = peerPublicKey,
                        conversationId = conversationId,
                        senderId = senderId,
                        messageId = messageId,
                        field = "content",
                    )
                }.getOrNull()
            } else {
                null
            }
            return v3Attempt?.takeUnless { e2eeService.isEncryptedPayload(it) }
        }
        val binding = ir.coffevista.vista_native.features.chat.data.security.ChatE2EEService.messageBinding(
            conversationId,
            senderId,
            messageId,
        )
        val attempt = runCatching { e2eeService.decryptMessage(payload, sharedSecret, binding) }.getOrNull()
        if (attempt != null && !e2eeService.isEncryptedPayload(attempt)) {
            return attempt
        }
        val attemptNoAad = runCatching { e2eeService.decryptMessage(payload, sharedSecret, null) }.getOrNull()
        return attemptNoAad?.takeUnless { e2eeService.isEncryptedPayload(it) }
    }

    override suspend fun ensureSecretChatHandshake(conversationId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val conversation = dao.conversation(account.accountId, conversationId)
        val isSecret = conversation?.type == ConversationType.SECRET.name
        if (!isSecret) return ChatResult.Success(Unit)

        syncPreKeysBestEffort(account.accountId)

        val messages = dao.messages(account.accountId, conversationId)
        val myKeyPair = e2eeService.getOrGenerateKeyPair(account.accountId)
        val hasCurrentOwnKeyFrame = messages.any { entity ->
            entity.isMine &&
                (entity.messageType == "exchange_key" || entity.messageType == "exchange_key_reply") &&
                runCatching {
                    cipher.decrypt(
                        account.accountId,
                        conversationId,
                        entity.clientId,
                        entity.contentCiphertext,
                    ).trim() == myKeyPair.publicKeyB64
                }.getOrDefault(false)
        }
        if (!hasCurrentOwnKeyFrame) {
            remoteCall {
                sendSecretHandshakeFrame(
                    accountId = account.accountId,
                    conversationId = conversationId,
                    messageType = "exchange_key",
                    publicKey = myKeyPair.publicKeyB64,
                )
            }
        }

        val storedPeerPub = resolvePeerPublicKey(account.accountId, conversationId)
        val peerId = conversation.peerId
        if (storedPeerPub == null && !peerId.isNullOrBlank()) {
            val bundle = runCatching { api.fetchPreKeyBundle(peerId) }.getOrNull()
            val bundleVerified = bundle != null && e2eeService.verifyAndPinPeerPreKeyBundle(
                accountId = account.accountId,
                peerUserId = peerId,
                identityKeyB64 = bundle.identityKey,
                signingKeyB64 = bundle.signingKey,
                signedPreKeyB64 = bundle.signedPreKey,
                signedPreKeySigB64 = bundle.signedPreKeySig,
            )
            val bundleKeyBytes = if (bundleVerified) {
                bundle?.identityKey?.trim()?.takeIf(String::isNotEmpty)?.let { encoded ->
                    runCatching { Base64.decode(encoded, Base64.DEFAULT) }
                        .getOrNull()
                        ?.takeIf { it.size == 32 }
                }
            } else {
                null
            }
            if (bundleKeyBytes != null) {
                secretRedecryptionKeyFingerprints.remove("${account.accountId}:$conversationId")
                persistPeerPublicKeyWithTofuWarning(
                    accountId = account.accountId,
                    conversationId = conversationId,
                    peerId = peerId,
                    newKeyBytes = bundleKeyBytes,
                )
                e2eeService.savePeerPreKeysForConversation(
                    userId = account.accountId,
                    conversationId = conversationId,
                    signedPreKeyId = bundle!!.signedPreKeyId,
                    signedPreKeyB64 = bundle.signedPreKey,
                    oneTimePreKeyId = bundle.oneTimePreKey?.keyId ?: 0L,
                    oneTimePreKeyB64 = bundle.oneTimePreKey?.publicKey,
                )
                redecryptSecretMessages(account.accountId, conversationId)
                return ChatResult.Success(Unit)
            }
        }
        val peerKeyMessage = messages.firstOrNull {
            !it.isMine && (it.messageType == "exchange_key" || it.messageType == "exchange_key_reply")
        }

        if (peerKeyMessage != null) {
            val peerKeyB64 = runCatching {
                cipher.decrypt(account.accountId, conversationId, peerKeyMessage.clientId, peerKeyMessage.contentCiphertext)
            }.getOrNull() ?: peerKeyMessage.serverId?.let { sid ->
                runCatching {
                    cipher.decrypt(account.accountId, conversationId, sid, peerKeyMessage.contentCiphertext)
                }.getOrNull()
            }
            val peerKeyBytes = peerKeyB64?.trim()?.takeIf(String::isNotEmpty)?.let { encoded ->
                runCatching { Base64.decode(encoded, Base64.DEFAULT) }
                    .getOrNull()
                    ?.takeIf { it.size == 32 }
            }
            if (peerKeyBytes != null) {
                if (storedPeerPub == null || !storedPeerPub.contentEquals(peerKeyBytes)) {
                    secretRedecryptionKeyFingerprints.remove("${account.accountId}:$conversationId")
                }
                val conv = dao.conversation(account.accountId, conversationId)
                persistPeerPublicKeyWithTofuWarning(
                    accountId = account.accountId,
                    conversationId = conversationId,
                    peerId = conv?.peerId,
                    newKeyBytes = peerKeyBytes,
                    frameTimestampMillis = peerKeyMessage.createdAtEpochMillis,
                    isSecretVerified = true,
                )
                if (peerKeyMessage.messageType == "exchange_key") {
                    runCatching {
                        sendSecretHandshakeFrame(
                            accountId = account.accountId,
                            conversationId = conversationId,
                            messageType = "exchange_key_reply",
                            publicKey = myKeyPair.publicKeyB64,
                        )
                    }
                }
                redecryptSecretMessages(account.accountId, conversationId)
                return ChatResult.Success(Unit)
            }
        }

        if (storedPeerPub != null) {
            redecryptSecretMessages(account.accountId, conversationId)
        }

        return ChatResult.Success(Unit)
    }

    private suspend fun persistPeerPublicKeyWithTofuWarning(
        accountId: String,
        conversationId: String,
        peerId: String?,
        newKeyBytes: ByteArray,
        frameTimestampMillis: Long = 0L,
        isSecretVerified: Boolean = false,
    ) {
        val isSecret = isSecretVerified ||
            dao.conversationByType(accountId, conversationId, ConversationType.SECRET.name)?.id == conversationId ||
            dao.conversation(accountId, conversationId)?.type == ConversationType.SECRET.name
        if (!isSecret) {
            return
        }
        val latestTs = e2eeService.getPeerPublicKeyTimestamp(conversationId)
        if (frameTimestampMillis > 0L && latestTs > 0L && frameTimestampMillis < latestTs) {
            // Historical retired key frame older than the pinned key: ignore silently.
            return
        }
        val existingKey = e2eeService.getConversationPeerPublicKey(conversationId)
        if (existingKey != null && !existingKey.contentEquals(newKeyBytes)) {
            android.util.Log.w("VistaChatE2EE", "TOFU ALERT: Peer public key changed for secret conversation $conversationId!")
            val noticeId = e2eeService.recordSecurityNoticeFingerprint(conversationId, newKeyBytes)
            if (noticeId != null) {
                val noticeText = "کلید رمزنگاری این گفتگوی محرمانه تغییر کرد؛ برای اطمینان می‌توانید کد امنیتی را بررسی کنید."
                val noticeCiphertext = cipher.encrypt(accountId, conversationId, noticeId, noticeText)
                val noticeTs = frameTimestampMillis.takeIf { it > 0L } ?: now()
                dao.upsertMessages(
                    listOf(
                        MessageEntity(
                            accountId = accountId,
                            conversationId = conversationId,
                            clientId = noticeId,
                            serverId = null,
                            senderId = "system",
                            contentCiphertext = noticeCiphertext,
                            contentKind = "text",
                            createdAtEpochMillis = noticeTs,
                            editedAtEpochMillis = null,
                            deletedAtEpochMillis = null,
                            status = "READ",
                            replyToMessageId = null,
                            replyToContentCiphertext = null,
                            isMine = false,
                            lastMutationAtEpochMillis = noticeTs,
                            messageType = "security_notice",
                        )
                    )
                )
            }
        }
        e2eeService.savePeerPublicKey(conversationId, newKeyBytes, peerId, frameTimestampMillis)
    }

    private suspend fun sendSecretHandshakeFrame(
        accountId: String,
        conversationId: String,
        messageType: String,
        publicKey: String,
    ) {
        val existingCurrentKey = dao.messages(accountId, conversationId).any { entity ->
            entity.isMine && entity.messageType == messageType && runCatching {
                cipher.decrypt(
                    accountId,
                    conversationId,
                    entity.clientId,
                    entity.contentCiphertext,
                ).trim() == publicKey.trim()
            }.getOrDefault(false)
        }
        if (existingCurrentKey) return

        val flightKey = "$accountId:$conversationId:$messageType"
        if (!secretHandshakeFramesInFlight.add(flightKey)) return
        try {
            // Persist the authoritative response. Previously these protocol frames
            // were discarded, so every conversation emission sent another frame.
            val dto = api.sendMessage(
                conversationId,
                SendMessageRequest(
                    id = newId(),
                    content = publicKey,
                    messageType = messageType,
                ),
            )
            realtime.notifyRestReachable()
            mergeAndPersist(
                decryptAndMapMessageDto(dto, accountId, isSecretConversationHint = true).copy(isMine = true),
                MergeSource.REST,
            )
        } finally {
            secretHandshakeFramesInFlight.remove(flightKey)
        }
    }

    private suspend fun resolvePeerPublicKey(accountId: String, conversationId: String): ByteArray? {
        e2eeService.getPeerPublicKey(conversationId)?.let { return it }
        val conv = dao.conversation(accountId, conversationId)
        val peerId = conv?.peerId
        if (!peerId.isNullOrBlank()) {
            e2eeService.getPeerPublicKey(peerId)?.let { return it }
        }
        // Fallback: inspect stored handshake frames in the transcript
        val stored = dao.messages(accountId, conversationId)
        val peerKeyMessage = stored.firstOrNull {
            !it.isMine && (it.messageType == "exchange_key" || it.messageType == "exchange_key_reply")
        }
        if (peerKeyMessage != null) {
            val peerKeyB64 = runCatching {
                cipher.decrypt(accountId, conversationId, peerKeyMessage.clientId, peerKeyMessage.contentCiphertext)
            }.getOrNull() ?: peerKeyMessage.serverId?.let { sid ->
                runCatching {
                    cipher.decrypt(accountId, conversationId, sid, peerKeyMessage.contentCiphertext)
                }.getOrNull()
            } ?: runCatching { String(peerKeyMessage.contentCiphertext, Charsets.UTF_8) }.getOrNull()
            val peerKeyBytes = peerKeyB64?.trim()?.takeIf(String::isNotEmpty)?.let { encoded ->
                runCatching { Base64.decode(encoded, Base64.DEFAULT) }
                    .getOrNull()
                    ?.takeIf { it.size == 32 }
            }
            if (peerKeyBytes != null) {
                e2eeService.savePeerPublicKey(conversationId, peerKeyBytes, peerId)
                return peerKeyBytes
            }
        }
        return null
    }

    override suspend fun computeSecretSafetyNumber(conversationId: String): String? {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return null
        val peerPub = resolvePeerPublicKey(account.accountId, conversationId) ?: return null
        val myKeyPair = e2eeService.getOrGenerateKeyPair(account.accountId)
        return runCatching { e2eeService.computeSafetyNumber(myKeyPair.publicKey, peerPub) }.getOrNull()
    }

    private val secretAutoDeleteJobs = ConcurrentHashMap<String, kotlinx.coroutines.Job>()

    private suspend fun resolveAuthoritativeConversation(
        accountId: String,
        conversationId: String,
    ): ConversationEntity? {
        dao.conversation(accountId, conversationId)?.let { return it }
        return runCatching {
            val dto = api.conversation(conversationId)
            val entity = dto.toEntity(accountId, cipher, now())
            dao.upsertConversations(listOf(entity))
            entity
        }.getOrNull()
    }

    override suspend fun getSecretAutoDeleteSeconds(conversationId: String): Int {
        return e2eeService.getSecretAutoDeleteSeconds(conversationId)
    }

    override suspend fun getSecretAutoDeleteEnabledAtMillis(conversationId: String): Long {
        return e2eeService.getSecretAutoDeleteEnabledAtMillis(conversationId)
    }

    override suspend fun setSecretAutoDeleteSeconds(conversationId: String, seconds: Int): ChatResult<Unit> {
        e2eeService.setSecretAutoDeleteSeconds(conversationId, seconds, now())
        if (seconds <= 0) {
            val prefix = "$conversationId:"
            secretAutoDeleteJobs.keys.filter { it.startsWith(prefix) }.forEach { key ->
                secretAutoDeleteJobs.remove(key)?.cancel()
            }
        }
        return ChatResult.Success(Unit)
    }

    override suspend fun getOrSetSecretMessageExpiresAtMillis(
        conversationId: String,
        messageId: String,
        seconds: Int,
        nowMillis: Long,
    ): Long = e2eeService.getOrSetSecretMessageExpiresAtMillis(conversationId, messageId, seconds, nowMillis)

    override fun scheduleSecretMessageDeletion(message: Message, delayMillis: Long) {
        val targetId = message.serverId ?: message.clientId
        val jobKey = "${message.conversationId}:$targetId"
        if (secretAutoDeleteJobs[jobKey]?.isActive == true) return
        val generation = sessionGeneration.snapshot()
        secretAutoDeleteJobs[jobKey] = scope.launch {
            try {
                if (delayMillis > 0L) {
                    kotlinx.coroutines.delay(delayMillis)
                }
                if (!sessionGeneration.isCurrent(generation)) return@launch
                runCatching { deleteMessage(message, forEveryone = true) }
                e2eeService.clearSecretMessageExpiresAt(message.conversationId, targetId)
            } catch (_: kotlinx.coroutines.CancellationException) {
                // ignore
            } finally {
                secretAutoDeleteJobs.remove(jobKey)
            }
        }
    }

    private suspend fun redecryptSecretMessages(accountId: String, conversationId: String) {
        val resolvedPub = resolvePeerPublicKey(accountId, conversationId)
        val myKeyPair = e2eeService.getOrGenerateKeyPair(accountId)

        val stored = dao.messages(accountId, conversationId)
        val candidatePeerKeys = mutableListOf<ByteArray>()
        resolvedPub?.let { candidatePeerKeys.add(it) }

        // Gather candidate keys from any handshake frame in history
        for (msg in stored.filter { !it.isMine && (it.messageType == "exchange_key" || it.messageType == "exchange_key_reply") }) {
            val b64 = runCatching { cipher.decrypt(accountId, conversationId, msg.clientId, msg.contentCiphertext) }.getOrNull()
                ?: msg.serverId?.let { sid -> runCatching { cipher.decrypt(accountId, conversationId, sid, msg.contentCiphertext) }.getOrNull() }
            val bytes = b64?.trim()?.takeIf(String::isNotEmpty)?.let {
                runCatching { Base64.decode(it, Base64.DEFAULT) }.getOrNull()?.takeIf { k -> k.size == 32 }
            }
            if (bytes != null && candidatePeerKeys.none { it.contentEquals(bytes) }) {
                candidatePeerKeys.add(bytes)
            }
        }

        if (candidatePeerKeys.isEmpty()) {
            return
        }

        val candidatePairs = candidatePeerKeys.mapNotNull { pk ->
            runCatching { e2eeService.computeSharedSecret(myKeyPair.privateKey, pk) }
                .getOrNull()
                ?.let { secret -> pk to secret }
        }

        val conversationKey = "$accountId:$conversationId"
        val flightKey = "$conversationKey:redecrypt"
        if (!secretRedecryptionInFlight.add(flightKey)) {
            return
        }

        try {
            val updated = mutableListOf<MessageEntity>()
            var winningPeerKey: ByteArray? = null

            for (entity in stored) {
                val plaintext = runCatching {
                    cipher.decrypt(accountId, conversationId, entity.clientId, entity.contentCiphertext)
                }.getOrNull() ?: entity.serverId?.let { sid ->
                    runCatching {
                        cipher.decrypt(accountId, conversationId, sid, entity.contentCiphertext)
                    }.getOrNull()
                }
                val isEncrypted = plaintext != null && (e2eeService.isEncryptedPayload(plaintext) || entity.contentKind == "encrypted_unavailable")
                if (isEncrypted) {
                    val candidateIds = listOfNotNull(entity.serverId, entity.clientId).distinct()
                    var decrypted: String? = null

                    secretLoop@ for ((candPeerKey, secret) in candidatePairs) {
                        for (candId in candidateIds) {
                            val attempt = decryptSecretPayloadWithKey(
                                accountId = accountId,
                                payload = plaintext,
                                myPrivateKey = myKeyPair.privateKey,
                                peerPublicKey = candPeerKey,
                                sharedSecret = secret,
                                conversationId = conversationId,
                                senderId = entity.senderId,
                                messageId = candId,
                                isMine = entity.isMine,
                            )
                            if (attempt != null) {
                                decrypted = attempt
                                winningPeerKey = candPeerKey
                                break@secretLoop
                            }
                        }
                    }

                    if (decrypted != null && !e2eeService.isEncryptedPayload(decrypted)) {
                        val newCiphertext = cipher.encrypt(accountId, conversationId, entity.clientId, decrypted)
                        updated.add(
                            entity.copy(
                                contentCiphertext = newCiphertext,
                                contentKind = "text",
                            )
                        )
                    } else if (entity.contentKind != "encrypted_unavailable") {
                        updated.add(entity.copy(contentKind = "encrypted_unavailable"))
                    }
                }
            }
            if (updated.isNotEmpty()) {
                dao.upsertMessages(updated)
                if (winningPeerKey != null && e2eeService.getConversationPeerPublicKey(conversationId) == null) {
                    val conv = dao.conversation(accountId, conversationId)
                    e2eeService.savePeerPublicKey(conversationId, winningPeerKey, conv?.peerId)
                }
                refreshConversationPreview(accountId, conversationId)
            }
        } finally {
            secretRedecryptionInFlight.remove(flightKey)
        }
    }

    private suspend fun fetchMessages(conversationId: String, reset: Boolean): ChatResult<Page<Message>> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val fetchKey = "${account.accountId}:$conversationId"
        val mutex = stripedMutexFor(messageFetchMutexStripes, fetchKey)
        return mutex.withLock {
        val generation = sessionGeneration.snapshot()
        remoteCall {
            val localConv = dao.conversation(account.accountId, conversationId)
            val resolvedConversationId = localConv?.id ?: conversationId
            val scope = messageScope(resolvedConversationId)
            val key = dao.remoteKey(account.accountId, scope)
            if (!reset && key?.hasMore == false) return@remoteCall Page(emptyList(), PaginationCursor(null), false)
            val response = try {
                api.messages(resolvedConversationId, PAGE_SIZE_MESSAGES, if (reset) null else key?.nextCursor)
            } catch (httpEx: retrofit2.HttpException) {
                if (httpEx.code() == 404) {
                    val peerTarget = localConv?.peerId ?: conversationId
                    val created = createConversation(peerTarget)
                    if (created is ChatResult.Success) {
                        api.messages(created.value.id, PAGE_SIZE_MESSAGES, if (reset) null else key?.nextCursor)
                    } else throw httpEx
                } else throw httpEx
            }
            val isSecretConversation = localConv?.type == ConversationType.SECRET.name
            // The API may contain historical retired handshake frames in addition to the latest key.
            // Pin only the newest incoming peer key frame so pagination never flips keys back and forth.
            val latestPeerHandshakeId = if (isSecretConversation) {
                response.messages
                    .filter {
                        it.senderId != account.accountId &&
                            (it.messageType == "exchange_key" || it.messageType == "exchange_key_reply") &&
                            it.content.isNotBlank()
                    }
                    .maxByOrNull { it.createdAt.epochMillisOrNull() ?: 0L }
                    ?.id
            } else {
                null
            }
            val messages = response.messages.map { dto ->
                if (dto.messageType == "exchange_key" || dto.messageType == "exchange_key_reply") {
                    if (isSecretConversation && dto.id == latestPeerHandshakeId) {
                        decryptAndMapMessageDto(
                            dto = dto,
                            accountId = account.accountId,
                            isSecretConversationHint = true,
                        )
                    } else {
                        dto.toDomain(account.accountId).copy(isMine = dto.senderId == account.accountId)
                    }
                } else {
                    decryptAndMapMessageDto(
                        dto = dto,
                        accountId = account.accountId,
                        isSecretConversationHint = isSecretConversation,
                    )
                }
            }
            val reactionHydrationIds = response.messages
                .filter { dto ->
                    dto.reactions == null &&
                        dto.deletedAt == null &&
                        dto.messageType != "exchange_key" &&
                        dto.messageType != "exchange_key_reply"
                }
                .map { it.id }
                .distinct()
            val dtoById = response.messages.associateBy { it.id }
            val hydratedMessages = messages.map { mapped ->
                val dto = dtoById[mapped.serverId ?: mapped.clientId]
                val preserveExistingReactions = dto?.reactions == null
                mapped to preserveExistingReactions
            }
            check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
            mergeAndPersistBatch(
                accountId = account.accountId,
                conversationId = resolvedConversationId,
                items = hydratedMessages,
                source = MergeSource.REST,
                knownConversation = localConv,
            )
            if (isSecretConversation) {
                // An older pagination page may contain a retired key. Restore
                // the latest persisted frame after the page has been merged.
                ensureSecretChatHandshake(resolvedConversationId)
            }
            val hasMore = response.hasMoreForPagination()
            dao.upsertRemoteKey(
                RemoteKeyEntity(account.accountId, scope, response.nextCursor, hasMore, now()),
            )
            if (reactionHydrationIds.isNotEmpty()) {
                val hydrationGeneration = generation
                val preHydrationAt = now()
                this@OfflineFirstChatRepository.scope.launch(Dispatchers.IO) {
                    try {
                        val batchReactions = fetchBatchReactionsBestEffort(reactionHydrationIds) ?: return@launch
                        if (!sessionGeneration.isCurrent(hydrationGeneration)) return@launch
                        val mutationAt = now()
                        val existing = dao.messages(account.accountId, resolvedConversationId)
                        val byIdentity = HashMap<String, MessageEntity>(existing.size * 2)
                        existing.forEach { entity ->
                            byIdentity[entity.clientId] = entity
                            entity.serverId?.let { byIdentity[it] = entity }
                        }
                        batchReactions.forEach { (messageId, reactionsMap) ->
                            val target = byIdentity[messageId] ?: return@forEach
                            // Never overwrite a newer realtime reaction that arrived while REST was in flight.
                            if (target.lastMutationAtEpochMillis > preHydrationAt) return@forEach
                            val storageString = reactionsMap.toReactionsStorageString()
                            if (target.reactionsJson != storageString) {
                                dao.updateMessageReactions(
                                    accountId = account.accountId,
                                    conversationId = target.conversationId,
                                    clientId = target.clientId,
                                    reactionsJson = storageString,
                                    mutationAtEpochMillis = mutationAt,
                                )
                            }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Throwable) {
                        // Best-effort reaction hydration must never crash the process scope.
                    }
                }
            }
            Page(hydratedMessages.map { it.first }, PaginationCursor(response.nextCursor), hasMore)
        }
        }
    }

    private suspend fun decryptAndMapMessageDto(
        dto: ir.coffevista.vista_native.features.chat.data.remote.MessageDto,
        accountId: String,
        isSecretConversationHint: Boolean? = null,
    ): Message {
        val conversationId = dto.conversationId
        val isSecretConversation = dto.isSecret ||
            (isSecretConversationHint ?: (
                dao.conversation(accountId, conversationId)?.type == ConversationType.SECRET.name
            ))
        // 1. Process key exchange messages strictly for verified Secret Chats and expected peer
        if (isSecretConversation && (dto.messageType == "exchange_key" || dto.messageType == "exchange_key_reply")) {
            val conv = dao.conversation(accountId, conversationId)
            val isExpectedPeer = conv?.peerId.isNullOrBlank() || dto.senderId == conv?.peerId
            if (dto.senderId != accountId && isExpectedPeer && dto.content.isNotBlank()) {
                val frameTs = dto.createdAt.epochMillisOrNull() ?: 0L
                val decodedPeerBytes = runCatching { Base64.decode(dto.content.trim(), Base64.DEFAULT) }
                    .getOrNull()
                    ?.takeIf { it.size == 32 }
                if (decodedPeerBytes != null) {
                    persistPeerPublicKeyWithTofuWarning(
                        accountId = accountId,
                        conversationId = conversationId,
                        peerId = conv?.peerId,
                        newKeyBytes = decodedPeerBytes,
                        frameTimestampMillis = frameTs,
                        isSecretVerified = true,
                    )
                    if (dto.messageType == "exchange_key") {
                        scope.launch {
                            val myKeyPair = e2eeService.getOrGenerateKeyPair(accountId)
                            runCatching {
                                sendSecretHandshakeFrame(
                                    accountId = accountId,
                                    conversationId = conversationId,
                                    messageType = "exchange_key_reply",
                                    publicKey = myKeyPair.publicKeyB64,
                                )
                            }
                        }
                    }
                    redecryptSecretMessages(accountId, conversationId)
                }
            }
        }

        var contentText = dto.content
        var replyText = dto.replyToContent

        // 2. Decrypt if ciphertext
        val peerPub = resolvePeerPublicKey(accountId, conversationId)
        if (peerPub != null && isSecretConversation) {
            val myKeyPair = e2eeService.getOrGenerateKeyPair(accountId)
            val sharedSecret = runCatching { e2eeService.computeSharedSecret(myKeyPair.privateKey, peerPub) }.getOrNull()
            if (sharedSecret != null) {
                if (e2eeService.isEncryptedPayload(contentText)) {
                    decryptSecretPayloadWithKey(
                        accountId = accountId,
                        payload = contentText,
                        myPrivateKey = myKeyPair.privateKey,
                        peerPublicKey = peerPub,
                        sharedSecret = sharedSecret,
                        conversationId = conversationId,
                        senderId = dto.senderId,
                        messageId = dto.id,
                        isMine = dto.senderId == accountId,
                    )?.let { contentText = it }
                }
                if (replyText != null && e2eeService.isEncryptedPayload(replyText)) {
                    decryptSecretPayloadWithKey(
                        accountId = accountId,
                        payload = replyText,
                        myPrivateKey = myKeyPair.privateKey,
                        peerPublicKey = peerPub,
                        sharedSecret = sharedSecret,
                        conversationId = conversationId,
                        senderId = dto.senderId,
                        messageId = dto.id,
                        isMine = dto.senderId == accountId,
                        field = "reply",
                    )?.let { replyText = it }
                }
            }
        }

        // 2b. Decrypt group message if ciphertext matches VE2E_GROUP_V1
        if (contentText.startsWith(ir.coffevista.vista_native.features.chat.data.security.ChatE2EEService.PREFIX_GROUP_V1)) {
            e2eeService.markGroupE2EEActive(conversationId)
            val senderKey = e2eeService.getGroupSenderKey(conversationId, dto.senderId)
            if (!senderKey.isNullOrBlank()) {
                val attempt = runCatching { e2eeService.decryptGroupMessage(contentText, senderKey) }.getOrNull()
                if (attempt != null) {
                    contentText = attempt
                }
            }
        }
        if (replyText != null && replyText.startsWith(ir.coffevista.vista_native.features.chat.data.security.ChatE2EEService.PREFIX_GROUP_V1)) {
            val replySenderId = dto.replyToMessageId?.let { dao.messageByIdentity(accountId, conversationId, it, it)?.senderId }
                ?: dto.originalSenderId ?: dto.senderId
            val replySenderKey = e2eeService.getGroupSenderKey(conversationId, replySenderId)
            if (!replySenderKey.isNullOrBlank()) {
                val replyAttempt = runCatching { e2eeService.decryptGroupMessage(replyText, replySenderKey) }.getOrNull()
                if (replyAttempt != null) {
                    replyText = replyAttempt
                }
            }
        }

        return dto.toDomain(accountId).copy(
            isMine = dto.senderId == accountId,
            content = when {
                dto.deletedAt != null -> MessageContent.Deleted
                isSecretConversation && e2eeService.isEncryptedPayload(contentText) ->
                    MessageContent.EncryptedUnavailable
                StructuredMessageFormatter.isStructuredMessageType(dto.messageType) ->
                    MessageContent.Structured(dto.messageType, contentText)
                dto.messageType == "exchange_key" || dto.messageType == "exchange_key_reply" ->
                    // The protocol payload must survive Room persistence so a
                    // restart can validate and reconcile the current key pair.
                    // The transcript query excludes these transport frames.
                    MessageContent.Text(dto.content)
                contentText.startsWith("wf:") -> MessageContent.Text("")
                else -> MessageContent.Text(contentText)
            },
            replyToContent = replyText?.takeUnless {
                isSecretConversation && e2eeService.isEncryptedPayload(it)
            },
            opaqueEncryptedPayload = dto.content.takeIf {
                dto.deletedAt == null && isSecretConversation && e2eeService.isEncryptedPayload(contentText)
            },
        )
    }

    private fun Message.hideOpaqueEncryptedPayload(): Message {
        val safeContent = when (val value = content) {
            is MessageContent.Text -> if (e2eeService.isEncryptedEnvelope(value.value)) {
                MessageContent.EncryptedUnavailable
            } else {
                value
            }
            is MessageContent.Structured -> if (e2eeService.isEncryptedEnvelope(value.payload)) {
                MessageContent.EncryptedUnavailable
            } else {
                value
            }
            else -> value
        }
        val safeReply = replyToContent?.takeUnless(e2eeService::isEncryptedEnvelope)
        return if (safeContent == content && safeReply == replyToContent) {
            this
        } else {
            copy(content = safeContent, replyToContent = safeReply)
        }
    }

    override suspend fun sendText(conversationId: String, text: String, clientId: String?): ChatResult<Message> =
        sendTextInternal(conversationId, text, replyTo = null, replyOverride = null, clientIdOverride = clientId)

    override suspend fun sendSharedPost(
        conversationId: String,
        post: ir.coffevista.vista_native.features.chat.domain.model.SharedPostDraft,
    ): ChatResult<Message> = sendTextInternal(
        conversationId = conversationId,
        text = pendingJson.encodeToString(
            ir.coffevista.vista_native.features.chat.domain.model.SharedPostDraft.serializer(),
            post,
        ),
        replyTo = null,
        replyOverride = null,
        messageType = "sharedPost",
    )

    override suspend fun sendDuelInvite(
        conversationId: String,
        payloadJson: String,
    ): ChatResult<Message> = sendTextInternal(
        conversationId = conversationId,
        text = payloadJson,
        replyTo = null,
        replyOverride = null,
        messageType = "gameInvite",
    )

    override suspend fun sendMicroContract(
        conversationId: String,
        contract: ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload,
        action: String,
    ): ChatResult<Message> {
        var syncedContract = contract
        val syncResult = runCatching {
            when (action) {
                "create" -> api.createContract(
                    ir.coffevista.vista_native.features.chat.data.remote.CreateChatContractRequest(
                        id = contract.id,
                        conversationId = contract.conversationId,
                        partyBId = contract.partyBId,
                        partyAName = contract.partyAName,
                        partyBName = contract.partyBName,
                        category = contract.category,
                        title = contract.title,
                        terms = contract.terms,
                        amountLabel = contract.amountLabel,
                        dueAt = contract.dueAtIso,
                        attachmentName = contract.attachmentName,
                        attachmentSha256 = contract.attachmentSha256,
                        partyAPubKey = contract.partyAPubKey,
                        partyASignature = contract.partyASignature,
                    ),
                )
                "sign" -> api.signContract(
                    contract.id,
                    ir.coffevista.vista_native.features.chat.data.remote.SignChatContractRequest(
                        partyBPubKey = contract.partyBPubKey.orEmpty(),
                        partyBSignature = contract.partyBSignature.orEmpty(),
                    ),
                )
                "withdraw" -> api.withdrawContract(contract.id)
                "complete" -> api.completeContract(contract.id)
                "reject" -> api.rejectContract(
                    contract.id,
                    ir.coffevista.vista_native.features.chat.data.remote.ContractReasonRequest(
                        reason = contract.rejectionReason,
                    ),
                )
                "terminate_request" -> api.requestContractTermination(
                    contract.id,
                    ir.coffevista.vista_native.features.chat.data.remote.TerminationRequestBody(
                        reason = contract.terminationReason,
                        pubkey = contract.terminationReqPubKey.orEmpty(),
                        signature = contract.terminationReqSignature.orEmpty(),
                        requestedAt = contract.terminationRequestedAtIso,
                    ),
                )
                "terminate_confirm" -> api.confirmContractTermination(
                    contract.id,
                    ir.coffevista.vista_native.features.chat.data.remote.TerminationConfirmBody(
                        pubkey = contract.terminationConfirmPubKey.orEmpty(),
                        signature = contract.terminationConfirmSignature.orEmpty(),
                    ),
                )
                "terminate_reject" -> api.rejectContractTermination(
                    contract.id,
                    ir.coffevista.vista_native.features.chat.data.remote.ContractReasonRequest(
                        reason = contract.rejectionReason,
                    ),
                )
                "terminate_cancel" -> api.cancelContractTermination(contract.id)
                "dispute" -> api.disputeContract(
                    contract.id,
                    ir.coffevista.vista_native.features.chat.data.remote.ContractReasonRequest(
                        reason = contract.disputeReason,
                    ),
                )
                else -> null
            }
        }
        val response = syncResult.getOrElse {
            return ChatResult.Failure("ارتباط با سرور برای ثبت قول‌نامه برقرار نشد", true)
        }
        if (response != null) {
            if (!response.isSuccessful) {
                val errBody = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
                val serverMsg = Regex(""""message"\s*:\s*"([^"]+)"""").find(errBody)?.groupValues?.getOrNull(1)
                    ?: Regex(""""error"\s*:\s*"([^"]+)"""").find(errBody)?.groupValues?.getOrNull(1)
                val userMessage = when {
                    response.code() >= 500 ||
                        serverMsg.equals("internal server error", ignoreCase = true) ->
                        "خطای موقت سرور در ثبت قول‌نامه؛ لطفاً لحظاتی دیگر دوباره تلاش کنید"
                    !serverMsg.isNullOrBlank() && serverMsg.any { it in '\u0600'..'\u06FF' } ->
                        serverMsg
                    else -> "ثبت وضعیت قول‌نامه در سرور ناموفق بود"
                }
                return ChatResult.Failure(userMessage, response.code() >= 500)
            }
            response.body()?.let { dto ->
                syncedContract = syncedContract.copy(
                    trackingCode = dto.trackingCode.ifBlank { syncedContract.trackingCode },
                    status = dto.status.ifBlank { syncedContract.status },
                    partyAName = dto.partyAName.takeUnless { it.isBlank() || it == "شما" } ?: syncedContract.partyAName,
                    partyBName = dto.partyBName.takeUnless { it.isBlank() || it == "شما" } ?: syncedContract.partyBName,
                    partyACompleted = dto.partyACompleted || syncedContract.partyACompleted,
                    partyBCompleted = dto.partyBCompleted || syncedContract.partyBCompleted,
                )
            }
        }
        val payloadJson = ir.coffevista.vista_native.features.chat.domain.model.MicroContractCodec.serialize(syncedContract)
        return sendTextInternal(
            conversationId = conversationId,
            text = payloadJson,
            replyTo = null,
            replyOverride = null,
            messageType = ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload.TYPE_MICRO_CONTRACT,
        )
    }

    override suspend fun getContractWebViewUrl(contractId: String): ChatResult<String> = runCatching {
        val res = api.createContractWebViewToken(contractId)
        val url = res.body()?.verifyUrl.orEmpty()
        if (res.isSuccessful && url.isNotBlank()) {
            ChatResult.Success(url)
        } else {
            ChatResult.Failure("دریافت لینک امن نسخه چاپی ناموفق بود", res.code() >= 500)
        }
    }.getOrElse {
        ChatResult.Failure("خطا در ارتباط با سرور برای ساخت لینک چاپی", true)
    }

    override suspend fun getContractEvents(
        contractId: String,
    ): ChatResult<List<ir.coffevista.vista_native.features.chat.domain.model.MicroContractEvent>> = runCatching {
        val res = api.getContractEvents(contractId)
        if (res.isSuccessful) {
            val mapped = res.body()?.events.orEmpty().map {
                ir.coffevista.vista_native.features.chat.domain.model.MicroContractEvent(
                    id = it.id,
                    contractId = it.contractId,
                    actorId = it.actorId,
                    actorName = it.actorName,
                    eventType = it.eventType,
                    reason = it.reason,
                    createdAt = it.createdAt,
                )
            }
            ChatResult.Success(mapped)
        } else {
            ChatResult.Failure("دریافت تاریخچه قول‌نامه ناموفق بود", res.code() >= 500)
        }
    }.getOrElse {
        ChatResult.Failure("خطا در دریافت تاریخچه قول‌نامه", true)
    }

    override suspend fun getContractTerminationCanonical(contractId: String): ChatResult<String> = runCatching {
        val res = api.getContract(contractId)
        val canon = res.body()?.terminationCanonicalPayload.orEmpty()
        if (res.isSuccessful && canon.isNotBlank()) {
            ChatResult.Success(canon)
        } else {
            ChatResult.Failure("متن اقاله در سرور یافت نشد", res.code() >= 500)
        }
    }.getOrElse {
        ChatResult.Failure("خطا در دریافت متن اقاله", true)
    }

    private fun mapSprintRoomDto(dto: ir.coffevista.vista_native.features.chat.data.remote.SprintRoomDto): ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload {
        val currentMillis = now()
        val cleanPostId = dto.postId.takeUnless { it == "00000000-0000-0000-0000-000000000000" }.orEmpty()
        val resolvedScope = dto.scope.ifBlank { if (cleanPostId.isBlank()) "group" else "post" }
        val mappedSummary = dto.summary?.let { s ->
            ir.coffevista.vista_native.features.chat.domain.model.SprintSummaryPayload(
                roomId = dto.id,
                topic = s.topic.ifBlank { dto.topic },
                overview = s.overview,
                consensusPoints = s.consensusPoints,
                keyQuotes = s.keyQuotes,
                actionItems = s.actionItems,
                messageCount = s.messageCount,
                participantCount = s.participantCount.coerceAtLeast(1),
                usedAi = s.usedAi,
                generatedAtEpochMillis = currentMillis,
            )
        }
        return ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload(
            id = dto.id,
            postId = cleanPostId,
            conversationId = dto.conversationId,
            creatorId = dto.creatorId,
            scope = resolvedScope,
            topic = dto.topic,
            postExcerpt = dto.postExcerpt,
            durationMinutes = dto.durationMinutes.coerceIn(15, 180),
            expiresAtEpochMillis = currentMillis + dto.remainingSeconds.coerceAtLeast(0L) * 1000L,
            status = dto.status.ifBlank { ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload.STATUS_ACTIVE },
            participantCount = dto.participantCount.coerceAtLeast(1),
            summary = mappedSummary,
            createdAtEpochMillis = currentMillis,
            updatedAtEpochMillis = currentMillis,
        )
    }

    override suspend fun getConversationSprintRoom(
        conversationId: String,
    ): ChatResult<ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload?> {
        return try {
            val res = api.getConversationSprintRoom(conversationId)
            val body = res.body()
            when {
                res.isSuccessful && body != null -> ChatResult.Success(mapSprintRoomDto(body))
                res.code() == 404 -> ChatResult.Success(null)
                else -> ChatResult.Failure("دریافت وضعیت اسپرینت ناموفق بود", true)
            }
        } catch (t: Throwable) {
            ChatResult.Failure(t.toSafeUserError("دریافت وضعیت اسپرینت"), true)
        }
    }

    override suspend fun createGroupSprintRoom(
        conversationId: String,
        topic: String,
        postExcerpt: String,
        durationMinutes: Int,
    ): ChatResult<ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload> {
        return try {
            val res = api.createSprintRoom(
                ir.coffevista.vista_native.features.chat.data.remote.CreateSprintRoomRequest(
                    postId = "",
                    conversationId = conversationId,
                    topic = topic,
                    postExcerpt = postExcerpt,
                    durationMinutes = durationMinutes,
                ),
            )
            val body = res.body()
            if (res.isSuccessful && body != null) {
                runCatching { refreshMessages(conversationId) }
                ChatResult.Success(mapSprintRoomDto(body))
            } else {
                val rawErr = runCatching { res.errorBody()?.string().orEmpty() }.getOrDefault("")
                val msg = ir.coffevista.vista_native.core.network.BackendErrorParser.parse(rawErr).message
                    ?: "ایجاد اسپرینت گروهی ناموفق بود"
                ChatResult.Failure(msg, res.code() >= 500)
            }
        } catch (t: Throwable) {
            ChatResult.Failure(t.toSafeUserError("ایجاد اسپرینت گروهی"), true)
        }
    }

    override suspend fun synthesizeSprintRoom(
        conversationId: String,
        roomId: String,
    ): ChatResult<ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload> {
        return try {
            val res = api.synthesizeSprintRoom(roomId)
            val body = res.body()
            if (res.isSuccessful && body != null) {
                runCatching { refreshMessages(conversationId) }
                ChatResult.Success(mapSprintRoomDto(body))
            } else {
                val rawErr = runCatching { res.errorBody()?.string().orEmpty() }.getOrDefault("")
                val msg = ir.coffevista.vista_native.core.network.BackendErrorParser.parse(rawErr).message
                    ?: "جمع‌بندی اسپرینت ناموفق بود"
                ChatResult.Failure(msg, res.code() >= 500)
            }
        } catch (t: Throwable) {
            ChatResult.Failure(t.toSafeUserError("جمع‌بندی اسپرینت"), true)
        }
    }

    override suspend fun sendSprintRoomCard(
        conversationId: String,
        room: ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload,
    ): ChatResult<Message> {
        val payloadJson = ir.coffevista.vista_native.features.chat.domain.model.SprintRoomCodec.serializeRoom(room)
        return sendTextInternal(
            conversationId = conversationId,
            text = payloadJson,
            replyTo = null,
            replyOverride = null,
            messageType = ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload.TYPE_SPRINT_ROOM,
        )
    }

    override suspend fun sendSprintSummaryCard(
        conversationId: String,
        summary: ir.coffevista.vista_native.features.chat.domain.model.SprintSummaryPayload,
    ): ChatResult<Message> {
        val payloadJson = ir.coffevista.vista_native.features.chat.domain.model.SprintRoomCodec.serializeSummary(summary)
        return sendTextInternal(
            conversationId = conversationId,
            text = payloadJson,
            replyTo = null,
            replyOverride = null,
            messageType = ir.coffevista.vista_native.features.chat.domain.model.SprintSummaryPayload.TYPE_SPRINT_SUMMARY,
        )
    }

    override suspend fun getDuelPreview(
        matchId: String,
        forceRefresh: Boolean,
    ): ChatResult<DuelPreview> {
        val cleanId = matchId.trim().lowercase()
        val cached = duelPreviewCache[cleanId]
        val currentMillis = now()
        if (!forceRefresh && cached != null) {
            val cachedPreview = cached.second
            val isWaitingState =
                cachedPreview.player2 == null &&
                    (cachedPreview.status == "waiting" || cachedPreview.status == "waiting_for_opponent")
            val ttlMillis = if (isWaitingState) 4_000L else 15_000L
            val expiredLocally = isWaitingState && cachedPreview.isEffectivelyExpired(currentMillis)
            if (!expiredLocally && (currentMillis - cached.first) <= ttlMillis) {
                return ChatResult.Success(cachedPreview)
            }
        }
        return remoteCall {
            val dto = api.duelPreview(cleanId)
            val preview = DuelPreview(
                matchId = dto.matchId.ifBlank { cleanId },
                status = dto.status,
                gameEnabled = dto.gameEnabled,
                player1 = DuelPreviewPlayer(
                    id = dto.player1.id,
                    name = dto.player1.name,
                    avatarUrl = dto.player1.avatarUrl,
                ),
                player2 = dto.player2?.let { p2 ->
                    DuelPreviewPlayer(
                        id = p2.id,
                        name = p2.name,
                        avatarUrl = p2.avatarUrl,
                    )
                },
                entryFee = dto.entryFee,
                baseEntryFee = dto.baseEntryFee,
                winCoinBonus = dto.winCoinBonus,
                canJoin = dto.canJoin,
                isParticipant = dto.isParticipant,
                viewerAtLimit = dto.viewerAtLimit,
                createdAt = dto.createdAt,
                expiresAt = dto.expiresAt,
                isExpired = dto.isExpired,
                cancelReason = dto.cancelReason,
            )
            duelPreviewCache[cleanId] = now() to preview
            pruneDuelPreviewCache(duelPreviewCache, now(), MAX_DUEL_PREVIEW_CACHE_SIZE, DUEL_PREVIEW_MAX_TTL_MILLIS)
            preview
        }
    }

    override suspend fun sendReply(
        conversationId: String,
        text: String,
        replyTo: Message,
        clientId: String?,
    ): ChatResult<Message> = sendTextInternal(conversationId, text, replyTo, replyOverride = null, clientIdOverride = clientId)

    override suspend fun sendAudioPinReply(
        conversationId: String,
        text: String,
        replyTo: Message,
        range: ir.coffevista.vista_native.features.chat.domain.model.AudioPinRange,
        clientId: String?,
    ): ChatResult<Message> {
        val account = sessionProvider.account.value
        val conversation = account?.let { dao.conversation(it.accountId, conversationId) }
        val overridePayload = PendingReplyPayload(
            messageId = replyTo.serverId ?: replyTo.clientId,
            content = ir.coffevista.vista_native.features.chat.domain.model.AudioPinReplyCodec
                .formatPreviewLabel(range)
                .take(MAX_REPLY_PREVIEW_LENGTH),
            senderName = if (replyTo.isMine) "شما" else conversation?.title.orEmpty().ifBlank { "کاربر" },
            kind = ir.coffevista.vista_native.features.chat.domain.model.AudioPinReplyCodec.encode(
                startMs = range.startMs,
                endMs = range.endMs,
                isMusic = range.isMusic,
            ),
        )
        return sendTextInternal(
            conversationId = conversationId,
            text = text,
            replyTo = replyTo,
            replyOverride = overridePayload,
            clientIdOverride = clientId,
        )
    }

    override suspend fun replyToProfileNote(
        conversationId: String,
        note: ProfileNote,
        senderName: String,
        text: String,
    ): ChatResult<Message> = sendTextInternal(
        conversationId = conversationId,
        text = text,
        replyTo = null,
        replyOverride = PendingReplyPayload(
            messageId = "note:${note.userId}",
            content = note.content.take(MAX_REPLY_PREVIEW_LENGTH),
            senderName = "یادداشت ${senderName.trim().ifBlank { "کاربر" }}",
            kind = "note",
        ),
    )

    override suspend fun replyToStory(
        conversationId: String,
        storyId: String,
        storyOwnerId: String,
        storyOwnerUsername: String,
        storyOwnerAvatarUrl: String?,
        storyThumbnailUrl: String?,
        storyMediaType: String,
        storyCaption: String?,
        text: String,
        storyCreatedAt: String?,
        storyExpiresAt: String?,
    ): ChatResult<Message> {
        val safeOwnerName = storyOwnerUsername.trim().ifBlank { "کاربر" }
        val payloadJson = kotlinx.serialization.json.buildJsonObject {
            put("story_id", kotlinx.serialization.json.JsonPrimitive(storyId))
            put("story_owner_id", kotlinx.serialization.json.JsonPrimitive(storyOwnerId))
            put("story_owner_username", kotlinx.serialization.json.JsonPrimitive(safeOwnerName))
            storyOwnerAvatarUrl?.takeIf(String::isNotBlank)?.let {
                put("story_owner_avatar_url", kotlinx.serialization.json.JsonPrimitive(it))
            }
            storyThumbnailUrl?.takeIf(String::isNotBlank)?.let {
                put("story_thumbnail_url", kotlinx.serialization.json.JsonPrimitive(it))
            }
            put("story_media_type", kotlinx.serialization.json.JsonPrimitive(storyMediaType))
            storyCreatedAt?.takeIf(String::isNotBlank)?.let {
                put("story_created_at", kotlinx.serialization.json.JsonPrimitive(it))
            }
            storyExpiresAt?.takeIf(String::isNotBlank)?.let {
                put("story_expires_at", kotlinx.serialization.json.JsonPrimitive(it))
            }
            put("reply_kind", kotlinx.serialization.json.JsonPrimitive("reply"))
            storyCaption?.trim()?.takeIf(String::isNotEmpty)?.let {
                put("story_caption", kotlinx.serialization.json.JsonPrimitive(it.take(180)))
            }
        }.toString()
        return sendTextInternal(
            conversationId = conversationId,
            text = text,
            replyTo = null,
            replyOverride = PendingReplyPayload(
                messageId = "story:$storyId",
                content = payloadJson,
                senderName = "استوری $safeOwnerName",
                kind = "story",
            ),
        )
    }

    override suspend fun createGroup(
        name: String,
        memberIds: List<String>,
        imageUrl: String?,
    ): ChatResult<Conversation> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedName = name.trim()
        val normalizedMembers = memberIds.map(String::trim).filter(String::isNotEmpty).distinct()
        if (normalizedName.isEmpty()) return ChatResult.Failure("نام گروه الزامی است", false)
        if (normalizedMembers.isEmpty()) return ChatResult.Failure("حداقل یک عضو انتخاب کنید", false)
        if (normalizedMembers.size > MAX_GROUP_INVITED_MEMBERS) {
            return ChatResult.Failure("حداکثر ۲۰ عضو مجاز است", false)
        }
        return remoteCall {
            val created = api.createGroup(CreateGroupRequest(normalizedName, normalizedMembers, imageUrl))
            // POST success is authoritative. A transient enrichment failure must not
            // surface as "create failed" and invite a duplicate retry.
            val info = fetchCreatedGroupInfoBestEffort { api.group(created.id) }
            val entity = ir.coffevista.vista_native.features.chat.data.remote.ConversationDto(
                id = created.id,
                conversationType = "group",
                name = info?.name?.takeIf(String::isNotBlank) ?: normalizedName,
                image = info?.image?.takeIf(String::isNotBlank) ?: imageUrl,
            ).toEntity(account.accountId, cipher, now())
            dao.upsertConversations(listOf(entity))
            entity.toDomain(cipher)
        }
    }

    override suspend fun groupInfo(conversationId: String): ChatResult<GroupInfo> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        return remoteCall {
            val info = api.group(conversationId)
            val members = api.groupMembers(conversationId).members
            val invite = fetchGroupInviteBestEffort { api.groupInvite(conversationId) }
            info.toDomainGroupInfo(
                isAdminOverride = info.isAdminFor(account.accountId, members),
                currentUserId = account.accountId,
                memberCountOverride = info.memberCount.takeIf { it > 0 } ?: members.size,
                inviteOverride = invite,
            )
        }
    }

    override suspend fun groupMembers(conversationId: String): ChatResult<List<GroupMember>> = remoteCall {
        val members = api.groupMembers(conversationId).members
        val profiles = members.map { it.userId }.filter(String::isNotBlank).chunked(PROFILE_BATCH_SIZE)
            .flatMap { api.profilesBatch(ProfileBatchRequest(it)).resolvedProfiles }
            .associateBy { it.resolvedUserId.trim().lowercase() }
        members.map { member ->
            val profile = profiles[member.userId.trim().lowercase()]
            val memberVerified = profile?.resolvedIsVerified == true
            GroupMember(
                userId = member.userId,
                username = profile?.username.orEmpty(),
                fullName = profile?.fullName,
                avatarUrl = profile?.avatarUrl.resolvedAvatarUrl(),
                isAdmin = member.isAdmin,
                joinedAtEpochMillis = member.joinedAt.epochMillisOrNull(),
                isVerified = memberVerified,
                verificationType = if (memberVerified) {
                    profile?.verificationType?.trim()?.takeIf(String::isNotEmpty)
                } else null,
                role = if (memberVerified) profile?.resolvedRole else null,
            )
        }
    }

    override suspend fun updateGroup(
        conversationId: String,
        name: String?,
        imageUrl: String?,
    ): ChatResult<GroupInfo> {
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedName = name?.trim()?.takeIf(String::isNotEmpty)
        if (normalizedName == null && imageUrl == null) return ChatResult.Failure("تغییری وارد نشده است", false)
        return remoteCall {
            api.updateGroup(conversationId, UpdateGroupRequest(normalizedName, imageUrl))
            val info = api.group(conversationId)
            val existing = dao.conversation(account.accountId, conversationId)
            if (existing != null) dao.upsertConversations(
                listOf(existing.copy(title = info.name, avatarUrl = info.image.resolvedAvatarUrl(), lastSyncedAtEpochMillis = now())),
            )
            info.toDomainGroupInfo(
                isAdminOverride = info.isAdminFor(account.accountId, emptyList()),
                currentUserId = account.accountId,
            )
        }
    }

    override suspend fun addGroupMembers(conversationId: String, memberIds: List<String>): ChatResult<Int> {
        val normalized = memberIds.map(String::trim).filter(String::isNotEmpty).distinct()
        if (normalized.isEmpty()) return ChatResult.Failure("عضوی انتخاب نشده است", false)
        return remoteCall { api.addGroupMembers(conversationId, GroupMembersRequest(normalized)).added }
    }

    override suspend fun removeGroupMember(conversationId: String, memberId: String): ChatResult<Unit> = remoteCall {
        api.removeGroupMember(conversationId, memberId)
    }

    override suspend fun setGroupAdmin(
        conversationId: String,
        memberId: String,
        makeAdmin: Boolean,
    ): ChatResult<Unit> = remoteCall {
        api.setGroupAdmin(conversationId, memberId, SetGroupAdminRequest(makeAdmin))
    }

    override suspend fun groupInvite(conversationId: String): ChatResult<String?> = remoteCall {
        api.groupInvite(conversationId).inviteCode
    }

    override suspend fun setGroupInviteEnabled(conversationId: String, enabled: Boolean): ChatResult<String?> = remoteCall {
        api.updateGroupInvite(conversationId, GroupInviteRequest(enabled)).inviteCode
    }

    override suspend fun regenerateGroupInvite(conversationId: String): ChatResult<String?> = remoteCall {
        api.updateGroupInvite(conversationId, GroupInviteRequest()).inviteCode
    }

    override suspend fun previewGroupInvite(inviteCode: String): ChatResult<GroupInvitePreview> {
        val code = extractInviteCode(inviteCode)
        if (code.isEmpty()) return ChatResult.Failure("کد یا لینک دعوت معتبر نیست", false)
        return remoteCall {
            val preview = api.previewGroupInvite(code)
            GroupInvitePreview(
                id = preview.id,
                name = preview.name,
                imageUrl = preview.image.resolvedAvatarUrl(),
                inviteEnabled = preview.inviteEnabled,
                memberCount = preview.memberCount,
                maxMembers = preview.maxMembers,
                isFull = preview.isFull,
                isMember = preview.isMember,
            )
        }
    }

    override suspend fun joinGroup(inviteCode: String): ChatResult<Conversation> {
        val account = sessionProvider.account.value ?: return loggedOut()
        val code = extractInviteCode(inviteCode)
        if (code.isEmpty()) return ChatResult.Failure("کد یا لینک دعوت معتبر نیست", false)
        return remoteCall {
            val joined = api.joinGroup(code)
            val info = api.group(joined.id)
            val entity = ir.coffevista.vista_native.features.chat.data.remote.ConversationDto(
                id = joined.id,
                conversationType = "group",
                name = info.name,
                image = info.image,
            ).toEntity(account.accountId, cipher, now())
            dao.upsertConversations(listOf(entity))
            entity.toDomain(cipher)
        }
    }

    override suspend fun myGroupJoinRequests(): ChatResult<List<MyGroupJoinRequest>> = remoteCall {
        api.myGroupJoinRequests().requests.mapNotNull { dto ->
            val id = dto.conversationId.trim()
            if (id.isEmpty()) null
            else MyGroupJoinRequest(
                conversationId = id,
                status = GroupJoinRequestStatus.fromRaw(dto.status),
                createdAtIso = dto.createdAt,
            )
        }
    }

    override suspend fun requestJoinGroup(
        conversationId: String,
        message: String,
    ): ChatResult<GroupJoinRequestState> = remoteCall {
        val dto = api.requestJoinGroup(conversationId, GroupJoinRequestBody(message = message.trim().take(200)))
        GroupJoinRequestState(
            conversationId = dto.conversationId.ifBlank { conversationId },
            status = GroupJoinRequestStatus.fromRaw(dto.status),
            message = dto.message.orEmpty(),
            alreadyMember = dto.alreadyMember,
        )
    }

    override suspend fun cancelGroupJoinRequest(conversationId: String): ChatResult<Unit> = remoteCall {
        api.cancelGroupJoinRequest(conversationId)
    }

    override suspend fun groupJoinRequestStatus(conversationId: String): ChatResult<GroupJoinRequestState> = remoteCall {
        val dto = api.groupJoinRequestStatus(conversationId)
        GroupJoinRequestState(
            conversationId = dto.conversationId.ifBlank { conversationId },
            status = GroupJoinRequestStatus.fromRaw(dto.status),
            message = dto.message.orEmpty(),
            alreadyMember = dto.alreadyMember,
        )
    }

    override suspend fun groupJoinRequests(conversationId: String): ChatResult<List<GroupJoinRequest>> = remoteCall {
        api.groupJoinRequests(conversationId).requests.mapNotNull { dto ->
            val uid = dto.userId.trim()
            if (uid.isEmpty()) null
            else GroupJoinRequest(
                conversationId = dto.conversationId.ifBlank { conversationId },
                userId = uid,
                username = dto.username.orEmpty(),
                avatarUrl = dto.avatar.resolvedAvatarUrl(),
                message = dto.message.orEmpty(),
                status = GroupJoinRequestStatus.fromRaw(dto.status),
                createdAtIso = dto.createdAt,
            )
        }
    }

    override suspend fun approveGroupJoinRequest(conversationId: String, userId: String): ChatResult<Unit> = remoteCall {
        api.approveGroupJoinRequest(conversationId, userId)
    }

    override suspend fun rejectGroupJoinRequest(conversationId: String, userId: String): ChatResult<Unit> = remoteCall {
        api.rejectGroupJoinRequest(conversationId, userId)
    }

    private fun extractInviteCode(raw: String): String {
        val cleaned = raw.trim()
            .substringBefore('#')
            .substringBefore('?')
            .trimEnd('/')
        if (cleaned.isEmpty()) return ""
        return cleaned.substringAfterLast('/').trim()
    }

    override suspend fun leaveGroup(conversationId: String): ChatResult<Unit> {
        val account = sessionProvider.account.value ?: return loggedOut()
        return remoteCall {
            api.leaveGroup(conversationId)
            dao.deleteConversationMessages(account.accountId, conversationId)
            dao.deleteConversation(account.accountId, conversationId)
        }
    }

    override suspend fun deleteGroup(conversationId: String): ChatResult<Unit> {
        val account = sessionProvider.account.value ?: return loggedOut()
        return remoteCall {
            api.deleteGroup(conversationId)
            dao.deleteConversationMessages(account.accountId, conversationId)
            dao.deleteConversation(account.accountId, conversationId)
        }
    }

    override suspend fun conversationKeys(conversationId: String): ChatResult<List<String>> = remoteCall {
        api.conversationKeys(conversationId).participants
    }

    private suspend fun sendTextInternal(
        conversationId: String,
        text: String,
        replyTo: Message?,
        replyOverride: PendingReplyPayload?,
        messageType: String = "text",
        clientIdOverride: String? = null,
    ): ChatResult<Message> = runDurableOperation(scope) {
        var createdAccountId: String? = null
        var createdClientId: String? = null
        var optimisticPersisted = false
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                val accId = createdAccountId
                val cid = createdClientId
                if (optimisticPersisted && accId != null && cid != null) {
                    markPendingFailedSafely(accId, conversationId, cid)
                }
                ChatResult.Failure(
                    message = error.toSafeUserError("ارسال پیام انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            sessionProvider.synchronize()
            val account = sessionProvider.account.value ?: return@executeDurableMutationWithFallback loggedOut()
            val normalized = text.trim()
            if (normalized.isEmpty()) return@executeDurableMutationWithFallback ChatResult.Failure("پیام خالی است", retryable = false)
            if (normalized.length > MAX_TEXT_LENGTH) {
                return@executeDurableMutationWithFallback ChatResult.Failure("متن پیام بیش از حد مجاز است", retryable = false)
            }
            val conversation = dao.conversation(account.accountId, conversationId)
            val clientId = clientIdOverride ?: newId()
            val replyPayload = replyOverride ?: replyTo?.let { source ->
                val rawReplyContent = when (val content = source.content) {
                    is MessageContent.Text -> content.value
                    is MessageContent.Structured -> content.payload
                    MessageContent.Deleted -> "این پیام حذف شده است"
                    MessageContent.EncryptedUnavailable -> return@executeDurableMutationWithFallback ChatResult.Failure(
                        "پاسخ به پیام محافظت‌شده در دسترس نیست",
                        retryable = false,
                    )
                }
                val formattedReplyContent = StructuredMessageFormatter.formatStructuredOrJsonPreview(
                    raw = rawReplyContent,
                    transportType = source.transportType,
                    sharedPostWithColon = true,
                ) ?: rawReplyContent
                val replyContent = formattedReplyContent.take(MAX_REPLY_PREVIEW_LENGTH)
                PendingReplyPayload(
                    messageId = source.serverId ?: source.clientId,
                    content = replyContent,
                    senderName = if (source.isMine) "شما" else conversation?.title.orEmpty().ifBlank { "کاربر" },
                    kind = source.attachment?.kind?.wireName
                        ?: (source.content as? MessageContent.Structured)?.kind
                        ?: "text",
                )
            }
            val pendingPayload = PendingTextPayload(
                text = normalized,
                reply = replyPayload,
                messageType = messageType,
            )
            val optimistic = Message(
                accountId = account.accountId,
                conversationId = conversationId,
                clientId = clientId,
                serverId = null,
                senderId = account.accountId,
                content = if (messageType == "text") MessageContent.Text(normalized)
                else MessageContent.Structured(messageType, normalized),
                createdAtEpochMillis = now(),
                status = MessageStatus.PENDING,
                replyToMessageId = replyPayload?.messageId,
                replyToContent = replyPayload?.content,
                replyToSenderName = replyPayload?.senderName,
                replyToKind = replyPayload?.kind,
                isMine = true,
            )
            // Persist pending operation BEFORE optimistic message so concurrent
            // remote merges always observe hasLocalPendingOperation = true.
            dao.upsertPending(
                PendingOperationEntity(
                    accountId = account.accountId,
                    conversationId = conversationId,
                    clientId = clientId,
                    type = "SEND_TEXT",
                    payloadCiphertext = cipher.encrypt(
                        account.accountId,
                        conversationId,
                        "$clientId:pending",
                        pendingJson.encodeToString(PendingTextPayload.serializer(), pendingPayload),
                    ),
                    attempts = 0,
                    createdAtEpochMillis = optimistic.createdAtEpochMillis,
                ),
            )
            try {
                mergeAndPersist(optimistic, MergeSource.OPTIMISTIC)
            } catch (error: Throwable) {
                runCatching { dao.deletePending(account.accountId, clientId) }
                throw error
            }
            createdAccountId = account.accountId
            createdClientId = clientId
            optimisticPersisted = true
            sendPending(optimistic, pendingPayload)
        }
    }

    override suspend fun sendAttachment(
        conversationId: String,
        draft: ChatAttachmentDraft,
    ): ChatResult<Message> = runDurableOperation(scope) {
        var createdAccountId: String? = null
        var createdClientId: String? = null
        var optimisticPersisted = false
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                val accId = createdAccountId
                val cid = createdClientId
                if (optimisticPersisted && accId != null && cid != null) {
                    markPendingFailedSafely(accId, conversationId, cid, includeTransfer = true)
                }
                ChatResult.Failure(
                    message = error.toSafeUserError("ارسال فایل انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            sessionProvider.synchronize()
            val account = sessionProvider.account.value ?: return@executeDurableMutationWithFallback loggedOut()
            val conversation = resolveAuthoritativeConversation(account.accountId, conversationId)
                ?: return@executeDurableMutationWithFallback ChatResult.Failure("اطلاعات گفتگو هنوز همگام‌سازی نشده است؛ لطفاً پس از اتصال دوباره تلاش کنید", retryable = true)
            val isSecret = conversation.type.equals(ConversationType.SECRET.name, ignoreCase = true)
            if (draft.uri.isBlank() || draft.fileName.isBlank() || draft.mimeType.isBlank() || draft.sizeBytes <= 0L) {
                return@executeDurableMutationWithFallback ChatResult.Failure("فایل انتخاب‌شده معتبر نیست", retryable = false)
            }
            val caption = draft.caption.trim().take(MAX_TEXT_LENGTH)

            val plainPrepared = try {
                mediaUploader.prepare(
                    accountId = account.accountId,
                    conversationId = conversationId,
                    draft = draft.copy(caption = caption),
                    validateContent = true,
                )
            } catch (error: Throwable) {
                return@executeDurableMutationWithFallback ChatResult.Failure(
                    error.message?.takeIf(String::isNotBlank) ?: "فایل انتخاب‌شده قابل ارسال نیست",
                    retryable = false,
                )
            }
            val clientId = newId()
            val createdAt = now()
            val prepared = if (isSecret) {
                val peerPub = resolvePeerPublicKey(account.accountId, conversationId)
                    ?: run {
                        ensureSecretChatHandshake(conversationId)
                        resolvePeerPublicKey(account.accountId, conversationId)
                    }
                    ?: return@executeDurableMutationWithFallback ChatResult.Failure("کلید عمومی مخاطب برای ارسال رسانه محرمانه آماده نیست", retryable = false)
                val myKeyPair = e2eeService.getOrGenerateKeyPair(account.accountId)
                val sharedSecret = runCatching { e2eeService.computeSharedSecret(myKeyPair.privateKey, peerPub) }.getOrNull()
                    ?: return@executeDurableMutationWithFallback ChatResult.Failure("خطا در ایجاد کلید مشترک رسانه", retryable = false)

                val pendingDir = java.io.File(context.filesDir, "secret_pending_uploads").apply { mkdirs() }
                val encFile = java.io.File(pendingDir, "sec_up_${clientId}.bin")
                val parsedUri = Uri.parse(plainPrepared.draft.uri)
                val inputStream = if (parsedUri.scheme == "file" || parsedUri.scheme.isNullOrEmpty()) {
                    val f = java.io.File(parsedUri.path ?: plainPrepared.draft.uri)
                    if (f.exists() && f.canRead()) f.inputStream() else context.contentResolver.openInputStream(parsedUri)
                } else {
                    context.contentResolver.openInputStream(parsedUri)
                } ?: return@executeDurableMutationWithFallback ChatResult.Failure("فایل انتخاب‌شده قابل خواندن نیست", retryable = false)

                val tempPlain = java.io.File.createTempFile("raw_chat_", ".tmp", context.cacheDir)
                try {
                    inputStream.use { input ->
                        tempPlain.outputStream().use { output -> input.copyTo(output) }
                    }
                    e2eeService.encryptFile(tempPlain, encFile, sharedSecret)
                } finally {
                    tempPlain.delete()
                }
                val encDraft = plainPrepared.draft.copy(
                    uri = Uri.fromFile(encFile).toString(),
                    sizeBytes = encFile.length(),
                )
                try {
                    mediaUploader.prepare(
                        accountId = account.accountId,
                        conversationId = conversationId,
                        draft = encDraft,
                        existingObjectKey = plainPrepared.objectKey,
                        validateContent = false,
                    )
                } catch (error: Throwable) {
                    encFile.delete()
                    return@executeDurableMutationWithFallback ChatResult.Failure(
                        error.message?.takeIf(String::isNotBlank) ?: "فایل انتخاب‌شده قابل ارسال نیست",
                        retryable = false,
                    )
                }
            } else {
                plainPrepared
            }
            val validatedDraft = prepared.draft
            val displayLocalUri = plainPrepared.draft.uri
            val optimistic = Message(
                accountId = account.accountId,
                conversationId = conversationId,
                clientId = clientId,
                serverId = null,
                senderId = account.accountId,
                content = MessageContent.Text(if (caption.startsWith("wf:")) "" else caption),
                createdAtEpochMillis = createdAt,
                status = MessageStatus.PENDING,
                attachment = Attachment(
                    kind = validatedDraft.kind,
                    localUri = displayLocalUri,
                    fileName = validatedDraft.fileName,
                    mimeType = validatedDraft.mimeType,
                    sizeBytes = validatedDraft.sizeBytes,
                    durationSeconds = validatedDraft.durationSeconds,
                    audioTitle = validatedDraft.audioTitle,
                    audioArtist = validatedDraft.audioArtist,
                    audioAlbum = validatedDraft.waveform ?: if (validatedDraft.kind == AttachmentKind.VOICE && caption.startsWith("wf:")) caption else null,
                    progress = 0f,
                    mediaGroupId = validatedDraft.mediaGroupId,
                    transferState = TransferState.QUEUED,
                ),
                isMine = true,
            )
            // Persist transfer row BEFORE optimistic message so concurrent
            // remote merges always observe activeTransferConversationIds.
            dao.upsertTransfer(
                TransferTaskEntity(
                    accountId = account.accountId,
                    conversationId = conversationId,
                    clientId = clientId,
                    localUri = validatedDraft.uri,
                    objectKey = prepared.objectKey,
                    mimeType = validatedDraft.mimeType,
                    fileName = validatedDraft.fileName,
                    sizeBytes = validatedDraft.sizeBytes,
                    kind = validatedDraft.kind.name,
                    durationSeconds = validatedDraft.durationSeconds,
                    mediaGroupId = validatedDraft.mediaGroupId,
                    captionCiphertext = cipher.encrypt(
                        account.accountId,
                        conversationId,
                        "$clientId:transfer-caption",
                        caption,
                    ),
                    progress = 0f,
                    state = TransferState.QUEUED.name,
                    attempts = 0,
                    createdAtEpochMillis = createdAt,
                ),
            )
            try {
                mergeAndPersist(optimistic, MergeSource.OPTIMISTIC)
            } catch (error: Throwable) {
                runCatching { dao.deleteTransfer(account.accountId, clientId) }
                throw error
            }
            createdAccountId = account.accountId
            createdClientId = clientId
            optimisticPersisted = true
            uploadAndSendAttachment(optimistic, prepared)
        }
    }

    override suspend fun sendRemoteGif(conversationId: String, url: String): ChatResult<Message> = runDurableOperation(scope) {
        var createdAccountId: String? = null
        var createdClientId: String? = null
        var optimisticPersisted = false
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                val accId = createdAccountId
                val cid = createdClientId
                if (optimisticPersisted && accId != null && cid != null) {
                    markPendingFailedSafely(accId, conversationId, cid)
                }
                ChatResult.Failure(
                    message = error.toSafeUserError("ارسال گیف انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            sessionProvider.synchronize()
            val account = sessionProvider.account.value ?: return@executeDurableMutationWithFallback loggedOut()
            val conversation = resolveAuthoritativeConversation(account.accountId, conversationId)
                ?: return@executeDurableMutationWithFallback ChatResult.Failure("اطلاعات گفتگو در دسترس نیست؛ لطفاً دوباره تلاش کنید", retryable = true)
            if (conversation.type.equals(ConversationType.SECRET.name, ignoreCase = true)) {
                return@executeDurableMutationWithFallback ChatResult.Failure("ارسال گیف در این گفتگوی محافظت‌شده در دسترس نیست", retryable = false)
            }
            val normalizedUrl = url.trim()
            val parsed = runCatching { Uri.parse(normalizedUrl) }.getOrNull()
            if (parsed?.scheme == "file" || parsed?.scheme == "content") {
                val f = if (parsed.scheme == "file") java.io.File(parsed.path ?: "") else null
                val draft = ir.coffevista.vista_native.features.chat.domain.model.ChatAttachmentDraft(
                    uri = normalizedUrl,
                    fileName = f?.name ?: "animation.gif",
                    mimeType = "image/gif",
                    sizeBytes = f?.length()?.takeIf { it > 0 } ?: 1024L,
                    kind = AttachmentKind.GIF,
                )
                return@executeDurableMutationWithFallback sendAttachment(conversationId, draft)
            }
            if (parsed?.scheme != "https" || parsed.host.isNullOrBlank()) {
                return@executeDurableMutationWithFallback ChatResult.Failure("آدرس گیف معتبر نیست", retryable = false)
            }
            val clientId = newId()
            val optimistic = Message(
                accountId = account.accountId,
                conversationId = conversationId,
                clientId = clientId,
                serverId = null,
                senderId = account.accountId,
                content = MessageContent.Text(""),
                createdAtEpochMillis = now(),
                status = MessageStatus.PENDING,
                attachment = Attachment(
                    kind = AttachmentKind.GIF,
                    remoteUrl = normalizedUrl,
                    fileName = null,
                    mimeType = "image/gif",
                    sizeBytes = null,
                    progress = 1f,
                    transferState = TransferState.COMPLETE,
                ),
                isMine = true,
            )
            val payload = PendingGifPayload(normalizedUrl)
            dao.upsertPending(
                PendingOperationEntity(
                    accountId = account.accountId,
                    conversationId = conversationId,
                    clientId = clientId,
                    type = "SEND_GIF",
                    payloadCiphertext = cipher.encrypt(
                        account.accountId,
                        conversationId,
                        "$clientId:pending",
                        pendingJson.encodeToString(PendingGifPayload.serializer(), payload),
                    ),
                    attempts = 0,
                    createdAtEpochMillis = optimistic.createdAtEpochMillis,
                ),
            )
            try {
                mergeAndPersist(optimistic, MergeSource.OPTIMISTIC)
            } catch (error: Throwable) {
                runCatching { dao.deletePending(account.accountId, clientId) }
                throw error
            }
            createdAccountId = account.accountId
            createdClientId = clientId
            optimisticPersisted = true
            sendPendingGif(optimistic, payload)
        }
    }

    override suspend fun retryMessage(conversationId: String, clientId: String): ChatResult<Message> = runDurableOperation(scope) {
        var retryAccountId: String? = null
        var isTransferRetry = false
        var optimisticPersisted = false
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                val accId = retryAccountId
                if (optimisticPersisted && accId != null) {
                    markPendingFailedSafely(accId, conversationId, clientId, includeTransfer = isTransferRetry)
                }
                ChatResult.Failure(
                    message = error.toSafeUserError("تلاش مجدد انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            sessionProvider.synchronize()
            val account = sessionProvider.account.value ?: return@executeDurableMutationWithFallback loggedOut()
            retryAccountId = account.accountId
            val transfer = dao.transfer(account.accountId, clientId)
            if (transfer != null) {
                isTransferRetry = true
                val caption = cipher.decrypt(
                    account.accountId,
                    conversationId,
                    "$clientId:transfer-caption",
                    transfer.captionCiphertext,
                )
                val existing = dao.messageByIdentity(account.accountId, conversationId, clientId, null)
                    ?.toDomain(cipher)
                    ?: return@executeDurableMutationWithFallback ChatResult.Failure("فایل محلی یافت نشد", retryable = false)
                dao.upsertTransfer(transfer.copy(attempts = transfer.attempts + 1, state = TransferState.QUEUED.name))
                val retrying = existing.copy(
                    status = MessageStatus.PENDING,
                    attachment = existing.attachment?.copy(progress = 0f, transferState = TransferState.QUEUED),
                )
                mergeAndPersist(retrying, MergeSource.OPTIMISTIC)
                optimisticPersisted = true
                val prepared = try {
                    val isSecretTransfer = dao.conversation(account.accountId, conversationId)
                        ?.type?.equals(ConversationType.SECRET.name, ignoreCase = true) == true &&
                        isEncryptedTransferUri(transfer.localUri)
                    mediaUploader.prepare(
                        accountId = account.accountId,
                        conversationId = conversationId,
                        existingObjectKey = transfer.objectKey,
                        validateContent = !isSecretTransfer,
                        draft = ChatAttachmentDraft(
                            uri = transfer.localUri,
                            fileName = transfer.fileName,
                            mimeType = transfer.mimeType,
                            sizeBytes = transfer.sizeBytes,
                            kind = runCatching { AttachmentKind.valueOf(transfer.kind) }
                                .getOrDefault(AttachmentKind.UNKNOWN),
                            durationSeconds = transfer.durationSeconds,
                            caption = caption,
                            mediaGroupId = transfer.mediaGroupId,
                            waveform = existing.attachment?.audioAlbum,
                            audioTitle = existing.attachment?.audioTitle,
                            audioArtist = existing.attachment?.audioArtist,
                        ),
                    )
                } catch (error: Throwable) {
                    val failed = retrying.copy(
                        status = MessageStatus.FAILED,
                        attachment = retrying.attachment?.copy(transferState = TransferState.FAILED),
                    )
                    mergeAndPersist(failed, MergeSource.OPTIMISTIC)
                    dao.updateTransfer(account.accountId, clientId, transfer.progress, TransferState.FAILED.name)
                    return@executeDurableMutationWithFallback ChatResult.Failure(
                        error.message?.takeIf(String::isNotBlank) ?: "فایل محلی قابل ارسال نیست",
                        retryable = false,
                    )
                }
                if (transfer.objectKey != prepared.objectKey) {
                    dao.upsertTransfer(transfer.copy(objectKey = prepared.objectKey, state = TransferState.QUEUED.name))
                }
                return@executeDurableMutationWithFallback uploadAndSendAttachment(retrying, prepared)
            }
            val pending = dao.pending(account.accountId, clientId)
                ?: return@executeDurableMutationWithFallback ChatResult.Failure("پیام قابل تلاش مجدد نیست", retryable = false)
            val decrypted = cipher.decrypt(account.accountId, conversationId, "$clientId:pending", pending.payloadCiphertext)
            val existing = dao.messageByIdentity(account.accountId, conversationId, clientId, null)
                ?.toDomain(cipher)
                ?: return@executeDurableMutationWithFallback ChatResult.Failure("پیام محلی یافت نشد", retryable = false)
            dao.upsertPending(pending.copy(attempts = pending.attempts + 1))
            val retrying = existing.copy(status = MessageStatus.PENDING)
            mergeAndPersist(retrying, MergeSource.OPTIMISTIC)
            optimisticPersisted = true
            when (pending.type) {
                "SEND_TEXT" -> sendPending(retrying, decodePendingTextPayload(decrypted))
                "SEND_GIF" -> sendPendingGif(retrying, pendingJson.decodeFromString(PendingGifPayload.serializer(), decrypted))
                else -> ChatResult.Failure("نوع پیام قابل تلاش مجدد نیست", retryable = false)
            }
        }
    }

    override suspend fun cancelTransfer(conversationId: String, clientId: String): ChatResult<Unit> {
        val account = sessionProvider.account.value ?: return loggedOut()
        val transfer = dao.transfer(account.accountId, clientId)
            ?: return ChatResult.Failure("انتقال فعالی یافت نشد", retryable = false)
        cancelledTransfers += clientId
        mediaUploader.cancel(clientId)
        dao.updateTransfer(account.accountId, clientId, transfer.progress, TransferState.CANCELLED.name)
        dao.updateMessageTransfer(account.accountId, clientId, transfer.progress, TransferState.CANCELLED.name)
        return ChatResult.Success(Unit)
    }

    private suspend fun sendPending(local: Message, payload: PendingTextPayload): ChatResult<Message> {
        val generation = sessionGeneration.snapshot()
        // Fail-closed: never send without knowing authoritatively whether the target is SECRET/E2EE.
        val conversation = resolveAuthoritativeConversation(local.accountId, local.conversationId)
            ?: run {
                if (sessionGeneration.isCurrent(generation)) {
                    mergeAndPersist(local.copy(status = MessageStatus.PENDING), MergeSource.OPTIMISTIC)
                }
                return ChatResult.Failure(
                    "اطلاعات امنیتی گفتگو هنوز همگام‌سازی نشده است؛ پیام پس از اتصال ارسال می‌شود",
                    retryable = true,
                )
            }
        val isSecretTarget = conversation.type.equals(ConversationType.SECRET.name, ignoreCase = true)
        val isGroupE2EETarget = conversation.type.equals(ConversationType.GROUP.name, ignoreCase = true) &&
            e2eeService.isGroupE2EEActive(local.conversationId)
        val myGroupSenderKey = if (isGroupE2EETarget) {
            e2eeService.getGroupSenderKey(local.conversationId, local.accountId)
                ?: run {
                    if (sessionGeneration.isCurrent(generation)) {
                        mergeAndPersist(local.copy(status = MessageStatus.FAILED), MergeSource.OPTIMISTIC)
                    }
                    return ChatResult.Failure(
                        "کلید رمزنگاری گروهی برای ارسال امن در این دستگاه آماده نیست",
                        retryable = false,
                    )
                }
        } else {
            null
        }
        var peerPub = resolvePeerPublicKey(local.accountId, local.conversationId)
        if (isSecretTarget && peerPub == null) {
            // Opening a secret chat owns the handshake. A first user message must
            // remain retryable/pending while the peer key is exchanged; consuming
            // it here used to turn a valid optimistic send into a permanent failure.
            ensureSecretChatHandshake(local.conversationId)
            peerPub = resolvePeerPublicKey(local.accountId, local.conversationId)
            if (peerPub == null) {
                if (sessionGeneration.isCurrent(generation)) {
                    mergeAndPersist(local.copy(status = MessageStatus.PENDING), MergeSource.OPTIMISTIC)
                }
                return ChatResult.Failure(
                    "کلید رمزنگاری در حال تبادل است؛ پیام پس از آماده‌شدن خودکار دوباره ارسال می‌شود",
                    retryable = true,
                )
            }
        }

        val secretKeyPair = if (isSecretTarget) e2eeService.getOrGenerateKeyPair(local.accountId) else null
        val secretSharedKey = if (isSecretTarget && secretKeyPair != null) {
            runCatching { e2eeService.computeSharedSecret(secretKeyPair.privateKey, requireNotNull(peerPub)) }.getOrNull()
                ?: run {
                    if (sessionGeneration.isCurrent(generation)) {
                        mergeAndPersist(local.copy(status = MessageStatus.FAILED), MergeSource.OPTIMISTIC)
                    }
                    return ChatResult.Failure("کلید رمزنگاری گفتگو معتبر نیست", retryable = true)
                }
        } else {
            null
        }

        return remoteCall(
            onFailure = {
                if (sessionGeneration.isCurrent(generation)) {
                    mergeAndPersist(local.copy(status = MessageStatus.FAILED), MergeSource.OPTIMISTIC)
                }
            },
        ) {
            var contentToSend = payload.text
            var replyContentToSend = payload.reply?.content

            if (secretSharedKey != null && secretKeyPair != null && peerPub != null) {
                contentToSend = e2eeService.encryptMessageV5(
                    plainText = payload.text,
                    userId = local.accountId,
                    myPrivateKey = secretKeyPair.privateKey,
                    peerPublicKey = peerPub,
                    conversationId = local.conversationId,
                    senderId = local.accountId,
                    messageId = local.clientId,
                    field = "content",
                )
                if (replyContentToSend != null) {
                    replyContentToSend = e2eeService.encryptMessageV5(
                        plainText = replyContentToSend,
                        userId = local.accountId,
                        myPrivateKey = secretKeyPair.privateKey,
                        peerPublicKey = peerPub,
                        conversationId = local.conversationId,
                        senderId = local.accountId,
                        messageId = local.clientId,
                        field = "reply",
                    )
                }
            } else if (myGroupSenderKey != null) {
                contentToSend = e2eeService.encryptGroupMessage(payload.text, myGroupSenderKey)
                if (replyContentToSend != null) {
                    replyContentToSend = e2eeService.encryptGroupMessage(replyContentToSend, myGroupSenderKey)
                }
            }

            val secretTtlSeconds = if (isSecretTarget) {
                e2eeService.getSecretAutoDeleteSeconds(local.conversationId).takeIf { it > 0 }
            } else {
                null
            }

            val dto = api.sendMessage(
                local.conversationId,
                SendMessageRequest(
                    id = local.clientId,
                    content = contentToSend,
                    messageType = payload.messageType,
                    replyToMessageId = payload.reply?.messageId,
                    replyToContent = replyContentToSend,
                    replyToSenderName = if (isSecretTarget) null else payload.reply?.senderName,
                    replyToKind = payload.reply?.kind,
                    ttlSeconds = secretTtlSeconds,
                ),
            )
            check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
            val server = decryptAndMapMessageDto(dto, local.accountId).copy(isMine = true)
            val merged = MessageMergeReducer.merge(local, server, MergeSource.REST)
            mergeAndPersist(merged, MergeSource.REST)
            dao.deletePending(local.accountId, local.clientId)
            merged
        }
    }

    private suspend fun sendPendingGif(local: Message, payload: PendingGifPayload): ChatResult<Message> {
        val generation = sessionGeneration.snapshot()
        return remoteCall(
            onFailure = {
                if (sessionGeneration.isCurrent(generation)) {
                    mergeAndPersist(local.copy(status = MessageStatus.FAILED), MergeSource.OPTIMISTIC)
                }
            },
        ) {
            val authoritativeConv = resolveAuthoritativeConversation(local.accountId, local.conversationId)
                ?: throw java.io.IOException("اطلاعات امنیتی گفتگو در دسترس نیست")
            val isSecretGifConv = authoritativeConv.type.equals(ConversationType.SECRET.name, ignoreCase = true)
            val content = if (isSecretGifConv) {
                throw IllegalStateException("ارسال گیف در گفتگوی محرمانه مجاز نیست")
            } else {
                ""
            }
            val dto = api.sendMessage(
                local.conversationId,
                SendMessageRequest(
                    id = local.clientId,
                    content = content,
                    messageType = AttachmentKind.GIF.wireName,
                    mediaUrl = payload.url,
                    attachmentMimeType = "image/gif",
                ),
            )
            check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
            val server = decryptAndMapMessageDto(dto, local.accountId).copy(isMine = true)
            val merged = MessageMergeReducer.merge(local, server, MergeSource.REST)
            mergeAndPersist(merged, MergeSource.REST)
            dao.deletePending(local.accountId, local.clientId)
            merged
        }
    }

    private suspend fun uploadAndSendAttachment(
        local: Message,
        prepared: ir.coffevista.vista_native.features.chat.data.remote.PreparedChatUpload,
    ): ChatResult<Message> {
        val generation = sessionGeneration.snapshot()
        var uploadedObjectKey: String? = null
        var shouldDeleteUploadedOnFailure = false
        return remoteCall(
        onFailure = {
            if (shouldDeleteUploadedOnFailure || cancelledTransfers.contains(local.clientId)) {
                uploadedObjectKey?.let { key ->
                    runCatching { mediaUploader.deleteUploadedObject(key) }
                }
            }
            if (!sessionGeneration.isCurrent(generation)) return@remoteCall
            val latestProgress = dao.transfer(local.accountId, local.clientId)?.progress
                ?: local.attachment?.progress
                ?: 0f
            if (cancelledTransfers.remove(local.clientId)) {
                val cancelled = local.copy(
                    status = MessageStatus.FAILED,
                    attachment = local.attachment?.copy(
                        progress = latestProgress,
                        transferState = TransferState.CANCELLED,
                    ),
                )
                mergeAndPersist(cancelled, MergeSource.OPTIMISTIC)
                dao.updateTransfer(
                    local.accountId,
                    local.clientId,
                    latestProgress,
                    TransferState.CANCELLED.name,
                )
            } else {
                val failed = local.copy(
                    status = MessageStatus.FAILED,
                    attachment = local.attachment?.copy(
                        progress = latestProgress,
                        transferState = TransferState.FAILED,
                    ),
                )
                mergeAndPersist(failed, MergeSource.OPTIMISTIC)
                dao.updateTransfer(
                    local.accountId,
                    local.clientId,
                    latestProgress,
                    TransferState.FAILED.name,
                )
            }
        },
    ) {
        val draft = prepared.draft
        cancelledTransfers.remove(local.clientId)
        dao.updateTransfer(local.accountId, local.clientId, 0f, TransferState.UPLOADING.name)
        dao.updateMessageTransfer(local.accountId, local.clientId, 0f, TransferState.UPLOADING.name)
        var lastDbProgress = 0f
        var lastDbTime = 0L
        val uploaded = mediaUploader.upload(
            accountId = local.accountId,
            clientId = local.clientId,
            prepared = prepared,
            onProgress = { progress ->
                check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
                check(local.clientId !in cancelledTransfers) { "انتقال لغو شد" }
                val currentTime = System.currentTimeMillis()
                if (progress - lastDbProgress >= 0.04f || progress >= 1f || currentTime - lastDbTime >= 350L) {
                    lastDbProgress = progress
                    lastDbTime = currentTime
                    scope.launch {
                        if (sessionGeneration.isCurrent(generation)) {
                            dao.advanceTransferProgress(local.accountId, local.clientId, progress)
                        }
                    }
                }
            },
        )
        uploadedObjectKey = uploaded.objectKey
        check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
        if (local.clientId in cancelledTransfers) {
            runCatching { mediaUploader.deleteUploadedObject(uploaded.objectKey) }
            throw java.io.IOException("انتقال لغو شد")
        }
        val authoritativeConv = resolveAuthoritativeConversation(local.accountId, local.conversationId)
            ?: throw java.io.IOException("اطلاعات امنیتی گفتگو در دسترس نیست")
        val isSecretUploadConv = authoritativeConv.type.equals(ConversationType.SECRET.name, ignoreCase = true)
        val contentToSend = if (isSecretUploadConv) {
            val peerPub = resolvePeerPublicKey(local.accountId, local.conversationId)
                ?: run {
                    ensureSecretChatHandshake(local.conversationId)
                    resolvePeerPublicKey(local.accountId, local.conversationId)
                }
                ?: throw IllegalStateException("کلید مخاطب برای رسانه محرمانه آماده نیست")
            val keyPair = e2eeService.getOrGenerateKeyPair(local.accountId)
            val safeCaption = if (draft.caption.startsWith("wf:")) "" else draft.caption
            e2eeService.encryptMessageV5(
                plainText = safeCaption,
                userId = local.accountId,
                myPrivateKey = keyPair.privateKey,
                peerPublicKey = peerPub,
                conversationId = local.conversationId,
                senderId = local.accountId,
                messageId = local.clientId,
                field = "content",
            )
        } else {
            if (draft.caption.startsWith("wf:")) "" else draft.caption
        }
        val secretTtlSeconds = if (isSecretUploadConv) {
            e2eeService.getSecretAutoDeleteSeconds(local.conversationId).takeIf { it > 0 }
        } else {
            null
        }
        val waveformToSend = draft.waveform
            ?: if (draft.kind == AttachmentKind.VOICE && draft.caption.startsWith("wf:")) draft.caption else null
        val dto = try {
            api.sendMessage(
                local.conversationId,
                SendMessageRequest(
                    id = local.clientId,
                    content = contentToSend,
                    messageType = draft.kind.wireName,
                    mediaUrl = uploaded.objectUrl,
                    attachmentFileName = if (isSecretUploadConv) "secret.bin" else draft.fileName,
                    attachmentMimeType = draft.mimeType,
                    attachmentSizeBytes = draft.sizeBytes,
                    duration = draft.durationSeconds,
                    audioTitle = if (isSecretUploadConv) null else draft.audioTitle,
                    audioArtist = if (isSecretUploadConv) null else draft.audioArtist,
                    audioAlbum = waveformToSend,
                    mediaGroupId = draft.mediaGroupId,
                    ttlSeconds = secretTtlSeconds,
                ),
            )
        } catch (err: HttpException) {
            if (err.code() in 400..499 && err.code() != 408 && err.code() != 429) {
                shouldDeleteUploadedOnFailure = true
            }
            throw err
        }
        check(sessionGeneration.isCurrent(generation)) { "نشست کاربر تغییر کرده است" }
        val server = decryptAndMapMessageDto(dto, local.accountId).copy(isMine = true)
        val isSecretConversation = dao.conversation(local.accountId, local.conversationId)?.type == ConversationType.SECRET.name
        val preservedLocalUri = local.attachment?.localUri
            ?.takeUnless { it.isBlank() || isEncryptedTransferUri(it) }
            ?: if (!isSecretConversation) draft.uri else null
        val merged = MessageMergeReducer.merge(local, server, MergeSource.REST).copy(
            attachment = server.attachment?.copy(
                localUri = preservedLocalUri,
                audioTitle = server.attachment.audioTitle ?: draft.audioTitle,
                audioArtist = server.attachment.audioArtist ?: draft.audioArtist,
                audioAlbum = server.attachment.audioAlbum ?: waveformToSend,
                progress = 1f,
                transferState = TransferState.COMPLETE,
            ),
        )
        if (isSecretConversation) {
            cacheUploadedSecretMediaForPlayback(
                accountId = local.accountId,
                conversationId = local.conversationId,
                messageId = server.serverId ?: local.clientId,
                remoteUrl = uploaded.objectUrl,
                fileName = draft.fileName,
                mimeType = draft.mimeType,
                encryptedUploadUri = draft.uri,
            )
        }
        mergeAndPersist(merged, MergeSource.REST)
        cancelledTransfers.remove(local.clientId)
        dao.deleteTransfer(local.accountId, local.clientId)
        cleanupSecretPendingUpload(draft.uri)
        merged
    }
    }

    override suspend fun markRead(conversationId: String): ChatResult<Unit> = runDurableOperation(scope) {
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                ChatResult.Failure(
                    message = error.toSafeUserError("به‌روزرسانی وضعیت خواندن انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            sessionProvider.synchronize()
            val account = sessionProvider.account.value ?: return@executeDurableMutationWithFallback loggedOut()
            val targetId = dao.conversation(account.accountId, conversationId)?.id ?: conversationId
            NotificationRuntimeCoordinator.notifyConversationRead(targetId)
            var result: ChatResult<Unit> = ChatResult.Success(Unit)
            executeMarkReadOptimistically(
                markLocalRead = { dao.markConversationRead(account.accountId, targetId) },
                markRemoteRead = {
                    result = remoteCall { api.markRead(conversationId) }
                },
            )
            result
        }
    }

    override suspend fun sendTyping(conversationId: String): ChatResult<Unit> {
        val sentOverWs = realtime.sendTyping(conversationId)
        if (sentOverWs) return ChatResult.Success(Unit)
        return remoteCall {
            api.typing(conversationId)
        }
    }

    override suspend fun updatePresence(status: String): ChatResult<Unit> = remoteCall {
        api.updatePresence(ir.coffevista.vista_native.features.chat.data.remote.PresenceUpdateRequest(status))
    }

    override suspend fun setConversationActive(
        conversationId: String,
        active: Boolean,
    ): ChatResult<Unit> {
        activeConversationId = if (active) conversationId else null
        NotificationRuntimeCoordinator.setActiveConversation(conversationId, active)
        return remoteCall {
            api.setActive(conversationId, ActiveConversationRequest(active))
        }
    }

    override suspend fun heartbeatConversation(conversationId: String): ChatResult<Unit> {
        return remoteCall {
            api.heartbeat(conversationId)
        }
    }

    override suspend fun toggleConversationFlag(
        conversationId: String,
        flag: String,
    ): ChatResult<Conversation> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val allowed = setOf("archive", "mute", "pin")
        if (flag !in allowed) return ChatResult.Failure("عملیات گفتگو معتبر نیست", retryable = false)
        return remoteCall {
            val rawEntity = api.toggleConversationFlag(conversationId, flag).toEntity(account.accountId, cipher, now())
            val existing = dao.conversation(account.accountId, rawEntity.id)
            val entity = if (existing != null) {
                rawEntity.copy(
                    title = if (rawEntity.title == "کاربر" && existing.title.isNotBlank() && existing.title != "کاربر") existing.title else rawEntity.title,
                    avatarUrl = rawEntity.avatarUrl ?: existing.avatarUrl,
                    peerId = rawEntity.peerId ?: existing.peerId,
                )
            } else rawEntity
            val enriched = enrichMissingProfiles(listOf(entity)).firstOrNull() ?: entity
            dao.upsertConversations(listOf(enriched))
            enriched.toDomain(cipher)
        }
    }

    override suspend fun deleteConversation(conversationId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedId = conversationId.trim()
        if (normalizedId.isEmpty()) return ChatResult.Failure("گفتگو معتبر نیست", retryable = false)
        // Confirm remote deletion (or 404 already deleted) BEFORE wiping local pending/transfer queues.
        val result = try {
            api.deleteConversation(normalizedId)
            ChatResult.Success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (httpEx: HttpException) {
            if (httpEx.code() == 404) {
                ChatResult.Success(Unit)
            } else {
                ChatResult.Failure(
                    httpEx.toSafeUserError("حذف گفتگو ناموفق بود"),
                    retryable = httpEx.code() >= 500,
                )
            }
        } catch (error: Throwable) {
            ChatResult.Failure(
                error.toSafeUserError("حذف گفتگو ناموفق بود"),
                retryable = true,
            )
        }
        if (result is ChatResult.Success) {
            dao.deleteConversationWithMessages(account.accountId, normalizedId)
        }
        return result
    }

    override suspend fun acceptMessageRequest(conversationId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedId = conversationId.trim()
        if (normalizedId.isEmpty()) return ChatResult.Failure("گفتگو معتبر نیست", retryable = false)
        return remoteCall {
            api.acceptMessageRequest(normalizedId)
            dao.resolveMessageRequest(account.accountId, normalizedId, "accepted")
        }
    }

    override suspend fun rejectMessageRequest(conversationId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedId = conversationId.trim()
        if (normalizedId.isEmpty()) return ChatResult.Failure("گفتگو معتبر نیست", retryable = false)
        return remoteCall {
            api.rejectMessageRequest(normalizedId)
            dao.deleteConversationWithMessages(account.accountId, normalizedId)
        }
    }

    override suspend fun rejectAndBlockMessageRequest(conversationId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedId = conversationId.trim()
        if (normalizedId.isEmpty()) return ChatResult.Failure("گفتگو معتبر نیست", retryable = false)
        return remoteCall {
            api.rejectAndBlockMessageRequest(normalizedId)
            dao.deleteConversationWithMessages(account.accountId, normalizedId)
        }
    }

    override suspend fun cancelMessageRequest(conversationId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val normalizedId = conversationId.trim()
        if (normalizedId.isEmpty()) return ChatResult.Failure("گفتگو معتبر نیست", retryable = false)
        return remoteCall {
            api.cancelMessageRequest(normalizedId)
            dao.upsertConversations(
                listOfNotNull(
                    dao.conversation(account.accountId, normalizedId)?.copy(
                        requestStatus = "cancelled",
                        isMessageRequest = false,
                        canSendMessage = false,
                        lockReason = "request_cancelled",
                        lastSyncedAtEpochMillis = now(),
                    ),
                ),
            )
        }
    }

    override suspend fun editMessage(message: Message, content: String): ChatResult<Unit> = runDurableOperation(scope) {
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                ChatResult.Failure(
                    message = error.toSafeUserError("ویرایش پیام انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            if (message.content is MessageContent.EncryptedUnavailable) {
                return@executeDurableMutationWithFallback ChatResult.Failure("ویرایش پیام محافظت‌شده در دسترس نیست", retryable = false)
            }
            val normalized = content.trim()
            if (normalized.isEmpty() || normalized.length > MAX_TEXT_LENGTH) {
                return@executeDurableMutationWithFallback ChatResult.Failure("متن ویرایش معتبر نیست", retryable = false)
            }
            val messageId = message.serverId ?: return@executeDurableMutationWithFallback ChatResult.Failure("پیام هنوز ارسال نشده است", retryable = false)
            sessionProvider.synchronize()
            val account = sessionProvider.account.value ?: return@executeDurableMutationWithFallback loggedOut()
            val conversation = resolveAuthoritativeConversation(account.accountId, message.conversationId)
                ?: return@executeDurableMutationWithFallback ChatResult.Failure("اطلاعات گفتگو برای ویرایش امن در دسترس نیست", retryable = true)
            val isSecret = conversation.type.equals(ConversationType.SECRET.name, ignoreCase = true)
            val isGroupE2EE = conversation.type.equals(ConversationType.GROUP.name, ignoreCase = true) &&
                e2eeService.isGroupE2EEActive(message.conversationId)

            val contentToSend = if (isSecret) {
                val peerPub = resolvePeerPublicKey(account.accountId, message.conversationId)
                    ?: return@executeDurableMutationWithFallback ChatResult.Failure("کلید عمومی مخاطب یافت نشد", retryable = false)
                val localKey = e2eeService.getOrGenerateKeyPair(account.accountId)
                runCatching { e2eeService.computeSharedSecret(localKey.privateKey, peerPub) }.getOrNull()
                    ?: return@executeDurableMutationWithFallback ChatResult.Failure("خطا در ایجاد کلید مشترک", retryable = false)
                e2eeService.encryptMessageV5(
                    plainText = normalized,
                    userId = account.accountId,
                    myPrivateKey = localKey.privateKey,
                    peerPublicKey = peerPub,
                    conversationId = message.conversationId,
                    senderId = account.accountId,
                    messageId = messageId,
                    field = "content",
                )
            } else if (isGroupE2EE) {
                val myGroupKey = e2eeService.getGroupSenderKey(message.conversationId, account.accountId)
                    ?: return@executeDurableMutationWithFallback ChatResult.Failure("کلید رمزنگاری گروهی برای ویرایش امن آماده نیست", retryable = false)
                e2eeService.encryptGroupMessage(normalized, myGroupKey)
            } else {
                normalized
            }

            remoteCall {
                api.editMessage(messageId, EditMessageRequest(contentToSend))
                mergeAndPersist(
                    message.copy(content = MessageContent.Text(normalized), editedAtEpochMillis = now()),
                    MergeSource.REST,
                )
                refreshConversationPreview(account.accountId, message.conversationId)
            }
        }
    }

    override suspend fun respondToSessionAlert(
        message: Message,
        sessionId: String,
        action: String,
    ): ChatResult<String> {
        val cleanSessionId = sessionId.trim()
        val normalizedAction = action.trim().lowercase()
        if (cleanSessionId.isEmpty() || (normalizedAction != "approve" && normalizedAction != "reject")) {
            return ChatResult.Failure("درخواست نامعتبر است", retryable = false)
        }
        return remoteCall {
            val currentSessionId = ir.coffevista.vista_native.core.common.SessionCredentialsProvider.current?.currentSessionId()
            val response = api.respondToSessionAlert(
                ir.coffevista.vista_native.features.chat.data.remote.SessionAlertActionRequest(
                    sessionId = cleanSessionId,
                    action = normalizedAction,
                    messageId = message.serverId,
                    currentSessionId = currentSessionId,
                ),
            )
            if (response.updatedContent.isNotBlank()) {
                val updatedContent = if (message.content is MessageContent.Structured) {
                    MessageContent.Structured(
                        kind = (message.content as MessageContent.Structured).kind,
                        payload = response.updatedContent,
                    )
                } else {
                    MessageContent.Text(response.updatedContent)
                }
                mergeAndPersist(
                    message.copy(
                        content = updatedContent,
                        editedAtEpochMillis = now(),
                    ),
                    MergeSource.REST,
                )
            }
            response.approvalStatus
        }
    }

    override suspend fun deleteMessage(message: Message, forEveryone: Boolean): ChatResult<Unit> = runDurableOperation(scope) {
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                ChatResult.Failure(
                    message = error.toSafeUserError("حذف پیام انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            val messageId = message.serverId ?: message.clientId
            // Cancel active upload immediately and purge all local rows in a single Room transaction.
            cancelledTransfers += message.clientId
            mediaUploader.cancel(message.clientId)
            dao.deleteMessageLocally(
                tombstone = TombstoneEntity(message.accountId, message.conversationId, messageId, now()),
                accountId = message.accountId,
                conversationId = message.conversationId,
                messageIdentity = messageId,
                clientId = message.clientId,
                serverId = message.serverId,
            )
            refreshConversationPreview(message.accountId, message.conversationId)

            remoteCall {
                if (message.serverId != null) api.deleteMessage(messageId, forEveryone)
            }
        }
    }

    override suspend fun forwardMessage(
        messageId: String,
        targetConversationId: String,
    ): ChatResult<Message> = runDurableOperation(scope) {
        executeDurableMutationWithFallback(
            onUnexpectedFailure = { error ->
                ChatResult.Failure(
                    message = error.toSafeUserError("بازارسال پیام انجام نشد"),
                    retryable = true,
                )
            },
        ) {
            sessionProvider.synchronize()
            val account = sessionProvider.account.value ?: return@executeDurableMutationWithFallback loggedOut()
            remoteCall {
                val dto = api.forwardMessage(messageId, ForwardMessageRequest(targetConversationId))
                val message = decryptAndMapMessageDto(dto, account.accountId).copy(isMine = true)
                mergeAndPersist(message, MergeSource.REST)
                message
            }
        }
    }

    override suspend fun toggleReaction(message: Message, emoji: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val messageId = message.serverId ?: return ChatResult.Failure("پیام هنوز ارسال نشده است", retryable = false)
        val normalized = emoji.trim()
        if (normalized.isEmpty()) return ChatResult.Failure("واکنش معتبر نیست", retryable = false)
        val mutex = stripedMutexFor(reactionMutexStripes, messageId)
        return mutex.withLock {
            val freshEntity = dao.messageByIdentity(
                accountId = account.accountId,
                conversationId = message.conversationId,
                clientId = message.clientId,
                serverId = messageId,
            ) ?: dao.messageByAnyIdentity(account.accountId, messageId)
            val baselineReactions = freshEntity?.toDomain(cipher)?.reactions ?: message.reactions
            val optimisticReactions = toggleLocalReactionMap(baselineReactions, account.accountId, normalized)
            if (freshEntity != null) {
                dao.updateMessageReactions(
                    accountId = account.accountId,
                    conversationId = freshEntity.conversationId,
                    clientId = freshEntity.clientId,
                    reactionsJson = optimisticReactions.toReactionsStorageString(),
                    mutationAtEpochMillis = now(),
                )
            }
            remoteCall(
                onFailure = {
                    val currentEntity = dao.messageByIdentity(
                        accountId = account.accountId,
                        conversationId = freshEntity?.conversationId ?: message.conversationId,
                        clientId = freshEntity?.clientId ?: message.clientId,
                        serverId = messageId,
                    ) ?: dao.messageByAnyIdentity(account.accountId, messageId)
                    if (currentEntity != null) {
                        val currentReactions = currentEntity.toDomain(cipher).reactions
                        if (currentReactions == optimisticReactions) {
                            dao.updateMessageReactions(
                                accountId = account.accountId,
                                conversationId = currentEntity.conversationId,
                                clientId = currentEntity.clientId,
                                reactionsJson = baselineReactions.toReactionsStorageString(),
                                mutationAtEpochMillis = now(),
                            )
                        }
                    }
                },
            ) {
                val response = api.toggleReaction(messageId, ReactionRequest(normalized))
                if (!response.isSuccessful) throw HttpException(response)
                val rawBody = response.body()?.use { it.string() }
                val serverReactions = parseSingleMessageReactionsJson(rawBody, pendingJson)
                    ?: fetchSingleMessageReactionsBestEffort(messageId)
                if (serverReactions != null) {
                    val latestEntity = dao.messageByIdentity(
                        accountId = account.accountId,
                        conversationId = freshEntity?.conversationId ?: message.conversationId,
                        clientId = freshEntity?.clientId ?: message.clientId,
                        serverId = messageId,
                    ) ?: dao.messageByAnyIdentity(account.accountId, messageId)
                    if (latestEntity != null) {
                        dao.updateMessageReactions(
                            accountId = account.accountId,
                            conversationId = latestEntity.conversationId,
                            clientId = latestEntity.clientId,
                            reactionsJson = serverReactions.toReactionsStorageString(),
                            mutationAtEpochMillis = now(),
                        )
                    }
                }
            }
        }
    }

    override suspend fun setForeground(foreground: Boolean) { realtime.setForeground(foreground) }

    override suspend fun reconcileNotification(payload: Map<String, String>): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val conversationId = (
            payload["conversation_id"]
                ?: payload["conversationId"]
                ?: payload["chat_id"]
                ?: payload["conv_id"]
            )?.trim().orEmpty()
        val messageId = (payload["message_id"] ?: payload["messageId"])?.trim().orEmpty()
        if (conversationId.isEmpty()) {
            return ChatResult.Failure("اعلان گفتگو نامعتبر است", retryable = false)
        }
        // FCM content is a display template, not canonical message data. The
        // backend intentionally redacts secret chat content and can also mask
        // regular previews. Never store that template as a message in Room.
        val generation = sessionGeneration.snapshot()
        val metadata = remoteCall {
            if (dao.conversation(account.accountId, conversationId) == null) {
                val entity = api.conversation(conversationId).toEntity(account.accountId, cipher, now())
                check(sessionGeneration.isCurrent(generation)) { "Session changed" }
                dao.upsertConversations(listOf(entity))
            }
        }
        if (metadata is ChatResult.Failure && !metadata.retryable) return metadata
        val firstRefresh = refreshMessages(conversationId)
        if (firstRefresh is ChatResult.Failure) return firstRefresh
        // If push arrived slightly ahead of DB/replica visibility, retry once after a short delay
        // when the specific pushed message_id is still absent from local Room.
        if (messageId.isNotEmpty() && dao.messageByIdentity(account.accountId, conversationId, messageId, messageId) == null) {
            delay(600L)
            if (!sessionGeneration.isCurrent(generation)) return ChatResult.Success(Unit)
            val retryRefresh = refreshMessages(conversationId)
            if (retryRefresh is ChatResult.Failure) return retryRefresh
        }
        return ChatResult.Success(Unit)
    }

    override suspend fun clearAccount(accountId: String) {
        sessionGeneration.invalidate()
        sessionProvider.clear()
        val expiryJobs = ArrayList<Job>()
        typingExpiry.keys.toList().forEach { key ->
            typingExpiry.remove(key)?.let(expiryJobs::add)
        }
        expiryJobs.forEach(Job::cancel)
        secretAutoDeleteJobs.values.forEach(Job::cancel)
        secretAutoDeleteJobs.clear()
        typing.value = emptyMap()
        cancelledTransfers.clear()
        blockStatusCache.keys.removeIf { it.startsWith("$accountId:") }
        duelPreviewCache.clear()
        preKeysSyncedAccounts.remove(accountId)
        recoveredAccounts.remove(accountId)
        realtime.stop()
        mediaUploader.cancelAccount(accountId)
        mediaDownloader.clearAccount(accountId)
        dao.clearAccount(accountId)
        e2eeService.clearAccountKeys(accountId)
        runCatching {
            wipeDecryptedMediaCache(context.cacheDir)
            wipeDecryptedMediaCache(context.filesDir)
        }
    }

    private suspend fun applyRealtimeEvent(event: RealtimeEvent) {
        val account = sessionProvider.account.value ?: return
        when (event) {
            is RealtimeEvent.NewMessage -> mergeAndPersist(
                incoming = decryptAndMapMessageDto(event.message, account.accountId),
                source = MergeSource.REALTIME,
            )
            is RealtimeEvent.MessageUpdated -> {
                mergeAndPersist(
                    incoming = decryptAndMapMessageDto(event.message, account.accountId),
                    source = MergeSource.REALTIME,
                    preserveExistingReactionsWhenEmpty = event.message.reactions == null,
                )
                refreshConversationPreview(account.accountId, event.message.conversationId)
            }
            is RealtimeEvent.MessageDeleted -> {
                val conversationId = event.conversationId ?: return
                dao.upsertTombstone(
                    TombstoneEntity(account.accountId, conversationId, event.messageId, now()),
                )
                dao.deleteMessageByIdentity(account.accountId, conversationId, event.messageId)
                refreshConversationPreview(account.accountId, conversationId)
            }
            is RealtimeEvent.ConversationUpdated -> {
                val targetId = event.conversationId ?: event.conversation.id
                if (targetId.isNotBlank()) {
                    val isSecretRemote = event.conversation.isSecret ||
                        event.conversation.type.equals("secret", ignoreCase = true)
                    val starterDevice = event.conversation.starterDeviceId?.trim().orEmpty()
                    val peerDevice = event.conversation.peerDeviceId?.trim().orEmpty()
                    val starterUserId = event.conversation.starterUserId?.trim().orEmpty()
                    val amStarter = starterUserId.isNotEmpty() && starterUserId.equals(account.accountId, ignoreCase = true)
                    val claimedByAnotherDevice = isSecretRemote && (
                        (amStarter && starterDevice.isNotEmpty() && starterDevice != account.deviceId) ||
                            (!amStarter && peerDevice.isNotEmpty() && peerDevice != account.deviceId)
                        )
                    if (claimedByAnotherDevice) {
                        dao.deleteConversationWithMessages(account.accountId, targetId)
                        return
                    }
                    val existing = dao.conversation(account.accountId, targetId)
                    val incomingEntity = event.conversation.toEntity(account.accountId, cipher, now())
                    val merged = if (existing != null) {
                        val mergedVerified = if (existing.type == ConversationType.GROUP.name) {
                            false
                        } else {
                            val incomingHasVerification = event.conversation.peerIsVerified != null ||
                                event.conversation.otherUserIsVerified != null ||
                                event.conversation.isVerified != null
                            if (incomingHasVerification) incomingEntity.isVerified else existing.isVerified
                        }
                        val pendingConvIds = activeLocalPendingConversationIds(account.accountId)
                        mergeRemoteConversationSummary(
                            existing = existing,
                            incoming = incomingEntity,
                            remoteDto = event.conversation,
                            hasLocalPendingOperation = existing.id in pendingConvIds || targetId in pendingConvIds,
                        ).copy(
                            unreadCount = if (event.conversation.unreadCount > 0) incomingEntity.unreadCount else existing.unreadCount,
                            isArchived = if (event.conversation.isArchived) true else existing.isArchived,
                            isPinned = if (event.conversation.isPinned) true else existing.isPinned,
                            isMuted = if (event.conversation.isMuted) true else existing.isMuted,
                            requestStatus = incomingEntity.requestStatus ?: existing.requestStatus,
                            lastSyncedAtEpochMillis = now(),
                            isMessageRequest = incomingEntity.isMessageRequest,
                            isVerified = mergedVerified,
                            verificationType = if (mergedVerified) incomingEntity.verificationType ?: existing.verificationType else null,
                            role = if (mergedVerified) incomingEntity.role ?: existing.role else null,
                            initiatorUserId = incomingEntity.initiatorUserId ?: existing.initiatorUserId,
                            sentCountWhilePending = maxOf(incomingEntity.sentCountWhilePending, if (incomingEntity.requestStatus == "accepted") 0 else existing.sentCountWhilePending),
                            maxPreAcceptMessages = incomingEntity.maxPreAcceptMessages,
                            canSendMessage = incomingEntity.canSendMessage,
                            lockReason = incomingEntity.lockReason,
                            cooldownUntilEpochMillis = incomingEntity.cooldownUntilEpochMillis ?: existing.cooldownUntilEpochMillis,
                        )
                    } else {
                        incomingEntity
                    }
                    dao.upsertConversations(listOf(merged))
                }
            }
            is RealtimeEvent.ConversationCleared -> event.conversationId?.let {
                dao.deleteNonContractConversationMessages(account.accountId, it)
            }
            is RealtimeEvent.Typing -> applyTyping(event.state.conversationId, event.state.userId)
            is RealtimeEvent.Read -> {
                if (isOtherParticipantReadReceipt(event.receipt.userId, account.accountId)) {
                    dao.markOutgoingRead(
                        account.accountId,
                        event.receipt.conversationId,
                        event.receipt.readAtEpochMillis,
                    )
                } else {
                    dao.markConversationRead(account.accountId, event.receipt.conversationId)
                }
            }
            is RealtimeEvent.ReactionUpdated -> {
                val conversationId = event.conversationId
                    ?: event.update.conversationId.takeIf(String::isNotBlank)
                    ?: ""
                val entity = if (conversationId.isNotBlank()) {
                    dao.messageByIdentity(
                        account.accountId,
                        conversationId,
                        event.update.messageId,
                        event.update.messageId,
                    )
                } else {
                    null
                } ?: dao.messageByAnyIdentity(account.accountId, event.update.messageId)
                if (entity != null) {
                    val rawReactions = event.update.reactions
                    val reactions = if (rawReactions != null) {
                        rawReactions.toReactionMap()
                    } else {
                        fetchSingleMessageReactionsBestEffort(event.update.messageId)
                            ?: return
                    }
                    dao.updateMessageReactions(
                        accountId = account.accountId,
                        conversationId = entity.conversationId,
                        clientId = entity.clientId,
                        reactionsJson = reactions.toReactionsStorageString(),
                        mutationAtEpochMillis = now(),
                    )
                }
            }
            is RealtimeEvent.Connected -> retryPendingOperations(account.accountId)
            is RealtimeEvent.SessionTerminated -> {
                val currentSessionId = ir.coffevista.vista_native.core.common.SessionCredentialsProvider.current
                    ?.currentSessionId()
                    ?.takeIf(String::isNotBlank)
                if (
                    shouldTerminateSession(
                        eventSessionId = event.sessionId,
                        eventDeviceId = event.deviceId,
                        currentSessionId = currentSessionId,
                        currentDeviceId = account.deviceId,
                        fromCloseFrame = event.fromCloseFrame,
                    )
                ) {
                    clearAccount(account.accountId)
                    ir.coffevista.vista_native.core.network.SystemGateMonitor.reportSessionTerminated(true)
                }
            }
            is RealtimeEvent.ConnectionEvicted -> {
                // NEW-71: Duplicate connection eviction ("kicked" / WS close 4002) disconnects cleanly
                // and must NEVER wipe the account or trigger reportSessionTerminated.
                realtime.stop()
            }
            is RealtimeEvent.GroupJoinRequest -> {
                // Parsed & tracked; avoid firing discarded remote fetches until wired to an observed StateFlow.
            }
            is RealtimeEvent.GroupKeyRotate -> {
                val convId = event.conversationId
                if (!convId.isNullOrBlank()) {
                    e2eeService.rotateMyGroupSenderKey(convId, account.accountId)
                    event.departedUserId?.takeIf { it.isNotBlank() }?.let { departed ->
                        e2eeService.clearGroupSenderKey(convId, departed)
                    }
                }
            }
            is RealtimeEvent.SystemControlUpdated -> {
                event.maintenance?.let { active ->
                    ir.coffevista.vista_native.core.network.SystemGateMonitor.reportMaintenance(active)
                }
                ir.coffevista.vista_native.core.network.SystemGateMonitor.requestControlPlaneRefresh(
                    event.event ?: "system_control_updated",
                )
            }
            is RealtimeEvent.Unknown -> Unit
        }
    }

    private suspend fun retryPendingOperations(accountId: String) = pendingRetryMutex.withLock {
        runCatching {
            dao.pendingTransfers(accountId).forEach { transfer ->
                runCatching {
                    if (transfer.state == TransferState.CANCELLED.name) return@forEach
                    val entity = dao.messageByIdentity(
                        accountId,
                        transfer.conversationId,
                        transfer.clientId,
                        null,
                    ) ?: return@forEach
                    val caption = runCatching {
                        cipher.decrypt(
                            accountId,
                            transfer.conversationId,
                            "${transfer.clientId}:transfer-caption",
                            transfer.captionCiphertext,
                        )
                    }.getOrDefault("")
                    val domainMessage = runCatching { entity.toDomain(cipher) }.getOrNull() ?: return@forEach
                    val draft = ChatAttachmentDraft(
                        uri = transfer.localUri,
                        fileName = transfer.fileName,
                        mimeType = transfer.mimeType,
                        sizeBytes = transfer.sizeBytes,
                        kind = runCatching { AttachmentKind.valueOf(transfer.kind) }.getOrDefault(AttachmentKind.UNKNOWN),
                        durationSeconds = transfer.durationSeconds,
                        caption = caption,
                        mediaGroupId = transfer.mediaGroupId,
                        waveform = domainMessage.attachment?.audioAlbum,
                        audioTitle = domainMessage.attachment?.audioTitle,
                        audioArtist = domainMessage.attachment?.audioArtist,
                    )
                    val prepared = runCatching {
                        val isSecretTransfer = dao.conversation(accountId, transfer.conversationId)
                            ?.type?.equals(ConversationType.SECRET.name, ignoreCase = true) == true &&
                            isEncryptedTransferUri(transfer.localUri)
                        mediaUploader.prepare(
                            accountId = accountId,
                            conversationId = transfer.conversationId,
                            draft = draft,
                            existingObjectKey = transfer.objectKey,
                            validateContent = !isSecretTransfer,
                        )
                    }.getOrNull() ?: return@forEach
                    if (transfer.objectKey != prepared.objectKey) {
                        dao.upsertTransfer(transfer.copy(objectKey = prepared.objectKey, state = TransferState.QUEUED.name))
                    }
                    uploadAndSendAttachment(
                        domainMessage.copy(status = MessageStatus.PENDING),
                        prepared,
                    )
                }.onFailure { err ->
                    android.util.Log.w("ChatRepo", "Failed to retry pending transfer (${err::class.simpleName})")
                }
            }
            dao.pendingForAccount(accountId).forEach { pending ->
                runCatching {
                    if (pending.type !in setOf("SEND_TEXT", "SEND_GIF")) return@forEach
                    if (pending.attempts >= 5) {
                        dao.deletePending(accountId, pending.clientId)
                        return@forEach
                    }
                    val entity = dao.messageByIdentity(
                        accountId,
                        pending.conversationId,
                        pending.clientId,
                        null,
                    ) ?: run {
                        dao.deletePending(accountId, pending.clientId)
                        return@forEach
                    }
                    val message = runCatching { entity.toDomain(cipher) }.getOrNull() ?: run {
                        dao.deletePending(accountId, pending.clientId)
                        return@forEach
                    }
                    val decrypted = runCatching {
                        cipher.decrypt(
                            accountId,
                            pending.conversationId,
                            "${pending.clientId}:pending",
                            pending.payloadCiphertext,
                        )
                    }.getOrNull() ?: run {
                        dao.deletePending(accountId, pending.clientId)
                        return@forEach
                    }
                    dao.upsertPending(pending.copy(attempts = pending.attempts + 1))
                    when (pending.type) {
                        "SEND_TEXT" -> sendPending(message.copy(status = MessageStatus.PENDING), decodePendingTextPayload(decrypted))
                        "SEND_GIF" -> sendPendingGif(
                            message.copy(status = MessageStatus.PENDING),
                            pendingJson.decodeFromString(PendingGifPayload.serializer(), decrypted),
                        )
                    }
                }.onFailure { err ->
                    android.util.Log.w("ChatRepo", "Failed to retry pending operation (${err::class.simpleName})")
                }
            }
        }.onFailure { err ->
            android.util.Log.w("ChatRepo", "Failed to retry pending operations (${err::class.simpleName})")
        }
    }

    private fun applyTyping(conversationId: String, userId: String) {
        val key = "$conversationId:$userId"
        typing.update { current ->
            current + (conversationId to (current[conversationId].orEmpty() + userId))
        }
        typingExpiry.remove(key)?.cancel()
        val newJob = scope.launch(start = CoroutineStart.LAZY) {
            delay(TYPING_TTL_MILLIS)
            typing.update { current ->
                val remaining = current[conversationId].orEmpty() - userId
                if (remaining.isEmpty()) current - conversationId else current + (conversationId to remaining)
            }
            val currentJob = currentCoroutineContext()[Job]
            if (currentJob != null) {
                typingExpiry.remove(key, currentJob)
            }
        }
        typingExpiry.put(key, newJob)?.cancel()
        newJob.start()
    }

    private suspend fun fetchSingleMessageReactionsBestEffort(
        messageId: String,
    ): Map<String, Set<String>>? = try {
        val response = api.getMessageReactions(messageId)
        if (!response.isSuccessful) {
            null
        } else {
            val rawBody = response.body()?.use { it.string() }
            parseSingleMessageReactionsJson(rawBody, pendingJson)
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        null
    }

    private suspend fun fetchBatchReactionsBestEffort(
        messageIds: List<String>,
    ): Map<String, Map<String, Set<String>>>? {
        val validIds = messageIds.asSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinct()
            .toList()
        if (validIds.isEmpty()) return emptyMap()
        return try {
            val response = api.getMultipleMessageReactions(BatchReactionsRequest(validIds))
            if (!response.isSuccessful) {
                null
            } else {
                val rawBody = response.body()?.use { it.string() }
                parseBatchReactionsJson(rawBody, pendingJson)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun migrateMessagesWithReencryption(
        accountId: String,
        sourceConversationId: String,
        targetConversationId: String,
    ) {
        if (sourceConversationId == targetConversationId) return
        val sourceMessages = dao.messages(accountId, sourceConversationId)
        if (sourceMessages.isEmpty()) {
            dao.deleteConversationMessages(accountId, sourceConversationId)
            return
        }
        val migrated = sourceMessages.map { entity ->
            val decryptedContent = runCatching {
                cipher.decrypt(accountId, sourceConversationId, entity.clientId, entity.contentCiphertext)
            }.getOrNull()
            val reencryptedContent = if (decryptedContent != null) {
                cipher.encrypt(accountId, targetConversationId, entity.clientId, decryptedContent)
            } else {
                entity.contentCiphertext
            }
            val reencryptedReply = entity.replyToContentCiphertext?.let { replyBytes ->
                val decryptedReply = runCatching {
                    cipher.decrypt(accountId, sourceConversationId, "${entity.clientId}:reply", replyBytes)
                }.getOrNull()
                if (decryptedReply != null) {
                    cipher.encrypt(accountId, targetConversationId, "${entity.clientId}:reply", decryptedReply)
                } else {
                    replyBytes
                }
            }
            entity.copy(
                conversationId = targetConversationId,
                contentCiphertext = reencryptedContent,
                replyToContentCiphertext = reencryptedReply,
            )
        }
        dao.migrateMessagesBatch(accountId, sourceConversationId, migrated)
    }

    private suspend fun mergeAndPersistBatch(
        accountId: String,
        conversationId: String,
        items: List<Pair<Message, Boolean>>,
        source: MergeSource,
        knownConversation: ConversationEntity? = null,
    ) {
        if (items.isEmpty()) return
        val existingConv = knownConversation
            ?: dao.conversation(accountId, conversationId)
            ?: dao.conversationByType(accountId, conversationId, ConversationType.PRIVATE.name)
        val canonicalConvId = existingConv?.id ?: conversationId
        val tombstones = buildSet {
            addAll(dao.tombstonedMessageIds(accountId, canonicalConvId))
            if (canonicalConvId != conversationId) {
                addAll(dao.tombstonedMessageIds(accountId, conversationId))
            }
        }
        val existingEntities = dao.messages(accountId, canonicalConvId)
        val entityByClientId = HashMap<String, MessageEntity>(existingEntities.size * 2)
        val entityByServerId = HashMap<String, MessageEntity>(existingEntities.size * 2)
        existingEntities.forEach { entity ->
            entityByClientId[entity.clientId] = entity
            entity.serverId?.let { entityByServerId[it] = entity }
        }
        val mutationAt = now()
        val entitiesToPersist = ArrayList<MessageEntity>(items.size)
        val replacedClientIds = ArrayList<Pair<String, String>>()
        var latestMerged: Message? = null
        var latestMergedEntity: MessageEntity? = null
        var latestReplacedClientId: String? = null

        for ((rawIncoming, preserveExistingReactions) in items) {
            val incoming = if (rawIncoming.conversationId != canonicalConvId) {
                rawIncoming.copy(conversationId = canonicalConvId)
            } else {
                rawIncoming
            }
            val identities = listOfNotNull(incoming.serverId, incoming.clientId)
            if (identities.any { it in tombstones }) continue
            val existingEntity = entityByClientId[incoming.clientId]
                ?: incoming.serverId?.let { entityByServerId[it] }
            val existing = existingEntity?.toDomain(cipher)
            val merged = MessageMergeReducer.merge(
                existing = existing,
                incoming = incoming,
                source = source,
                preserveExistingReactionsWhenEmpty = preserveExistingReactions,
            )
            // Always re-persist if an older local copy could not be decrypted (AAD repair).
            val wasCorruptedLocally = existing?.content == MessageContent.EncryptedUnavailable &&
                merged.content != MessageContent.EncryptedUnavailable
            if (existing == merged && !wasCorruptedLocally) continue
            val persistedEntity = merged.toEntity(cipher, mutationAt)
            if (existingEntity != null && existingEntity.clientId != persistedEntity.clientId) {
                replacedClientIds.add(existingEntity.conversationId to existingEntity.clientId)
            }
            entitiesToPersist.add(persistedEntity)
            entityByClientId[persistedEntity.clientId] = persistedEntity
            persistedEntity.serverId?.let { entityByServerId[it] = persistedEntity }
            if (!merged.isSecretHandshakeFrame && merged.deletedAtEpochMillis == null) {
                val candidateTieKey = persistedEntity.serverId ?: persistedEntity.clientId
                val currentTieKey = latestMergedEntity?.let { it.serverId ?: it.clientId }.orEmpty()
                val isNewerOrHigherTie = latestMerged == null ||
                    merged.createdAtEpochMillis > latestMerged.createdAtEpochMillis ||
                    (merged.createdAtEpochMillis == latestMerged.createdAtEpochMillis && candidateTieKey > currentTieKey)
                if (isNewerOrHigherTie) {
                    latestMerged = merged
                    latestMergedEntity = persistedEntity
                    latestReplacedClientId = if (existingEntity != null && existingEntity.clientId != persistedEntity.clientId) {
                        existingEntity.clientId
                    } else {
                        null
                    }
                }
            }
        }
        if (entitiesToPersist.isEmpty() && replacedClientIds.isEmpty()) return

        val sampleMessage = latestMerged ?: items.first().first
        val isSecretChat = existingConv?.type == ConversationType.SECRET.name ||
            sampleMessage.content is MessageContent.EncryptedUnavailable ||
            sampleMessage.isSecretHandshakeFrame
        val isGroupChat = existingConv?.type == ConversationType.GROUP.name ||
            canonicalConvId.startsWith("group_") ||
            canonicalConvId.contains("-group-")
        val resolvedConvType = when {
            existingConv?.type != null -> existingConv.type
            isSecretChat -> ConversationType.SECRET.name
            isGroupChat -> ConversationType.GROUP.name
            else -> ConversationType.PRIVATE.name
        }
        val fallbackPeerId = existingConv?.peerId ?: if (!sampleMessage.isMine && sampleMessage.senderId.isNotBlank()) {
            sampleMessage.senderId
        } else {
            canonicalConvId
        }
        val fallback = existingConv ?: ConversationEntity(
            accountId = accountId,
            id = canonicalConvId,
            type = resolvedConvType,
            title = if (resolvedConvType == ConversationType.GROUP.name) "گروه" else "کاربر",
            avatarUrl = null,
            peerId = fallbackPeerId,
            lastMessageCiphertext = null,
            lastMessageAtEpochMillis = null,
            unreadCount = 0,
            isArchived = false,
            isPinned = false,
            isMuted = false,
            requestStatus = null,
            lastSyncedAtEpochMillis = mutationAt,
        )
        val previewCiphertext = latestMerged?.let { msg ->
            cipher.encrypt(
                accountId,
                canonicalConvId,
                "conversation-preview",
                msg.inboxPreviewText(),
            )
        }
        dao.mergeMessagesBatchAndConversation(
            messages = entitiesToPersist,
            replacedClientIds = replacedClientIds,
            fallbackConversation = fallback,
            latestPreviewCiphertext = previewCiphertext,
            latestMessage = latestMergedEntity,
            mutationAtEpochMillis = mutationAt,
            latestReplacedClientId = latestReplacedClientId,
        )
    }

    private suspend fun mergeAndPersist(
        incoming: Message,
        source: MergeSource,
        preserveExistingReactionsWhenEmpty: Boolean = false,
    ) {
        val rawExistingConv = dao.conversation(incoming.accountId, incoming.conversationId)
        val preCanonicalConvId = rawExistingConv?.id ?: incoming.conversationId
        val normalizedIncoming = if (incoming.conversationId != preCanonicalConvId) {
            incoming.copy(conversationId = preCanonicalConvId)
        } else {
            incoming
        }
        val identities = listOfNotNull(normalizedIncoming.serverId, normalizedIncoming.clientId).distinct()
        if (identities.any { identity ->
                dao.isTombstoned(normalizedIncoming.accountId, normalizedIncoming.conversationId, identity)
            }
        ) return
        val existingEntity = dao.messageByIdentity(
            normalizedIncoming.accountId,
            normalizedIncoming.conversationId,
            normalizedIncoming.clientId,
            normalizedIncoming.serverId,
        )
        val existing = existingEntity?.toDomain(cipher)
        val merged = MessageMergeReducer.merge(
            existing = existing,
            incoming = normalizedIncoming,
            source = source,
            preserveExistingReactionsWhenEmpty = preserveExistingReactionsWhenEmpty,
        )
        if (existing == merged) return
        val mutationAt = now()
        if (merged.isSecretHandshakeFrame) {
            // Protocol frames are durable for E2EE recovery, but they must not
            // advance inbox previews, timestamps, or unread counts.
            dao.upsertMessages(listOf(merged.toEntity(cipher, mutationAt)))
            return
        }
        val preview = merged.inboxPreviewText()
        val existingConv = rawExistingConv ?: dao.conversation(merged.accountId, merged.conversationId)
        val fallbackPeerId = if (!merged.isMine && merged.senderId.isNotBlank()) {
            merged.senderId
        } else {
            existingConv?.peerId ?: merged.conversationId
        }
        // Only scan all conversations when the target conversation row is missing locally.
        val peerConv = if (existingConv == null && !fallbackPeerId.isNullOrBlank()) {
            dao.conversations(merged.accountId).firstOrNull {
                it.peerId?.trim()?.lowercase() == fallbackPeerId.trim().lowercase() && it.title != "کاربر" && it.title.isNotBlank()
            }
        } else null
        val isSecretChat = existingConv?.type == ConversationType.SECRET.name ||
            merged.content is MessageContent.EncryptedUnavailable ||
            merged.isSecretHandshakeFrame
        val isGroupChat = existingConv?.type == ConversationType.GROUP.name ||
            merged.conversationId.startsWith("group_") ||
            merged.conversationId.contains("-group-")
        val resolvedConvType = when {
            existingConv?.type != null -> existingConv.type
            isSecretChat -> ConversationType.SECRET.name
            isGroupChat -> ConversationType.GROUP.name
            else -> ConversationType.PRIVATE.name
        }
        val finalConv = existingConv ?: dao.conversationByType(merged.accountId, merged.conversationId, resolvedConvType)
        val canonicalConvId = finalConv?.id ?: merged.conversationId
        val canonicalMessage = if (merged.conversationId != canonicalConvId) {
            merged.copy(conversationId = canonicalConvId)
        } else {
            merged
        }
        val fallbackTitle = finalConv?.title?.takeIf { it != "کاربر" && it != "user" && it.isNotBlank() }
            ?: peerConv?.title?.takeIf { it != "کاربر" && it != "user" && it.isNotBlank() }
            ?: if (resolvedConvType == ConversationType.GROUP.name) "گروه" else "کاربر"
        val fallbackAvatar = finalConv?.avatarUrl ?: peerConv?.avatarUrl
        val fallbackVerified = if (resolvedConvType == ConversationType.GROUP.name) {
            false
        } else {
            finalConv?.isVerified ?: peerConv?.isVerified ?: false
        }
        val fallbackVerificationType = if (fallbackVerified) {
            finalConv?.verificationType ?: peerConv?.verificationType
        } else null
        val fallbackRole = if (fallbackVerified) {
            finalConv?.role ?: peerConv?.role
        } else null
        val fallback = ConversationEntity(
            accountId = canonicalMessage.accountId,
            id = canonicalConvId,
            type = resolvedConvType,
            title = fallbackTitle,
            avatarUrl = fallbackAvatar,
            peerId = fallbackPeerId,
            lastMessageCiphertext = null,
            lastMessageAtEpochMillis = null,
            unreadCount = 0,
            isArchived = false,
            isPinned = false,
            isMuted = false,
            requestStatus = null,
            lastSyncedAtEpochMillis = mutationAt,
            isVerified = fallbackVerified,
            verificationType = fallbackVerificationType,
            role = fallbackRole,
        )
        dao.mergeMessageAndConversation(
            message = canonicalMessage.toEntity(cipher, mutationAt),
            replacedClientId = existingEntity?.clientId,
            fallbackConversation = fallback,
            previewCiphertext = cipher.encrypt(
                canonicalMessage.accountId,
                canonicalConvId,
                "conversation-preview",
                preview,
            ),
            incrementUnread = existingEntity == null && !canonicalMessage.isMine &&
                (source == MergeSource.REALTIME || source == MergeSource.NOTIFICATION),
            mutationAtEpochMillis = mutationAt,
            allowUnarchive = source == MergeSource.OPTIMISTIC ||
                source == MergeSource.REALTIME ||
                source == MergeSource.NOTIFICATION,
        )
        val conversationAfterMerge = dao.conversation(canonicalMessage.accountId, canonicalConvId)
        if (existingEntity == null && source == MergeSource.REALTIME && !canonicalMessage.isMine) {
            if (NotificationRuntimeCoordinator.isConversationActivelyViewed(canonicalConvId)) {
                NotificationRuntimeCoordinator.notifyConversationRead(canonicalConvId)
            } else if (conversationAfterMerge?.isMuted != true) {
                NotificationRuntimeCoordinator.requestInAppChatChime(canonicalConvId)
            }
        }
        if (source != MergeSource.OPTIMISTIC && (conversationAfterMerge?.title == "کاربر" || conversationAfterMerge?.avatarUrl.isNullOrBlank())) {
            val remoteDto = runCatching { api.conversation(canonicalConvId) }.getOrNull()
            val refreshed = remoteDto?.toEntity(canonicalMessage.accountId, cipher, now())
            if (refreshed != null) {
                val pendingConvIds = activeLocalPendingConversationIds(canonicalMessage.accountId)
                val safeRefreshed = mergeRemoteConversationSummary(
                    existing = conversationAfterMerge,
                    incoming = refreshed,
                    remoteDto = remoteDto,
                    hasLocalPendingOperation = canonicalConvId in pendingConvIds || refreshed.id in pendingConvIds,
                )
                dao.upsertConversations(enrichMissingProfiles(listOf(safeRefreshed)))
            } else if (conversationAfterMerge != null) {
                dao.upsertConversations(enrichMissingProfiles(listOf(conversationAfterMerge)))
            }
        }
    }

    private suspend fun enrichMissingProfiles(
        conversations: List<ConversationEntity>,
    ): List<ConversationEntity> {
        // Flutter refreshes peer identity from the profile source even when a
        // conversation already carries an avatar: that URL can be stale or
        // revoked and must not permanently pin the inbox to a broken image.
        val missingIds = conversations.asSequence()
            .filter { it.type != ConversationType.GROUP.name }
            .mapNotNull { it.peerId?.trim()?.takeIf(String::isNotEmpty) }
            .distinct()
            .take(PAGE_SIZE_CONVERSATIONS)
            .toList()
        if (missingIds.isEmpty()) return conversations
        val batchProfiles = missingIds
            .chunked(PROFILE_BATCH_SIZE)
            .flatMap { chunk ->
                runCatching { api.profilesBatch(ProfileBatchRequest(chunk)).resolvedProfiles }
                    .getOrDefault(emptyList())
            }
            .associateBy { it.resolvedUserId.trim().lowercase() }
            .toMutableMap()
        // Flutter falls back to GET /profiles/{userId} when the lightweight
        // conversation/batch payload does not contain an avatar or verification.
        // Keep the same bounded fallback so valid peers do not render incomplete,
        // while avoiding an unbounded N+1 request on a large inbox.
        missingIds.asSequence()
            .filter { userId ->
                val cached = batchProfiles[userId.lowercase()]
                cached?.avatarUrl.isNullOrBlank() || cached?.resolvedIsVerified == null
            }
            .take(PROFILE_INDIVIDUAL_FALLBACK_LIMIT)
            .forEach { userId ->
                val profile = runCatching { api.profile(userId) }.getOrNull()
                if (profile != null && profile.resolvedUserId.isNotBlank()) {
                    batchProfiles[userId.lowercase()] = profile
                }
            }
        conversations.asSequence()
            .filter {
                val peerKey = it.peerId?.trim()?.lowercase()
                val cached = peerKey?.let(batchProfiles::get)
                it.type != ConversationType.GROUP.name &&
                    it.title != "کاربر" &&
                    !peerKey.isNullOrEmpty() &&
                    (cached == null || cached.avatarUrl.isNullOrBlank() || cached.resolvedIsVerified == null)
            }
            .distinctBy { it.peerId?.trim()?.lowercase() }
            .take(PROFILE_USERNAME_FALLBACK_LIMIT)
            .forEach { conversation ->
                val profile = runCatching { api.profileByUsername(conversation.title) }.getOrNull()
                if (profile != null && (!profile.avatarUrl.isNullOrBlank() || profile.resolvedIsVerified != null)) {
                    batchProfiles[conversation.peerId.orEmpty().trim().lowercase()] = profile
                }
            }
        val accountId = conversations.firstOrNull()?.accountId
        val localPeerInfo = if (!accountId.isNullOrBlank()) {
            runCatching {
                dao.conversations(accountId)
                    .filter { it.type != ConversationType.GROUP.name && it.title != "کاربر" && it.title.isNotBlank() && !it.peerId.isNullOrBlank() }
                    .associate {
                        it.peerId!!.trim().lowercase() to CachedPeerIdentity(
                            title = it.title,
                            avatarUrl = it.avatarUrl,
                            isVerified = it.isVerified,
                            verificationType = it.verificationType,
                            role = it.role,
                        )
                    }
            }.getOrDefault(emptyMap())
        } else emptyMap()

        return conversations.map { conversation ->
            if (conversation.type == ConversationType.GROUP.name) {
                return@map conversation
            }
            val peerKey = conversation.peerId?.trim()?.lowercase()
            val profile = peerKey?.let(batchProfiles::get)
            val localInfo = peerKey?.let(localPeerInfo::get)
            val name = if (conversation.title != "کاربر" && conversation.title.isNotBlank()) {
                conversation.title
            } else {
                listOf(
                    profile?.username,
                    profile?.fullName,
                    localInfo?.title,
                ).firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }
                    ?: conversation.title
            }
            val avatar = listOf(
                profile?.avatarUrl?.resolvedAvatarUrl(),
                localInfo?.avatarUrl,
                conversation.avatarUrl,
            ).firstOrNull { !it.isNullOrBlank() }
            val resolvedVerified = profile?.resolvedIsVerified
                ?: (conversation.isVerified || localInfo?.isVerified == true)
            val resolvedVerificationType = if (!resolvedVerified) {
                null
            } else {
                listOf(
                    profile?.verificationType,
                    conversation.verificationType,
                    localInfo?.verificationType,
                ).firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }
            }
            val resolvedRole = if (!resolvedVerified) {
                null
            } else {
                listOf(
                    profile?.resolvedRole,
                    conversation.role,
                    localInfo?.role,
                ).firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }
            }
            conversation.copy(
                title = name,
                avatarUrl = avatar,
                isVerified = resolvedVerified,
                verificationType = resolvedVerificationType,
                role = resolvedRole,
                lastSyncedAtEpochMillis = now(),
            )
        }
    }

    /**
     * Repairs rows removed by older destructive first-page refreshes without
     * weakening the account/encryption boundary. The existing conversation
     * endpoint remains authoritative; cached messages are only a fail-safe for
     * conversations omitted from the current list snapshot.
     */
    private suspend fun recoverOrphanedConversations(accountId: String, timestamp: Long) {
        val orphanIds = (dao.orphanConversationIds(accountId) + dao.orphanPlainConversationIds(accountId)).distinct()
        val recovered = orphanIds.mapNotNull { conversationId ->
            runCatching {
                api.conversation(conversationId).toEntity(accountId, cipher, timestamp)
            }.getOrNull() ?: run {
                val messages = dao.messages(accountId, conversationId)
                val latest = messages.firstOrNull {
                    it.messageType != "exchange_key" && it.messageType != "exchange_key_reply"
                } ?: return@mapNotNull null
                val latestDomain = latest.toDomain(cipher)
                val preview = latestDomain.inboxPreviewText()
                val hasPlainText = messages.any { it.contentKind == "text" || it.messageType == "text" }
                val conversationType = if (hasPlainText) {
                    ConversationType.PRIVATE.name
                } else if (messages.any { it.contentKind == "encrypted_unavailable" }) {
                    ConversationType.SECRET.name
                } else {
                    ConversationType.PRIVATE.name
                }
                val existingEntity = dao.conversation(accountId, conversationId)
                    ?: dao.conversations(accountId).firstOrNull { it.peerId == conversationId }
                if (existingEntity != null && existingEntity.title.isNotBlank() && existingEntity.title != "کاربر" && existingEntity.title != "user") {
                    return@mapNotNull existingEntity
                }
                val resolvedType = existingEntity?.type ?: conversationType
                val resolvedTitle = existingEntity?.title?.takeIf { it.isNotBlank() && it != "کاربر" && it != "user" }
                    ?: if (resolvedType == ConversationType.GROUP.name) "گروه" else "کاربر"
                val resolvedAvatar = existingEntity?.avatarUrl
                val finalId = if (conversationType == ConversationType.PRIVATE.name && existingEntity != null && existingEntity.type == ConversationType.SECRET.name) {
                    val newId = "private_$conversationId"
                    migrateMessagesWithReencryption(accountId, conversationId, newId)
                    newId
                } else {
                    conversationId
                }
                ConversationEntity(
                    accountId = accountId,
                    id = finalId,
                    type = resolvedType,
                    title = resolvedTitle,
                    avatarUrl = resolvedAvatar,
                    peerId = messages.asSequence()
                        .map { it.senderId }
                        .firstOrNull { it.isNotBlank() && it != accountId } ?: conversationId,
                    lastMessageCiphertext = cipher.encrypt(
                        accountId,
                        finalId,
                        "conversation-preview",
                        preview,
                    ),
                    lastMessageAtEpochMillis = latest.createdAtEpochMillis,
                    unreadCount = 0,
                    isArchived = false,
                    isPinned = false,
                    isMuted = false,
                    requestStatus = null,
                    lastSyncedAtEpochMillis = timestamp,
                    lastMessageType = latest.messageType,
                    lastMessageIsMine = latest.isMine,
                    lastMessageStatus = if (latest.isMine) latest.status else "READ",
                )
            }
        }
        if (recovered.isNotEmpty()) {
            dao.upsertConversations(enrichMissingProfiles(recovered))
        }
        val allConversations = dao.conversations(accountId)
        val peerTitles = allConversations
            .filter { it.title != "کاربر" && it.title.isNotBlank() && !it.peerId.isNullOrBlank() }
            .associate {
                it.peerId!!.trim().lowercase() to CachedPeerIdentity(
                    title = it.title,
                    avatarUrl = it.avatarUrl,
                    isVerified = it.isVerified,
                    verificationType = it.verificationType,
                    role = it.role,
                )
            }
        val toUpdate = allConversations.filter { it.title == "کاربر" && !it.peerId.isNullOrBlank() }
            .mapNotNull { conv ->
                val info = peerTitles[conv.peerId!!.trim().lowercase()] ?: return@mapNotNull null
                val mergedVerified = conv.isVerified || info.isVerified
                conv.copy(
                    title = info.title,
                    avatarUrl = conv.avatarUrl ?: info.avatarUrl,
                    isVerified = mergedVerified,
                    verificationType = if (mergedVerified) conv.verificationType ?: info.verificationType else null,
                    role = if (mergedVerified) conv.role ?: info.role else null,
                )
            }
        if (toUpdate.isNotEmpty()) {
            dao.upsertConversations(toUpdate)
        }
    }

    private fun requireAccount() = checkNotNull(sessionProvider.account.value) { "Chat requires an authenticated account" }
    private fun loggedOut() = ChatResult.Failure("کاربر وارد نشده است", retryable = false)

    private suspend fun ir.coffevista.vista_native.features.chat.data.local.DownloadTaskEntity.toDownloadTask(
        fallbackName: String? = null,
    ): DownloadTask {
        val cachedFile = localPath?.let(::File)?.takeIf(File::isFile)
        val resolvedFile = if (cachedFile != null && e2eeService.isEncryptedFile(cachedFile)) {
            val decFile = File(cachedFile.parentFile, "dec_" + cachedFile.name)
            if (decFile.exists() && decFile.length() > 0) {
                decFile
            } else {
                val peerPub = resolvePeerPublicKey(accountId, conversationId)
                if (peerPub != null) {
                    val myKeyPair = e2eeService.getOrGenerateKeyPair(accountId)
                    val sharedSecret = runCatching { e2eeService.computeSharedSecret(myKeyPair.privateKey, peerPub) }.getOrNull()
                    if (sharedSecret != null) {
                        val tempDec = File(cachedFile.parentFile, "temp_dec_" + cachedFile.name)
                        val ok = runCatching { e2eeService.decryptFile(cachedFile, tempDec, sharedSecret) }.getOrDefault(false)
                        if (ok && tempDec.isFile) {
                            if (tempDec.renameTo(decFile)) {
                                decFile
                            } else {
                                runCatching {
                                    tempDec.copyTo(decFile, overwrite = true)
                                    tempDec.delete()
                                    decFile
                                }.getOrNull()
                            }
                        } else {
                            tempDec.delete()
                            null
                        }
                    } else {
                        null
                    }
                } else {
                    null
                }
            }
        } else {
            cachedFile
        }
        val effectiveState = runCatching { DownloadState.valueOf(state) }.getOrDefault(DownloadState.FAILED)
            .let { parsed -> if (parsed == DownloadState.COMPLETE && resolvedFile == null) DownloadState.FAILED else parsed }
        return DownloadTask(
            accountId = accountId,
            conversationId = conversationId,
            messageId = messageId,
            localUri = resolvedFile?.let { Uri.fromFile(it).toString() },
            mimeType = mimeType,
            fileName = fallbackName ?: runCatching {
                cipher.decrypt(accountId, conversationId, "$messageId:download-name", fileNameCiphertext)
            }.getOrDefault("فایل"),
            receivedBytes = receivedBytes,
            totalBytes = totalBytes,
            state = effectiveState,
            attempts = attempts,
        )
    }

    private fun isEncryptedTransferUri(uriString: String?): Boolean {
        val raw = uriString?.trim()?.takeIf(String::isNotEmpty) ?: return false
        val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return false
        if (parsed.scheme == "file" || parsed.scheme.isNullOrEmpty()) {
            val file = File(parsed.path ?: raw)
            if (file.isFile && e2eeService.isEncryptedFile(file)) {
                return true
            }
        }
        return raw.contains("sec_up_") || raw.contains("enc_chat_") || raw.contains("secret_pending_uploads")
    }

    private suspend fun cacheUploadedSecretMediaForPlayback(
        accountId: String,
        conversationId: String,
        messageId: String,
        remoteUrl: String,
        fileName: String,
        mimeType: String,
        encryptedUploadUri: String,
    ) {
        val parsed = runCatching { Uri.parse(encryptedUploadUri) }.getOrNull() ?: return
        val sourceFile = if (parsed.scheme == "file" || parsed.scheme.isNullOrEmpty()) {
            File(parsed.path ?: encryptedUploadUri)
        } else {
            null
        } ?: return
        if (!sourceFile.isFile) return
        val downloadsDir = File(context.cacheDir, "chat_downloads").apply { mkdirs() }
        val safeId = messageId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val cachedEncFile = File(downloadsDir, "enc_${safeId}.bin")
        runCatching {
            sourceFile.copyTo(cachedEncFile, overwrite = true)
            val total = cachedEncFile.length()
            dao.upsertDownload(
                ir.coffevista.vista_native.features.chat.data.local.DownloadTaskEntity(
                    accountId = accountId,
                    conversationId = conversationId,
                    messageId = messageId,
                    remoteUrlCiphertext = cipher.encrypt(accountId, conversationId, "$messageId:download-url", remoteUrl),
                    fileNameCiphertext = cipher.encrypt(accountId, conversationId, "$messageId:download-name", fileName),
                    mimeType = mimeType,
                    localPath = cachedEncFile.absolutePath,
                    receivedBytes = total,
                    totalBytes = total,
                    eTag = null,
                    state = DownloadState.COMPLETE.name,
                    attempts = 0,
                    updatedAtEpochMillis = now(),
                ),
            )
        }
    }

    private fun cleanupSecretPendingUpload(uriString: String?) {
        val raw = uriString?.trim()?.takeIf(String::isNotEmpty) ?: return
        val parsed = runCatching { Uri.parse(raw) }.getOrNull() ?: return
        if (parsed.scheme != "file" && !parsed.scheme.isNullOrEmpty()) return
        val file = File(parsed.path ?: raw)
        if (file.isFile && (file.parentFile?.name == "secret_pending_uploads" || file.name.startsWith("enc_chat_"))) {
            file.delete()
        }
    }

    private suspend fun downloadMutation(block: suspend (String) -> Unit): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        return try {
            block(account.accountId)
            ChatResult.Success(Unit)
        } catch (error: Throwable) {
            ChatResult.Failure(error.message ?: "عملیات دانلود انجام نشد", true)
        }
    }

    private fun decodePendingTextPayload(value: String): PendingTextPayload =
        runCatching { pendingJson.decodeFromString(PendingTextPayload.serializer(), value) }
            // Native builds before reply support stored the plaintext directly.
            .getOrElse { PendingTextPayload(text = value) }

    private suspend fun <T> remoteCall(
        onFailure: suspend () -> Unit = {},
        block: suspend () -> T,
    ): ChatResult<T> = try {
        val result = withContext(Dispatchers.IO) { block() }
        realtime.notifyRestReachable()
        ChatResult.Success(result)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        onFailure()
        val failureMessage: String
        val isRetryable: Boolean
        when (error) {
            is HttpException -> {
                val failure = RemoteFailure.fromHttpException(error)
                val serverMsg = failure.message?.takeIf {
                    it.isNotBlank() && !looksLikeJsonPayload(it) && it.any { ch -> ch in '\u0600'..'\u06FF' }
                }
                val code = failure.code?.lowercase()
                failureMessage = when {
                    serverMsg != null -> serverMsg
                    code == "maintenance_mode" -> "ویستا موقتاً در حال بروزرسانی است"
                    code in setOf("banned", "account_banned", "account_suspended") -> "حساب کاربری شما مسدود شده است"
                    code == "feature_disabled" -> "این قابلیت موقتاً غیرفعال است"
                    code == "conversation_not_found" -> "گفتگو یافت نشد"
                    code == "message_not_found" -> "پیام یافت نشد"
                    code == "not_a_member" -> "شما عضو این گفتگو نیستید"
                    error.code() == 401 -> "لطفاً دوباره وارد شوید"
                    error.code() == 403 -> "اجازه انجام این عملیات را ندارید"
                    error.code() == 404 -> "گفتگو یا پیام یافت نشد"
                    error.code() == 429 -> "تعداد درخواست‌ها زیاد است؛ کمی بعد تلاش کنید"
                    error.code() in 500..599 -> "سرور موقتاً در دسترس نیست"
                    else -> "ارتباط با سرویس گفتگو ناموفق بود"
                }
                isRetryable = error.code() >= 500 || error.code() == 429
            }
            is RemoteFailure -> {
                val serverMsg = error.message?.takeIf {
                    it.isNotBlank() && !looksLikeJsonPayload(it) && it.any { ch -> ch in '\u0600'..'\u06FF' }
                }
                val code = error.code?.lowercase()
                failureMessage = when {
                    serverMsg != null -> serverMsg
                    code == "maintenance_mode" -> "ویستا موقتاً در حال بروزرسانی است"
                    code in setOf("banned", "account_banned", "account_suspended") -> "حساب کاربری شما مسدود شده است"
                    code == "feature_disabled" -> "این قابلیت موقتاً غیرفعال است"
                    else -> "ارتباط با سرویس گفتگو ناموفق بود"
                }
                isRetryable = (error.statusCode ?: 0) >= 500 || error.statusCode == 429
            }
            else -> {
                failureMessage = error.toSafeUserError("اتصال برقرار نشد؛ دوباره تلاش کنید")
                isRetryable = true
            }
        }
        ChatResult.Failure(
            message = failureMessage,
            retryable = isRetryable,
        )
    }

    private suspend fun activeLocalPendingConversationIds(accountId: String): Set<String> =
        (dao.pendingConversationIds(accountId) + dao.activeTransferConversationIds(accountId)).toSet()

    private suspend fun markPendingFailedSafely(
        accountId: String,
        conversationId: String,
        clientId: String,
        includeTransfer: Boolean = false,
    ) {
        runCatching {
            val targetId = dao.conversation(accountId, conversationId)?.id ?: conversationId
            dao.markMessageFailed(accountId, targetId, clientId)
            dao.markConversationLastMessageFailed(accountId, targetId, clientId)
            if (includeTransfer) {
                dao.markTransferFailed(accountId, clientId)
                dao.markMessageTransferFailed(accountId, clientId)
            }
        }
    }

    private suspend fun refreshConversationPreview(accountId: String, conversationId: String) {
        val conversation = dao.conversation(accountId, conversationId) ?: return
        val latest = dao.latestSummaryMessage(accountId, conversation.id)
        val latestDomain = latest?.toDomain(cipher)
        dao.upsertConversations(
            listOf(
                conversation.copy(
                    lastMessageId = latest?.let { it.serverId ?: it.clientId },
                    lastMessageCiphertext = latestDomain?.inboxPreviewText()?.let { preview ->
                        cipher.encrypt(accountId, conversation.id, "conversation-preview", preview)
                    },
                    lastMessageAtEpochMillis = latest?.createdAtEpochMillis,
                    lastMessageType = latest?.messageType,
                    lastMessageIsMine = latest?.isMine ?: false,
                    lastMessageStatus = when {
                        latest == null -> "SENT"
                        latest.isMine -> latest.status
                        else -> "READ"
                    },
                    lastSyncedAtEpochMillis = now(),
                ),
            ),
        )
    }

      private fun messageScope(conversationId: String) = "messages:$conversationId"

      private suspend fun ProfileNoteDto.toNoteEntity(
          accountId: String,
          fallbackTimestamp: Long,
          isMine: Boolean,
      ): ProfileNoteEntity {
          val created = createdAt.epochMillisOrNull() ?: fallbackTimestamp
          val expires = expiresAt.epochMillisOrNull() ?: (created + PROFILE_NOTE_TTL_MILLIS)
          return ProfileNoteEntity(
              accountId = accountId,
              userId = userId,
              id = id?.trim()?.takeIf(String::isNotEmpty) ?: userId,
              contentCiphertext = cipher.encrypt(accountId, PROFILE_NOTE_SCOPE, userId, content),
              createdAtEpochMillis = created,
              expiresAtEpochMillis = expires,
              isMine = isMine,
          )
      }

      private suspend fun ProfileNoteEntity.toDomainNote(): ProfileNote = ProfileNote(
          id = id,
          userId = userId,
          content = cipher.decrypt(accountId, PROFILE_NOTE_SCOPE, userId, contentCiphertext),
          createdAtEpochMillis = createdAtEpochMillis,
          expiresAtEpochMillis = expiresAtEpochMillis,
          isMine = isMine,
      )

    override fun observeSharedMedia(conversationId: String): Flow<List<Message>> {
        sessionProvider.synchronize()
        val accountId = sessionProvider.account.value?.accountId ?: return flowOf(emptyList())
        return dao.observeSharedMedia(accountId, conversationId).map { entities ->
            entities.map { it.toDomain(cipher).hideOpaqueEncryptedPayload() }
        }.flowOn(Dispatchers.Default)
    }

    override suspend fun getPinnedMessages(conversationId: String): ChatResult<List<Message>> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        return remoteCall {
            val isSecretConversation =
                dao.conversation(account.accountId, conversationId)?.type == ConversationType.SECRET.name
            val response = api.getPinnedMessages(conversationId)
            val messages = response.messages.map { dto ->
                decryptAndMapMessageDto(dto, account.accountId, isSecretConversation).copy(
                    isMine = dto.senderId == account.accountId,
                    isPinned = true,
                )
            }
            dao.clearPinnedMessages(account.accountId, conversationId)
            messages.forEach { mergeAndPersist(it, MergeSource.REST) }
            messages
        }
    }

    override suspend fun pinMessage(conversationId: String, messageId: String): ChatResult<Unit> {
        val account = sessionProvider.account.value ?: return loggedOut()
        return remoteCall {
            api.pinMessage(messageId)
            val entity = dao.messageByIdentity(account.accountId, conversationId, messageId, messageId)
            if (entity != null) {
                dao.upsertMessage(entity.copy(isPinned = true, lastMutationAtEpochMillis = now()))
            }
        }
    }

    override suspend fun unpinMessage(conversationId: String, messageId: String): ChatResult<Unit> {
        val account = sessionProvider.account.value ?: return loggedOut()
        return remoteCall {
            api.unpinMessage(messageId)
            val entity = dao.messageByIdentity(account.accountId, conversationId, messageId, messageId)
            if (entity != null) {
                dao.upsertMessage(entity.copy(isPinned = false, lastMutationAtEpochMillis = now()))
            }
        }
    }

    override suspend fun blockUser(userId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val result = remoteCall {
            api.blockUser(TargetUserRequest(userId))
        }
        if (result is ChatResult.Success) blockStatusCache.remove("${account.accountId}:$userId")
        return result
    }

    override suspend fun unblockUser(userId: String): ChatResult<Unit> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val result = remoteCall {
            api.unblockUser(TargetUserRequest(userId))
        }
        if (result is ChatResult.Success) blockStatusCache.remove("${account.accountId}:$userId")
        return result
    }

    override suspend fun getBlockStatus(userId: String, forceRefresh: Boolean): ChatResult<BlockStatus> {
        sessionProvider.synchronize()
        val account = sessionProvider.account.value ?: return loggedOut()
        val key = "${account.accountId}:$userId"
        val cached = blockStatusCache[key]
        if (!forceRefresh && cached != null && now() - cached.cachedAtEpochMillis < BLOCK_STATUS_CACHE_MILLIS) {
            return ChatResult.Success(cached.status)
        }
        val result = remoteCall { api.blockStatus(userId).toDomainBlockStatus() }
        if (result is ChatResult.Success) {
            blockStatusCache[key] = CachedBlockStatus(result.value, now())
            pruneBlockStatusCache(blockStatusCache, now(), MAX_BLOCK_STATUS_CACHE_SIZE, BLOCK_STATUS_CACHE_MILLIS)
            return result
        }
        return cached?.let { ChatResult.Success(it.status) } ?: result
    }

    override suspend fun reportUser(
        userId: String,
        reason: ModerationReason,
        additionalDetails: String?,
    ): ChatResult<Unit> {
        sessionProvider.synchronize()
        if (sessionProvider.account.value == null) return loggedOut()
        return remoteCall {
            api.reportUser(
                ReportUserRequest(
                    userId = userId,
                    reason = reason.wireName,
                    additionalDetails = additionalDetails?.trim()?.takeIf(String::isNotEmpty),
                ),
            )
        }
    }

    private fun BlockStatusDto.toDomainBlockStatus() = BlockStatus(
        isBlocked = isBlocked,
        isBlockedBy = isBlockedBy,
        blockedAtEpochMillis = blockedAt.epochMillisOrNull(),
        blockedByAtEpochMillis = blockedByAt.epochMillisOrNull(),
    )

      private fun GroupInfoDto.toDomainGroupInfo(
          isAdminOverride: Boolean = isAdmin,
          currentUserId: String? = null,
          memberCountOverride: Int = memberCount,
          inviteOverride: GroupInviteDto? = null,
      ) = GroupInfo(
          id = id,
          name = name,
          imageUrl = image.resolvedAvatarUrl(),
          memberCount = memberCountOverride,
          maxMembers = maxMembers.takeIf { it > 0 } ?: 20,
          inviteCode = inviteOverride?.inviteCode ?: inviteCode,
          inviteEnabled = inviteOverride?.inviteEnabled ?: inviteOverride?.enabled ?: inviteEnabled,
          isAdmin = isAdminOverride,
          createdByUserId = createdBy?.trim()?.takeIf(String::isNotEmpty),
          currentUserId = currentUserId?.trim()?.takeIf(String::isNotEmpty),
      )

      private companion object {
        const val CONVERSATIONS = "conversations"
        const val PAGE_SIZE_CONVERSATIONS = 50
        const val SUGGESTED_USERS_CONVERSATION_LIMIT = 100
        const val MAX_CONVERSATION_PAGES_PER_REFRESH = 2
        const val PAGE_SIZE_MESSAGES = 50
        const val DEFAULT_MESSAGE_WINDOW = 80
        const val MAX_TEXT_LENGTH = 16_000
        const val MAX_REPLY_PREVIEW_LENGTH = 500
        const val MAX_GROUP_INVITED_MEMBERS = 19
          const val PROFILE_BATCH_SIZE = 15
          const val PROFILE_INDIVIDUAL_FALLBACK_LIMIT = 6
          const val PROFILE_USERNAME_FALLBACK_LIMIT = 4
          const val PROFILE_NOTES_BATCH_SIZE = 20
          const val PROFILE_NOTE_MAX_LENGTH = 60
          const val PROFILE_NOTE_TTL_MILLIS = 24 * 60 * 60 * 1_000L
          const val PROFILE_NOTE_SCOPE = "profile-note"
        const val TYPING_TTL_MILLIS = 8_000L
        const val BLOCK_STATUS_CACHE_MILLIS = 5 * 60 * 1_000L
        internal const val MUTEX_STRIPE_COUNT = 64
        internal const val MAX_DUEL_PREVIEW_CACHE_SIZE = 128
        internal const val MAX_BLOCK_STATUS_CACHE_SIZE = 256
        internal const val DUEL_PREVIEW_MAX_TTL_MILLIS = 60_000L
    }
}

internal fun stripedMutexFor(stripes: Array<Mutex>, key: String): Mutex {
    val index = (key.hashCode() and 0x7fffffff) % stripes.size
    return stripes[index]
}

internal fun pruneDuelPreviewCache(
    cache: ConcurrentHashMap<String, Pair<Long, DuelPreview>>,
    nowMillis: Long,
    maxSize: Int,
    maxTtlMillis: Long,
) {
    cache.entries.removeIf { (_, entry) -> (nowMillis - entry.first) > maxTtlMillis }
    if (cache.size <= maxSize) return
    val excess = cache.size - maxSize
    cache.entries
        .sortedBy { it.value.first }
        .take(excess)
        .forEach { (key, value) -> cache.remove(key, value) }
}

internal fun pruneBlockStatusCache(
    cache: ConcurrentHashMap<String, CachedBlockStatus>,
    nowMillis: Long,
    maxSize: Int,
    maxTtlMillis: Long,
) {
    cache.entries.removeIf { (_, entry) -> (nowMillis - entry.cachedAtEpochMillis) >= maxTtlMillis }
    if (cache.size <= maxSize) return
    val excess = cache.size - maxSize
    cache.entries
        .sortedBy { it.value.cachedAtEpochMillis }
        .take(excess)
        .forEach { (key, value) -> cache.remove(key, value) }
}
internal suspend fun fetchCreatedGroupInfoBestEffort(
    fetch: suspend () -> GroupInfoDto,
): GroupInfoDto? = try {
    fetch()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}

internal suspend fun fetchGroupInviteBestEffort(
    fetch: suspend () -> GroupInviteDto,
): GroupInviteDto? = try {
    fetch()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}


private fun FrequentShareConversationRow.toChatUserOrNull(): ChatUser? {
    val cleanId = peerId?.trim()?.takeIf(String::isNotEmpty)
        ?: if (type.equals(ConversationType.GROUP.name, ignoreCase = true)) conversationId else null
    if (cleanId.isNullOrBlank() || cleanId == NIL_USER_ID) return null
    val displayTitle = title.trim().ifEmpty { "کاربر" }
    return ChatUser(
        id = cleanId,
        username = displayTitle,
        fullName = displayTitle,
        avatarUrl = avatarUrl,
        conversationId = conversationId,
        isVerified = isVerified,
        verificationType = verificationType,
        role = role,
    )
}

private fun List<ConversationEntity>.toSuggestedUsers(accountId: String): List<ChatUser> =
    asSequence()
        .filter { row ->
            row.type != ConversationType.GROUP.name &&
                !row.peerId.isNullOrBlank() &&
                row.peerId != accountId &&
                row.peerId != NIL_USER_ID
        }
        .distinctBy(ConversationEntity::peerId)
        .map { row ->
            ChatUser(
                id = row.peerId.orEmpty(),
                username = row.title,
                fullName = row.title,
                avatarUrl = row.avatarUrl,
                conversationId = row.id,
                isVerified = row.isVerified,
                verificationType = row.verificationType,
                role = row.role,
            )
        }
        .toList()

private fun ProfileDto.toChatUserOrNull(accountId: String): ChatUser? {
    val userId = resolvedUserId
    if (userId.isBlank() || userId == accountId || userId == NIL_USER_ID) return null
    val verified = resolvedIsVerified == true
    return ChatUser(
        id = userId,
        username = username.orEmpty(),
        fullName = fullName,
        avatarUrl = avatarUrl.resolvedAvatarUrl(),
        isVerified = verified,
        verificationType = if (verified) verificationType?.trim()?.takeIf(String::isNotEmpty) else null,
        role = if (verified) resolvedRole else null,
    )
}

private data class CachedPeerIdentity(
    val title: String,
    val avatarUrl: String?,
    val isVerified: Boolean,
    val verificationType: String?,
    val role: String?,
)

private const val NIL_USER_ID = "00000000-0000-0000-0000-000000000000"

internal class SessionGenerationGuard {
    private val generation = AtomicLong(0L)

    fun snapshot(): Long = generation.get()

    fun isCurrent(snapshot: Long): Boolean = generation.get() == snapshot

    fun invalidate() {
        generation.incrementAndGet()
    }
}

internal fun areConversationEntitiesEqual(old: ConversationEntity, new: ConversationEntity): Boolean {
    val oldPreview = old.lastMessageCiphertext
    val newPreview = new.lastMessageCiphertext
    val samePreview = oldPreview === newPreview ||
        (oldPreview != null && newPreview != null && oldPreview.contentEquals(newPreview))
    return samePreview && old.copy(lastMessageCiphertext = new.lastMessageCiphertext) == new
}

internal fun areMessageEntitiesEqual(old: MessageEntity, new: MessageEntity): Boolean {
    val oldReply = old.replyToContentCiphertext
    val newReply = new.replyToContentCiphertext
    val sameReply = oldReply === newReply ||
        (oldReply != null && newReply != null && oldReply.contentEquals(newReply))
    return old.contentCiphertext.contentEquals(new.contentCiphertext) &&
        sameReply &&
        old.copy(
            contentCiphertext = new.contentCiphertext,
            replyToContentCiphertext = new.replyToContentCiphertext,
        ) == new
}

internal fun String.toLocalVoiceCachePath(): String? {
    val source = trim()
    if (source.startsWith('/')) return source
    val uri = runCatching { java.net.URI(source) }.getOrNull() ?: return null
    return when {
        uri.scheme.equals("file", ignoreCase = true) -> uri.path
        else -> null
    }
}

internal data class CachedBlockStatus(
    val status: BlockStatus,
    val cachedAtEpochMillis: Long,
)

@Serializable
private data class PendingTextPayload(
    val text: String,
    val reply: PendingReplyPayload? = null,
    val messageType: String = "text",
)

@Serializable
private data class PendingGifPayload(val url: String)

@Serializable
private data class PendingReplyPayload(
    val messageId: String,
    val content: String,
    val senderName: String,
    val kind: String,
)

internal fun toggleLocalReactionMap(
    current: Map<String, Set<String>>,
    accountId: String,
    emoji: String,
): Map<String, Set<String>> {
    val cleanEmoji = emoji.trim()
    val cleanAccountId = accountId.trim()
    if (cleanEmoji.isEmpty() || cleanAccountId.isEmpty()) return current
    val next = current.mapValues { it.value.toMutableSet() }.toMutableMap()
    val existingUsers = next[cleanEmoji] ?: mutableSetOf()
    val alreadyReacted = existingUsers.any { it.equals(cleanAccountId, ignoreCase = true) }
    if (alreadyReacted) {
        existingUsers.removeAll { it.equals(cleanAccountId, ignoreCase = true) }
        if (existingUsers.isEmpty()) next.remove(cleanEmoji) else next[cleanEmoji] = existingUsers
    } else {
        existingUsers.add(cleanAccountId)
        next[cleanEmoji] = existingUsers
    }
    return next.mapValues { it.value.toSet() }.filterValues { it.isNotEmpty() }
}

internal fun parseSingleMessageReactionsJson(
    rawBody: String?,
    json: Json = Json { ignoreUnknownKeys = true },
): Map<String, Set<String>>? {
    val body = rawBody?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val root = runCatching { json.parseToJsonElement(body) }.getOrNull() ?: return null
    val listElement = when (root) {
        is JsonArray -> root
        is JsonObject -> {
            val direct = root["reactions"]
            val dataObj = root["data"] as? JsonObject
            (direct ?: dataObj?.get("reactions")) as? JsonArray
        }
        else -> null
    } ?: return null
    return listElement.toReactionDtos().toReactionMap()
}

internal fun parseBatchReactionsJson(
    rawBody: String?,
    json: Json = Json { ignoreUnknownKeys = true },
): Map<String, Map<String, Set<String>>>? {
    val body = rawBody?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val root = runCatching { json.parseToJsonElement(body) }.getOrNull() as? JsonObject ?: return null
    val dataObj = root["data"] as? JsonObject
    val reactionsMapObj = (root["reactions"] ?: dataObj?.get("reactions")) as? JsonObject ?: return null
    val result = LinkedHashMap<String, Map<String, Set<String>>>(reactionsMapObj.size)
    for ((messageId, value) in reactionsMapObj) {
        val cleanId = messageId.trim()
        if (cleanId.isEmpty()) continue
        val arr = value as? JsonArray ?: continue
        result[cleanId] = arr.toReactionDtos().toReactionMap()
    }
    return result
}

private fun JsonArray.toReactionDtos(): List<ReactionDto> = mapNotNull { item ->
    val obj = item as? JsonObject ?: return@mapNotNull null
    val emoji = obj.stringField("emoji") ?: return@mapNotNull null
    val userId = obj.stringField("user_id", "userId") ?: return@mapNotNull null
    ReactionDto(userId = userId, emoji = emoji)
}

private fun JsonObject.stringField(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
    (get(key) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty)
}

internal fun isOtherParticipantReadReceipt(
    readerUserId: String?,
    currentAccountId: String,
): Boolean {
    val cleanReader = readerUserId?.trim().orEmpty()
    val cleanAccount = currentAccountId.trim()
    return cleanReader.isNotEmpty() && !cleanReader.equals(cleanAccount, ignoreCase = true)
}

internal suspend fun <T> runDurableOperation(
    scope: CoroutineScope,
    block: suspend () -> T,
): T = scope.async { block() }.await()

internal suspend fun <T> executeDurableMutationWithFallback(
    onUnexpectedFailure: suspend (Throwable) -> T,
    block: suspend () -> T,
): T = try {
    block()
} catch (cancellation: CancellationException) {
    if (currentCoroutineContext().isActive) {
        onUnexpectedFailure(cancellation)
    } else {
        throw cancellation
    }
} catch (error: Throwable) {
    onUnexpectedFailure(error)
}

internal suspend fun executeMarkReadOptimistically(
    markLocalRead: suspend () -> Unit,
    markRemoteRead: suspend () -> Unit,
) {
    markLocalRead()
    markRemoteRead()
}

internal fun mergeRemoteConversationSummary(
    existing: ConversationEntity?,
    incoming: ConversationEntity,
    remoteDto: ir.coffevista.vista_native.features.chat.data.remote.ConversationDto?,
    hasLocalPendingOperation: Boolean = false,
): ConversationEntity {
    if (existing == null) return incoming
    val incomingHasSender = remoteDto != null && (
        remoteDto.isLastMessageFromMe != null ||
            !remoteDto.lastMessageSenderId.isNullOrBlank()
        )
    val incomingHasDelivery = remoteDto != null && (
        !remoteDto.lastMessageDeliveryStatus.isNullOrBlank() ||
            remoteDto.lastMessageIsRead ||
            remoteDto.lastMessageIsSeen ||
            remoteDto.lastMessageIsDelivered
        )
    val existingAt = existing.lastMessageAtEpochMillis ?: Long.MIN_VALUE
    val incomingAt = incoming.lastMessageAtEpochMillis ?: Long.MIN_VALUE
    val keepLocalPendingNewer = hasLocalPendingOperation &&
        existing.lastMessageStatus == "PENDING" &&
        existing.lastMessageAtEpochMillis != null &&
        (incoming.lastMessageAtEpochMillis == null || existingAt > incomingAt)
    val sameLastMessageTimestamp = existing.lastMessageAtEpochMillis != null &&
        existing.lastMessageAtEpochMillis == incoming.lastMessageAtEpochMillis

    val resolvedLastCiphertext = when {
        keepLocalPendingNewer -> existing.lastMessageCiphertext
        incoming.lastMessageCiphertext != null -> incoming.lastMessageCiphertext
        sameLastMessageTimestamp -> existing.lastMessageCiphertext
        else -> null
    }
    val resolvedLastAt = if (keepLocalPendingNewer) {
        existing.lastMessageAtEpochMillis
    } else {
        incoming.lastMessageAtEpochMillis ?: existing.lastMessageAtEpochMillis
    }
    val resolvedLastType = when {
        keepLocalPendingNewer -> existing.lastMessageType
        incoming.lastMessageType != null -> incoming.lastMessageType
        sameLastMessageTimestamp -> existing.lastMessageType
        else -> null
    }
    val resolvedIsMine = when {
        keepLocalPendingNewer -> existing.lastMessageIsMine
        incomingHasSender -> incoming.lastMessageIsMine
        sameLastMessageTimestamp -> existing.lastMessageIsMine
        else -> incoming.lastMessageIsMine
    }
    val resolvedStatus = when {
        keepLocalPendingNewer -> existing.lastMessageStatus
        incomingHasDelivery -> incoming.lastMessageStatus
        sameLastMessageTimestamp && (existing.lastMessageStatus != "PENDING" || hasLocalPendingOperation) -> existing.lastMessageStatus
        incoming.lastMessageStatus != "PENDING" -> incoming.lastMessageStatus
        else -> existing.lastMessageStatus
    }
    val resolvedLastMessageId = if (keepLocalPendingNewer || sameLastMessageTimestamp) {
        existing.lastMessageId
    } else {
        incoming.lastMessageId
    }

    return incoming.copy(
        title = if (incoming.title.isNotBlank() && incoming.title != "کاربر" && incoming.title != "user") {
            incoming.title
        } else {
            existing.title
        },
        avatarUrl = incoming.avatarUrl ?: existing.avatarUrl,
        peerId = incoming.peerId ?: existing.peerId,
        lastMessageId = resolvedLastMessageId,
        lastMessageCiphertext = resolvedLastCiphertext,
        lastMessageAtEpochMillis = resolvedLastAt,
        lastMessageType = resolvedLastType,
        lastMessageIsMine = resolvedIsMine,
        lastMessageStatus = resolvedStatus,
    )
}

internal fun shouldTerminateSession(
    eventSessionId: String?,
    eventDeviceId: String?,
    currentSessionId: String?,
    currentDeviceId: String,
    fromCloseFrame: Boolean = false,
): Boolean {
    val normalizedEventSession = eventSessionId?.trim().takeUnless { it.isNullOrEmpty() }
    val normalizedCurrentSession = currentSessionId?.trim().takeUnless { it.isNullOrEmpty() }
    val normalizedEventDevice = eventDeviceId?.trim().takeUnless { it.isNullOrEmpty() }
    val normalizedCurrentDevice = currentDeviceId.trim().takeUnless { it.isEmpty() }
    if (normalizedEventSession == null && normalizedEventDevice == null) {
        return fromCloseFrame
    }
    val matchesSession = normalizedEventSession == null ||
        (normalizedCurrentSession != null && normalizedEventSession == normalizedCurrentSession)
    val matchesDevice = normalizedEventDevice == null ||
        (normalizedCurrentDevice != null && normalizedEventDevice == normalizedCurrentDevice)
    return matchesSession && matchesDevice
}
