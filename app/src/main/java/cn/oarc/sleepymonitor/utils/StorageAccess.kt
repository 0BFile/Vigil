package cn.oarc.sleepymonitor.utils

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import cn.oarc.sleepymonitor.ui.i18n.I18n

/**
 * 存储目录写入权限检查。
 *
 * - App 内部目录：始终可写
 * - SAF 自定义/公共目录：检查 DocumentFile.canWrite()
 * - 默认 MediaStore 路径：不使用「所有文件访问」，无法写 .nomedia，需要改用 SAF 目录
 */
object StorageAccess {

    fun isWritable(context: Context, path: String): Boolean = when {
        path.startsWith(FileHelper.APP_INTERNAL_VIDEO) ||
            path.startsWith(FileHelper.APP_INTERNAL_AUDIO) -> true
        path.startsWith("content:") -> runCatching {
            DocumentFile.fromTreeUri(context, Uri.parse(path))?.canWrite() == true
        }.getOrDefault(false)
        else -> false
    }

    fun hintFor(path: String): String =
        if (path.startsWith("content:")) {
            I18n.t("该目录没有写入权限，请重新选择并允许写入")
        } else {
            I18n.t("系统公共目录无法写入 .nomedia，请使用「新建目录」选择 SAF 目录")
        }
}