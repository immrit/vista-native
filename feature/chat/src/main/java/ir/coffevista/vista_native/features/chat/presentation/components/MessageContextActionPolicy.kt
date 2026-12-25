package ir.coffevista.vista_native.features.chat.presentation.components

import ir.coffevista.vista_native.core.common.looksLikeJsonPayload
import ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractCodec
import ir.coffevista.vista_native.features.chat.domain.model.StructuredMessageFormatter
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.domain.model.MessageContent
import ir.coffevista.vista_native.features.chat.domain.model.MessageStatus
import ir.coffevista.vista_native.features.chat.domain.model.ConversationType
import ir.coffevista.vista_native.features.chat.domain.model.TransferState

/**
 * Conversation-scoped capabilities supplied by the route. This deliberately
 * does not infer permissions from a message: server roles and moderation
 * policy must eventually arrive here as explicit values.
 */
internal data class MessageContextCapabilities(
    val conversationType: ConversationType = ConversationType.PRIVATE,
    val allowsReactions: Boolean = true,
    val allowsForwarding: Boolean = true,
    val allowsPinning: Boolean = true,
)

/**
 * The only source of truth for what a message context surface may expose.
 *
 * A local, failed, or deleted message must not accidentally inherit remote
 * message actions merely because it still has text or an old server id.
 */
internal data class MessageContextActionPolicy(
    val canRetry: Boolean,
    val canReact: Boolean,
    val canReply: Boolean,
    val canCopy: Boolean,
    val canSaveToDevice: Boolean,
    val canForward: Boolean,
    val canTogglePinned: Boolean,
    val canEdit: Boolean,
    val canSelect: Boolean,
    val canViewInfo: Boolean,
    val canDelete: Boolean,
) {
    val visibleActionCount: Int
        get() = listOf(
            canRetry,
            canReply,
            canCopy,
            canSaveToDevice,
            canForward,
            canTogglePinned,
            canEdit,
            canSelect,
            canViewInfo,
            canDelete,
        ).count { it }
}

internal fun Message.contextActionPolicy(
    capabilities: MessageContextCapabilities = MessageContextCapabilities(),
): MessageContextActionPolicy {
    val isDeleted = content is MessageContent.Deleted || deletedAtEpochMillis != null
    val isMicroContract = transportType.equals("micro_contract", ignoreCase = true) ||
        (content is MessageContent.Structured && content.kind.equals("micro_contract", ignoreCase = true)) ||
        (content is MessageContent.Text && MicroContractCodec.tryParse(content.value, transportType) != null)
    val isTextOnly = content is MessageContent.Text && attachment == null && !isMicroContract
    val isStructuredPayload = content is MessageContent.Structured ||
        (content is MessageContent.Text && StructuredMessageFormatter.isStructuredOrJsonPayload(content.value, transportType)) ||
        (content is MessageContent.Text && looksLikeJsonPayload(content.value))
    val hasText = when (val c = content) {
        is MessageContent.Text -> c.value.isNotBlank()
        is MessageContent.Structured -> c.payload.isNotBlank()
        else -> false
    }
    val isAttachmentTransferComplete = attachment?.transferState == null ||
        attachment.transferState == TransferState.COMPLETE
    val isFailed = status == MessageStatus.FAILED ||
        attachment?.transferState == TransferState.FAILED ||
        attachment?.transferState == TransferState.CANCELLED
    val isServerConfirmed = serverId != null && status !in setOf(
        MessageStatus.PENDING,
        MessageStatus.FAILED,
    )
    val canInteractRemotely = !isDeleted && isServerConfirmed && isAttachmentTransferComplete
    val hasSaveableAttachment = attachment != null &&
        attachment.kind in setOf(
            AttachmentKind.IMAGE,
            AttachmentKind.VIDEO,
            AttachmentKind.GIF,
            AttachmentKind.AUDIO,
            AttachmentKind.VOICE,
            AttachmentKind.DOCUMENT,
            AttachmentKind.UNKNOWN,
        ) &&
        (!attachment.localUri.isNullOrBlank() || !attachment.remoteUrl.isNullOrBlank()) &&
        !isSecretLocalUri(attachment.localUri)

    return MessageContextActionPolicy(
        canRetry = !isDeleted && isMine && isFailed,
        canReact = canInteractRemotely && capabilities.allowsReactions,
        canReply = canInteractRemotely,
        canCopy = !isDeleted && !isMicroContract && (isTextOnly || hasText) && capabilities.conversationType != ConversationType.SECRET,
        // Secret conversations must never allow saving attachments to device storage.
        canSaveToDevice = !isDeleted &&
            isAttachmentTransferComplete &&
            capabilities.conversationType != ConversationType.SECRET &&
            !transportType.equals("secret", ignoreCase = true) &&
            hasSaveableAttachment,
        // Secret conversations must never expose a forwarding or pin route.
        // The API remains authoritative for all other conversation policies.
        canForward = canInteractRemotely &&
            capabilities.allowsForwarding &&
            capabilities.conversationType != ConversationType.SECRET,
        canTogglePinned = canInteractRemotely &&
            capabilities.allowsPinning &&
            capabilities.conversationType != ConversationType.SECRET,
        canEdit = canInteractRemotely && isMine && !isMicroContract && !isStructuredPayload && (isTextOnly || (attachment != null && hasText)),
        canSelect = !isDeleted,
        canViewInfo = isServerConfirmed,
        canDelete = !isDeleted && (!isMicroContract || isFailed),
    )
}
