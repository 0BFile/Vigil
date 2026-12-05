package cn.oarc.sleepymonitor.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import java.util.Locale
import kotlin.math.abs

object GeoSnapshot {

    fun lastKnown(context: Context): String? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val best: Location? = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { provider ->
            runCatching {
                if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
            }.getOrNull()
        }.maxByOrNull { it.time }
        return best?.let { format(it) }
    }

    /** 统一坐标格式："12.3456 N, 78.9012 E" */
    fun format(l: Location): String {
        val ns = if (l.latitude >= 0) "N" else "S"
        val ew = if (l.longitude >= 0) "E" else "W"
        return "%.4f %s, %.4f %s".format(Locale.US, abs(l.latitude), ns, abs(l.longitude), ew)
    }
}
