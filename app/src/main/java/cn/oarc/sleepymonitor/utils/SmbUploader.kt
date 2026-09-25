package cn.oarc.sleepymonitor.utils

import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import java.io.File
import java.util.Properties
import java.util.concurrent.Executors

/** SMB（CIFS）上传：录制分段结束后将文件同步到局域网共享。 */
object SmbUploader {

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "smb-upload").apply { isDaemon = true }
    }

    @Volatile var lastError: String? = null
        private set

    data class Config(
        val url: String,
        val user: String,
        val password: String,
        val domain: String,
    )

    fun enqueue(
        context: Context,
        config: Config,
        source: Uri,
        fileName: String,
        sessionStamp: String? = null,
        onResult: (Boolean) -> Unit = {},
    ) {
        val app = context.applicationContext
        executor.execute {
            val ok = runCatching {
                upload(app, config, source, fileName, sessionStamp)
            }.onFailure { lastError = it.message }.isSuccess
            if (ok) lastError = null
            ContextCompat.getMainExecutor(app).execute { onResult(ok) }
        }
    }

    private fun upload(
        context: Context,
        config: Config,
        source: Uri,
        fileName: String,
        sessionStamp: String?,
    ) {
        val props = Properties()
        props["jcifs.smb.client.responseTimeout"] = "30000"
        props["jcifs.smb.client.soTimeout"] = "35000"
        val base = jcifs.context.BaseContext(jcifs.config.PropertyConfiguration(props))
        val cred = jcifs.smb.NtlmPasswordAuthenticator(
            config.domain.ifBlank { null },
            config.user.ifBlank { null },
            config.password.ifBlank { null },
        )
        val ctx = base.withCredentials(cred)

        val root = config.url.trim().let { if (it.endsWith("/")) it else "$it/" }
        val dirUrl = if (sessionStamp.isNullOrBlank()) root else "$root$sessionStamp/"
        val dir = jcifs.smb.SmbFile(dirUrl, ctx)
        if (!dir.exists()) dir.mkdirs()
        val target = jcifs.smb.SmbFile(dirUrl + fileName, ctx)

        openSource(context, source).use { input ->
            jcifs.smb.SmbFileOutputStream(target).use { out -> input.copyTo(out) }
        }
    }

    private fun openSource(context: Context, source: Uri): java.io.InputStream {
        if (source.scheme == "file") {
            val f = source.path?.let { File(it) }
            if (f != null && f.exists()) return f.inputStream()
        }
        val raw = source.path
        if (source.scheme == null && raw != null) {
            val f = File(raw)
            if (f.exists()) return f.inputStream()
        }
        return context.contentResolver.openInputStream(source)
            ?: throw IllegalStateException("无法读取源文件")
    }
}