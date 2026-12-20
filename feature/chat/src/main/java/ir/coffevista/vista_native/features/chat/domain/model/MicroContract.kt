package ir.coffevista.vista_native.features.chat.domain.model

import androidx.compose.runtime.Immutable
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.features.chat.data.security.Ed25519Crypto
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import java.util.UUID
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Immutable
@Serializable
data class MicroContractEvent(
    val id: String = "",
    @SerialName("contract_id") val contractId: String = "",
    @SerialName("actor_id") val actorId: String = "",
    @SerialName("actor_name") val actorName: String = "",
    @SerialName("event_type") val eventType: String = "",
    val reason: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

@Immutable
@Serializable
data class MicroContractPayload(
    val type: String = TYPE_MICRO_CONTRACT,
    val id: String,
    @SerialName("tracking_code") val trackingCode: String = "",
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("party_a_id") val partyAId: String,
    @SerialName("party_b_id") val partyBId: String,
    @SerialName("party_a_name") val partyAName: String = "طرف اول",
    @SerialName("party_b_name") val partyBName: String = "طرف دوم",
    val category: String = CATEGORY_GENERAL,
    val title: String,
    val terms: String,
    @SerialName("amount_label") val amountLabel: String = "",
    @SerialName("due_at_iso") val dueAtIso: String = "",
    @SerialName("due_at_jalali") val dueAtJalali: String = "",
    @SerialName("due_at_epoch_ms") val dueAtEpochMillis: Long? = null,
    @SerialName("attachment_name") val attachmentName: String = "",
    @SerialName("attachment_sha256") val attachmentSha256: String = "",
    @SerialName("event_action") val eventAction: String = "",
    @SerialName("rejection_reason") val rejectionReason: String = "",
    @SerialName("party_a_pubkey") val partyAPubKey: String,
    @SerialName("party_a_signature") val partyASignature: String,
    @SerialName("party_a_signed_at") val partyASignedAtEpochMillis: Long,
    @SerialName("party_b_pubkey") val partyBPubKey: String? = null,
    @SerialName("party_b_signature") val partyBSignature: String? = null,
    @SerialName("party_b_signed_at") val partyBSignedAtEpochMillis: Long? = null,
    val status: String = STATUS_PENDING,
    @SerialName("party_a_completed") val partyACompleted: Boolean = false,
    @SerialName("party_b_completed") val partyBCompleted: Boolean = false,
    @SerialName("termination_requested_by") val terminationRequestedBy: String? = null,
    @SerialName("termination_reason") val terminationReason: String = "",
    @SerialName("termination_requested_at_iso") val terminationRequestedAtIso: String = "",
    @SerialName("termination_requested_at_epoch_ms") val terminationRequestedAtEpochMillis: Long? = null,
    @SerialName("termination_req_pubkey") val terminationReqPubKey: String? = null,
    @SerialName("termination_req_signature") val terminationReqSignature: String? = null,
    @SerialName("termination_confirm_pubkey") val terminationConfirmPubKey: String? = null,
    @SerialName("termination_confirm_signature") val terminationConfirmSignature: String? = null,
    @SerialName("terminated_at_epoch_ms") val terminatedAtEpochMillis: Long? = null,
    @SerialName("disputed_by") val disputedBy: String? = null,
    @SerialName("dispute_reason") val disputeReason: String = "",
    @SerialName("disputed_at_epoch_ms") val disputedAtEpochMillis: Long? = null,
    @SerialName("updated_at") val updatedAtEpochMillis: Long = partyASignedAtEpochMillis,
) {
    fun canonicalPayload(): String = MicroContractCodec.buildCanonicalPayload(
        contractId = id,
        conversationId = conversationId,
        partyAId = partyAId,
        partyBId = partyBId,
        title = title,
        terms = terms,
        amountLabel = amountLabel,
        dueAtIso = dueAtIso,
        attachmentSha256 = attachmentSha256,
    )

    fun payloadSha256Hex(): String = MicroContractCodec.sha256Hex(canonicalPayload())

    fun terminationCanonicalPayload(): String? {
        val requester = terminationRequestedBy?.takeIf(String::isNotBlank) ?: return null
        val requestedIso = terminationRequestedAtIso.takeIf(String::isNotBlank) ?: return null
        return MicroContractCodec.buildTerminationCanonicalPayload(
            contractId = id,
            trackingCode = trackingCode,
            payloadSha256 = payloadSha256Hex(),
            requesterId = requester,
            reason = terminationReason,
            requestedAtIso = requestedIso,
        )
    }

    fun verifyPartyA(): Boolean =
        MicroContractCodec.verifySignatureBase64(partyAPubKey, partyASignature, canonicalPayload())

    fun verifyPartyB(): Boolean {
        val pub = partyBPubKey?.takeIf(String::isNotBlank) ?: return false
        val sig = partyBSignature?.takeIf(String::isNotBlank) ?: return false
        return MicroContractCodec.verifySignatureBase64(pub, sig, canonicalPayload())
    }

    fun verifyTerminationReq(): Boolean {
        val canon = terminationCanonicalPayload() ?: return false
        val pub = terminationReqPubKey?.takeIf(String::isNotBlank) ?: return false
        val sig = terminationReqSignature?.takeIf(String::isNotBlank) ?: return false
        return MicroContractCodec.verifySignatureBase64(pub, sig, canon)
    }

    fun verifyTerminationConfirm(): Boolean {
        val canon = terminationCanonicalPayload() ?: return false
        val pub = terminationConfirmPubKey?.takeIf(String::isNotBlank) ?: return false
        val sig = terminationConfirmSignature?.takeIf(String::isNotBlank) ?: return false
        return MicroContractCodec.verifySignatureBase64(pub, sig, canon)
    }

    val displayTrackingCode: String
        get() = trackingCode.ifBlank { id.take(8).uppercase(Locale.US) }

    val isSealedOrCompleted: Boolean
        get() = status == STATUS_SEALED || status == STATUS_COMPLETED

    val isTerminated: Boolean
        get() = status == STATUS_TERMINATED

    fun isCryptographicallyValid(): Boolean = when (status) {
        STATUS_SEALED, STATUS_COMPLETED, STATUS_DISPUTED, STATUS_TERMINATION_REQUESTED ->
            verifyPartyA() && verifyPartyB()
        STATUS_TERMINATED ->
            verifyPartyA() && verifyPartyB() && verifyTerminationReq() && verifyTerminationConfirm()
        else -> verifyPartyA()
    }

    fun remainingText(nowMillis: Long = System.currentTimeMillis()): String? {
        val due = dueAtEpochMillis ?: return null
        if (status in setOf(STATUS_COMPLETED, STATUS_REJECTED, STATUS_WITHDRAWN, STATUS_TERMINATED, STATUS_EXPIRED)) {
            return null
        }
        val diffMs = due - nowMillis
        if (diffMs <= 0L) return "سررسید گذشته"
        val hours = diffMs / 3_600_000L
        if (hours < 24L) return "${hours.coerceAtLeast(1L).toPersianDigits()} ساعت مانده"
        val days = (diffMs + 86_399_999L) / 86_400_000L
        return "${days.toPersianDigits()} روز مانده"
    }

    companion object {
        const val TYPE_MICRO_CONTRACT = "micro_contract"
        const val STATUS_PENDING = "pending"
        const val STATUS_WITHDRAWN = "withdrawn"
        const val STATUS_REJECTED = "rejected"
        const val STATUS_EXPIRED = "expired"
        const val STATUS_SEALED = "sealed"
        const val STATUS_COMPLETED = "completed"
        const val STATUS_TERMINATION_REQUESTED = "termination_requested"
        const val STATUS_TERMINATED = "terminated"
        const val STATUS_DISPUTED = "disputed"

        const val CATEGORY_GENERAL = "general"
        const val CATEGORY_FREELANCE = "freelance"
        const val CATEGORY_SALE = "sale"
        const val CATEGORY_LOAN = "loan"
    }
}

object MicroContractCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    fun categoryLabel(category: String): String = when (category.lowercase(Locale.US)) {
        MicroContractPayload.CATEGORY_FREELANCE -> "پروژه و فریلنس"
        MicroContractPayload.CATEGORY_SALE -> "خرید و فروش"
        MicroContractPayload.CATEGORY_LOAN -> "امانت و قرض"
        else -> "توافق آزاد"
    }

    fun eventLabel(eventType: String): String = when (eventType.lowercase(Locale.US)) {
        "created" -> "ایجاد و امضای طرف اول"
        "signed" -> "امضای متقابل و مهر دوطرفه"
        "withdrawn" -> "انصراف پیشنهاددهنده پیش از امضا"
        "rejected" -> "رد پیشنهاد توسط طرف مقابل"
        "expired" -> "پایان مهلت امضا (انقضا)"
        "completion_marked" -> "اعلام انجام تعهد توسط یکی از طرفین"
        "completed" -> "تکمیل نهایی با تأیید دوطرفه"
        "termination_requested" -> "درخواست فسخ دوطرفه"
        "termination_confirmed" -> "تأیید اقاله و فسخ دوطرفه"
        "termination_rejected" -> "مخالفت با درخواست فسخ"
        "termination_cancelled" -> "انصراف از درخواست فسخ"
        "disputed" -> "ثبت اعلام اختلاف رسمی"
        else -> eventType
    }

    fun formatEventPillText(contract: MicroContractPayload): String {
        val action = contract.eventAction.ifBlank { contract.status }.lowercase(Locale.US)
        val codeSuffix = if (contract.trackingCode.isNotBlank()) " • ${contract.trackingCode}" else ""
        return when (action) {
            "sign", "sealed" -> "قول‌نامه «${contract.title}» امضا و مهر شد$codeSuffix"
            "withdraw", "withdrawn" -> "پیشنهاد قول‌نامه «${contract.title}» لغو شد$codeSuffix"
            "reject", "rejected" -> "قول‌نامه «${contract.title}» رد شد$codeSuffix"
            "complete", "completed" -> if (contract.status == MicroContractPayload.STATUS_COMPLETED) {
                "انجام «${contract.title}» توسط دو طرف تأیید شد"
            } else {
                "یکی از طرفین انجام «${contract.title}» را تأیید کرد"
            }
            "terminate_request", "termination_requested" -> "درخواست فسخ «${contract.title}» ثبت شد$codeSuffix"
            "terminate_confirm", "terminated" -> "قول‌نامه «${contract.title}» با امضای دوطرفه فسخ شد$codeSuffix"
            "terminate_reject" -> "درخواست فسخ «${contract.title}» رد شد"
            "terminate_cancel" -> "درخواست فسخ «${contract.title}» پس گرفته شد"
            "dispute", "disputed" -> "اعلام اختلاف برای «${contract.title}» ثبت شد$codeSuffix"
            else -> "وضعیت قول‌نامه «${contract.title}» به‌روزرسانی شد"
        }
    }

    /**
     * Exact byte-for-byte canonical payload verified by Go's `BuildContractCanonicalPayload`
     * and web's `buildContractCanonicalPayloadWeb`.
     */
    fun buildCanonicalPayload(
        contractId: String,
        conversationId: String,
        partyAId: String,
        partyBId: String,
        title: String,
        terms: String,
        amountLabel: String = "",
        dueAtIso: String = "",
        attachmentSha256: String = "",
    ): String = listOf(
        "vista-seal:v1",
        contractId.trim().lowercase(Locale.US),
        conversationId.trim().lowercase(Locale.US),
        partyAId.trim().lowercase(Locale.US),
        partyBId.trim().lowercase(Locale.US),
        sha256Hex(title.trim()),
        sha256Hex(terms.trim()),
        sha256Hex(amountLabel.trim()),
        dueAtIso.trim(),
        attachmentSha256.trim().lowercase(Locale.US),
    ).joinToString("|")

    /**
     * Exact byte-for-byte canonical payload for bilateral termination (اقاله دوطرفه).
     */
    fun buildTerminationCanonicalPayload(
        contractId: String,
        trackingCode: String,
        payloadSha256: String,
        requesterId: String,
        reason: String,
        requestedAtIso: String,
    ): String = listOf(
        "vista-seal-terminate:v1",
        contractId.trim().lowercase(Locale.US),
        trackingCode.trim().uppercase(Locale.US).replace(" ", ""),
        payloadSha256.trim().lowercase(Locale.US),
        requesterId.trim().lowercase(Locale.US),
        sha256Hex(reason.trim()),
        requestedAtIso.trim(),
    ).joinToString("|")

    fun sha256Hex(input: String): String =
        sha256Hex(input.toByteArray(Charsets.UTF_8))

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun formatWholeSecondUtcIso(epochMillis: Long = System.currentTimeMillis()): String =
        DateTimeFormatter.ISO_INSTANT.format(
            Instant.ofEpochMilli(epochMillis).truncatedTo(ChronoUnit.SECONDS).atOffset(ZoneOffset.UTC),
        )

    @OptIn(ExperimentalEncodingApi::class)
    fun signPayloadBase64(seed: ByteArray, canonicalPayload: String): String {
        val sig = Ed25519Crypto.sign(seed, canonicalPayload.toByteArray(Charsets.UTF_8))
        return Base64.encode(sig)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun verifySignatureBase64(pubKeyB64: String, signatureB64: String, canonicalPayload: String): Boolean {
        val pub = runCatching { Base64.decode(pubKeyB64.trim()) }.getOrNull() ?: return false
        val sig = runCatching { Base64.decode(signatureB64.trim()) }.getOrNull() ?: return false
        return Ed25519Crypto.verify(pub, canonicalPayload.toByteArray(Charsets.UTF_8), sig)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun createSignedDraft(
        conversationId: String,
        partyAId: String,
        partyBId: String,
        partyAName: String,
        partyBName: String,
        title: String,
        terms: String,
        amountLabel: String,
        dueAtEpochMillis: Long?,
        dueAtJalali: String,
        keyPair: Ed25519Crypto.SigningKeyPair,
        contractId: String = UUID.randomUUID().toString(),
        nowEpochMillis: Long = System.currentTimeMillis(),
        category: String = MicroContractPayload.CATEGORY_GENERAL,
        attachmentName: String = "",
        attachmentSha256: String = "",
    ): MicroContractPayload {
        val dueIso = dueAtEpochMillis?.let { formatWholeSecondUtcIso(it) }.orEmpty()
        val canonical = buildCanonicalPayload(
            contractId = contractId,
            conversationId = conversationId,
            partyAId = partyAId,
            partyBId = partyBId,
            title = title,
            terms = terms,
            amountLabel = amountLabel,
            dueAtIso = dueIso,
            attachmentSha256 = attachmentSha256,
        )
        val pubB64 = Base64.encode(keyPair.publicKey)
        val sigB64 = signPayloadBase64(keyPair.seed, canonical)
        val cleanPartyA = partyAName.trim().takeUnless { it.isBlank() || it == "شما" } ?: "طرف اول"
        val cleanPartyB = partyBName.trim().takeUnless { it.isBlank() || it == "شما" } ?: "طرف دوم"
        return MicroContractPayload(
            id = contractId,
            conversationId = conversationId,
            partyAId = partyAId,
            partyBId = partyBId,
            partyAName = cleanPartyA,
            partyBName = cleanPartyB,
            category = category.ifBlank { MicroContractPayload.CATEGORY_GENERAL },
            title = title.trim(),
            terms = terms.trim(),
            amountLabel = amountLabel.trim(),
            dueAtIso = dueIso,
            dueAtJalali = dueAtJalali.trim(),
            dueAtEpochMillis = dueAtEpochMillis,
            attachmentName = attachmentName.trim(),
            attachmentSha256 = attachmentSha256.trim().lowercase(Locale.US),
            eventAction = "create",
            partyAPubKey = pubB64,
            partyASignature = sigB64,
            partyASignedAtEpochMillis = nowEpochMillis,
            status = MicroContractPayload.STATUS_PENDING,
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun counterSign(
        contract: MicroContractPayload,
        keyPair: Ed25519Crypto.SigningKeyPair,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload {
        val canonical = contract.canonicalPayload()
        val pubB64 = Base64.encode(keyPair.publicKey)
        val sigB64 = signPayloadBase64(keyPair.seed, canonical)
        return contract.copy(
            partyBPubKey = pubB64,
            partyBSignature = sigB64,
            partyBSignedAtEpochMillis = nowEpochMillis,
            status = MicroContractPayload.STATUS_SEALED,
            eventAction = "sign",
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    fun markWithdrawn(
        contract: MicroContractPayload,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload = contract.copy(
        status = MicroContractPayload.STATUS_WITHDRAWN,
        eventAction = "withdraw",
        updatedAtEpochMillis = nowEpochMillis,
    )

    fun markCompleted(
        contract: MicroContractPayload,
        actorId: String,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload {
        val aDone = contract.partyACompleted || actorId == contract.partyAId
        val bDone = contract.partyBCompleted || actorId == contract.partyBId
        val nextStatus = if (aDone && bDone) MicroContractPayload.STATUS_COMPLETED else contract.status
        return contract.copy(
            partyACompleted = aDone,
            partyBCompleted = bDone,
            status = nextStatus,
            eventAction = if (aDone && bDone) "completed" else "complete",
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    fun markRejected(
        contract: MicroContractPayload,
        reason: String = "",
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload = contract.copy(
        status = MicroContractPayload.STATUS_REJECTED,
        rejectionReason = reason.trim(),
        eventAction = "reject",
        updatedAtEpochMillis = nowEpochMillis,
    )

    @OptIn(ExperimentalEncodingApi::class)
    fun requestTermination(
        contract: MicroContractPayload,
        requesterId: String,
        reason: String,
        keyPair: Ed25519Crypto.SigningKeyPair,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload {
        val cleanReason = reason.trim()
        val requestedIso = formatWholeSecondUtcIso(nowEpochMillis)
        val termCanon = buildTerminationCanonicalPayload(
            contractId = contract.id,
            trackingCode = contract.trackingCode,
            payloadSha256 = contract.payloadSha256Hex(),
            requesterId = requesterId,
            reason = cleanReason,
            requestedAtIso = requestedIso,
        )
        val pubB64 = Base64.encode(keyPair.publicKey)
        val sigB64 = signPayloadBase64(keyPair.seed, termCanon)
        return contract.copy(
            status = MicroContractPayload.STATUS_TERMINATION_REQUESTED,
            eventAction = "terminate_request",
            terminationRequestedBy = requesterId,
            terminationReason = cleanReason,
            terminationRequestedAtIso = requestedIso,
            terminationRequestedAtEpochMillis = nowEpochMillis,
            terminationReqPubKey = pubB64,
            terminationReqSignature = sigB64,
            terminationConfirmPubKey = null,
            terminationConfirmSignature = null,
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun confirmTermination(
        contract: MicroContractPayload,
        keyPair: Ed25519Crypto.SigningKeyPair,
        canonicalOverride: String? = null,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload {
        val termCanon = canonicalOverride?.takeIf(String::isNotBlank)
            ?: contract.terminationCanonicalPayload()
            ?: error("Missing termination canonical payload")
        val pubB64 = Base64.encode(keyPair.publicKey)
        val sigB64 = signPayloadBase64(keyPair.seed, termCanon)
        return contract.copy(
            status = MicroContractPayload.STATUS_TERMINATED,
            eventAction = "terminate_confirm",
            terminationConfirmPubKey = pubB64,
            terminationConfirmSignature = sigB64,
            terminatedAtEpochMillis = nowEpochMillis,
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    fun rejectTermination(
        contract: MicroContractPayload,
        reason: String = "",
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload = contract.copy(
        status = MicroContractPayload.STATUS_SEALED,
        eventAction = "terminate_reject",
        rejectionReason = reason.trim(),
        terminationRequestedBy = null,
        terminationReason = "",
        terminationRequestedAtIso = "",
        terminationRequestedAtEpochMillis = null,
        terminationReqPubKey = null,
        terminationReqSignature = null,
        terminationConfirmPubKey = null,
        terminationConfirmSignature = null,
        updatedAtEpochMillis = nowEpochMillis,
    )

    fun cancelTermination(
        contract: MicroContractPayload,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload = contract.copy(
        status = MicroContractPayload.STATUS_SEALED,
        eventAction = "terminate_cancel",
        terminationRequestedBy = null,
        terminationReason = "",
        terminationRequestedAtIso = "",
        terminationRequestedAtEpochMillis = null,
        terminationReqPubKey = null,
        terminationReqSignature = null,
        terminationConfirmPubKey = null,
        terminationConfirmSignature = null,
        updatedAtEpochMillis = nowEpochMillis,
    )

    fun markDisputed(
        contract: MicroContractPayload,
        actorId: String,
        reason: String,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload = contract.copy(
        status = MicroContractPayload.STATUS_DISPUTED,
        eventAction = "dispute",
        disputedBy = actorId,
        disputeReason = reason.trim(),
        disputedAtEpochMillis = nowEpochMillis,
        updatedAtEpochMillis = nowEpochMillis,
    )

    fun serialize(contract: MicroContractPayload): String = json.encodeToString(contract)

    fun tryParse(raw: String?, transportType: String? = null): MicroContractPayload? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || !trimmed.startsWith("{")) return null
        val isExplicitType = transportType.equals(MicroContractPayload.TYPE_MICRO_CONTRACT, ignoreCase = true) ||
            trimmed.contains(""""type":"micro_contract"""") ||
            trimmed.contains(""""type": "micro_contract"""")
        if (!isExplicitType) return null
        return runCatching {
            val parsed = json.decodeFromString(MicroContractPayload.serializer(), trimmed)
            if (parsed.id.isBlank() || parsed.title.isBlank()) null else parsed
        }.getOrNull()
    }

    private val TERMINAL_STATUSES = setOf(
        MicroContractPayload.STATUS_COMPLETED,
        MicroContractPayload.STATUS_TERMINATED,
        MicroContractPayload.STATUS_WITHDRAWN,
        MicroContractPayload.STATUS_REJECTED,
        MicroContractPayload.STATUS_EXPIRED,
    )

    private val SEALED_OR_LATER_STATUSES = setOf(
        MicroContractPayload.STATUS_SEALED,
        MicroContractPayload.STATUS_COMPLETED,
        MicroContractPayload.STATUS_TERMINATION_REQUESTED,
        MicroContractPayload.STATUS_TERMINATED,
        MicroContractPayload.STATUS_DISPUTED,
    )

    private fun isAllowedTransition(prevStatus: String, nextStatus: String): Boolean {
        if (prevStatus == nextStatus) return true
        // Never allow reverting a sealed/terminated/completed contract back to pending/rejected/withdrawn
        if (prevStatus in SEALED_OR_LATER_STATUSES && nextStatus !in SEALED_OR_LATER_STATUSES) {
            return false
        }
        if (prevStatus == MicroContractPayload.STATUS_TERMINATED || prevStatus == MicroContractPayload.STATUS_COMPLETED) {
            return false
        }
        return true
    }

    /**
     * Resolves the latest cryptographically valid state for each contract ID across
     * all messages in a conversation, preserving tracking code and real party names.
     */
    fun resolveLatestStates(messages: List<Message>): Map<String, MicroContractPayload> {
        val latest = HashMap<String, Pair<Long, MicroContractPayload>>()
        for (msg in messages.sortedBy { it.createdAtEpochMillis }) {
            val raw = when (val c = msg.content) {
                is MessageContent.Structured -> c.payload
                is MessageContent.Text -> c.value
                else -> null
            } ?: continue
            val parsed = tryParse(raw, msg.transportType) ?: continue
            // Enforce full cryptographic validity for the claimed state (Party A + Party B + termination signatures).
            if (!parsed.isCryptographicallyValid()) continue
            // Reject cross-conversation contract replay.
            if (parsed.conversationId.isNotBlank() && !parsed.conversationId.equals(msg.conversationId, ignoreCase = true)) {
                continue
            }
            // Reject third-party spoofed frames from users who are neither Party A nor Party B.
            if (msg.senderId.isNotBlank() &&
                msg.senderId != "system" &&
                msg.senderId != parsed.partyAId &&
                (parsed.partyBId.isBlank() || msg.senderId != parsed.partyBId)
            ) {
                continue
            }
            val existingEntry = latest[parsed.id]
            val prev = existingEntry?.second
            if (prev != null) {
                if (!isAllowedTransition(prev.status, parsed.status)) continue
                // Never allow Party A's or Party B's identity keys to be swapped after signing.
                if (prev.partyAPubKey != parsed.partyAPubKey) continue
                if (!prev.partyBPubKey.isNullOrBlank() && parsed.partyBPubKey != prev.partyBPubKey) continue
            }
            val orderTs = msg.createdAtEpochMillis
            if (existingEntry == null ||
                orderTs > existingEntry.first ||
                (orderTs == existingEntry.first && parsed.updatedAtEpochMillis >= prev!!.updatedAtEpochMillis)
            ) {
                val merged = parsed.copy(
                    trackingCode = parsed.trackingCode.ifBlank { prev?.trackingCode.orEmpty() },
                    partyAName = parsed.partyAName.takeUnless { it.isBlank() || it == "شما" }
                        ?: prev?.partyAName.takeUnless { it.isNullOrBlank() || it == "شما" }
                        ?: "طرف اول",
                    partyBName = parsed.partyBName.takeUnless { it.isBlank() || it == "شما" }
                        ?: prev?.partyBName.takeUnless { it.isNullOrBlank() || it == "شما" }
                        ?: "طرف دوم",
                )
                latest[parsed.id] = orderTs to merged
            }
        }
        return latest.mapValues { it.value.second }
    }

    /**
     * Maps each contract ID to the `stableKey` of the earliest message containing it,
     * so the origin message renders the full live card and subsequent frames render as Event Pills.
     */
    fun resolveOriginMessageKeys(messages: List<Message>): Map<String, String> {
        val origins = HashMap<String, Pair<Long, String>>()
        for (msg in messages) {
            val raw = when (val c = msg.content) {
                is MessageContent.Structured -> c.payload
                is MessageContent.Text -> c.value
                else -> null
            } ?: continue
            val parsed = tryParse(raw, msg.transportType) ?: continue
            val existing = origins[parsed.id]
            if (existing == null || msg.createdAtEpochMillis < existing.first) {
                origins[parsed.id] = msg.createdAtEpochMillis to msg.stableKey
            }
        }
        return origins.mapValues { it.value.second }
    }
}
