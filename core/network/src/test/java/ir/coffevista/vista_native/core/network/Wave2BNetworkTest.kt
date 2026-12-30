package ir.coffevista.vista_native.core.network

import dagger.Lazy
import ir.coffevista.vista_native.core.common.AccessTokenProvider
import ir.coffevista.vista_native.core.common.DeviceIdProvider
import ir.coffevista.vista_native.core.common.EpochClock
import ir.coffevista.vista_native.core.common.TokenRefresher
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class Wave2BNetworkTest {
    private val environment = AppEnvironment(
        name = EnvironmentName.BETA,
        internalBaseUrl = "https://api.coffevista.ir/",
        debugBuild = true,
    )

    @Test
    fun `auth and stream dispatchers are isolated from rest dispatcher`() {
        val factory = PolicyAwareInternalCallFactory(
            environment = environment,
            policyStore = TlsPolicyStore(),
            evaluator = TlsPolicyEvaluator(EpochClock { 1_800_000_000L }),
            reporter = TlsFailureReporter { },
            authorizationInterceptor = InternalAuthorizationInterceptor(
                environment = environment,
                accessTokenProvider = AccessTokenProvider { "tok" },
                deviceIdProvider = DeviceIdProvider { "dev-123" },
            ),
        )

        assertNotSame(factory.currentRestDispatcher(), factory.currentAuthDispatcher())
        assertNotSame(factory.currentRestDispatcher(), factory.currentStreamDispatcher())
        assertNotSame(factory.currentAuthDispatcher(), factory.currentStreamDispatcher())
    }

    @Test
    fun `policy rotation does not shut down rest or auth dispatchers`() {
        val store = TlsPolicyStore()
        val factory = PolicyAwareInternalCallFactory(
            environment = environment,
            policyStore = store,
            evaluator = TlsPolicyEvaluator(EpochClock { 1_800_000_000L }),
            reporter = TlsFailureReporter { },
            authorizationInterceptor = InternalAuthorizationInterceptor(
                environment = environment,
                accessTokenProvider = AccessTokenProvider { "tok" },
                deviceIdProvider = DeviceIdProvider { "dev-123" },
            ),
        )

        val oldRestDispatcher = factory.currentRestDispatcher()
        val oldAuthDispatcher = factory.currentAuthDispatcher()
        val oldStreamDispatcher = factory.currentStreamDispatcher()

        store.update(
            TlsPolicy(
                contractVersion = 1,
                revision = 2,
                mode = TlsMode.MONITOR,
                currentPinSha256 = "a".repeat(64),
                nextPinSha256 = null,
                expiresAtEpochSeconds = 1_800_000_060L,
            ),
            signatureVerified = true,
        )

        assertEquals(2L, factory.currentGeneration())
        assertFalse(oldRestDispatcher.executorService.isShutdown)
        assertFalse(oldAuthDispatcher.executorService.isShutdown)
        assertFalse(oldStreamDispatcher.executorService.isShutdown)
    }

    @Test
    fun `five plus concurrent 401 responses refresh without deadlock and preserve X-Device-ID`() {
        val currentToken = AtomicReference("expired-token")
        val refreshCount = AtomicInteger(0)

        val authInterceptor = InternalAuthorizationInterceptor(
            environment = environment,
            accessTokenProvider = AccessTokenProvider { currentToken.get() },
            deviceIdProvider = DeviceIdProvider { "dev-abc" },
        )
        // Verify X-Device-ID is preserved on /v1/auth/refresh requests going through authInterceptor.
        val capturedRefreshHeaders = AtomicReference<String?>(null)
        val authProbeClient = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor { chain ->
                capturedRefreshHeaders.set(chain.request().header(InternalAuthorizationInterceptor.HEADER_DEVICE_ID))
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        lateinit var factory: PolicyAwareInternalCallFactory
        val refresher = TokenRefresher {
            // Confirm auth dispatcher is independent and not shut down while REST handles concurrent 401s.
            assertFalse(factory.currentAuthDispatcher().executorService.isShutdown)
            authProbeClient.newCall(
                Request.Builder()
                    .url("https://api.coffevista.ir/v1/auth/refresh")
                    .build(),
            ).execute().use { assertEquals(200, it.code) }
            refreshCount.incrementAndGet()
            "fresh-token".also { currentToken.set(it) }
        }

        val authenticator = InternalAuthenticator(
            environment = environment,
            accessTokenProvider = AccessTokenProvider { currentToken.get() },
            tokenRefresher = Lazy { refresher },
        )

        factory = PolicyAwareInternalCallFactory(
            environment = environment,
            policyStore = TlsPolicyStore(),
            evaluator = TlsPolicyEvaluator(EpochClock { 1_800_000_000L }),
            reporter = TlsFailureReporter { },
            authorizationInterceptor = authInterceptor,
            authenticator = authenticator,
        )

        // Dispatch 8 concurrent 401 responses through InternalAuthenticator directly.
        val count = 8
        val pool = Executors.newFixedThreadPool(count)
        val ready = CountDownLatch(count)
        val results = arrayOfNulls<Request>(count)
        try {
            repeat(count) { idx ->
                pool.submit {
                    val req = Request.Builder()
                        .url("https://api.coffevista.ir/v1/feed")
                        .header("Authorization", "Bearer expired-token")
                        .header("X-Device-ID", "dev-abc")
                        .build()
                    val resp = Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(401)
                        .message("Unauthorized")
                        .body("{}".toResponseBody("application/json".toMediaType()))
                        .build()
                    results[idx] = authenticator.authenticate(null, resp)
                    resp.close()
                    ready.countDown()
                }
            }
            assertTrue("Concurrent 401 refresh deadlocked", ready.await(10, TimeUnit.SECONDS))
        } finally {
            pool.shutdownNow()
        }

        assertEquals(1, refreshCount.get())
        assertEquals("dev-abc", capturedRefreshHeaders.get())
        results.forEach { retried ->
            assertEquals("Bearer fresh-token", retried?.header("Authorization"))
            assertEquals("dev-abc", retried?.header("X-Device-ID"))
        }
    }

    @Test
    fun `device identity recovery retries once for legacy jwt without did and skips when did present`() {
        val legacyJwt = buildJwt("""{"sub":"u1","exp":9999999999}""")
        val jwtWithDid = buildJwt("""{"sub":"u1","did":"dev-1","exp":9999999999}""")
        val refreshedJwt = buildJwt("""{"sub":"u1","did":"dev-1","exp":9999999999}""")

        // Case 1: 403 SECRET_CHAT_DEVICE_MISMATCH with NO "did" -> refreshes once & retries with retry header
        val token1 = AtomicReference(legacyJwt)
        val refreshes1 = AtomicInteger(0)
        val interceptor1 = DeviceIdentityRecoveryInterceptor(
            environment = environment,
            accessTokenProvider = AccessTokenProvider { token1.get() },
            tokenRefresher = Lazy {
                TokenRefresher {
                    refreshes1.incrementAndGet()
                    refreshedJwt.also { token1.set(it) }
                }
            },
        )
        val calls1 = AtomicInteger(0)
        val client1 = OkHttpClient.Builder()
            .addInterceptor(interceptor1)
            .addInterceptor { chain ->
                val attempt = calls1.incrementAndGet()
                val req = chain.request()
                val code = if (attempt == 1) 403 else 200
                val body = if (attempt == 1) {
                    """{"error":{"code":"SECRET_CHAT_DEVICE_MISMATCH","message":"mismatch"}}"""
                } else {
                    """{"ok":true}"""
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message(if (code == 200) "OK" else "Forbidden")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        client1.newCall(
            Request.Builder()
                .url("https://api.coffevista.ir/v1/chat/secret/keys")
                .header("Authorization", "Bearer $legacyJwt")
                .build(),
        ).execute().use { resp ->
            assertEquals(200, resp.code)
            assertEquals("1", resp.request.header(DeviceIdentityRecoveryInterceptor.HEADER_RETRY_MARKER))
            assertEquals("Bearer $refreshedJwt", resp.request.header("Authorization"))
        }
        assertEquals(1, refreshes1.get())
        assertEquals(2, calls1.get())

        // Case 2: 403 SECRET_CHAT_DEVICE_MISMATCH when JWT ALREADY has non-blank "did" -> ZERO refresh
        val refreshes2 = AtomicInteger(0)
        val interceptor2 = DeviceIdentityRecoveryInterceptor(
            environment = environment,
            accessTokenProvider = AccessTokenProvider { jwtWithDid },
            tokenRefresher = Lazy { TokenRefresher { refreshes2.incrementAndGet(); refreshedJwt } },
        )
        val client2 = OkHttpClient.Builder()
            .addInterceptor(interceptor2)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(403)
                    .message("Forbidden")
                    .body("""{"code":"SECRET_CHAT_DEVICE_MISMATCH"}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()

        client2.newCall(
            Request.Builder()
                .url("https://api.coffevista.ir/v1/chat/secret/keys")
                .header("Authorization", "Bearer $jwtWithDid")
                .build(),
        ).execute().use { resp ->
            assertEquals(403, resp.code)
            assertNull(resp.request.header(DeviceIdentityRecoveryInterceptor.HEADER_RETRY_MARKER))
        }
        assertEquals(0, refreshes2.get())

        // Case 3: /v1/auth/* skipped
        val refreshes3 = AtomicInteger(0)
        val interceptor3 = DeviceIdentityRecoveryInterceptor(
            environment = environment,
            accessTokenProvider = AccessTokenProvider { legacyJwt },
            tokenRefresher = Lazy { TokenRefresher { refreshes3.incrementAndGet(); refreshedJwt } },
        )
        val client3 = OkHttpClient.Builder()
            .addInterceptor(interceptor3)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body("""{"code":"DEVICE_ID_REQUIRED"}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        client3.newCall(
            Request.Builder()
                .url("https://api.coffevista.ir/v1/auth/login")
                .header("Authorization", "Bearer $legacyJwt")
                .build(),
        ).execute().use { resp ->
            assertEquals(400, resp.code)
        }
        assertEquals(0, refreshes3.get())

        // Case 4: Same access token never refreshed twice for BE-06
        val refreshes4 = AtomicInteger(0)
        val interceptor4 = DeviceIdentityRecoveryInterceptor(
            environment = environment,
            accessTokenProvider = AccessTokenProvider { legacyJwt },
            tokenRefresher = Lazy { TokenRefresher { refreshes4.incrementAndGet(); null } },
        )
        val client4 = OkHttpClient.Builder()
            .addInterceptor(interceptor4)
            .addInterceptor { chain ->
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(400)
                    .message("Bad Request")
                    .body("""{"code":"DEVICE_ID_REQUIRED"}""".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
        repeat(2) {
            client4.newCall(
                Request.Builder()
                    .url("https://api.coffevista.ir/v1/chat/conversations")
                    .header("Authorization", "Bearer $legacyJwt")
                    .build(),
            ).execute().use { assertEquals(400, it.code) }
        }
        assertEquals(1, refreshes4.get())
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun buildJwt(payloadJson: String): String {
        val codec = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
        val header = codec.encode("""{"alg":"HS256","typ":"JWT"}""".toByteArray())
        val payload = codec.encode(payloadJson.toByteArray())
        return "$header.$payload.sig"
    }
}
