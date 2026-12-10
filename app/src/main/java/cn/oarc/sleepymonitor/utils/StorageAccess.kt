package cn.oarc.sleepymonitor.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.documentfile.provider.DocumentFile
import cn.oarc.sleepymonitor.ui.i18n.I18n

/**
 * 存储目录写入权限检查。
 *
 * - App 内部目录：始终可写
 * - SAF 自定义目录：检查 DocumentFile.canWrite()
 * - MediaStore 公共目录：需要「所有文件访问」权限才能写 .nomedia
 */
object StorageAccess {

    fun isWritable(context: Context, path: String): Boolean = when {
        path.isBlank() -> hasAllFilesAccess()
        path.startsWith(FileHelper.APP_INTERNAL_VIDEO) ||
            path.startsWith(FileHelper.APP_INTERNAL_AUDIO) -> true
        path.startsWith("content:") -> runCatching {
            DocumentFile.fromTreeUri(context, Uri.parse(path))?.canWrite() == true
        }.getOrDefault(false)
        else -> hasAllFilesAccess()
    }

    fun hasAllFilesAccess(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && Environment.isExternalStorageManager()

    /**
     * 尝试申请写入权限。
     * @return true 表示已打开系统授权页；false 表示需要用户重新选择 SAF 目录。
     */
    fun requestWriteAccess(context: Context, path: String): Boolean {
        if (path.startsWith("content:")) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
            true
        }.getOrDefault(false)
    }

    fun hintFor(path: String): String =
        if (path.startsWith("content:")) {
            I18n.t("该目录没有写入权限，请到「存储位置」重新选择并允许写入")
        } else {
            I18n.t("需要「所有文件访问」权限才能在该目录写入 .nomedia")
        }
}