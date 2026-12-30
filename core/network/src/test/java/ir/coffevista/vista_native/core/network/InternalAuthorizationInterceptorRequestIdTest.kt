package ir.coffevista.vista_native.core.network

import ir.coffevista.vista_native.core.common.AccessTokenProvider
import ir.coffevista.vista_native.core.common.DeviceIdProvider
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicReference

class InternalAuthorizationInterceptorRequestIdTest {
    private val environment = AppEnvironment(
        name = EnvironmentName.BETA,
        internalBaseUrl = "https://api.coffevista.ir/",
        debugBuild = true,
    )

    private val uuidV4Regex = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$")

    private fun buildClient(capturedRequest: AtomicReference<Request>): OkHttpClient {
        val interceptor = InternalAuthorizationInterceptor(
            environment = environment,
            accessTokenProvider = AccessTokenProvider { "tok-123" },
            deviceIdProvider = DeviceIdProvider { "dev-123" },
        )
        return OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .addInterceptor { chain ->
                val req = chain.request()
                capturedRequest.set(req)
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body("{}".toResponseBody("application/json".toMediaType()))
                    .build()
            }
            .build()
    }

    @Test
    fun `adds valid UUID v4 when X-Request-ID is absent`() {
        val captured = AtomicReference<Request>()
        val client = buildClient(captured)

        client.newCall(
            Request.Builder()
                .url("https://api.coffevista.ir/v1/feed")
                .build(),
        ).execute().use { assertEquals(200, it.code) }

        val values = captured.get().headers(InternalAuthorizationInterceptor.REQUEST_ID)
        assertEquals(1, values.size)
        assertTrue("Expected UUID v4 but got ${values.single()}", uuidV4Regex.matches(values.single()))
    }

    @Test
    fun `preserves valid incoming X-Request-ID and picks first comma-delimited token`() {
        val captured = AtomicReference<Request>()
        val client = buildClient(captured)

        client.newCall(
            Request.Builder()
                .url("https://api.coffevista.ir/v1/feed")
                .header(InternalAuthorizationInterceptor.REQUEST_ID, "req_1234.abcd-5678")
                .build(),
        ).execute().use { assertEquals(200, it.code) }

        assertEquals(
            listOf("req_1234.abcd-5678"),
            captured.get().headers(InternalAuthorizationInterceptor.REQUEST_ID),
        )

        client.newCall(
            Request.Builder()
                .url("https://api.coffevista.ir/v1/feed")
                .header(InternalAuthorizationInterceptor.REQUEST_ID, "  first-id-999 , second-id-888 ")
                .build(),
        ).execute().use { assertEquals(200, it.code) }

        assertEquals(
            listOf("first-id-999"),
            captured.get().headers(InternalAuthorizationInterceptor.REQUEST_ID),
        )
    }

    @Test
    fun `replaces malformed or oversized incoming X-Request-ID with single UUID v4`() {
        val captured = AtomicReference<Request>()
        val client = buildClient(captured)

        val invalidValues = listOf(
            "short7",
            "a".repeat(65),
            "bad id spaces",
            "bad/slash-12345",
            "invalid!, valid-later-123",
            "",
        )

        for (bad in invalidValues) {
            client.newCall(
                Request.Builder()
                    .url("https://api.coffevista.ir/v1/feed")
                    .header(InternalAuthorizationInterceptor.REQUEST_ID, bad)
                    .build(),
            ).execute().use { assertEquals(200, it.code) }

            val values = captured.get().headers(InternalAuthorizationInterceptor.REQUEST_ID)
            assertEquals("Expected single header for '$bad'", 1, values.size)
            assertNotEquals(bad, values.single())
            assertTrue("Expected UUID v4 for '$bad' but got ${values.single()}", uuidV4Regex.matches(values.single()))
        }
    }

    @Test
    fun `collapses duplicate X-Request-ID headers to single header`() {
        val captured = AtomicReference<Request>()
        val client = buildClient(captured)

        client.newCall(
            Request.Builder()
                .url("https://api.coffevista.ir/v1/feed")
                .addHeader(InternalAuthorizationInterceptor.REQUEST_ID, "first-valid-1234")
                .addHeader(InternalAuthorizationInterceptor.REQUEST_ID, "second-valid-5678")
                .build(),
        ).execute().use { assertEquals(200, it.code) }

        assertEquals(
            listOf("first-valid-1234"),
            captured.get().headers(InternalAuthorizationInterceptor.REQUEST_ID),
        )
    }

    @Test
    fun `does not attach X-Request-ID to external hosts`() {
        val captured = AtomicReference<Request>()
        val client = buildClient(captured)

        client.newCall(
            Request.Builder()
                .url("https://s3.example.com/object")
                .build(),
        ).execute().use { assertEquals(200, it.code) }

        assertNull(captured.get().header(InternalAuthorizationInterceptor.REQUEST_ID))
    }
}
