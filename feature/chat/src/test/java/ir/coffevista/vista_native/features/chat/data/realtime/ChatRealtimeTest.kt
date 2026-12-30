package ir.coffevista.vista_native.features.chat.data.realtime

import ir.coffevista.vista_native.core.network.AssumeOnlineNetworkMonitor
import ir.coffevista.vista_native.features.chat.domain.model.RealtimeConnectionState
import ir.coffevista.vista_native.features.chat.domain.repository.ChatAccount
import ir.coffevista.vista_native.features.chat.domain.repository.ChatSessionProvider
import java.io.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatRealtimeTest {
    @Test
    fun `realtime auth survives proxies that strip authorization on upgrade`() {
        val headers = ChatAccount(
            accountId = "account-1",
            accessToken = "header.payload.signature",
            deviceId = "device-1",
        ).realtimeHeaders()

        assertEquals("Bearer header.payload.signature", headers["Authorization"])
        assertEquals(
            "Authorization, header.payload.signature",
            headers["Sec-WebSocket-Protocol"],
        )
        assertEquals("device-1", headers["X-Device-ID"])
    }

    @Test
    fun `new message envelope parses backend fields`() {
        val event = RealtimeEventParser.parse(
            """{"type":"new_message","event_id":"e1","conversation_id":"c1","occurred_at":"2026-08-06T00:00:00Z","data":{"id":"m1","conversation_id":"c1","sender_id":"u2","message_type":"text","content":"fixture","created_at":"2026-08-06T00:00:00Z","is_sent":true}}""",
        ) as RealtimeEvent.NewMessage
        assertEquals("e1", event.eventId)
        assertEquals("m1", event.message.id)
        assertEquals("c1", event.conversationId)
    }

    @Test
    fun `reaction updated envelope parses backend reaction payload`() {
        val payload = """
            {"type":"reaction_updated","event_id":"rev-1","conversation_id":"c1","occurred_at":"2026-08-06T00:00:00Z","data":{"message_id":"m1","conversation_id":"c1","reactions":[{"user_id":"u2","emoji":"❤️"}]}}
        """.trimIndent()
        val event = RealtimeEventParser.parse(payload) as RealtimeEvent.ReactionUpdated
        assertEquals("rev-1", event.eventId)
        assertEquals("c1", event.conversationId)
        assertEquals("m1", event.update.messageId)
        assertEquals("c1", event.update.conversationId)
        assertEquals(1, event.update.reactions?.size)
        assertEquals("u2", event.update.reactions?.get(0)?.userId)
        assertEquals("❤️", event.update.reactions?.get(0)?.emoji)
    }

    @Test
    fun `reaction updated envelope parses without conversation_id inside data`() {
        val payload = """
            {"type":"reaction_updated","event_id":"rev-2","data":{"message_id":"m2","reactions":[{"user_id":"u3","emoji":"🔥"}]}}
        """.trimIndent()
        val event = RealtimeEventParser.parse(payload) as RealtimeEvent.ReactionUpdated
        assertEquals("rev-2", event.eventId)
        assertNull(event.conversationId)
        assertEquals("m2", event.update.messageId)
        assertEquals("🔥", event.update.reactions?.single()?.emoji)
    }

    @Test
    fun `system control updated envelope parses event maintenance and version`() {
        val payload = """
            {"type":"system_control_updated","event_id":"sys-1","data":{"event":"maintenance_toggled","maintenance":true,"version":42}}
        """.trimIndent()
        val event = RealtimeEventParser.parse(payload) as RealtimeEvent.SystemControlUpdated
        assertEquals("sys-1", event.eventId)
        assertNull(event.conversationId)
        assertEquals("maintenance_toggled", event.event)
        assertEquals(true, event.maintenance)
        assertEquals(42L, event.version)
    }

    @Test
    fun `unknown and malformed events are fail safe`() {
        assertTrue(RealtimeEventParser.parse("""{"type":"future_event","data":{}}""") is RealtimeEvent.Unknown)
        assertNull(RealtimeEventParser.parse("not-json"))
    }

    @Test
    fun `event id deduplicator is bounded and accepts legacy events`() {
        val deduplicator = RealtimeEventDeduplicator(capacity = 2)
        assertTrue(deduplicator.accept(null))
        assertTrue(deduplicator.accept("a"))
        assertFalse(deduplicator.accept("a"))
        assertTrue(deduplicator.accept("b"))
        assertTrue(deduplicator.accept("c"))
        assertTrue(deduplicator.accept("a"))
    }

    @Test
    fun `reconnect delay is capped and deterministic without jitter`() {
        val policy = ReconnectPolicy(maxDelayMillis = 30_000, jitterRatio = 0.0) { 0.5 }
        assertEquals(1_000, policy.delayMillis(0))
        assertEquals(2_000, policy.delayMillis(1))
        assertEquals(30_000, policy.delayMillis(20))
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `when websocket fails while online and rest sync succeeds state stays connected`() = runTest {
        val sessionProvider = object : ChatSessionProvider {
            override val account: StateFlow<ChatAccount?> = MutableStateFlow(
                ChatAccount("acc-1", "token-1", "dev-1"),
            )
        }
        val failingWs = object : ChatWebSocketFactory {
            override suspend fun connect(url: String, headers: Map<String, String>): ChatSocket {
                throw IOException("ws unreachable")
            }
        }
        var fakeClockMs = 1_000L
        val coordinator = ChatRealtimeCoordinator(
            scope = backgroundScope,
            sessionProvider = sessionProvider,
            socketFactory = failingWs,
            internalBaseUrl = "https://api.example.com",
            reconnectPolicy = ReconnectPolicy(jitterRatio = 0.0) { 0.5 },
            networkMonitor = AssumeOnlineNetworkMonitor,
            clockMs = { fakeClockMs },
        )
        coordinator.setSyncCheckHandler { true }
        coordinator.setForeground(true)
        coordinator.start()
        runCurrent()

        assertEquals(RealtimeConnectionState.CONNECTED, coordinator.state.value)

        // Advance past the 15s fallback retry interval; state must remain CONNECTED while REST sync works.
        fakeClockMs += 15_000L
        advanceTimeBy(15_000L)
        runCurrent()
        assertEquals(RealtimeConnectionState.CONNECTED, coordinator.state.value)

        coordinator.stop()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `state becomes reconnecting after two consecutive poll failures and recovers on notifyRestReachable`() = runTest {
        val sessionProvider = object : ChatSessionProvider {
            override val account: StateFlow<ChatAccount?> = MutableStateFlow(
                ChatAccount("acc-1", "token-1", "dev-1"),
            )
        }
        val failingWs = object : ChatWebSocketFactory {
            override suspend fun connect(url: String, headers: Map<String, String>): ChatSocket {
                throw IOException("ws unreachable")
            }
        }
        var fakeClockMs = 1_000L
        var syncShouldSucceed = true
        val coordinator = ChatRealtimeCoordinator(
            scope = backgroundScope,
            sessionProvider = sessionProvider,
            socketFactory = failingWs,
            internalBaseUrl = "https://api.example.com",
            reconnectPolicy = ReconnectPolicy(jitterRatio = 0.0) { 0.5 },
            networkMonitor = AssumeOnlineNetworkMonitor,
            clockMs = { fakeClockMs },
        )
        coordinator.setSyncCheckHandler { syncShouldSucceed }
        coordinator.setForeground(true)
        coordinator.start()
        runCurrent()
        assertEquals(RealtimeConnectionState.CONNECTED, coordinator.state.value)

        // Single poll failure should NOT flash RECONNECTING yet.
        syncShouldSucceed = false
        fakeClockMs += 3_000L
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(RealtimeConnectionState.CONNECTED, coordinator.state.value)

        // Second consecutive poll failure transitions to RECONNECTING.
        fakeClockMs += 3_000L
        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(RealtimeConnectionState.RECONNECTING, coordinator.state.value)

        // Any successful REST action immediately restores CONNECTED.
        coordinator.notifyRestReachable()
        assertEquals(RealtimeConnectionState.CONNECTED, coordinator.state.value)

        coordinator.stop()
    }

    @Test
    fun `session terminated coalesces target session and device ids from envelope and data`() {
        val fromEnvelope = RealtimeEventParser.parse(
            """{"type":"session_terminated","event_id":"st-1","target_session_id":"sess-env","target_device_id":"dev-env","data":{"session_id":"sess-data","device_id":"dev-data"}}""",
        ) as RealtimeEvent.SessionTerminated
        assertEquals("sess-env", fromEnvelope.sessionId)
        assertEquals("dev-env", fromEnvelope.deviceId)

        val fromTargetData = RealtimeEventParser.parse(
            """{"type":"force_logout","event_id":"st-2","data":{"target_session_id":"sess-t","target_device_id":"dev-t"}}""",
        ) as RealtimeEvent.SessionTerminated
        assertEquals("sess-t", fromTargetData.sessionId)
        assertEquals("dev-t", fromTargetData.deviceId)

        val fromLegacyData = RealtimeEventParser.parse(
            """{"type":"session_terminated","event_id":"st-3","data":{"session_id":"sess-l","device_id":"dev-l"}}""",
        ) as RealtimeEvent.SessionTerminated
        assertEquals("sess-l", fromLegacyData.sessionId)
        assertEquals("dev-l", fromLegacyData.deviceId)
    }

    @Test
    fun `kicked event parses as ConnectionEvicted distinct from SessionTerminated`() {
        val event = RealtimeEventParser.parse(
            """{"type":"kicked","event_id":"k-1","data":{"reason":"duplicate_connection"}}""",
        )
        assertTrue(event is RealtimeEvent.ConnectionEvicted)
        val evicted = event as RealtimeEvent.ConnectionEvicted
        assertEquals("k-1", evicted.eventId)
        assertEquals("duplicate_connection", evicted.reason)
    }

    @Test
    fun `group join request event and message updated is_pinned parse cleanly`() {
        val joinReq = RealtimeEventParser.parse(
            """{"type":"group_join_request","event_id":"gj-1","conversation_id":"grp-9","data":{"user_id":"u-42","status":"pending"}}""",
        ) as RealtimeEvent.GroupJoinRequest
        assertEquals("gj-1", joinReq.eventId)
        assertEquals("grp-9", joinReq.conversationId)
        assertEquals("u-42", joinReq.userId)
        assertEquals("pending", joinReq.status)

        val pinned = RealtimeEventParser.parse(
            """{"type":"message_updated","event_id":"mu-1","conversation_id":"c1","data":{"id":"m1","conversation_id":"c1","sender_id":"u2","message_type":"text","content":"hi","created_at":"2026-08-06T00:00:00Z","is_pinned":true}}""",
        ) as RealtimeEvent.MessageUpdated
        assertTrue(pinned.message.isPinned)
    }

    @Test
    fun `close codes 4002 and 4001 map to ConnectionEvicted and SessionTerminated respectively`() {
        val factory = OkHttpChatWebSocketFactory(
            callFactory = ir.coffevista.vista_native.core.network.PolicyAwareInternalCallFactory(
                environment = ir.coffevista.vista_native.core.network.AppEnvironment(
                    name = ir.coffevista.vista_native.core.network.EnvironmentName.BETA,
                    internalBaseUrl = "https://api.coffevista.ir/",
                    debugBuild = true,
                ),
                policyStore = ir.coffevista.vista_native.core.network.TlsPolicyStore(),
                evaluator = ir.coffevista.vista_native.core.network.TlsPolicyEvaluator(
                    ir.coffevista.vista_native.core.common.EpochClock { 1_800_000_000L },
                ),
                reporter = ir.coffevista.vista_native.core.network.TlsFailureReporter { },
                authorizationInterceptor = ir.coffevista.vista_native.core.network.InternalAuthorizationInterceptor(
                    environment = ir.coffevista.vista_native.core.network.AppEnvironment(
                        name = ir.coffevista.vista_native.core.network.EnvironmentName.BETA,
                        internalBaseUrl = "https://api.coffevista.ir/",
                        debugBuild = true,
                    ),
                    accessTokenProvider = ir.coffevista.vista_native.core.common.AccessTokenProvider { null },
                ),
            ),
        )

        val evictedRaw = factory.syntheticEventForCloseCode(4002, "replaced")!!
        assertTrue(RealtimeEventParser.parse(evictedRaw) is RealtimeEvent.ConnectionEvicted)

        val revokedRaw = factory.syntheticEventForCloseCode(4001, "revoked")!!
        assertTrue(RealtimeEventParser.parse(revokedRaw) is RealtimeEvent.SessionTerminated)

        assertNull(factory.syntheticEventForCloseCode(1000, "normal"))
    }

    @Test
    fun `connectWithSseFallback rethrows CancellationException without calling SSE fallback`() = runTest {
        val factory = OkHttpChatWebSocketFactory(
            callFactory = ir.coffevista.vista_native.core.network.PolicyAwareInternalCallFactory(
                environment = ir.coffevista.vista_native.core.network.AppEnvironment(
                    name = ir.coffevista.vista_native.core.network.EnvironmentName.BETA,
                    internalBaseUrl = "https://api.coffevista.ir/",
                    debugBuild = true,
                ),
                policyStore = ir.coffevista.vista_native.core.network.TlsPolicyStore(),
                evaluator = ir.coffevista.vista_native.core.network.TlsPolicyEvaluator(
                    ir.coffevista.vista_native.core.common.EpochClock { 1_800_000_000L },
                ),
                reporter = ir.coffevista.vista_native.core.network.TlsFailureReporter { },
                authorizationInterceptor = ir.coffevista.vista_native.core.network.InternalAuthorizationInterceptor(
                    environment = ir.coffevista.vista_native.core.network.AppEnvironment(
                        name = ir.coffevista.vista_native.core.network.EnvironmentName.BETA,
                        internalBaseUrl = "https://api.coffevista.ir/",
                        debugBuild = true,
                    ),
                    accessTokenProvider = ir.coffevista.vista_native.core.common.AccessTokenProvider { null },
                ),
            ),
        )
        var fallbackCalled = false
        var threwCancellation = false
        try {
            factory.connectWithSseFallback(
                primary = { throw kotlinx.coroutines.CancellationException("cancelled") },
                fallback = {
                    fallbackCalled = true
                    error("fallback must not be called on cancellation")
                },
            )
        } catch (_: kotlinx.coroutines.CancellationException) {
            threwCancellation = true
        }
        assertTrue(threwCancellation)
        assertTrue(!fallbackCalled)
    }
}
