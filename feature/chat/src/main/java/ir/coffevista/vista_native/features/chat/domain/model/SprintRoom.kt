package ir.coffevista.vista_native.features.chat.domain.model

import androidx.compose.runtime.Immutable
import ir.coffevista.vista_native.core.common.toPersianDigits
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Immutable
@Serializable
data class SprintSummaryPayload(
    val type: String = TYPE_SPRINT_SUMMARY,
    @SerialName("room_id") val roomId: String,
    val topic: String,
    val overview: String = "",
    @SerialName("consensus_points") val consensusPoints: List<String> = emptyList(),
    @SerialName("key_quotes") val keyQuotes: List<String> = emptyList(),
    @SerialName("action_items") val actionItems: List<String> = emptyList(),
    @SerialName("message_count") val messageCount: Int = 0,
    @SerialName("participant_count") val participantCount: Int = 1,
    @SerialName("used_ai") val usedAi: Boolean = false,
    @SerialName("generated_at_epoch_ms") val generatedAtEpochMillis: Long = System.currentTimeMillis(),
) {
    companion object {
        const val TYPE_SPRINT_SUMMARY = "sprint_summary"
    }
}

@Immutable
@Serializable
data class SprintRoomPayload(
    val type: String = TYPE_SPRINT_ROOM,
    val id: String,
    @SerialName("post_id") val postId: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("creator_id") val creatorId: String,
    @SerialName("creator_name") val creatorName: String = "کاربر",
    val scope: String = "group",
    val topic: String,
    @SerialName("post_excerpt") val postExcerpt: String = "",
    @SerialName("duration_minutes") val durationMinutes: Int = 60,
    @SerialName("expires_at_epoch_ms") val expiresAtEpochMillis: Long,
    val status: String = STATUS_ACTIVE,
    @SerialName("participant_count") val participantCount: Int = 1,
    val summary: SprintSummaryPayload? = null,
    @SerialName("created_at_epoch_ms") val createdAtEpochMillis: Long = System.currentTimeMillis(),
    @SerialName("updated_at") val updatedAtEpochMillis: Long = System.currentTimeMillis(),
) {
    fun remainingFraction(nowMillis: Long = System.currentTimeMillis()): Float {
        if (status == STATUS_ARCHIVED) return 0f
        val totalMs = (durationMinutes.coerceAtLeast(15) * 60_000L).toFloat()
        val remMs = (expiresAtEpochMillis - nowMillis).coerceAtLeast(0L).toFloat()
        return (remMs / totalMs).coerceIn(0f, 1f)
    }

    fun remainingText(nowMillis: Long = System.currentTimeMillis()): String {
        if (status == STATUS_ARCHIVED) return "بایگانی‌شده"
        val remSec = ((expiresAtEpochMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        if (remSec <= 0L) return "پایان زمان"
        val mins = remSec / 60L
        val secs = remSec % 60L
        return if (mins >= 60L) {
            val h = mins / 60L
            val m = mins % 60L
            "${h.toString().toPersianDigits()} ساعت و ${m.toString().toPersianDigits()} دقیقه"
        } else {
            "${mins.toString().padStart(2, '0').toPersianDigits()}:${secs.toString().padStart(2, '0').toPersianDigits()}"
        }
    }

    companion object {
        const val TYPE_SPRINT_ROOM = "sprint_room"
        const val STATUS_ACTIVE = "active"
        const val STATUS_ARCHIVED = "archived"
    }
}

object SprintRoomCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun createDraftRoom(
        postId: String,
        conversationId: String,
        creatorId: String,
        creatorName: String,
        topic: String,
        postExcerpt: String,
        durationMinutes: Int,
        nowEpochMillis: Long = System.currentTimeMillis(),
        roomId: String = UUID.randomUUID().toString(),
        scope: String = if (postId.isBlank() || postId == conversationId) "group" else "post",
    ): SprintRoomPayload {
        val clampedDur = durationMinutes.coerceIn(15, 180)
        return SprintRoomPayload(
            id = roomId,
            postId = postId.ifBlank { "" },
            conversationId = conversationId,
            creatorId = creatorId,
            creatorName = creatorName.ifBlank { "کاربر" },
            scope = scope,
            topic = topic.trim(),
            postExcerpt = postExcerpt.trim().take(240),
            durationMinutes = clampedDur,
            expiresAtEpochMillis = nowEpochMillis + clampedDur * 60_000L,
            status = SprintRoomPayload.STATUS_ACTIVE,
            participantCount = 1,
            createdAtEpochMillis = nowEpochMillis,
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    fun synthesizeSummary(
        room: SprintRoomPayload,
        messages: List<Message>,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): SprintSummaryPayload {
        val windowStart = room.createdAtEpochMillis - 5_000L
        val windowMsgs = messages.filter { msg ->
            msg.deletedAtEpochMillis == null &&
                msg.createdAtEpochMillis >= windowStart &&
                msg.content is MessageContent.Text &&
                !msg.isSystemNotice &&
                !msg.isSecretHandshakeFrame
        }
        val eligible = windowMsgs
            .mapNotNull { (it.content as? MessageContent.Text)?.value?.trim() }
            .filter { it.length >= 6 && !it.startsWith("{") }
            .distinct()

        val sorted = eligible.sortedByDescending { text ->
            val bonus = if (listOf("باید", "پیشنهاد", "تصمیم", "موافق").any(text::contains)) 60 else 0
            text.length + bonus
        }

        val consensus = sorted.take(3).map { if (it.length > 120) it.take(119) + "…" else it }
            .ifEmpty {
                listOf("گفتگوی متمرکز درباره «${room.topic.take(60)}» جمع‌بندی شد.")
            }
        val quotes = sorted.drop(3).take(2).map { if (it.length > 110) it.take(109) + "…" else it }
        val actions = sorted
            .filter { text -> listOf("باید", "پیشنهاد", "تصمیم", "موافق").any(text::contains) }
            .take(3)
            .map { if (it.length > 110) it.take(109) + "…" else it }
            .ifEmpty { listOf("پیگیری مصوبات در گفتگوی اصلی یا ثبت قول‌نامه توافق") }

        val uniqueSenders = windowMsgs.mapNotNull { it.senderId.takeIf(String::isNotBlank) }.toSet().size
        val participantCount = maxOf(room.participantCount, uniqueSenders.coerceAtLeast(1))

        return SprintSummaryPayload(
            roomId = room.id,
            topic = room.topic,
            overview = "در این اسپرینت درباره «${room.topic.take(60)}» تعداد ${eligible.size} پیام مرور شد.",
            consensusPoints = consensus,
            keyQuotes = quotes,
            actionItems = actions,
            messageCount = eligible.size,
            participantCount = participantCount,
            usedAi = false,
            generatedAtEpochMillis = nowEpochMillis,
        )
    }

    fun serializeRoom(room: SprintRoomPayload): String = json.encodeToString(room)
    fun serializeSummary(summary: SprintSummaryPayload): String = json.encodeToString(summary)

    fun tryParseRoom(raw: String?, transportType: String? = null): SprintRoomPayload? {
        val trimmed = raw?.trim().orEmpty()
        if (!trimmed.startsWith("{")) return null
        val isExplicit = transportType.equals(SprintRoomPayload.TYPE_SPRINT_ROOM, ignoreCase = true) ||
            trimmed.contains(""""type":"sprint_room"""") ||
            trimmed.contains(""""type": "sprint_room"""")
        if (!isExplicit) return null
        return runCatching {
            val parsed = json.decodeFromString(SprintRoomPayload.serializer(), trimmed)
            if (parsed.id.isBlank() || parsed.topic.isBlank()) null else parsed
        }.getOrNull()
    }

    fun tryParseSummary(raw: String?, transportType: String? = null): SprintSummaryPayload? {
        val trimmed = raw?.trim().orEmpty()
        if (!trimmed.startsWith("{")) return null
        val isExplicit = transportType.equals(SprintSummaryPayload.TYPE_SPRINT_SUMMARY, ignoreCase = true) ||
            trimmed.contains(""""type":"sprint_summary"""") ||
            trimmed.contains(""""type": "sprint_summary"""")
        if (!isExplicit) return null
        return runCatching {
            val parsed = json.decodeFromString(SprintSummaryPayload.serializer(), trimmed)
            if (parsed.roomId.isBlank() || parsed.topic.isBlank()) null else parsed
        }.getOrNull()
    }

    fun resolveLatestActiveRoom(messages: List<Message>): SprintRoomPayload? {
        var latestRoom: SprintRoomPayload? = null
        val archivedIds = mutableSetOf<String>()
        for (msg in messages) {
            val raw = when (val c = msg.content) {
                is MessageContent.Structured -> c.payload
                is MessageContent.Text -> c.value
                else -> null
            } ?: continue
            tryParseSummary(raw, msg.transportType)?.let { summary ->
                archivedIds.add(summary.roomId)
            }
            val parsed = tryParseRoom(raw, msg.transportType) ?: continue
            if (latestRoom == null || parsed.updatedAtEpochMillis >= latestRoom.updatedAtEpochMillis) {
                latestRoom = parsed
            }
        }
        return latestRoom?.let { room ->
            if (room.id in archivedIds) room.copy(status = SprintRoomPayload.STATUS_ARCHIVED) else room
        }
    }
}
