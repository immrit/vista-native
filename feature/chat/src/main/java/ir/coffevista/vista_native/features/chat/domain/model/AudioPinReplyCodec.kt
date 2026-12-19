package ir.coffevista.vista_native.features.chat.domain.model

import androidx.compose.runtime.Immutable
import ir.coffevista.vista_native.core.common.toPersianDigits
import java.util.Locale

@Immutable
data class AudioPinRange(
    val startMs: Long,
    val endMs: Long,
    val isMusic: Boolean = false,
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

/**
 * کدک سازگار با پروتکل فعلی پیام (از طریق `reply_to_kind`) برای ذخیره و بازخوانی
 * بازه دقیق زمانی در ریپلای نقطه‌ای روی ویس و موزیک.
 *
 * فرمت استاندارد: `voice_range:<startMs>:<endMs>` یا `audio_range:<startMs>:<endMs>`
 */
object AudioPinReplyCodec {
    private const val VOICE_PREFIX = "voice_range:"
    private const val AUDIO_PREFIX = "audio_range:"
    const val MIN_SLICE_MS = 1_000L
    const val MAX_SLICE_MS = 60_000L

    fun encode(startMs: Long, endMs: Long, isMusic: Boolean = false): String {
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart + 500L)
        val prefix = if (isMusic) AUDIO_PREFIX else VOICE_PREFIX
        return "$prefix$safeStart:$safeEnd"
    }

    fun parse(replyToKind: String?): AudioPinRange? {
        val raw = replyToKind?.trim().orEmpty()
        val (isMusic, rest) = when {
            raw.startsWith(VOICE_PREFIX, ignoreCase = true) -> false to raw.substring(VOICE_PREFIX.length)
            raw.startsWith(AUDIO_PREFIX, ignoreCase = true) -> true to raw.substring(AUDIO_PREFIX.length)
            else -> return null
        }
        val parts = rest.split(':')
        if (parts.size != 2) return null
        val start = parts[0].toLongOrNull() ?: return null
        val end = parts[1].toLongOrNull() ?: return null
        if (start < 0L || end <= start) return null
        return AudioPinRange(startMs = start, endMs = end, isMusic = isMusic)
    }

    fun clamp(
        startMs: Long,
        endMs: Long,
        totalDurationMs: Long,
        isMusic: Boolean = false,
    ): AudioPinRange {
        val total = totalDurationMs.coerceAtLeast(1_000L)
        val minSlice = MIN_SLICE_MS.coerceAtMost(total)
        val maxSlice = MAX_SLICE_MS.coerceAtMost(total)
        var s = startMs.coerceIn(0L, (total - minSlice).coerceAtLeast(0L))
        var e = endMs.coerceIn(s + minSlice, total)
        if (e - s > maxSlice) {
            e = (s + maxSlice).coerceAtMost(total)
        }
        return AudioPinRange(startMs = s, endMs = e, isMusic = isMusic)
    }

    fun formatClock(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
        val mins = totalSec / 60
        val secs = totalSec % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs).toPersianDigits()
    }

    fun formatRangeCompact(range: AudioPinRange): String =
        "${formatClock(range.startMs)} – ${formatClock(range.endMs)}"

    fun formatPreviewLabel(range: AudioPinRange): String {
        val icon = if (range.isMusic) "🎵" else "🎤"
        return "$icon ${formatClock(range.startMs)} تا ${formatClock(range.endMs)}"
    }

    /**
     * Samples the real waveform amplitudes for the [startFraction]..[endFraction] window
     * so quote cards render the actual acoustic contour of that exact audio slice.
     */
    fun sliceWaveform(
        amplitudes: List<Float>,
        startFraction: Float,
        endFraction: Float,
        targetBars: Int = 20,
    ): List<Float> {
        val count = targetBars.coerceAtLeast(8)
        if (amplitudes.size < 4) {
            return List(count) { idx ->
                val wave = kotlin.math.abs(kotlin.math.sin((idx + 1) * 0.62)).toFloat()
                (0.24f + wave * 0.68f).coerceIn(0.18f, 1f)
            }
        }
        val sFrac = startFraction.coerceIn(0f, 0.96f)
        val eFrac = endFraction.coerceIn(sFrac + 0.04f, 1f)
        val lastIdx = amplitudes.lastIndex.toFloat()
        return List(count) { i ->
            val t = if (count > 1) i.toFloat() / (count - 1).toFloat() else 0f
            val globalFrac = sFrac + (eFrac - sFrac) * t
            val pos = (globalFrac * lastIdx).coerceIn(0f, lastIdx)
            val lo = pos.toInt().coerceIn(0, amplitudes.lastIndex)
            val hi = (lo + 1).coerceIn(0, amplitudes.lastIndex)
            val rem = pos - lo
            (amplitudes[lo] * (1f - rem) + amplitudes[hi] * rem).coerceIn(0.16f, 1f)
        }
    }
}
