package ir.coffevista.vista_native.core.network

import okhttp3.Authenticator
import okhttp3.Cache
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.net.Proxy
import java.security.KeyStore
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocketFactory
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

class PolicyAwareInternalCallFactory(
    @InternalEnvironment environment: AppEnvironment,
    private val policyStore: TlsPolicyStore,
    private val evaluator: TlsPolicyEvaluator,
    private val reporter: TlsFailureReporter,
    private val authorizationInterceptor: InternalAuthorizationInterceptor,
    private val authenticator: Authenticator? = null,
    private val httpCache: Cache? = null,
    private val deviceRecoveryInterceptor: Interceptor? = null,
) : Call.Factory {
    private val host = environment.internalBaseUrl.toHttpUrl().host
    private val lock = Any()

    // Dedicated Dispatchers & ConnectionPools isolate token refresh and long-lived
    // SSE/WebSocket streams from the REST dispatcher (fixes AND-01 deadlock and NEW-65 starvation).
    // Never shut these down during TLS policy rotation (ANDR-10).
    private val authDispatcher = Dispatcher()
    private val authConnectionPool = ConnectionPool(4, 5, TimeUnit.MINUTES)
    private val streamDispatcher = Dispatcher().apply {
        maxRequests = 64
        maxRequestsPerHost = 16
    }
    private val streamConnectionPool = ConnectionPool(4, 5, TimeUnit.MINUTES)

    @Volatile
    private var holder = buildHolder(policyStore.current().revision, generation = 1)

    /** Call.Factory bound exclusively to the isolated auth/refresh Dispatcher (no Authenticator). */
    val authCallFactory: Call.Factory = Call.Factory { request -> newAuthCall(request) }

    override fun newCall(request: Request): Call = currentHolder().client.newCall(request)

    /** Auth/refresh call executed on an independent Dispatcher with NO Authenticator. */
    fun newAuthCall(request: Request): Call = currentHolder().authClient.newCall(request)

    /** Keeps realtime traffic on the same rotating TLS-policy stack as REST, isolated on its own Dispatcher. */
    fun newWebSocket(request: Request, listener: WebSocketListener): WebSocket {
        val webSocketClient = currentHolder().streamClient.newBuilder()
            .pingInterval(20, TimeUnit.SECONDS)
            .writeTimeout(0, TimeUnit.MILLISECONDS)
            .build()
        return webSocketClient.newWebSocket(request, listener)
    }

    /** Streaming call (e.g. SSE) on the rotating TLS stack with its own Dispatcher and no call/read timeout. */
    fun newStreamCall(request: Request): Call = currentHolder().streamClient.newCall(request)

    internal fun currentGeneration(): Long = currentHolder().generation

    internal fun currentPingIntervalMillis(): Long = currentHolder().client.pingIntervalMillis.toLong()

    internal fun currentProxy(): Proxy? = currentHolder().client.proxy

    internal fun currentRestDispatcher(): Dispatcher = currentHolder().client.dispatcher

    internal fun currentAuthDispatcher(): Dispatcher = authDispatcher

    internal fun currentStreamDispatcher(): Dispatcher = streamDispatcher

    private fun currentHolder(): Holder {
        val revision = policyStore.current().revision
        val snapshot = holder
        if (snapshot.policyRevision == revision) return snapshot
        return synchronized(lock) {
            val current = holder
            if (current.policyRevision == revision) {
                current
            } else {
                val replacement = buildHolder(revision, current.generation + 1)
                holder = replacement
                // ANDR-10: Do NOT call dispatcher.executorService.shutdown() synchronously on rotation —
                // in-flight/queued calls would throw RejectedExecutionException.
                // Never cancel or shut down authDispatcher or streamDispatcher during rotation.
                current.client.dispatcher.cancelAll()
                current.client.connectionPool.evictAll()
                replacement
            }
        }
    }

    private fun buildHolder(policyRevision: Long, generation: Long): Holder {
        val tlsPair = buildTlsPair()

        val restBuilder = OkHttpClient.Builder()
            // Internal REST/realtime must not inherit a stale debugging proxy.
            .proxy(Proxy.NO_PROXY)
            .apply { if (httpCache != null) cache(httpCache) }
            .connectionPool(ConnectionPool(12, 5, TimeUnit.MINUTES))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(22, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val req = chain.request()
                val liveReq = if (req.url.encodedPath.startsWith("/v1/chat/")) {
                    req.newBuilder()
                        .header("Cache-Control", "no-cache, no-store")
                        .header("Pragma", "no-cache")
                        .build()
                } else {
                    req
                }
                chain.proceed(liveReq)
            }
            .addInterceptor(BoundedRetryInterceptor())
            .apply { if (deviceRecoveryInterceptor != null) addInterceptor(deviceRecoveryInterceptor) }
            .addInterceptor(authorizationInterceptor)
            .addInterceptor { chain ->
                val response = chain.proceed(chain.request())
                if (response.request.url.host == host) {
                    when (response.code) {
                        503 -> {
                            val raw = runCatching { response.peekBody(4096).string() }.getOrNull().orEmpty()
                            val parsed = BackendErrorParser.parse(raw)
                            if (parsed.code.equals("maintenance_mode", ignoreCase = true) ||
                                parsed.message.equals("maintenance_mode", ignoreCase = true)
                            ) {
                                SystemGateMonitor.reportMaintenance(true)
                            }
                        }
                        403 -> {
                            val raw = runCatching { response.peekBody(4096).string() }.getOrNull().orEmpty()
                            val parsed = BackendErrorParser.parse(raw)
                            val code = parsed.code?.lowercase()
                            if (code in setOf("banned", "account_banned", "account_suspended") ||
                                parsed.message.equals("banned", ignoreCase = true)
                            ) {
                                val reason = parsed.message?.takeIf { !it.equals("banned", ignoreCase = true) }
                                SystemGateMonitor.reportBanned(reason)
                            }
                        }
                    }
                }
                response
            }

        if (authenticator != null) {
            restBuilder.authenticator(authenticator)
        }

        // Auth/refresh client: independent Dispatcher + ConnectionPool, shared TLS policy + Proxy.NO_PROXY,
        // preserves X-Device-ID / X-Session-ID / X-Vista-Client / X-Platform headers, NO Authenticator.
        val authBuilder = OkHttpClient.Builder()
            .dispatcher(authDispatcher)
            .connectionPool(authConnectionPool)
            .proxy(Proxy.NO_PROXY)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(22, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(BoundedRetryInterceptor())
            .addInterceptor(authorizationInterceptor)
            .authenticator(Authenticator.NONE)

        // Stream/WebSocket client: independent Dispatcher + ConnectionPool so open SSE never starves REST.
        val streamBuilder = OkHttpClient.Builder()
            .dispatcher(streamDispatcher)
            .connectionPool(streamConnectionPool)
            .proxy(Proxy.NO_PROXY)
            .protocols(listOf(Protocol.HTTP_1_1))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.MILLISECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(authorizationInterceptor)
            .authenticator(Authenticator.NONE)

        if (tlsPair != null) {
            val (sslSocketFactory, policyTrustManager) = tlsPair
            restBuilder.sslSocketFactory(sslSocketFactory, policyTrustManager)
            authBuilder.sslSocketFactory(sslSocketFactory, policyTrustManager)
            streamBuilder.sslSocketFactory(sslSocketFactory, policyTrustManager)
        }

        return Holder(
            policyRevision = policyRevision,
            generation = generation,
            client = restBuilder.build(),
            authClient = authBuilder.build(),
            streamClient = streamBuilder.build(),
        )
    }

    private fun buildTlsPair(): Pair<SSLSocketFactory, PolicyTrustManager>? {
        // Until a verified policy enables monitoring or enforcement, use OkHttp's
        // platform TLS stack. Installing a custom SSLContext while policy is OFF
        // adds no pinning protection and can bypass Android's network-security
        // configuration on some emulator/device trust stores.
        if (policyStore.current().mode == TlsMode.OFF) {
            return null
        }

        val trustManager = platformTrustManager()
        val policyTrustManager = PolicyTrustManager(
            delegate = trustManager,
            host = host,
            policyStore = policyStore,
            evaluator = evaluator,
            reporter = reporter,
        )
        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, arrayOf(policyTrustManager), null)
        return sslContext.socketFactory to policyTrustManager
    }

    private fun platformTrustManager(): X509TrustManager {
        val factory = TrustManagerFactory.getInstance(
            TrustManagerFactory.getDefaultAlgorithm(),
        )
        factory.init(null as KeyStore?)
        return factory.trustManagers.filterIsInstance<X509TrustManager>().single()
    }

    private data class Holder(
        val policyRevision: Long,
        val generation: Long,
        val client: OkHttpClient,
        val authClient: OkHttpClient,
        val streamClient: OkHttpClient,
    )
}
