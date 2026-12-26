package ir.coffevista.vista_native.features.chat.data.mapper

import ir.coffevista.vista_native.features.chat.data.local.ConversationEntity
import ir.coffevista.vista_native.features.chat.data.local.MessageEntity
import ir.coffevista.vista_native.features.chat.data.remote.ConversationDto
import ir.coffevista.vista_native.features.chat.data.remote.ConversationParticipantDto
import ir.coffevista.vista_native.features.chat.data.remote.MessageDto
import ir.coffevista.vista_native.features.chat.data.remote.ReactionDto
import ir.coffevista.vista_native.features.chat.domain.model.Conversation
import ir.coffevista.vista_native.features.chat.domain.model.ConversationType
import ir.coffevista.vista_native.features.chat.domain.model.Attachment
import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.domain.model.MessageContent
import ir.coffevista.vista_native.features.chat.domain.model.MessageStatus
import ir.coffevista.vista_native.features.chat.domain.model.StructuredMessageFormatter
import ir.coffevista.vista_native.features.chat.domain.model.TransferState
import ir.coffevista.vista_native.features.chat.domain.model.chatMessageTypePreview
import ir.coffevista.vista_native.features.chat.domain.repository.ChatContentCipher
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private const val VISTA_SERVICE_USER_ID = "00000000-0000-4000-8000-000000000101"
private const val VISTA_SERVICE_DISPLAY_NAME = "Vista Service"

private fun resolveConversationDisplayTitle(
    peerId: String?,
    accountType: String?,
    candidates: List<String?>,
): String {
    val cleanCandidates = candidates.mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
    val normalizedPeerId = peerId?.trim()?.lowercase()
    val isSystem = accountType?.trim()?.lowercase() == "system"
    val isVistaService = normalizedPeerId == VISTA_SERVICE_USER_ID ||
        cleanCandidates.any {
            val lower = it.lowercase()
            lower == "vista_service" || lower == "vista service" || (isSystem && lower == "vista")
        }
    if (isVistaService) return VISTA_SERVICE_DISPLAY_NAME
    return cleanCandidates.firstOrNull() ?: "کاربر"
}

internal fun String?.epochMillisOrNull(): Long? {
    val value = this?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val normalized = value.replace(Regex("(\\.\\d{3})\\d+(?=Z|[+-]\\d{2}:?\\d{2}$)"), "$1")
    val patterns = if (normalized.contains('.')) {
        listOf("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", "yyyy-MM-dd'T'HH:mm:ss.SSSX")
    } else {
        listOf("yyyy-MM-dd'T'HH:mm:ssXXX", "yyyy-MM-dd'T'HH:mm:ssX")
    }
    return patterns.firstNotNullOfOrNull { pattern ->
        runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(normalized)?.time
        }.getOrNull()
    }
}

/** Mirrors Flutter AvatarAssetUtils.resolveUrl for backend storage keys. */
internal fun String?.resolvedAvatarUrl(): String? {
    val value = this?.trim()?.takeIf(String::isNotEmpty) ?: return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (value.startsWith("//")) return "https:$value"
    // Flutter intentionally preserves bundled avatar sources so system peers
    // (for example vista_service) render their shipped identity asset.
    if (value.startsWith("asset://") || value.startsWith("lib/") || value.startsWith("assets/")) return value
    return "$AVATAR_CDN_BASE/${value.removePrefix("/")}"
}

internal suspend fun ConversationDto.toEntity(
    accountId: String,
    cipher: ChatContentCipher,
    now: Long,
): ConversationEntity {
    val participantIdentity = participantPeerIdentity(accountId)
    val effectivePeerId = peerId?.trim()?.takeIf(String::isNotEmpty) ?: participantIdentity?.userId
    val effectiveUnreadCount = allParticipants()
        .firstOrNull { it.resolvedUserId == accountId }
        ?.unreadCount
        ?: unreadCount
    val resolvedType = resolvedConversationType
    val resolvedIsVerified = if (resolvedType == ConversationType.GROUP) {
        false
    } else {
        peerIsVerified ?: otherUserIsVerified ?: isVerified ?: participantIdentity?.isVerified ?: false
    }
    val resolvedVerificationType = if (!resolvedIsVerified) {
        null
    } else {
        listOf(
            peerVerificationType,
            otherUserVerificationType,
            verificationType,
            participantIdentity?.verificationType,
        ).firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }
    }
    val resolvedRole = if (!resolvedIsVerified) {
        null
    } else {
        listOf(
            peerRole,
            otherUserRole,
            role,
            accountType,
            participantIdentity?.role,
        ).firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }
    }
    val resolvedStatusStr = (status ?: messageRequestStatus ?: requestStatus)?.trim()?.lowercase()
    val cleanInitiatorId = initiatorUserId?.trim()?.takeIf(String::isNotEmpty)
    val amInitiator = cleanInitiatorId != null && cleanInitiatorId.equals(accountId, ignoreCase = true)
    val resolvedIsMessageRequest = when {
        resolvedStatusStr == "pending" && cleanInitiatorId != null -> !amInitiator
        else -> isMessageRequest || messageRequest
    }
    val maxPreAccept = (maxPreAcceptMessages ?: 1).coerceAtLeast(1)
    val resolvedCanSend = canSendMessage ?: when {
        resolvedStatusStr == "pending" && amInitiator -> sentCountWhilePending < maxPreAccept
        resolvedStatusStr == "pending" && cleanInitiatorId != null -> false
        resolvedStatusStr in setOf("rejected", "blocked", "cancelled") -> false
        else -> true
    }
    val resolvedLockReason = lockReason?.trim()?.takeIf(String::isNotEmpty) ?: when {
        resolvedStatusStr == "pending" && amInitiator ->
            if (sentCountWhilePending < maxPreAccept) "pre_first_message" else "waiting_recipient_approval"
        resolvedStatusStr == "pending" && (cleanInitiatorId != null || isMessageRequest || messageRequest) ->
            "recipient_decision_required"
        resolvedStatusStr == "rejected" -> "request_rejected"
        resolvedStatusStr == "blocked" -> "request_blocked"
        resolvedStatusStr == "cancelled" -> "request_cancelled"
        else -> null
    }
    return ConversationEntity(
    accountId = accountId,
    id = id,
    type = resolvedType.name,
    title = resolveConversationDisplayTitle(
        peerId = effectivePeerId,
        accountType = accountType ?: participantIdentity?.role,
        candidates = listOf(
            name,
            peerFullName,
            otherUserFullName,
            participantIdentity?.fullName,
            peerUsername,
            otherUserUsername,
            username,
            participantIdentity?.username,
        ).let {
            if (accountType?.trim()?.lowercase() == "system" || effectivePeerId == VISTA_SERVICE_USER_ID) {
                it
            } else {
                listOf(
                    name,
                    peerUsername,
                    otherUserUsername,
                    username,
                    peerFullName,
                    otherUserFullName,
                    participantIdentity?.username,
                    participantIdentity?.fullName,
                )
            }
        },
    ),
    avatarUrl = listOf(image, peerAvatarUrl, otherUserAvatar, avatarUrl, participantIdentity?.avatarUrl)
        .firstNotNullOfOrNull { it.resolvedAvatarUrl() },
    peerId = effectivePeerId,
    lastMessageCiphertext = conversationPreview()?.let { preview ->
        cipher.encrypt(accountId, id, "conversation-preview", preview)
    },
    lastMessageAtEpochMillis = (lastMessageAt ?: lastMessageTime).epochMillisOrNull(),
    unreadCount = effectiveUnreadCount.coerceAtLeast(0),
    isArchived = isArchived,
    isPinned = isPinned,
    isMuted = isMuted,
    requestStatus = status ?: messageRequestStatus ?: requestStatus,
    lastSyncedAtEpochMillis = now,
    isMessageRequest = resolvedIsMessageRequest,
    lastMessageType = lastMessageType,
    lastMessageIsMine = isLastMessageFromMe ?: (lastMessageSenderId?.trim() == accountId),
    lastMessageStatus = resolvedLastMessageStatus.name,
    isVerified = resolvedIsVerified,
    verificationType = resolvedVerificationType,
    role = resolvedRole,
    initiatorUserId = cleanInitiatorId,
    sentCountWhilePending = sentCountWhilePending,
    maxPreAcceptMessages = maxPreAccept,
    canSendMessage = resolvedCanSend,
    lockReason = resolvedLockReason,
    cooldownUntilEpochMillis = cooldownUntil.epochMillisOrNull(),
)
}

private val ConversationDto.resolvedLastMessageStatus: MessageStatus
    get() = when (lastMessageDeliveryStatus?.trim()?.lowercase()) {
        "failed" -> MessageStatus.FAILED
        "read", "seen" -> MessageStatus.READ
        "delivered" -> MessageStatus.DELIVERED
        "sent" -> MessageStatus.SENT
        "pending" -> MessageStatus.PENDING
        else -> when {
            lastMessageIsRead || lastMessageIsSeen -> MessageStatus.READ
            lastMessageIsDelivered -> MessageStatus.DELIVERED
            lastMessageIsSent -> MessageStatus.SENT
            else -> MessageStatus.SENT
        }
    }

private data class ParticipantPeerIdentity(
    val userId: String,
    val username: String?,
    val fullName: String?,
    val avatarUrl: String?,
    val isVerified: Boolean? = null,
    val verificationType: String? = null,
    val role: String? = null,
)

private val ConversationParticipantDto.resolvedUserId: String?
    get() = listOf(userId, id).firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }

private fun ConversationDto.allParticipants(): List<ConversationParticipantDto> =
    (conversationParticipants + participants).distinctBy { it.resolvedUserId }

private fun ConversationDto.participantPeerIdentity(accountId: String): ParticipantPeerIdentity? {
    val participant = allParticipants().firstOrNull { it.resolvedUserId != null && it.resolvedUserId != accountId }
        ?: return null
    val profile = participant.profileObject()
    return ParticipantPeerIdentity(
        userId = participant.resolvedUserId ?: return null,
        username = profile.stringValue("username", "user_name"),
        fullName = profile.stringValue("full_name", "name", "display_name"),
        avatarUrl = profile.stringValue("avatar_url", "avatar", "image"),
        isVerified = profile.booleanValue("is_verified", "user_is_verified", "isVerified"),
        verificationType = profile.stringValue("verification_type", "verificationType"),
        role = profile.stringValue("role", "account_type", "accountType"),
    )
}

private fun ConversationParticipantDto.profileObject(): JsonObject? {
    val value = profiles ?: profile ?: return null
    return when (value) {
        is JsonObject -> value
        is JsonArray -> value.firstOrNull() as? JsonObject
        else -> null
    }
}

private fun JsonObject?.stringValue(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
    (this?.get(key) as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull?.trim()?.takeIf(String::isNotEmpty)
}

private fun JsonObject?.booleanValue(vararg keys: String): Boolean? = keys.firstNotNullOfOrNull { key ->
    (this?.get(key) as? kotlinx.serialization.json.JsonPrimitive)?.booleanOrNull
}

private val ConversationDto.isSecretConversation: Boolean
    get() = isSecret ||
        type.equals("secret", ignoreCase = true) ||
        conversationType.equals("secret", ignoreCase = true)

private fun ConversationDto.conversationPreview(): String? {
    val raw = (lastMessageText ?: lastMessage)?.takeIf(String::isNotBlank)
    return StructuredMessageFormatter.formatConversationPreview(
        raw = raw,
        messageType = lastMessageType,
        isSecret = isSecretConversation,
    )
}

private val ConversationDto.resolvedConversationType: ConversationType
    get() {
        if (isSecretConversation) return ConversationType.SECRET
        val raw = (type ?: conversationType).trim().lowercase()
        if (raw == "group" || raw == "group_chat" || raw == "groupchat" || raw.contains("group")) {
            return ConversationType.GROUP
        }
        if (raw in setOf("direct", "private", "dm")) return ConversationType.PRIVATE
        val normalizedPeer = peerId?.trim().orEmpty()
        return if (normalizedPeer.isNotEmpty() && normalizedPeer != NIL_UUID) {
            ConversationType.PRIVATE
        } else {
            ConversationType.GROUP
        }
    }

private const val NIL_UUID = "00000000-0000-0000-0000-000000000000"

internal suspend fun ConversationEntity.toDomain(cipher: ChatContentCipher): Conversation = Conversation(
    accountId = accountId,
    id = id,
    type = runCatching { ConversationType.valueOf(type) }.getOrDefault(ConversationType.PRIVATE),
    title = resolveConversationDisplayTitle(
        peerId = peerId,
        accountType = null,
        candidates = listOf(title),
    ),
    avatarUrl = avatarUrl,
    peerId = peerId,
    lastMessage = lastMessageCiphertext?.let {
        val decrypted = runCatching { cipher.decrypt(accountId, id, "conversation-preview", it) }.getOrNull()
        when {
            decrypted == null -> null
            decrypted.looksLikeCiphertextPreview() -> "پیام جدید"
            else -> StructuredMessageFormatter.formatStructuredOrJsonPreview(
                raw = decrypted,
                transportType = lastMessageType,
                sharedPostWithColon = false,
            ) ?: decrypted
        }
    },
    lastMessageAtEpochMillis = lastMessageAtEpochMillis,
    unreadCount = unreadCount,
    isArchived = isArchived,
    isPinned = isPinned,
    isMuted = isMuted,
    requestStatus = requestStatus,
    isMessageRequest = isMessageRequest,
    lastMessageType = lastMessageType,
    isLastMessageFromMe = lastMessageIsMine,
    lastMessageStatus = runCatching { MessageStatus.valueOf(lastMessageStatus) }
        .getOrDefault(MessageStatus.SENT),
    isVerified = if (type == ConversationType.GROUP.name) false else isVerified,
    verificationType = if (type == ConversationType.GROUP.name || !isVerified) null else verificationType,
    role = if (type == ConversationType.GROUP.name || !isVerified) null else role,
    initiatorUserId = initiatorUserId,
    sentCountWhilePending = sentCountWhilePending,
    maxPreAcceptMessages = maxPreAcceptMessages,
    canSendMessage = canSendMessage,
    lockReason = lockReason,
    cooldownUntilEpochMillis = cooldownUntilEpochMillis,
)

internal fun MessageDto.toDomain(accountId: String): Message {
    val deleted = deletedAt != null
    val contentModel = when {
        deleted -> MessageContent.Deleted
        isSecret && (content.looksLikeCiphertextPreview() || content.startsWith("VE2E") || content.startsWith("e2ee:")) ->
            MessageContent.EncryptedUnavailable
        StructuredMessageFormatter.isStructuredMessageType(messageType) ->
            MessageContent.Structured(messageType, content)
        content.startsWith("wf:") -> MessageContent.Text("")
        else -> MessageContent.Text(content)
    }
    val resolvedUrl = listOf(mediaUrl, attachmentUrl, audioUrl)
        .firstNotNullOfOrNull { it?.trim()?.takeIf(String::isNotEmpty) }
    val attachment = resolvedUrl?.let {
        Attachment(
            kind = messageType.toAttachmentKind(),
            remoteUrl = it,
            fileName = attachmentFileName,
            mimeType = attachmentMimeType,
            sizeBytes = attachmentSizeBytes,
            durationSeconds = duration,
            audioTitle = audioTitle,
            audioArtist = audioArtist,
            audioAlbum = audioAlbum ?: if (content.startsWith("wf:")) content else null,
            mediaGroupId = mediaGroupId,
        )
    }
    return Message(
        accountId = accountId,
        conversationId = conversationId,
        clientId = id,
        serverId = id,
        senderId = senderId,
        content = contentModel,
        opaqueEncryptedPayload = content.takeIf {
            isSecret && !deleted && messageType != "exchange_key" &&
                messageType != "exchange_key_reply" && it.isNotBlank() &&
                (it.looksLikeCiphertextPreview() || it.startsWith("VE2E") || it.startsWith("e2ee:"))
        },
        transportType = messageType,
        createdAtEpochMillis = createdAt.epochMillisOrNull() ?: 0L,
        editedAtEpochMillis = editedAt.epochMillisOrNull(),
        deletedAtEpochMillis = deletedAt.epochMillisOrNull(),
        status = when {
            isRead || isSeen -> MessageStatus.READ
            isDelivered -> MessageStatus.DELIVERED
            isSent -> MessageStatus.SENT
            else -> MessageStatus.PENDING
        },
        replyToMessageId = replyToMessageId,
        replyToContent = if (isSecret) null else replyToContent,
        replyToSenderName = replyToSenderName,
        replyToKind = replyToKind,
        attachment = attachment,
        reactions = reactions.orEmpty().toReactionMap(),
        isForwarded = isForwarded,
        forwardedFromSenderName = forwardedFromSenderName,
        originalSenderId = originalSenderId,
        originalMessageId = originalMessageId,
        isPinned = isPinned,
        isMine = false,
    )
}

/**
 * Conversation summaries must never render an opaque encrypted envelope. Some
 * historical server payloads omitted the E2EE prefix and exposed raw Base64.
 * Prefer a neutral preview to risking ciphertext disclosure in the inbox.
 */
private fun String.looksLikeCiphertextPreview(): Boolean {
    val value = trim()
    if (value.startsWith("VE2E1:") || value.startsWith("VE2E2:") || value.startsWith("e2ee:v1:")) {
        return true
    }
    return value.length >= 48 && value.all { char ->
        char.isLetterOrDigit() || char == '+' || char == '/' || char == '_' || char == '-' || char == '='
    }
}

internal suspend fun Message.toEntity(cipher: ChatContentCipher, now: Long): MessageEntity {
    val (kind, plaintext) = when (val value = content) {
        is MessageContent.Text -> "text" to value.value
        is MessageContent.Structured -> "structured:${value.kind}" to value.payload
        MessageContent.Deleted -> "deleted" to ""
        MessageContent.EncryptedUnavailable -> "encrypted_unavailable" to opaqueEncryptedPayload.orEmpty()
    }
    return MessageEntity(
        accountId = accountId,
        conversationId = conversationId,
        clientId = clientId,
        serverId = serverId,
        senderId = senderId,
        contentCiphertext = cipher.encrypt(accountId, conversationId, clientId, plaintext),
        contentKind = kind,
        createdAtEpochMillis = createdAtEpochMillis,
        editedAtEpochMillis = editedAtEpochMillis,
        deletedAtEpochMillis = deletedAtEpochMillis,
        status = status.name,
        replyToMessageId = replyToMessageId,
        replyToContentCiphertext = replyToContent?.let {
            cipher.encrypt(accountId, conversationId, "$clientId:reply", it)
        },
        isMine = isMine,
        lastMutationAtEpochMillis = now,
        messageType = transportType?.trim()?.takeIf(String::isNotEmpty) ?: when (val value = content) {
            is MessageContent.Structured -> value.kind
            else -> attachment?.kind?.wireName ?: "text"
        },
        mediaUrl = attachment?.remoteUrl,
        localUri = attachment?.localUri,
        attachmentFileName = attachment?.fileName,
        attachmentMimeType = attachment?.mimeType,
        attachmentSizeBytes = attachment?.sizeBytes,
        durationSeconds = attachment?.durationSeconds,
        audioTitle = attachment?.audioTitle,
        audioArtist = attachment?.audioArtist,
        audioAlbum = attachment?.audioAlbum,
        mediaGroupId = attachment?.mediaGroupId,
        transferState = attachment?.transferState?.name ?: TransferState.COMPLETE.name,
        transferProgress = attachment?.progress ?: 1f,
        replyToSenderName = replyToSenderName,
        replyToKind = replyToKind,
        reactionsJson = reactions.toStorageString(),
        isForwarded = isForwarded,
        forwardedFromSenderName = forwardedFromSenderName,
        originalSenderId = originalSenderId,
        originalMessageId = originalMessageId,
        isPinned = isPinned,
    )
}

private const val AVATAR_CDN_BASE = "https://s3.coffevista.ir"

internal suspend fun MessageEntity.toDomain(cipher: ChatContentCipher): Message {
    val plaintext = runCatching {
        cipher.decrypt(accountId, conversationId, clientId, contentCiphertext)
    }.onFailure { err ->
        if (contentKind != "deleted" && contentKind != "encrypted_unavailable") {
            android.util.Log.w(
                "VistaChatCache",
                "Local message decrypt failed conv=$conversationId client=$clientId kind=$contentKind err=${err::class.simpleName}",
            )
        }
    }.getOrNull()
    val content = when (contentKind) {
        "deleted" -> MessageContent.Deleted
        "encrypted_unavailable" -> MessageContent.EncryptedUnavailable
        else -> if (contentKind.startsWith("structured:")) {
            MessageContent.Structured(contentKind.removePrefix("structured:"), plaintext.orEmpty())
        } else if (plaintext?.startsWith("wf:") == true) {
            MessageContent.Text("")
        } else {
            plaintext?.let(MessageContent::Text) ?: MessageContent.EncryptedUnavailable
        }
    }
    val attachment = (mediaUrl ?: localUri)?.let {
        Attachment(
            kind = messageType.toAttachmentKind(),
            remoteUrl = mediaUrl,
            localUri = localUri,
            fileName = attachmentFileName,
            mimeType = attachmentMimeType,
            sizeBytes = attachmentSizeBytes,
            durationSeconds = durationSeconds,
            audioTitle = audioTitle,
            audioArtist = audioArtist,
            audioAlbum = audioAlbum,
            mediaGroupId = mediaGroupId,
            progress = transferProgress.coerceIn(0f, 1f),
            transferState = runCatching { TransferState.valueOf(transferState) }.getOrDefault(TransferState.COMPLETE),
        )
    }
    return Message(
        accountId = accountId,
        conversationId = conversationId,
        clientId = clientId,
        serverId = serverId,
        senderId = senderId,
        content = content,
        opaqueEncryptedPayload = if (contentKind == "encrypted_unavailable") {
            plaintext?.takeIf(String::isNotBlank)
        } else {
            null
        },
        transportType = messageType,
        createdAtEpochMillis = createdAtEpochMillis,
        editedAtEpochMillis = editedAtEpochMillis,
        deletedAtEpochMillis = deletedAtEpochMillis,
        status = runCatching { MessageStatus.valueOf(status) }.getOrDefault(MessageStatus.PENDING),
        replyToMessageId = replyToMessageId,
        replyToContent = replyToContentCiphertext?.let {
            runCatching { cipher.decrypt(accountId, conversationId, "$clientId:reply", it) }.getOrNull()
        },
        replyToSenderName = replyToSenderName,
        replyToKind = replyToKind,
        attachment = attachment,
        reactions = reactionsJson.fromStorageString(),
        isForwarded = isForwarded,
        forwardedFromSenderName = forwardedFromSenderName,
        originalSenderId = originalSenderId,
        originalMessageId = originalMessageId,
        isPinned = isPinned,
        isMine = isMine,
    )
}

internal val AttachmentKind.wireName: String
    get() = when (this) {
        AttachmentKind.IMAGE -> "image"
        AttachmentKind.VIDEO -> "video"
        AttachmentKind.GIF -> "gif"
        AttachmentKind.VOICE -> "voice"
        AttachmentKind.AUDIO -> "audio"
        AttachmentKind.DOCUMENT -> "file"
        AttachmentKind.UNKNOWN -> "file"
    }

internal fun String.toAttachmentKind(): AttachmentKind = when (trim().lowercase()) {
    "image", "photo" -> AttachmentKind.IMAGE
    "video" -> AttachmentKind.VIDEO
    "gif" -> AttachmentKind.GIF
    "voice" -> AttachmentKind.VOICE
    "audio", "music" -> AttachmentKind.AUDIO
    "file", "document", "pdf" -> AttachmentKind.DOCUMENT
    else -> AttachmentKind.UNKNOWN
}

internal fun List<ReactionDto>.toReactionMap(): Map<String, Set<String>> =
    asSequence()
        .mapNotNull { dto ->
            val emoji = dto.emoji.trim().takeIf(String::isNotEmpty) ?: return@mapNotNull null
            val userId = dto.userId.trim().takeIf(String::isNotEmpty) ?: return@mapNotNull null
            emoji to userId
        }
        .groupBy({ it.first }, { it.second })
        .mapValues { it.value.toSet() }
        .filterValues { it.isNotEmpty() }

internal fun Map<String, Set<String>>.toReactionsStorageString(): String = toStorageString()

private fun Map<String, Set<String>>.toStorageString(): String = entries
    .asSequence()
    .mapNotNull { (emoji, users) ->
        val cleanEmoji = emoji.trim().takeIf(String::isNotEmpty) ?: return@mapNotNull null
        val cleanUsers = users.asSequence().map(String::trim).filter(String::isNotEmpty).toList()
        if (cleanUsers.isEmpty()) return@mapNotNull null
        "$cleanEmoji\u001f${cleanUsers.joinToString("\u001d")}"
    }
    .joinToString("\u001e")

private fun String.fromStorageString(): Map<String, Set<String>> =
    takeIf(String::isNotBlank)?.split('\u001e')?.mapNotNull { entry ->
        val parts = entry.split('\u001f', limit = 2)
        val emoji = parts.firstOrNull()?.trim()?.takeIf(String::isNotEmpty) ?: return@mapNotNull null
        val users = parts.getOrElse(1) { "" }
            .split('\u001d')
            .asSequence()
            .map(String::trim)
            .filter(String::isNotEmpty)
            .toSet()
        if (users.isEmpty()) null else emoji to users
    }?.toMap().orEmpty()
