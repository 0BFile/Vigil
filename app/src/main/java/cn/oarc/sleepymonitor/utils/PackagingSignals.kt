package cn.oarc.sleepymonitor.utils

import android.content.Context
import android.content.pm.PackageManager

object PackagingSignals {

    fun pluginManagementVisible(context: Context): Boolean {
        val appInfo = runCatching { context.applicationInfo }.getOrNull() ?: return false
        if (appInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) return true
        val hasSplits = !appInfo.splitSourceDirs.isNullOrEmpty()
        if (hasSplits) return true
        return runCatching {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName == "com.android.vending"
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getInstallerPackageName(context.packageName) == "com.android.vending"
            }
        }.getOrDefault(false)
    }
}
