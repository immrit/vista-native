package ir.coffevista.vista_native.features.chat.domain.repository

import ir.coffevista.vista_native.features.chat.domain.model.AudioPinRange
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractEvent
import ir.coffevista.vista_native.features.chat.domain.model.MicroContractPayload
import ir.coffevista.vista_native.features.chat.domain.model.SprintRoomPayload
import ir.coffevista.vista_native.features.chat.domain.model.SprintSummaryPayload
import ir.coffevista.vista_native.features.chat.domain.model.Conversation
import ir.coffevista.vista_native.features.chat.domain.model.ChatAttachmentDraft
import ir.coffevista.vista_native.features.chat.domain.model.BlockStatus
import ir.coffevista.vista_native.features.chat.domain.model.ChatUser
import ir.coffevista.vista_native.features.chat.domain.model.ChatPartnerProfile
import ir.coffevista.vista_native.features.chat.domain.model.Message
import ir.coffevista.vista_native.features.chat.domain.model.ModerationReason
import ir.coffevista.vista_native.features.chat.domain.model.Page
import ir.coffevista.vista_native.features.chat.domain.model.PaginationCursor
import ir.coffevista.vista_native.features.chat.domain.model.RealtimeConnectionState
import ir.coffevista.vista_native.features.chat.domain.model.ProfileNote
import ir.coffevista.vista_native.features.chat.domain.model.SharedPostDraft
import ir.coffevista.vista_native.features.chat.domain.model.PresenceState
import ir.coffevista.vista_native.features.chat.domain.model.GroupInfo
import ir.coffevista.vista_native.features.chat.domain.model.GroupInvitePreview
import ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequest
import ir.coffevista.vista_native.features.chat.domain.model.GroupJoinRequestState
import ir.coffevista.vista_native.features.chat.domain.model.GroupMember
import ir.coffevista.vista_native.features.chat.domain.model.MyGroupJoinRequest
import ir.coffevista.vista_native.features.chat.domain.model.DownloadTask
import ir.coffevista.vista_native.features.chat.domain.model.DuelPreview
import ir.coffevista.vista_native.features.chat.data.local.TransferProgressRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf

data class ChatAccount(
    val accountId: String,
    val accessToken: String,
    val deviceId: String,
)

interface ChatSessionProvider {
    val account: StateFlow<ChatAccount?>

    /** Refreshes the in-memory projection after login or token rotation. */
    fun synchronize() = Unit

    /** Drops the account projection immediately on logout. */
    fun clear() = Unit

    /** Refreshes an expired server session and updates [account] on success. */
    suspend fun refresh(): Boolean = false
}

fun interface ChatSessionRefresher {
    suspend fun refresh(): Boolean
}

interface ChatContentCipher {
    suspend fun encrypt(
        accountId: String,
        conversationId: String,
        recordId: String,
        plaintext: String,
    ): ByteArray

    suspend fun decrypt(
        accountId: String,
        conversationId: String,
        recordId: String,
        ciphertext: ByteArray,
    ): String
}

sealed interface ChatResult<out T> {
    data class Success<T>(val value: T) : ChatResult<T>
    data class Failure(val message: String, val retryable: Boolean) : ChatResult<Nothing>
}

interface ChatRepository {
    val realtimeState: StateFlow<RealtimeConnectionState>

    fun observeConversations(includeArchived: Boolean = false): Flow<List<Conversation>>
    suspend fun refreshConversations(reset: Boolean = true): ChatResult<Page<Conversation>>
    suspend fun loadMoreConversations(): ChatResult<Page<Conversation>>
    fun observeSuggestedUsers(): Flow<List<ChatUser>>
    fun observeFrequentShareTargets(limit: Int = 18): Flow<List<ChatUser>> = observeSuggestedUsers()
    suspend fun refreshSuggestedUsers(): ChatResult<List<ChatUser>> = ChatResult.Success(emptyList())
    suspend fun searchUsers(query: String): ChatResult<List<ChatUser>>
    suspend fun createConversation(peerId: String, isSecret: Boolean = false): ChatResult<Conversation>
    suspend fun findConversationByPeer(peerId: String, isSecret: Boolean): Conversation? = null
    fun observeProfileNotes(): Flow<List<ProfileNote>>
    suspend fun refreshProfileNotes(): ChatResult<Unit>
    suspend fun upsertOwnProfileNote(content: String): ChatResult<ProfileNote>
    suspend fun deleteOwnProfileNote(): ChatResult<Unit>
    suspend fun replyToProfileNote(
        conversationId: String,
        note: ProfileNote,
        senderName: String,
        text: String,
    ): ChatResult<Message> = sendText(conversationId, text)

    suspend fun replyToStory(
        conversationId: String,
        storyId: String,
        storyOwnerId: String,
        storyOwnerUsername: String,
        storyOwnerAvatarUrl: String?,
        storyThumbnailUrl: String?,
        storyMediaType: String,
        storyCaption: String?,
        text: String,
        storyCreatedAt: String? = null,
        storyExpiresAt: String? = null,
    ): ChatResult<Message> = sendText(conversationId, text)

    suspend fun createGroup(name: String, memberIds: List<String>, imageUrl: String? = null): ChatResult<Conversation> =
        ChatResult.Failure("ساخت گروه در دسترس نیست", false)
    suspend fun groupInfo(conversationId: String): ChatResult<GroupInfo> = ChatResult.Failure("اطلاعات گروه در دسترس نیست", false)
    suspend fun groupMembers(conversationId: String): ChatResult<List<GroupMember>> = ChatResult.Failure("اعضای گروه در دسترس نیست", false)
    suspend fun updateGroup(conversationId: String, name: String? = null, imageUrl: String? = null): ChatResult<GroupInfo> =
        ChatResult.Failure("ویرایش گروه در دسترس نیست", false)
    suspend fun addGroupMembers(conversationId: String, memberIds: List<String>): ChatResult<Int> = ChatResult.Failure("افزودن عضو در دسترس نیست", false)
    suspend fun removeGroupMember(conversationId: String, memberId: String): ChatResult<Unit> = ChatResult.Failure("حذف عضو در دسترس نیست", false)
    suspend fun setGroupAdmin(conversationId: String, memberId: String, makeAdmin: Boolean): ChatResult<Unit> = ChatResult.Failure("تغییر مدیر در دسترس نیست", false)
    suspend fun groupInvite(conversationId: String): ChatResult<String?> = ChatResult.Failure("دعوت گروه در دسترس نیست", false)
    suspend fun setGroupInviteEnabled(conversationId: String, enabled: Boolean): ChatResult<String?> = ChatResult.Failure("دعوت گروه در دسترس نیست", false)
    suspend fun regenerateGroupInvite(conversationId: String): ChatResult<String?> = ChatResult.Failure("دعوت گروه در دسترس نیست", false)
    suspend fun previewGroupInvite(inviteCode: String): ChatResult<GroupInvitePreview> =
        ChatResult.Failure("پیش‌نمایش گروه در دسترس نیست", false)
    suspend fun joinGroup(inviteCode: String): ChatResult<Conversation> = ChatResult.Failure("عضویت گروه در دسترس نیست", false)
    suspend fun myGroupJoinRequests(): ChatResult<List<MyGroupJoinRequest>> = ChatResult.Success(emptyList())
    suspend fun requestJoinGroup(conversationId: String, message: String = ""): ChatResult<GroupJoinRequestState> =
        ChatResult.Failure("درخواست عضویت در دسترس نیست", false)
    suspend fun cancelGroupJoinRequest(conversationId: String): ChatResult<Unit> =
        ChatResult.Failure("لغو درخواست در دسترس نیست", false)
    suspend fun groupJoinRequestStatus(conversationId: String): ChatResult<GroupJoinRequestState> =
        ChatResult.Failure("وضعیت درخواست در دسترس نیست", false)
    suspend fun groupJoinRequests(conversationId: String): ChatResult<List<GroupJoinRequest>> =
        ChatResult.Success(emptyList())
    suspend fun approveGroupJoinRequest(conversationId: String, userId: String): ChatResult<Unit> =
        ChatResult.Failure("تأیید درخواست در دسترس نیست", false)
    suspend fun rejectGroupJoinRequest(conversationId: String, userId: String): ChatResult<Unit> =
        ChatResult.Failure("رد درخواست در دسترس نیست", false)
    suspend fun leaveGroup(conversationId: String): ChatResult<Unit> = ChatResult.Failure("ترک گروه در دسترس نیست", false)
    suspend fun deleteGroup(conversationId: String): ChatResult<Unit> = ChatResult.Failure("حذف گروه در دسترس نیست", false)
    suspend fun conversationKeys(conversationId: String): ChatResult<List<String>> =
        ChatResult.Failure("کلیدهای گفتگو در دسترس نیست", false)

    fun observeMessages(conversationId: String): Flow<List<Message>>
    fun observeMessages(conversationId: String, limit: Int): Flow<List<Message>> = observeMessages(conversationId)
    fun observeConversation(conversationId: String): Flow<Conversation?>
    suspend fun refreshMessages(conversationId: String): ChatResult<Page<Message>>
    suspend fun loadOlderMessages(conversationId: String): ChatResult<Page<Message>>
    suspend fun searchMessages(conversationId: String, query: String): ChatResult<List<Message>>
    suspend fun presence(userId: String): ChatResult<PresenceState> =
        ChatResult.Failure("وضعیت حضور در دسترس نیست", false)
    suspend fun updatePresence(status: String = "online"): ChatResult<Unit> =
        ChatResult.Success(Unit)
    suspend fun partnerProfile(userId: String): ChatResult<ChatPartnerProfile> =
        ChatResult.Failure("اطلاعات کاربر در دسترس نیست", false)

    suspend fun ensureSecretChatHandshake(conversationId: String): ChatResult<Unit> =
        ChatResult.Success(Unit)
    suspend fun computeSecretSafetyNumber(conversationId: String): String? = null
    suspend fun getSecretAutoDeleteSeconds(conversationId: String): Int = 0
    suspend fun getSecretAutoDeleteEnabledAtMillis(conversationId: String): Long = 0L
    suspend fun setSecretAutoDeleteSeconds(conversationId: String, seconds: Int): ChatResult<Unit> =
        ChatResult.Success(Unit)
    suspend fun getOrSetSecretMessageExpiresAtMillis(
        conversationId: String,
        messageId: String,
        seconds: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): Long = if (seconds > 0) nowMillis + seconds * 1000L else 0L
    fun scheduleSecretMessageDeletion(message: Message, delayMillis: Long) = Unit

    suspend fun sendText(conversationId: String, text: String, clientId: String? = null): ChatResult<Message>
    suspend fun sendSharedPost(conversationId: String, post: SharedPostDraft): ChatResult<Message> =
        ChatResult.Failure("ارسال پست در دسترس نیست", false)
    suspend fun sendDuelInvite(conversationId: String, payloadJson: String): ChatResult<Message> =
        ChatResult.Failure("ارسال دعوت دوئل در دسترس نیست", false)
    suspend fun sendMicroContract(
        conversationId: String,
        contract: MicroContractPayload,
        action: String = "create",
    ): ChatResult<Message> =
        ChatResult.Failure("ارسال قول‌نامه در دسترس نیست", false)
    suspend fun getContractWebViewUrl(contractId: String): ChatResult<String> =
        ChatResult.Failure("دریافت لینک نسخه چاپی در دسترس نیست", false)
    suspend fun getContractEvents(contractId: String): ChatResult<List<MicroContractEvent>> =
        ChatResult.Success(emptyList())
    suspend fun getContractTerminationCanonical(contractId: String): ChatResult<String> =
        ChatResult.Failure("اطلاعات اقاله در دسترس نیست", false)
    suspend fun getConversationSprintRoom(conversationId: String): ChatResult<SprintRoomPayload?> =
        ChatResult.Success(null)
    suspend fun createGroupSprintRoom(
        conversationId: String,
        topic: String,
        postExcerpt: String = "",
        durationMinutes: Int = 60,
    ): ChatResult<SprintRoomPayload> =
        ChatResult.Failure("ایجاد اسپرینت گروهی در دسترس نیست", false)
    suspend fun synthesizeSprintRoom(
        conversationId: String,
        roomId: String,
    ): ChatResult<SprintRoomPayload> =
        ChatResult.Failure("جمع‌بندی اسپرینت در دسترس نیست", false)
    suspend fun sendSprintRoomCard(
        conversationId: String,
        room: SprintRoomPayload,
    ): ChatResult<Message> =
        ChatResult.Failure("ایجاد اتاق اسپرینت در دسترس نیست", false)
    suspend fun sendSprintSummaryCard(
        conversationId: String,
        summary: SprintSummaryPayload,
    ): ChatResult<Message> =
        ChatResult.Failure("ارسال جمع‌بندی اسپرینت در دسترس نیست", false)
    suspend fun getDuelPreview(matchId: String, forceRefresh: Boolean = false): ChatResult<DuelPreview> =
        ChatResult.Failure("دریافت پیش‌نمایش دوئل در دسترس نیست", false)
    suspend fun sendReply(conversationId: String, text: String, replyTo: Message, clientId: String? = null): ChatResult<Message> =
        sendText(conversationId, text, clientId)
    suspend fun sendAudioPinReply(
        conversationId: String,
        text: String,
        replyTo: Message,
        range: AudioPinRange,
        clientId: String? = null,
    ): ChatResult<Message> = sendReply(conversationId, text, replyTo, clientId)
    suspend fun sendAttachment(conversationId: String, draft: ChatAttachmentDraft): ChatResult<Message>
    suspend fun sendRemoteGif(conversationId: String, url: String): ChatResult<Message>
    suspend fun retryMessage(conversationId: String, clientId: String): ChatResult<Message>
    suspend fun cancelTransfer(conversationId: String, clientId: String): ChatResult<Unit>
    fun observeTransferProgress(conversationId: String): Flow<Map<String, TransferProgressRow>> = flowOf(emptyMap())
    fun observeDownloads(conversationId: String): Flow<List<DownloadTask>> = kotlinx.coroutines.flow.flowOf(emptyList())
    suspend fun startDownload(message: Message): ChatResult<DownloadTask> =
        ChatResult.Failure("دانلود فایل در دسترس نیست", false)
    suspend fun pauseDownload(messageId: String): ChatResult<Unit> =
        ChatResult.Failure("توقف دانلود در دسترس نیست", false)
    suspend fun resumeDownload(messageId: String): ChatResult<Unit> =
        ChatResult.Failure("ادامه دانلود در دسترس نیست", false)
    suspend fun cancelDownload(messageId: String): ChatResult<Unit> =
        ChatResult.Failure("لغو دانلود در دسترس نیست", false)
    suspend fun saveAttachmentToDevice(message: Message): ChatResult<String> =
        ChatResult.Failure("ذخیره فایل در دسترس نیست", false)
    suspend fun saveMediaUrlToDevice(
        sourceUrl: String,
        fallbackUrl: String? = null,
        kind: ir.coffevista.vista_native.features.chat.domain.model.AttachmentKind,
        fileName: String? = null,
        mimeType: String? = null,
    ): ChatResult<String> = ChatResult.Failure("ذخیره رسانه در دسترس نیست", false)
    suspend fun markRead(conversationId: String): ChatResult<Unit>
    suspend fun sendTyping(conversationId: String): ChatResult<Unit>
    suspend fun setConversationActive(conversationId: String, active: Boolean): ChatResult<Unit>
    suspend fun heartbeatConversation(conversationId: String): ChatResult<Unit> = ChatResult.Success(Unit)
    suspend fun toggleConversationFlag(conversationId: String, flag: String): ChatResult<Conversation>
    suspend fun deleteConversation(conversationId: String): ChatResult<Unit> =
        ChatResult.Failure("حذف گفتگو در دسترس نیست", false)
    suspend fun acceptMessageRequest(conversationId: String): ChatResult<Unit>
    suspend fun rejectMessageRequest(conversationId: String): ChatResult<Unit>
    suspend fun rejectAndBlockMessageRequest(conversationId: String): ChatResult<Unit> =
        rejectMessageRequest(conversationId)
    suspend fun cancelMessageRequest(conversationId: String): ChatResult<Unit> =
        ChatResult.Failure("لغو درخواست در دسترس نیست", false)
    suspend fun editMessage(message: Message, content: String): ChatResult<Unit>
    suspend fun respondToSessionAlert(message: Message, sessionId: String, action: String): ChatResult<String> =
        ChatResult.Failure("عملیات نشست در دسترس نیست", false)
    suspend fun deleteMessage(message: Message, forEveryone: Boolean): ChatResult<Unit>
    suspend fun forwardMessage(messageId: String, targetConversationId: String): ChatResult<Message>
    suspend fun toggleReaction(message: Message, emoji: String): ChatResult<Unit>

    suspend fun getPinnedMessages(conversationId: String): ChatResult<List<Message>>
    fun observeSharedMedia(conversationId: String): Flow<List<Message>>
    suspend fun pinMessage(conversationId: String, messageId: String): ChatResult<Unit>
    suspend fun unpinMessage(conversationId: String, messageId: String): ChatResult<Unit>
    suspend fun blockUser(userId: String): ChatResult<Unit>
    suspend fun unblockUser(userId: String): ChatResult<Unit>
    suspend fun getBlockStatus(userId: String, forceRefresh: Boolean = false): ChatResult<BlockStatus>
    suspend fun reportUser(userId: String, reason: ModerationReason, additionalDetails: String?): ChatResult<Unit>

    suspend fun setForeground(foreground: Boolean)
    suspend fun reconcileNotification(payload: Map<String, String>): ChatResult<Unit>
    suspend fun clearAccount(accountId: String)
}
