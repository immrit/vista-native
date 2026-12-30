package ir.coffevista.vista_native.features.chat.data.repository

import ir.coffevista.vista_native.features.chat.data.local.ConversationEntity
import ir.coffevista.vista_native.features.chat.data.local.MessageEntity
import ir.coffevista.vista_native.features.chat.data.local.applyMessageSummaryToConversation
import ir.coffevista.vista_native.features.chat.data.remote.ConversationDto
import ir.coffevista.vista_native.features.chat.data.remote.GroupInviteDto
import ir.coffevista.vista_native.features.chat.presentation.components.PendingSendFlight
import ir.coffevista.vista_native.features.chat.presentation.components.isEligibleSendFlightCandidate
import androidx.compose.ui.geometry.Rect
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstChatRepositoryTest {
    @Test
    fun `created group survives a transient details enrichment failure`() = runTest {
        val result = fetchCreatedGroupInfoBestEffort {
            throw IOException("details unavailable")
        }

        assertNull(result)
    }

    @Test
    fun `created group enrichment preserves coroutine cancellation`() = runTest {
        var cancellationPropagated = false

        try {
            fetchCreatedGroupInfoBestEffort {
                throw CancellationException("cancelled")
            }
        } catch (_: CancellationException) {
            cancellationPropagated = true
        }

        assertTrue(cancellationPropagated)
    }

    @Test
    fun `group details survive a transient invite enrichment failure`() = runTest {
        val result = fetchGroupInviteBestEffort {
            throw IOException("invite unavailable")
        }

        assertNull(result)
    }

    @Test
    fun `group invite enrichment preserves coroutine cancellation`() = runTest {
        var cancellationPropagated = false

        try {
            fetchGroupInviteBestEffort {
                throw CancellationException("cancelled")
            }
        } catch (_: CancellationException) {
            cancellationPropagated = true
        }

        assertTrue(cancellationPropagated)
    }

    @Test
    fun `group invite enrichment returns the server contract`() = runTest {
        val invite = GroupInviteDto(inviteCode = "fresh", enabled = false)

        assertTrue(fetchGroupInviteBestEffort { invite } === invite)
    }

    @Test
    fun `parseSingleMessageReactionsJson handles wrapped empty and absent payloads safely`() {
        val direct = parseSingleMessageReactionsJson(
            """{"reactions":[{"user_id":"u1","emoji":"❤️"},{"user_id":"u2","emoji":"❤️"}]}""",
        )
        assertEquals(mapOf("❤️" to setOf("u1", "u2")), direct)

        val emptyExplicit = parseSingleMessageReactionsJson("""{"reactions":[]}""")
        assertEquals(emptyMap<String, Set<String>>(), emptyExplicit)

        val nestedData = parseSingleMessageReactionsJson(
            """{"data":{"reactions":[{"userId":"u3","emoji":"🔥"}]}}""",
        )
        assertEquals(mapOf("🔥" to setOf("u3")), nestedData)

        // An acknowledgment without a `reactions` array must return null so existing reactions are not wiped.
        assertNull(parseSingleMessageReactionsJson("""{"action":"added","success":true}"""))
        assertNull(parseSingleMessageReactionsJson(""))
    }

    @Test
    fun `ReportUserRequest serializes profile_id instead of user_id`() {
        val json = kotlinx.serialization.json.Json.encodeToString(
            ir.coffevista.vista_native.features.chat.data.remote.ReportUserRequest.serializer(),
            ir.coffevista.vista_native.features.chat.data.remote.ReportUserRequest(
                userId = "target-99",
                reason = "spam",
                additionalDetails = "details",
            ),
        )
        assertTrue(json.contains(""""profile_id":"target-99""""))
        assertFalse(json.contains(""""user_id""""))
    }

    @Test
    fun `shouldTerminateSession guards session and device ids strictly`() {
        // Matching session & device -> true
        assertTrue(shouldTerminateSession("s1", "d1", "s1", "d1"))
        // Different session -> false
        assertFalse(shouldTerminateSession("s2", "d1", "s1", "d1"))
        // Event targets a session when current session unknown -> false
        assertFalse(shouldTerminateSession("s2", null, null, "d1"))
        // Different device -> false
        assertFalse(shouldTerminateSession("s1", "d2", "s1", "d1"))
        // Untargeted wire event (both null) -> false (prevents accidental global wipe)
        assertFalse(shouldTerminateSession(null, null, "s1", "d1"))
        // Explicit server WS close frame 4001 (fromCloseFrame = true) -> true
        assertTrue(shouldTerminateSession(null, null, "s1", "d1", fromCloseFrame = true))
    }

    @Test
    fun `parseBatchReactionsJson hydrates per-message reaction maps`() {
        val batch = parseBatchReactionsJson(
            """{"reactions":{"m1":[{"user_id":"u1","emoji":"👍"}],"m2":[]}}""",
        )

        assertEquals(mapOf("👍" to setOf("u1")), batch?.get("m1"))
        assertEquals(emptyMap<String, Set<String>>(), batch?.get("m2"))
    }

    @Test
    fun `toggleLocalReactionMap toggles optimistically and case-insensitively`() {
        val added = toggleLocalReactionMap(emptyMap(), "Account-1", "❤️")
        assertEquals(mapOf("❤️" to setOf("Account-1")), added)

        val removed = toggleLocalReactionMap(added, "account-1", "❤️")
        assertTrue(removed.isEmpty())
    }

    @Test
    fun `merging older message preserves newest preview checkmark and conversation ordering`() {
        val newestPreview = byteArrayOf(1, 2, 3)
        val olderPreview = byteArrayOf(9, 9, 9)
        val base = ConversationEntity(
            accountId = "me",
            id = "conv-1",
            type = "PRIVATE",
            title = "Ali",
            avatarUrl = null,
            peerId = "peer-1",
            lastMessageCiphertext = newestPreview,
            lastMessageAtEpochMillis = 2_000L,
            unreadCount = 0,
            isArchived = true,
            isPinned = false,
            isMuted = false,
            requestStatus = "accepted",
            lastSyncedAtEpochMillis = 2_000L,
            lastMessageType = "image",
            lastMessageIsMine = true,
            lastMessageStatus = "DELIVERED",
        )
        val olderMessage = MessageEntity(
            accountId = "me",
            conversationId = "conv-1",
            clientId = "m-old",
            serverId = "m-old",
            senderId = "peer-1",
            contentCiphertext = byteArrayOf(5),
            contentKind = "text",
            createdAtEpochMillis = 1_000L,
            editedAtEpochMillis = null,
            deletedAtEpochMillis = null,
            status = "READ",
            replyToMessageId = null,
            replyToContentCiphertext = null,
            isMine = false,
            lastMutationAtEpochMillis = 1_000L,
            messageType = "text",
        )

        val afterOlder = applyMessageSummaryToConversation(
            current = base,
            base = base,
            fallbackConversation = base,
            finalMessage = olderMessage,
            previewCiphertext = olderPreview,
            incrementUnread = false,
            mutationAtEpochMillis = 999_999L,
            allowUnarchive = false,
        )

        // Old paginated/fetched message must never overwrite newest preview, flip isMine, unarchive, or bump time to now().
        assertTrue(afterOlder.lastMessageCiphertext.contentEquals(newestPreview))
        assertEquals(2_000L, afterOlder.lastMessageAtEpochMillis)
        assertEquals("image", afterOlder.lastMessageType)
        assertTrue(afterOlder.lastMessageIsMine)
        assertEquals("DELIVERED", afterOlder.lastMessageStatus)
        assertTrue(afterOlder.isArchived)

        // Same-age REST sync on an existing conversation must not use wall-clock mutationAtEpochMillis either.
        val newerMine = olderMessage.copy(
            clientId = "m-new",
            serverId = "m-new",
            senderId = "me",
            isMine = true,
            createdAtEpochMillis = 2_000L,
            status = "DELIVERED",
            messageType = "image",
        )
        val afterSameAgeRest = applyMessageSummaryToConversation(
            current = base,
            base = base,
            fallbackConversation = base,
            finalMessage = newerMine,
            previewCiphertext = newestPreview,
            incrementUnread = false,
            mutationAtEpochMillis = 999_999L,
            allowUnarchive = false,
        )
        assertEquals(2_000L, afterSameAgeRest.lastMessageAtEpochMillis)
        assertTrue(afterSameAgeRest.isArchived)
    }

    @Test
    fun `remote conversation merge preserves checkmark when server omits sender and delivery metadata`() {
        val local = ConversationEntity(
            accountId = "me",
            id = "conv-1",
            type = "PRIVATE",
            title = "Sara",
            avatarUrl = null,
            peerId = "peer-1",
            lastMessageCiphertext = byteArrayOf(7, 8),
            lastMessageAtEpochMillis = 5_000L,
            unreadCount = 0,
            isArchived = false,
            isPinned = false,
            isMuted = false,
            requestStatus = "accepted",
            lastSyncedAtEpochMillis = 5_000L,
            lastMessageType = "voice",
            lastMessageIsMine = true,
            lastMessageStatus = "DELIVERED",
        )
        val legacyRemoteEntity = local.copy(
            lastMessageCiphertext = null,
            lastMessageType = null,
            lastMessageIsMine = false,
            lastMessageStatus = "SENT",
        )
        val legacyDto = ConversationDto(id = "conv-1", peerId = "peer-1")

        val preserved = mergeRemoteConversationSummary(local, legacyRemoteEntity, legacyDto)
        assertTrue(preserved.lastMessageIsMine)
        assertEquals("DELIVERED", preserved.lastMessageStatus)
        assertEquals("voice", preserved.lastMessageType)
        assertTrue(preserved.lastMessageCiphertext.contentEquals(byteArrayOf(7, 8)))

        val explicitDto = ConversationDto(
            id = "conv-1",
            peerId = "peer-1",
            lastMessageSenderId = "me",
            isLastMessageFromMe = true,
            lastMessageType = "voice",
            lastMessageDeliveryStatus = "read",
            lastMessageIsRead = true,
        )
        val explicitEntity = local.copy(lastMessageIsMine = true, lastMessageStatus = "READ")
        val updated = mergeRemoteConversationSummary(local, explicitEntity, explicitDto)
        assertTrue(updated.lastMessageIsMine)
        assertEquals("READ", updated.lastMessageStatus)
    }

    @Test
    fun `self read receipts never mark own outgoing messages as read by peer`() {
        assertFalse(isOtherParticipantReadReceipt("me", "me"))
        assertFalse(isOtherParticipantReadReceipt("ME", "me"))
        assertFalse(isOtherParticipantReadReceipt(null, "me"))
        assertTrue(isOtherParticipantReadReceipt("peer-1", "me"))
    }

    @Test
    fun `telegram send flight eligibility matches only newly pending own message once`() {
        val pending = PendingSendFlight(
            flightId = 1L,
            text = "سلام خوبی؟",
            replyPreview = null,
            startBoundsLocal = Rect(10f, 100f, 200f, 140f),
            createdAtMs = 1_000L,
        )
        assertTrue(
            isEligibleSendFlightCandidate(
                pending = pending,
                candidateStableKey = "c-1",
                candidateText = "سلام خوبی؟",
                candidateIsMine = true,
                candidateIsPending = true,
                flownMessageKeys = emptySet(),
            ),
        )
        assertFalse(
            isEligibleSendFlightCandidate(
                pending = pending,
                candidateStableKey = "c-1",
                candidateText = "سلام خوبی؟",
                candidateIsMine = true,
                candidateIsPending = true,
                flownMessageKeys = setOf("c-1"),
            ),
        )
        assertFalse(
            isEligibleSendFlightCandidate(
                pending = pending,
                candidateStableKey = "c-2",
                candidateText = "سلام خوبی؟",
                candidateIsMine = false,
                candidateIsPending = true,
                flownMessageKeys = emptySet(),
            ),
        )
    }

    @Test
    fun `applyMessageSummaryToConversation snaps clock skew and updates status by message id`() {
        val optimistic = ConversationEntity(
            accountId = "me",
            id = "conv-1",
            type = "PRIVATE",
            title = "Vista AI",
            avatarUrl = null,
            peerId = "ai",
            lastMessageCiphertext = byteArrayOf(1),
            lastMessageAtEpochMillis = 10_000L, // client clock ahead
            unreadCount = 0,
            isArchived = false,
            isPinned = false,
            isMuted = false,
            requestStatus = "accepted",
            lastSyncedAtEpochMillis = 10_000L,
            lastMessageId = "opt-1",
            lastMessageType = "text",
            lastMessageIsMine = true,
            lastMessageStatus = "PENDING",
        )
        val acked = MessageEntity(
            accountId = "me",
            conversationId = "conv-1",
            clientId = "opt-1",
            serverId = "srv-1",
            senderId = "me",
            contentCiphertext = byteArrayOf(2),
            contentKind = "text",
            createdAtEpochMillis = 8_000L, // server clock behind client clock
            editedAtEpochMillis = null,
            deletedAtEpochMillis = null,
            status = "SENT",
            replyToMessageId = null,
            replyToContentCiphertext = null,
            isMine = true,
            lastMutationAtEpochMillis = 10_100L,
        )

        val updated = applyMessageSummaryToConversation(
            current = optimistic,
            base = optimistic,
            fallbackConversation = optimistic,
            finalMessage = acked,
            previewCiphertext = byteArrayOf(2),
            incrementUnread = false,
            mutationAtEpochMillis = 10_100L,
            allowUnarchive = true,
            replacedClientId = "opt-1",
            isLatestInConversation = true,
        )
        assertEquals("SENT", updated.lastMessageStatus)
        assertEquals("srv-1", updated.lastMessageId)
        assertEquals(8_000L, updated.lastMessageAtEpochMillis)
        assertTrue(updated.lastMessageCiphertext.contentEquals(byteArrayOf(2)))

        // Pre-migration bridge: lastMessageId == null && isLatestInConversation == true
        val preMigration = optimistic.copy(lastMessageId = null)
        val bridged = applyMessageSummaryToConversation(
            current = preMigration,
            base = preMigration,
            fallbackConversation = preMigration,
            finalMessage = acked.copy(clientId = "srv-1"),
            previewCiphertext = byteArrayOf(3),
            incrementUnread = false,
            mutationAtEpochMillis = 10_200L,
            allowUnarchive = true,
            replacedClientId = "opt-1",
            isLatestInConversation = true,
        )
        assertEquals("SENT", bridged.lastMessageStatus)
        assertEquals("srv-1", bridged.lastMessageId)
        assertEquals(8_000L, bridged.lastMessageAtEpochMillis)

        // Older acked message with isLatestInConversation == false must NOT regress summary
        val notLatest = applyMessageSummaryToConversation(
            current = preMigration,
            base = preMigration,
            fallbackConversation = preMigration,
            finalMessage = acked.copy(clientId = "old-1", serverId = "old-srv-1", createdAtEpochMillis = 4_000L),
            previewCiphertext = byteArrayOf(4),
            incrementUnread = false,
            mutationAtEpochMillis = 10_300L,
            allowUnarchive = true,
            replacedClientId = "old-opt-1",
            isLatestInConversation = false,
        )
        assertEquals("PENDING", notLatest.lastMessageStatus)
        assertEquals(10_000L, notLatest.lastMessageAtEpochMillis)
        assertTrue(notLatest.lastMessageCiphertext.contentEquals(byteArrayOf(1)))

        // Deleted and handshake frames matching lastMessageId must never overwrite preview
        val deleted = acked.copy(deletedAtEpochMillis = 10_500L)
        val afterDeleted = applyMessageSummaryToConversation(
            current = updated,
            base = updated,
            fallbackConversation = updated,
            finalMessage = deleted,
            previewCiphertext = byteArrayOf(9),
            incrementUnread = false,
            mutationAtEpochMillis = 10_500L,
            allowUnarchive = true,
        )
        assertEquals("SENT", afterDeleted.lastMessageStatus)
        assertEquals("srv-1", afterDeleted.lastMessageId)
        assertTrue(afterDeleted.lastMessageCiphertext.contentEquals(byteArrayOf(2)))

        val handshake = acked.copy(messageType = "exchange_key")
        val afterHandshake = applyMessageSummaryToConversation(
            current = updated,
            base = updated,
            fallbackConversation = updated,
            finalMessage = handshake,
            previewCiphertext = byteArrayOf(8),
            incrementUnread = false,
            mutationAtEpochMillis = 10_600L,
            allowUnarchive = true,
        )
        assertEquals("srv-1", afterHandshake.lastMessageId)
        assertTrue(afterHandshake.lastMessageCiphertext.contentEquals(byteArrayOf(2)))
    }

    @Test
    fun `mergeRemoteConversationSummary gates pending retention on hasLocalPendingOperation`() {
        val localPending = ConversationEntity(
            accountId = "me",
            id = "conv-1",
            type = "PRIVATE",
            title = "Vista AI",
            avatarUrl = null,
            peerId = "ai",
            lastMessageCiphertext = byteArrayOf(1),
            lastMessageAtEpochMillis = 10_000L,
            unreadCount = 0,
            isArchived = false,
            isPinned = false,
            isMuted = false,
            requestStatus = "accepted",
            lastSyncedAtEpochMillis = 10_000L,
            lastMessageId = "opt-1",
            lastMessageType = "text",
            lastMessageIsMine = true,
            lastMessageStatus = "PENDING",
        )
        val remoteSent = localPending.copy(
            lastMessageId = null,
            lastMessageCiphertext = byteArrayOf(2),
            lastMessageAtEpochMillis = 8_000L,
            lastMessageStatus = "SENT",
        )
        val remoteDto = ConversationDto(
            id = "conv-1",
            peerId = "ai",
            lastMessageDeliveryStatus = "sent",
            lastMessageIsSent = true,
        )

        // No active pending operation: stale PENDING must clear even if existingAt > incomingAt
        val cleared = mergeRemoteConversationSummary(
            existing = localPending,
            incoming = remoteSent,
            remoteDto = remoteDto,
            hasLocalPendingOperation = false,
        )
        assertEquals("SENT", cleared.lastMessageStatus)
        assertEquals(8_000L, cleared.lastMessageAtEpochMillis)

        // Active pending operation: keep local PENDING and lastMessageId
        val retained = mergeRemoteConversationSummary(
            existing = localPending,
            incoming = remoteSent,
            remoteDto = remoteDto,
            hasLocalPendingOperation = true,
        )
        assertEquals("PENDING", retained.lastMessageStatus)
        assertEquals("opt-1", retained.lastMessageId)
        assertEquals(10_000L, retained.lastMessageAtEpochMillis)

        // Local READ must not downgrade when server omits delivery metadata despite default lastMessageIsSent=true
        val localRead = localPending.copy(lastMessageId = "srv-1", lastMessageStatus = "READ")
        val preservedRead = mergeRemoteConversationSummary(
            existing = localRead,
            incoming = localRead.copy(lastMessageId = null, lastMessageStatus = "SENT"),
            remoteDto = ConversationDto(id = "conv-1", peerId = "ai"),
            hasLocalPendingOperation = false,
        )
        assertEquals("READ", preservedRead.lastMessageStatus)
        assertEquals("srv-1", preservedRead.lastMessageId)
    }

    @Test
    fun `durable operation completes after caller cancellation and catches unexpected failures`() = runTest {
        val durableScope = CoroutineScope(SupervisorJob() + coroutineContext)
        try {
            val gate = CompletableDeferred<Unit>()
            val completed = CompletableDeferred<String>()
            val caller = launch {
                runDurableOperation(durableScope) {
                    gate.await()
                    completed.complete("done")
                    "done"
                }
            }
            testScheduler.runCurrent()
            caller.cancel()
            testScheduler.runCurrent()
            gate.complete(Unit)
            testScheduler.runCurrent()
            assertEquals("done", completed.await())

            val failureGate = CompletableDeferred<Unit>()
            val fallbackInvoked = CompletableDeferred<Throwable>()
            val failingCaller = launch {
                runDurableOperation(durableScope) {
                    executeDurableMutationWithFallback(
                        onUnexpectedFailure = { err ->
                            fallbackInvoked.complete(err)
                            "failed"
                        },
                    ) {
                        failureGate.await()
                        throw IllegalStateException("keystore error")
                    }
                }
            }
            testScheduler.runCurrent()
            failingCaller.cancel()
            testScheduler.runCurrent()
            failureGate.complete(Unit)
            testScheduler.runCurrent()
            assertEquals("keystore error", fallbackInvoked.await().message)
        } finally {
            durableScope.coroutineContext[kotlinx.coroutines.Job]?.children?.forEach { it.join() }
        }
    }

    @Test
    fun `executeMarkReadOptimistically runs local update before remote call`() = runTest {
        val order = mutableListOf<String>()
        executeMarkReadOptimistically(
            markLocalRead = { order += "local" },
            markRemoteRead = { order += "remote" },
        )
        assertEquals(listOf("local", "remote"), order)
    }
}
