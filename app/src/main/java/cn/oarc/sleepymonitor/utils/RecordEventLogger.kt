package cn.oarc.sleepymonitor.utils

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RecordEventLogger {

    private var file: File? = null
    private var startMs = 0L

    fun start(context: Context) {
        runCatching {
            val dir = File(context.getExternalFilesDir(null), "Data/record").apply { mkdirs() }
            val f = File(dir, "rec_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".txt")
            startMs = System.currentTimeMillis()
            f.appendText("START " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(startMs)) + "\n")
            file = f
        }
    }

    fun event(context: Context, line: String) {
        runCatching {
            file?.appendText("EVENT $line\n")
        }
    }

    fun end(context: Context) {
        val f = file ?: return
        file = null
        runCatching {
            val now = System.currentTimeMillis()
            f.appendText("END " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(now)) + " DURATION_MS ${now - startMs}\n")
        }
    }
}
