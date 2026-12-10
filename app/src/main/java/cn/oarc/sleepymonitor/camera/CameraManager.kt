package cn.oarc.sleepymonitor.camera

import cn.oarc.sleepymonitor.ui.i18n.I18n
import cn.oarc.sleepymonitor.utils.FileHelper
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
import androidx.camera.core.CameraEffect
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
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.sqrt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

private const val DEFAULT_RECORD_FPS = 30

data class CameraItem(
    val cameraId: String,
    val lensFacing: Int,
    val zoomLabel: String?,
    /** CameraX/Camera2 支持的光学/数码变焦范围，用于后摄多镜头选择 */
    val minZoom: Float = 1f,
    val maxZoom: Float = 1f,
)

class CameraManager(private val context: Context) {

    private val providerFuture = ProcessCameraProvider.getInstance(context)
    private var provider: ProcessCameraProvider? = null
    private var preview: Preview? = null
    private var camera: Camera? = null
    private var lensFacing: Int = CameraSelector.LENS_FACING_BACK
    private var currentCameraId: String? = null
    private var torchOn: Boolean = false
    private var pendingZoomRatio: Float? = null
    var watermarkMode: String = "none"
        private set
    private var overlayEffect: androidx.camera.effects.OverlayEffect? = null
    private val watermarkFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun setWatermarkMode(mode: String) {
        synchronized(this) { watermarkMode = mode }
    }

    private var videoCapture: VideoCapture<CameraXRecorder>? = null
    private var activeRecording: Recording? = null

    private val analysisExecutor = Executors.newSingleThreadExecutor()
    /** 绑定代号：release() 后自增，用于忽略已过期的异步绑定回调 */
    private val bindGeneration = java.util.concurrent.atomic.AtomicInteger(0)
    private var analysis: ImageAnalysis? = null
    private var frameListener: ImageAnalysis.Analyzer? = null
    private var pendingFrameListener: ImageAnalysis.Analyzer? = null
    private var lastPreviewView: PreviewView? = null
    private var lastLifecycleOwner: LifecycleOwner? = null

    fun setFrameListener(listener: ImageAnalysis.Analyzer?) {
        // forwardFrame 动态读取 frameListener，无需 rebind；录制中也即时生效
        synchronized(this) {
            frameListener = listener
            pendingFrameListener = null
        }
    }

    private fun forwardFrame(proxy: ImageProxy) {
        val l = frameListener
        if (l == null) {
            proxy.close()
            return
        }
        runCatching { l.analyze(proxy) }.onFailure { proxy.close() }
    }

    var preferredQuality: String = "1080p"

    /** 监测分析流目标分辨率；"full" 表示不限制 */
    var monitorResolution: String = "full"

    /** 录制抽帧：每 X 个画面录 1 个，值越大帧率越低、存储占用越小。 */
    var recordFrameSkip: Int = 1
        private set

    fun setRecordFrameSkip(skip: Int) {
        // 0 = 不录像，仅侦测（由 MonitorScreen 决定是否启动录像）
        val v = skip.coerceAtLeast(0)
        if (recordFrameSkip == v) return
        recordFrameSkip = v
    }

    /**
     * 当前会话是否按「录制抽帧」降帧。
     * 只有真正录制时才降帧，避免空闲预览被抽帧设置拖到极低帧率。
     */
    @Volatile private var sessionUseRecordFps = false
    /** 当前已绑定会话实际使用的录制抽帧值；用于判断新片段是否需要重建 */
    @Volatile private var sessionFrameSkip = 1

    /** 用户设定的录制帧率范围（设置-画面-帧率范围） */
    private var targetFpsMin: Int = 15
    private var targetFpsMax: Int = DEFAULT_RECORD_FPS

    fun setTargetFpsRange(min: Int, max: Int) {
        val hi = max.coerceIn(1, 60)
        val lo = min.coerceIn(1, hi)
        if (lo == targetFpsMin && hi == targetFpsMax) return
        targetFpsMin = lo
        targetFpsMax = hi
        // 帧率是 VideoCapture 构建参数，需重新绑定才生效（录制中不打断）
        val pv = lastPreviewView ?: return
        val owner = lastLifecycleOwner ?: return
        provider?.let { runCatching { rebind(it, pv, owner) } }
    }

    private fun fpsForSkip(skip: Int): Int =
        (DEFAULT_RECORD_FPS.toFloat() / skip.coerceAtLeast(1))
            .roundToInt()
            .coerceIn(1, DEFAULT_RECORD_FPS)

    /** 当前预览/录制会话的目标帧率（调试页显示预览帧率用） */
    val currentPreviewFps: Int
        get() = if (sessionUseRecordFps && recordFrameSkip > 0) {
            minOf(targetFpsMax, fpsForSkip(recordFrameSkip))
        } else {
            targetFpsMax.coerceIn(1, DEFAULT_RECORD_FPS)
        }

    /** 调用方准备立刻重开录制：Finalize 时跳过「恢复预览帧率」的重绑 */
    @Volatile private var restartPending = false

    fun setRestartPending(v: Boolean) { restartPending = v }

    /** 最近一次录制事件时间：用于识别「状态卡在 Recording 但实际已停止」 */
    @Volatile private var lastRecordEventAt = 0L

    private val _recordState = MutableStateFlow<RecordState>(RecordState.Idle)
    val recordState: StateFlow<RecordState> = _recordState.asStateFlow()

    private val _recordBytes = MutableStateFlow(0L)
    /** 当前录制已写入字节数（用于大小分片判断）。 */
    val recordBytes: StateFlow<Long> = _recordBytes.asStateFlow()

    fun bindPreview(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        bindInternal(previewView, lifecycleOwner)
    }

    fun bindCameraById(cameraId: String, previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        currentCameraId = cameraId
        bindInternal(previewView, lifecycleOwner)
    }

    fun setTorch(on: Boolean) {
        torchOn = on
        runCatching { camera?.cameraControl?.enableTorch(on) }
    }

    /** 后摄镜头切换：设置变焦倍率；尚未绑定时记录下来，绑定完成后自动应用。 */
    fun setZoomRatio(ratio: Float) {
        pendingZoomRatio = ratio.coerceAtLeast(0.1f)
        applyZoomIfPossible()
    }

    private fun applyZoomIfPossible() {
        val ratio = pendingZoomRatio ?: return
        val cam = camera ?: return
        runCatching {
            val state = cam.cameraInfo.zoomState.value
            val r = if (state != null) {
                ratio.coerceIn(state.minZoomRatio, state.maxZoomRatio)
            } else {
                ratio
            }
            cam.cameraControl.setZoomRatio(r)
        }
    }

    fun release() {
        sessionUseRecordFps = false
        sessionFrameSkip = 1
        // 作废尚未回调的异步绑定
        bindGeneration.incrementAndGet()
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
            val backCameras = mutableListOf<Triple<String, Float, Pair<Float, Float>>>()
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                when (chars.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT ->
                        result.add(CameraItem(id, CameraSelector.LENS_FACING_FRONT, null))
                    CameraCharacteristics.LENS_FACING_BACK -> {
                        val range = if (android.os.Build.VERSION.SDK_INT >= 30) {
                            chars.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
                        } else {
                            null
                        }
                        val minZoom = range?.lower ?: 1f
                        val maxZoom = range?.upper
                            ?: (chars.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM) ?: 1f)
                        backCameras.add(Triple(id, computeEquivFocal(chars), minZoom to maxZoom))
                    }
                    else -> {}
                }
            }
            for ((id, equiv, zoom) in backCameras) {
                result.add(
                    CameraItem(
                        cameraId = id,
                        lensFacing = CameraSelector.LENS_FACING_BACK,
                        zoomLabel = formatZoom(equiv / 26.0),
                        minZoom = zoom.first,
                        maxZoom = zoom.second,
                    ),
                )
            }
        } catch (_: Exception) {
        }
        return result
    }

    fun startRecording(request: RecordRequest) {
        if (recordFrameSkip <= 0) return
        // 录制前确保会话帧率与当前抽帧值一致；空闲预览不受影响。
        // 分片续录时 sessionUseRecordFps 可能仍为 true，但抽帧值可能已经切回非触发值，
        // 因此必须比较实际抽帧值，不能只看 sessionUseRecordFps。
        // 录制期间一律使用固定录制帧率（skip=1 -> 30fps，skip=6 -> 5fps），
        // 这样触发时从非触发抽帧切到触发抽帧才能真正升到高帧率。
        val sessionMatches = sessionUseRecordFps && sessionFrameSkip == recordFrameSkip
        if (!sessionMatches) {
            val pv = lastPreviewView
            val owner = lastLifecycleOwner
            val p = provider
            if (pv != null && owner != null && p != null) {
                sessionUseRecordFps = true
                runCatching { rebind(p, pv, owner) }
            }
        }
        val vc = videoCapture
        if (vc == null || provider == null) {
            _recordState.value = RecordState.Failed(I18n.t("相机未就绪"))
            return
        }
        if (activeRecording != null) return
        _recordBytes.value = 0L
        val pending = try {
            val prepared = if (request.treeUri != null) {
                val tdir = java.io.File(context.getExternalFilesDir(null), "record/video/tmp").apply { mkdirs() }
                vc.output.prepareRecording(
                    context,
                    androidx.camera.video.FileOutputOptions.Builder(
                        java.io.File(tdir, "${request.fileName}.mp4"),
                    ).build(),
                )
            } else if (request.useMediaStore || request.outputFilePath == null) {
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
            _recordState.value = RecordState.Failed(I18n.t("无法开始录制: ") + "${e.message}")
            return
        }
        lastRecordEventAt = System.currentTimeMillis()
        _recordState.value = RecordState.Recording
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> {
                    lastRecordEventAt = System.currentTimeMillis()
                    _recordState.value = RecordState.Recording
                }
                is VideoRecordEvent.Status -> {
                    lastRecordEventAt = System.currentTimeMillis()
                    _recordBytes.value = event.recordingStats.numBytesRecorded
                }
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    // 录制结束恢复空闲预览帧率
                    if (sessionUseRecordFps) {
                        sessionUseRecordFps = false
                        if (restartPending) {
                            // 即将以新的抽帧重新开始，跳过这次中间重绑，减少画面空窗
                            restartPending = false
                        } else {
                            val pv = lastPreviewView
                            val owner = lastLifecycleOwner
                            val p = provider
                            if (pv != null && owner != null && p != null) {
                                runCatching { rebind(p, pv, owner) }
                            }
                        }
                    }
                    val stats = event.recordingStats
                    val uri = event.outputResults.outputUri
                    if (event.hasError()) {
                        clearPending(uri)
                        _recordState.value =
                            RecordState.Failed(I18n.t("录制失败") + "(" + finalizeMessage(event.error) + ")")
                    } else {
                        clearPending(uri)
                        val published = publishIfTree(request, uri)
                        _recordState.value = RecordState.Finished(
                            uri = published ?: uri,
                            durationMs = stats.recordedDurationNanos / 1_000_000,
                            bytes = stats.numBytesRecorded,
                        )
                    }
                }
                else -> {}
            }
        }
    }

    private fun publishIfTree(request: RecordRequest, uri: Uri?): Uri? {
        val tree = request.treeUri ?: return null
        val src = uri?.path?.let { java.io.File(it) } ?: return null
        if (!src.exists()) return null
        val out = FileHelper.publishToTree(
            context,
            tree,
            request.sessionStamp,
            "${request.fileName}.mp4",
            "video/mp4",
            src,
        )
        if (out != null) src.delete()
        return out
    }

    fun stopRecording() {
        val pending = activeRecording
        activeRecording = null
        pending?.stop()
        // 主动停止后立即退出「录制中」，不依赖 Finalize 回调是否送达
        if (_recordState.value is RecordState.Recording) {
            _recordState.value = RecordState.Idle
        }
    }

    /**
     * 校准录制状态：从桌面/后台返回时调用。
     * 若状态仍是 Recording，但底层录制对象已不存在，或长时间没有收到任何录制事件，
     * 则判定为已停止，避免界面一直显示「录制中」而实际没有在录。
     */
    fun reconcileRecordState() {
        if (_recordState.value !is RecordState.Recording) return
        val now = System.currentTimeMillis()
        val orphan = activeRecording == null
        val stale = lastRecordEventAt > 0 && now - lastRecordEventAt > 6000L
        if (orphan || stale) {
            activeRecording = null
            _recordState.value = RecordState.Idle
        }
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
        VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA -> I18n.t("无有效数据(录制过短)")
        VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE -> I18n.t("存储空间不足")
        VideoRecordEvent.Finalize.ERROR_FILE_SIZE_LIMIT_REACHED -> I18n.t("达到文件大小上限")
        VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE -> I18n.t("相机源被中断")
        VideoRecordEvent.Finalize.ERROR_INVALID_OUTPUT_OPTIONS -> I18n.t("输出参数无效")
        VideoRecordEvent.Finalize.ERROR_ENCODING_FAILED -> I18n.t("编码失败")
        else -> I18n.t("未知错误")
    }

    private fun bindInternal(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
        lastPreviewView = previewView
        lastLifecycleOwner = lifecycleOwner
        val current = provider
        if (current != null) {
            rebind(current, previewView, lifecycleOwner)
            return
        }
        val generation = bindGeneration.get()
        providerFuture.addListener({
            // release() 已发生：不要再把相机拉起来，否则设置/历史页会继续占用相机
            if (bindGeneration.get() != generation) return@addListener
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
        val captureBuilder = VideoCapture.Builder(recorder)
        // 抽帧只在录制会话中生效；空闲预览保持用户设定帧率（默认 30fps）
        // 录制中直接使用「固定帧率」：抽帧 6 -> 5fps、抽帧 1 -> 30fps，
        // 不再被「帧率范围」的下限拉回去
        val fpsRange: android.util.Range<Int>? = if (sessionUseRecordFps) {
            val fixed = minOf(targetFpsMax, fpsForSkip(recordFrameSkip))
                .coerceIn(1, DEFAULT_RECORD_FPS)
            android.util.Range(fixed, fixed)
        } else {
            val maxFps = targetFpsMax.coerceIn(1, DEFAULT_RECORD_FPS)
            val minFps = minOf(targetFpsMin, maxFps).coerceIn(1, maxFps)
            if (minFps == DEFAULT_RECORD_FPS && maxFps == DEFAULT_RECORD_FPS) {
                null
            } else {
                android.util.Range(minFps, maxFps)
            }
        }
        if (fpsRange != null) {
            // 个别机型不支持某些区间：设置失败时退回不限制，避免整个绑定失败导致黑屏
            android.util.Log.i(
                "SM_FPS",
                "target fps=${fpsRange.lower}..${fpsRange.upper} (skip=$recordFrameSkip, recording=$sessionUseRecordFps)",
            )
            runCatching {
                captureBuilder.setTargetFrameRate(fpsRange)
            }.onFailure { android.util.Log.w("SM_FPS", "setTargetFrameRate failed", it) }
        } else {
            android.util.Log.i("SM_FPS", "target fps=default 30 (no constraint)")
        }
        videoCapture = captureBuilder.build()
        val analysisBuilder = ImageAnalysis.Builder()
            .setTargetRotation(rotation)
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        monitorResolutionSize()?.let { size ->
            runCatching { analysisBuilder.setTargetResolution(size) }
                .onFailure { android.util.Log.w("SM_ANALYSIS", "setTargetResolution failed", it) }
        }
        analysis = analysisBuilder
            .build()
            .also { it.setAnalyzer(analysisExecutor, ::forwardFrame) }
        try {
            if (watermarkMode != "none") {
                val effect = androidx.camera.effects.OverlayEffect(
                    CameraEffect.PREVIEW or CameraEffect.VIDEO_CAPTURE,
                    0,
                    android.os.Handler(android.os.Looper.getMainLooper()),
                    androidx.core.util.Consumer { },
                )
                effect.setOnDrawListener { frame ->
                    drawWatermark(frame.overlayCanvas)
                    true
                }
                overlayEffect = effect
                val group = androidx.camera.core.UseCaseGroup.Builder()
                    .addUseCase(preview!!)
                    .addUseCase(videoCapture!!)
                    .addUseCase(analysis!!)
                    .addEffect(effect)
                    .build()
                camera = p.bindToLifecycle(lifecycleOwner, buildSelector(), group)
            } else {
                overlayEffect = null
                camera = p.bindToLifecycle(
                    lifecycleOwner,
                    buildSelector(),
                    preview,
                    videoCapture,
                    analysis,
                )
            }
            sessionFrameSkip = if (sessionUseRecordFps) recordFrameSkip else 1
            if (torchOn) camera?.cameraControl?.enableTorch(true)
            applyZoomIfPossible()
        } catch (_: Exception) {
            camera = null
        }
    }

    private fun drawWatermark(canvas: android.graphics.Canvas) {
        val mode = watermarkMode
        if (mode == "none") return
        val w = canvas.width
        val h = canvas.height
        if (w <= 0 || h <= 0) return
        canvas.drawColor(android.graphics.Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        val text = watermarkFormat.format(Date())
        val size = (h * 0.035f).coerceAtLeast(18f)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val tw = paint.measureText(text)
        val pad = size * 0.5f
        val x = pad
        val baseline = h - pad
        val bg = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        when (mode) {
            "outside_white" -> {
                bg.color = android.graphics.Color.WHITE
                canvas.drawRect(x - pad, baseline - size, x + tw + pad, baseline + pad * 0.6f, bg)
                paint.color = android.graphics.Color.BLACK
                canvas.drawText(text, x, baseline, paint)
            }
            "outside_black" -> {
                bg.color = android.graphics.Color.BLACK
                canvas.drawRect(x - pad, baseline - size, x + tw + pad, baseline + pad * 0.6f, bg)
                paint.color = android.graphics.Color.WHITE
                canvas.drawText(text, x, baseline, paint)
            }
            else -> {
                paint.color = android.graphics.Color.WHITE
                paint.setShadowLayer((size * 0.15f).coerceAtLeast(2f), 0f, 0f, android.graphics.Color.BLACK)
                canvas.drawText(text, x, baseline, paint)
            }
        }
    }

    private fun monitorResolutionSize(): android.util.Size? {
        if (monitorResolution == "full" || monitorResolution.isBlank()) return null
        val parts = monitorResolution.split('*')
        if (parts.size != 2) return null
        val w = parts[0].toIntOrNull() ?: return null
        val h = parts[1].toIntOrNull() ?: return null
        if (w <= 0 || h <= 0) return null
        return android.util.Size(w, h)
    }

    private fun mapQuality(label: String): Quality = when (label) {        "640*480", "480p" -> Quality.SD
        "1280*960", "720p" -> Quality.HD
        "1920*1440", "1080p" -> Quality.FHD
        "2560*1920", "2k" -> Quality.UHD
        "3840*2880", "4k" -> Quality.HIGHEST
        else -> Quality.FHD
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
