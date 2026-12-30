package ir.coffevista.vista_native.features.chat.data.realtime

import android.util.Log
import ir.coffevista.vista_native.features.chat.data.remote.ConversationDto
import ir.coffevista.vista_native.features.chat.data.remote.MessageDto
import ir.coffevista.vista_native.features.chat.data.remote.ReactionUpdateDto
import ir.coffevista.vista_native.features.chat.data.mapper.epochMillisOrNull
import ir.coffevista.vista_native.features.chat.domain.model.ReadReceipt
import ir.coffevista.vista_native.features.chat.domain.model.RealtimeConnectionState
import ir.coffevista.vista_native.features.chat.domain.model.TypingState
import ir.coffevista.vista_native.features.chat.domain.repository.ChatAccount
import ir.coffevista.vista_native.features.chat.domain.repository.ChatSessionProvider
import kotlin.math.min
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import ir.coffevista.vista_native.core.network.NetworkMonitor
import ir.coffevista.vista_native.core.network.NetworkState
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import ir.coffevista.vista_native.core.network.PolicyAwareInternalCallFactory

sealed interface RealtimeEvent {
    val eventId: String?
    val conversationId: String?

    data class NewMessage(
        override val eventId: String?,
        override val conversationId: String?,
        val message: MessageDto,
    ) : RealtimeEvent

    data class MessageUpdated(
        override val eventId: String?,
        override val conversationId: String?,
        val message: MessageDto,
    ) : RealtimeEvent

    data class MessageDeleted(
        override val eventId: String?,
        override val conversationId: String?,
        val messageId: String,
    ) : RealtimeEvent

    data class ConversationUpdated(
        override val eventId: String?,
        override val conversationId: String?,
        val conversation: ConversationDto,
    ) : RealtimeEvent

    data class ConversationCleared(
        override val eventId: String?,
        override val conversationId: String?,
    ) : RealtimeEvent

    data class Typing(
        override val eventId: String?,
        override val conversationId: String?,
        val state: TypingState,
    ) : RealtimeEvent

    data class Read(
        override val eventId: String?,
        override val conversationId: String?,
        val receipt: ReadReceipt,
    ) : RealtimeEvent

    data class ReactionUpdated(
        override val eventId: String?,
        override val conversationId: String?,
        val update: ReactionUpdateDto,
    ) : RealtimeEvent

    data class Connected(override val eventId: String? = null) : RealtimeEvent {
        override val conversationId: String? = null
    }

    data class SessionTerminated(
        override val eventId: String? = null,
        val sessionId: String? = null,
        val deviceId: String? = null,
        val fromCloseFrame: Boolean = false,
    ) : RealtimeEvent {
        override val conversationId: String? = null
    }

    data class ConnectionEvicted(
        override val eventId: String? = null,
        val reason: String? = null,
    ) : RealtimeEvent {
        override val conversationId: String? = null
    }

    data class GroupJoinRequest(
        override val eventId: String?,
        override val conversationId: String?,
        val userId: String?,
        val status: String?,
    ) : RealtimeEvent

    data class GroupKeyRotate(
        override val eventId: String?,
        override val conversationId: String?,
        val departedUserId: String? = null,
        val reason: String? = null,
    ) : RealtimeEvent

    data class SystemControlUpdated(
        override val eventId: String? = null,
        val event: String? = null,
        val maintenance: Boolean? = null,
        val version: Long? = null,
    ) : RealtimeEvent {
        override val conversationId: String? = null
    }

    data class Unknown(
        val type: String,
        override val eventId: String?,
        override val conversationId: String?,
    ) : RealtimeEvent
}

@Serializable
private data class EnvelopeDto(
    val type: String,
    val event_id: String? = null,
    val conversation_id: String? = null,
    val target_session_id: String? = null,
    val target_device_id: String? = null,
    val occurred_at: String? = null,
    val data: JsonElement? = null,
)

object RealtimeEventParser {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    fun parse(payload: String): RealtimeEvent? = runCatching {
        val envelope = json.decodeFromString<EnvelopeDto>(payload)
        val data = envelope.data?.jsonObject ?: JsonObject(emptyMap())
        val conversationId = envelope.conversation_id ?: data.string("conversation_id")
        when (envelope.type) {
            "connected" -> RealtimeEvent.Connected(envelope.event_id)
            "new_message" -> RealtimeEvent.NewMessage(
                envelope.event_id,
                conversationId,
                json.decodeFromJsonElement(data),
            )
            "message_updated" -> RealtimeEvent.MessageUpdated(
                envelope.event_id,
                conversationId,
                json.decodeFromJsonElement(data),
            )
            "message_deleted" -> data.string("message_id")?.let {
                RealtimeEvent.MessageDeleted(envelope.event_id, conversationId, it)
            } ?: RealtimeEvent.Unknown(envelope.type, envelope.event_id, conversationId)
            "conversation_updated", "CONVERSATION_UPDATED" -> {
                val conversation = runCatching {
                    json.decodeFromJsonElement<ConversationDto>(data)
                }.getOrNull() ?: ConversationDto(
                    id = conversationId ?: data.string("id").orEmpty(),
                    status = data.string("status"),
                    requestStatus = data.string("request_status") ?: data.string("status"),
                    initiatorUserId = data.string("initiator_user_id"),
                    canSendMessage = if (data.string("status")?.equals("accepted", ignoreCase = true) == true) true else null,
                )
                RealtimeEvent.ConversationUpdated(
                    envelope.event_id,
                    conversationId ?: conversation.id,
                    conversation,
                )
            }
            "conversation_cleared" -> RealtimeEvent.ConversationCleared(envelope.event_id, conversationId)
            "typing" -> {
                val userId = data.string("user_id") ?: return null
                RealtimeEvent.Typing(
                    envelope.event_id,
                    conversationId,
                    TypingState(
                        conversationId = conversationId.orEmpty(),
                        userId = userId,
                        isTyping = data.string("is_typing")?.toBooleanStrictOrNull() ?: true,
                        occurredAtEpochMillis = envelope.occurred_at.toEpochMillisOrNow(),
                    ),
                )
            }
            "read_receipt" -> {
                val userId = data.string("user_id") ?: return null
                RealtimeEvent.Read(
                    envelope.event_id,
                    conversationId,
                    ReadReceipt(
                        conversationId = conversationId.orEmpty(),
                        userId = userId,
                        readAtEpochMillis = data.string("read_at").toEpochMillisOrNow(),
                    ),
                )
            }
            "reaction_updated" -> {
                val parsed = json.decodeFromJsonElement<ReactionUpdateDto>(data)
                val resolvedMessageId = parsed.messageId.ifBlank { data.string("message_id").orEmpty() }
                if (resolvedMessageId.isBlank()) {
                    RealtimeEvent.Unknown(envelope.type, envelope.event_id, conversationId)
                } else {
                    val resolvedConvId = conversationId ?: parsed.conversationId.takeIf(String::isNotBlank)
                    RealtimeEvent.ReactionUpdated(
                        envelope.event_id,
                        resolvedConvId,
                        parsed.copy(
                            messageId = resolvedMessageId,
                            conversationId = resolvedConvId.orEmpty(),
                        ),
                    )
                }
            }
            "session_terminated", "force_logout" -> RealtimeEvent.SessionTerminated(
                eventId = envelope.event_id,
                sessionId = envelope.target_session_id
                    ?: data.string("target_session_id")
                    ?: data.string("session_id"),
                deviceId = envelope.target_device_id
                    ?: data.string("target_device_id")
                    ?: data.string("device_id"),
                fromCloseFrame = data.string("from_close_frame") == "true" ||
                    (data["from_close_frame"] as? kotlinx.serialization.json.JsonPrimitive)?.content == "true",
            )
            "kicked" -> RealtimeEvent.ConnectionEvicted(
                eventId = envelope.event_id,
                reason = data.string("reason"),
            )
            "group_join_request" -> RealtimeEvent.GroupJoinRequest(
                eventId = envelope.event_id,
                conversationId = conversationId ?: data.string("conversation_id"),
                userId = data.string("user_id"),
                status = data.string("status"),
            )
            "group_key_rotate" -> RealtimeEvent.GroupKeyRotate(
                eventId = envelope.event_id,
                conversationId = conversationId ?: data.string("conversation_id"),
                departedUserId = data.string("departed_user_id"),
                reason = data.string("reason"),
            )
            "system_control_updated" -> RealtimeEvent.SystemControlUpdated(
                eventId = envelope.event_id,
                event = data.string("event"),
                maintenance = data.string("maintenance")?.toBooleanStrictOrNull(),
                version = data.string("version")?.toLongOrNull(),
            )
            else -> RealtimeEvent.Unknown(envelope.type, envelope.event_id, conversationId)
        }
    }.getOrNull()

    private fun JsonObject.string(key: String): String? {
        val element = get(key) ?: return null
        if (element is kotlinx.serialization.json.JsonNull) return null
        if (element is kotlinx.serialization.json.JsonPrimitive) {
            return if (element.isString) element.content else element.content.takeIf { it != "null" }
        }
        return element.toString().trim('"').takeIf { it != "null" }
    }
    private fun String?.toEpochMillisOrNow(): Long =
        epochMillisOrNull() ?: System.currentTimeMillis()
}

class RealtimeEventDeduplicator(private val capacity: Int = 1024) {
    private val order = ArrayDeque<String>()
    private val seen = HashSet<String>()

    @Synchronized
    fun accept(eventId: String?): Boolean {
        if (eventId.isNullOrBlank()) return true
        if (!seen.add(eventId)) return false
        order.addLast(eventId)
        while (order.size > capacity) seen.remove(order.removeFirst())
        return true
    }
}

class ReconnectPolicy(
    private val maxDelayMillis: Long = 30_000,
    private val jitterRatio: Double = 0.2,
    private val random: () -> Double = { Random.nextDouble() },
) {
    fun delayMillis(attempt: Int): Long {
        val exponent = 1L shl min(attempt.coerceAtLeast(0), 5)
        val base = min(maxDelayMillis, exponent * 1_000L)
        val multiplier = 1.0 + ((random() * 2.0 - 1.0) * jitterRatio)
        return (base * multiplier).toLong().coerceIn(1_000L, maxDelayMillis)
    }
}

interface ChatSocket {
    val incoming: Flow<String>
    suspend fun send(text: String): Boolean = false
    suspend fun close()
}

interface ChatWebSocketFactory {
    suspend fun connect(url: String, headers: Map<String, String>): ChatSocket
}

internal class ChatSocketOpenException(
    val statusCode: Int?,
    cause: Throwable,
) : IOException("Chat WebSocket handshake failed", cause)

/** The caller must provide the same TLS-policy-aware client used for internal APIs. */
class OkHttpChatWebSocketFactory(
    private val callFactory: PolicyAwareInternalCallFactory,
) : ChatWebSocketFactory {
    override suspend fun connect(url: String, headers: Map<String, String>): ChatSocket {
        // Strip Sec-WebSocket-Protocol from raw websocket headers if present because
        // sending full JWTs as protocol tokens violates token syntax and triggers 502 on Nginx.
        val cleanHeaders = headers.filterKeys { !it.equals("Sec-WebSocket-Protocol", ignoreCase = true) }

        return connectWithSseFallback(
            primary = { connectWebSocket(url, cleanHeaders) },
            fallback = { connectSse(url, headers) },
        )
    }

    internal suspend fun connectWithSseFallback(
        primary: suspend () -> ChatSocket,
        fallback: suspend () -> ChatSocket,
    ): ChatSocket {
        val firstError = try {
            return primary()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (t: Throwable) {
            if (t is ChatSocketOpenException && t.statusCode == 401) {
                throw t
            }
            t
        }

        // 2. Fall back to SSE stream: /v1/chat/stream
        runCatching {
            Log.w(
                "VistaChatRealtime",
                "WebSocket connection failed (${firstError.javaClass.simpleName}), falling back to SSE stream...",
            )
        }
        return fallback()
    }

    internal fun syntheticEventForCloseCode(code: Int, reason: String): String? = when (code) {
        WS_CLOSE_CODE_KICKED -> buildJsonObject {
            put("type", "kicked")
            put("data", buildJsonObject { put("reason", reason.ifBlank { "ws_close_4002" }) })
        }.toString()
        WS_CLOSE_CODE_SESSION_REVOKED -> buildJsonObject {
            put("type", "session_terminated")
            put("data", buildJsonObject {
                put("reason", reason.ifBlank { "ws_close_4001" })
                put("from_close_frame", true)
            })
        }.toString()
        else -> null
    }

    private suspend fun connectWebSocket(url: String, headers: Map<String, String>): ChatSocket {
        val opened = CompletableDeferred<Unit>()
        val channel = Channel<String>(capacity = Channel.BUFFERED)
        lateinit var socket: WebSocket
        val request = Request.Builder().url(url).apply {
            headers.forEach { (name, value) -> header(name, value) }
        }.build()
        val closeEventEmitted = AtomicBoolean(false)
        socket = callFactory.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                opened.complete(Unit)
            }
            override fun onMessage(webSocket: WebSocket, text: String) { channel.trySend(text) }
            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                if (closeEventEmitted.compareAndSet(false, true)) {
                    syntheticEventForCloseCode(code, reason)?.let { channel.trySend(it) }
                }
                webSocket.close(code, reason)
            }
            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (closeEventEmitted.compareAndSet(false, true)) {
                    syntheticEventForCloseCode(code, reason)?.let { channel.trySend(it) }
                }
                channel.close()
            }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                if (!opened.isCompleted) {
                    opened.completeExceptionally(ChatSocketOpenException(response?.code, t))
                }
                channel.close(t)
            }
        })
        try {
            opened.await()
        } catch (cancelled: CancellationException) {
            socket.cancel()
            channel.close()
            throw cancelled
        }
        return object : ChatSocket {
            override val incoming: Flow<String> = channel.receiveAsFlow()
            override suspend fun send(text: String): Boolean = socket.send(text)
            override suspend fun close() {
                socket.close(1000, null)
                channel.close()
            }
        }
    }

    private suspend fun connectSse(url: String, headers: Map<String, String>): ChatSocket {
        val authHeader = headers["Authorization"] ?: headers["authorization"]
        val token = authHeader?.removePrefix("Bearer ")?.removePrefix("bearer ")?.trim().orEmpty()
        val sseUrl = url
            .replace("/v1/chat/ws", "/v1/chat/stream")
            .replaceFirst("wss://", "https://")
            .replaceFirst("ws://", "http://")
        val opened = CompletableDeferred<Unit>()
        val channel = Channel<String>(capacity = Channel.BUFFERED)
        val request = Request.Builder()
            .url(sseUrl)
            .apply {
                headers.forEach { (name, value) ->
                    // Exclude Sec-WebSocket-* headers for SSE
                    if (!name.startsWith("Sec-WebSocket", ignoreCase = true)) {
                        header(name, value)
                    }
                }
                if (token.isNotEmpty()) {
                    header("Authorization", "Bearer $token")
                }
                header("Accept", "text/event-stream")
                header("Cache-Control", "no-cache")
            }
            .build()

        val call = callFactory.newStreamCall(request)
        val parentJob = currentCoroutineContext()[Job]
        val sseJob = SupervisorJob(parentJob)
        val sseScope = CoroutineScope(Dispatchers.IO + sseJob)
        val job = sseScope.launch {
            try {
                val response = call.execute()
                if (!response.isSuccessful) {
                    val code = response.code
                    if (!opened.isCompleted) {
                        opened.completeExceptionally(ChatSocketOpenException(code, IOException("SSE HTTP $code")))
                    }
                    response.close()
                    channel.close(IOException("SSE HTTP $code"))
                    return@launch
                }
                opened.complete(Unit)
                response.body?.source()?.use { source ->
                    while (!source.exhausted() && isActive) {
                        val line = source.readUtf8Line() ?: break
                        val trimmed = line.trim()
                        if (trimmed.startsWith("data:")) {
                            val data = trimmed.removePrefix("data:").trim()
                            if (data.isNotBlank()) {
                                channel.trySend(data)
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                if (!opened.isCompleted) {
                    opened.completeExceptionally(cancelled)
                }
                throw cancelled
            } catch (t: Throwable) {
                if (!opened.isCompleted) {
                    opened.completeExceptionally(ChatSocketOpenException(null, t))
                }
                channel.close(t)
            } finally {
                call.cancel()
                channel.close()
                sseJob.cancel()
            }
        }
        try {
            opened.await()
        } catch (cancelled: CancellationException) {
            job.cancel()
            sseJob.cancel()
            call.cancel()
            channel.close()
            throw cancelled
        }
        return object : ChatSocket {
            override val incoming: Flow<String> = channel.receiveAsFlow()
            override suspend fun close() {
                job.cancel()
                sseJob.cancel()
                call.cancel()
                channel.close()
            }
        }
    }

    companion object {
        const val WS_CLOSE_CODE_SESSION_REVOKED = 4001
        const val WS_CLOSE_CODE_KICKED = 4002
    }
}

class ChatRealtimeCoordinator(
    private val scope: CoroutineScope,
    private val sessionProvider: ChatSessionProvider,
    private val socketFactory: ChatWebSocketFactory,
    private val internalBaseUrl: String,
    private val reconnectPolicy: ReconnectPolicy = ReconnectPolicy(),
    private val networkMonitor: NetworkMonitor? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() },
) {
    private val foreground = MutableStateFlow(false)
    private val mutableState = MutableStateFlow(RealtimeConnectionState.DISCONNECTED)
    private val mutableEvents = MutableSharedFlow<RealtimeEvent>(extraBufferCapacity = 64)
    private val wakeUpTrigger = Channel<Unit>(Channel.CONFLATED)
    private var runner: Job? = null
    private var networkMonitorJob: Job? = null
    @Volatile
    private var activeSocket: ChatSocket? = null
    private var syncHandler: (suspend () -> Unit)? = null
    private var syncCheckHandler: (suspend () -> Boolean)? = null
    private var presenceHandler: (suspend (Boolean) -> Unit)? = null
    private var pollingJob: Job? = null
    private var presenceJob: Job? = null
    @Volatile
    private var lastRestReachableAtMs: Long = 0L
    @Volatile
    private var isInFallbackPolling: Boolean = false
    private var consecutivePollFailures: Int = 0

    val state: StateFlow<RealtimeConnectionState> = mutableState.asStateFlow()
    val events = mutableEvents.asSharedFlow()

    fun setSyncHandler(handler: suspend () -> Unit) {
        syncHandler = handler
        syncCheckHandler = null
    }

    fun setSyncCheckHandler(handler: suspend () -> Boolean) {
        syncCheckHandler = handler
        syncHandler = { handler() }
    }

    fun notifyRestReachable() {
        lastRestReachableAtMs = clockMs()
        consecutivePollFailures = 0
        if (foreground.value &&
            sessionProvider.account.value != null &&
            networkMonitor?.currentState() != NetworkState.OFFLINE
        ) {
            val current = mutableState.value
            if (current == RealtimeConnectionState.CONNECTING ||
                current == RealtimeConnectionState.AUTHENTICATING ||
                current == RealtimeConnectionState.RECONNECTING ||
                isInFallbackPolling
            ) {
                mutableState.value = RealtimeConnectionState.CONNECTED
            }
        }
    }

    fun setPresenceHandler(handler: suspend (Boolean) -> Unit) {
        presenceHandler = handler
    }

    suspend fun sendTyping(conversationId: String): Boolean {
        val cleanId = conversationId.trim()
        if (cleanId.isEmpty()) return false
        val payload = org.json.JSONObject()
            .put("type", "typing")
            .put("conversation_id", cleanId)
            .put("is_typing", true)
            .toString()
        return activeSocket?.send(payload) ?: false
    }

    fun start() {
        if (runner?.isActive == true) return
        if (networkMonitor != null) {
            networkMonitorJob?.cancel()
            networkMonitorJob = scope.launch {
                networkMonitor.state.collect { netState ->
                    if (netState == NetworkState.OFFLINE) {
                        mutableState.value = RealtimeConnectionState.DISCONNECTED
                        stopPolling()
                    } else if (netState == NetworkState.ONLINE) {
                        wakeUpTrigger.trySend(Unit)
                    }
                }
            }
        }
        runner = scope.launch {
            combine(sessionProvider.account, foreground) { account, active -> account to active }
                .collectLatest { (account, active) ->
                    when {
                        account == null -> {
                            stopPolling()
                            mutableState.value = RealtimeConnectionState.DISCONNECTED
                        }
                        !active -> {
                            mutableState.value = RealtimeConnectionState.PAUSED
                        }
                        else -> {
                            connectionLoop(account)
                        }
                    }
                }
        }
    }

    suspend fun setForeground(active: Boolean) {
        foreground.emit(active)
        presenceJob?.cancel()
        if (active) {
            presenceJob = scope.launch {
                while (isActive && foreground.value) {
                    if (sessionProvider.account.value != null && networkMonitor?.currentState() != NetworkState.OFFLINE) {
                        runCatching { presenceHandler?.invoke(true) }
                    }
                    delay(25_000L)
                }
            }
            if (sessionProvider.account.value != null && networkMonitor?.currentState() != NetworkState.OFFLINE) {
                scope.launch {
                    runSyncCheck()
                }
            }
        } else {
            scope.launch {
                if (sessionProvider.account.value != null && networkMonitor?.currentState() != NetworkState.OFFLINE) {
                    runCatching { presenceHandler?.invoke(false) }
                }
            }
        }
    }

    suspend fun stop() {
        runner?.cancel()
        runner = null
        networkMonitorJob?.cancel()
        networkMonitorJob = null
        stopPolling()
        lastRestReachableAtMs = 0L
        presenceJob?.cancel()
        presenceJob = null
        activeSocket?.close()
        activeSocket = null
        mutableState.value = RealtimeConnectionState.DISCONNECTED
    }

    private suspend fun runSyncCheck(): Boolean {
        val checker = syncCheckHandler
        if (checker != null) {
            val ok = runCatching { checker() }.getOrDefault(false)
            if (ok) {
                consecutivePollFailures = 0
                lastRestReachableAtMs = clockMs()
                if (foreground.value &&
                    sessionProvider.account.value != null &&
                    networkMonitor?.currentState() != NetworkState.OFFLINE
                ) {
                    mutableState.value = RealtimeConnectionState.CONNECTED
                }
            } else {
                consecutivePollFailures++
                if (consecutivePollFailures >= 2 &&
                    foreground.value &&
                    sessionProvider.account.value != null &&
                    networkMonitor?.currentState() != NetworkState.OFFLINE
                ) {
                    mutableState.value = RealtimeConnectionState.RECONNECTING
                }
            }
            return ok
        }
        val legacy = syncHandler ?: return false
        return runCatching {
            legacy()
            true
        }.getOrDefault(false)
    }

    private fun startPolling(skipImmediate: Boolean = false) {
        if (pollingJob?.isActive == true) return
        isInFallbackPolling = true
        pollingJob = scope.launch {
            // Immediate sync when entering polling fallback mode unless caller already checked
            if (!skipImmediate) {
                runSyncCheck()
            }
            while (isActive) {
                delay(3_000L) // Poll every 3 seconds while in foreground for rapid real-time updates
                if (foreground.value &&
                    sessionProvider.account.value != null &&
                    networkMonitor?.currentState() != NetworkState.OFFLINE
                ) {
                    runSyncCheck()
                }
            }
        }
    }

    private fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
        isInFallbackPolling = false
        consecutivePollFailures = 0
    }

    private suspend fun connectionLoop(account: ChatAccount) {
        val deduplicator = RealtimeEventDeduplicator()
        var attempt = 0
        var isFallbackPolling = false

        while (true) {
            var refreshedSession = false
            try {
                if (networkMonitor?.currentState() == NetworkState.OFFLINE) {
                    mutableState.value = RealtimeConnectionState.DISCONNECTED
                    networkMonitor.state.first { it == NetworkState.ONLINE }
                }
                val currentAccount = sessionProvider.account.value ?: return
                val restRecentlyOk = lastRestReachableAtMs > 0L && (clockMs() - lastRestReachableAtMs) < 30_000L
                if (!isFallbackPolling && !restRecentlyOk) {
                    mutableState.value = if (attempt == 0) {
                        RealtimeConnectionState.CONNECTING
                    } else {
                        RealtimeConnectionState.RECONNECTING
                    }
                    mutableState.value = RealtimeConnectionState.AUTHENTICATING
                }
                val socket = socketFactory.connect(
                    url = internalBaseUrl.toChatWebSocketUrl(),
                    headers = currentAccount.realtimeHeaders(),
                )
                stopPolling()
                isFallbackPolling = false
                activeSocket = socket
                mutableState.value = RealtimeConnectionState.CONNECTED
                attempt = 0
                var evicted = false
                socket.incoming.collect { payload ->
                    val event = RealtimeEventParser.parse(payload) ?: return@collect
                    if (deduplicator.accept(event.eventId)) mutableEvents.emit(event)
                    if (event is RealtimeEvent.ConnectionEvicted) {
                        evicted = true
                        stopPolling()
                        mutableState.value = RealtimeConnectionState.DISCONNECTED
                        socket.close()
                    }
                }
                if (evicted) {
                    return
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Throwable) {
                runCatching {
                    Log.w(
                        "VistaChatRealtime",
                        "Realtime stream failure (${failure.javaClass.simpleName}: ${failure.message}), checking fallback...",
                    )
                }
                if (failure is ChatSocketOpenException && failure.statusCode == 401) {
                    refreshedSession = sessionProvider.refresh()
                }
                if (sessionProvider.account.value == null) {
                    stopPolling()
                    isFallbackPolling = false
                    mutableState.value = RealtimeConnectionState.FAILED
                } else {
                    val isOffline = networkMonitor?.currentState() == NetworkState.OFFLINE
                    if (isOffline) {
                        mutableState.value = RealtimeConnectionState.DISCONNECTED
                        stopPolling()
                    } else if (syncCheckHandler != null) {
                        val syncOk = runSyncCheck()
                        if (!syncOk && (consecutivePollFailures >= 2 || lastRestReachableAtMs == 0L)) {
                            mutableState.value = RealtimeConnectionState.RECONNECTING
                        }
                        isFallbackPolling = true
                        startPolling(skipImmediate = true)
                    } else {
                        mutableState.value = RealtimeConnectionState.RECONNECTING
                        isFallbackPolling = true
                        startPolling(skipImmediate = false)
                    }
                }
            } finally {
                activeSocket?.close()
                activeSocket = null
            }
            if (refreshedSession) {
                attempt = 0
                continue
            }
            val delayMs = if (isFallbackPolling) {
                // In fallback polling mode, retry websocket in the background every 15s
                15_000L
            } else {
                reconnectPolicy.delayMillis(attempt++)
            }
            withTimeoutOrNull(delayMs) {
                wakeUpTrigger.receive()
            }
        }
    }

    private fun String.toChatWebSocketUrl(): String {
        val normalized = trimEnd('/')
            .replaceFirst("https://", "wss://")
            .replaceFirst("http://", "ws://")
        return "$normalized/v1/chat/ws"
    }
}

internal fun ChatAccount.realtimeHeaders(): Map<String, String> = buildMap {
    put("Authorization", "Bearer $accessToken")
    // Some reverse proxies drop Authorization during an HTTP Upgrade. The
    // backend deliberately accepts the same token as the second negotiated
    // WebSocket subprotocol, without exposing it in the URL.
    put("Sec-WebSocket-Protocol", "Authorization, $accessToken")
    put("X-Device-ID", deviceId)
    ir.coffevista.vista_native.core.common.SessionCredentialsProvider.current
        ?.currentSessionId()
        ?.takeIf(String::isNotBlank)
        ?.let { put("X-Session-ID", it) }
}
