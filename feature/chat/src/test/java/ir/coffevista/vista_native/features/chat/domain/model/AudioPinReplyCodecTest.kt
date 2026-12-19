package ir.coffevista.vista_native.features.chat.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioPinReplyCodecTest {

    @Test
    fun `encode and parse roundtrip preserves voice and music slices`() {
        val voiceWire = AudioPinReplyCodec.encode(startMs = 72_000L, endMs = 86_000L, isMusic = false)
        assertEquals("voice_range:72000:86000", voiceWire)
        val parsedVoice = AudioPinReplyCodec.parse(voiceWire)
        assertEquals(AudioPinRange(72_000L, 86_000L, isMusic = false), parsedVoice)

        val musicWire = AudioPinReplyCodec.encode(startMs = 15_000L, endMs = 45_000L, isMusic = true)
        assertEquals("audio_range:15000:45000", musicWire)
        val parsedMusic = AudioPinReplyCodec.parse(musicWire)
        assertEquals(AudioPinRange(15_000L, 45_000L, isMusic = true), parsedMusic)
        assertTrue(parsedMusic?.isMusic == true)
    }

    @Test
    fun `parse rejects malformed or inverted ranges`() {
        assertNull(AudioPinReplyCodec.parse(null))
        assertNull(AudioPinReplyCodec.parse("voice"))
        assertNull(AudioPinReplyCodec.parse("voice_range:abc:1000"))
        assertNull(AudioPinReplyCodec.parse("voice_range:5000:5000"))
        assertNull(AudioPinReplyCodec.parse("voice_range:9000:3000"))
        assertNull(AudioPinReplyCodec.parse("voice_range:-100:2000"))
    }

    @Test
    fun `clamp bounds slice within track duration and max slice window`() {
        val clamped = AudioPinReplyCodec.clamp(
            startMs = 10_000L,
            endMs = 120_000L,
            totalDurationMs = 95_000L,
            isMusic = false,
        )
        assertEquals(10_000L, clamped.startMs)
        assertEquals(70_000L, clamped.endMs)
        assertFalse(clamped.isMusic)
    }

    @Test
    fun `persian preview label formats clock cleanly`() {
        val range = AudioPinRange(startMs = 72_000L, endMs = 86_000L, isMusic = false)
        assertEquals("۰۱:۱۲ – ۰۱:۲۶", AudioPinReplyCodec.formatRangeCompact(range))
        assertEquals("🎤 ۰۱:۱۲ تا ۰۱:۲۶", AudioPinReplyCodec.formatPreviewLabel(range))
    }
}
