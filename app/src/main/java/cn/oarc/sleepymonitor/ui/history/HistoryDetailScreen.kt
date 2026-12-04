package cn.oarc.sleepymonitor.ui.history

import cn.oarc.sleepymonitor.ui.i18n.I18n
import android.content.ContentUris
import android.content.Intent
import android.content.res.Configuration
import android.provider.MediaStore
import android.widget.Toast
import android.widget.VideoView
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HistoryDetailScreen(
    itemId: Long,
    onBack: () -> Unit,
) {
    val item = remember(itemId) { HistoryRepository.snapshot().firstOrNull { it.id == itemId } }
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
    val context = androidx.compose.ui.platform.LocalContext.current

    var positionFraction by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(false) }
    var muted by remember { mutableStateOf(false) }
    var speedIndex by remember { mutableIntStateOf(0) }
    var fullscreen by remember { mutableStateOf(false) }
    val speeds = listOf("1.0x", "1.5x", "2.0x", "0.5x")

    val isVideoRecord = (item?.videoId ?: -1L) > 0
    val videoUri = remember(isVideoRecord, item?.videoId) {
        if (isVideoRecord) {
            ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, item!!.videoId)
        } else {
            null
        }
    }
    val videoView = remember { VideoView(context) }
    var prepared by remember { mutableStateOf(false) }

    LaunchedEffect(videoUri) {
        prepared = false
        if (videoUri != null) {
            videoView.setOnPreparedListener { mp ->
                prepared = true
                mp.isLooping = false
            }
            videoView.setOnCompletionListener { playing = false }
            videoView.setVideoURI(videoUri)
        }
    }
    LaunchedEffect(playing, prepared) {
        if (!prepared) return@LaunchedEffect
        if (playing) videoView.start() else videoView.pause()
    }
    LaunchedEffect(playing, prepared) {
        while (playing && prepared && videoView.duration > 0) {
            positionFraction = videoView.currentPosition.toFloat() / videoView.duration.toFloat()
            delay(300)
        }
    }
    // 全屏时返回键先退出全屏
    androidx.activity.compose.BackHandler(enabled = fullscreen) { fullscreen = false }

    // 判断视频是否为横向（宽 > 高），决定全屏时是否切到横屏播放
    val videoLandscape by androidx.compose.runtime.produceState(
        initialValue = false,
        key1 = videoUri,
    ) {
        value = if (videoUri == null) false else kotlinx.coroutines.withContext(
            kotlinx.coroutines.Dispatchers.IO,
        ) {
            runCatching {
                val mmr = android.media.MediaMetadataRetriever()
                mmr.setDataSource(context, videoUri)
                val w = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                val h = mmr.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
                mmr.release()
                w > h
            }.getOrDefault(false)
        }
    }
    // 全屏：横向视频转横屏播放；退出全屏回到竖屏，并处理系统栏
    LaunchedEffect(fullscreen, videoLandscape) {
        val act = context as? android.app.Activity ?: return@LaunchedEffect
        act.requestedOrientation = when {
            // 退出全屏后回到跟随重力的方向（历史页不锁定）
            !fullscreen -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            videoLandscape -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            else -> android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        val insets = androidx.core.view.WindowCompat.getInsetsController(act.window, act.window.decorView)
        if (fullscreen) {
            insets.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        } else {
            insets.show(androidx.core.view.WindowInsetsCompat.Type.statusBars())
        }
    }

    val onShareItem: () -> Unit = {
        val uri = videoUri
        if (uri == null) {
            Toast.makeText(context, I18n.t("无视频文件可分享"), Toast.LENGTH_SHORT).show()
        } else {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "video/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(send, I18n.t("分享记录")))
            }
        }
    }

    val detailScope = androidx.compose.runtime.rememberCoroutineScope()
    val detailStrings = cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current
    val onDeleteItem: () -> Unit = {
        val it = item
        if (it != null) {
            detailScope.launch {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    HistoryRepository.delete(context, it)
                }
                Toast.makeText(context, detailStrings.deleted, Toast.LENGTH_SHORT).show()
                onBack()
            }
        }
    }

    if (item == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
        ) {
            TopMenu(onBack = onBack)
        }
        return
    }

    val duration = item.durationSec.coerceAtLeast(1)

    fun fmt(sec: Int): String =
        String.format(java.util.Locale.US, "%02d:%02d", sec / 60, sec % 60)

    fun seekTo(sec: Int) {
        positionFraction = (sec.toFloat() / duration).coerceIn(0f, 1f)
        if (prepared) videoView.seekTo(sec * 1000)
    }
    fun seekBy(deltaSec: Int) {
        val target = ((positionFraction * duration).toInt() + deltaSec).coerceIn(0, duration)
        seekTo(target)
    }

    val videoBox: @Composable (Modifier) -> Unit = { m ->
        // 视频「当时时间」：录制起点 + 当前播放位置
        val currentSec = (positionFraction * duration).toInt()
        val wallClock = remember(currentSec, item.startEpochSec) {
            if (item.startEpochSec > 0) {
                java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
                    .format(java.util.Date((item.startEpochSec + currentSec) * 1000L))
            } else {
                fmt(currentSec)
            }
        }
        // 文件帧率：优先用「总帧数 / 时长」，退化到元数据中的采集帧率
        val videoFps by androidx.compose.runtime.produceState(initialValue = 0f, key1 = videoUri) {
            value = if (videoUri == null) 0f else kotlinx.coroutines.withContext(
                kotlinx.coroutines.Dispatchers.IO,
            ) {
                runCatching {
                    val mmr = android.media.MediaMetadataRetriever()
                    mmr.setDataSource(context, videoUri)
                    val frames = mmr.extractMetadata(
                        android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT,
                    )?.toLongOrNull() ?: 0L
                    val durMs = mmr.extractMetadata(
                        android.media.MediaMetadataRetriever.METADATA_KEY_DURATION,
                    )?.toLongOrNull() ?: 0L
                    val capture = mmr.extractMetadata(
                        android.media.MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE,
                    )?.toFloatOrNull() ?: 0f
                    mmr.release()
                    when {
                        frames > 0L && durMs > 0L -> frames * 1000f / durMs
                        capture > 0f -> capture
                        else -> 0f
                    }
                }.getOrDefault(0f)
            }
        }

        Box(
            modifier = m
                .animateContentSize(animationSpec = androidx.compose.animation.core.tween(220))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (videoUri == null) {
                Text(cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current.noVideoFile, color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { videoView },
                )
            }
            // 左上角：视频当时时间；同一行最右侧：当时视频帧率
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = wallClock,
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Text(
                    text = if (videoFps > 0f) String.format(java.util.Locale.US, "%.0f fps", videoFps) else "-- fps",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            // 全屏时控件被隐藏，这里提供退出入口
            if (fullscreen) {
                IconButton(
                    onClick = { fullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Icon(
                        Icons.Filled.FullscreenExit,
                        contentDescription = I18n.t("退出全屏"),
                        tint = Color.White,
                    )
                }
            }
        }
    }
    val timeLocationRow: @Composable (Modifier) -> Unit = { m ->
        Row(
            modifier = m.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(item.startText, color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp)
            Text(item.location, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
    }
    val seekRow: @Composable (Modifier) -> Unit = { m ->
        Row(
            modifier = m.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                fmt((positionFraction * duration).toInt()),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
            )
            Spacer(Modifier.width(8.dp))
            SegmentSeekBar(
                positionFraction = positionFraction,
                durationSec = duration,
                onSeek = { f -> seekTo((f * duration).toInt()) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                fmt(duration),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
    }
    val controls: @Composable (Modifier) -> Unit = { m ->
        ControlsRow(
            modifier = m,
            playing = playing,
            muted = muted,
            speed = speeds[speedIndex],
            fullscreen = fullscreen,
            onTogglePlay = { playing = !playing },
            onToggleMute = { muted = !muted },
            onCycleSpeed = { speedIndex = (speedIndex + 1) % speeds.size },
            onSeekBack = { seekBy(-5) },
            onSeekForward = { seekBy(5) },
            onToggleFullscreen = { fullscreen = !fullscreen },
        )
    }
    val chips: @Composable (Modifier) -> Unit = { m ->
        // 当前状态：只显示播放点 ±0.5 秒内仍处于有效区间的事件
        val posMs = (positionFraction * duration * 1000f).toLong()
        val nearLabels = item.events
            .filter { e ->
                val startMs = e.startSec * 1000L
                val endMs = (e.endSec ?: e.startSec) * 1000L
                posMs >= startMs - 500L && posMs <= endMs + 500L
            }
            .map { it.label }
            .distinct()
        ChipsRow(modifier = m, labels = nearLabels)
    }
    val eventsSection: @Composable (Modifier) -> Unit = { m ->
        EventsSection(
            modifier = m,
            events = item.events,
            onEventClick = { e ->
                if (videoUri == null) {
                    Toast.makeText(context, detailStrings.cannotJump, Toast.LENGTH_SHORT).show()
                } else {
                    seekTo(e.startSec)
                }
            },
        )
    }

    if (isPortrait) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .then(if (fullscreen) Modifier else Modifier.statusBarsPadding()),
        ) {
            if (!fullscreen) {
                TopMenu(onBack = onBack, onShare = onShareItem, onDelete = onDeleteItem)
                timeLocationRow(Modifier.fillMaxWidth())
            }
            videoBox(
                if (fullscreen) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                },
            )
            seekRow(Modifier.fillMaxWidth())
            if (!fullscreen) {
                controls(Modifier.fillMaxWidth())
                chips(Modifier.padding(horizontal = 12.dp))
                eventsSection(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    } else {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .then(if (fullscreen) Modifier else Modifier.statusBarsPadding()),
        ) {
            Column(modifier = Modifier.weight(if (fullscreen) 1f else 1.2f)) {
                if (!fullscreen) {
                    // 横屏：顶栏放到左侧顶部
                    TopMenu(onBack = onBack, onShare = onShareItem, onDelete = onDeleteItem)
                    timeLocationRow(Modifier.fillMaxWidth())
                }
                videoBox(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
                // 横屏：播放进度条 + 播放控制项放到左侧底部
                seekRow(Modifier.fillMaxWidth())
                if (!fullscreen) {
                    controls(Modifier.fillMaxWidth())
                }
            }
            if (!fullscreen) {
                Column(
                    modifier = Modifier
                        // 右侧区域宽度约为原来的 2/3
                        .weight(0.52f)
                        .fillMaxHeight()
                        .padding(end = 4.dp),
                ) {
                    chips(Modifier.padding(horizontal = 8.dp))
                    eventsSection(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TopMenu(
    onBack: () -> Unit,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        Text(
            cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current.detail,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 20.sp,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { /* 搜索占位 */ }) {
            Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
        if (onShare != null) {
            IconButton(onClick = onShare) {
                Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun ControlsRow(
    modifier: Modifier = Modifier,
    playing: Boolean,
    muted: Boolean,
    speed: String,
    fullscreen: Boolean,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleSpeed: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onToggleFullscreen: () -> Unit,
) {
    Row(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        IconButton(onClick = onSeekBack) {
            Icon(Icons.Filled.FastRewind, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        IconButton(onClick = onTogglePlay) {
            Icon(
                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(30.dp),
            )
        }
        IconButton(onClick = onSeekForward) {
            Icon(Icons.Filled.FastForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        TextButton(onClick = onCycleSpeed) {
            Text(speed, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
        }
        IconButton(onClick = onToggleMute) {
            Icon(
                imageVector = if (muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        IconButton(onClick = onToggleFullscreen) {
            Icon(
                imageVector = if (fullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

/**
 * 历史播放进度条（标准播放器样式）：
 * - 底层：整条圆角轨道（完整进度）
 * - 前景：宽度 = 当前位置的圆角条（当前进度），右端即游标
 */
@Composable
private fun SegmentSeekBar(
    modifier: Modifier = Modifier,
    positionFraction: Float,
    durationSec: Int,
    onSeek: (Float) -> Unit,
) {
    val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
    val accent = MaterialTheme.colorScheme.primary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(durationSec) {
                detectTapGestures { off ->
                    if (size.width > 0) onSeek((off.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(durationSec) {
                detectHorizontalDragGestures { change, _ ->
                    if (size.width > 0) onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val w = size.width
        if (w <= 0f) return@Canvas
        val barH = 10.dp.toPx()
        val cy = size.height / 2f
        val top = cy - barH / 2f
        val radius = CornerRadius(barH / 2f)
        val f = positionFraction.coerceIn(0f, 1f)

        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, top),
            size = Size(w, barH),
            cornerRadius = radius,
        )
        if (f > 0f) {
            drawRoundRect(
                color = accent,
                topLeft = Offset(0f, top),
                size = Size(w * f, barH),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
private fun ChipsRow(modifier: Modifier = Modifier, labels: List<String>) {
    Row(
        modifier = modifier
            .padding(horizontal = 12.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (labels.isEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(I18n.t("无事件"), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
            }
        } else {
            labels.forEach { label ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun EventsSection(
    modifier: Modifier = Modifier,
    events: List<HistoryEvent>,
    onEventClick: (HistoryEvent) -> Unit,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current.events, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = { /* 排序占位 */ }) {
                Icon(
                    Icons.AutoMirrored.Filled.Sort,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = { /* 筛选占位 */ }) {
                Icon(
                    Icons.Filled.FilterAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        LazyColumn {
            if (events.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current.noEvents,
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 14.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                    )
                }
            }
            items(events) { e ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEventClick(e) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(e.label, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp)
                    Text(
                        text = e.endSec?.let { end ->
                            if (end == e.startSec) fmtRange(e.startSec)
                            else "${fmtRange(e.startSec)} - ${fmtRange(end)}"
                        } ?: "--",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

private fun fmtRange(sec: Int): String =
    String.format(java.util.Locale.US, "%02d:%02d", sec / 60, sec % 60)
