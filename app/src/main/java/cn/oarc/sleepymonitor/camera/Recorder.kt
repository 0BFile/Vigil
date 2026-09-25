package cn.oarc.sleepymonitor.camera

import android.net.Uri
import kotlinx.coroutines.flow.StateFlow

sealed interface RecordState {
    data object Idle : RecordState
    data object Recording : RecordState
    data class Finished(val uri: Uri?, val durationMs: Long, val bytes: Long) : RecordState
    data class Failed(val message: String) : RecordState
}

data class RecordRequest(
    val fileName: String,
    val relativeDir: String,
    val withAudio: Boolean,
    val useMediaStore: Boolean = true,
    val outputFilePath: String? = null,
    val treeUri: String? = null,
    val sessionStamp: String? = null,
)

interface Recorder {
    val state: StateFlow<RecordState>
    fun start(request: RecordRequest)
    fun stop()
}

class ManagerRecorder(private val manager: CameraManager) : Recorder {
    override val state: StateFlow<RecordState> = manager.recordState
    override fun start(request: RecordRequest) = manager.startRecording(request)
    override fun stop() = manager.stopRecording()
}
