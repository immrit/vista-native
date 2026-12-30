package ir.coffevista.vista_native.features.chat.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ChatApi {
    @GET("v1/presence/{userId}")
    suspend fun presence(@Path("userId") userId: String): PresenceDto

    @POST("v1/presence/update")
    suspend fun updatePresence(@retrofit2.http.Body body: PresenceUpdateRequest): PresenceDto
    @GET("v1/chat/conversations")
    suspend fun conversations(
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
    ): ConversationPageDto

    @GET("v1/chat/conversations/{conversationId}")
    suspend fun conversation(
        @Path("conversationId") conversationId: String,
    ): ConversationDto

    @DELETE("v1/chat/conversations/{conversationId}")
    suspend fun deleteConversation(@Path("conversationId") conversationId: String)

    @GET("v1/chat/conversations/{conversationId}/messages")
    suspend fun messages(
        @Path("conversationId") conversationId: String,
        @Query("limit") limit: Int,
        @Query("cursor") cursor: String?,
    ): MessagePageDto

    @POST("v1/chat/conversations/{conversationId}/messages")
    suspend fun sendMessage(
        @Path("conversationId") conversationId: String,
        @Body request: SendMessageRequest,
    ): MessageDto

    @POST("v1/chat/conversations/{conversationId}/read")
    suspend fun markRead(@Path("conversationId") conversationId: String)

    @POST("v1/chat/conversations/{conversationId}/typing")
    suspend fun typing(@Path("conversationId") conversationId: String)

    @POST("v1/chat/conversations/{conversationId}/active")
    suspend fun setActive(
        @Path("conversationId") conversationId: String,
        @Body request: ActiveConversationRequest,
    )

    @POST("v1/chat/conversations/{conversationId}/heartbeat")
    suspend fun heartbeat(
        @Path("conversationId") conversationId: String,
    )

    @POST("v1/chat/conversations/{conversationId}/{flag}")
    suspend fun toggleConversationFlag(
        @Path("conversationId") conversationId: String,
        @Path("flag") flag: String,
    ): ConversationDto

    @POST("v1/chat/conversations/{conversationId}/accept")
    suspend fun acceptMessageRequest(@Path("conversationId") conversationId: String)

    @POST("v1/chat/conversations/{conversationId}/reject")
    suspend fun rejectMessageRequest(@Path("conversationId") conversationId: String)

    @POST("v1/chat/conversations/{conversationId}/reject-and-block")
    suspend fun rejectAndBlockMessageRequest(@Path("conversationId") conversationId: String)

    @POST("v1/chat/conversations/{conversationId}/cancel-request")
    suspend fun cancelMessageRequest(@Path("conversationId") conversationId: String)

    @GET("v1/chat/initiation-policy/{peerId}")
    suspend fun initiationPolicy(@Path("peerId") peerId: String): InitiationPolicyDto

    @GET("v1/chat/conversations/{conversationId}/search")
    suspend fun searchMessages(
        @Path("conversationId") conversationId: String,
        @Query("q") query: String,
        @Query("limit") limit: Int = 50,
    ): MessagePageDto

    @GET("v1/chat/conversations/{conversationId}/keys")
    suspend fun conversationKeys(@Path("conversationId") conversationId: String): ConversationKeysDto

    @PUT("v1/chat/messages/{messageId}")
    suspend fun editMessage(
        @Path("messageId") messageId: String,
        @Body request: EditMessageRequest,
    )

    @POST("v1/chat/messages/{messageId}/pin")
    suspend fun pinMessage(@Path("messageId") messageId: String)

    @DELETE("v1/chat/messages/{messageId}/pin")
    suspend fun unpinMessage(@Path("messageId") messageId: String)

    @GET("v1/chat/conversations/{conversationId}/pinned")
    suspend fun getPinnedMessages(
        @Path("conversationId") conversationId: String,
    ): MessagePageDto

    @DELETE("v1/chat/messages/{messageId}")
    suspend fun deleteMessage(
        @Path("messageId") messageId: String,
        @Query("for_everyone") forEveryone: Boolean,
    )

    @POST("v1/chat/messages/{messageId}/forward")
    suspend fun forwardMessage(
        @Path("messageId") messageId: String,
        @Body request: ForwardMessageRequest,
    ): MessageDto

    @POST("v1/chat/messages/{messageId}/reactions")
    suspend fun toggleReaction(
        @Path("messageId") messageId: String,
        @Body request: ReactionRequest,
    ): Response<ResponseBody>

    @GET("v1/chat/messages/{messageId}/reactions")
    suspend fun getMessageReactions(
        @Path("messageId") messageId: String,
    ): Response<ResponseBody>

    @POST("v1/chat/reactions/batch")
    suspend fun getMultipleMessageReactions(
        @Body request: BatchReactionsRequest,
    ): Response<ResponseBody>

    @POST("v1/chat/conversations")
    suspend fun createConversation(@Body request: CreateConversationRequest): ConversationDto

    @POST("v1/chat/groups")
    suspend fun createGroup(@Body request: CreateGroupRequest): GroupCreatedDto

    @GET("v1/chat/groups/{conversationId}")
    suspend fun group(@Path("conversationId") conversationId: String): GroupInfoDto

    @PATCH("v1/chat/groups/{conversationId}")
    suspend fun updateGroup(
        @Path("conversationId") conversationId: String,
        @Body request: UpdateGroupRequest,
    )

    @GET("v1/chat/groups/{conversationId}/members")
    suspend fun groupMembers(@Path("conversationId") conversationId: String): GroupMembersResponse

    @POST("v1/chat/groups/{conversationId}/members")
    suspend fun addGroupMembers(
        @Path("conversationId") conversationId: String,
        @Body request: GroupMembersRequest,
    ): AddedMembersResponse

    @DELETE("v1/chat/groups/{conversationId}/members/{memberId}")
    suspend fun removeGroupMember(
        @Path("conversationId") conversationId: String,
        @Path("memberId") memberId: String,
    )

    @POST("v1/chat/groups/{conversationId}/members/{memberId}/admin")
    suspend fun setGroupAdmin(
        @Path("conversationId") conversationId: String,
        @Path("memberId") memberId: String,
        @Body request: SetGroupAdminRequest,
    )

    @GET("v1/chat/groups/{conversationId}/invite")
    suspend fun groupInvite(@Path("conversationId") conversationId: String): GroupInviteDto

    @POST("v1/chat/groups/{conversationId}/invite")
    suspend fun updateGroupInvite(
        @Path("conversationId") conversationId: String,
        @Body request: GroupInviteRequest,
    ): GroupInviteDto

    @POST("v1/me/block")
    suspend fun blockUser(@Body request: TargetUserRequest)

    @POST("v1/me/unblock")
    suspend fun unblockUser(@Body request: TargetUserRequest)

    @POST("v1/chat/e2ee/prekeys")
    suspend fun uploadPreKeys(@Body request: UploadPreKeysRequest)

    @GET("v1/chat/e2ee/prekeys/count")
    suspend fun preKeyCount(): PreKeyCountDto

    @GET("v1/chat/e2ee/bundle/{userId}")
    suspend fun fetchPreKeyBundle(@Path("userId") userId: String): PreKeyBundleDto

    @GET("v1/me/block-status/{userId}")
    suspend fun blockStatus(@Path("userId") userId: String): BlockStatusDto

    @POST("v1/profiles/report")
    suspend fun reportUser(@Body request: ReportUserRequest)

    @POST("v1/sessions/alert-action")
    suspend fun respondToSessionAlert(@Body request: SessionAlertActionRequest): SessionAlertActionResponse

    @GET("v1/chat/groups/invite/{code}")
    suspend fun previewGroupInvite(@Path("code") code: String): GroupInvitePreviewDto

    @POST("v1/chat/groups/join/{code}")
    suspend fun joinGroup(@Path("code") code: String): GroupCreatedDto

    @GET("v1/chat/groups/join-requests/mine")
    suspend fun myGroupJoinRequests(): MyGroupJoinRequestsResponse

    @POST("v1/chat/groups/{conversationId}/join-request")
    suspend fun requestJoinGroup(
        @Path("conversationId") conversationId: String,
        @Body request: GroupJoinRequestBody,
    ): GroupJoinRequestStatusDto

    @DELETE("v1/chat/groups/{conversationId}/join-request")
    suspend fun cancelGroupJoinRequest(@Path("conversationId") conversationId: String)

    @GET("v1/chat/groups/{conversationId}/join-request/status")
    suspend fun groupJoinRequestStatus(@Path("conversationId") conversationId: String): GroupJoinRequestStatusDto

    @GET("v1/chat/groups/{conversationId}/join-requests")
    suspend fun groupJoinRequests(@Path("conversationId") conversationId: String): GroupJoinRequestsResponse

    @POST("v1/chat/groups/{conversationId}/join-requests/{userId}/approve")
    suspend fun approveGroupJoinRequest(
        @Path("conversationId") conversationId: String,
        @Path("userId") userId: String,
    )

    @POST("v1/chat/groups/{conversationId}/join-requests/{userId}/reject")
    suspend fun rejectGroupJoinRequest(
        @Path("conversationId") conversationId: String,
        @Path("userId") userId: String,
    )

    @POST("v1/chat/groups/{conversationId}/leave")
    suspend fun leaveGroup(@Path("conversationId") conversationId: String)

    @HTTP(method = "DELETE", path = "v1/chat/groups/{conversationId}", hasBody = false)
    suspend fun deleteGroup(@Path("conversationId") conversationId: String)

    @POST("v1/uploads/presign")
    suspend fun presignUpload(@Body request: PresignUploadRequest): PresignUploadResponse

    @POST("v1/uploads/delete")
    suspend fun deleteUpload(@Body request: DeleteUploadRequest): UploadDeleteResponse

    /** Existing profile contract used by Flutter to resolve 15MB/100MB/unlimited upload limits. */
    @GET("v1/me/profile")
    suspend fun ownUploadProfile(): UploadPrivilegeProfileDto

    @POST("v1/profiles/batch")
    suspend fun profilesBatch(@Body request: ProfileBatchRequest): ProfileBatchResponse

    @GET("v1/profiles/{userId}")
    suspend fun profile(
        @Path("userId") userId: String,
    ): ProfileDto

    @GET("v1/profiles/by-username/{username}")
    suspend fun profileByUsername(
        @Path("username") username: String,
    ): ProfileDto

    @GET("v1/profiles/search")
    suspend fun searchProfiles(
        @Query("q") query: String,
        @Query("limit") limit: Int = 50,
    ): ProfileBatchResponse

    @GET("v1/profiles/following/{userId}")
    suspend fun followingProfiles(
        @Path("userId") userId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): ProfileBatchResponse

    @GET("v1/profiles/followers/{userId}")
    suspend fun followerProfiles(
        @Path("userId") userId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): ProfileBatchResponse

    @GET("v1/me/note")
    suspend fun ownProfileNote(): ProfileNoteDto

    @POST("v1/me/note")
    suspend fun upsertOwnProfileNote(@Body request: UpsertProfileNoteRequest): ProfileNoteDto

    @DELETE("v1/me/note")
    suspend fun deleteOwnProfileNote()

    @POST("v1/profiles/notes/batch")
    suspend fun profileNotesBatch(
        @Body request: ProfileBatchRequest,
    ): Map<String, ProfileNoteDto>

    @GET("v1/game/duel/{matchId}/preview")
    suspend fun duelPreview(
        @Path("matchId") matchId: String,
    ): DuelPreviewDto

    @POST("v1/chat/contracts")
    suspend fun createContract(@Body request: CreateChatContractRequest): Response<ChatContractDto>

    @GET("v1/chat/contracts/{id}")
    suspend fun getContract(@Path("id") contractId: String): Response<ChatContractDto>

    @GET("v1/chat/contracts/{id}/events")
    suspend fun getContractEvents(@Path("id") contractId: String): Response<ContractEventsResponseDto>

    @GET("v1/me/contracts")
    suspend fun listMyContracts(@Query("status") status: String? = null): Response<ContractListDto>

    @POST("v1/chat/contracts/{id}/sign")
    suspend fun signContract(
        @Path("id") contractId: String,
        @Body request: SignChatContractRequest,
    ): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/withdraw")
    suspend fun withdrawContract(@Path("id") contractId: String): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/complete")
    suspend fun completeContract(@Path("id") contractId: String): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/reject")
    suspend fun rejectContract(
        @Path("id") contractId: String,
        @Body request: ContractReasonRequest = ContractReasonRequest(),
    ): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/terminate/request")
    suspend fun requestContractTermination(
        @Path("id") contractId: String,
        @Body request: TerminationRequestBody,
    ): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/terminate/confirm")
    suspend fun confirmContractTermination(
        @Path("id") contractId: String,
        @Body request: TerminationConfirmBody,
    ): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/terminate/reject")
    suspend fun rejectContractTermination(
        @Path("id") contractId: String,
        @Body request: ContractReasonRequest = ContractReasonRequest(),
    ): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/terminate/cancel")
    suspend fun cancelContractTermination(@Path("id") contractId: String): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/dispute")
    suspend fun disputeContract(
        @Path("id") contractId: String,
        @Body request: ContractReasonRequest,
    ): Response<ChatContractDto>

    @POST("v1/chat/contracts/{id}/web-view-token")
    suspend fun createContractWebViewToken(
        @Path("id") contractId: String,
    ): Response<ContractWebViewTokenDto>

    @POST("v1/chat/sprint-rooms")
    suspend fun createSprintRoom(@Body request: CreateSprintRoomRequest): Response<SprintRoomDto>

    @GET("v1/chat/sprint-rooms")
    suspend fun listSprintRooms(): Response<SprintRoomListDto>

    @GET("v1/chat/sprint-rooms/conversation/{conversationId}")
    suspend fun getConversationSprintRoom(@Path("conversationId") conversationId: String): Response<SprintRoomDto>

    @GET("v1/chat/sprint-rooms/post/{postId}")
    suspend fun getPostSprintRoom(@Path("postId") postId: String): Response<SprintRoomDto>

    @POST("v1/chat/sprint-rooms/{id}/join")
    suspend fun joinSprintRoom(@Path("id") roomId: String): Response<SprintRoomDto>

    @POST("v1/chat/sprint-rooms/{id}/synthesize")
    suspend fun synthesizeSprintRoom(@Path("id") roomId: String): Response<SprintRoomDto>
}

@Serializable
data class PresenceUpdateRequest(
    val status: String = "online",
)

@Serializable
data class PresenceDto(
    @SerialName("user_id") val userId: String,
    val status: String = "offline",
    @SerialName("last_online_at") val lastOnlineAt: String? = null,
    val visibility: String = "everyone",
    @SerialName("can_view_last_seen") val canViewLastSeen: Boolean = false,
)

@Serializable
data class ConversationPageDto(
    val conversations: List<ConversationDto> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
data class ConversationDto(
    val id: String,
    @SerialName("peer_id") val peerId: String? = null,
    @SerialName("conversation_type") val conversationType: String = "private",
    val type: String? = null,
    val name: String? = null,
    val image: String? = null,
    @SerialName("peer_username") val peerUsername: String? = null,
    @SerialName("other_user_username") val otherUserUsername: String? = null,
    val username: String? = null,
    @SerialName("peer_full_name") val peerFullName: String? = null,
    @SerialName("other_user_full_name") val otherUserFullName: String? = null,
    @SerialName("peer_avatar_url") val peerAvatarUrl: String? = null,
    @SerialName("other_user_avatar") val otherUserAvatar: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("conversation_participants")
    val conversationParticipants: List<ConversationParticipantDto> = emptyList(),
    val participants: List<ConversationParticipantDto> = emptyList(),
    @SerialName("last_message_at") val lastMessageAt: String? = null,
    @SerialName("last_message_time") val lastMessageTime: String? = null,
    @SerialName("last_message_text") val lastMessageText: String? = null,
    @SerialName("last_message") val lastMessage: String? = null,
    @SerialName("last_message_type") val lastMessageType: String? = null,
    @SerialName("last_message_sender_id") val lastMessageSenderId: String? = null,
    @SerialName("is_last_message_from_me") val isLastMessageFromMe: Boolean? = null,
    @SerialName("last_message_delivery_status") val lastMessageDeliveryStatus: String? = null,
    @SerialName("last_message_is_sent") val lastMessageIsSent: Boolean = true,
    @SerialName("last_message_is_delivered") val lastMessageIsDelivered: Boolean = false,
    @SerialName("last_message_is_seen") val lastMessageIsSeen: Boolean = false,
    @SerialName("last_message_is_read") val lastMessageIsRead: Boolean = false,
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("is_archived") val isArchived: Boolean = false,
    @SerialName("is_pinned") val isPinned: Boolean = false,
    @SerialName("is_muted") val isMuted: Boolean = false,
    @SerialName("is_secret") val isSecret: Boolean = false,
    @SerialName("starter_user_id") val starterUserId: String? = null,
    @SerialName("starter_device_id") val starterDeviceId: String? = null,
    @SerialName("peer_device_id") val peerDeviceId: String? = null,
    val status: String? = null,
    @SerialName("request_status") val requestStatus: String? = null,
    @SerialName("message_request_status") val messageRequestStatus: String? = null,
    @SerialName("is_message_request") val isMessageRequest: Boolean = false,
    @SerialName("message_request") val messageRequest: Boolean = false,
    @SerialName("initiator_user_id") val initiatorUserId: String? = null,
    @SerialName("sent_count_while_pending") val sentCountWhilePending: Int = 0,
    @SerialName("max_pre_accept_messages") val maxPreAcceptMessages: Int? = null,
    @SerialName("can_send_message") val canSendMessage: Boolean? = null,
    @SerialName("lock_reason") val lockReason: String? = null,
    @SerialName("cooldown_until") val cooldownUntil: String? = null,
    @SerialName("is_verified") val isVerified: Boolean? = null,
    @SerialName("peer_is_verified") val peerIsVerified: Boolean? = null,
    @SerialName("other_user_is_verified") val otherUserIsVerified: Boolean? = null,
    @SerialName("verification_type") val verificationType: String? = null,
    @SerialName("peer_verification_type") val peerVerificationType: String? = null,
    @SerialName("other_user_verification_type") val otherUserVerificationType: String? = null,
    val role: String? = null,
    @SerialName("peer_role") val peerRole: String? = null,
    @SerialName("other_user_role") val otherUserRole: String? = null,
    @SerialName("account_type") val accountType: String? = null,
)

@Serializable
data class InitiationPolicyDto(
    @SerialName("peer_id") val peerId: String = "",
    @SerialName("can_initiate") val canInitiate: Boolean = true,
    @SerialName("is_cold_dm") val isColdDm: Boolean = false,
    @SerialName("requires_request_approval") val requiresRequestApproval: Boolean = false,
    @SerialName("requires_quota_spend") val requiresQuotaSpend: Boolean = false,
    @SerialName("existing_conversation_id") val existingConversationId: String? = null,
    @SerialName("gate_status") val gateStatus: String? = null,
    @SerialName("cooldown_until") val cooldownUntil: String? = null,
    @SerialName("block_reason_code") val blockReasonCode: String? = null,
    @SerialName("block_message") val blockMessage: String? = null,
)

@Serializable
data class ConversationParticipantDto(
    @SerialName("user_id") val userId: String? = null,
    val id: String? = null,
    @SerialName("unread_count") val unreadCount: Int? = null,
    val profiles: JsonElement? = null,
    val profile: JsonElement? = null,
)

@Serializable
data class MessagePageDto(
    val messages: List<MessageDto> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
    @SerialName("has_more") val hasMore: Boolean? = null,
)

internal fun MessagePageDto.hasMoreForPagination(): Boolean =
    hasMore ?: !nextCursor.isNullOrBlank()

@Serializable
data class MessageDto(
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("message_type") val messageType: String = "text",
    val content: String = "",
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("attachment_url") val attachmentUrl: String? = null,
    @SerialName("audio_url") val audioUrl: String? = null,
    @SerialName("attachment_file_name") val attachmentFileName: String? = null,
    @SerialName("attachment_mime_type") val attachmentMimeType: String? = null,
    @SerialName("attachment_size_bytes") val attachmentSizeBytes: Long? = null,
    @SerialName("audio_title") val audioTitle: String? = null,
    @SerialName("audio_artist") val audioArtist: String? = null,
    @SerialName("audio_album") val audioAlbum: String? = null,
    @SerialName("media_group_id") val mediaGroupId: String? = null,
    val duration: Int? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("edited_at") val editedAt: String? = null,
    @SerialName("deleted_at") val deletedAt: String? = null,
    @SerialName("is_sent") val isSent: Boolean = true,
    @SerialName("is_delivered") val isDelivered: Boolean = false,
    @SerialName("is_seen") val isSeen: Boolean = false,
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("is_secret") val isSecret: Boolean = false,
    @SerialName("reply_to_message_id") val replyToMessageId: String? = null,
    @SerialName("reply_to_content") val replyToContent: String? = null,
    @SerialName("reply_to_sender_name") val replyToSenderName: String? = null,
    @SerialName("reply_to_kind") val replyToKind: String? = null,
    @SerialName("is_forwarded") val isForwarded: Boolean = false,
    @SerialName("original_sender_id") val originalSenderId: String? = null,
    @SerialName("original_message_id") val originalMessageId: String? = null,
    @SerialName("forwarded_from_sender_name") val forwardedFromSenderName: String? = null,
    @SerialName("is_pinned") val isPinned: Boolean = false,
    val reactions: List<ReactionDto>? = null,
)

@Serializable
data class SendMessageRequest(
    val id: String,
    val content: String,
    @SerialName("message_type") val messageType: String = "text",
    @SerialName("media_url") val mediaUrl: String? = null,
    @SerialName("reply_to_message_id") val replyToMessageId: String? = null,
    @SerialName("reply_to_content") val replyToContent: String? = null,
    @SerialName("reply_to_sender_name") val replyToSenderName: String? = null,
    @SerialName("reply_to_kind") val replyToKind: String? = null,
    @SerialName("attachment_file_name") val attachmentFileName: String? = null,
    @SerialName("attachment_mime_type") val attachmentMimeType: String? = null,
    @SerialName("attachment_size_bytes") val attachmentSizeBytes: Long? = null,
    @SerialName("audio_title") val audioTitle: String? = null,
    @SerialName("audio_artist") val audioArtist: String? = null,
    @SerialName("audio_album") val audioAlbum: String? = null,
    @SerialName("media_group_id") val mediaGroupId: String? = null,
    val duration: Int? = null,
    @SerialName("ttl_seconds") val ttlSeconds: Int? = null,
)

@Serializable data class ActiveConversationRequest(val active: Boolean)
@Serializable data class UnpinMessageRequest(val message_id: String)
@Serializable data class TargetUserRequest(val target_user_id: String)
@Serializable data class ReportUserRequest(
    @SerialName("profile_id") val userId: String,
    val reason: String,
    @SerialName("additional_details") val additionalDetails: String? = null,
)
@Serializable data class BlockStatusDto(
    @SerialName("is_blocked") val isBlocked: Boolean = false,
    @SerialName("is_blocked_by") val isBlockedBy: Boolean = false,
    @SerialName("blocked_at") val blockedAt: String? = null,
    @SerialName("blocked_by_at") val blockedByAt: String? = null,
)
@Serializable data class EditMessageRequest(val content: String)
@Serializable data class ForwardMessageRequest(@SerialName("target_conversation_id") val targetConversationId: String)
@Serializable data class ReactionRequest(val emoji: String)
@Serializable data class BatchReactionsRequest(@SerialName("message_ids") val messageIds: List<String>)
@Serializable data class CreateConversationRequest(@SerialName("peer_id") val peerId: String, @SerialName("is_secret") val isSecret: Boolean = false)
@Serializable data class CreateGroupRequest(
    val name: String,
    @SerialName("member_ids") val memberIds: List<String>,
    @SerialName("image_url") val imageUrl: String? = null,
)
@Serializable data class GroupCreatedDto(val id: String)
@Serializable data class UpdateGroupRequest(
    val name: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
)
@Serializable data class GroupMembersRequest(@SerialName("member_ids") val memberIds: List<String>)
@Serializable data class AddedMembersResponse(val added: Int = 0)
@Serializable data class SetGroupAdminRequest(@SerialName("make_admin") val makeAdmin: Boolean)
@Serializable data class GroupInviteRequest(val enabled: Boolean? = null)
@Serializable data class GroupInviteDto(
    @SerialName("invite_code") val inviteCode: String? = null,
    val enabled: Boolean = true,
    @SerialName("invite_enabled") val inviteEnabled: Boolean? = null,
)
@Serializable data class GroupMembersResponse(val members: List<GroupMemberDto> = emptyList())
@Serializable data class GroupMemberDto(
    @SerialName("user_id") val userId: String,
    @SerialName("is_admin") val isAdmin: Boolean = false,
    @SerialName("joined_at") val joinedAt: String? = null,
)

@Serializable
data class ReactionDto(
    @SerialName("user_id") val userId: String = "",
    val emoji: String = "",
)

@Serializable
data class ReactionUpdateDto(
    @SerialName("message_id") val messageId: String = "",
    @SerialName("conversation_id") val conversationId: String = "",
    val reactions: List<ReactionDto>? = null,
)

@Serializable
data class GroupJoinRequestBody(
    val message: String = "",
)

@Serializable
data class GroupJoinRequestStatusDto(
    @SerialName("conversation_id") val conversationId: String = "",
    val status: String = "none",
    val message: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("already_member") val alreadyMember: Boolean = false,
)

@Serializable
data class MyGroupJoinRequestDto(
    @SerialName("conversation_id") val conversationId: String = "",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class MyGroupJoinRequestsResponse(
    val requests: List<MyGroupJoinRequestDto> = emptyList(),
)

@Serializable
data class GroupJoinRequestDto(
    @SerialName("conversation_id") val conversationId: String = "",
    @SerialName("user_id") val userId: String = "",
    val message: String? = null,
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String? = null,
    val username: String? = null,
    val avatar: String? = null,
)

@Serializable
data class GroupJoinRequestsResponse(
    val requests: List<GroupJoinRequestDto> = emptyList(),
)

@Serializable
data class GroupInvitePreviewDto(
    val id: String,
    val name: String,
    val image: String? = null,
    @SerialName("invite_enabled") val inviteEnabled: Boolean = true,
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("max_members") val maxMembers: Int = 0,
    @SerialName("is_full") val isFull: Boolean = false,
    @SerialName("is_member") val isMember: Boolean = false,
    val type: String = "group",
)

@Serializable
data class GroupInfoDto(
    val id: String,
    val name: String,
    val image: String? = null,
    @SerialName("created_by") val createdBy: String? = null,
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("max_members") val maxMembers: Int = 0,
    @SerialName("invite_code") val inviteCode: String? = null,
    @SerialName("invite_enabled") val inviteEnabled: Boolean = false,
    @SerialName("is_admin") val isAdmin: Boolean = false,
)

internal fun GroupInfoDto.isAdminFor(
    accountId: String,
    members: List<GroupMemberDto>,
): Boolean = isAdmin ||
    createdBy?.trim() == accountId.trim() ||
    members.any { it.userId.trim() == accountId.trim() && it.isAdmin }

@Serializable
data class PresignUploadRequest(
    @SerialName("object_key") val objectKey: String,
    @SerialName("content_type") val contentType: String,
    @SerialName("file_size") val fileSize: Long,
)

@Serializable
data class PresignUploadResponse(
    val url: String,
    val method: String = "PUT",
    val headers: Map<String, String> = emptyMap(),
    @SerialName("object_key") val objectKey: String,
    @SerialName("object_url") val objectUrl: String,
)

@Serializable
data class DeleteUploadRequest(@SerialName("object_key") val objectKey: String)

@Serializable
data class UploadDeleteResponse(val success: Boolean = false)

@Serializable
data class UploadPrivilegeProfileDto(
    val role: String? = null,
    @SerialName("account_type") val accountType: String? = null,
    @SerialName("is_verified") val isVerified: Boolean = false,
    @SerialName("verification_type") val verificationType: String? = null,
    @SerialName("premium_days_remaining") val premiumDaysRemaining: Int? = null,
    @SerialName("subscription_expires_at") val subscriptionExpiresAt: String? = null,
)

@Serializable
data class ProfileBatchRequest(@SerialName("user_ids") val userIds: List<String>)

@Serializable
data class ProfileBatchResponse(
    val profiles: List<ProfileDto> = emptyList(),
    val users: List<ProfileDto> = emptyList(),
) {
    /**
     * Search/batch endpoints use `profiles`, while follow-list responses use `users`.
     * Accept both without weakening either deployed contract.
     */
    val resolvedProfiles: List<ProfileDto>
        get() = profiles.ifEmpty { users }
}

@Serializable
data class ProfileDto(
    @SerialName("user_id") val userId: String = "",
    val id: String? = null,
    val username: String? = null,
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val bio: String? = null,
    @SerialName("is_verified") val isVerified: Boolean? = null,
    @SerialName("user_is_verified") val userIsVerified: Boolean? = null,
    @SerialName("verification_type") val verificationType: String? = null,
    val role: String? = null,
    @SerialName("account_type") val accountType: String? = null,
) {
    val resolvedUserId: String
        get() = userId.trim().ifEmpty { id?.trim().orEmpty() }

    val resolvedIsVerified: Boolean?
        get() = isVerified ?: userIsVerified

    val resolvedRole: String?
        get() = role?.trim()?.takeIf(String::isNotEmpty)
            ?: accountType?.trim()?.takeIf(String::isNotEmpty)
}

@Serializable
data class ProfileNoteDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String,
    val content: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String,
)

@Serializable
data class UpsertProfileNoteRequest(val content: String)

@Serializable
data class ConversationKeysDto(
    val participants: List<String> = emptyList(),
)

@Serializable
data class DuelPreviewPlayerDto(
    val id: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
)

@Serializable
data class DuelPreviewDto(
    val matchId: String = "",
    val status: String = "",
    val gameEnabled: Boolean = true,
    val player1: DuelPreviewPlayerDto = DuelPreviewPlayerDto(),
    val player2: DuelPreviewPlayerDto? = null,
    val entryFee: Long = 0L,
    val baseEntryFee: Long = 0L,
    val winCoinBonus: Long = 0L,
    val canJoin: Boolean = false,
    val isParticipant: Boolean = false,
    val viewerAtLimit: Boolean = false,
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L,
    val isExpired: Boolean = false,
    val cancelReason: String? = null,
)

@Serializable
data class OneTimePreKeyDto(
    @SerialName("key_id") val keyId: Long,
    @SerialName("public_key") val publicKey: String,
)

@Serializable
data class UploadPreKeysRequest(
    @SerialName("identity_key") val identityKey: String,
    @SerialName("signing_key") val signingKey: String = "",
    @SerialName("signed_prekey_id") val signedPreKeyId: Long,
    @SerialName("signed_prekey") val signedPreKey: String,
    @SerialName("signed_prekey_sig") val signedPreKeySig: String,
    @SerialName("one_time_prekeys") val oneTimePreKeys: List<OneTimePreKeyDto> = emptyList(),
)

@Serializable
data class PreKeyCountDto(
    val count: Int = 0,
)

@Serializable
data class PreKeyBundleDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("identity_key") val identityKey: String = "",
    @SerialName("signing_key") val signingKey: String = "",
    @SerialName("signed_prekey_id") val signedPreKeyId: Long = 0L,
    @SerialName("signed_prekey") val signedPreKey: String = "",
    @SerialName("signed_prekey_sig") val signedPreKeySig: String = "",
    @SerialName("one_time_prekey") val oneTimePreKey: OneTimePreKeyDto? = null,
    @SerialName("remaining_one_time") val remainingOneTime: Int = 0,
)

@Serializable
data class SessionAlertActionRequest(
    @SerialName("session_id") val sessionId: String,
    val action: String,
    @SerialName("message_id") val messageId: String? = null,
    @SerialName("current_session_id") val currentSessionId: String? = null,
)

@Serializable
data class SessionAlertActionResponse(
    val success: Boolean = false,
    @SerialName("session_id") val sessionId: String = "",
    @SerialName("approval_status") val approvalStatus: String = "",
    @SerialName("updated_content") val updatedContent: String = "",
)

@Serializable
data class CreateChatContractRequest(
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("message_id") val messageId: String? = null,
    @SerialName("party_b_id") val partyBId: String,
    @SerialName("party_a_name") val partyAName: String = "",
    @SerialName("party_b_name") val partyBName: String = "",
    val category: String = "general",
    val title: String,
    val terms: String,
    @SerialName("amount_label") val amountLabel: String = "",
    @SerialName("due_at") val dueAt: String = "",
    @SerialName("attachment_name") val attachmentName: String = "",
    @SerialName("attachment_sha256") val attachmentSha256: String = "",
    @SerialName("party_a_pubkey") val partyAPubKey: String,
    @SerialName("party_a_signature") val partyASignature: String,
)

@Serializable
data class SignChatContractRequest(
    @SerialName("party_b_pubkey") val partyBPubKey: String,
    @SerialName("party_b_signature") val partyBSignature: String,
)

@Serializable
data class ContractReasonRequest(
    val reason: String = "",
)

@Serializable
data class TerminationRequestBody(
    val reason: String,
    val pubkey: String,
    val signature: String,
    @SerialName("requested_at") val requestedAt: String,
)

@Serializable
data class TerminationConfirmBody(
    val pubkey: String,
    val signature: String,
)

@Serializable
data class ContractEventDto(
    val id: String = "",
    @SerialName("contract_id") val contractId: String = "",
    @SerialName("actor_id") val actorId: String = "",
    @SerialName("actor_name") val actorName: String = "",
    @SerialName("event_type") val eventType: String = "",
    val reason: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ContractEventsResponseDto(
    val events: List<ContractEventDto> = emptyList(),
)

@Serializable
data class ContractWebViewTokenDto(
    val token: String = "",
    @SerialName("tracking_code") val trackingCode: String = "",
    @SerialName("expires_at") val expiresAt: String = "",
    @SerialName("verify_url") val verifyUrl: String = "",
)

@Serializable
data class ContractListDto(
    val contracts: List<ChatContractDto> = emptyList(),
)

@Serializable
data class ChatContractDto(
    val id: String = "",
    @SerialName("tracking_code") val trackingCode: String = "",
    val status: String = "pending",
    @SerialName("party_a_name") val partyAName: String = "",
    @SerialName("party_b_name") val partyBName: String = "",
    @SerialName("party_a_completed") val partyACompleted: Boolean = false,
    @SerialName("party_b_completed") val partyBCompleted: Boolean = false,
    @SerialName("party_a_verified") val partyAVerified: Boolean = false,
    @SerialName("party_b_verified") val partyBVerified: Boolean = false,
    @SerialName("termination_canonical_payload") val terminationCanonicalPayload: String = "",
    @SerialName("termination_verified") val terminationVerified: Boolean = false,
)

@Serializable
data class CreateSprintRoomRequest(
    @SerialName("post_id") val postId: String = "",
    @SerialName("conversation_id") val conversationId: String = "",
    val topic: String,
    @SerialName("post_excerpt") val postExcerpt: String = "",
    @SerialName("duration_minutes") val durationMinutes: Int = 60,
)

@Serializable
data class SprintSummaryDto(
    val topic: String = "",
    val overview: String = "",
    @SerialName("consensus_points") val consensusPoints: List<String> = emptyList(),
    @SerialName("key_quotes") val keyQuotes: List<String> = emptyList(),
    @SerialName("action_items") val actionItems: List<String> = emptyList(),
    @SerialName("message_count") val messageCount: Int = 0,
    @SerialName("participant_count") val participantCount: Int = 1,
    @SerialName("used_ai") val usedAi: Boolean = false,
)

@Serializable
data class SprintRoomDto(
    val id: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("conversation_id") val conversationId: String = "",
    @SerialName("creator_id") val creatorId: String = "",
    val scope: String = "",
    val topic: String = "",
    @SerialName("post_excerpt") val postExcerpt: String = "",
    val status: String = "active",
    @SerialName("duration_minutes") val durationMinutes: Int = 60,
    @SerialName("participant_count") val participantCount: Int = 1,
    @SerialName("remaining_seconds") val remainingSeconds: Long = 0,
    val summary: SprintSummaryDto? = null,
)

@Serializable
data class SprintRoomListDto(
    @SerialName("sprint_rooms") val sprintRooms: List<SprintRoomDto> = emptyList(),
)
