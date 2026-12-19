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
    fun `markCompleted transitions to completed only when both parties confirm`() {
        val partyAKeys = Ed25519Crypto.generateKeyPair()
        val partyBKeys = Ed25519Crypto.generateKeyPair()

        val sealed = MicroContractCodec.counterSign(
            MicroContractCodec.createSignedDraft(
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
                keyPair = partyAKeys,
                contractId = "contract-3",
                nowEpochMillis = 1_000L,
            ),
            partyBKeys,
            nowEpochMillis = 2_000L,
        )

        val aDone = MicroContractCodec.markCompleted(sealed, actorId = "user-a", nowEpochMillis = 3_000L)
        assertTrue(aDone.partyACompleted)
        assertFalse(aDone.partyBCompleted)
        assertEquals(MicroContractPayload.STATUS_SEALED, aDone.status)

        val bothDone = MicroContractCodec.markCompleted(aDone, actorId = "user-b", nowEpochMillis = 4_000L)
        assertTrue(bothDone.partyACompleted)
        assertTrue(bothDone.partyBCompleted)
        assertEquals(MicroContractPayload.STATUS_COMPLETED, bothDone.status)
    }

    @Test
    fun `tryParse and resolveLatestStates pick newest verified contract frame`() {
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
        )
        val sealed = MicroContractCodec.counterSign(draft, partyBKeys, nowEpochMillis = 5_000L)

        val serializedDraft = MicroContractCodec.serialize(draft)
        val serializedSealed = MicroContractCodec.serialize(sealed)
        assertNotNull(MicroContractCodec.tryParse(serializedDraft))
        assertNull(SharedPostParser.tryParse(serializedDraft))
        assertNull(MicroContractCodec.tryParse("""{"text":"hello"}"""))

        val messages = listOf(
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
        )

        val resolved = MicroContractCodec.resolveLatestStates(messages)
        assertEquals(1, resolved.size)
        assertEquals(MicroContractPayload.STATUS_SEALED, resolved["contract-4"]?.status)
        assertTrue(resolved["contract-4"]?.verifyPartyB() == true)
    }
}
