package cn.oarc.sleepymonitor.ui.history

import cn.oarc.sleepymonitor.ui.i18n.I18n
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import cn.oarc.sleepymonitor.ui.i18n.LocalStrings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import android.content.ContentUris
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import cn.oarc.sleepymonitor.ui.theme.awayFromCutoutPadding
import cn.oarc.sleepymonitor.ui.theme.PredictiveBackScale

import android.content.Intent
import android.widget.Toast

private enum class SortMode(val label: String) {
    TimeDesc(I18n.t("按时间：晚 → 早")),
    TimeAsc(I18n.t("按时间：早 → 晚")),
    SizeDesc(I18n.t("按空间：大 → 小")),
    SizeAsc(I18n.t("按空间：小 → 大")),
    DurationDesc(I18n.t("按时长：长 → 短")),
    DurationAsc(I18n.t("按时长：短 → 长")),
}

private enum class HistoryFilter(val label: String) {
    All(I18n.t("全部")),
    WithVideo(I18n.t("有视频")),
    EventsOnly(I18n.t("仅事件")),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
) {
    val context = LocalContext.current
    val strings = LocalStrings.current
    var items by remember { mutableStateOf(HistoryRepository.snapshot()) }
    var appeared by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        items = withContext(Dispatchers.IO) { HistoryRepository.load(context) }
        appeared = true
    }
    var searchActive by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selectionMode by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var menuOpen by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var filterMode by remember { mutableStateOf(HistoryFilter.All) }
    var sortMode by remember { mutableStateOf(SortMode.TimeDesc) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val isPortrait = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT

    // 搜索：按空格分词，全部命中才算匹配（匹配文件名/日期/位置/时长/大小/事件类型与标签）
    val searchTokens = query.trim().lowercase()
        .split(' ', '\t', '\n')
        .filter { it.isNotBlank() }
    val filtered = items.filter { item ->
        val filterOk = when (filterMode) {
            HistoryFilter.All -> true
            HistoryFilter.WithVideo -> item.parts.isNotEmpty() || item.videoId > 0
            HistoryFilter.EventsOnly -> item.parts.isEmpty() && item.videoId <= 0
        }
        filterOk && if (searchTokens.isEmpty()) {
            true
        } else {
            val hay = item.searchText
            searchTokens.all { it in hay }
        }
    }

    val displayed = when (sortMode) {
        SortMode.TimeDesc -> filtered.sortedByDescending { it.startText }
        SortMode.TimeAsc -> filtered.sortedBy { it.startText }
        SortMode.SizeDesc -> filtered.sortedByDescending { it.sizeBytes }
        SortMode.SizeAsc -> filtered.sortedBy { it.sizeBytes }
        SortMode.DurationDesc -> filtered.sortedByDescending { it.durationSec }
        SortMode.DurationAsc -> filtered.sortedBy { it.durationSec }
    }

    PredictiveBackScale(
        enabled = selectionMode,
        onBack = {
            selectionMode = false
            selected = emptySet()
        },
    ) { navModifier ->
    Box(modifier = navModifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    androidx.compose.animation.AnimatedVisibility(
        visible = appeared,
        enter = fadeIn(tween(260)) +
            androidx.compose.animation.slideInVertically(tween(260)) { it / 24 },
) {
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
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = if (selectionMode) LocalStrings.current.selected + " ${selected.size}" else LocalStrings.current.history,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 20.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { searchActive = !searchActive }) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = if (searchActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.MoreVert, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.DoneAll, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) },
                        text = { Text(LocalStrings.current.multiSelect, color = MaterialTheme.colorScheme.onSurface) },
                        onClick = {
                            menuOpen = false
                            selectionMode = !selectionMode
                            selected = emptySet()
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.Filled.FilterAlt, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) },
                        text = { Text(LocalStrings.current.filter, color = MaterialTheme.colorScheme.onSurface) },
                        onClick = {
                            menuOpen = false
                            showFilterMenu = true
                        },
                    )
                    DropdownMenuItem(
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface) },
                        text = { Text(LocalStrings.current.sort, color = MaterialTheme.colorScheme.onSurface) },
                        onClick = {
                            menuOpen = false
                            showSortMenu = true
                        },
                    )
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    SortMode.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    mode.label,
                                    color = if (mode == sortMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            onClick = {
                                sortMode = mode
                                showSortMenu = false
                            },
                        )
                    }
                }
                DropdownMenu(
                    expanded = showFilterMenu,
                    onDismissRequest = { showFilterMenu = false },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    HistoryFilter.entries.forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    mode.label,
                                    color = if (mode == filterMode) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurface,
                                )
                            },
                            onClick = {
                                filterMode = mode
                                showFilterMenu = false
                            },
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = searchActive,
            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(180)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .height(45.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (query.isEmpty()) {
                        Text(LocalStrings.current.search + "...", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), fontSize = 15.sp)
                    }
                }
                if (query.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable { query = "" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isPortrait) 2 else 3),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val renderCard: @Composable (HistoryItem) -> Unit = { item ->
                HistoryCard(
                    item = item,
                    selectionMode = selectionMode,
                    isSelected = item.id in selected,
                    onClick = {
                        if (selectionMode) {
                            selected = if (item.id in selected) selected - item.id else selected + item.id
                            if (selected.isEmpty()) selectionMode = false
                        } else {
                            onOpenDetail(item.id)
                        }
                    },
                    onLongClick = {
                        selectionMode = true
                        selected = setOf(item.id)
                    },
                )
            }
            if (displayed.isEmpty()) {
                item(key = "empty", span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (searchTokens.isEmpty()) {
                                LocalStrings.current.noHistory
                            } else {
                                I18n.t("无匹配结果")
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 15.sp,
                        )
                    }
                }
            } else if (sortMode == SortMode.TimeDesc || sortMode == SortMode.TimeAsc) {
                var lastDate: String? = null
                displayed.forEach { item ->
                    val date = item.startText.substringBefore(' ')
                    if (date != lastDate) {
                        item(
                            key = "date-$date",
                            span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) },
                        ) {
                            Text(
                                text = date,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                            )
                        }
                        lastDate = date
                    }
                    item(key = item.id) { renderCard(item) }
                }
            } else {
                items(displayed, key = { it.id }) { item -> renderCard(item) }
            }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = selectionMode && selected.isNotEmpty(),
            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(180)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Button(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.delete)
                }
                IconButton(onClick = {
                    selected = displayed.map { it.id }.toSet()
                }) {
                    Icon(Icons.Filled.DoneAll, contentDescription = I18n.t("全选"), tint = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = {
                    val uris = arrayListOf<android.net.Uri>()
                    items.filter { it.id in selected }.forEach { item ->
                        item.parts.forEach { part ->
                            part.uri?.let { uris.add(android.net.Uri.parse(it)) }
                        }
                        if (item.parts.isEmpty() && item.videoId > 0) {
                            uris.add(ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, item.videoId))
                        }
                    }
                    if (uris.isEmpty()) {
                        Toast.makeText(context, I18n.t("所选项目不包含视频文件"), Toast.LENGTH_SHORT).show()
                    } else {
                        val send = if (uris.size == 1) {
                            Intent(Intent.ACTION_SEND).apply {
                                type = "video/*"
                                putExtra(Intent.EXTRA_STREAM, uris[0])
                            }
                        } else {
                            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                type = "video/*"
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                            }
                        }
                        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        runCatching {
                            context.startActivity(Intent.createChooser(send, strings.share))
                        }
                    }
                }) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        if (showDeleteConfirm) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text(I18n.t("删除所选记录？")) },
                text = { Text(I18n.t("删除后无法恢复")) },
                confirmButton = {
                    TextButton(onClick = {
                        showDeleteConfirm = false
                        scope.launch {
                            val targets = items.filter { it.id in selected }
                            withContext(Dispatchers.IO) {
                                targets.forEach { HistoryRepository.delete(context, it) }
                            }
                            items = withContext(Dispatchers.IO) {
                                HistoryRepository.load(context)
                            }
                            selected = emptySet()
                            selectionMode = false
                        }
                    }) { Text(I18n.t("删除")) }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) { Text(I18n.t("取消")) }
                },
            )
        }
    }
    }
    }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryCard(
    item: HistoryItem,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val cardContext = LocalContext.current
    val firstPart = item.parts.firstOrNull()
    val thumbKey = firstPart?.uri ?: item.videoId
    val thumb by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = thumbKey,
    ) {
        value = withContext(Dispatchers.IO) {
            loadHistoryThumbnail(cardContext, firstPart, item.videoId)
        }
    }
    val thumbBitmap = thumb
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .then(
                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                else Modifier
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Text(
                    if (item.videoId > 0) I18n.t("画面") else I18n.t("记录"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text(item.startText, color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.location, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${item.sizeText} ${item.durationText}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
        }
    }
}

private fun loadHistoryThumbnail(
    context: android.content.Context,
    part: HistoryPart?,
    videoId: Long,
): android.graphics.Bitmap? {
    val uri = part?.uri?.let { android.net.Uri.parse(it) }
        ?: if (videoId > 0) {
            ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, videoId)
        } else {
            null
        }
    if (uri == null) return null
    runCatching {
        context.contentResolver.loadThumbnail(uri, android.util.Size(480, 270), null)
    }.getOrNull()?.let { return it }
    runCatching {
        val mmr = android.media.MediaMetadataRetriever()
        try {
            val path = part?.filePath
            if (path != null) mmr.setDataSource(path) else mmr.setDataSource(context, uri)
            mmr.getFrameAtTime(0)
        } finally {
            mmr.release()
        }
    }.getOrNull()?.let { return it }
    return null
}
