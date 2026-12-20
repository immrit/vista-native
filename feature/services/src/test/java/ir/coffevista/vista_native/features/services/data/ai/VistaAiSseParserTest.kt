package ir.coffevista.vista_native.features.services.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VistaAiSseParserTest {

    @Test
    fun parsesStatusEvent() {
        val event = VistaAiSseParser.parseSseEvent(
            "status",
            """{"phase":"thinking","label":"در حال جستجو…"}""",
        ) as VistaAiStreamEvent.Status
        assertEquals("thinking", event.phase)
        assertEquals("در حال جستجو…", event.label)
    }

    @Test
    fun parsesMetaWithSources() {
        val event = VistaAiSseParser.parseSseEvent(
            "meta",
            """{
                "conversation_id":"conv-1",
                "conversation_title":"تست",
                "user_message_id":"u-1",
                "assistant_message_id":"a-1",
                "model_used":"Vista-1",
                "sources":[{"title":"مستندات","url":"https://cafevista.ir","provider":"web"}]
            }""",
        ) as VistaAiStreamEvent.Meta
        assertEquals("conv-1", event.conversationId)
        assertEquals("a-1", event.assistantMessageId)
        assertEquals(1, event.sources.size)
        assertEquals("https://cafevista.ir", event.sources.first().url)
    }

    @Test
    fun parsesDeltaAndDoneEvents() {
        val delta = VistaAiSseParser.parseSseEvent("delta", """{"text":"سلام "}""") as VistaAiStreamEvent.Delta
        assertEquals("سلام ", delta.text)

        val done = VistaAiSseParser.parseSseEvent(
            "done",
            """{"conversation_id":"conv-1","conversation_title":"تست","assistant_message_id":"a-1","answer":"سلام دنیا","model_used":"Vista-1"}""",
        ) as VistaAiStreamEvent.Done
        assertEquals("سلام دنیا", done.answer)
        assertEquals("conv-1", done.conversationId)
    }

    @Test
    fun parsesQuotaExceededAndUpgradeRequiredErrors() {
        val err = VistaAiSseParser.parseSseEvent(
            "error",
            """{"message":"سهمیه شما به پایان رسیده است","code":"quota_exceeded"}""",
        ) as VistaAiStreamEvent.Error
        assertEquals("quota_exceeded", err.code)
        assertTrue(VistaAiSseParser.isQuotaOrUpgradeError(err.code, null, err.message))
        assertTrue(VistaAiSseParser.isQuotaOrUpgradeError("upgrade_required", null, ""))
        assertTrue(VistaAiSseParser.isQuotaOrUpgradeError(null, 429, ""))
        assertFalse(VistaAiSseParser.isQuotaOrUpgradeError("", 500, "خطای موقت سرور"))
    }

    @Test
    fun ignoresUnknownEventsAndMalformedPayloads() {
        assertNull(VistaAiSseParser.parseSseEvent("memory", """{"saved":[]}"""))
        assertNull(VistaAiSseParser.parseSseEvent("delta", "{not-json"))
        assertNull(VistaAiSseParser.parseSseEvent("delta", """{"text":""}"""))
        assertNull(VistaAiSseParser.parseSseEvent("done", "[DONE]"))
    }
}
