package cn.oarc.sleepymonitor.camera

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager as SystemCameraManager
import android.net.Uri
import android.provider.MediaStore
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder as CameraXRecorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt
import java.util.concurrent.Executors

data class CameraItem(
    val cameraId: String,
    val lensFacing: Int,
    val zoomLabel: String?,
)

class CameraManager(private val context: Context) {

    private val providerFuture = ProcessCameraProvider.getInstance(context)
    private var provider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var camera: Camera? = null
    private var lensFacing: Int = CameraSelector.LENS_FACING_BACK
    private var currentCameraId: String? = null
    private var torchOn: Boolean = false

    private var videoCapture: VideoCapture<CameraXRecorder>? = null
    private var activeRecording: Recording? = null

    private val analysisExecutor = Executors.newSingleThreadExecutor()
    private var analysis: ImageAnalysis? = null
    private var frameListener: ImageAnalysis.Analyzer? = null
    private var pendingFrameListener: ImageAnalysis.Analyzer? = null
    private var lastPreviewView: PreviewView? = null
    private var lastLifecycleOwner: LifecycleOwner? = null

    fun setFrameListener(listener: ImageAnalysis.Analyzer?) {
        synchronized(this) {
            if (activeRecording != null) {
                pendingFrameListener = listener
                return
            }
            if (frameListener === listener) return
            frameListener = listener
        }
        val p = provider ?: return
        val v = lastPreviewView ?: return
        val o = lastLifecycleOwner ?: return
        rebind(p, v, o)
    }

    private fun forwardFrame(proxy: ImageProxy) {
        val l = frameListener
        if (l == null) {
            proxy.close()
            return
        }
        runCatching { l.analyze(proxy) }.onFailure { proxy.close() }
    }

    private fun applyPendingListener() {
        val pending = pendingFrameListener ?: return
        pendingFrameListener = null
        if (frameListener !== pending) {
            frameListener = pending
            val p = provider ?: return
            val v = lastPreviewView ?: return
            val o = lastLifecycleOwner ?: return
            rebind(p, v, o)
        }
    }

    var preferredQuality: String = "1080p"

    private val _recordState = MutableStateFlow<RecordState>(RecordState.Idle)
    val recordState: StateFlow<RecordState> = _recordState.asStateFlow()

    fun bindPreview(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        bindInternal(previewView, lifecycleOwner)
    }

    fun bindCameraById(cameraId: String, previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        currentCameraId = cameraId
        bindInternal(previewView, lifecycleOwner)
    }

    fun setTorch(on: Boolean) {
        torchOn = on
        camera?.cameraControl?.enableTorch(on)
    }

    fun release() {
        if (activeRecording != null) {
            stopRecording()
        }
        provider?.unbindAll()
        provider = null
        preview = null
        camera = null
        videoCapture = null
        analysis = null
        frameListener = null
        pendingFrameListener = null
    }

    fun getCameraItems(): List<CameraItem> {
        val result = mutableListOf<CameraItem>()
        try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as SystemCameraManager
            val backCameras = mutableListOf<Pair<String, Float>>()
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                when (chars.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT ->
                        result.add(CameraItem(id, CameraSelector.LENS_FACING_FRONT, null))
                    CameraCharacteristics.LENS_FACING_BACK ->
                        backCameras.add(id to computeEquivFocal(chars))
                    else -> {}
                }
            }
            for ((id, equiv) in backCameras) {
                result.add(CameraItem(id, CameraSelector.LENS_FACING_BACK, formatZoom(equiv / 26.0)))
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun startRecording(request: RecordRequest) {
        val vc = videoCapture
        if (vc == null || provider == null) {
            _recordState.value = RecordState.Failed("相机未就绪")
            return
        }
        if (activeRecording != null) return
        val pending = try {
            val prepared = if (
                request.useMediaStore || request.outputFilePath == null
            ) {
                vc.output.prepareRecording(context, mediaStoreOptions(request))
            } else {
                val dir = java.io.File(request.outputFilePath).apply { mkdirs() }
                vc.output.prepareRecording(
                    context,
                    androidx.camera.video.FileOutputOptions.Builder(
                        java.io.File(dir, "${request.fileName}.mp4"),
                    ).build(),
                )
            }
            prepared.apply {
                if (request.withAudio && hasAudioPermission()) {
                    withAudioEnabled()
                }
            }
        } catch (e: Exception) {
            _recordState.value = RecordState.Failed("无法开始录制: ${e.message}")
            return
        }
        _recordState.value = RecordState.Recording
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> _recordState.value = RecordState.Recording
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    val stats = event.recordingStats
                    val uri = event.outputResults.outputUri
                    if (event.hasError()) {
                        clearPending(uri)
                        _recordState.value =
                            RecordState.Failed("录制失败(${finalizeMessage(event.error)})")
                    } else {
                        clearPending(uri)
                        _recordState.value = RecordState.Finished(
                            uri = uri,
                            durationMs = stats.recordedDurationNanos / 1_000_000,
                            bytes = stats.numBytesRecorded,
                        )
                    }
                    applyPendingListener()
                }
                else -> {}
            }
        }
    }

    fun stopRecording() {
        activeRecording?.stop()
    }

    private fun mediaStoreOptions(request: RecordRequest): MediaStoreOutputOptions {
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "${request.fileName}.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, request.relativeDir)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        return MediaStoreOutputOptions.Builder(context.contentResolver, collection)
            .setContentValues(values)
            .build()
    }

    private fun clearPending(uri: Uri?) {
        if (uri == null) return
        runCatching {
            context.contentResolver.update(
                uri,
                ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) },
                null,
                null,
            )
        }
    }

    private fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun finalizeMessage(error: Int): String = when (error) {
        VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA -> "无有效数据(录制过短)"
        VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE -> "存储空间不足"
        VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED -> "达到文件大小上限"
        VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE -> "相机源被中断"
        VideoRecordEvent.Finalize.ERROR_INVALID_OUTPUT_OPTIONS -> "输出参数无效"
        VideoRecordEvent.Finalize.ERROR_ENCODING_FAILED -> "编码失败"
        else -> "未知错误"
    }

    private fun bindInternal(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        lastPreviewView = previewView
        lastLifecycleOwner = lifecycleOwner
        val current = provider
        if (current != null) {
            rebind(current, previewView, lifecycleOwner)
            return
        }
        providerFuture.addListener({
            provider = providerFuture.get().also { rebind(it, previewView, lifecycleOwner) }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun rebind(p: ProcessCameraProvider, previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        if (activeRecording != null) return
        p.unbindAll()
        val rotation = previewView.display?.rotation
            ?: android.view.Surface.ROTATION_0
        preview = Preview.Builder()
            .setTargetRotation(rotation)
            .build()
            .also { it.setSurfaceProvider(previewView.surfaceProvider) }
        val recorder = CameraXRecorder.Builder()
            .setExecutor(ContextCompat.getMainExecutor(context))
            .setQualitySelector(
                QualitySelector.from(
                    mapQuality(preferredQuality),
                    FallbackStrategy.higherQualityOrLowerThan(Quality.SD),
                ),
            )
            .build()
        videoCapture = VideoCapture.withOutput(recorder)
        analysis = ImageAnalysis.Builder()
            .setTargetRotation(rotation)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { it.setAnalyzer(analysisExecutor, ::forwardFrame) }
        try {
            camera = p.bindToLifecycle(
                lifecycleOwner,
                buildSelector(),
                preview,
                videoCapture,
                analysis,
            )
            if (torchOn) camera?.cameraControl?.enableTorch(true)
        } catch (_: Exception) {
            camera = null
        }
    }

    private fun mapQuality(label: String): Quality = when (label) {
        "480p" -> Quality.SD
        "720p" -> Quality.HD
        "1080p" -> Quality.FHD
        "4k" -> Quality.UHD
        else -> Quality.HIGHEST
    }

    private fun buildSelector(): CameraSelector {
        val id = currentCameraId
        if (id != null) {
            return CameraSelector.Builder()
                .addCameraFilter { cameras ->
                    cameras.filter { cameraInfo -> Camera2CameraInfo.from(cameraInfo).cameraId == id }
                }
                .build()
        }
        return CameraSelector.Builder().requireLensFacing(lensFacing).build()
    }

    private fun computeEquivFocal(chars: CameraCharacteristics): Float {
        val focals = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
        val sensorSize = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val focal = focals?.minOrNull() ?: return 26f
        if (sensorSize == null) return 26f
        val w = sensorSize.width.toDouble()
        val h = sensorSize.height.toDouble()
        val diag = sqrt(w * w + h * h)
        if (diag <= 0.0) return 26f
        return focal * 43.27f / diag.toFloat()
    }

    private fun formatZoom(zoom: Double): String {
        val r = Math.round(zoom * 10) / 10.0
        return if (r % 1.0 == 0.0) "${r.toLong()}x" else "${r}x"
    }
}
