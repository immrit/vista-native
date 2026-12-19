package ir.coffevista.vista_native.features.chat.data.local

import android.content.Context
import android.content.SharedPreferences

/**
 * ذخیره محلی شناسهٔ هش‌شدهٔ آیتم‌های پنهان‌شده در حافظه کلیدی چت.
 * هیچ متن خامی ذخیره نمی‌شود تا حریم خصوصی پیام‌ها کاملاً حفظ بماند.
 */
class ChatMemoryDismissStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hiddenIdsForConversation(conversationId: String): Set<String> =
        prefs.getStringSet(key(conversationId), emptySet()).orEmpty().toSet()

    fun dismiss(conversationId: String, itemId: String): Set<String> {
        val next = hiddenIdsForConversation(conversationId) + itemId
        prefs.edit().putStringSet(key(conversationId), next).apply()
        return next
    }

    fun clearForConversation(conversationId: String) {
        prefs.edit().remove(key(conversationId)).apply()
    }

    private fun key(conversationId: String): String = "hidden_$conversationId"

    private companion object {
        const val PREFS_NAME = "vista_chat_memory_hidden"
    }
}
