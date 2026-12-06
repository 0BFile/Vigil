package cn.oarc.sleepymonitor.ui.preview

import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.oarc.sleepymonitor.ui.i18n.I18n
import cn.oarc.sleepymonitor.utils.MonitorArea

/**
 * 「监测画面范围」次级页面。
 *
 * 只显示相机画面与框选控件，不包含录制预览页的录制/监测/面板等界面。
 */
@Composable
internal fun MonitorAreaPage(
    previewView: PreviewView,
    cameraGranted: Boolean,
    cameraDisabled: Boolean,
    isPortrait: Boolean,
    initialArea: MonitorArea,
    onRequestPermissions: () -> Unit,
    onBack: () -> Unit,
    onConfirm: (MonitorArea) -> Unit,
) {
    var area by remember { mutableStateOf(initialArea) }
    val editable = cameraGranted && !cameraDisabled

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = I18n.t("监测画面范围"),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                modifier = Modifier.weight(1f),
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            PreviewArea(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                cameraGranted = cameraGranted,
                cameraDisabled = cameraDisabled,
                previewView = previewView,
                onRequest = onRequestPermissions,
                isPortrait = isPortrait,
                overlay = {
                    MonitorAreaEditor(
                        area = area,
                        onAreaChange = { area = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                },
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = { area = MonitorArea.Full },
                enabled = editable,
            ) {
                Text(I18n.t("恢复默认"))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    onConfirm(MonitorArea.normalized(area.left, area.top, area.right, area.bottom))
                },
                enabled = editable,
            ) {
                Text(I18n.t("确定"))
            }
        }
    }
}