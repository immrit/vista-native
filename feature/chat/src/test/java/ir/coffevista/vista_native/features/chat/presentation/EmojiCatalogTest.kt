package ir.coffevista.vista_native.features.chat.presentation

import ir.coffevista.vista_native.features.chat.presentation.components.EmojiCatalog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiCatalogTest {

    @Test
    fun `emoji catalog contains standard categories`() {
        val categories = EmojiCatalog.categories
        assertTrue("Categories should not be empty", categories.isNotEmpty())

        val categoryIds = categories.map { it.id }
        assertTrue(categoryIds.contains("smileys"))
        assertTrue(categoryIds.contains("people"))
        assertTrue(categoryIds.contains("animals"))
        assertTrue(categoryIds.contains("food"))
        assertTrue(categoryIds.contains("travel"))
        assertTrue(categoryIds.contains("activities"))
        assertTrue(categoryIds.contains("objects"))
        assertTrue(categoryIds.contains("symbols"))
        assertTrue(categoryIds.contains("flags"))
    }

    @Test
    fun `categories have valid emoji lists and non-empty icons`() {
        EmojiCatalog.categories.forEach { category ->
            assertTrue(category.id.isNotBlank())
            assertTrue(category.icon.isNotBlank())
            assertTrue(category.title.isNotBlank())
            assertTrue("Category ${category.id} should have emojis", category.emojis.isNotEmpty())
        }
    }

    @Test
    fun `search returns relevant emojis for persian and english queries`() {
        val laughResults = EmojiCatalog.search("خنده")
        assertTrue(laughResults.contains("😂"))

        val loveResults = EmojiCatalog.search("love")
        assertTrue(loveResults.contains("❤️") || loveResults.contains("😍"))

        val heartResults = EmojiCatalog.search("قلب")
        assertTrue(heartResults.contains("❤️"))

        val fireResults = EmojiCatalog.search("fire")
        assertTrue(fireResults.contains("🔥"))

        val emptyResults = EmojiCatalog.search("")
        assertTrue(emptyResults.isEmpty())

        val danceResults = EmojiCatalog.search("dance")
        assertTrue(danceResults.contains("🧑‍🩰"))

        val tiredResults = EmojiCatalog.search("خسته")
        assertTrue(tiredResults.contains("🫪"))

        val musicResults = EmojiCatalog.search("موسیقی")
        assertTrue(musicResults.contains("🪊") && musicResults.contains("🪎"))
    }

    @Test
    fun `catalog includes full telegram emoji set without blanks`() {
        val allEmojis = EmojiCatalog.categories.flatMap { it.emojis }
        assertTrue("Expected full Telegram catalog (>=1870), got ${allEmojis.size}", allEmojis.size >= 1870)
        assertTrue(allEmojis.all { it.isNotBlank() })
        assertTrue(allEmojis.contains("🤩"))
        assertTrue(allEmojis.contains("🫠"))
        assertTrue(allEmojis.contains("🤭"))
        assertTrue(allEmojis.contains("🇮🇷"))
        assertTrue(allEmojis.contains("🇿🇼"))
    }

    @Test
    fun `skin tone variants resolve base and toned emojis to 6 telegram items`() {
        val thumbsUp = EmojiCatalog.skinToneVariants("👍")
        assertTrue(thumbsUp != null && thumbsUp.size == 6)
        assertTrue(thumbsUp!!.first() == "👍")
        assertTrue(thumbsUp.contains("👍🏽"))

        val tonedLookup = EmojiCatalog.skinToneVariants("👍🏽")
        assertTrue(tonedLookup == thumbsUp)

        assertTrue(EmojiCatalog.stripSkinTone("🙏🏿") == "🙏")
        assertTrue(EmojiCatalog.skinToneVariants("❤️") == null)
    }
}
