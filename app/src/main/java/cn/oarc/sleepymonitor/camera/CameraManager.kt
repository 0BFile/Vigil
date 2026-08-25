package cn.oarc.sleepymonitor.camera

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager as SystemCameraManager
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import kotlin.math.sqrt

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
        provider?.unbindAll()
        provider = null
        preview = null
        camera = null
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

    private fun bindInternal(previewView: PreviewView, lifecycleOwner: LifecycleOwner) {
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
        p.unbindAll()
        preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
        try {
            camera = p.bindToLifecycle(lifecycleOwner, buildSelector(), preview)
            if (torchOn) camera?.cameraControl?.enableTorch(true)
        } catch (_: Exception) {
            camera = null
        }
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
