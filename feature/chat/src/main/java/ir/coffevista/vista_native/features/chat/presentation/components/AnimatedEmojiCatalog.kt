package ir.coffevista.vista_native.features.chat.presentation.components

import android.content.Context
import android.util.LruCache
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedInputStream
import java.util.zip.GZIPInputStream

/**
 * Index and gzipped-Lottie (.tgs) loader for bundled Telegram animated emoji
 * under `assets/emoji/animated` (synced by `tools/emoji/fetch_animated_emoji.py`).
 */
object AnimatedEmojiCatalog {
    private const val DIR = "emoji/animated"
    private const val MAX_CACHED_COMPOSITIONS = 48
    private const val OUTCOME_COUNT = 6
    private val OUTCOME_BASE_KEYS = setOf("1f3b2", "1f3af", "1f3b3")

    @Volatile
    private var available: Set<String>? = null

    private val compositionCache by lazy {
        LruCache<String, LottieComposition>(MAX_CACHED_COMPOSITIONS)
    }

    fun hasAnimation(context: Context, emoji: String): Boolean {
        val index = available ?: loadIndex(context)
        return resolveKey(index, emoji) != null
    }

    fun isOutcomeEmoji(emoji: String): Boolean =
        candidateKeys(emoji).any { it in OUTCOME_BASE_KEYS }

    fun assetPathFor(context: Context, emoji: String, seedKey: String = ""): String? {
        val index = available ?: loadIndex(context)
        val key = resolveKey(index, emoji, seedKey) ?: return null
        return "$DIR/$key.tgs"
    }

    internal fun resolveKey(
        index: Set<String>,
        emoji: String,
        seedKey: String = "",
    ): String? {
        val baseKey = candidateKeys(emoji).firstOrNull { it in index } ?: return null
        if (baseKey in OUTCOME_BASE_KEYS && seedKey.isNotBlank()) {
            val outcome = ((seedKey.hashCode() and 0x7FFFFFFF) % OUTCOME_COUNT) + 1
            val outcomeKey = "${baseKey}_$outcome"
            if (outcomeKey in index) return outcomeKey
        }
        return baseKey
    }

    fun cachedComposition(assetPath: String): LottieComposition? =
        compositionCache.get(assetPath)

    suspend fun loadComposition(context: Context, assetPath: String): LottieComposition? {
        compositionCache.get(assetPath)?.let { return it }
        return withContext(Dispatchers.IO) {
            compositionCache.get(assetPath)?.let { return@withContext it }
            runCatching {
                context.applicationContext.assets.open(assetPath).use { raw ->
                    val stream = if (assetPath.endsWith(".tgs", ignoreCase = true)) {
                        GZIPInputStream(BufferedInputStream(raw))
                    } else {
                        BufferedInputStream(raw)
                    }
                    stream.use { s ->
                        LottieCompositionFactory.fromJsonInputStreamSync(s, assetPath).value
                    }
                }
            }.getOrNull()?.also { loaded ->
                compositionCache.put(assetPath, loaded)
            }
        }
    }

    internal fun candidateKeys(emoji: String): List<String> {
        val codePoints = mutableListOf<Int>()
        var i = 0
        while (i < emoji.length) {
            val cp = emoji.codePointAt(i)
            codePoints += cp
            i += Character.charCount(cp)
        }
        val full = codePoints.joinToString("_") { it.toString(16) }
        val stripped = codePoints.filter { it != 0xFE0F }.joinToString("_") { it.toString(16) }
        val skinToneStripped = codePoints
            .filter { it != 0xFE0F && it !in 0x1F3FB..0x1F3FF }
            .joinToString("_") { it.toString(16) }
        return listOf(full, stripped, skinToneStripped).filter { it.isNotEmpty() }.distinct()
    }

    private fun loadIndex(context: Context): Set<String> = synchronized(this) {
        available ?: runCatching {
            val text = context.applicationContext.assets.open("$DIR/index.json")
                .bufferedReader().use { it.readText() }
            val array = JSONArray(text)
            buildSet { for (n in 0 until array.length()) add(array.getString(n)) }
        }.getOrDefault(emptySet()).also { available = it }
    }
}
