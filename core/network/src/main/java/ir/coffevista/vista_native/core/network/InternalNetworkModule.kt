package ir.coffevista.vista_native.core.network

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import java.net.Proxy
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object InternalNetworkModule {
    @Provides
    @Singleton
    @BootstrapApi
    fun provideBootstrapClient(): OkHttpClient = baseClientBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .proxy(Proxy.NO_PROXY)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private fun buildExternalMediaClient(cache: Cache?): OkHttpClient = baseClientBuilder()
        .proxy(Proxy.NO_PROXY)
        .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
        .apply { if (cache != null) cache(cache) }
        .build()

    fun provideExternalMediaClient(): OkHttpClient = buildExternalMediaClient(cache = null)

    @Provides
    @Singleton
    @ExternalMedia
    fun provideExternalMediaClient(
        @ApplicationContext context: Context,
    ): OkHttpClient = buildExternalMediaClient(
        Cache(File(context.cacheDir, "vista_external_media_http_cache"), 50L * 1024 * 1024),
    )

    @Provides
    @Singleton
    @InternalApi
    fun provideInternalApiCallFactory(
        @ApplicationContext context: Context,
        @InternalEnvironment environment: AppEnvironment,
        authorizationInterceptor: InternalAuthorizationInterceptor,
        policyStore: TlsPolicyStore,
        evaluator: TlsPolicyEvaluator,
        reporter: HttpTlsFailureReporter,
        authenticator: InternalAuthenticator,
        deviceRecoveryInterceptor: DeviceIdentityRecoveryInterceptor,
    ): okhttp3.Call.Factory = PolicyAwareInternalCallFactory(
        environment = environment,
        policyStore = policyStore,
        evaluator = evaluator,
        reporter = reporter,
        authorizationInterceptor = authorizationInterceptor,
        authenticator = authenticator,
        httpCache = Cache(File(context.cacheDir, "vista_internal_http_cache"), 30L * 1024 * 1024),
        deviceRecoveryInterceptor = deviceRecoveryInterceptor,
    )

    @Provides
    @Singleton
    @AuthApi
    fun provideAuthApiCallFactory(
        @InternalApi internalCallFactory: okhttp3.Call.Factory,
    ): okhttp3.Call.Factory =
        (internalCallFactory as? PolicyAwareInternalCallFactory)?.authCallFactory
            ?: internalCallFactory

    @Provides
    @Singleton
    @InternalApi
    fun provideInternalRetrofit(
        @InternalApi callFactory: okhttp3.Call.Factory,
        @InternalEnvironment environment: AppEnvironment,
    ): Retrofit = buildInternalRetrofit(callFactory, environment)

    @Provides
    @Singleton
    @AuthApi
    fun provideAuthRetrofit(
        @AuthApi callFactory: okhttp3.Call.Factory,
        @InternalEnvironment environment: AppEnvironment,
    ): Retrofit = buildInternalRetrofit(callFactory, environment)

    private fun buildInternalRetrofit(
        callFactory: okhttp3.Call.Factory,
        environment: AppEnvironment,
    ): Retrofit {
        val json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            coerceInputValues = true
        }
        return Retrofit.Builder()
            .baseUrl(environment.internalBaseUrl.ensureTrailingSlash())
            .callFactory(callFactory)
            .addConverterFactory(
                json.asConverterFactory("application/json; charset=utf-8".toMediaType()),
            )
            .build()
    }

    private fun baseClientBuilder(): OkHttpClient.Builder = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        // Kept generous because @ExternalMedia serves large file downloads and video streaming;
        // API metadata and bootstrap clients apply tighter per-client timeouts.
        .callTimeout(50, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor(BoundedRetryInterceptor())

    private fun String.ensureTrailingSlash(): String =
        if (endsWith('/')) this else "$this/"
}

/**
 * Derives an OkHttpClient configured for large media uploads (e.g. long video clips)
 * while sharing the parent client's connection pool, dispatcher, and proxy settings.
 * Disables the 45s total callTimeout so multi-minute uploads succeed as long as data flows,
 * and widens socket write/read timeouts for congested mobile networks and storage finalization.
 */
fun OkHttpClient.forLargeMediaUpload(): OkHttpClient = newBuilder()
    .connectTimeout(30, TimeUnit.SECONDS)
    .writeTimeout(90, TimeUnit.SECONDS)
    .readTimeout(120, TimeUnit.SECONDS)
    .callTimeout(0, TimeUnit.MILLISECONDS)
    .build()
