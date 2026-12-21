package ir.coffevista.vista_native.features.chat.domain.model

import ir.coffevista.vista_native.features.chat.data.security.Ed25519Crypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MicroContractTest {

    @Test
    fun `createSignedDraft and counterSign verify both Ed25519 signatures`() {
        val partyAKeys = Ed25519Crypto.generateKeyPair()
        val partyBKeys = Ed25519Crypto.generateKeyPair()

        val draft = MicroContractCodec.createSignedDraft(
            conversationId = "conv-123",
            partyAId = "user-a",
            partyBId = "user-b",
            partyAName = "احمد",
            partyBName = "سارا",
            title = "طراحی لوگو ویستا",
            terms = "تحویل فایل وکتور تا پایان هفته",
            amountLabel = "۵٬۰۰۰٬۰۰۰ تومان",
            dueAtEpochMillis = 1_800_000_000_000L,
            dueAtJalali = "۱۴۰۵/۱۱/۰۱",
            keyPair = partyAKeys,
            contractId = "contract-1",
            nowEpochMillis = 1_799_000_000_000L,
            category = MicroContractPayload.CATEGORY_FREELANCE,
        )

        assertEquals(MicroContractPayload.STATUS_PENDING, draft.status)
        assertTrue(draft.verifyPartyA())
        assertFalse(draft.verifyPartyB())
        assertTrue(draft.isCryptographicallyValid())

        val sealed = MicroContractCodec.counterSign(
            contract = draft,
            keyPair = partyBKeys,
            nowEpochMillis = 1_799_000_100_000L,
        )

        assertEquals(MicroContractPayload.STATUS_SEALED, sealed.status)
        assertTrue(sealed.verifyPartyA())
        assertTrue(sealed.verifyPartyB())
        assertTrue(sealed.isCryptographicallyValid())
    }

    @Test
    fun `createSignedDraft sanitizes hardcoded You placeholder for party names`() {
        val keys = Ed25519Crypto.generateKeyPair()
        val draft = MicroContractCodec.createSignedDraft(
            conversationId = "conv-1",
            partyAId = "user-a",
            partyBId = "user-b",
            partyAName = "شما",
            partyBName = "سارا",
            title = "تست نام",
            terms = "تست جلوگیری از نمایش شما",
            amountLabel = "",
            dueAtEpochMillis = null,
            dueAtJalali = "",
            keyPair = keys,
        )
        assertEquals("طرف اول", draft.partyAName)
        assertEquals("سارا", draft.partyBName)
    }

    @Test
    fun `tampered title invalidates both signatures`() {
        val partyAKeys = Ed25519Crypto.generateKeyPair()
        val partyBKeys = Ed25519Crypto.generateKeyPair()

        val draft = MicroContractCodec.createSignedDraft(
            conversationId = "conv-99",
            partyAId = "user-a",
            partyBId = "user-b",
            partyAName = "احمد",
            partyBName = "سارا",
            title = "فروش دوربین",
            terms = "سالم و با جعبه",
            amountLabel = "۱۲ میلیون تومان",
            dueAtEpochMillis = null,
            dueAtJalali = "",
            keyPair = partyAKeys,
            contractId = "contract-2",
            nowEpochMillis = 1_799_000_000_000L,
        )
        val sealed = MicroContractCodec.counterSign(draft, partyBKeys, nowEpochMillis = 1_799_000_200_000L)
        val tampered = sealed.copy(title = "فروش دوربین + لنز اضافی")

        assertFalse(tampered.verifyPartyA())
        assertFalse(tampered.verifyPartyB())
        assertFalse(tampered.isCryptographicallyValid())
    }

    @Test
    fun `bilateral termination Ed25519 flow verifies and rejects tampering`() {
        val partyAKeys = Ed25519Crypto.generateKeyPair()
        val partyBKeys = Ed25519Crypto.generateKeyPair()

        val sealed = MicroContractCodec.counterSign(
            MicroContractCodec.createSignedDraft(
                conversationId = "conv-t",
                partyAId = "user-a",
                partyBId = "user-b",
                partyAName = "علی",
                partyBName = "مریم",
                title = "اجاره تجهیز فیلم‌برداری",
                terms = "تحویل سالم در تهران",
                amountLabel = "۸ میلیون تومان",
                dueAtEpochMillis = null,
                dueAtJalali = "",
                keyPair = partyAKeys,
                contractId = "contract-term-1",
                nowEpochMillis = 1_799_000_000_000L,
            ).copy(trackingCode = "VST-1405-K7M4-P9Q2"),
            partyBKeys,
            nowEpochMillis = 1_799_000_100_000L,
        )

        val requested = MicroContractCodec.requestTermination(
            contract = sealed,
            requesterId = "user-a",
            reason = "لغو پروژه و توافق کامل دو طرف",
            keyPair = partyAKeys,
            nowEpochMillis = 1_799_000_500_000L,
        )
        assertEquals(MicroContractPayload.STATUS_TERMINATION_REQUESTED, requested.status)
        assertTrue(requested.verifyTerminationReq())
        assertFalse(requested.verifyTerminationConfirm())

        val cancelled = MicroContractCodec.cancelTermination(requested, nowEpochMillis = 1_799_000_600_000L)
        assertEquals(MicroContractPayload.STATUS_SEALED, cancelled.status)
        assertNull(cancelled.terminationRequestedBy)

        val terminated = MicroContractCodec.confirmTermination(
            contract = requested,
            keyPair = partyBKeys,
            nowEpochMillis = 1_799_000_700_000L,
        )
        assertEquals(MicroContractPayload.STATUS_TERMINATED, terminated.status)
        assertTrue(terminated.verifyTerminationReq())
        assertTrue(terminated.verifyTerminationConfirm())
        assertTrue(terminated.isCryptographicallyValid())

        val tamperedTerm = terminated.copy(terminationReason = "دلیل دستکاری شده")
        assertFalse(tamperedTerm.verifyTerminationReq())
        assertFalse(tamperedTerm.verifyTerminationConfirm())
        assertFalse(tamperedTerm.isCryptographicallyValid())
    }

    @Test
    fun `withdraw reject dispute and v1 backward compatibility work cleanly`() {
        val keys = Ed25519Crypto.generateKeyPair()
        val draft = MicroContractCodec.createSignedDraft(
            conversationId = "conv-1",
            partyAId = "user-a",
            partyBId = "user-b",
            partyAName = "احمد",
            partyBName = "سارا",
            title = "تحویل پروژه",
            terms = "طبق توافق",
            amountLabel = "",
            dueAtEpochMillis = null,
            dueAtJalali = "",
            keyPair = keys,
            contractId = "contract-3",
            nowEpochMillis = 1_000L,
        )

        val withdrawn = MicroContractCodec.markWithdrawn(draft, 2_000L)
        assertEquals(MicroContractPayload.STATUS_WITHDRAWN, withdrawn.status)

        val rejected = MicroContractCodec.markRejected(draft, reason = "نیاز به اصلاح مبلغ", nowEpochMillis = 3_000L)
        assertEquals(MicroContractPayload.STATUS_REJECTED, rejected.status)
        assertEquals("نیاز به اصلاح مبلغ", rejected.rejectionReason)

        val disputed = MicroContractCodec.markDisputed(draft, actorId = "user-b", reason = "تاخیر در تحویل خروجی", nowEpochMillis = 4_000L)
        assertEquals(MicroContractPayload.STATUS_DISPUTED, disputed.status)
        assertEquals("تاخیر در تحویل خروجی", disputed.disputeReason)

        // Legacy v1 JSON without tracking_code/category/termination fields must parse cleanly
        val legacyJson = """
            {"type":"micro_contract","id":"legacy-1","conversation_id":"conv-1","party_a_id":"user-a","party_b_id":"user-b","title":"قولنامه قدیمی","terms":"شرایط نسخه یک","party_a_pubkey":"${draft.partyAPubKey}","party_a_signature":"${draft.partyASignature}","party_a_signed_at":1000,"status":"pending"}
        """.trimIndent()
        val parsedLegacy = MicroContractCodec.tryParse(legacyJson)
        assertNotNull(parsedLegacy)
        assertEquals("", parsedLegacy?.trackingCode)
        assertEquals(MicroContractPayload.CATEGORY_GENERAL, parsedLegacy?.category)
    }

    @Test
    fun `tryParse resolveLatestStates and resolveOriginMessageKeys compress event frames`() {
        val partyAKeys = Ed25519Crypto.generateKeyPair()
        val partyBKeys = Ed25519Crypto.generateKeyPair()

        val draft = MicroContractCodec.createSignedDraft(
            conversationId = "conv-1",
            partyAId = "user-a",
            partyBId = "user-b",
            partyAName = "احمد",
            partyBName = "سارا",
            title = "تحویل سورس",
            terms = "تحویل کامل مخزن",
            amountLabel = "۱۰ میلیون",
            dueAtEpochMillis = null,
            dueAtJalali = "",
            keyPair = partyAKeys,
            contractId = "contract-4",
            nowEpochMillis = 1_000L,
        ).copy(trackingCode = "VST-1405-AAAA-BBBB")
        val sealed = MicroContractCodec.counterSign(draft, partyBKeys, nowEpochMillis = 5_000L)

        val serializedDraft = MicroContractCodec.serialize(draft)
        val serializedSealed = MicroContractCodec.serialize(sealed)
        assertNotNull(MicroContractCodec.tryParse(serializedDraft))
        assertNull(SharedPostParser.tryParse(serializedDraft))
        assertNull(MicroContractCodec.tryParse("""{"text":"hello"}"""))

        // Android message lists are newest-first
        val messages = listOf(
            Message(
                accountId = "acc-1",
                conversationId = "conv-1",
                clientId = "m2",
                serverId = "s2",
                senderId = "user-b",
                content = MessageContent.Structured(
                    kind = MicroContractPayload.TYPE_MICRO_CONTRACT,
                    payload = serializedSealed,
                ),
                transportType = MicroContractPayload.TYPE_MICRO_CONTRACT,
                createdAtEpochMillis = 5_000L,
                status = MessageStatus.SENT,
                isMine = false,
            ),
            Message(
                accountId = "acc-1",
                conversationId = "conv-1",
                clientId = "m1",
                serverId = "s1",
                senderId = "user-a",
                content = MessageContent.Structured(
                    kind = MicroContractPayload.TYPE_MICRO_CONTRACT,
                    payload = serializedDraft,
                ),
                transportType = MicroContractPayload.TYPE_MICRO_CONTRACT,
                createdAtEpochMillis = 1_000L,
                status = MessageStatus.SENT,
                isMine = true,
            ),
        )

        val resolved = MicroContractCodec.resolveLatestStates(messages)
        val origins = MicroContractCodec.resolveOriginMessageKeys(messages)
        assertEquals(1, resolved.size)
        assertEquals(MicroContractPayload.STATUS_SEALED, resolved["contract-4"]?.status)
        assertEquals("VST-1405-AAAA-BBBB", resolved["contract-4"]?.trackingCode)
        assertTrue(resolved["contract-4"]?.verifyPartyB() == true)
        assertEquals(messages[1].stableKey, origins["contract-4"])
    }

    @Test
    fun `resolveLatestStates rejects forged sealed downgrade cross-conversation and third-party sender`() {
        val partyAKeys = Ed25519Crypto.generateKeyPair()
        val partyBKeys = Ed25519Crypto.generateKeyPair()
        val attackerKeys = Ed25519Crypto.generateKeyPair()

        val draft = MicroContractCodec.createSignedDraft(
            conversationId = "conv-sec",
            partyAId = "user-a",
            partyBId = "user-b",
            partyAName = "احمد",
            partyBName = "سارا",
            title = "تحویل سایت",
            terms = "تحویل کامل",
            amountLabel = "۵ میلیون",
            dueAtEpochMillis = null,
            dueAtJalali = "",
            keyPair = partyAKeys,
            contractId = "contract-sec-1",
            nowEpochMillis = 1_000L,
        )
        // Forged "sealed" state without Party B's Ed25519 signature
        val forgedSealed = draft.copy(
            status = MicroContractPayload.STATUS_SEALED,
            updatedAtEpochMillis = Long.MAX_VALUE,
        )
        val legitimateSealed = MicroContractCodec.counterSign(draft, partyBKeys, nowEpochMillis = 2_000L)
        // Attempted downgrade from sealed back to rejected
        val downgradedRejected = legitimateSealed.copy(
            status = MicroContractPayload.STATUS_REJECTED,
            updatedAtEpochMillis = 9_999L,
        )
        // Third-party spoofed counter-sign in same conversation
        val thirdPartySigned = MicroContractCodec.counterSign(draft, attackerKeys, nowEpochMillis = 3_000L)

        fun msg(id: String, convId: String, senderId: String, ts: Long, payload: MicroContractPayload) = Message(
            accountId = "acc-1",
            conversationId = convId,
            clientId = id,
            serverId = id,
            senderId = senderId,
            content = MessageContent.Structured(MicroContractPayload.TYPE_MICRO_CONTRACT, MicroContractCodec.serialize(payload)),
            transportType = MicroContractPayload.TYPE_MICRO_CONTRACT,
            createdAtEpochMillis = ts,
            status = MessageStatus.SENT,
            isMine = false,
        )

        // 1. Forged sealed without Party B sig must be ignored
        val onlyForged = MicroContractCodec.resolveLatestStates(
            listOf(msg("m1", "conv-sec", "user-a", 1_000L, forgedSealed)),
        )
        assertTrue(onlyForged.isEmpty())

        // 2. Downgrade after legitimate seal must be blocked
        val resolved = MicroContractCodec.resolveLatestStates(
            listOf(
                msg("m1", "conv-sec", "user-a", 1_000L, draft),
                msg("m2", "conv-sec", "user-b", 2_000L, legitimateSealed),
                msg("m3", "conv-sec", "user-a", 3_000L, downgradedRejected),
                msg("m4", "conv-sec", "attacker", 4_000L, thirdPartySigned),
                msg("m5", "conv-other", "user-b", 5_000L, legitimateSealed),
            ),
        )
        val finalState = resolved["contract-sec-1"]
        assertNotNull(finalState)
        assertEquals(MicroContractPayload.STATUS_SEALED, finalState?.status)
        assertEquals(legitimateSealed.partyBPubKey, finalState?.partyBPubKey)
    }
}
