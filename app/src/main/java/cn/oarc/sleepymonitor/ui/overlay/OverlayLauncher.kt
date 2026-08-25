package cn.oarc.sleepymonitor.ui.overlay

import android.content.Context
import android.content.Intent

object OverlayLauncher {

    fun launch(context: Context) {
        context.startActivity(
            Intent(context, OverlayActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
