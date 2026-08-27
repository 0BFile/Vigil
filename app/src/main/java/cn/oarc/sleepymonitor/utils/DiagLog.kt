package cn.oarc.sleepymonitor.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagLog {

    private const val SUB_DIR = "diag"
    private const val RETENTION_MS = 7L * 24 * 60 * 60 * 1000
    private const val PARSE_MAX_BYTES = 256L * 1024
    private const val PARSE_DIR = "Data/diag"
    private val lock = Any()
    private val parseLock = Any()
    private val parseExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()
    private var file: File? = null

    @Volatile
    var enabled: Boolean = true

    fun recordParse(context: Context, fileName: String, dropped: Int, torn: Int, invalid: Int, problems: List<Int>) {
        if (!enabled) return
        parseExecutor.execute {
            synchronized(parseLock) {
                runCatching {
                    val dir = File(context.applicationContext.filesDir, PARSE_DIR).apply { mkdirs() }
                    val f = File(dir, "record_parse.log")
                    if (f.length() > PARSE_MAX_BYTES) {
                        File(dir, "record_parse.log.1").apply { delete() }
                        f.renameTo(File(dir, "record_parse.log.1"))
                    }
                    val line = buildString {
                        append("record_parse file=").append(fileName)
                        append(" dropped=").append(dropped)
                        append("(torn=").append(torn).append(", invalid=").append(invalid).append(')')
                        if (problems.isNotEmpty()) append(" lines=").append(problems.joinToString(","))
                        append('\n')
                    }
                    f.appendText(line)
                }
            }
        }
    }

    fun log(context: Context, tag: String, message: String, error: Throwable? = null) {
        android.util.Log.e(tag, message, error)
        if (!enabled) return
        val f = sessionFile(context) ?: return
        synchronized(lock) {
            runCatching {
                val ts = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
                f.appendText(
                    buildString {
                        append(ts).append(' ').append(tag).append("  ").append(message)
                        if (error != null) {
                            append('\n').append(android.util.Log.getStackTraceString(error))
                        }
                        append('\n')
                    },
                )
            }
        }
    }

    private fun sessionFile(context: Context): File? {
        file?.let { return it }
        return runCatching {
            val base = context.externalCacheDir ?: return null
            val dir = File(base, SUB_DIR).apply { mkdirs() }
            cleanup(dir)
            val ts = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            File(dir, "diag_$ts.log").apply {
                appendText(
                    "# SleepyMonitor diag session " +
                        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()) +
                        " v" + appVersion(context) + "\n",
                )
            }.also { file = it }
        }.getOrNull()
    }

    private fun cleanup(dir: File) {
        val cutoff = System.currentTimeMillis() - RETENTION_MS
        dir.listFiles { f -> f.isFile && f.name.endsWith(".log") }
            ?.filter { f -> f.lastModified() < cutoff }
            ?.forEach { f -> runCatching { f.delete() } }
    }

    private fun appVersion(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }.getOrDefault("")
}
