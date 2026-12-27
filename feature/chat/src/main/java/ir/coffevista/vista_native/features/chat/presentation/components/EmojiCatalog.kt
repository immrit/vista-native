package ir.coffevista.vista_native.features.chat.presentation.components

import android.content.Context
import androidx.compose.runtime.Immutable

@Immutable
data class EmojiCategory(
    val id: String,
    val icon: String,
    val title: String,
    val emojis: List<String>,
)

object EmojiCatalog {
    val categories: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "smileys",
            icon = "😀",
            title = "شکلک‌ها و احساسات",
            emojis = TelegramEmojiData.smileys,
        ),
        EmojiCategory(
            id = "people",
            icon = "🖐️",
            title = "اشخاص و ژست‌ها",
            emojis = TelegramEmojiData.people,
        ),
        EmojiCategory(
            id = "animals",
            icon = "🐻",
            title = "حیوانات و طبیعت",
            emojis = TelegramEmojiData.animals,
        ),
        EmojiCategory(
            id = "food",
            icon = "🍔",
            title = "غذا و نوشیدنی",
            emojis = TelegramEmojiData.food,
        ),
        EmojiCategory(
            id = "travel",
            icon = "🚗",
            title = "سفر و مکان‌ها",
            emojis = TelegramEmojiData.travel,
        ),
        EmojiCategory(
            id = "activities",
            icon = "⚽",
            title = "ورزش و فعالیت‌ها",
            emojis = TelegramEmojiData.activities,
        ),
        EmojiCategory(
            id = "objects",
            icon = "💡",
            title = "اشیاء و ابزار",
            emojis = TelegramEmojiData.objects,
        ),
        EmojiCategory(
            id = "symbols",
            icon = "❤️",
            title = "قلب‌ها و نمادها",
            emojis = TelegramEmojiData.symbols,
        ),
        EmojiCategory(
            id = "flags",
            icon = "🏳️",
            title = "پرچم‌ها",
            emojis = TelegramEmojiData.flags,
        ),
    )

    private val searchIndex: Map<String, List<String>> = mapOf(
        "خنده" to listOf("😂", "🤣", "😀", "😃", "😄", "😁", "😆", "😅", "😹"),
        "لبخند" to listOf("😊", "🙂", "😉", "😌", "😇", "😸"),
        "گریه" to listOf("😭", "😢", "😥", "😰", "😿", "🥹", "🥺"),
        "عشق" to listOf("❤️", "😍", "🥰", "😘", "💖", "💗", "💓", "💘", "💌", "🫶", "😻"),
        "قلب" to listOf("❤️", "🩷", "🧡", "💛", "💚", "💙", "🩵", "💜", "🤎", "🖤", "🤍", "💔", "💖", "💗", "💓", "💞"),
        "آتش" to listOf("🔥", "💥", "❤️‍🔥"),
        "خفن" to listOf("😎", "🔥", "💯", "🤙", "🤘"),
        "دست" to listOf("👍", "👎", "👏", "🙌", "👐", "🤲", "🤝", "🙏", "✌️", "🤞", "🤟", "👋", "🖐️", "✋"),
        "تایید" to listOf("👍", "✅", "✔️", "☑️", "👌", "💯"),
        "موافق" to listOf("👍", "👌", "👏", "🤝"),
        "مخالف" to listOf("👎", "❌", "🙅", "🙅‍♂️", "🙅‍♀️"),
        "جشن" to listOf("🎉", "🥳", "🎊", "🍾", "🥂", "🎂", "🎈"),
        "تولد" to listOf("🎂", "🎉", "🎁", "🎈", "🥳"),
        "تبریک" to listOf("🎉", "👏", "💐", "🍾", "🥂", "🎊"),
        "سلام" to listOf("👋", "🙋", "🙋‍♂️", "🙋‍♀️", "🤝"),
        "خداحافظ" to listOf("👋", "🚶", "🏃"),
        "خواب" to listOf("😴", "🥱", "💤", "🛌", "🫩", "🫪"),
        "خسته" to listOf("🥱", "😫", "😩", "😮‍💨", "🫩", "🫪"),
        "رقص" to listOf("💃", "🕺", "👯", "👯‍♂️", "👯‍♀️", "🧑‍🩰"),
        "درخت" to listOf("🌲", "🌳", "🌴", "🫍"),
        "موسیقی" to listOf("🎵", "🎶", "🎼", "🎸", "🎹", "🎺", "🎻", "🪕", "🪈", "🪊", "🪎"),
        "ساز" to listOf("🎸", "🎹", "🎺", "🎻", "🪕", "🪈", "🪊", "🪎"),
        "انگشت" to listOf("☝️", "👆", "👇", "👈", "👉", "🫵", "🤌", "🤏", "🫯"),
        "امنیت" to listOf("🔒", "🔐", "🔑", "🛡️", "🫯"),
        "تعجب" to listOf("😮", "😲", "😯", "🤯", "😳", "😱", "🫣"),
        "فکر" to listOf("🤔", "🧐", "💭"),
        "عصبانی" to listOf("😡", "😠", "🤬", "😤", "👿"),
        "غم" to listOf("😔", "😞", "😢", "😭", "💔", "🙁", "☹️"),
        "گل" to listOf("🌹", "🌸", "💐", "🌺", "🌻", "🌼", "🌷", "🥀"),
        "غذا" to listOf("🍕", "🍔", "🍟", "🌭", "🥪", "🌮", "🌯", "🥩", "🍗"),
        "چای" to listOf("🫖", "🍵", "☕"),
        "قهوه" to listOf("☕"),
        "پول" to listOf("💰", "💵", "🪙", "💳", "🤑", "💸"),
        "ماشین" to listOf("🚗", "🏎️", "🚕", "🚙", "🚘"),
        "ورزش" to listOf("⚽", "🏀", "🎾", "🏐", "🏋️", "🚴", "🏃"),
        "ایران" to listOf("🇮🇷"),
        "smile" to listOf("😀", "😃", "😄", "😁", "😊", "🙂"),
        "laugh" to listOf("😂", "🤣", "😆", "😅"),
        "love" to listOf("❤️", "😍", "🥰", "😘", "💖", "💕", "🫶"),
        "heart" to listOf("❤️", "🩷", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "💔", "💖"),
        "fire" to listOf("🔥", "❤️‍🔥", "💥"),
        "thumbs" to listOf("👍", "👎"),
        "party" to listOf("🎉", "🥳", "🎊", "🎈"),
        "cry" to listOf("😭", "😢", "🥺", "😿"),
        "sad" to listOf("😢", "😭", "😔", "😞", "🙁", "💔"),
        "angry" to listOf("😡", "😠", "🤬", "😤"),
        "think" to listOf("🤔", "🧐"),
        "cool" to listOf("😎", "🤙", "🤘", "🕶️"),
        "ok" to listOf("👌", "👍", "✅", "🆗"),
        "dance" to listOf("💃", "🕺", "👯", "🧑‍🩰"),
        "tired" to listOf("🥱", "😫", "😩", "😮‍💨", "🫩", "🫪"),
        "music" to listOf("🎵", "🎶", "🎼", "🎸", "🎹", "🎺", "🎻", "🪕", "🪈", "🪊", "🪎"),
        "tree" to listOf("🌲", "🌳", "🌴", "🫍"),
    )

    private val skinToneChars = setOf('\uD83C') // surrogate prefix handled via codepoints below

    fun stripSkinTone(emoji: String): String {
        val sb = StringBuilder(emoji.length)
        var i = 0
        while (i < emoji.length) {
            val cp = emoji.codePointAt(i)
            val count = Character.charCount(cp)
            if (cp !in 0x1F3FB..0x1F3FF) {
                sb.append(emoji, i, i + count)
            }
            i += count
        }
        return sb.toString()
    }

    fun skinToneVariants(emoji: String): List<String>? {
        TelegramEmojiData.skinToneVariants[emoji]?.let { return it }
        val base = stripSkinTone(emoji)
        TelegramEmojiData.skinToneVariants[base]?.let { return it }
        val baseNoVs = base.replace("\uFE0F", "")
        return TelegramEmojiData.skinToneVariants.entries.firstOrNull { (k, _) ->
            k.replace("\uFE0F", "") == baseNoVs
        }?.value
    }

    fun search(query: String): List<String> {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        val results = linkedSetOf<String>()

        searchIndex.forEach { (keyword, emojis) ->
            if (keyword.contains(trimmed) || trimmed.contains(keyword)) {
                results.addAll(emojis)
            }
        }

        categories.forEach { category ->
            if (category.title.lowercase().contains(trimmed)) {
                results.addAll(category.emojis.take(24))
            }
        }

        return results.toList()
    }
}

class RecentEmojiStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun getRecent(): List<String> {
        val saved = prefs.getString(KEY_RECENTS, null) ?: return defaultRecents
        val list = saved.split(",").filter { it.isNotBlank() }
        return if (list.isEmpty()) defaultRecents else list
    }

    fun addRecent(emoji: String) {
        val current = getRecent().toMutableList()
        current.remove(emoji)
        current.add(0, emoji)
        val capped = current.take(36)
        prefs.edit().putString(KEY_RECENTS, capped.joinToString(",")).apply()
    }

    fun getPreferredSkinTones(): Map<String, String> {
        val saved = prefs.getString(KEY_SKIN_TONES, null) ?: return emptyMap()
        if (saved.isBlank()) return emptyMap()
        val map = mutableMapOf<String, String>()
        saved.split("|").forEach { entry ->
            val sep = entry.indexOf('=')
            if (sep > 0 && sep < entry.lastIndex) {
                map[entry.substring(0, sep)] = entry.substring(sep + 1)
            }
        }
        return map
    }

    fun setPreferredSkinTone(baseEmoji: String, selectedEmoji: String) {
        val map = getPreferredSkinTones().toMutableMap()
        if (baseEmoji == selectedEmoji) {
            map.remove(baseEmoji)
        } else {
            map[baseEmoji] = selectedEmoji
        }
        val encoded = map.entries.joinToString("|") { "${it.key}=${it.value}" }
        prefs.edit().putString(KEY_SKIN_TONES, encoded).apply()
    }

    private companion object {
        const val PREF_NAME = "vista_recent_emojis"
        const val KEY_RECENTS = "recents_list"
        const val KEY_SKIN_TONES = "preferred_skin_tones"
        val defaultRecents = listOf(
            "😂", "❤️", "😍", "👍", "🔥", "😭", "😊", "🥰",
            "🎉", "🙏", "😎", "🤔", "✨", "💯", "👏", "🤣",
            "😘", "😉", "🙌", "😁", "💔", "🥺", "😴", "👌",
        )
    }
}
