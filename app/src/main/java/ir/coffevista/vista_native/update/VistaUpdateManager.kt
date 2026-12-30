package ir.coffevista.vista_native.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.coffevista.vista_native.core.common.StoreBillingConfig
import ir.coffevista.vista_native.core.common.StoreChannel
import ir.coffevista.vista_native.core.network.InternalApi
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Request
import org.json.JSONObject

data class UpdateCheckResult(
    val updateAvailable: Boolean,
    val versionCode: Int = 0,
    val downloadUrl: String? = null,
    val versionName: String? = null,
    val releaseNotes: String? = null,
    val fileSizeBytes: Long = 0L,
    val isMandatory: Boolean = false,
    val minSupportedVersionCode: Int = 1,
    val sha256: String? = null,
)

@Singleton
class VistaUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
    @InternalApi private val callFactory: Call.Factory,
    private val storeBillingConfig: StoreBillingConfig = StoreBillingConfig(),
) {
    private companion object {
        const val TAG = "VistaUpdateManager"
        const val BAZAAR_PACKAGE = "com.farsitel.bazaar"
        const val MYKET_PACKAGE = "ir.mservices.market"
        const val FALLBACK_DIRECT_URL = "https://cafevista.ir"
        val ALLOWED_DOWNLOAD_HOSTS = setOf(
            "cafevista.ir",
            "www.cafevista.ir",
            "dl.cafevista.ir",
            "coffevista.ir",
            "www.coffevista.ir",
            "dl.coffevista.ir",
        )
    }

    suspend fun checkForUpdate(backendBaseUrl: String, currentVersionCode: Long, flavor: String): UpdateCheckResult {
        return withContext(Dispatchers.IO) {
            runCatching {
                val url = "$backendBaseUrl/api/v1/system/check-update?version_code=$currentVersionCode&flavor=$flavor"
                val request = Request.Builder().url(url).build()
                callFactory.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@runCatching UpdateCheckResult(updateAvailable = false)
                    }
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val available = json.optBoolean("update_available", false)
                    if (!available) {
                        return@runCatching UpdateCheckResult(updateAvailable = false)
                    }
                    val v = json.optJSONObject("app_version")
                    val remoteVersionCode = v?.optInt("version_code", 0) ?: 0
                    if (remoteVersionCode.toLong() <= currentVersionCode) {
                        return@runCatching UpdateCheckResult(updateAvailable = false)
                    }
                    val rawDownloadUrl = v?.optString("download_url")?.takeIf(String::isNotBlank)
                    val safeDownloadUrl = rawDownloadUrl?.takeIf(::isAllowedUpdateDownloadUrl)
                    UpdateCheckResult(
                        updateAvailable = true,
                        versionCode = remoteVersionCode,
                        downloadUrl = safeDownloadUrl,
                        versionName = v?.optString("version_name")?.takeIf(String::isNotBlank),
                        releaseNotes = v?.optString("release_notes")?.takeIf(String::isNotBlank),
                        fileSizeBytes = v?.optLong("file_size_bytes", 0L) ?: 0L,
                        isMandatory = v?.optBoolean("is_mandatory", false) ?: false,
                        minSupportedVersionCode = v?.optInt("min_supported_version_code", 1) ?: 1,
                        sha256 = v?.optString("sha256")?.takeIf(String::isNotBlank),
                    )
                }
            }.getOrElse { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Failed to check for updates", e)
                UpdateCheckResult(updateAvailable = false)
            }
        }
    }

    fun openStoreForUpdate(downloadUrl: String? = null): Boolean {
        val packageName = context.packageName
        return when (storeBillingConfig.channel) {
            StoreChannel.Myket -> openStoreUri(
                appUri = "myket://details?id=$packageName",
                appPackage = MYKET_PACKAGE,
                webUrl = "https://myket.ir/app/$packageName",
            )
            StoreChannel.Direct -> openWebUrl(
                downloadUrl?.takeIf(::isAllowedUpdateDownloadUrl) ?: FALLBACK_DIRECT_URL,
            )
            StoreChannel.Bazaar -> openStoreUri(
                appUri = "bazaar://details?id=$packageName",
                appPackage = BAZAAR_PACKAGE,
                webUrl = "https://cafebazaar.ir/app/$packageName",
            )
        }
    }

    internal fun isAllowedUpdateDownloadUrl(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        val uri = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrEmpty()) return false
        if (uri.port != -1 && uri.port != 443) return false
        val host = uri.host?.lowercase()?.trimEnd('.') ?: return false
        return host in ALLOWED_DOWNLOAD_HOSTS
    }

    private fun openStoreUri(appUri: String, appPackage: String, webUrl: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(appUri)
                setPackage(appPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.recoverCatching {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        }.getOrDefault(false)
    }

    private fun openWebUrl(url: String): Boolean {
        return runCatching {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        }.getOrDefault(false)
    }
}
