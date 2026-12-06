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
import androidx.compose.foundation.layout.safeDrawingPadding
import cn.oarc.sleepymonitor.ui.theme.awayFromCutoutPadding
import cn.oarc.sleepymonitor.ui.theme.PredictiveBackScale
import cn.oarc.sleepymonitor.utils.WindowSnapshot
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HistoryDetailScreen(
    itemId: Long,
    onBack: () -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var loadedItem by remember(itemId) {
        mutableStateOf(HistoryRepository.snapshot().firstOrNull { it.id == itemId })
    }
    LaunchedEffect(itemId) {
        if (loadedItem == null) {
            loadedItem = withContext(Dispatchers.IO) {
                HistoryRepository.load(context).firstOrNull { it.id == itemId }
            }
        }
    }
    val item = loadedItem
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

    // 播放设置
    val settingsRepo = remember { cn.oarc.sleepymonitor.data.SettingsRepository(context.applicationContext) }
    val playback by settingsRepo.settings.collectAsState(
        initial = cn.oarc.sleepymonitor.data.AppSettings(),
    )

    var positionFraction by remember { mutableFloatStateOf(0f) }
    var playing by remember { mutableStateOf(false) }
    var playTick by remember { mutableIntStateOf(0) }
    var muted by remember(playback.defaultMuted) { mutableStateOf(playback.defaultMuted) }
    var fullscreen by remember { mutableStateOf(false) }
    var fullscreenBackdrop by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    fun setFullscreen(on: Boolean) {
        if (on == fullscreen) return
        if (!on) {
            fullscreen = false
            return
        }
        val act = context as? android.app.Activity
        if (act == null) {
            fullscreen = true
            return
        }
        WindowSnapshot.capture(act) { bmp ->
            fullscreenBackdrop = bmp
            fullscreen = true
        }
    }
    // 事件搜索 / 排序 / 筛选
    var searchOpen by remember { mutableStateOf(false) }
    var eventQuery by remember { mutableStateOf("") }
    val speeds = listOf("0.5", "1.0", "1.5", "2.0")
    var speedOverride by remember { mutableStateOf<String?>(null) }
    val speed = speedOverride ?: playback.defaultSpeed.takeIf { it in speeds } ?: "1.0"
    var mediaPlayer by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    // 回调里读取最新设置（设置在页面打开后异步加载完成）
    val loopState = androidx.compose.runtime.rememberUpdatedState(playback.loopPlayback)
    var restoredPosition by remember(item?.id) { mutableStateOf(false) }

    val parts = item?.parts.orEmpty()
    val fallbackVideoId = item?.videoId ?: -1L
    val partUris = remember(item?.id, parts, fallbackVideoId) {
        if (parts.isNotEmpty()) {
            parts.mapNotNull { part ->
                part.uri?.let { android.net.Uri.parse(it) }
                    ?: part.filePath?.let { path ->
                        runCatching {
                            androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                java.io.File(path),
                            )
                        }.getOrNull()
                    }
                    ?: if (part.videoId > 0) {
                        ContentUris.withAppendedId(
                            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                            part.videoId,
                        )
                    } else {
                        null
                    }
            }
        } else if (fallbackVideoId > 0) {
            listOf(ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, fallbackVideoId))
        } else {
            emptyList()
        }
    }
    val partSeconds = remember(item?.id, parts, fallbackVideoId) {
        if (parts.isNotEmpty()) {
            parts.map { it.durationSec.coerceAtLeast(0) }
        } else {
            listOf((item?.durationSec ?: 0).coerceAtLeast(0))
        }
    }
    // 每个分片在会话时间轴上的起点：优先用媒体创建时间，退化到日志中的 SPLIT 时间
    val partStartSecs = remember(item?.id, parts, partSeconds, item?.startEpochSec, item?.splits) {
        val positiveSplits = item?.splits.orEmpty().filter { it.fps > 0 }.map { it.sec }
        val limit = (item?.durationSec ?: 0).coerceAtLeast(0)
        val starts = ArrayList<Int>(partSeconds.size)
        var fallback = 0
        partSeconds.forEachIndexed { i, dur ->
            val part = parts.getOrNull(i)
            val epochStart = if (item != null && item.startEpochSec > 0L && part != null && part.videoId > 0) {
                part.epochSec - item.startEpochSec
            } else {
                null
            }
            val candidate = if (i == 0) {
                epochStart?.toInt()?.takeIf { it in 0..limit } ?: 0
            } else {
                epochStart?.toInt()?.takeIf { it in fallback..limit }
                    ?: positiveSplits.getOrNull(i - 1)
                    ?: fallback
            }
            starts.add(candidate.coerceAtLeast(0))
            fallback = candidate + dur
        }
        starts
    }
    // 总时长按完整会话时间：视频之间的空档由上一段末帧撑住，不压缩总时长
    val duration = maxOf(
        item?.durationSec ?: 1,
        (partStartSecs.lastOrNull() ?: 0) + (partSeconds.lastOrNull() ?: 0),
    ).coerceAtLeast(1)
    var partIndex by remember(item?.id) { mutableIntStateOf(0) }
    var pendingSeekSec by remember(item?.id) { mutableIntStateOf(-1) }
    // 空档冻结：停在上一段末帧，但时间轴继续走到下一段开始
    var frozen by remember(item?.id) { mutableStateOf(false) }
    var gapHold by remember(item?.id) { mutableStateOf(false) }
    var gapUntilSec by remember(item?.id) { mutableIntStateOf(0) }
    // 开头空档：结束时直接开始当前分片，而不是跳到下一片
    var gapLeadsIntoCurrent by remember(item?.id) { mutableStateOf(false) }
    val firstVideoUri = partUris.firstOrNull()
    val currentVideoUri = partUris.getOrNull(partIndex)
    val videoView = remember { VideoView(context) }
    var prepared by remember { mutableStateOf(false) }

    fun partEndSec(i: Int): Int =
        (partStartSecs.getOrElse(i) { 0 } + partSeconds.getOrElse(i) { 0 })
            .coerceIn(0, duration)

    /** 停在 fromPart 的末帧，直到 untilSec（会话时间） */
    fun enterGapHold(fromPart: Int, untilSec: Int, atSec: Int = partEndSec(fromPart)) {
        if (fromPart !in partUris.indices) return
        val end = partEndSec(fromPart)
        frozen = true
        gapHold = true
        gapLeadsIntoCurrent = false
        gapUntilSec = untilSec.coerceIn(end, duration)
        positionFraction = (atSec.coerceIn(end, duration).toFloat() / duration).coerceIn(0f, 1f)
        runCatching { videoView.pause() }
        if (fromPart != partIndex) {
            pendingSeekSec = partSeconds.getOrElse(fromPart) { 0 }
            partIndex = fromPart
        } else if (prepared) {
            // 不使用精确末尾，避免部分机型 seek 到末尾后黑屏
            runCatching { videoView.seekTo(partSeconds.getOrElse(fromPart) { 0 } * 1000) }
        } else {
            pendingSeekSec = partSeconds.getOrElse(fromPart) { 0 }
        }
    }

    fun finishGapHold() {
        gapHold = false
        if (gapLeadsIntoCurrent) {
            gapLeadsIntoCurrent = false
            frozen = false
            pendingSeekSec = 0
            return
        }
        val next = partIndex + 1
        if (next < partUris.size) {
            frozen = false
            pendingSeekSec = 0
            partIndex = next
        } else if (loopState.value) {
            frozen = false
            if (partUris.size <= 1) {
                runCatching { videoView.seekTo(0) }
                pendingSeekSec = -1
            } else {
                pendingSeekSec = 0
                partIndex = 0
            }
            positionFraction = 0f
            playing = true
        } else {
            frozen = false
            playing = false
        }
    }

    LaunchedEffect(currentVideoUri, partIndex) {
        prepared = false
        if (currentVideoUri != null) {
            videoView.setOnPreparedListener { mp ->
                mediaPlayer = mp
                mp.isLooping = false
                runCatching {
                    val v = if (muted) 0f else 1f
                    mp.setVolume(v, v)
                }
                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed.toFloat()) }
                val seek = pendingSeekSec
                if (seek >= 0) {
                    videoView.seekTo(seek * 1000)
                    pendingSeekSec = -1
                }
                prepared = true
            }
            videoView.setOnCompletionListener {
                if (frozen && gapHold) return@setOnCompletionListener
                val end = partEndSec(partIndex)
                val next = partIndex + 1
                if (next < partUris.size) {
                    // 同一次录制的下一个分片：中间有空档则先冻结末帧
                    val nextStart = partStartSecs.getOrNull(next) ?: end
                    if (nextStart > end + 1) {
                        enterGapHold(partIndex, nextStart)
                    } else {
                        frozen = false
                        pendingSeekSec = -1
                        partIndex = next
                    }
                } else if (duration > end + 1) {
                    // 末尾空档：保持最后一帧直到会话结束
                    enterGapHold(partIndex, duration)
                } else if (loopState.value) {
                    if (partUris.size <= 1) {
                        videoView.seekTo(0)
                        positionFraction = 0f
                        playing = true
                        playTick++
                    } else {
                        pendingSeekSec = -1
                        partIndex = 0
                        positionFraction = 0f
                        playing = true
                    }
                } else {
                    playing = false
                }
            }
            videoView.setVideoURI(currentVideoUri)
        }
    }
    // 记忆播放位置：准备完成后恢复（设置可能稍后才加载完）
    LaunchedEffect(prepared, playback.rememberPosition) {
        if (!prepared || !playback.rememberPosition || restoredPosition) return@LaunchedEffect
        val it = item ?: return@LaunchedEffect
        val saved = playbackPositionOf(playback.playbackPositions, it.id)
        if (saved > 0 && saved < duration - 1) {
            positionFraction = (saved.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            val firstStart = partStartSecs.firstOrNull() ?: 0
            if (saved < firstStart) {
                // 第一个视频开始前：冻结第一帧等到视频开始
                frozen = true
                gapHold = true
                gapLeadsIntoCurrent = true
                gapUntilSec = firstStart
                pendingSeekSec = 0
                if (partIndex != 0) partIndex = 0 else if (prepared) videoView.seekTo(0)
            } else {
                val idx = partStartSecs.indexOfLast { it <= saved }.coerceAtLeast(0)
                val start = partStartSecs.getOrElse(idx) { 0 }
                val end = partEndSec(idx)
                val nextStart = partStartSecs.getOrNull(idx + 1) ?: duration
                if (saved > end && saved < nextStart) {
                    enterGapHold(idx, nextStart, saved)
                } else {
                    frozen = false
                    gapHold = false
                    gapLeadsIntoCurrent = false
                    val rel = (saved - start).coerceAtLeast(0)
                    if (idx == partIndex) {
                        videoView.seekTo(rel * 1000)
                    } else {
                        pendingSeekSec = rel
                        partIndex = idx
                    }
                }
            }
        }
        restoredPosition = true
    }
    // 自动播放
    LaunchedEffect(prepared, playback.autoPlay) {
        if (prepared && playback.autoPlay) playing = true
    }
    LaunchedEffect(playing, prepared, frozen, playTick) {
        if (!prepared) return@LaunchedEffect
        if (playing && !frozen) videoView.start() else videoView.pause()
    }
    // 空档期间：画面停在上一段末帧，进度按会话时间继续走到下一段开始
    LaunchedEffect(gapHold, playing, speed) {
        if (!gapHold || !playing) return@LaunchedEffect
        while (gapHold && playing) {
            delay(100)
            val target = gapUntilSec.toFloat()
            val next = positionFraction * duration + 0.1f * speed.toFloat()
            if (next >= target) {
                positionFraction = (target / duration).coerceIn(0f, 1f)
                finishGapHold()
                break
            }
            positionFraction = (next / duration).coerceIn(0f, 1f)
        }
    }
    // 倍速 / 静音即时生效
    LaunchedEffect(speed) {
        mediaPlayer?.let { mp ->
            runCatching {
                mp.playbackParams = mp.playbackParams.setSpeed(speed.toFloat())
                if (!playing) mp.pause()
            }
        }
    }
    LaunchedEffect(muted) {
        mediaPlayer?.let { mp ->
            runCatching {
                val v = if (muted) 0f else 1f
                mp.setVolume(v, v)
            }
        }
    }
    // 记忆播放位置：定时写回
    LaunchedEffect(playing, prepared, playback.rememberPosition) {
        while (playback.rememberPosition && playing && prepared) {
            delay(5000)
            val it = item ?: break
            val global = (positionFraction * duration).toInt().coerceIn(0, duration)
            settingsRepo.savePlaybackPosition(it.id, global)
        }
    }
    DisposableEffect(item?.id) {
        onDispose {
            if (playback.rememberPosition && prepared) {
                val it = item
                if (it != null) {
                    val global = (positionFraction * duration).toInt().coerceIn(0, duration)
                    settingsRepo.savePlaybackPositionAsync(it.id, global)
                }
            }
        }
    }
    LaunchedEffect(playing, prepared, partIndex, frozen) {
        if (frozen) return@LaunchedEffect
        while (playing && prepared) {
            val start = partStartSecs.getOrElse(partIndex) { 0 }
            val global = start + videoView.currentPosition / 1000
            positionFraction = (global.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            delay(300)
        }
    }
    // 判断视频是否为横向（宽 > 高），决定全屏时是否切到横屏播放
    val videoLandscape by androidx.compose.runtime.produceState(
        initialValue = false,
        key1 = firstVideoUri,
    ) {
        value = if (firstVideoUri == null) false else kotlinx.coroutines.withContext(
            kotlinx.coroutines.Dispatchers.IO,
        ) {
            runCatching {
                val mmr = android.media.MediaMetadataRetriever()
                mmr.setDataSource(context, firstVideoUri)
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
            insets.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    val onShareItem: () -> Unit = {
        when {
            partUris.isEmpty() -> {
                Toast.makeText(context, I18n.t("无视频文件可分享"), Toast.LENGTH_SHORT).show()
            }
            partUris.size == 1 -> {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "video/*"
                    putExtra(Intent.EXTRA_STREAM, partUris.first())
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(send, I18n.t("分享记录")))
                }
            }
            else -> {
                val send = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                    type = "video/*"
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(partUris))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(send, I18n.t("分享记录")))
                }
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
                .safeDrawingPadding(),
        ) {
            TopMenu(onBack = onBack)
        }
        return
    }


    fun fmt(sec: Int): String =
        String.format(java.util.Locale.US, "%02d:%02d", sec / 60, sec % 60)

    fun seekTo(sec: Int) {
        val target = sec.coerceIn(0, duration)
        positionFraction = (target.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        if (partUris.isEmpty()) return
        val firstStart = partStartSecs.firstOrNull() ?: 0
        if (target < firstStart) {
            // 开头空档：冻结第一帧等到第一个视频开始
            frozen = true
            gapHold = true
            gapLeadsIntoCurrent = true
            gapUntilSec = firstStart
            pendingSeekSec = 0
            runCatching { videoView.pause() }
            if (partIndex != 0) partIndex = 0 else if (prepared) videoView.seekTo(0)
            return
        }
        val idx = partStartSecs.indexOfLast { it <= target }.coerceAtLeast(0)
        val start = partStartSecs.getOrElse(idx) { 0 }
        val end = partEndSec(idx)
        val nextStart = partStartSecs.getOrNull(idx + 1) ?: duration
        val inGap = target > end && (
            target < nextStart || (idx == partUris.lastIndex && target >= nextStart)
            )
        if (inGap) {
            enterGapHold(idx, nextStart, target)
            return
        }
        frozen = false
        gapHold = false
        gapLeadsIntoCurrent = false
        gapUntilSec = 0
        val rel = (target - start).coerceIn(0, partSeconds.getOrElse(idx) { 0 })
        if (idx == partIndex) {
            if (prepared) videoView.seekTo(rel * 1000) else pendingSeekSec = rel
        } else {
            pendingSeekSec = rel
            partIndex = idx
        }
    }
    fun seekBy(deltaSec: Int) {
        val target = ((positionFraction * duration).toInt() + deltaSec).coerceIn(0, duration)
        seekTo(target)
    }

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
    // 位置随播放进度更新：取当前时间点之前最近的一条记录
    val currentLocation = remember(item.locations, currentSec) {
        item.locations.lastOrNull { it.sec <= currentSec }?.text
            ?: item.locations.firstOrNull()?.text
            ?: item.location
    }
    // 文件帧率：优先用「总帧数 / 时长」，退化到元数据中的采集帧率
    val videoFps by androidx.compose.runtime.produceState(initialValue = 0f, key1 = currentVideoUri) {
        value = if (currentVideoUri == null) 0f else kotlinx.coroutines.withContext(
            kotlinx.coroutines.Dispatchers.IO,
        ) {
            runCatching {
                val mmr = android.media.MediaMetadataRetriever()
                mmr.setDataSource(context, currentVideoUri)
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

    // 日志记录了每段录制的实际目标帧率；抽帧 0 的分片不产生视频，映射时跳过
    val loggedFps = remember(item?.initialFps, item?.splits, partIndex) {
        if (partIndex == 0) item?.initialFps ?: 0
        else item?.splits.orEmpty().filter { it.fps > 0 }.getOrNull(partIndex - 1)?.fps ?: 0
    }
    // 空档期没有写入视频，回放帧率应显示 0，而不是沿用上一段
    val inSkippedSegment = frozen && gapHold
    val displayFps = if (inSkippedSegment) 0f
        else if (loggedFps > 0) loggedFps.toFloat()
        else videoFps

    val videoBox: @Composable (Modifier) -> Unit = { m ->
        Box(
            modifier = m
                .animateContentSize(animationSpec = androidx.compose.animation.core.tween(220))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (partUris.isEmpty()) {
                Text(cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current.noVideoFile, color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { videoView },
                )
            }
            // 全屏时控件被隐藏，这里提供退出入口与基础播放控制
            if (fullscreen) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { seekBy(-playback.seekStepSec) }) {
                        Icon(Icons.Filled.FastRewind, contentDescription = I18n.t("快退"), tint = Color.White)
                    }
                    IconButton(onClick = { playing = !playing }) {
                        Icon(
                            if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }
                    IconButton(onClick = { seekBy(playback.seekStepSec) }) {
                        Icon(Icons.Filled.FastForward, contentDescription = I18n.t("快进"), tint = Color.White)
                    }
                    IconButton(onClick = { muted = !muted }) {
                        Icon(
                            if (muted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            contentDescription = null,
                            tint = Color.White,
                        )
                    }
                }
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
        // 左侧：日期 / 当时时间 / 帧率（各自可关）；右侧：位置
        val leftParts = buildList {
            if (playback.topShowDate) add(item.startText.substringBefore(' '))
            add(wallClock)
            if (playback.topShowFps) {
                add(
                    when {
                        inSkippedSegment -> "(0 fps)"
                        displayFps > 0f ->
                            "(" + String.format(java.util.Locale.US, "%.0f fps", displayFps) + ")"
                        else -> "(-- fps)"
                    },
                )
            }
        }
        Row(
            modifier = m.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = leftParts.joinToString(" "),
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (playback.topShowLocation) {
                Spacer(Modifier.width(12.dp))
                Text(
                    text = currentLocation,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                )
            }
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
                events = if (playback.showEventRangesOnBar) item.events else emptyList(),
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
            speed = "${speed}x",
            fullscreen = fullscreen,
            onTogglePlay = { playing = !playing },
            onToggleMute = { muted = !muted },
            onCycleSpeed = {
                speedOverride = speeds[(speeds.indexOf(speed) + 1).mod(speeds.size)]
            },
            onSeekBack = { seekBy(-playback.seekStepSec) },
            onSeekForward = { seekBy(playback.seekStepSec) },
            onToggleFullscreen = { setFullscreen(!fullscreen) },
        )
    }
    val chips: @Composable (Modifier) -> Unit = { m ->
        // 当前状态：只显示播放点 ±0.5 秒内仍处于有效区间的事件
        val posMs = (positionFraction * duration * 1000f).toLong()
        val nearChips = item.events
            .filter { e ->
                val startMs = e.startSec * 1000L
                val endMs = (e.endSec ?: e.startSec) * 1000L
                posMs >= startMs - 500L && posMs <= endMs + 500L
            }
            .map { it.label to it.type }
            .distinctBy { it.first }
        ChipsRow(modifier = m, chips = nearChips)
    }
    val eventsSection: @Composable (Modifier) -> Unit = { m ->
        EventsSection(
            modifier = m,
            events = item.events,
            splits = item.splits,
            initialFps = item.initialFps,
            durationSec = item.durationSec,
            baseEpochSec = item.startEpochSec,
            timeFormat = playback.eventTimeFormat,
            showDate = playback.eventShowDate,
            showTypeIcon = playback.showEventTypeIcon,
            searchOpen = searchOpen,
            query = eventQuery,
            onQueryChange = { eventQuery = it },
            onExport = {
                detailScope.launch {
                    val start = item.startEpochSec * 1000L
                    val end = (item.startEpochSec + item.durationSec) * 1000L
                    val rows = withContext(Dispatchers.IO) {
                        if (item.startEpochSec > 0) {
                            runCatching {
                                cn.oarc.sleepymonitor.data.db.AppDatabase.get(context)
                                    .triggerEventDao()
                                    .between(start, end)
                            }.getOrDefault(emptyList())
                        } else {
                            emptyList()
                        }
                    }
                    fun csv(v: String): String = "\"" + v.replace("\"", "\"\"") + "\""
                    val sb = StringBuilder("time,type,label,duration_ms,extras\n")
                    if (rows.isNotEmpty()) {
                        rows.forEach { row ->
                            val time = java.text.SimpleDateFormat(
                                "yyyy-MM-dd HH:mm:ss",
                                java.util.Locale.US,
                            ).format(java.util.Date(row.timestamp))
                            sb.append(csv(time)).append(',')
                                .append(csv(row.type)).append(',')
                                .append(csv(row.label)).append(',')
                                .append(row.durMs).append(',')
                                .append(csv(row.extras.orEmpty())).append('\n')
                        }
                    } else {
                        item.events.forEach { e ->
                            sb.append(csv(eventTimeText(item.startEpochSec, e.startSec, playback.eventTimeFormat)))
                                .append(',')
                                .append(csv(e.type)).append(',')
                                .append(csv(e.label)).append(',')
                                .append((e.endSec?.minus(e.startSec) ?: 0) * 1000L).append(',')
                                .append(csv("")).append('\n')
                        }
                    }
                    if (rows.isEmpty() && item.events.isEmpty()) {
                        Toast.makeText(context, I18n.t("暂无事件可导出"), Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val file = withContext(Dispatchers.IO) {
                        val dir = java.io.File(context.cacheDir, "export").apply { mkdirs() }
                        java.io.File(
                            dir,
                            "events_" + java.text.SimpleDateFormat(
                                "yyyyMMdd_HHmmss",
                                java.util.Locale.US,
                            ).format(java.util.Date()) + ".csv",
                        ).also { it.writeBytes(sb.toString().toByteArray()) }
                    }
                    runCatching {
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(android.content.Intent.EXTRA_STREAM, uri)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            android.content.Intent.createChooser(send, I18n.t("导出事件")),
                        )
                    }
                }
            },
            onEventClick = { e ->
                if (partUris.isEmpty()) {
                    Toast.makeText(context, detailStrings.cannotJump, Toast.LENGTH_SHORT).show()
                } else {
                    // 跳转但保持当前播放/暂停状态
                    seekTo(e.startSec)
                }
            },
        )
    }

    if (isPortrait) {
        PredictiveBackScale(
            enabled = fullscreen,
            onBack = { fullscreen = false },
            backdrop = fullscreenBackdrop,
        ) { navModifier ->
        Column(
            modifier = navModifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .then(
                    if (fullscreen) {
                        Modifier.windowInsetsPadding(WindowInsets.displayCutout)
                    } else {
                        Modifier.safeDrawingPadding().awayFromCutoutPadding()
                    },
                ),
        ) {
            if (!fullscreen) {
                TopMenu(
                    onBack = onBack,
                    onShare = onShareItem,
                    onDelete = onDeleteItem,
                    searchOpen = searchOpen,
                    onSearch = {
                        searchOpen = !searchOpen
                        if (!searchOpen) eventQuery = ""
                    },
                )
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
        }
    } else {
        PredictiveBackScale(
            enabled = fullscreen,
            onBack = { fullscreen = false },
            backdrop = fullscreenBackdrop,
        ) { navModifier ->
        Row(
            modifier = navModifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .then(
                    if (fullscreen) {
                        Modifier.windowInsetsPadding(WindowInsets.displayCutout)
                    } else {
                        Modifier.safeDrawingPadding().awayFromCutoutPadding()
                    },
                ),
        ) {
            Column(modifier = Modifier.weight(if (fullscreen) 1f else 1.2f)) {
                if (!fullscreen) {
                    // 横屏：顶栏放到左侧顶部
                    TopMenu(
                    onBack = onBack,
                    onShare = onShareItem,
                    onDelete = onDeleteItem,
                    searchOpen = searchOpen,
                    onSearch = {
                        searchOpen = !searchOpen
                        if (!searchOpen) eventQuery = ""
                    },
                )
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
}

@Composable
private fun TopMenu(
    onBack: () -> Unit,
    onShare: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    searchOpen: Boolean = false,
    onSearch: (() -> Unit)? = null,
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
        IconButton(onClick = { onSearch?.invoke() }) {
            Icon(
                Icons.Filled.Search,
                contentDescription = I18n.t("搜索"),
                tint = if (searchOpen) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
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
    events: List<HistoryEvent> = emptyList(),
    onSeek: (Float) -> Unit,
) {
    val trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)

    // 事件区间换算为 0..1；跳过紧贴首尾边界的区间（时间轴起点/终点不是有效事件）
    val ranges = remember(events, durationSec) {
        val dur = durationSec.coerceAtLeast(1)
        val durF = dur.toFloat()
        events.mapNotNull { e ->
            val startSec = e.startSec
            val endSec = e.endSec ?: e.startSec
            // 系统事件（监测/录制的开始与结束等）不在进度条上展示
            if (e.type == "sys") return@mapNotNull null
            if (startSec <= 0 || endSec >= dur) return@mapNotNull null
            val s = (startSec / durF).coerceIn(0f, 1f)
            val rawEnd = (endSec / durF).coerceIn(0f, 1f)
            val en = if (rawEnd <= s) (s + 0.004f).coerceAtMost(1f) else rawEnd
            Triple(s, en, e.type)
        }
    }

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
        // 事件区间：按类型着色并半透明叠加，重叠处自然混色
        ranges.forEach { (s, e, type) ->
            val x = (s * w).coerceIn(0f, w)
            val endX = (e * w).coerceIn(x, w)
            // 保证最小可见宽度，但不允许越过轨道右端
            val segW = (endX - x).coerceAtLeast(barH).coerceAtMost(w - x)
            if (segW <= 0f) return@forEach
            drawRoundRect(
                color = eventTypeColor(type).copy(alpha = 0.55f),
                topLeft = Offset(x, top),
                size = Size(segW, barH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(minOf(segW, barH) / 2f),
            )
        }
        // 已播放进度：白色 + Difference，叠在轨道上时使其下方区域反色
        if (f > 0f) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(0f, top),
                size = Size(w * f, barH),
                cornerRadius = radius,
                blendMode = androidx.compose.ui.graphics.BlendMode.Difference,
            )
        }
    }
}

@Composable
private fun ChipsRow(modifier: Modifier = Modifier, chips: List<Pair<String, String>>) {
    Row(
        modifier = modifier
            .padding(horizontal = 12.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (chips.isEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(I18n.t("无事件"), color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp)
            }
        } else {
            chips.forEach { (label, type) ->
                // 胶囊背景使用该类型的事件图标色；文字按 WCAG 对比度取更清晰的黑/白
                val bg = eventTypeColor(type)
                val fg = if (contrastRatio(bg, Color.Black) >= contrastRatio(bg, Color.White)) {
                    Color.Black
                } else {
                    Color.White
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(label, color = fg, fontSize = 13.sp)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun EventsSection(
    modifier: Modifier = Modifier,
    events: List<HistoryEvent>,
    splits: List<HistorySplit>,
    initialFps: Int,
    durationSec: Int,
    baseEpochSec: Long,
    timeFormat: String,
    showDate: Boolean,
    showTypeIcon: Boolean,
    searchOpen: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onExport: () -> Unit,
    onEventClick: (HistoryEvent) -> Unit,
) {
    var sortMode by remember { mutableStateOf(EventSort.TimeAsc) }
    var sortMenu by remember { mutableStateOf(false) }
    var filterMenu by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf(emptySet<String>()) }

    val types = remember(events) { events.map { it.type }.distinct().sorted() }
    val splitEvents = remember(splits, initialFps, durationSec) {
        if (splits.isEmpty()) return@remember emptyList()
        val starts = ArrayList<Int>(splits.size + 1)
        val fpsList = ArrayList<Int>(splits.size + 1)
        starts.add(0)
        fpsList.add(initialFps)
        splits.forEach { split ->
            starts.add(split.sec)
            fpsList.add(split.fps)
        }
        val high = fpsList.filter { it > 0 }.maxOrNull() ?: 0
        val out = mutableListOf<HistoryEvent>()

        // 抽帧 0 的区间不写视频：只显示起止时间，不额外标注「仅侦测」
        fpsList.forEachIndexed { i, fps ->
            if (fps != 0) return@forEachIndexed
            val start = starts[i]
            val end = starts.getOrNull(i + 1) ?: durationSec
            if (end > start) {
                out.add(
                    HistoryEvent(
                        label = splitRangeLabel(start, end),
                        startSec = start,
                        endSec = end,
                        type = "__split__",
                    ),
                )
            }
        }

        // 低帧率区间：左=低帧率开始（或录制开始），右=高帧率开始（或录制结束）
        if (high > 0) {
            fpsList.forEachIndexed { i, fps ->
                if (fps <= 0 || fps >= high) return@forEachIndexed
                val start = starts[i]
                val end = starts.getOrNull(i + 1) ?: durationSec
                if (end > start) {
                    out.add(
                        HistoryEvent(
                            label = splitRangeLabel(start, end),
                            startSec = start,
                            endSec = end,
                            type = "__split__",
                        ),
                    )
                }
            }
        }

        // 时长/大小分片（帧率未变化）保留单点标记
        var prevFps = if (initialFps > 0) initialFps else splits.firstOrNull()?.fps ?: 0
        splits.forEach { split ->
            if (split.fps > 0 && split.fps == prevFps) {
                out.add(
                    HistoryEvent(
                        label = splitTimeLabel(split.sec),
                        startSec = split.sec,
                        endSec = split.sec,
                        type = "__split__",
                    ),
                )
            }
            prevFps = split.fps
        }
        out
    }

    val visible = remember(events, splits, query, sortMode, typeFilter, timeFormat, baseEpochSec) {
        // 分片分隔线只在默认时间正序、无搜索/筛选时显示
        val includeSplits = query.isBlank() && typeFilter.isEmpty() && sortMode == EventSort.TimeAsc
        val source = if (includeSplits) events + splitEvents else events
        val filtered = source
            .filter { typeFilter.isEmpty() || it.type in typeFilter }
            .filter { e ->
                e.type == "__split__" ||
                    query.isBlank() ||
                    e.label.contains(query, ignoreCase = true) ||
                    eventTypeLabel(e.type).contains(query, ignoreCase = true) ||
                    eventRangeText(baseEpochSec, e, timeFormat).contains(query, ignoreCase = true)
            }
        when (sortMode) {
            EventSort.TimeAsc -> filtered.sortedBy { it.startSec }
            EventSort.TimeDesc -> filtered.sortedByDescending { it.startSec }
            EventSort.ByType -> filtered.sortedWith(compareBy({ it.type }, { it.startSec }))
        }
    }

    Column(modifier = modifier) {
        if (searchOpen) {
            androidx.compose.material3.OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                singleLine = true,
                placeholder = { Text(I18n.t("搜索事件"), fontSize = 14.sp) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = I18n.t("清除"), modifier = Modifier.size(18.dp))
                        }
                    }
                },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current.events, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 16.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = onExport) {
                Icon(
                    Icons.Filled.FileDownload,
                    contentDescription = I18n.t("导出事件"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box {
                IconButton(onClick = { sortMenu = true }) {
                    Icon(
                        Icons.AutoMirrored.Filled.Sort,
                        contentDescription = I18n.t("排序"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    EventSort.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = { Text(mode.label, fontSize = 14.sp) },
                            onClick = { sortMode = mode; sortMenu = false },
                        )
                    }
                }
            }
            Box {
                IconButton(onClick = { filterMenu = true }) {
                    Icon(
                        Icons.Filled.FilterAlt,
                        contentDescription = I18n.t("筛选"),
                        tint = if (typeFilter.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(expanded = filterMenu, onDismissRequest = { filterMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(I18n.t("全部类型"), fontSize = 14.sp) },
                        onClick = { typeFilter = emptySet(); filterMenu = false },
                    )
                    types.forEach { type ->
                        val checked = type in typeFilter
                        DropdownMenuItem(
                            text = { Text(eventTypeLabel(type), fontSize = 14.sp) },
                            trailingIcon = {
                                if (checked) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            },
                            onClick = {
                                typeFilter = if (checked) typeFilter - type else typeFilter + type
                            },
                        )
                    }
                }
            }
        }
        // 按日期分组（懒加载外计算，避免在 LazyColumn 中调用 remember）
        val dateGroups = remember(visible, baseEpochSec) {
            val list = ArrayList<Pair<String, MutableList<HistoryEvent>>>()
            visible.forEach { e ->
                val key = eventDateText(baseEpochSec, e.startSec)
                val last = list.lastOrNull()
                if (last != null && last.first == key) last.second.add(e)
                else list.add(key to mutableListOf(e))
            }
            list
        }
        var collapsedDates by remember { mutableStateOf(emptySet<String>()) }
        LazyColumn {
            if (visible.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = if (query.isNotBlank() || typeFilter.isNotEmpty()) {
                            I18n.t("无匹配结果")
                        } else {
                            cn.oarc.sleepymonitor.ui.i18n.LocalStrings.current.noEvents
                        },
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 14.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                    )
                }
            }
            if (showDate) {
                dateGroups.forEach { (date, list) ->
                    stickyHeader(key = "d-$date") {
                        val collapsed = date in collapsedDates
                        // 收起时用中性灰；展开时保持强调色
                        val pillBg = if (collapsed) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                        val pillFg = if (collapsed) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            // 日期胶囊：箭头内置，颜色与文字一致
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(pillBg)
                                    .clickable {
                                        collapsedDates = if (collapsed) collapsedDates - date
                                        else collapsedDates + date
                                    }
                                    .padding(start = 10.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = date,
                                    color = pillFg,
                                    fontSize = 12.sp,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (collapsed) Icons.Filled.ExpandMore
                                    else Icons.Filled.ExpandLess,
                                    contentDescription = I18n.t(if (collapsed) "展开" else "收起"),
                                    tint = pillFg,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    if (date !in collapsedDates) {
                        // 逐项淡入/淡出 + 位移，收起/展开时平滑过渡
                        itemsIndexed(list, key = { i, _ -> "e-$date-$i" }) { _, e ->
                            Box(Modifier.animateItem()) {
                                if (e.type == "__split__") {
                                    SplitEventRow(e.label)
                                } else {
                                    EventRow(e, baseEpochSec, timeFormat, showTypeIcon, onEventClick)
                                }
                            }
                        }
                    }
                }
            } else {
                items(visible) { e ->
                    if (e.type == "__split__") {
                        SplitEventRow(e.label)
                    } else {
                        EventRow(e, baseEpochSec, timeFormat, showTypeIcon, onEventClick)
                    }
                }
            }
        }
    }
}

private fun splitTimeLabel(sec: Int): String {
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) {
        String.format(java.util.Locale.US, "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", m, s)
    }
}

private fun splitRangeLabel(startSec: Int, endSec: Int): String =
    splitTimeLabel(startSec) + " ~ " + splitTimeLabel(endSec)

@Composable
private fun SplitEventRow(label: String) {
    val lineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 左右各一条横线延伸到内容两侧，时间居中显示
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(lineColor),
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(lineColor),
        )
    }
}

/** 事件列表排序方式 */
private enum class EventSort(val label: String) {
    TimeAsc(I18n.t("时间正序")),
    TimeDesc(I18n.t("时间倒序")),
    ByType(I18n.t("按类型")),
}

/** 类型 → 显示名（搜索与筛选共用） */
private fun eventTypeLabel(type: String): String = when (type) {
    "motion" -> I18n.t("画面变化")
    "human" -> I18n.t("人形检测")
    "audio" -> I18n.t("音量超阈")
    "accel" -> I18n.t("设备移动")
    "gyro" -> I18n.t("陀螺仪")
    "sys" -> I18n.t("系统事件")
    else -> type.ifBlank { I18n.t("未知事件") }
}

@Composable
private fun EventRow(
    e: HistoryEvent,
    baseEpochSec: Long,
    timeFormat: String,
    showTypeIcon: Boolean,
    onClick: (HistoryEvent) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick(e) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showTypeIcon) {
            Icon(
                imageVector = eventTypeIcon(e.type),
                contentDescription = null,
                tint = eventTypeColor(e.type),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = e.label,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = eventRangeText(baseEpochSec, e, timeFormat),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            fontSize = 15.sp,
        )
    }
}

/** 事件时间：相对录制时间 / 24 小时制 / 12 小时制 */
private fun eventTimeText(baseEpochSec: Long, sec: Int, format: String): String {
    if (baseEpochSec <= 0L || format == "relative") return fmtRange(sec)
    val date = java.util.Date((baseEpochSec + sec) * 1000L)
    val pattern = if (format == "h12") "h:mm:ss a" else "HH:mm:ss"
    return java.text.SimpleDateFormat(pattern, java.util.Locale.getDefault()).format(date)
}

private fun eventRangeText(baseEpochSec: Long, e: HistoryEvent, format: String): String {
    val end = e.endSec
    return if (end == null) {
        eventTimeText(baseEpochSec, e.startSec, format)
    } else if (end == e.startSec) {
        eventTimeText(baseEpochSec, e.startSec, format)
    } else {
        "${eventTimeText(baseEpochSec, e.startSec, format)} - ${eventTimeText(baseEpochSec, end, format)}"
    }
}

/** 日期胶囊文本 */
private fun eventDateText(baseEpochSec: Long, sec: Int): String {
    if (baseEpochSec <= 0L) return "--"
    val date = java.util.Date((baseEpochSec + sec) * 1000L)
    return java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(date)
}

private fun eventTypeIcon(type: String): androidx.compose.ui.graphics.vector.ImageVector = when (type) {
    "motion" -> Icons.Filled.Videocam
    "human" -> Icons.Filled.DirectionsRun
    "audio" -> Icons.AutoMirrored.Filled.VolumeUp
    "accel" -> Icons.Filled.Vibration
    "gyro" -> Icons.Filled.ScreenRotation
    else -> Icons.Filled.Sensors
}

private fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    val lighter = maxOf(la, lb)
    val darker = minOf(la, lb)
    return (lighter + 0.05f) / (darker + 0.05f)
}

private fun eventTypeColor(type: String): Color = when (type) {
    "motion" -> Color(0xFFFFB300)
    "human" -> Color(0xFF66BB6A)
    "audio" -> Color(0xFF29B6F6)
    "accel" -> Color(0xFFAB47BC)
    "gyro" -> Color(0xFF26A69A)
    else -> Color(0xFF9E9E9E)
}

/** 读取已保存的播放位置 */
private fun playbackPositionOf(raw: String, id: Long): Int {
    if (raw.isBlank()) return 0
    return runCatching {
        org.json.JSONObject(raw).optInt(id.toString(), 0)
    }.getOrDefault(0)
}

private fun fmtRange(sec: Int): String =
    String.format(java.util.Locale.US, "%02d:%02d", sec / 60, sec % 60)
