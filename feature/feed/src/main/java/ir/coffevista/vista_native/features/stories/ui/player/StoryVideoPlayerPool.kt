package ir.coffevista.vista_native.features.stories.ui.player

import android.content.Context
import android.media.MediaCodec
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import ir.coffevista.vista_native.features.feed.ui.components.FeedVideoPlaybackCoordinator
import ir.coffevista.vista_native.features.stories.data.StorySecurityGuard
import ir.coffevista.vista_native.features.stories.domain.Story
import ir.coffevista.vista_native.features.stories.domain.StoryMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reason a hardware decoder eviction occurred inside the 2-slot story video pool.
 */
enum class DecoderEvictionReason {
    DECODER_INIT_FAILED,
    INSUFFICIENT_RESOURCE,
}

/**
 * Fakeable slot abstraction allowing pure-JVM verification of the 2-slot decoder cap,
 * directional standby promotion, and `ERROR_INSUFFICIENT_RESOURCE` standby eviction.
 */
interface StoryVideoSlot {
    val slotId: String
    val boundUrl: String?
    val isReady: Boolean
    val isReleased: Boolean

    fun prepare(url: String, playWhenReady: Boolean, volume: Float)
    fun setPlayWhenReady(play: Boolean)
    fun setVolume(volume: Float)
    fun stopAndClear()
    fun release()
}

/**
 * Pure-JVM controller enforcing a hard cap of **2 video decoder slots** (`Active` + optional
 * directional `Standby`). When a hardware decoder shortage occurs, `Standby` is evicted
 * immediately so playback drops cleanly to 1 decoder.
 */
class StoryVideoPoolController(
    private val slotFactory: (slotId: String) -> StoryVideoSlot,
) {
    var activeSlot: StoryVideoSlot? = null
        private set

    var standbySlot: StoryVideoSlot? = null
        private set

    var standbyEvictedForSession: Boolean = false
        private set

    private var nextSlotCounter = 0

    val activeSlotCount: Int
        get() = listOfNotNull(activeSlot, standbySlot).count { !it.isReleased }

    fun bindActive(url: String, volume: Float, playWhenReady: Boolean): StoryVideoSlot {
        val standby = standbySlot
        if (standby != null && !standby.isReleased && standby.boundUrl == url) {
            // Instant warm handoff: promote standby -> active and recycle previous active as standby
            val previousActive = activeSlot
            activeSlot = standby
            standbySlot = previousActive?.takeIf { !it.isReleased }?.also {
                it.setPlayWhenReady(false)
                it.setVolume(0f)
            }
            standby.setVolume(volume)
            standby.setPlayWhenReady(playWhenReady)
            return standby
        }

        val currentActive = activeSlot ?: slotFactory(nextSlotId()).also { activeSlot = it }
        if (currentActive.boundUrl != url) {
            currentActive.prepare(url = url, playWhenReady = playWhenReady, volume = volume)
        } else {
            currentActive.setVolume(volume)
            currentActive.setPlayWhenReady(playWhenReady)
        }
        return currentActive
    }

    fun prewarmStandby(url: String?) {
        if (url.isNullOrBlank() || standbyEvictedForSession) return
        if (activeSlot?.boundUrl == url) return
        val existingStandby = standbySlot
        if (existingStandby != null && !existingStandby.isReleased) {
            if (existingStandby.boundUrl != url) {
                existingStandby.prepare(url = url, playWhenReady = false, volume = 0f)
            }
            return
        }
        if (activeSlotCount >= MAX_VIDEO_SLOTS) return
        val created = slotFactory(nextSlotId())
        created.prepare(url = url, playWhenReady = false, volume = 0f)
        standbySlot = created
    }

    fun clearStandby() {
        standbySlot?.stopAndClear()
    }

    fun onDecoderResourceError(reason: DecoderEvictionReason) {
        standbyEvictedForSession = true
        standbySlot?.let { slot ->
            slot.stopAndClear()
            slot.release()
        }
        standbySlot = null
    }

    fun releaseAll() {
        activeSlot?.let {
            it.stopAndClear()
            it.release()
        }
        activeSlot = null
        standbySlot?.let {
            it.stopAndClear()
            it.release()
        }
        standbySlot = null
    }

    private fun nextSlotId(): String = "story-slot-${nextSlotCounter++}"

    companion object {
        const val MAX_VIDEO_SLOTS = 2

        /**
         * Selects the single directional standby video URL to pre-warm.
         * Returns `null` when the immediate neighbor is an image so zero hardware decoders
         * are wasted on photo stories.
         */
        fun selectStandbyCandidate(
            currentUserStories: List<Story>,
            currentStoryIndex: Int,
            nextUserFirstStory: Story?,
            prevUserLastStory: Story?,
            swipeDirection: Int = 1,
        ): String? {
            val neighbor: Story? = when {
                swipeDirection >= 0 -> currentUserStories.getOrNull(currentStoryIndex + 1) ?: nextUserFirstStory
                else -> currentUserStories.getOrNull(currentStoryIndex - 1) ?: prevUserLastStory
            }
            if (neighbor == null || neighbor.mediaType != StoryMediaType.Video) return null
            return StorySecurityGuard.normalizeSafeHttpUrl(neighbor.mediaUrl)
        }

        /**
         * Sanitizes and clamps a music clip window `[rawStartMs, rawEndMs]` against
         * [trackDurationMs] (when known > 0). Returns `(startMs, endMs)` where
         * `endMs == 0L` means "play to natural track end".
         */
        fun computeExactClipWindow(
            rawStartMs: Int,
            rawEndMs: Int,
            trackDurationMs: Long = 0L,
        ): Pair<Long, Long> {
            val safeStart = rawStartMs.toLong().coerceAtLeast(0L)
            val clampedStart = if (trackDurationMs > 0L) {
                safeStart.coerceAtMost((trackDurationMs - 500L).coerceAtLeast(0L))
            } else {
                safeStart
            }
            val safeEnd = if (rawEndMs > rawStartMs && rawEndMs > 0) {
                val candidate = rawEndMs.toLong()
                if (trackDurationMs > 0L) candidate.coerceAtMost(trackDurationMs) else candidate
            } else {
                0L
            }
            return if (safeEnd > clampedStart) {
                clampedStart to safeEnd
            } else {
                clampedStart to 0L
            }
        }
    }
}

/**
 * Classifies a thrown playback failure into a [DecoderEvictionReason] by inspecting
 * [PlaybackException.ERROR_CODE_DECODER_INIT_FAILED] and nested `MediaCodec.CodecException`
 * causes for `ERROR_INSUFFICIENT_RESOURCE`.
 */
@OptIn(UnstableApi::class)
internal fun classifyDecoderError(error: Throwable?): DecoderEvictionReason? {
    var cursor: Throwable? = error
    var depth = 0
    while (cursor != null && depth < 8) {
        if (cursor is PlaybackException &&
            cursor.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED
        ) {
            return DecoderEvictionReason.DECODER_INIT_FAILED
        }
        if (cursor is MediaCodec.CodecException &&
            cursor.errorCode == MediaCodec.CodecException.ERROR_INSUFFICIENT_RESOURCE
        ) {
            return DecoderEvictionReason.INSUFFICIENT_RESOURCE
        }
        cursor = cursor.cause
        depth++
    }
    return null
}

/**
 * Android Media3 implementation of the bounded 2-slot story video pool backed by
 * [FeedVideoPlaybackCoordinator]'s shared `SimpleCache`, plus a dedicated audio-only `ExoPlayer`
 * for `music` stickers.
 */
@OptIn(UnstableApi::class)
internal class StoryVideoPlayerPool(
    private val context: Context,
    private val onFirstFrameRendered: (url: String) -> Unit = {},
    private val onBufferingChanged: (url: String, isBuffering: Boolean) -> Unit = { _, _ -> },
    private val onVideoError: (url: String, errorCodeName: String) -> Unit = { _, _ -> },
    private val onMusicBufferingChanged: (musicKey: String, isBuffering: Boolean) -> Unit = { _, _ -> },
    private val onMusicReady: (musicKey: String, clipDurationMs: Long) -> Unit = { _, _ -> },
    private val onMusicError: (musicKey: String, errorCodeName: String) -> Unit = { _, _ -> },
) {
    private val cacheDataSourceFactory = FeedVideoPlaybackCoordinator.buildCacheDataSourceFactory(context)
    private val preloadedUrls = mutableSetOf<String>()

    private val controller = StoryVideoPoolController { slotId ->
        ExoPlayerVideoSlot(slotId)
    }

    private var musicPlayer: ExoPlayer? = null
    private var currentMusicKey: String? = null
    private var currentMusicClipStartMs: Long = 0L
    private var currentMusicClipEndMs: Long = 0L
    private var currentMusicClipDurationMs: Long = 0L

    val activeSlotCount: Int get() = controller.activeSlotCount

    fun bindActiveVideo(url: String, volume: Float, playWhenReady: Boolean): ExoPlayer {
        val slot = controller.bindActive(url, volume, playWhenReady) as ExoPlayerVideoSlot
        return slot.player
    }

    fun activePlayerFor(url: String?): ExoPlayer? {
        if (url == null) return null
        val active = controller.activeSlot as? ExoPlayerVideoSlot ?: return null
        return if (active.boundUrl == url && !active.isReleased) active.player else null
    }

    fun prewarmStandbyVideo(url: String?) {
        controller.prewarmStandby(url)
    }

    fun pauseActiveVideo() {
        (controller.activeSlot as? ExoPlayerVideoSlot)?.setPlayWhenReady(false)
    }

    fun setActiveVolume(volume: Float) {
        (controller.activeSlot as? ExoPlayerVideoSlot)?.setVolume(volume)
    }

    fun retryActiveVideo(url: String, volume: Float, playWhenReady: Boolean): ExoPlayer {
        val active = controller.activeSlot as? ExoPlayerVideoSlot
        if (active != null && active.boundUrl == url && !active.isReleased) {
            active.prepare(url, playWhenReady, volume)
            return active.player
        }
        return bindActiveVideo(url, volume, playWhenReady)
    }

    /**
     * Warms the first segment of a remote story video into the shared 250 MB `SimpleCache`.
     */
    suspend fun preloadVideoBytes(url: String, maxBytes: Long = STORY_VIDEO_PRELOAD_BYTES) {
        if (!preloadedUrls.add(url)) return
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDs = (cacheDataSourceFactory as? CacheDataSource.Factory)
                    ?.createDataSource() ?: return@runCatching
                val dataSpec = DataSpec.Builder()
                    .setUri(Uri.parse(url))
                    .setPosition(0L)
                    .setLength(maxBytes)
                    .build()
                CacheWriter(cacheDs, dataSpec, null, null).cache()
            }.onFailure {
                preloadedUrls.remove(url)
            }
        }
    }

    suspend fun preloadMusicBytes(url: String, maxBytes: Long = STORY_MUSIC_PRELOAD_BYTES) {
        if (!preloadedUrls.add("music:$url")) return
        withContext(Dispatchers.IO) {
            runCatching {
                val cacheDs = (cacheDataSourceFactory as? CacheDataSource.Factory)
                    ?.createDataSource() ?: return@runCatching
                val dataSpec = DataSpec.Builder()
                    .setUri(Uri.parse(url))
                    .setPosition(0L)
                    .setLength(maxBytes)
                    .build()
                CacheWriter(cacheDs, dataSpec, null, null).cache()
            }.onFailure {
                preloadedUrls.remove("music:$url")
            }
        }
    }

    fun prepareMusic(
        storyId: String,
        url: String,
        startMs: Int,
        endMs: Int,
        muted: Boolean,
        playWhenReady: Boolean,
    ): String {
        val (safeStartMs, safeEndMs) = StoryVideoPoolController.computeExactClipWindow(startMs, endMs)
        val key = "$storyId|$url|$safeStartMs|$safeEndMs"
        if (currentMusicKey == key && musicPlayer != null) {
            musicPlayer?.volume = if (muted) 0f else 1f
            musicPlayer?.playWhenReady = playWhenReady
            return key
        }
        releaseMusic()
        currentMusicKey = key
        currentMusicClipStartMs = safeStartMs
        currentMusicClipEndMs = safeEndMs
        currentMusicClipDurationMs = if (safeEndMs > safeStartMs) safeEndMs - safeStartMs else 0L
        onMusicBufferingChanged(key, true)

        val baseItem = MediaItem.fromUri(Uri.parse(url))
        val item = if (safeStartMs > 0L || safeEndMs > safeStartMs) {
            val clipBuilder = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(safeStartMs)
                .setRelativeToDefaultPosition(false)
            if (safeEndMs > safeStartMs) {
                clipBuilder.setEndPositionMs(safeEndMs)
            }
            baseItem.buildUpon()
                .setClippingConfiguration(clipBuilder.build())
                .build()
        } else {
            baseItem
        }

        musicPlayer = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
            .build()
            .apply {
                setMediaItem(item)
                volume = if (muted) 0f else 1f
                repeatMode = Player.REPEAT_MODE_ONE
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        when (playbackState) {
                            Player.STATE_BUFFERING -> {
                                onMusicBufferingChanged(key, true)
                            }
                            Player.STATE_READY -> {
                                val resolvedDur = if (safeEndMs > safeStartMs) {
                                    safeEndMs - safeStartMs
                                } else {
                                    duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                                }
                                currentMusicClipDurationMs = resolvedDur
                                onMusicBufferingChanged(key, false)
                                onMusicReady(key, resolvedDur)
                            }
                            else -> Unit
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        Log.w(TELEMETRY_TAG, "music_error=${error.errorCodeName}")
                        onMusicBufferingChanged(key, false)
                        onMusicError(key, error.errorCodeName)
                    }
                })
                prepare()
                this.playWhenReady = playWhenReady
            }
        return key
    }

    /**
     * Current playback position inside the clipped window `[0, clipDurationMs]`.
     */
    fun musicCurrentPositionMs(): Long {
        val player = musicPlayer ?: return 0L
        val pos = player.currentPosition.coerceAtLeast(0L)
        val clipDur = currentMusicClipDurationMs
        return if (clipDur > 0L) pos.coerceIn(0L, clipDur) else pos
    }

    /**
     * Exact duration of the active music clip window, or `0L` if not yet known.
     */
    fun musicClipDurationMs(): Long {
        if (currentMusicClipDurationMs > 0L) return currentMusicClipDurationMs
        val dur = musicPlayer?.duration ?: return 0L
        return if (dur != C.TIME_UNSET && dur > 0L) dur else 0L
    }

    fun setMusicMuted(muted: Boolean) {
        musicPlayer?.volume = if (muted) 0f else 1f
    }

    fun setMusicPlaying(play: Boolean) {
        musicPlayer?.playWhenReady = play
    }

    fun releaseMusic() {
        currentMusicKey = null
        currentMusicClipStartMs = 0L
        currentMusicClipEndMs = 0L
        currentMusicClipDurationMs = 0L
        musicPlayer?.let { p ->
            runCatching {
                p.volume = 0f
                p.stop()
                p.clearMediaItems()
                p.release()
            }
        }
        musicPlayer = null
    }

    fun pauseAll() {
        (controller.activeSlot as? ExoPlayerVideoSlot)?.setPlayWhenReady(false)
        (controller.standbySlot as? ExoPlayerVideoSlot)?.setPlayWhenReady(false)
        musicPlayer?.pause()
    }

    fun releaseAll() {
        controller.releaseAll()
        releaseMusic()
    }

    private fun isUrlCached(url: String): Boolean = runCatching {
        FeedVideoPlaybackCoordinator.getCache(context).isCached(url, 0L, 64L * 1024L)
    }.getOrDefault(false)

    private inner class ExoPlayerVideoSlot(
        override val slotId: String,
    ) : StoryVideoSlot {
        override var boundUrl: String? = null
            private set
        override var isReady: Boolean = false
            private set
        override var isReleased: Boolean = false
            private set

        private var prepareStartMs: Long = 0L
        private var reportedTtffForCurrent: Boolean = false
        private var cacheHitForCurrent: Boolean = false

        val player: ExoPlayer = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
            .build()
            .apply {
                videoScalingMode = C.VIDEO_SCALING_MODE_SCALE_TO_FIT
                addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        val url = boundUrl ?: return
                        isReady = playbackState == Player.STATE_READY
                        onBufferingChanged(url, playbackState == Player.STATE_BUFFERING)
                    }

                    override fun onRenderedFirstFrame() {
                        val url = boundUrl ?: return
                        if (!reportedTtffForCurrent && prepareStartMs > 0L) {
                            reportedTtffForCurrent = true
                            val ttffMs = (SystemClock.elapsedRealtime() - prepareStartMs).coerceAtLeast(0L)
                            Log.i(
                                TELEMETRY_TAG,
                                "slot=$slotId story_video_ttff_ms=$ttffMs cache_hit=$cacheHitForCurrent",
                            )
                        }
                        onFirstFrameRendered(url)
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        val url = boundUrl ?: return
                        val evictionReason = classifyDecoderError(error)
                        Log.w(
                            TELEMETRY_TAG,
                            "slot=$slotId errorCodeName=${error.errorCodeName} eviction=${evictionReason ?: "none"} cache_hit=$cacheHitForCurrent",
                        )
                        if (evictionReason != null) {
                            controller.onDecoderResourceError(evictionReason)
                        }
                        onBufferingChanged(url, false)
                        onVideoError(url, error.errorCodeName)
                    }
                })
            }

        override fun prepare(url: String, playWhenReady: Boolean, volume: Float) {
            if (isReleased) return
            boundUrl = url
            isReady = false
            reportedTtffForCurrent = false
            prepareStartMs = SystemClock.elapsedRealtime()
            cacheHitForCurrent = isUrlCached(url)
            player.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
            player.volume = volume
            player.prepare()
            player.playWhenReady = playWhenReady
        }

        override fun setPlayWhenReady(play: Boolean) {
            if (isReleased) return
            player.playWhenReady = play
        }

        override fun setVolume(volume: Float) {
            if (isReleased) return
            player.volume = volume
        }

        override fun stopAndClear() {
            if (isReleased) return
            boundUrl = null
            isReady = false
            runCatching {
                player.volume = 0f
                player.stop()
                player.clearMediaItems()
            }
        }

        override fun release() {
            if (isReleased) return
            isReleased = true
            boundUrl = null
            isReady = false
            runCatching { player.release() }
        }
    }

    companion object {
        private const val TELEMETRY_TAG = "StoryPlayerTelemetry"
        const val STORY_VIDEO_PRELOAD_BYTES = 1_500_000L
        const val STORY_MUSIC_PRELOAD_BYTES = 512_000L
    }
}
