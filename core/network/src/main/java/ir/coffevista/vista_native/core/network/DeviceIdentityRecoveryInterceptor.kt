package ir.coffevista.vista_native.core.network

import dagger.Lazy
import ir.coffevista.vista_native.core.common.AccessTokenProvider
import ir.coffevista.vista_native.core.common.TokenRefresher
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Bounded single-retry recovery interceptor for backend device-identity errors:
 * - HTTP 400 with error code `DEVICE_ID_REQUIRED`
 * - HTTP 403 with error code `SECRET_CHAT_DEVICE_MISMATCH`
 *
 * Loop-proof guards:
 * 1. Skips `/v1/auth/` paths and non-internal hosts.
 * 2. Skips any request already carrying [HEADER_RETRY_MARKER] (max 1 retry per request).
 * 3. On `403 SECRET_CHAT_DEVICE_MISMATCH`, refuses to refresh if the current access JWT
 *    already contains a non-blank `"did"` claim (true cross-device mismatch, not a legacy token).
 * 4. Never refreshes the same access token twice ([lastDeviceRefreshToken]).
 */
@Singleton
class DeviceIdentityRecoveryInterceptor @Inject constructor(
    @InternalEnvironment environment: AppEnvironment,
    private val accessTokenProvider: AccessTokenProvider,
    private val tokenRefresher: Lazy<TokenRefresher>,
) : Interceptor {
    private val allowedHost = environment.internalBaseUrl.toHttpUrl().host
    private val lock = Any()

    @Volatile
    private var lastDeviceRefreshToken: String? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        if (request.url.host != allowedHost) return response
        val path = request.url.encodedPath
        if (path.startsWith("/v1/auth/") || path.contains("/v1/auth/")) return response
        if (request.header(HEADER_RETRY_MARKER) != null) return response

        val code = response.code
        if (code != 400 && code != 403) return response

        val rawBody = runCatching { response.peekBody(PEEK_BYTE_COUNT).string() }.getOrNull().orEmpty()
        val errorCode = BackendErrorParser.parse(rawBody).code
        val isDeviceIdRequired = code == 400 && errorCode == ERROR_DEVICE_ID_REQUIRED
        val isSecretChatMismatch = code == 403 && errorCode == ERROR_SECRET_CHAT_DEVICE_MISMATCH
        if (!isDeviceIdRequired && !isSecretChatMismatch) return response

        val currentBearer = response.request.header(InternalAuthorizationInterceptor.AUTHORIZATION)
            ?.removePrefix("Bearer ")
            ?.removePrefix("bearer ")
            ?.trim()
            ?.takeIf(String::isNotBlank)
            ?: request.header(InternalAuthorizationInterceptor.AUTHORIZATION)
                ?.removePrefix("Bearer ")
                ?.removePrefix("bearer ")
                ?.trim()
                ?.takeIf(String::isNotBlank)
            ?: accessTokenProvider.accessToken()?.takeIf(String::isNotBlank)
            ?: return response

        // Loop-proof guard: if a 403 SECRET_CHAT_DEVICE_MISMATCH arrives for a JWT that
        // already carries a non-blank "did" claim, refreshing cannot fix the mismatch.
        if (isSecretChatMismatch && !extractJwtDidClaim(currentBearer).isNullOrBlank()) {
            return response
        }

        val retryToken = resolveRetryToken(currentBearer) ?: return response
        response.close()

        val retryRequest = request.newBuilder()
            .header(InternalAuthorizationInterceptor.AUTHORIZATION, "Bearer $retryToken")
            .header(HEADER_RETRY_MARKER, "1")
            .build()
        return chain.proceed(retryRequest)
    }

    private fun resolveRetryToken(currentBearer: String): String? = synchronized(lock) {
        val latestToken = runCatching { accessTokenProvider.accessToken() }
            .getOrNull()
            ?.takeIf(String::isNotBlank)
        // Another thread already refreshed to a different token: reuse without refreshing again.
        if (latestToken != null && latestToken != currentBearer) {
            return latestToken
        }
        // Never refresh the same access token twice for BE-06.
        if (lastDeviceRefreshToken == currentBearer) {
            return null
        }
        lastDeviceRefreshToken = currentBearer
        val refreshed = runCatching { tokenRefresher.get().refreshToken() }
            .getOrNull()
            ?.takeIf(String::isNotBlank)
        if (refreshed != null && refreshed != currentBearer) refreshed else null
    }

    companion object {
        const val HEADER_RETRY_MARKER = "X-Vista-Device-Retry"
        const val ERROR_DEVICE_ID_REQUIRED = "DEVICE_ID_REQUIRED"
        const val ERROR_SECRET_CHAT_DEVICE_MISMATCH = "SECRET_CHAT_DEVICE_MISMATCH"
        private const val PEEK_BYTE_COUNT = 4096L

        @OptIn(ExperimentalEncodingApi::class)
        internal fun extractJwtDidClaim(token: String?): String? {
            if (token.isNullOrBlank()) return null
            val parts = token.split('.')
            if (parts.size != 3) return null
            return runCatching {
                val decoded = Base64.UrlSafe
                    .withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)
                    .decode(parts[1])
                val payload = Json.parseToJsonElement(decoded.toString(Charsets.UTF_8)) as? JsonObject
                    ?: return null
                val claim = payload["did"] as? JsonPrimitive ?: return null
                if (claim is JsonNull) return null
                claim.content.trim().takeIf(String::isNotEmpty)
            }.getOrNull()
        }
    }
}
