package ir.coffevista.vista_native.features.chat.data.repository

import ir.coffevista.vista_native.features.chat.domain.model.BlockStatus
import ir.coffevista.vista_native.features.chat.domain.model.DuelPreview
import ir.coffevista.vista_native.features.chat.domain.model.DuelPreviewPlayer
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.Mutex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineFirstChatRepositoryCacheTest {
    @Test
    fun `stripedMutexFor always returns the exact same bounded mutex for the same key`() {
        val stripes = Array(64) { Mutex() }
        val first = stripedMutexFor(stripes, "acc-1:conv-42")
        val second = stripedMutexFor(stripes, "acc-1:conv-42")
        assertSame(first, second)
        val negativeHash = stripedMutexFor(stripes, "polygenelubricants")
        assertTrue(stripes.any { it === negativeHash })
    }

    @Test
    fun `pruneDuelPreviewCache evicts expired and oldest entries beyond max size`() {
        val cache = ConcurrentHashMap<String, Pair<Long, DuelPreview>>()
        fun preview(id: String) = DuelPreview(
            matchId = id,
            status = "waiting",
            player1 = DuelPreviewPlayer(id = "p1", name = "Player 1"),
        )
        cache["expired"] = 1_000L to preview("expired")
        cache["old"] = 95_000L to preview("old")
        cache["mid"] = 98_000L to preview("mid")
        cache["new"] = 99_500L to preview("new")

        pruneDuelPreviewCache(cache, nowMillis = 100_000L, maxSize = 2, maxTtlMillis = 10_000L)

        assertEquals(2, cache.size)
        assertFalse(cache.containsKey("expired"))
        assertFalse(cache.containsKey("old"))
        assertTrue(cache.containsKey("mid"))
        assertTrue(cache.containsKey("new"))
    }

    @Test
    fun `pruneBlockStatusCache evicts expired and oldest entries beyond max size`() {
        val cache = ConcurrentHashMap<String, CachedBlockStatus>()
        val status = BlockStatus(isBlocked = false, isBlockedBy = false)
        cache["expired"] = CachedBlockStatus(status, cachedAtEpochMillis = 1_000L)
        cache["old"] = CachedBlockStatus(status, cachedAtEpochMillis = 95_000L)
        cache["mid"] = CachedBlockStatus(status, cachedAtEpochMillis = 98_000L)
        cache["new"] = CachedBlockStatus(status, cachedAtEpochMillis = 99_500L)

        pruneBlockStatusCache(cache, nowMillis = 100_000L, maxSize = 2, maxTtlMillis = 10_000L)

        assertEquals(2, cache.size)
        assertFalse(cache.containsKey("expired"))
        assertFalse(cache.containsKey("old"))
        assertTrue(cache.containsKey("mid"))
        assertTrue(cache.containsKey("new"))
    }
}
