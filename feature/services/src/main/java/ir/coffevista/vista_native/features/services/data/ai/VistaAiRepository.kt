package ir.coffevista.vista_native.features.services.data.ai

import ir.coffevista.vista_native.core.network.PolicyTrustManager
import ir.coffevista.vista_native.core.network.TlsFailureReporter
import ir.coffevista.vista_native.core.network.TlsMode
import ir.coffevista.vista_native.core.network.TlsPolicyEvaluator
import ir.coffevista.vista_native.core.network.TlsPolicyStore
import ir.coffevista.vista_native.features.services.data.ServicesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Call
import okhttp3.Cookie
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.Proxy
import java.security.KeyStore
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

interface VistaAiRepository {
    suspend fun bootstrap(userId: String): Result<VistaAiBootstrapData>
    suspend fun refreshUsageAndPlan(userId: String): Result<Pair<VistaAiPlanStatus?, VistaAiUsage?>>
    suspend fun listConversations(userId: String): Result<List<VistaAiConversationSummary>>
    suspend fun getConversation(userId: String, conversationId: String): Result<VistaAiConversationDetail>
    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit>
    suspend fun sendFeedback(userId: String, messageId: String, rating: String): Result<Unit>
    suspend fun extractAttachment(
        userId: String,
        filename: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<VistaAiAttachment>

    fun streamChat(userId: String, request: VistaAiChatRequest): Flow<VistaAiStreamEvent>
    fun clearSessionForUser(userId: String? = null)
}

@Serializable
private data class SsoExchangeRequestBody(
    val ticket: String,
    @SerialName("client_id") val clientId: String = "vista-ai",
)

@Serializable
private data class FeedbackRequestBody(
    val rating: String,
)

private data class VistaAiUserTag(val userId: String)

private class PerUserInMemoryCookieStore {
    private val cookiesByUser = ConcurrentHashMap<String, ConcurrentHashMap<String, Cookie>>()

    fun saveFromResponse(userId: String, url: HttpUrl, cookies: List<Cookie>) {
        if (userId.isBlank() || cookies.isEmpty()) return
        val bucket = cookiesByUser.getOrPut(userId) { ConcurrentHashMap() }
        val now = System.currentTimeMillis()
        cookies.forEach { cookie ->
            if (cookie.expiresAt < now) {
                bucket.remove(cookie.name)
            } else {
                bucket[cookie.name] = cookie
            }
        }
    }

    fun cookieHeaderFor(userId: String, url: HttpUrl): String? {
        if (userId.isBlank()) return null
        val bucket = cookiesByUser[userId] ?: return null
        val now = System.currentTimeMillis()
        val matching = bucket.values.filter { it.expiresAt >= now && it.matches(url) }
        if (matching.isEmpty()) return null
        return matching.joinToString("; ") { "${it.name}=${it.value}" }
    }

    fun hasSessionCookie(userId: String): Boolean {
        val bucket = cookiesByUser[userId] ?: return false
        val cookie = bucket["vista_ai_access_token"] ?: return false
        return cookie.value.isNotBlank() && cookie.expiresAt >= System.currentTimeMillis()
    }

    fun clearUser(userId: String?) {
        if (userId == null) {
            cookiesByUser.clear()
        } else {
            cookiesByUser.remove(userId)
        }
    }
}

class DefaultVistaAiRepository(
    private val servicesRepository: ServicesRepository,
    private val tlsPolicyStore: TlsPolicyStore? = null,
    private val tlsPolicyEvaluator: TlsPolicyEvaluator? = null,
    private val tlsFailureReporter: TlsFailureReporter? = null,
) : VistaAiRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val baseHttpUrl: HttpUrl = VISTA_AI_WEB_URL.toHttpUrl()
    private val cookieStore = PerUserInMemoryCookieStore()
    private val authMutex = Mutex()
    private val clientLock = Any()

    private val perUserCookieInterceptor = Interceptor { chain ->
        val original = chain.request()
        val uid = original.tag(VistaAiUserTag::class.java)?.userId.orEmpty()
        val cookieHeader = cookieStore.cookieHeaderFor(uid, original.url)
        val req = if (!cookieHeader.isNullOrBlank()) {
            original.newBuilder().header("Cookie", cookieHeader).build()
        } else {
            original
        }
        val response = chain.proceed(req)
        if (uid.isNotBlank()) {
            val responseCookies = Cookie.parseAll(original.url, response.headers)
            if (responseCookies.isNotEmpty()) {
                cookieStore.saveFromResponse(uid, original.url, responseCookies)
            }
        }
        response
    }

    @Volatile
    private var clientHolder: Pair<Long, OkHttpClient> = buildClientHolder(tlsPolicyStore?.current()?.revision ?: 0L)

    private fun currentHttpClient(): OkHttpClient {
        val rev = tlsPolicyStore?.current()?.revision ?: 0L
        val snapshot = clientHolder
        if (snapshot.first == rev) return snapshot.second
        return synchronized(clientLock) {
            val cur = clientHolder
            if (cur.first == rev) {
                cur.second
            } else {
                val next = buildClientHolder(rev)
                clientHolder = next
                next.second
            }
        }
    }

    private fun buildClientHolder(policyRevision: Long): Pair<Long, OkHttpClient> {
        val builder = OkHttpClient.Builder()
            .proxy(Proxy.NO_PROXY)
            .addInterceptor(perUserCookieInterceptor)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

        val policyStore = tlsPolicyStore
        val policyEvaluator = tlsPolicyEvaluator
        val failureReporter = tlsFailureReporter
        if (policyStore != null &&
            policyEvaluator != null &&
            failureReporter != null &&
            policyStore.current().mode != TlsMode.OFF
        ) {
            runCatching {
                val factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
                factory.init(null as KeyStore?)
                val platformTm = factory.trustManagers.filterIsInstance<X509TrustManager>().single()
                val policyTm = PolicyTrustManager(
                    delegate = platformTm,
                    host = baseHttpUrl.host,
                    policyStore = policyStore,
                    evaluator = policyEvaluator,
                    reporter = failureReporter,
                )
                val sslContext = SSLContext.getInstance("TLS")
                sslContext.init(null, arrayOf(policyTm), null)
                builder.sslSocketFactory(sslContext.socketFactory, policyTm)
            }
        }
        return policyRevision to builder.build()
    }

    override fun clearSessionForUser(userId: String?) {
        cookieStore.clearUser(userId)
    }

    private suspend fun ensureSession(userId: String, forceRefresh: Boolean = false) {
        authMutex.withLock {
            if (!forceRefresh && cookieStore.hasSessionCookie(userId)) return@withLock

            if (forceRefresh) {
                cookieStore.clearUser(userId)
            }
            val ticket = servicesRepository.createVistaSsoTicket(clientId = "vista-ai")
            val payload = json.encodeToString(SsoExchangeRequestBody(ticket = ticket))
            val request = Request.Builder()
                .url(baseHttpUrl.newBuilder().addPathSegments("api/auth/sso/exchange").build())
                .tag(VistaAiUserTag::class.java, VistaAiUserTag(userId))
                .header("Origin", VISTA_AI_WEB_URL)
                .header("Referer", "$VISTA_AI_WEB_URL/")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            withContext(Dispatchers.IO) {
                currentHttpClient().newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IOException("اتصال یکپارچه با ویستا AI برقرار نشد (${resp.code}).")
                    }
                }
            }
        }
    }

    private suspend fun executeAuthed(
        userId: String,
        requestBuilder: () -> Request,
    ): Pair<Int, String> {
        ensureSession(userId, forceRefresh = false)
        val first = withContext(Dispatchers.IO) {
            val req = requestBuilder().newBuilder()
                .tag(VistaAiUserTag::class.java, VistaAiUserTag(userId))
                .build()
            currentHttpClient().newCall(req).execute().use { resp ->
                resp.code to (resp.body?.string().orEmpty())
            }
        }
        if (first.first != 401) return first

        // Silent 1x SSO refresh on 401
        ensureSession(userId, forceRefresh = true)
        return withContext(Dispatchers.IO) {
            val req = requestBuilder().newBuilder()
                .tag(VistaAiUserTag::class.java, VistaAiUserTag(userId))
                .build()
            currentHttpClient().newCall(req).execute().use { resp ->
                resp.code to (resp.body?.string().orEmpty())
            }
        }
    }

    private fun friendlyError(statusCode: Int, rawBody: String, fallback: String): String {
        val parsedMsg = runCatching {
            val obj = json.parseToJsonElement(rawBody).jsonObject
            obj["detail"]?.jsonPrimitive?.content
                ?: obj["message"]?.jsonPrimitive?.content
                ?: obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.content
        }.getOrNull()?.trim().orEmpty()

        val isGenericServer = statusCode >= 500 ||
            parsedMsg.equals("internal server error", ignoreCase = true) ||
            parsedMsg.equals("unauthorized", ignoreCase = true)
        return when {
            statusCode == 429 -> parsedMsg.ifBlank { "تعداد درخواست‌ها بیش از حد مجاز است. کمی صبر کنید یا سهمیه حساب خود را افزایش دهید." }
            isGenericServer -> "سرویس ویستا AI موقتاً در دسترس نیست. لطفاً دوباره تلاش کنید."
            parsedMsg.isNotBlank() -> parsedMsg
            else -> fallback
        }
    }

    private fun baseRequestBuilder(path: String, accept: String = "application/json"): Request.Builder =
        Request.Builder()
            .url("$VISTA_AI_WEB_URL$path")
            .header("Origin", VISTA_AI_WEB_URL)
            .header("Referer", "$VISTA_AI_WEB_URL/")
            .header("Accept", accept)

    private fun baseRequestBuilder(url: HttpUrl, accept: String = "application/json"): Request.Builder =
        Request.Builder()
            .url(url)
            .header("Origin", VISTA_AI_WEB_URL)
            .header("Referer", "$VISTA_AI_WEB_URL/")
            .header("Accept", accept)

    override suspend fun bootstrap(userId: String): Result<VistaAiBootstrapData> = runCatching {
        ensureSession(userId, forceRefresh = false)
        val (modelsCode, modelsBody) = executeAuthed(userId) {
            baseRequestBuilder("/api/ai/models").get().build()
        }
        val models = if (modelsCode in 200..299 && modelsBody.isNotBlank()) {
            runCatching { json.decodeFromString<List<VistaAiModelOption>>(modelsBody) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val conversations = listConversations(userId).getOrDefault(emptyList())
        val (planStatus, usage) = refreshUsageAndPlan(userId).getOrDefault(null to null)

        if (models.isEmpty() && modelsCode !in 200..299) {
            throw IOException(friendlyError(modelsCode, modelsBody, "دریافت اطلاعات ویستا AI ناموفق بود."))
        }

        VistaAiBootstrapData(
            models = models.ifEmpty {
                listOf(
                    VistaAiModelOption(
                        id = "auto",
                        label = "خودکار (هوشمند)",
                        description = "انتخاب بهترین مدل متناسب با سوال",
                        kind = "mode",
                    ),
                )
            },
            conversations = conversations,
            planStatus = planStatus,
            usage = usage,
        )
    }

    override suspend fun refreshUsageAndPlan(
        userId: String,
    ): Result<Pair<VistaAiPlanStatus?, VistaAiUsage?>> = runCatching {
        val (planCode, planBody) = executeAuthed(userId) {
            baseRequestBuilder("/api/ai/plan-status").get().build()
        }
        val plan = if (planCode in 200..299 && planBody.isNotBlank()) {
            runCatching { json.decodeFromString<VistaAiPlanStatus>(planBody) }.getOrNull()
        } else {
            null
        }

        val (usageCode, usageBody) = executeAuthed(userId) {
            baseRequestBuilder("/api/ai/usage").get().build()
        }
        val usage = if (usageCode in 200..299 && usageBody.isNotBlank()) {
            runCatching { json.decodeFromString<VistaAiUsage>(usageBody) }.getOrNull()
        } else {
            null
        }
        plan to usage
    }

    override suspend fun listConversations(
        userId: String,
    ): Result<List<VistaAiConversationSummary>> = runCatching {
        val (code, body) = executeAuthed(userId) {
            baseRequestBuilder("/api/ai/conversations?archived=false").get().build()
        }
        if (code !in 200..299) {
            throw IOException(friendlyError(code, body, "دریافت تاریخچه گفتگوها ناموفق بود."))
        }
        json.decodeFromString<List<VistaAiConversationSummary>>(body)
    }

    override suspend fun getConversation(
        userId: String,
        conversationId: String,
    ): Result<VistaAiConversationDetail> = runCatching {
        val cleanId = conversationId.trim()
        require(cleanId.isNotEmpty()) { "شناسه گفتگو نامعتبر است" }
        val url = baseHttpUrl.newBuilder()
            .addPathSegments("api/ai/conversations")
            .addPathSegment(cleanId)
            .build()
        val (code, body) = executeAuthed(userId) {
            baseRequestBuilder(url).get().build()
        }
        if (code !in 200..299) {
            throw IOException(friendlyError(code, body, "بارگذاری گفتگو ناموفق بود."))
        }
        val dto = json.decodeFromString<VistaAiConversationDetailDto>(body)
        VistaAiConversationDetail(
            conversation = dto.conversation,
            messages = dto.messages.map { it.toDomain() },
        )
    }

    override suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> = runCatching {
        val cleanId = conversationId.trim()
        require(cleanId.isNotEmpty()) { "شناسه گفتگو نامعتبر است" }
        val url = baseHttpUrl.newBuilder()
            .addPathSegments("api/ai/conversations")
            .addPathSegment(cleanId)
            .build()
        val (code, body) = executeAuthed(userId) {
            baseRequestBuilder(url).delete().build()
        }
        if (code !in 200..299) {
            throw IOException(friendlyError(code, body, "حذف گفتگو ناموفق بود."))
        }
    }

    override suspend fun sendFeedback(userId: String, messageId: String, rating: String): Result<Unit> = runCatching {
        val cleanId = messageId.trim()
        require(cleanId.isNotEmpty()) { "شناسه پیام نامعتبر است" }
        val url = baseHttpUrl.newBuilder()
            .addPathSegments("api/ai/messages")
            .addPathSegment(cleanId)
            .addPathSegment("feedback")
            .build()
        val payload = json.encodeToString(FeedbackRequestBody(rating = rating))
        val (code, body) = executeAuthed(userId) {
            baseRequestBuilder(url)
                .post(payload.toRequestBody(jsonMediaType))
                .build()
        }
        if (code !in 200..299) {
            throw IOException(friendlyError(code, body, "ثبت بازخورد ناموفق بود."))
        }
    }

    override suspend fun extractAttachment(
        userId: String,
        filename: String,
        mimeType: String,
        bytes: ByteArray,
    ): Result<VistaAiAttachment> = runCatching {
        ensureSession(userId, forceRefresh = false)
        val safeMime = mimeType.ifBlank { "application/octet-stream" }
        val fileBody = bytes.toRequestBody(safeMime.toMediaType())
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", filename.ifBlank { "attachment" }, fileBody)
            .build()

        val (code, body) = executeAuthed(userId) {
            baseRequestBuilder("/api/ai/files/extract")
                .post(multipart)
                .build()
        }
        if (code !in 200..299) {
            throw IOException(friendlyError(code, body, "پردازش فایل پیوست ناموفق بود."))
        }
        json.decodeFromString<VistaAiAttachment>(body)
    }

    override fun streamChat(userId: String, request: VistaAiChatRequest): Flow<VistaAiStreamEvent> = callbackFlow {
        var activeCall: Call? = null
        val job = launch(Dispatchers.IO) {
            try {
                ensureSession(userId, forceRefresh = false)
                val bodyJson = json.encodeToString(request)

                suspend fun openStream(): okhttp3.Response {
                    val req = baseRequestBuilder("/api/ai/chat/stream", accept = "text/event-stream")
                        .tag(VistaAiUserTag::class.java, VistaAiUserTag(userId))
                        .post(bodyJson.toRequestBody(jsonMediaType))
                        .build()
                    val call = currentHttpClient().newCall(req)
                    activeCall = call
                    return call.execute()
                }

                var response = openStream()
                if (response.code == 401) {
                    response.close()
                    ensureSession(userId, forceRefresh = true)
                    response = openStream()
                }

                response.use { resp ->
                    if (!resp.isSuccessful) {
                        val rawErr = resp.body?.string().orEmpty()
                        val msg = friendlyError(resp.code, rawErr, "خطا در ارتباط با موتور هوش مصنوعی.")
                        val errCode = if (VistaAiSseParser.isQuotaOrUpgradeError(null, resp.code, msg)) {
                            "quota_exceeded"
                        } else {
                            ""
                        }
                        trySend(VistaAiStreamEvent.Error(message = msg, code = errCode))
                        close()
                        return@launch
                    }

                    val source = resp.body?.source()
                    if (source == null) {
                        trySend(VistaAiStreamEvent.Error("پاسخی از سرور دریافت نشد."))
                        close()
                        return@launch
                    }

                    var currentEvent = ""
                    val dataBuilder = StringBuilder()

                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        when {
                            line.startsWith("event:") -> {
                                currentEvent = line.removePrefix("event:").trim()
                            }

                            line.startsWith("data:") -> {
                                if (dataBuilder.isNotEmpty()) dataBuilder.append('\n')
                                dataBuilder.append(line.removePrefix("data:").trimStart())
                            }

                            line.isBlank() -> {
                                if (dataBuilder.isNotEmpty()) {
                                    VistaAiSseParser.parseSseEvent(currentEvent, dataBuilder.toString())?.let { evt ->
                                        trySend(evt)
                                    }
                                    dataBuilder.setLength(0)
                                }
                                currentEvent = ""
                            }
                        }
                    }

                    // Flush trailing event if stream ended without blank line
                    if (dataBuilder.isNotEmpty()) {
                        VistaAiSseParser.parseSseEvent(currentEvent, dataBuilder.toString())?.let { evt ->
                            trySend(evt)
                        }
                    }
                }
            } catch (err: Throwable) {
                if (activeCall?.isCanceled() != true) {
                    val msg = if (err is IOException) {
                        err.message?.takeIf { it.isNotBlank() && it.any { c -> c in '\u0600'..'\u06FF' } }
                            ?: "اتصال اینترنت یا سرویس ویستا AI قطع شد."
                    } else {
                        "خطا در دریافت پاسخ هوش مصنوعی."
                    }
                    trySend(VistaAiStreamEvent.Error(msg))
                }
            } finally {
                close()
            }
        }

        awaitClose {
            runCatching { activeCall?.cancel() }
            job.cancel()
        }
    }
}
