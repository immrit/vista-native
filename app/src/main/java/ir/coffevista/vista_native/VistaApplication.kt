package ir.coffevista.vista_native

import android.app.Application
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.DataSource
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.fetch.DrawableResult
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.request.Options
import coil.size.pxOrElse
import dagger.hilt.android.HiltAndroidApp
import ir.coffevista.vista_native.core.designsystem.component.VistaMediaBrowserHelpers
import ir.coffevista.vista_native.core.designsystem.component.loadVistaLocalMediaThumbnail
import ir.coffevista.vista_native.core.network.ExternalMedia
import javax.inject.Inject
import okhttp3.OkHttpClient

@HiltAndroidApp
class VistaApplication : Application(), Configuration.Provider, ImageLoaderFactory {
    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    @ExternalMedia
    lateinit var externalMediaClient: OkHttpClient

    @Inject
    lateinit var directShareGateway: ir.coffevista.vista_native.share.AppDirectShareGateway

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences(
            ir.coffevista.vista_native.core.common.DeviceIdProvider.PREFERENCES_NAME,
            MODE_PRIVATE,
        )
        val deviceId = prefs.getString(
            ir.coffevista.vista_native.core.common.DeviceIdProvider.KEY_DEVICE_ID,
            null,
        )?.takeIf(String::isNotBlank) ?: java.util.UUID.randomUUID().toString().also { generated ->
            prefs.edit()
                .putString(ir.coffevista.vista_native.core.common.DeviceIdProvider.KEY_DEVICE_ID, generated)
                .apply()
        }
        ir.coffevista.vista_native.core.common.DeviceIdProvider.current =
            ir.coffevista.vista_native.core.common.DeviceIdProvider { deviceId }
        val packageInfo = runCatching {
            packageManager.getPackageInfo(packageName, 0)
        }.getOrNull()
        val appVerName = packageInfo?.versionName?.takeIf(String::isNotBlank) ?: "1.0.0"
        val appVerCode = packageInfo?.let {
            androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(it)
        } ?: 0L
        val deviceDisplayName = ir.coffevista.vista_native.core.common.DeviceMetadataProvider.formatAndroidDeviceName(
            manufacturer = Build.MANUFACTURER,
            model = Build.MODEL,
            brand = Build.BRAND,
        )
        val deviceModelName = Build.MODEL?.trim().orEmpty().ifBlank { "Android" }
        val osRelease = Build.VERSION.RELEASE?.trim().orEmpty().ifBlank { "14" }
        val vistaUa = "VistaAndroid/$appVerName (Android $osRelease; $deviceDisplayName)"
        val cachedDeviceMetadata = ir.coffevista.vista_native.core.common.DeviceMetadata(
            deviceName = sanitizeHttpHeaderValue(deviceDisplayName),
            deviceModel = sanitizeHttpHeaderValue(deviceModelName),
            osVersion = sanitizeHttpHeaderValue("Android $osRelease"),
            appVersion = sanitizeHttpHeaderValue(appVerName),
            appVersionCode = appVerCode,
            userAgent = sanitizeHttpHeaderValue(vistaUa),
        )
        ir.coffevista.vista_native.core.common.DeviceMetadataProvider.current =
            ir.coffevista.vista_native.core.common.DeviceMetadataProvider { cachedDeviceMetadata }
        val sessionPrefs = getSharedPreferences(
            ir.coffevista.vista_native.core.common.SessionCredentialsProvider.PREFS_NAME,
            MODE_PRIVATE,
        )
        ir.coffevista.vista_native.core.common.SessionCredentialsProvider.current =
            object : ir.coffevista.vista_native.core.common.SessionCredentialsProvider {
                private val sessionLock = Any()

                @Volatile
                private var cachedTokenPair: Pair<String, String>? = null

                override fun currentSessionId(): String? = sessionPrefs.getString(
                    ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_ID,
                    null,
                )?.takeIf(String::isNotBlank)

                override fun currentSessionToken(): String? = synchronized(sessionLock) {
                    val raw = sessionPrefs.getString(
                        ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_TOKEN,
                        null,
                    )?.takeIf(String::isNotBlank) ?: run {
                        cachedTokenPair = null
                        return@synchronized null
                    }
                    cachedTokenPair?.takeIf { it.first == raw }?.second?.let { return@synchronized it }
                    if (raw.startsWith(TOKEN_ENC_PREFIX)) {
                        val decrypted = decryptSessionToken(raw)
                        cachedTokenPair = if (decrypted != null) raw to decrypted else null
                        return@synchronized decrypted
                    }
                    // Migrate legacy plaintext token into Keystore AES-GCM storage on first read.
                    encryptSessionToken(raw)?.let { encrypted ->
                        sessionPrefs.edit()
                            .putString(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_TOKEN, encrypted)
                            .apply()
                        cachedTokenPair = encrypted to raw
                    } ?: run {
                        cachedTokenPair = null
                    }
                    raw
                }

                override fun currentUserId(): String? = sessionPrefs.getString(
                    ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_USER_ID,
                    null,
                )?.takeIf(String::isNotBlank)

                override fun saveSessionCredentials(sessionId: String, sessionToken: String, userId: String?) {
                    synchronized(sessionLock) {
                        val encryptedToken = encryptSessionToken(sessionToken)
                        if (encryptedToken == null) {
                            logSessionCredsWarningOnce("Failed to encrypt session token; clearing stored credentials to avoid mismatch")
                            cachedTokenPair = null
                            sessionPrefs.edit()
                                .remove(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_ID)
                                .remove(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_TOKEN)
                                .remove(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_USER_ID)
                                .apply()
                            return
                        }
                        sessionPrefs.edit()
                            .putString(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_ID, sessionId)
                            .putString(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_TOKEN, encryptedToken)
                            .apply {
                                if (!userId.isNullOrBlank()) {
                                    putString(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_USER_ID, userId)
                                } else {
                                    remove(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_USER_ID)
                                }
                            }
                            .apply()
                        cachedTokenPair = encryptedToken to sessionToken
                    }
                }

                override fun clear() {
                    synchronized(sessionLock) {
                        cachedTokenPair = null
                        sessionPrefs.edit()
                            .remove(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_ID)
                            .remove(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_TOKEN)
                            .remove(ir.coffevista.vista_native.core.common.SessionCredentialsProvider.KEY_SESSION_USER_ID)
                            .apply()
                    }
                }
            }
        ir.coffevista.vista_native.core.designsystem.component.VistaDirectShareRegistry.current =
            directShareGateway
        ir.coffevista.vista_native.features.feed.ui.components.FeedVideoPlaybackCoordinator
            .configureHttpClient(externalMediaClient)
        ir.coffevista.vista_native.crash.VistaCrashReporter.install(this)
        ir.coffevista.vista_native.worker.MediaRetentionWorker.schedule(this)
    }

    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient(externalMediaClient)
        .components {
            add(LocalVideoThumbnailFetcher.Factory(this@VistaApplication))
            if (Build.VERSION.SDK_INT >= 28) {
                add(ImageDecoderDecoder.Factory())
            } else {
                add(GifDecoder.Factory())
            }
        }
        .build()
}

private class LocalVideoThumbnailFetcher(
    private val context: Context,
    private val uri: Uri,
    private val options: Options,
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val widthPx = options.size.width.pxOrElse { 320 }
        val heightPx = options.size.height.pxOrElse { 320 }
        val targetPx = minOf(widthPx, heightPx).coerceIn(128, 720)
        val bitmap = loadVistaLocalMediaThumbnail(
            context = context,
            uri = uri,
            isVideo = true,
            targetSizePx = targetPx,
        ) ?: return null
        return DrawableResult(
            drawable = BitmapDrawable(context.resources, bitmap),
            isSampled = true,
            dataSource = DataSource.DISK,
        )
    }

    class Factory(
        private val context: Context,
    ) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            if (!isLocalVideoUri(data)) return null
            return LocalVideoThumbnailFetcher(context, data, options)
        }

        private fun isLocalVideoUri(uri: Uri): Boolean {
            val scheme = uri.scheme?.lowercase() ?: return false
            if (scheme == "content") {
                val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
                if (mime.startsWith("video/", ignoreCase = true)) return true
                return uri.toString().contains("/video/", ignoreCase = true)
            }
            if (scheme == "file") {
                val ext = VistaMediaBrowserHelpers.extensionFromFileName(uri.path.orEmpty())
                return ext in VistaMediaBrowserHelpers.CHAT_ALLOWED_VIDEO_EXTENSIONS ||
                    ext in setOf("avi", "flv", "wmv", "ts")
            }
            return false
        }
    }
}

private const val SESSION_CREDS_KEY_ALIAS = "vista_active_session_creds_aes_v1"
private const val TOKEN_ENC_PREFIX = "v1:"
private const val KEYSTORE_PROVIDER_NAME = "AndroidKeyStore"
private const val AES_GCM_MODE = "AES/GCM/NoPadding"

private val sessionCredsKeyLock = Any()

@Volatile
private var cachedSessionCredsKey: javax.crypto.SecretKey? = null

private val sessionCredsWarningLogged = java.util.concurrent.atomic.AtomicBoolean(false)

private fun logSessionCredsWarningOnce(message: String, error: Throwable? = null) {
    if (sessionCredsWarningLogged.compareAndSet(false, true)) {
        android.util.Log.w("VistaSessionCreds", message, error)
    }
}

private fun sanitizeHttpHeaderValue(value: String): String =
    buildString(value.length) {
        for (ch in value) {
            if (ch in '\u0020'..'\u007E') {
                append(ch)
            }
        }
    }.trim()

private fun getOrCreateSessionCredsKey(): javax.crypto.SecretKey? {
    cachedSessionCredsKey?.let { return it }
    return synchronized(sessionCredsKeyLock) {
        cachedSessionCredsKey?.let { return@synchronized it }
        runCatching {
            val keyStore = java.security.KeyStore.getInstance(KEYSTORE_PROVIDER_NAME).apply { load(null) }
            val existing = runCatching {
                keyStore.getKey(SESSION_CREDS_KEY_ALIAS, null) as? javax.crypto.SecretKey
            }.getOrNull()
            if (existing != null) {
                cachedSessionCredsKey = existing
                return@runCatching existing
            }
            val generator = javax.crypto.KeyGenerator.getInstance(
                android.security.keystore.KeyProperties.KEY_ALGORITHM_AES,
                KEYSTORE_PROVIDER_NAME,
            )
            generator.init(
                android.security.keystore.KeyGenParameterSpec.Builder(
                    SESSION_CREDS_KEY_ALIAS,
                    android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or android.security.keystore.KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            generator.generateKey().also { generated -> cachedSessionCredsKey = generated }
        }.onFailure { err ->
            logSessionCredsWarningOnce("Failed to access or generate session Keystore key", err)
        }.getOrNull()
    }
}

private fun encryptSessionToken(plainToken: String): String? = runCatching {
    val key = getOrCreateSessionCredsKey() ?: return@runCatching null
    val cipher = javax.crypto.Cipher.getInstance(AES_GCM_MODE)
    cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, key)
    val encrypted = cipher.doFinal(plainToken.toByteArray(Charsets.UTF_8))
    val ivB64 = android.util.Base64.encodeToString(cipher.iv, android.util.Base64.NO_WRAP)
    val bodyB64 = android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP)
    "$TOKEN_ENC_PREFIX$ivB64.$bodyB64"
}.onFailure { err ->
    if (err is java.security.InvalidKeyException || err is java.security.UnrecoverableKeyException) {
        synchronized(sessionCredsKeyLock) { cachedSessionCredsKey = null }
    }
    logSessionCredsWarningOnce("Failed to encrypt session token", err)
}.getOrNull()

private fun decryptSessionToken(encoded: String): String? = runCatching {
    if (!encoded.startsWith(TOKEN_ENC_PREFIX)) return@runCatching null
    val parts = encoded.removePrefix(TOKEN_ENC_PREFIX).split('.')
    if (parts.size != 2) return@runCatching null
    val iv = android.util.Base64.decode(parts[0], android.util.Base64.NO_WRAP)
    val ciphertext = android.util.Base64.decode(parts[1], android.util.Base64.NO_WRAP)
    val key = getOrCreateSessionCredsKey() ?: return@runCatching null
    val cipher = javax.crypto.Cipher.getInstance(AES_GCM_MODE)
    cipher.init(javax.crypto.Cipher.DECRYPT_MODE, key, javax.crypto.spec.GCMParameterSpec(128, iv))
    String(cipher.doFinal(ciphertext), Charsets.UTF_8).takeIf(String::isNotBlank)
}.onFailure { err ->
    if (err is java.security.InvalidKeyException || err is java.security.UnrecoverableKeyException) {
        synchronized(sessionCredsKeyLock) { cachedSessionCredsKey = null }
    }
    logSessionCredsWarningOnce("Failed to decrypt session token", err)
}.getOrNull()
