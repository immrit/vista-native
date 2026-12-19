package ir.coffevista.vista_native.features.chat.domain.model

import androidx.compose.runtime.Immutable
import ir.coffevista.vista_native.core.common.toPersianDigits
import ir.coffevista.vista_native.features.chat.data.security.Ed25519Crypto
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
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
data class MicroContractPayload(
    val type: String = TYPE_MICRO_CONTRACT,
    val id: String,
    @SerialName("conversation_id") val conversationId: String,
    @SerialName("party_a_id") val partyAId: String,
    @SerialName("party_b_id") val partyBId: String,
    @SerialName("party_a_name") val partyAName: String = "فرستنده",
    @SerialName("party_b_name") val partyBName: String = "طرف مقابل",
    val title: String,
    val terms: String,
    @SerialName("amount_label") val amountLabel: String = "",
    @SerialName("due_at_iso") val dueAtIso: String = "",
    @SerialName("due_at_jalali") val dueAtJalali: String = "",
    @SerialName("due_at_epoch_ms") val dueAtEpochMillis: Long? = null,
    @SerialName("attachment_sha256") val attachmentSha256: String = "",
    @SerialName("party_a_pubkey") val partyAPubKey: String,
    @SerialName("party_a_signature") val partyASignature: String,
    @SerialName("party_a_signed_at") val partyASignedAtEpochMillis: Long,
    @SerialName("party_b_pubkey") val partyBPubKey: String? = null,
    @SerialName("party_b_signature") val partyBSignature: String? = null,
    @SerialName("party_b_signed_at") val partyBSignedAtEpochMillis: Long? = null,
    val status: String = STATUS_PENDING,
    @SerialName("party_a_completed") val partyACompleted: Boolean = false,
    @SerialName("party_b_completed") val partyBCompleted: Boolean = false,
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

    fun verifyPartyA(): Boolean =
        MicroContractCodec.verifySignatureBase64(partyAPubKey, partyASignature, canonicalPayload())

    fun verifyPartyB(): Boolean {
        val pub = partyBPubKey?.takeIf(String::isNotBlank) ?: return false
        val sig = partyBSignature?.takeIf(String::isNotBlank) ?: return false
        return MicroContractCodec.verifySignatureBase64(pub, sig, canonicalPayload())
    }

    val isSealedOrCompleted: Boolean
        get() = status == STATUS_SEALED || status == STATUS_COMPLETED

    fun isCryptographicallyValid(): Boolean = when {
        status == STATUS_SEALED || status == STATUS_COMPLETED -> verifyPartyA() && verifyPartyB()
        else -> verifyPartyA()
    }

    fun remainingText(nowMillis: Long = System.currentTimeMillis()): String? {
        val due = dueAtEpochMillis ?: return null
        if (status == STATUS_COMPLETED || status == STATUS_REJECTED) return null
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
        const val STATUS_SEALED = "sealed"
        const val STATUS_COMPLETED = "completed"
        const val STATUS_REJECTED = "rejected"
    }
}

object MicroContractCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    /**
     * Produces the exact byte-for-byte canonical payload verified by Go's
     * `BuildContractCanonicalPayload` using SHA-256 field digests.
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

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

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
        attachmentSha256: String = "",
    ): MicroContractPayload {
        val dueIso = dueAtEpochMillis?.let {
            DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(it).atOffset(ZoneOffset.UTC))
        }.orEmpty()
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
        return MicroContractPayload(
            id = contractId,
            conversationId = conversationId,
            partyAId = partyAId,
            partyBId = partyBId,
            partyAName = partyAName.ifBlank { "فرستنده" },
            partyBName = partyBName.ifBlank { "طرف مقابل" },
            title = title.trim(),
            terms = terms.trim(),
            amountLabel = amountLabel.trim(),
            dueAtIso = dueIso,
            dueAtJalali = dueAtJalali.trim(),
            dueAtEpochMillis = dueAtEpochMillis,
            attachmentSha256 = attachmentSha256.trim().lowercase(Locale.US),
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
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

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
            updatedAtEpochMillis = nowEpochMillis,
        )
    }

    fun markRejected(
        contract: MicroContractPayload,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): MicroContractPayload = contract.copy(
        status = MicroContractPayload.STATUS_REJECTED,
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

    /**
     * Resolves the latest cryptographically valid state for each contract ID across
     * all messages in a conversation (supports real-time counter-sign/complete state frames).
     */
    fun resolveLatestStates(messages: List<Message>): Map<String, MicroContractPayload> {
        val latest = HashMap<String, MicroContractPayload>()
        for (msg in messages) {
            val raw = when (val c = msg.content) {
                is MessageContent.Structured -> c.payload
                is MessageContent.Text -> c.value
                else -> null
            } ?: continue
            val parsed = tryParse(raw, msg.transportType) ?: continue
            if (!parsed.verifyPartyA()) continue
            val prev = latest[parsed.id]
            if (prev == null || parsed.updatedAtEpochMillis >= prev.updatedAtEpochMillis) {
                latest[parsed.id] = parsed
            }
        }
        return latest
    }
}
