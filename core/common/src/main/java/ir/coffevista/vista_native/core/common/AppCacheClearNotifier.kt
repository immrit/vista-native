package ir.coffevista.vista_native.core.common

import java.util.concurrent.CopyOnWriteArrayList

/**
 * Lightweight cross-module notification bus used when [AppCacheManager] deletes
 * files under `filesDir/chat_downloads` so Room download tasks can be reconciled
 * immediately without introducing module cycles.
 */
object AppCacheClearNotifier {
    private val chatDownloadsListeners = CopyOnWriteArrayList<() -> Unit>()

    fun registerChatDownloadsListener(listener: () -> Unit): () -> Unit {
        chatDownloadsListeners.add(listener)
        return { chatDownloadsListeners.remove(listener) }
    }

    fun notifyChatDownloadsCleared() {
        chatDownloadsListeners.forEach { listener ->
            runCatching { listener() }
        }
    }
}
