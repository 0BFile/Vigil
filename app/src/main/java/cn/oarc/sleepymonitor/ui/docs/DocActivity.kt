package cn.oarc.sleepymonitor.ui.docs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.webkit.WebView
import android.webkit.WebViewClient
import cn.oarc.sleepymonitor.ui.i18n.I18n

/** 文档查看页：加载 assets 下的 HTML（用户手册 / 隐私政策 / 使用条款）。 */
class DocActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val base = intent.getStringExtra(EXTRA_BASE).orEmpty().ifBlank { "user_manual" }
        val titleZh = intent.getStringExtra(EXTRA_TITLE_ZH).orEmpty()
        val titleEn = intent.getStringExtra(EXTRA_TITLE_EN).orEmpty()
        val isEn = I18n.current().isEn
        val asset = if (isEn) "${base}_en.html" else "$base.html"
        val title = if (isEn) titleEn.ifBlank { titleZh } else titleZh.ifBlank { titleEn }
        setContent {
            MaterialTheme {
                DocScreen(asset = asset, title = title, onBack = { finish() })
            }
        }
    }

    companion object {
        const val EXTRA_BASE = "base"
        const val EXTRA_TITLE_ZH = "title_zh"
        const val EXTRA_TITLE_EN = "title_en"
    }
}

@Composable
private fun DocScreen(
    asset: String,
    title: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = I18n.t("返回"),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = title.ifBlank { I18n.t("帮助文档") },
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
            )
        }
        val webView = remember {
            WebView(context).apply {
                settings.javaScriptEnabled = false
                webViewClient = WebViewClient()
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
            }
        }
        AndroidView(
            factory = { webView },
            update = { it.loadUrl("file:///android_asset/$asset") },
            modifier = Modifier.fillMaxSize(),
        )
        DisposableEffect(Unit) {
            onDispose { webView.destroy() }
        }
        Spacer(Modifier.height(0.dp))
    }
}
