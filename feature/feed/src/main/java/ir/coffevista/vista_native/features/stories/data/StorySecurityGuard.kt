package ir.coffevista.vista_native.features.stories.data

import android.content.Context
import android.net.Uri
import android.system.Os
import java.io.File
import java.net.URI
import java.util.Locale

object StorySecurityGuard {

    private val UUID_REGEX = Regex(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
    )

    private val FORBIDDEN_SCHEME_PREFIXES = listOf(
        "javascript:",
        "data:",
        "vbscript:",
        "file:",
        "content:",
        "intent:",
        "about:",
        "blob:",
        "jar:",
    )

    private val BIDI_OR_ZERO_WIDTH_REGEX = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF]")
    private val IPV4_REGEX = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$")

    fun isValidUuid(value: String?): Boolean {
        val candidate = value?.trim().orEmpty()
        return candidate.length == 36 && UUID_REGEX.matches(candidate)
    }

    internal fun isPrivateOrLocalHost(rawHost: String?): Boolean {
        val host = rawHost?.trim()?.trim('[', ']')?.lowercase(Locale.ROOT).orEmpty()
        if (host.isBlank()) return true
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return true
        if (host == "::1" || host == "0:0:0:0:0:0:0:1" || host == "::") return true
        val ipv4 = IPV4_REGEX.matchEntire(host)
        if (ipv4 != null) {
            val octets = ipv4.groupValues.drop(1).map { it.toIntOrNull() ?: return true }
            if (octets.any { it !in 0..255 }) return true
            val (a, b) = octets[0] to octets[1]
            return a == 0 ||
                a == 10 ||
                a == 127 ||
                (a == 169 && b == 254) ||
                (a == 172 && b in 16..31) ||
                (a == 192 && b == 168) ||
                (a == 100 && b in 64..127)
        }
        if (host.startsWith("fc") || host.startsWith("fd") || host.startsWith("fe80")) return true
        return false
    }

    internal fun isStrictChildOfDir(target: File, dir: File): Boolean {
        val canonicalTarget = runCatching { target.canonicalPath }.getOrNull() ?: return false
        val canonicalDir = runCatching { dir.canonicalPath }.getOrNull() ?: return false
        val normTarget = normalizePath(canonicalTarget)
        val normDir = normalizePath(canonicalDir)
        if (normTarget.isBlank() || normDir.isBlank()) return false
        return isSameOrChildPath(normTarget, normDir) && !normTarget.equals(normDir, ignoreCase = true)
    }

    internal fun isSafeCanonicalPath(
        canonicalPath: String,
        appDataDir: String,
        allowedAppCacheDirs: List<String>,
    ): Boolean {
        val normTarget = normalizePath(canonicalPath)
        if (normTarget.isBlank()) return false

        val lowerTarget = normTarget.lowercase(Locale.ROOT)
        if (lowerTarget == "/proc" || lowerTarget.startsWith("/proc/") ||
            lowerTarget == "/sys" || lowerTarget.startsWith("/sys/")
        ) {
            return false
        }

        val normDataDir = normalizePath(appDataDir)
        if (normDataDir.isNotBlank() && isSameOrChildPath(normTarget, normDataDir)) {
            return allowedAppCacheDirs.any { allowed ->
                val normAllowed = normalizePath(allowed)
                normAllowed.isNotBlank() && isSameOrChildPath(normTarget, normAllowed)
            }
        }
        return true
    }

    private fun normalizePath(path: String): String {
        val unified = path.trim().replace('\\', '/')
        return if (unified.length > 1) unified.trimEnd('/') else unified
    }

    private fun isSameOrChildPath(target: String, parent: String): Boolean {
        if (target.equals(parent, ignoreCase = true)) return true
        val prefix = if (parent.endsWith("/")) parent else "$parent/"
        return target.startsWith(prefix, ignoreCase = true)
    }

    fun isSafeReadableMediaUri(context: Context, uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        if (scheme != "content" && scheme != "file") return false

        val appDataDir = runCatching {
            File(context.applicationInfo.dataDir).canonicalPath
        }.getOrDefault(context.applicationInfo.dataDir.orEmpty())

        // Restrict readable private-storage paths strictly to dedicated share/camera
        // subdirectories — NEVER whitelist context.cacheDir root (which contains
        // decrypted secret-chat media and authenticated HTTP cache).
        val allowedDirs = listOfNotNull(
            runCatching { File(context.cacheDir, "story_shares").canonicalPath }.getOrNull(),
            runCatching { File(context.cacheDir, "story_uploads").canonicalPath }.getOrNull(),
            runCatching { File(context.cacheDir, "camera").canonicalPath }.getOrNull(),
            runCatching { File(context.cacheDir, "incoming_share").canonicalPath }.getOrNull(),
            runCatching { File(context.cacheDir, "shared_incoming").canonicalPath }.getOrNull(),
            runCatching { context.externalCacheDir?.let { File(it, "story_shares").canonicalPath } }.getOrNull(),
            runCatching { context.externalCacheDir?.let { File(it, "story_uploads").canonicalPath } }.getOrNull(),
            runCatching { context.externalCacheDir?.let { File(it, "camera").canonicalPath } }.getOrNull(),
        )

        if (scheme == "file") {
            val rawPath = uri.path ?: return false
            val canonical = runCatching { File(rawPath).canonicalPath }.getOrNull() ?: return false
            return isSafeCanonicalPath(canonical, appDataDir, allowedDirs)
        }

        // For content:// URIs, inspect underlying file descriptor symlink if backed by a real file
        val pfd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
            ?: return false
        return pfd.use { descriptor ->
            val linkTarget = runCatching { Os.readlink("/proc/self/fd/${descriptor.fd}") }.getOrNull()
            if (linkTarget.isNullOrBlank() || !linkTarget.startsWith("/")) {
                // Pipe / virtual stream from ContentProvider (not a local private file)
                true
            } else {
                val canonical = runCatching { File(linkTarget).canonicalPath }.getOrDefault(linkTarget)
                isSafeCanonicalPath(canonical, appDataDir, allowedDirs)
            }
        }
    }

    fun normalizeSafeHttpUrl(raw: String?, requireHttps: Boolean = false): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.length > 2048) return null
        if (trimmed.any { it <= ' ' || it.isISOControl() }) return null
        if (BIDI_OR_ZERO_WIDTH_REGEX.containsMatchIn(trimmed)) return null

        val lower = trimmed.lowercase(Locale.ROOT)
        if (FORBIDDEN_SCHEME_PREFIXES.any { lower.startsWith(it) }) return null

        val candidate = when {
            lower.startsWith("http://") || lower.startsWith("https://") -> trimmed
            "://" !in lower && '.' in trimmed && !trimmed.startsWith(".") && !trimmed.startsWith("/") ->
                "https://$trimmed"
            else -> return null
        }

        val parsed = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
        if (requireHttps) {
            if (scheme != "https") return null
        } else {
            if (scheme != "http" && scheme != "https") return null
        }
        if (parsed.userInfo != null) return null

        val host = parsed.host?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (host.isBlank() || '.' !in host || host.startsWith(".") || host.endsWith(".")) {
            return null
        }
        if (isPrivateOrLocalHost(host)) return null
        return candidate
    }

    fun normalizeSafeMediaUrl(raw: String?): String? =
        normalizeSafeHttpUrl(raw, requireHttps = true)

    fun extractDisplayHost(rawUrl: String?): String {
        val safe = normalizeSafeHttpUrl(rawUrl) ?: return ""
        val host = runCatching { URI(safe).host.orEmpty() }.getOrDefault("")
        return host.removePrefix("www.")
    }

    fun isSafeInternalStoryDeepLink(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (!trimmed.startsWith("vista://", ignoreCase = true)) return false
        if (trimmed.any { it <= ' ' || it.isISOControl() }) return false
        if (BIDI_OR_ZERO_WIDTH_REGEX.containsMatchIn(trimmed)) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        val allowedHosts = setOf("post", "posts", "profile", "user", "hashtag", "tag", "location", "story", "stories", "reel", "reels")
        return host in allowedHosts
    }

    fun mapReactionEmoji(reaction: String?): String? {
        val clean = reaction?.trim().orEmpty()
        if (clean.isEmpty()) return null
        return when (clean.lowercase(Locale.ROOT)) {
            "unlike", "none", "null" -> null
            "heart", "like", "love" -> "❤️"
            "laugh", "haha", "joy" -> "😂"
            "wow", "surprised" -> "😮"
            "sad", "cry" -> "😢"
            "fire", "lit" -> "🔥"
            "clap" -> "👏"
            "party" -> "🎉"
            "100" -> "💯"
            else -> clean.take(12)
        }
    }
}
