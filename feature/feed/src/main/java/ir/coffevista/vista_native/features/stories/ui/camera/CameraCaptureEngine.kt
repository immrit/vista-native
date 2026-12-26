package ir.coffevista.vista_native.features.stories.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.MeteringRectangle
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Explicit lifecycle states for the single-threaded Camera2 capture engine.
 */
enum class CameraEngineState {
    Closed,
    Opening,
    Preview,
    Recording,
    Stopping,
    Error,
}

/**
 * Pure-JVM state machine guarding Camera2 capture transitions and ON_STOP cleanup.
 */
class CameraCaptureStateMachine(
    initialState: CameraEngineState = CameraEngineState.Closed,
) {
    @Volatile
    var state: CameraEngineState = initialState
        private set

    @Volatile
    var activeRecordingFilePath: String? = null

    private val lock = Any()

    fun isLegalTransition(from: CameraEngineState, to: CameraEngineState): Boolean = when (from) {
        CameraEngineState.Closed -> to == CameraEngineState.Opening
        CameraEngineState.Opening -> to == CameraEngineState.Preview ||
            to == CameraEngineState.Error ||
            to == CameraEngineState.Closed
        CameraEngineState.Preview -> to == CameraEngineState.Recording ||
            to == CameraEngineState.Stopping ||
            to == CameraEngineState.Error ||
            to == CameraEngineState.Closed
        CameraEngineState.Recording -> to == CameraEngineState.Stopping ||
            to == CameraEngineState.Error
        CameraEngineState.Stopping -> to == CameraEngineState.Preview ||
            to == CameraEngineState.Closed ||
            to == CameraEngineState.Error
        CameraEngineState.Error -> to == CameraEngineState.Opening ||
            to == CameraEngineState.Closed
    }

    fun transitionTo(target: CameraEngineState): Boolean = synchronized(lock) {
        if (!isLegalTransition(state, target)) return false
        state = target
        true
    }

    fun beginRecording(filePath: String): Boolean = synchronized(lock) {
        if (!transitionTo(CameraEngineState.Recording)) return false
        activeRecordingFilePath = filePath
        true
    }

    fun finishRecording(): String? = synchronized(lock) {
        val path = activeRecordingFilePath
        activeRecordingFilePath = null
        path
    }

    /**
     * Handles `ON_STOP` lifecycle teardown.
     * If a video recording is active, transitions `Recording -> Stopping -> Closed`,
     * deletes the incomplete temp file via [deleteFile], and returns `true`.
     */
    fun onStopLifecycle(deleteFile: (String) -> Unit): Boolean = synchronized(lock) {
        val wasRecording = state == CameraEngineState.Recording
        val pendingFile = activeRecordingFilePath
        activeRecordingFilePath = null
        if (wasRecording) {
            state = CameraEngineState.Stopping
            if (!pendingFile.isNullOrBlank()) {
                deleteFile(pendingFile)
            }
            state = CameraEngineState.Closed
            return true
        }
        state = CameraEngineState.Closed
        false
    }
}

/**
 * Single-threaded Camera2 hardware controller running strictly on `HandlerThread("StoryCamera2")`.
 *
 * Caps `MediaRecorder` at `1080p @ 30fps, H.264/AVC SDR, 5 Mbps` so recorded stories upload fast
 * and play smoothly without transcoding overhead.
 */
internal class CameraCaptureEngine(
    private val context: Context,
) {
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val stateMachine = CameraCaptureStateMachine()

    private val _engineState = MutableStateFlow(CameraEngineState.Closed)
    val engineState: StateFlow<CameraEngineState> = _engineState.asStateFlow()

    private val _zoomRatio = MutableStateFlow(0f)
    val zoomRatio: StateFlow<Float> = _zoomRatio.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null

    @Volatile private var textureView: TextureView? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var activeRequestBuilder: CaptureRequest.Builder? = null

    private var mediaRecorder: MediaRecorder? = null
    private var currentVideoFile: File? = null
    private var onVideoFinalized: ((File?) -> Unit)? = null
    private var isRecording = false

    private var useFrontCamera: Boolean = false
    private var sensorOrientation: Int = 90
    private var previewSize: Size = Size(1920, 1080)
    private var videoSize: Size = Size(1920, 1080)
    private var sensorArrayRect: Rect? = null
    private var maxDigitalZoom: Float = 4f
    private var hasFlashUnit: Boolean = false
    private var currentCropRect: Rect? = null
    private var torchEnabled: Boolean = false
    private var isStarted: Boolean = false

    fun hasFlash(): Boolean = hasFlashUnit

    fun start() {
        isStarted = true
        ensureThread()
        postCamera { openCameraInternal() }
    }

    fun onResume() {
        if (!isStarted) return
        ensureThread()
        postCamera {
            if (cameraDevice == null) {
                openCameraInternal()
            }
        }
    }

    fun onStop() {
        val handler = cameraHandler
        if (handler != null) {
            handler.post {
                val discardIncomplete = isRecording || stateMachine.state == CameraEngineState.Recording
                stopVideoRecordingInternal(discardFile = discardIncomplete, restartPreview = false)
                closeCameraInternal()
                stateMachine.onStopLifecycle { path ->
                    runCatching { File(path).delete() }
                }
                publishState(stateMachine.state)
            }
        } else {
            stateMachine.onStopLifecycle { path ->
                runCatching { File(path).delete() }
            }
            publishState(stateMachine.state)
        }
    }

    fun onPause() {
        onStop()
    }

    fun release() {
        isStarted = false
        val handler = cameraHandler
        val thread = cameraThread
        cameraHandler = null
        cameraThread = null
        if (handler != null && thread != null) {
            handler.post {
                val discardIncomplete = isRecording || stateMachine.state == CameraEngineState.Recording
                stopVideoRecordingInternal(discardFile = discardIncomplete, restartPreview = false)
                closeCameraInternal()
                stateMachine.onStopLifecycle { path ->
                    runCatching { File(path).delete() }
                }
                publishState(stateMachine.state)
                thread.quitSafely()
            }
        } else {
            stateMachine.onStopLifecycle { path ->
                runCatching { File(path).delete() }
            }
            publishState(stateMachine.state)
        }
    }

    fun attachTextureView(tv: TextureView) {
        textureView = tv
        tv.surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                updateViewTransform(tv)
                if (isStarted) {
                    ensureThread()
                    postCamera { openCameraInternal() }
                }
            }

            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                updateViewTransform(tv)
            }

            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                postCamera {
                    val discardIncomplete = isRecording
                    stopVideoRecordingInternal(discardFile = discardIncomplete, restartPreview = false)
                    closeCameraInternal()
                    stateMachine.transitionTo(CameraEngineState.Closed)
                    publishState(stateMachine.state)
                }
                return true
            }

            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
        }
        if (tv.isAvailable && isStarted) {
            ensureThread()
            postCamera { openCameraInternal() }
        }
    }

    fun setLensFacing(front: Boolean) {
        if (useFrontCamera == front && cameraDevice != null) return
        useFrontCamera = front
        currentCropRect = null
        torchEnabled = false
        _zoomRatio.value = 0f
        if (isStarted) {
            ensureThread()
            postCamera {
                closeCameraInternal()
                if (stateMachine.state != CameraEngineState.Closed) {
                    stateMachine.transitionTo(CameraEngineState.Closed)
                }
                openCameraInternal()
            }
        }
    }

    fun setLinearZoom(zoomNorm: Float) {
        val clamped = zoomNorm.coerceIn(0f, 1f)
        _zoomRatio.value = clamped
        postCamera {
            val activeRect = sensorArrayRect ?: return@postCamera
            val z = 1f + clamped * (maxDigitalZoom - 1f).coerceAtLeast(0f)
            val cropW = (activeRect.width() / z).roundToInt().coerceAtLeast(64)
            val cropH = (activeRect.height() / z).roundToInt().coerceAtLeast(64)
            val left = activeRect.centerX() - cropW / 2
            val top = activeRect.centerY() - cropH / 2
            val zoomRect = Rect(left, top, left + cropW, top + cropH)
            currentCropRect = zoomRect

            val builder = activeRequestBuilder ?: return@postCamera
            val session = captureSession ?: return@postCamera
            runCatching {
                builder.set(CaptureRequest.SCALER_CROP_REGION, zoomRect)
                session.setRepeatingRequest(builder.build(), null, cameraHandler)
            }
        }
    }

    fun setTorchTemporary(enabled: Boolean) {
        postCamera {
            if (!hasFlashUnit) return@postCamera
            torchEnabled = enabled
            val builder = activeRequestBuilder ?: return@postCamera
            val session = captureSession ?: return@postCamera
            runCatching {
                builder.set(
                    CaptureRequest.FLASH_MODE,
                    if (enabled) CaptureRequest.FLASH_MODE_TORCH else CaptureRequest.FLASH_MODE_OFF,
                )
                session.setRepeatingRequest(builder.build(), null, cameraHandler)
            }
        }
    }

    fun focusAt(normX: Float, normY: Float) {
        postCamera {
            val activeRect = sensorArrayRect ?: return@postCamera
            val builder = activeRequestBuilder ?: return@postCamera
            val session = captureSession ?: return@postCamera

            val regionSize = (minOf(activeRect.width(), activeRect.height()) * 0.14f)
                .roundToInt()
                .coerceAtLeast(40)
            val cx = (activeRect.left + normX * activeRect.width()).roundToInt()
                .coerceIn(activeRect.left + regionSize, activeRect.right - regionSize)
            val cy = (activeRect.top + normY * activeRect.height()).roundToInt()
                .coerceIn(activeRect.top + regionSize, activeRect.bottom - regionSize)

            val metering = MeteringRectangle(
                Rect(cx - regionSize, cy - regionSize, cx + regionSize, cy + regionSize),
                MeteringRectangle.METERING_WEIGHT_MAX - 1,
            )

            runCatching {
                builder.set(CaptureRequest.CONTROL_AF_REGIONS, arrayOf(metering))
                builder.set(CaptureRequest.CONTROL_AE_REGIONS, arrayOf(metering))
                builder.set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_AUTO)
                builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CameraMetadata.CONTROL_AF_TRIGGER_START)
                session.capture(builder.build(), null, cameraHandler)

                builder.set(CaptureRequest.CONTROL_AF_TRIGGER, CameraMetadata.CONTROL_AF_TRIGGER_IDLE)
                builder.set(
                    CaptureRequest.CONTROL_AF_MODE,
                    if (isRecording) CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO
                    else CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE,
                )
                session.setRepeatingRequest(builder.build(), null, cameraHandler)
            }
        }
    }

    suspend fun captureWysiwygPhotoFile(): File? {
        val tv = textureView ?: return null
        if (!tv.isAvailable || tv.width <= 0 || tv.height <= 0) return null

        val capturedPair = withContext(Dispatchers.Main) {
            val raw = tv.bitmap ?: return@withContext null
            val transform = Matrix()
            tv.getTransform(transform)
            Triple(raw, transform, tv.width to tv.height)
        } ?: return null

        return withContext(Dispatchers.IO) {
            val (rawBitmap, viewMatrix, viewSize) = capturedPair
            val (viewW, viewH) = viewSize
            val outBitmap = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
            try {
                val canvas = AndroidCanvas(outBitmap)
                val fullMatrix = Matrix(viewMatrix)
                fullMatrix.postScale(1080f / viewW.toFloat(), 1920f / viewH.toFloat())
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(rawBitmap, fullMatrix, paint)

                val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
                val photoFile = File(cameraDir, "story_${System.currentTimeMillis()}.jpg")
                FileOutputStream(photoFile).use { out ->
                    outBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
                }
                photoFile
            } finally {
                rawBitmap.recycle()
                outBitmap.recycle()
            }
        }
    }

    fun startVideoRecording(
        enableAudio: Boolean,
        enableTorch: Boolean,
        onFinalized: (File?) -> Unit,
    ) {
        postCamera {
            val cam = cameraDevice
            val tv = textureView
            val st = tv?.surfaceTexture
            if (cam == null || tv == null || !tv.isAvailable || st == null || isRecording) {
                mainHandler.post { onFinalized(null) }
                return@postCamera
            }

            runCatching { captureSession?.close() }
            captureSession = null

            val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
            val outFile = File(cameraDir, "story_vid_${System.currentTimeMillis()}.mp4")

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            try {
                if (enableAudio) {
                    recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                }
                recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE)
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recorder.setOutputFile(outFile.absolutePath)
                recorder.setVideoEncodingBitRate(TARGET_VIDEO_BITRATE_BPS)
                recorder.setVideoFrameRate(TARGET_VIDEO_FPS)
                recorder.setVideoSize(videoSize.width, videoSize.height)
                recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                if (enableAudio) {
                    recorder.setAudioEncodingBitRate(128_000)
                    recorder.setAudioSamplingRate(44_100)
                    recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                }
                recorder.setOrientationHint(computeRecorderOrientationHint(tv))
                recorder.prepare()
            } catch (e: Exception) {
                runCatching { recorder.release() }
                runCatching { outFile.delete() }
                _errorMessage.value = e.message
                stateMachine.transitionTo(CameraEngineState.Error)
                publishState(stateMachine.state)
                startPreviewSessionInternal()
                mainHandler.post { onFinalized(null) }
                return@postCamera
            }

            mediaRecorder = recorder
            currentVideoFile = outFile
            onVideoFinalized = onFinalized
            stateMachine.beginRecording(outFile.absolutePath)

            st.setDefaultBufferSize(previewSize.width, previewSize.height)
            val previewSurface = Surface(st)
            val recorderSurface = recorder.surface

            try {
                val builder = cam.createCaptureRequest(CameraDevice.TEMPLATE_RECORD).apply {
                    addTarget(previewSurface)
                    addTarget(recorderSurface)
                    set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_VIDEO)
                    currentCropRect?.let { set(CaptureRequest.SCALER_CROP_REGION, it) }
                    if (hasFlashUnit && enableTorch) {
                        set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_TORCH)
                    }
                }
                activeRequestBuilder = builder

                @Suppress("DEPRECATION")
                cam.createCaptureSession(
                    listOf(previewSurface, recorderSurface),
                    object : CameraCaptureSession.StateCallback() {
                        override fun onConfigured(session: CameraCaptureSession) {
                            if (cameraDevice == null) {
                                stopVideoRecordingInternal(discardFile = true, restartPreview = false)
                                return
                            }
                            captureSession = session
                            try {
                                session.setRepeatingRequest(builder.build(), null, cameraHandler)
                                recorder.start()
                                isRecording = true
                                publishState(CameraEngineState.Recording)
                            } catch (e: Exception) {
                                _errorMessage.value = e.message
                                stopVideoRecordingInternal(discardFile = true, restartPreview = true)
                            }
                        }

                        override fun onConfigureFailed(session: CameraCaptureSession) {
                            stopVideoRecordingInternal(discardFile = true, restartPreview = true)
                        }
                    },
                    cameraHandler,
                )
            } catch (e: Exception) {
                _errorMessage.value = e.message
                stopVideoRecordingInternal(discardFile = true, restartPreview = true)
            }
        }
    }

    fun stopVideoRecording() {
        postCamera {
            stopVideoRecordingInternal(discardFile = false, restartPreview = true)
        }
    }

    private fun stopVideoRecordingInternal(
        discardFile: Boolean,
        restartPreview: Boolean,
    ) {
        val callback = onVideoFinalized
        val file = currentVideoFile
        onVideoFinalized = null
        currentVideoFile = null
        val wasRecording = isRecording
        isRecording = false
        stateMachine.finishRecording()

        if (stateMachine.state == CameraEngineState.Recording) {
            stateMachine.transitionTo(CameraEngineState.Stopping)
            publishState(stateMachine.state)
        }

        runCatching { captureSession?.stopRepeating() }
        runCatching { captureSession?.close() }
        captureSession = null

        val recorder = mediaRecorder
        mediaRecorder = null
        var stopFailed = false
        if (recorder != null) {
            if (wasRecording) {
                val res = runCatching { recorder.stop() }
                if (res.isFailure) stopFailed = true
            }
            runCatching { recorder.reset() }
            runCatching { recorder.release() }
        }

        val shouldDelete = discardFile || stopFailed || !wasRecording
        if (shouldDelete && file != null) {
            runCatching { file.delete() }
        }

        currentCropRect = null
        torchEnabled = false
        _zoomRatio.value = 0f

        if (restartPreview && isStarted && cameraDevice != null) {
            startPreviewSessionInternal()
        } else if (!restartPreview) {
            stateMachine.transitionTo(CameraEngineState.Closed)
            publishState(stateMachine.state)
        }

        if (callback != null) {
            val resultFile = if (shouldDelete) null else file
            mainHandler.post { callback(resultFile) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun openCameraInternal() {
        val tv = textureView ?: return
        if (!tv.isAvailable || cameraDevice != null) return
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val cameraId = selectCameraId() ?: return
        if (stateMachine.state == CameraEngineState.Closed || stateMachine.state == CameraEngineState.Error) {
            stateMachine.transitionTo(CameraEngineState.Opening)
            publishState(stateMachine.state)
        }
        try {
            val chars = cameraManager.getCameraCharacteristics(cameraId)
            sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90
            sensorArrayRect = chars.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
            maxDigitalZoom = (chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 4f)
                .coerceIn(1f, 8f)
            hasFlashUnit = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true

            val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            if (map != null) {
                previewSize = chooseOptimal16x9Size(
                    map.getOutputSizes(SurfaceTexture::class.java),
                    maxLongSide = 1920,
                )
                videoSize = chooseOptimal16x9Size(
                    map.getOutputSizes(MediaRecorder::class.java),
                    maxLongSide = 1920,
                )
            }

            mainHandler.post { updateViewTransform(tv) }

            cameraManager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(device: CameraDevice) {
                        cameraDevice = device
                        _errorMessage.value = null
                        startPreviewSessionInternal()
                    }

                    override fun onDisconnected(device: CameraDevice) {
                        device.close()
                        if (cameraDevice === device) cameraDevice = null
                        stateMachine.transitionTo(CameraEngineState.Closed)
                        publishState(stateMachine.state)
                    }

                    override fun onError(device: CameraDevice, error: Int) {
                        device.close()
                        if (cameraDevice === device) cameraDevice = null
                        _errorMessage.value = "Camera2 error ($error)"
                        stateMachine.transitionTo(CameraEngineState.Error)
                        publishState(stateMachine.state)
                    }
                },
                cameraHandler,
            )
        } catch (e: Exception) {
            _errorMessage.value = e.message
            stateMachine.transitionTo(CameraEngineState.Error)
            publishState(stateMachine.state)
        }
    }

    private fun startPreviewSessionInternal() {
        val cam = cameraDevice ?: return
        val tv = textureView ?: return
        val st = tv.surfaceTexture ?: return
        if (!tv.isAvailable) return

        runCatching { captureSession?.close() }
        captureSession = null

        try {
            st.setDefaultBufferSize(previewSize.width, previewSize.height)
            val previewSurface = Surface(st)
            val builder = cam.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                addTarget(previewSurface)
                set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                currentCropRect?.let { set(CaptureRequest.SCALER_CROP_REGION, it) }
            }
            activeRequestBuilder = builder

            @Suppress("DEPRECATION")
            cam.createCaptureSession(
                listOf(previewSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        if (cameraDevice == null) return
                        captureSession = session
                        runCatching {
                            session.setRepeatingRequest(builder.build(), null, cameraHandler)
                        }
                        stateMachine.transitionTo(CameraEngineState.Preview)
                        publishState(stateMachine.state)
                    }

                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        stateMachine.transitionTo(CameraEngineState.Error)
                        publishState(stateMachine.state)
                    }
                },
                cameraHandler,
            )
        } catch (e: Exception) {
            _errorMessage.value = e.message
            stateMachine.transitionTo(CameraEngineState.Error)
            publishState(stateMachine.state)
        }
    }

    private fun closeCameraInternal() {
        runCatching { captureSession?.close() }
        captureSession = null
        activeRequestBuilder = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
    }

    private fun selectCameraId(): String? {
        val desiredFacing = if (useFrontCamera) {
            CameraCharacteristics.LENS_FACING_FRONT
        } else {
            CameraCharacteristics.LENS_FACING_BACK
        }
        val ids = runCatching { cameraManager.cameraIdList }.getOrNull() ?: return null
        for (id in ids) {
            val chars = runCatching { cameraManager.getCameraCharacteristics(id) }.getOrNull() ?: continue
            if (chars.get(CameraCharacteristics.LENS_FACING) == desiredFacing) {
                return id
            }
        }
        return ids.firstOrNull()
    }

    fun updateViewTransform(tv: TextureView) {
        val viewW = tv.width.toFloat()
        val viewH = tv.height.toFloat()
        if (viewW <= 0f || viewH <= 0f || previewSize.width <= 0 || previewSize.height <= 0) return

        val displayRotDeg = when (tv.display?.rotation ?: Surface.ROTATION_0) {
            Surface.ROTATION_90 -> 90f
            Surface.ROTATION_180 -> 180f
            Surface.ROTATION_270 -> 270f
            else -> 0f
        }

        val swap = sensorOrientation % 180 != 0
        val orientedW = (if (swap) previewSize.height else previewSize.width).toFloat()
        val orientedH = (if (swap) previewSize.width else previewSize.height).toFloat()

        val viewRatio = viewW / viewH
        val bufRatio = orientedW / orientedH

        val (scaleX, scaleY) = if (bufRatio > viewRatio) {
            (bufRatio / viewRatio) to 1f
        } else {
            1f to (viewRatio / bufRatio)
        }

        val matrix = Matrix()
        val cx = viewW * 0.5f
        val cy = viewH * 0.5f
        if (displayRotDeg != 0f) {
            matrix.postRotate(-displayRotDeg, cx, cy)
        }
        matrix.postScale(scaleX, scaleY, cx, cy)
        tv.setTransform(matrix)
    }

    private fun computeRecorderOrientationHint(tv: TextureView): Int {
        val displayDeg = when (tv.display?.rotation ?: Surface.ROTATION_0) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return if (useFrontCamera) {
            (sensorOrientation + displayDeg) % 360
        } else {
            (sensorOrientation - displayDeg + 360) % 360
        }
    }

    private fun chooseOptimal16x9Size(choices: Array<Size>?, maxLongSide: Int): Size {
        if (choices.isNullOrEmpty()) return Size(1920, 1080)
        val targetRatio = 16f / 9f
        val valid = choices.filter { max(it.width, it.height) <= maxLongSide }
            .ifEmpty { choices.toList() }

        val exact16x9 = valid.filter {
            val r = max(it.width, it.height).toFloat() / minOf(it.width, it.height).coerceAtLeast(1)
            abs(r - targetRatio) < 0.05f
        }
        if (exact16x9.isNotEmpty()) {
            return exact16x9.maxBy { it.width.toLong() * it.height.toLong() }
        }
        return valid.minWith(
            compareBy<Size> {
                val r = max(it.width, it.height).toFloat() / minOf(it.width, it.height).coerceAtLeast(1)
                abs(r - targetRatio)
            }.thenByDescending { it.width.toLong() * it.height.toLong() },
        )
    }

    private fun publishState(state: CameraEngineState) {
        _engineState.value = state
    }

    private fun ensureThread() {
        if (cameraThread == null) {
            val thread = HandlerThread("StoryCamera2").apply { start() }
            cameraThread = thread
            cameraHandler = Handler(thread.looper)
        }
    }

    private fun postCamera(block: () -> Unit) {
        cameraHandler?.post(block)
    }

    companion object {
        const val TARGET_VIDEO_BITRATE_BPS = 5_000_000 // 5 Mbps within 4–6 Mbps SDR cap
        const val TARGET_VIDEO_FPS = 30
        const val MAX_VIDEO_DURATION_MS = 60_000L
    }
}
