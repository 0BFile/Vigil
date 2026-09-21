package cn.oarc.sleepymonitor.ui.biometric

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.os.Bundle
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

class BiometricPromptActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val reqId = intent.getLongExtra(EXTRA_REQ_ID, -1L)
        if (reqId < 0 || !canUseBiometric(this)) {
            completeBiometric(reqId, false)
            finish()
            return
        }

        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    completeBiometric(reqId, true)
                    finish()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    completeBiometric(reqId, false)
                    finish()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(intent.getStringExtra(EXTRA_TITLE) ?: I18n.t("生物识别验证"))
            .setSubtitle(intent.getStringExtra(EXTRA_SUBTITLE))
            .setNegativeButtonText(intent.getStringExtra(EXTRA_NEGATIVE) ?: I18n.t("取消"))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        runCatching { prompt.authenticate(info) }
            .onFailure {
                completeBiometric(reqId, false)
                finish()
            }
    }

    companion object {
        const val EXTRA_REQ_ID = "extra_req_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SUBTITLE = "extra_subtitle"
        const val EXTRA_NEGATIVE = "extra_negative"
    }
}
