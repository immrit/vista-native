package ir.coffevista.vista_native.features.profile.settings.notifications

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/** Mirrors Flutter's authenticated `/me/notification-settings` contract. */
interface NotificationSettingsApi {
    @GET("v1/me/notification-settings")
    suspend fun getSettings(): Response<NotificationSettingsDto>

    @POST("v1/me/notification-settings")
    suspend fun updateSettings(
        @Body settings: NotificationSettingsDto,
    ): Response<Unit>
}

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class NotificationSettingsDto(
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val push_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val message_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val mention_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val like_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val comment_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val follow_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val story_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val suggest_notifications: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val show_message_preview: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val in_app_chat_sounds: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val sound_enabled: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val vibration_enabled: Boolean = true,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val quiet_hours_enabled: Boolean = false,
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val quiet_hours_start: String = "22:00",
    @EncodeDefault(EncodeDefault.Mode.ALWAYS) val quiet_hours_end: String = "08:00",
) {
    val socialEnabled: Boolean
        get() = like_notifications && comment_notifications && follow_notifications && story_notifications

    fun withSocialEnabled(value: Boolean): NotificationSettingsDto = copy(
        like_notifications = value,
        comment_notifications = value,
        follow_notifications = value,
        story_notifications = value,
    )
}
