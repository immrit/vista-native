package ir.coffevista.vista_native.core.network

import ir.coffevista.vista_native.core.common.EpochClock
import ir.coffevista.vista_native.core.common.AccessTokenProvider
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.Proxy
import javax.net.ssl.SSLHandshakeException

class NetworkSecurityPolicyTest {
    @Test
    fun externalMediaClientDoesNotInheritStaleSystemProxy() {
        assertEquals(Proxy.NO_PROXY, InternalNetworkModule.provideExternalMediaClient().proxy)
    }

    @Test
    fun retryIsBoundedAndOnlyForIdempotentTransportFailures() {
        val policy = BoundedRetryPolicy(maxRetries = 1)

        assertTrue(policy.shouldRetry("GET", 0, IOException("network")))
        assertFalse(policy.shouldRetry("GET", 1, IOException("network")))
        assertFalse(policy.shouldRetry("POST", 0, IOException("network")))
        assertFalse(policy.shouldRetry("GET", 0, SSLHandshakeException("tls")))
        assertFalse(policy.shouldRetry("GET", 0, java.net.SocketTimeoutException("timeout")))
        assertFalse(policy.shouldRetry("GET", 0, java.io.InterruptedIOException("callTimeout")))
    }

    @Test
    fun authorizationIsAttachedOnlyToTheExactInternalHost() {
        val environment = AppEnvironment(
            name = EnvironmentName.BETA,
            internalBaseUrl = "https://api.coffevista.ir/",
            debugBuild = true,
        )
        val interceptor = InternalAuthorizationInterceptor(
            environment,
            AccessTokenProvider { "access-secret" },
        )
        var captured: Request? = null
        val client = OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                captured = chain.request()
                Response.Builder()
                    .request(chain.request())
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("".toResponseBody())
                    .build()
            }
            .build()

        client.newCall(Request.Builder().url("https://api.coffevista.ir/v1/me").build())
            .execute()
            .close()
        assertEquals("Bearer access-secret", captured?.header("Authorization"))
        org.junit.Assert.assertNotNull(captured?.header("X-Device-ID"))

        client.newCall(Request.Builder().url("https://api.coffevista.ir.evil.test/v1/me").build())
            .execute()
            .close()
        assertNull(captured?.header("Authorization"))
        assertNull(captured?.header("X-Device-ID"))
    }

    @Test
    fun externalUrlPolicyRejectsSchemeSubdomainCredentialsAndBadPath() {
        val policy = ExternalUrlPolicy(
            allowedHosts = setOf("media.coffevista.ir"),
            allowedPathPrefixes = setOf("/public/"),
        )

        assertEquals(
            UrlDisposition.EXTERNAL_BROWSER,
            policy.evaluate("https://media.coffevista.ir/public/a.jpg").disposition,
        )
        assertEquals(
            UrlDisposition.REJECT,
            policy.evaluate("http://media.coffevista.ir/public/a.jpg").disposition,
        )
        assertEquals(
            UrlDisposition.REJECT,
            policy.evaluate("https://media.coffevista.ir.evil.test/public/a.jpg").disposition,
        )
        assertEquals(
            UrlDisposition.REJECT,
            policy.evaluate("https://user:pass@media.coffevista.ir/public/a.jpg").disposition,
        )
        assertEquals(
            UrlDisposition.REJECT,
            policy.evaluate("https://media.coffevista.ir/private/a.jpg").disposition,
        )
    }

    @Test
    fun externalDispositionNeverForwardsCredentialHeaders() {
        val policy = ExternalUrlPolicy(setOf("media.coffevista.ir"))

        val safe = policy.safeHeaders(
            mapOf(
                "Authorization" to "Bearer secret",
                "cookie" to "session=secret",
                "X-Api-Key" to "secret",
                "Accept" to "image/*",
            ),
        )

        assertEquals(mapOf("Accept" to "image/*"), safe)
    }

    @Test
    fun tlsModesHaveExplicitMissingExpiredMismatchAndRotationBehavior() {
        val evaluator = TlsPolicyEvaluator(EpochClock { NOW })
        val current = "a".repeat(64)
        val next = "b".repeat(64)

        assertTrue(evaluator.evaluate(policy(TlsMode.OFF), "c".repeat(64)).allow)

        val monitorMissing = evaluator.evaluate(policy(TlsMode.MONITOR), current)
        assertTrue(monitorMissing.allow)
        assertEquals(TlsFailureReason.MISSING_POLICY, monitorMissing.report)

        val enforceExpired = evaluator.evaluate(
            policy(TlsMode.ENFORCE, current, next, expiresAt = NOW - 1),
            current,
        )
        assertFalse(enforceExpired.allow)
        assertEquals(TlsFailureReason.EXPIRED_POLICY, enforceExpired.report)

        val enforceCurrent = evaluator.evaluate(
            policy(TlsMode.ENFORCE, current, next, expiresAt = NOW + 60),
            current,
        )
        val enforceNext = evaluator.evaluate(
            policy(TlsMode.ENFORCE, current, next, expiresAt = NOW + 60),
            next,
        )
        assertTrue(enforceCurrent.allow)
        assertTrue(enforceNext.allow)
        assertNull(enforceNext.report)

        val enforceMismatch = evaluator.evaluate(
            policy(TlsMode.ENFORCE, current, next, expiresAt = NOW + 60),
            "c".repeat(64),
        )
        assertFalse(enforceMismatch.allow)
        assertEquals(TlsFailureReason.PIN_MISMATCH, enforceMismatch.report)
    }

    @Test
    fun unsignedInvalidAndStalePoliciesRetainLastVerifiedPolicy() {
        val store = TlsPolicyStore()
        val verified = policy(
            mode = TlsMode.MONITOR,
            current = "a".repeat(64),
            expiresAt = NOW + 60,
            revision = 2,
        )
        assertTrue(store.update(verified, signatureVerified = true) is TlsPolicyUpdate.Accepted)

        val unsigned = verified.copy(revision = 3, mode = TlsMode.ENFORCE)
        val unsignedResult = store.update(unsigned, signatureVerified = false)
        assertTrue(unsignedResult is TlsPolicyUpdate.Rejected)
        assertEquals(verified, store.current())

        val stale = verified.copy(revision = 1)
        assertTrue(store.update(stale, signatureVerified = true) is TlsPolicyUpdate.Rejected)
        assertEquals(verified, store.current())
    }

    @Test
    fun verifiedPolicyRevisionRebuildsInternalClientExactlyOnce() {
        val store = TlsPolicyStore()
        val environment = AppEnvironment(
            name = EnvironmentName.BETA,
            internalBaseUrl = "https://api.coffevista.ir/",
            debugBuild = true,
        )
        val factory = PolicyAwareInternalCallFactory(
            environment = environment,
            policyStore = store,
            evaluator = TlsPolicyEvaluator(EpochClock { NOW }),
            reporter = TlsFailureReporter { },
            authorizationInterceptor = InternalAuthorizationInterceptor(
                environment,
                AccessTokenProvider { null },
            ),
        )

        assertEquals(1, factory.currentGeneration())
        assertEquals(20_000L, factory.currentPingIntervalMillis())
        assertEquals(Proxy.NO_PROXY, factory.currentProxy())
        store.update(
            policy(
                mode = TlsMode.MONITOR,
                current = "a".repeat(64),
                expiresAt = NOW + 60,
                revision = 2,
            ),
            signatureVerified = true,
        )

        assertEquals(2, factory.currentGeneration())
        assertEquals(2, factory.currentGeneration())
    }

    @Test
    fun enforcedTlsPolicyRejectsSilentDowngrade() {
        val store = TlsPolicyStore()
        val enforced = policy(
            mode = TlsMode.ENFORCE,
            current = "a".repeat(64),
            expiresAt = NOW + 60,
            revision = 5,
        )
        assertTrue(store.update(enforced, signatureVerified = true) is TlsPolicyUpdate.Accepted)

        val downgradeToOff = enforced.copy(revision = 6, mode = TlsMode.OFF)
        val rejectedOff = store.update(downgradeToOff, signatureVerified = true)
        assertTrue(rejectedOff is TlsPolicyUpdate.Rejected)
        assertEquals(TlsPolicyRejection.DOWNGRADE_REJECTED, (rejectedOff as TlsPolicyUpdate.Rejected).reason)
        assertEquals(enforced, store.current())

        val downgradeToMonitor = enforced.copy(revision = 7, mode = TlsMode.MONITOR)
        val rejectedMonitor = store.update(downgradeToMonitor, signatureVerified = true)
        assertTrue(rejectedMonitor is TlsPolicyUpdate.Rejected)
        assertEquals(TlsPolicyRejection.DOWNGRADE_REJECTED, (rejectedMonitor as TlsPolicyUpdate.Rejected).reason)
        assertEquals(enforced, store.current())

        // Valid pin rotation within ENFORCE still succeeds
        val rotated = enforced.copy(revision = 8, currentPinSha256 = "b".repeat(64))
        assertTrue(store.update(rotated, signatureVerified = true) is TlsPolicyUpdate.Accepted)
        assertEquals("b".repeat(64), store.current().currentPinSha256)
    }

    private fun policy(
        mode: TlsMode,
        current: String? = null,
        next: String? = null,
        expiresAt: Long? = null,
        revision: Long = 1,
    ) = TlsPolicy(
        contractVersion = TlsPolicyStore.SUPPORTED_CONTRACT_VERSION,
        revision = revision,
        mode = mode,
        currentPinSha256 = current,
        nextPinSha256 = next,
        expiresAtEpochSeconds = expiresAt,
    )

    private companion object {
        const val NOW = 1_800_000_000L
    }
}
