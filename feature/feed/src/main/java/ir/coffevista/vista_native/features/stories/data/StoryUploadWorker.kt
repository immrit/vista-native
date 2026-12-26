package ir.coffevista.vista_native.features.stories.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ir.coffevista.vista_native.core.designsystem.R as DesignSystemR
import ir.coffevista.vista_native.core.model.session.AuthenticationState
import ir.coffevista.vista_native.core.model.session.AuthenticationStateProvider
import ir.coffevista.vista_native.features.feed.data.PostMediaUploadGateway
import ir.coffevista.vista_native.features.feed.data.toUserFriendlyUploadError
import ir.coffevista.vista_native.features.feed.music.MusicRepository
import ir.coffevista.vista_native.features.stories.domain.CreateStoryRequestDto
import ir.coffevista.vista_native.features.stories.domain.StoryElement
import ir.coffevista.vista_native.features.stories.ui.editor.StoryVideoUploadPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@HiltWorker
class StoryUploadWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted private val params: WorkerParameters,
    private val repository: StoryRepository,
    private val uploader: PostMediaUploadGateway,
    private val musicRepository: MusicRepository,
    private val authenticationStateProvider: AuthenticationStateProvider,
) : CoroutineWorker(context, params) {

    private fun isOwnerSessionStillActive(ownerUserId: String): Boolean {
        val signedIn = authenticationStateProvider.state.value as? AuthenticationState.SignedIn
        return signedIn != null && signedIn.context.userId == ownerUserId
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    override suspend fun doWork(): Result {
        val uploadedObjectKeys = mutableListOf<String>()
        var temporaryVideoToDelete: File? = null
        val uploadId = inputData.getString(KEY_UPLOAD_ID) ?: id.toString()
        val bakedCount = inputData.getInt(KEY_BAKED_COUNT, 0)
        val isVideoForLog = inputData.getBoolean(KEY_IS_VIDEO, false)
        val mediaTypeForLog = if (isVideoForLog) "video" else "image"
        var liveCountForLog = 0

        return try {
            val userId = inputData.getString(KEY_USER_ID)
                ?: return Result.failure(workDataOf(KEY_ERROR to "کاربر مشخص نشده است"))
            if (!isOwnerSessionStillActive(userId)) {
                return Result.failure(workDataOf(KEY_ERROR to "نشست کاربری تغییر کرده است"))
            }
            val mediaPath = inputData.getString(KEY_MEDIA_PATH)
            val mediaUriRaw = inputData.getString(KEY_MEDIA_URI)
                ?: return Result.failure(workDataOf(KEY_ERROR to "فایل رسانه مشخص نشده است"))
            val isVideo = inputData.getBoolean(KEY_IS_VIDEO, false)
            val maxVideoBytes = inputData.getLong(KEY_MAX_VIDEO_BYTES, StoryVideoUploadPolicy.MaxBytes)
                .coerceIn(1L, StoryVideoUploadPolicy.MaxBytes)
            val durationType = inputData.getString(KEY_DURATION_TYPE) ?: "hours24"
            val privacyType = inputData.getString(KEY_PRIVACY_TYPE) ?: "everyone"
            val rawAllowedUserIds = inputData.getStringArray(KEY_ALLOWED_USER_IDS)?.toList() ?: emptyList()
            val allowedUserIds = if (privacyType == "close_friends" || privacyType == "custom") {
                rawAllowedUserIds.distinct()
            } else {
                emptyList()
            }
            val rawElementsJson = inputData.getString(KEY_ELEMENTS_JSON)
            val elementsFilePath = inputData.getString(KEY_ELEMENTS_FILE_PATH)
            val uploadsDir = File(context.cacheDir, "story_uploads")
            val rawMusicUrl = inputData.getString(KEY_MUSIC_URL)
            val rawMusicTitle = inputData.getString(KEY_MUSIC_TITLE)?.trim()?.takeIf { it.isNotBlank() }
            val rawMusicArtist = inputData.getString(KEY_MUSIC_ARTIST)?.trim()?.takeIf { it.isNotBlank() }
            val rawMusicCover = inputData.getString(KEY_MUSIC_COVER)
            var musicStartMs = inputData.getInt(KEY_MUSIC_START_MS, 0)
            var musicEndMs = inputData.getInt(KEY_MUSIC_END_MS, 0)
            val saveMusicToLibrary = inputData.getBoolean(KEY_SAVE_MUSIC_TO_LIB, false)
            val transformCx = inputData.getFloat(KEY_TRANSFORM_CX, 0.5f)
            val transformCy = inputData.getFloat(KEY_TRANSFORM_CY, 0.5f)
            val transformScale = inputData.getFloat(KEY_TRANSFORM_SCALE, 1f)
            val transformRotation = inputData.getFloat(KEY_TRANSFORM_ROTATION, 0f)

            updateProgressState(0.05f, "آماده‌سازی استوری…")

            val safeMediaFile = mediaPath?.takeIf { it.isNotBlank() }?.let { path ->
                val candidate = File(path)
                if (StorySecurityGuard.isStrictChildOfDir(candidate, uploadsDir) && candidate.exists()) {
                    candidate
                } else {
                    null
                }
            }

            val elements: List<StoryElement> = runCatching {
                val rawJson = if (!elementsFilePath.isNullOrBlank()) {
                    val elemFile = File(elementsFilePath)
                    val isAllowedElementsFile = StorySecurityGuard.isStrictChildOfDir(elemFile, uploadsDir) ||
                        (StorySecurityGuard.isStrictChildOfDir(elemFile, context.cacheDir) && elemFile.name.startsWith("story_elements_"))
                    if (isAllowedElementsFile && elemFile.exists()) {
                        val content = elemFile.readText()
                        runCatching { elemFile.delete() }
                        content
                    } else {
                        rawElementsJson
                    }
                } else {
                    rawElementsJson
                }
                if (!rawJson.isNullOrBlank()) {
                    json.decodeFromString<List<StoryElement>>(rawJson)
                } else {
                    emptyList()
                }
            }.getOrDefault(emptyList())
            liveCountForLog = elements.count { it.type != "media_transform" }

            // 1. Upload local music track if provided
            var uploadedMusicRemoteUrl: String? = null
            var uploadedMusicCoverUrl: String? = null

            val activeMusicElem = elements.firstOrNull { it.type == "music" }?.music
            val effectiveMusicUrl = rawMusicUrl ?: activeMusicElem?.musicUrl
            val effectiveMusicTitle = rawMusicTitle ?: activeMusicElem?.title?.trim()?.takeIf { it.isNotBlank() }
            val effectiveMusicArtist = rawMusicArtist ?: activeMusicElem?.artist?.trim()?.takeIf { it.isNotBlank() }
            val effectiveMusicCover = rawMusicCover ?: activeMusicElem?.coverUrl

            if (!effectiveMusicUrl.isNullOrBlank() &&
                (effectiveMusicUrl.startsWith("content://", ignoreCase = true) ||
                    effectiveMusicUrl.startsWith("file://", ignoreCase = true))
            ) {
                val musicStageStart = SystemClock.elapsedRealtime()
                val musicUri = Uri.parse(effectiveMusicUrl)
                if (!StorySecurityGuard.isSafeReadableMediaUri(context, musicUri)) {
                    logStage("upload_music", uploadId, mediaTypeForLog, bakedCount, liveCountForLog, SystemClock.elapsedRealtime() - musicStageStart, errorCode = "UNSAFE_MUSIC_URI")
                    cleanupOrphanFiles(uploadedObjectKeys, uploadId, mediaTypeForLog, bakedCount, liveCountForLog)
                    return Result.failure(workDataOf(KEY_ERROR to "دسترسی به فایل موزیک مجاز نیست"))
                }
                updateProgressState(0.12f, "در حال پردازش و آپلود موزیک انتخابی…")
                if (!effectiveMusicCover.isNullOrBlank() &&
                    (effectiveMusicCover.startsWith("content://", ignoreCase = true) ||
                        effectiveMusicCover.startsWith("file://", ignoreCase = true))
                ) {
                    val coverUri = Uri.parse(effectiveMusicCover)
                    if (StorySecurityGuard.isSafeReadableMediaUri(context, coverUri)) {
                        uploadedMusicCoverUrl = runCatching {
                            val coverRes = uploader.uploadImage(userId, coverUri)
                            uploadedObjectKeys.add(coverRes.objectKey)
                            coverRes.url
                        }.getOrNull()
                    }
                }

                val audioUploaded = uploader.uploadAudio(
                    userId = userId,
                    uri = musicUri,
                    maxBytes = 30L * 1024 * 1024,
                    startMs = musicStartMs,
                    endMs = musicEndMs,
                ) { p ->
                    throttleProgress(0.12f + p * 0.25f, "در حال آپلود موزیک انتخابی…")
                }
                uploadedObjectKeys.add(audioUploaded.objectKey)
                uploadedMusicRemoteUrl = audioUploaded.url
                logStage("upload_music", uploadId, mediaTypeForLog, bakedCount, liveCountForLog, SystemClock.elapsedRealtime() - musicStageStart)
                if (audioUploaded.wasTrimmed) {
                    musicStartMs = 0
                    musicEndMs = 0
                }
                if (saveMusicToLibrary) {
                    runCatching {
                        musicRepository.publishMusic(
                            title = effectiveMusicTitle ?: "موزیک",
                            artist = effectiveMusicArtist ?: "موزیک انتخابی",
                            musicUrl = audioUploaded.url,
                            coverUrl = uploadedMusicCoverUrl,
                        )
                    }
                }
            }

            // 2. Upload photo cutout elements if local URI (baked cutouts are already stripped upstream)
            val uploadedElements = elements.map { element ->
                when (element.type) {
                    "photo" -> {
                        val rawUriStr = element.content.orEmpty()
                        if (rawUriStr.startsWith("content://", ignoreCase = true) ||
                            rawUriStr.startsWith("file://", ignoreCase = true)
                        ) {
                            val cutoutStageStart = SystemClock.elapsedRealtime()
                            val cutoutUri = Uri.parse(rawUriStr)
                            if (!StorySecurityGuard.isSafeReadableMediaUri(context, cutoutUri)) {
                                logStage("upload_cutout", uploadId, mediaTypeForLog, bakedCount, liveCountForLog, SystemClock.elapsedRealtime() - cutoutStageStart, errorCode = "UNSAFE_CUTOUT_URI")
                                throw SecurityException("دسترسی به فایل برش تصویر مجاز نیست")
                            }
                            updateProgressState(0.40f, "در حال آپلود برش تصویر…")
                            val cutoutRes = if (element.variant == ir.coffevista.vista_native.features.stories.ui.render.PHOTO_VARIANT_CARD_STICKER) {
                                uploader.uploadStickerPng(userId, cutoutUri)
                            } else {
                                uploader.uploadImage(userId, cutoutUri)
                            }
                            uploadedObjectKeys.add(cutoutRes.objectKey)
                            logStage("upload_cutout", uploadId, mediaTypeForLog, bakedCount, liveCountForLog, SystemClock.elapsedRealtime() - cutoutStageStart)
                            element.copy(content = cutoutRes.url)
                        } else {
                            element
                        }
                    }
                    "music" -> {
                        val currentMusic = element.music
                        if (currentMusic != null && uploadedMusicRemoteUrl != null) {
                            element.copy(
                                music = currentMusic.copy(
                                    musicUrl = uploadedMusicRemoteUrl,
                                    coverUrl = uploadedMusicCoverUrl ?: currentMusic.coverUrl?.takeIf {
                                        it.startsWith("http://", ignoreCase = true) ||
                                            it.startsWith("https://", ignoreCase = true)
                                    },
                                    startMs = musicStartMs,
                                    endMs = musicEndMs,
                                ),
                            )
                        } else {
                            element
                        }
                    }
                    else -> element
                }
            }

            // 3. Upload Primary Media (no worker-side rasterize stage)
            if (!isOwnerSessionStillActive(userId)) {
                cleanupOrphanFiles(uploadedObjectKeys, uploadId, mediaTypeForLog, bakedCount, liveCountForLog)
                return Result.failure(workDataOf(KEY_ERROR to "نشست کاربری تغییر کرده است"))
            }
            val baseProgressOffset = if (uploadedMusicRemoteUrl != null) 0.40f else 0.15f
            val baseProgressSpan = if (uploadedMusicRemoteUrl != null) 0.48f else 0.65f
            val primaryStageStart = SystemClock.elapsedRealtime()

            val uploadResult = if (isVideo) {
                updateProgressState(baseProgressOffset, "در حال آپلود ویدیو…")
                val videoFile = safeMediaFile ?: run {
                    val uri = Uri.parse(mediaUriRaw)
                    if (!StorySecurityGuard.isSafeReadableMediaUri(context, uri)) {
                        throw SecurityException("دسترسی به این فایل ویدیو مجاز نیست")
                    }
                    val temp = File.createTempFile("story_video_work_", ".mp4", context.cacheDir)
                    temporaryVideoToDelete = temp
                    val inStream = context.contentResolver.openInputStream(uri)
                        ?: throw java.io.IOException("امکان خواندن فایل ویدیو وجود ندارد")
                    inStream.use { input ->
                        temp.outputStream().use { output -> input.copyTo(output) }
                    }
                    temp
                }
                StoryVideoUploadPolicy.validateByteCount(videoFile.length(), maxVideoBytes)
                val retriever = android.media.MediaMetadataRetriever()
                val durationMs = try {
                    retriever.setDataSource(videoFile.absolutePath)
                    require(retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes") {
                        "فایل انتخاب‌شده ویدیوی معتبری نیست"
                    }
                    retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                } finally {
                    retriever.release()
                }
                StoryVideoUploadPolicy.validateDuration(durationMs)
                val res = uploader.uploadVideo(
                    userId = userId,
                    videoFile = videoFile,
                    maxBytes = maxVideoBytes,
                    onProgress = { p ->
                        throttleProgress(baseProgressOffset + p * baseProgressSpan, "در حال آپلود ویدیو…")
                    },
                )
                uploadedObjectKeys.add(res.objectKey)
                res
            } else {
                updateProgressState(baseProgressOffset, "در حال پردازش و آپلود تصویر…")
                val effectiveUri = if (safeMediaFile != null) {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.files",
                        safeMediaFile,
                    )
                } else {
                    val parsed = Uri.parse(mediaUriRaw)
                    if (!StorySecurityGuard.isSafeReadableMediaUri(context, parsed)) {
                        throw SecurityException("دسترسی به این فایل تصویر مجاز نیست")
                    }
                    parsed
                }

                val res = uploader.uploadImage(
                    userId = userId,
                    uri = effectiveUri,
                    onProgress = { p ->
                        throttleProgress(baseProgressOffset + p * baseProgressSpan, "در حال پردازش و آپلود تصویر…")
                    },
                )
                uploadedObjectKeys.add(res.objectKey)
                res
            }
            logStage("upload_primary", uploadId, mediaTypeForLog, bakedCount, liveCountForLog, SystemClock.elapsedRealtime() - primaryStageStart)

            // 4. Create Story API call
            updateProgressState(0.92f, "در حال انتشار استوری…")

            val resolvedMusicUrl = uploadedMusicRemoteUrl
                ?: uploadedElements.firstOrNull { it.type == "music" }?.music?.musicUrl
                ?: rawMusicUrl?.takeIf {
                    it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true)
                }
            val resolvedMusicTitle = if (!resolvedMusicUrl.isNullOrBlank()) {
                when {
                    !effectiveMusicTitle.isNullOrBlank() && !effectiveMusicArtist.isNullOrBlank() ->
                        "$effectiveMusicTitle — $effectiveMusicArtist"
                    !effectiveMusicTitle.isNullOrBlank() -> effectiveMusicTitle
                    else -> null
                }
            } else null

            val finalInteractiveElements = if (isVideo) {
                val hasVideoTransform = kotlin.math.abs(transformCx - 0.5f) > 0.004f ||
                    kotlin.math.abs(transformCy - 0.5f) > 0.004f ||
                    kotlin.math.abs(transformScale - 1f) > 0.008f ||
                    kotlin.math.abs(transformRotation) > 0.15f
                val base = uploadedElements.filterNot { it.type == "media_transform" }
                if (hasVideoTransform) {
                    base + StoryElement(
                        id = "__media_transform__",
                        type = "media_transform",
                        schema = 2,
                        xNorm = transformCx,
                        yNorm = transformCy,
                        scale = transformScale,
                        rotation = transformRotation,
                    )
                } else {
                    base
                }
            } else {
                uploadedElements.filterNot { it.type == "media_transform" }
            }

            val primaryLocation = finalInteractiveElements.firstOrNull { it.type == "location" }?.location

            val createReq = CreateStoryRequestDto(
                mediaUrl = uploadResult.url,
                mediaType = if (isVideo) "video" else "image",
                thumbnailUrl = uploadResult.thumbnailUrl,
                durationType = durationType,
                privacyType = privacyType,
                allowedUserIds = allowedUserIds,
                interactiveElements = finalInteractiveElements,
                location = primaryLocation,
                musicUrl = resolvedMusicUrl,
                musicTitle = resolvedMusicTitle,
            )

            // Final account-ownership gate right before publishing to backend
            if (!isOwnerSessionStillActive(userId)) {
                cleanupOrphanFiles(uploadedObjectKeys, uploadId, mediaTypeForLog, bakedCount, liveCountForLog)
                temporaryVideoToDelete?.delete()
                return Result.failure(workDataOf(KEY_ERROR to "نشست کاربری تغییر کرده است"))
            }

            val createStageStart = SystemClock.elapsedRealtime()
            val createRes = repository.createStory(createReq)
            if (createRes.isSuccess) {
                logStage("create_story", uploadId, mediaTypeForLog, bakedCount, liveCountForLog, SystemClock.elapsedRealtime() - createStageStart)
                val createdStory = createRes.getOrNull()
                temporaryVideoToDelete?.delete()
                if (safeMediaFile != null) {
                    runCatching { safeMediaFile.delete() }
                }
                if (!effectiveMusicUrl.isNullOrBlank() && effectiveMusicUrl.startsWith("file://", ignoreCase = true)) {
                    val p = Uri.parse(effectiveMusicUrl).path
                    if (!p.isNullOrBlank()) {
                        val candidate = File(p)
                        if (StorySecurityGuard.isStrictChildOfDir(candidate, uploadsDir)) {
                            runCatching { candidate.delete() }
                        }
                    }
                }
                updateProgressState(1f, "استوری با موفقیت منتشر شد")
                Result.success(
                    workDataOf(
                        KEY_PROGRESS to 1f,
                        KEY_STATUS to "استوری با موفقیت منتشر شد",
                        KEY_STORY_ID to (createdStory?.id ?: ""),
                    )
                )
            } else {
                val errEx = createRes.exceptionOrNull()
                val err = errEx?.message ?: "خطا در ایجاد استوری"
                val httpStatus = (errEx as? retrofit2.HttpException)?.code()
                logStage(
                    "create_story",
                    uploadId,
                    mediaTypeForLog,
                    bakedCount,
                    liveCountForLog,
                    SystemClock.elapsedRealtime() - createStageStart,
                    errorCode = errEx?.javaClass?.simpleName,
                    httpStatus = httpStatus,
                )
                cleanupOrphanFiles(uploadedObjectKeys, uploadId, mediaTypeForLog, bakedCount, liveCountForLog)
                // Preserve local media and music cache files so StoryUploadManager.retry() can re-read them
                Result.failure(workDataOf(KEY_ERROR to err))
            }
        } catch (e: CancellationException) {
            cleanupOrphanFiles(uploadedObjectKeys, uploadId, mediaTypeForLog, bakedCount, liveCountForLog)
            throw e
        } catch (e: Exception) {
            val httpStatus = (e as? retrofit2.HttpException)?.code()
            logStage(
                "upload_error",
                uploadId,
                mediaTypeForLog,
                bakedCount,
                liveCountForLog,
                0L,
                errorCode = e.javaClass.simpleName,
                httpStatus = httpStatus,
            )
            cleanupOrphanFiles(uploadedObjectKeys, uploadId, mediaTypeForLog, bakedCount, liveCountForLog)
            // Preserve local files on error for retry
            Result.failure(workDataOf(KEY_ERROR to e.toUserFriendlyUploadError("خطا در انتشار استوری")))
        } finally {
            runCatching { temporaryVideoToDelete?.delete() }
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        return createForegroundInfo(0.05f, "در حال آماده‌سازی استوری…")
    }

    private var lastProgressUpdateTime = 0L
    private var lastProgressValue = 0f
    private var lastForegroundUpdateTime = 0L
    private var lastForegroundMessage: String? = null

    private suspend fun updateProgressState(progress: Float, message: String) {
        val now = System.currentTimeMillis()
        lastProgressUpdateTime = now
        lastProgressValue = progress
        lastForegroundUpdateTime = now
        lastForegroundMessage = message
        runCatching {
            setProgress(
                workDataOf(
                    KEY_PROGRESS to progress,
                    KEY_STATUS to message,
                )
            )
        }
        runCatching {
            setForeground(createForegroundInfo(progress, message))
        }
    }

    private fun throttleProgress(progress: Float, message: String) {
        val now = System.currentTimeMillis()
        if (progress >= 1f ||
            kotlin.math.abs(progress - lastProgressValue) >= 0.02f ||
            (now - lastProgressUpdateTime) >= 400L
        ) {
            lastProgressUpdateTime = now
            lastProgressValue = progress
            runCatching {
                setProgressAsync(
                    workDataOf(
                        KEY_PROGRESS to progress,
                        KEY_STATUS to message,
                    )
                )
            }
        }
        if (progress >= 1f ||
            message != lastForegroundMessage ||
            (now - lastForegroundUpdateTime) >= 1_000L
        ) {
            lastForegroundUpdateTime = now
            lastForegroundMessage = message
            runCatching {
                setForegroundAsync(createForegroundInfo(progress, message))
            }
        }
    }

    private fun createForegroundInfo(progress: Float, message: String): ForegroundInfo {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "انتشار استوری",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "نمایش وضعیت آپلود و انتشار استوری‌های جدید"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("انتشار استوری در ویستا")
            .setContentText(message)
            .setSmallIcon(DesignSystemR.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, DesignSystemR.color.vista_notification_accent))
            .setOnlyAlertOnce(true)
            .setOngoing(progress < 1f)
            .setProgress(100, (progress * 100).toInt(), false)
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun cleanupOrphanFiles(
        keys: List<String>,
        uploadId: String,
        mediaType: String,
        bakedCount: Int,
        liveCount: Int,
    ) {
        if (keys.isEmpty()) return
        val startMs = SystemClock.elapsedRealtime()
        keys.forEach { key ->
            runCatching { uploader.deleteUpload(key) }
        }
        logStage(
            stage = "cleanup_orphan",
            uploadId = uploadId,
            mediaType = mediaType,
            bakedCount = bakedCount,
            liveCount = liveCount,
            durationMs = SystemClock.elapsedRealtime() - startMs,
        )
    }

    private fun logStage(
        stage: String,
        uploadId: String,
        mediaType: String,
        bakedCount: Int,
        liveCount: Int,
        durationMs: Long,
        errorCode: String? = null,
        httpStatus: Int? = null,
    ) {
        val msg = buildString {
            append("stage=").append(stage)
            append(" uploadId=").append(uploadId)
            append(" mediaType=").append(mediaType)
            append(" bakedCount=").append(bakedCount)
            append(" liveCount=").append(liveCount)
            append(" durationMs=").append(durationMs)
            if (!errorCode.isNullOrBlank()) append(" errorCode=").append(errorCode)
            if (httpStatus != null) append(" httpStatus=").append(httpStatus)
        }
        Log.i(TELEMETRY_TAG, msg)
    }

    companion object {
        private const val TELEMETRY_TAG = "StoryUploadTelemetry"
        const val WORK_NAME = "ir.coffevista.vista_native.STORY_UPLOAD"
        const val WORK_TAG = "story_upload_worker"
        const val CHANNEL_ID = "story_uploads"
        const val NOTIFICATION_ID = 4002

        const val KEY_UPLOAD_ID = "upload_id"
        const val KEY_BAKED_COUNT = "baked_count"
        const val KEY_USER_ID = "user_id"
        const val KEY_MEDIA_PATH = "media_path"
        const val KEY_MEDIA_URI = "media_uri"
        const val KEY_IS_VIDEO = "is_video"
        const val KEY_MAX_VIDEO_BYTES = "max_video_bytes"
        const val KEY_DURATION_TYPE = "duration_type"
        const val KEY_PRIVACY_TYPE = "privacy_type"
        const val KEY_ALLOWED_USER_IDS = "allowed_user_ids"
        const val KEY_ELEMENTS_JSON = "elements_json"
        const val KEY_ELEMENTS_FILE_PATH = "elements_file_path"
        const val KEY_MUSIC_URL = "music_url"
        const val KEY_MUSIC_TITLE = "music_title"
        const val KEY_MUSIC_ARTIST = "music_artist"
        const val KEY_MUSIC_COVER = "music_cover"
        const val KEY_MUSIC_START_MS = "music_start_ms"
        const val KEY_MUSIC_END_MS = "music_end_ms"
        const val KEY_SAVE_MUSIC_TO_LIB = "save_music_to_lib"
        const val KEY_TRANSFORM_CX = "transform_cx"
        const val KEY_TRANSFORM_CY = "transform_cy"
        const val KEY_TRANSFORM_SCALE = "transform_scale"
        const val KEY_TRANSFORM_ROTATION = "transform_rotation"

        const val KEY_PROGRESS = "progress"
        const val KEY_STATUS = "status"
        const val KEY_ERROR = "error"
        const val KEY_STORY_ID = "story_id"
    }
}
