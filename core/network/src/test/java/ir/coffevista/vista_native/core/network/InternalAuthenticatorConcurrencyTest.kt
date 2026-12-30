package ir.coffevista.vista_native.core.network

import dagger.Lazy
import ir.coffevista.vista_native.core.common.AccessTokenProvider
import ir.coffevista.vista_native.core.common.TokenRefresher
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InternalAuthenticatorConcurrencyTest {
    @Test
    fun `five concurrent 401 responses trigger exactly one token refresh without deadlock`() {
        val currentToken = AtomicReference("stale-token")
        val refreshCount = AtomicInteger(0)
        val env = AppEnvironment(
            name = EnvironmentName.BETA,
            internalBaseUrl = "https://api.coffevista.ir",
            debugBuild = true,
        )
        val authenticator = InternalAuthenticator(
            environment = env,
            accessTokenProvider = AccessTokenProvider { currentToken.get() },
            tokenRefresher = Lazy {
                TokenRefresher {
                    refreshCount.incrementAndGet()
                    Thread.sleep(60L)
                    "fresh-token".also(currentToken::set)
                }
            },
        )

        val workers = 5
        val startGate = CountDownLatch(1)
        val doneGate = CountDownLatch(workers)
        val executor = Executors.newFixedThreadPool(workers)
        val results = mutableListOf<String?>()

        try {
            repeat(workers) { idx ->
                executor.submit {
                    val req = Request.Builder()
                        .url("https://api.coffevista.ir/v1/feed?i=$idx")
                        .header("Authorization", "Bearer stale-token")
                        .build()
                    val res = Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(401)
                        .message("Unauthorized")
                        .build()
                    startGate.await()
                    val retried = authenticator.authenticate(null, res)
                    synchronized(results) {
                        results.add(retried?.header("Authorization"))
                    }
                    doneGate.countDown()
                }
            }
            startGate.countDown()
            assertTrue("All workers must finish without deadlock", doneGate.await(5, TimeUnit.SECONDS))
        } finally {
            executor.shutdownNow()
        }

        assertEquals(1, refreshCount.get())
        assertEquals(workers, results.size)
        assertTrue(results.all { it == "Bearer fresh-token" })
    }
}
