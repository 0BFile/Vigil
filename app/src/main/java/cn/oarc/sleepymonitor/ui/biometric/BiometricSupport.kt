package cn.oarc.sleepymonitor.ui.biometric

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.content.Context
import android.content.Intent
import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CompletableDeferred

fun canUseBiometric(context: Context): Boolean {
    return runCatching {
        BiometricManager.from(context)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS
    }.getOrDefault(false)
}

data class BiometricResult(val reqId: Long, val success: Boolean)

private val pendingResults = ConcurrentHashMap<Long, CompletableDeferred<Boolean>>()
private val nextReqId = AtomicLong(1)

internal fun completeBiometric(reqId: Long, success: Boolean) {
    pendingResults.remove(reqId)?.complete(success)
}

fun startBiometricPrompt(
    context: Context,
    title: String,
    subtitle: String,
    negativeText: String,
): Long {
    val reqId = nextReqId.getAndIncrement()
    pendingResults.putIfAbsent(reqId, CompletableDeferred())
    context.startActivity(
        Intent(context, BiometricPromptActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(BiometricPromptActivity.EXTRA_REQ_ID, reqId)
            .putExtra(BiometricPromptActivity.EXTRA_TITLE, title)
            .putExtra(BiometricPromptActivity.EXTRA_SUBTITLE, subtitle)
            .putExtra(BiometricPromptActivity.EXTRA_NEGATIVE, negativeText),
    )
    return reqId
}

suspend fun awaitBiometric(reqId: Long): Boolean {
    return runCatching {
        pendingResults.getOrPut(reqId) { CompletableDeferred() }.await()
    }.getOrDefault(false)
}

@Composable
fun AppLockOverlay(
    title: String,
    subtitle: String,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101010)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Filled.Lock,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(16.dp))
        Text(title, color = Color.White, fontSize = 18.sp)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = Color.White.copy(alpha = 0.6f), fontSize = 13.sp)
        Spacer(Modifier.height(28.dp))
        Button(onClick = onRetry) {
            Text(I18n.t("重新验证"))
        }
    }
}
