package ir.coffevista.vista_native.features.profile.settings

import ir.coffevista.vista_native.features.profile.settings.notifications.NotificationSettingsDto
import ir.coffevista.vista_native.features.profile.settings.privacy.PrivacySettingsDto
import ir.coffevista.vista_native.features.profile.settings.privacy.StorySettingsDto
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsSerializationTest {
    @Test
    fun `settings dtos always serialize default values even without global encodeDefaults`() {
        val defaultJson = Json { ignoreUnknownKeys = true }

        val privacy = defaultJson.encodeToString(PrivacySettingsDto())
        assertTrue(privacy.contains("\"is_private\":false"))
        assertTrue(privacy.contains("\"last_seen_visibility\":\"everyone\""))
        assertTrue(privacy.contains("\"read_receipts\":true"))
        assertTrue(privacy.contains("\"allow_ai_profile_analysis\":true"))

        val notif = defaultJson.encodeToString(NotificationSettingsDto())
        assertTrue(notif.contains("\"push_notifications\":true"))
        assertTrue(notif.contains("\"message_notifications\":true"))
        assertTrue(notif.contains("\"quiet_hours_enabled\":false"))
        assertTrue(notif.contains("\"quiet_hours_start\":\"22:00\""))

        val story = defaultJson.encodeToString(StorySettingsDto())
        assertTrue(story.contains("\"reply_permission\":\"everyone\""))
    }
}
