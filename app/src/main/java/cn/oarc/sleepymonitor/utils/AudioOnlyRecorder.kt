package cn.oarc.sleepymonitor.utils

import android.content.ContentValues
import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.provider.MediaStore
import cn.oarc.sleepymonitor.utils.FileHelper.APP_INTERNAL_AUDIO
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AudioOnlyRecorder {

    private var recorder: MediaRecorder? = null
    private var tempFile: File? = null

    val isActive: Boolean get() = recorder != null

    fun start(context: Context, sampleRate: Int = 44_100): Boolean {
        if (recorder != null) return false
        return runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(128_000)
            mr.setAudioSamplingRate(sampleRate.coerceIn(8_000, 192_000))
            val dir = File(context.getExternalFilesDir(null), "audio").apply { mkdirs() }
            val f = File(dir, "aud_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".m4a")
            mr.setOutputFile(f.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            tempFile = f
            true
        }.onFailure {
            recorder = null
            tempFile = null
        }.getOrDefault(false)
    }

    fun stopAndPublish(context: Context, audioSetting: String = "", sessionStamp: String? = null): Long? {
        val mr = recorder ?: return null
        recorder = null
        val f = tempFile
        tempFile = null
        runCatching { mr.stop() }
        mr.release()
        if (f == null || !f.exists()) return null
        val size = f.length()

        when {
            audioSetting == FileHelper.APP_INTERNAL_AUDIO -> {
                val base = java.io.File(context.getExternalFilesDir(null), "record/audio")
                val dir = sessionStamp?.takeIf { it.isNotBlank() }?.let { File(base, it) } ?: base
                dir.mkdirs()
                runCatching {
                    f.copyTo(java.io.File(dir, f.name), overwrite = true)
                    f.delete()
                }
            }
            audioSetting.startsWith("content:") -> {
                FileHelper.publishToTree(context, audioSetting, sessionStamp, f.name, "audio/mp4", f)
                    ?.let { f.delete() }
            }
            else -> {
                val rel = FileHelper.audioRelativeDir(audioSetting).let {
                    if (sessionStamp.isNullOrBlank()) it else "$it/$sessionStamp"
                }
                runCatching {
                    val values = ContentValues().apply {
                        put(MediaStore.Audio.Media.DISPLAY_NAME, f.name)
                        put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                        put(MediaStore.Audio.Media.RELATIVE_PATH, rel)
                        put(MediaStore.Audio.Media.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                        values,
                    ) ?: return@runCatching
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        f.inputStream().copyTo(out)
                    }
                    val done = ContentValues().apply { put(MediaStore.Audio.Media.IS_PENDING, 0) }
                    context.contentResolver.update(uri, done, null, null)
                    f.delete()
                }
            }
        }
        return size
    }
}
