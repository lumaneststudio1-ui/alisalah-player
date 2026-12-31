package com.alisalah.player.ui.library

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.LibraryTab
import com.alisalah.player.data.settings.SortField
import com.alisalah.player.media.FolderGroup
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.SeriesGroup
import com.alisalah.player.media.ThumbnailCache
import com.alisalah.player.ui.theme.BrandPlatinum
import com.alisalah.player.ui.theme.BrandWhite
import com.alisalah.player.ui.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    state: LibraryUiState,
    settings: AppSettings,
    hasPermission: Boolean,
    nowPlayingTitle: String?,
    onRequestPermission: () -> Unit,
    onSelectTab: (LibraryTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenFolder: (FolderGroup) -> Unit,
    onOpenSeries: (SeriesGroup) -> Unit,
    onNavigateUp: () -> Unit,
    onRefresh: () -> Unit,
    onPlayQueue: (List<MediaItemModel>, Int) -> Unit,
    onToggleWatched: (MediaItemModel) -> Unit,
    onResetProgress: (MediaItemModel) -> Unit,
    onHideFolder: (String) -> Unit,
    onOpenLockedFolder: (FolderGroup) -> Unit,
    onLockFolder: (String) -> Unit,
    onRequestRemoveFolderLock: (String) -> Unit,
    onShareItem: (MediaItemModel) -> Unit,
    onDeleteItem: (MediaItemModel) -> Unit,
    onUpdateSort: (SortField, Boolean) -> Unit,
    onOpenExternalFile: () -> Unit,
    onOpenSettings: () -> Unit,
    onResumeNowPlaying: () -> Unit
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MediaItemModel?>(null) }

    val inDetail = state.activeFolder != null || state.activeSeries != null
    val topTitle = when {
        state.activeSeries != null -> state.activeSeries.title
        state.activeFolder != null -> state.activeFolder.folderName
        else -> "مشغّلي"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    if (inDetail) {
                        IconButton(onClick = onNavigateUp) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    }
                },
                title = {
                    if (searchExpanded && !inDetail) {
                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("ابحث في الفيديوهات والمسلسلات...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Column {
                            Text(
                                text = topTitle,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (state.activeSeries != null) {
                                Text(
                                    text = "${state.activeSeries.episodes.size} حلقة • تمت مشاهدة ${state.activeSeries.watchedCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (state.activeFolder != null) {
                                Text(
                                    text = "${state.activeFolder.items.size} ملف • ${FormatUtils.formatDuration(state.activeFolder.totalDurationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (!inDetail) {
                        IconButton(onClick = {
                            if (searchExpanded) {
                                onSearchChange("")
                            }
                            searchExpanded = !searchExpanded
                        }) {
                            Icon(
                                if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = "بحث"
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "فرز")
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            SortField.entries.forEach { field ->
                                DropdownMenuItem(
                                    text = {
                                        val marker = if (state.sortField == field) {
                                            if (state.sortAscending) " ↑" else " ↓"
                                        } else ""
                                        Text("${field.labelAr}$marker")
                                    },
                                    onClick = {
                                        val asc = if (state.sortField == field) !state.sortAscending else true
                                        onUpdateSort(field, asc)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (!inDetail) {
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, contentDescription = "تحديث")
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, contentDescription = "الإعدادات")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (hasPermission && !inDetail) {
                FloatingActionButton(
                    onClick = onOpenExternalFile,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = "فتح ملف")
                }
            }
        },
        bottomBar = {
            if (!nowPlayingTitle.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onResumeNowPlaying() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "قيد التشغيل في الخلفية",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                nowPlayingTitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "فتح",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (!hasPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        "السماح بالوصول إلى الفيديوهات والصوتيات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "يحتاج المشغّل إذن قراءة ملفات الوسائط المحلية لعرض المسلسلات والمجلدات وتشغيلها فوراً بدون إنترنت.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(onClick = onRequestPermission) {
                        Text("منح الإذن")
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onOpenExternalFile,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text("أو فتح ملف مباشرة")
                    }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!inDetail) {
                TabRow(
                    selectedTabIndex = LibraryTab.entries.indexOf(state.selectedTab),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    LibraryTab.entries.forEach { tab ->
                        Tab(
                            selected = state.selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            text = {
                                Text(
                                    tab.labelAr,
                                    fontWeight = if (state.selectedTab == tab) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            if (state.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
                return@Column
            }

            when {
                state.activeSeries != null -> {
                    val series = state.activeSeries
                    val nextIdx = series.episodes.indexOfFirst { it.uri == series.nextEpisode.uri }.coerceAtLeast(0)
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onPlayQueue(series.episodes, nextIdx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (series.nextEpisode.progressFraction > 0.01f && !series.nextEpisode.isWatched)
                                                "متابعة ${series.nextEpisode.episodeLabel ?: series.nextEpisode.titleWithoutExt}"
                                            else
                                                "تشغيل ${series.nextEpisode.episodeLabel ?: series.nextEpisode.titleWithoutExt}",
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            series.nextEpisode.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        itemsIndexed(series.episodes, key = { _, item -> item.uri }) { idx, item ->
                            MediaRowCard(
                                item = item,
                                settings = settings,
                                onClick = { onPlayQueue(series.episodes, idx) },
                                onToggleWatched = { onToggleWatched(item) },
                                onResetProgress = { onResetProgress(item) },
                                onShare = { onShareItem(item) },
                                onDelete = { deleteTarget = item }
                            )
                        }
                    }
                }

                state.activeFolder != null -> {
                    val folder = state.activeFolder
                    LazyColumn(
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(folder.items, key = { _, item -> item.uri }) { idx, item ->
                            MediaRowCard(
                                item = item,
                                settings = settings,
                                onClick = { onPlayQueue(folder.items, idx) },
                                onToggleWatched = { onToggleWatched(item) },
                                onResetProgress = { onResetProgress(item) },
                                onShare = { onShareItem(item) },
                                onDelete = { deleteTarget = item }
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp, top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.continueWatching.isNotEmpty() && state.searchQuery.isEmpty() && state.selectedTab != LibraryTab.AUDIO) {
                            item {
                                Text(
                                    "متابعة المشاهدة",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(state.continueWatching, key = { it.uri }) { item ->
                                        ContinueWatchingCard(
                                            item = item,
                                            showThumbnail = settings.showThumbnails,
                                            onClick = {
                                                val list = if (item.isAudio) state.allAudio else state.allVideos
                                                val idx = list.indexOfFirst { it.uri == item.uri }
                                                if (idx >= 0) onPlayQueue(list, idx) else onPlayQueue(listOf(item), 0)
                                            }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                            }
                        }

                        when (state.selectedTab) {
                            LibraryTab.SERIES -> {
                                if (state.seriesGroups.isEmpty()) {
                                    item {
                                        EmptyStateBox(
                                            if (settings.autoGroupSeries)
                                                "لا توجد مسلسلات مجمّعة تلقائياً بعد.\nضع الحلقات في مجلد واحد أو اختر تبويب «المجلدات»."
                                            else
                                                "تجميع المسلسلات متوقف من الإعدادات."
                                        )
                                    }
                                } else {
                                    items(state.seriesGroups, key = { it.key }) { series ->
                                        SeriesCard(
                                            series = series,
                                            showThumbnail = settings.showThumbnails,
                                            onClick = { onOpenSeries(series) },
                                            onPlayNext = {
                                                val nextIdx = series.episodes.indexOfFirst { it.uri == series.nextEpisode.uri }.coerceAtLeast(0)
                                                onPlayQueue(series.episodes, nextIdx)
                                            }
                                        )
                                    }
                                }
                            }

                            LibraryTab.FOLDERS -> {
                                if (state.folderGroups.isEmpty()) {
                                    item { EmptyStateBox("لا توجد مجلدات فيديو") }
                                } else {
                                    items(state.folderGroups, key = { it.folderPath }) { folder ->
                                        val locked = folder.folderPath in state.lockedFolders
                                        FolderCard(
                                            folder = folder,
                                            isLocked = locked,
                                            onClick = {
                                                if (locked) onOpenLockedFolder(folder) else onOpenFolder(folder)
                                            },
                                            onLock = { onLockFolder(folder.folderPath) },
                                            onRemoveLock = { onRequestRemoveFolderLock(folder.folderPath) },
                                            onHide = { onHideFolder(folder.folderPath) }
                                        )
                                    }
                                }
                            }

                            LibraryTab.VIDEOS -> {
                                if (state.allVideos.isEmpty()) {
                                    item { EmptyStateBox("لا توجد فيديوهات مطابقة") }
                                } else {
                                    itemsIndexed(state.allVideos, key = { _, item -> item.uri }) { idx, item ->
                                        Box(Modifier.padding(horizontal = 12.dp)) {
                                            MediaRowCard(
                                                item = item,
                                                settings = settings,
                                                onClick = { onPlayQueue(state.allVideos, idx) },
                                                onToggleWatched = { onToggleWatched(item) },
                                                onResetProgress = { onResetProgress(item) },
                                                onShare = { onShareItem(item) },
                                                onDelete = { deleteTarget = item }
                                            )
                                        }
                                    }
                                }
                            }

                            LibraryTab.AUDIO -> {
                                if (state.allAudio.isEmpty()) {
                                    item { EmptyStateBox("لا توجد ملفات صوتية") }
                                } else {
                                    itemsIndexed(state.allAudio, key = { _, item -> item.uri }) { idx, item ->
                                        Box(Modifier.padding(horizontal = 12.dp)) {
                                            MediaRowCard(
                                                item = item,
                                                settings = settings,
                                                onClick = { onPlayQueue(state.allAudio, idx) },
                                                onToggleWatched = { onToggleWatched(item) },
                                                onResetProgress = { onResetProgress(item) },
                                                onShare = { onShareItem(item) },
                                                onDelete = { deleteTarget = item }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("حذف الملف؟") },
            text = { Text("سيتم حذف «${target.displayName}» من الجهاز نهائياً.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteItem(target)
                    deleteTarget = null
                }) { Text("حذف") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaItemModel,
    showThumbnail: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(172.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF0A0A0C))
            ) {
                if (showThumbnail && !item.isAudio) {
                    MediaThumbnail(item.uri, false, Modifier.fillMaxSize())
                } else {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = BrandWhite.copy(alpha = 0.7f),
                        modifier = Modifier
                            .size(36.dp)
                            .align(Alignment.Center)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                            )
                        )
                )
                val remaining = (item.durationMs - (item.history?.positionMs ?: 0L)).coerceAtLeast(0L)
                Text(
                    "متبقٍ ${FormatUtils.formatDuration(remaining)}",
                    color = Color.White,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                )
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter),
                    color = BrandWhite,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
            Text(
                text = item.episodeLabel?.let { "${item.parsedSeriesName ?: item.folderName} • $it" }
                    ?: item.titleWithoutExt,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun SeriesCard(
    series: SeriesGroup,
    showThumbnail: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(116.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0A0C))
            ) {
                if (showThumbnail) {
                    MediaThumbnail(series.previewUri, false, Modifier.fillMaxSize())
                } else {
                    Icon(
                        Icons.Default.VideoLibrary,
                        contentDescription = null,
                        tint = BrandWhite,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        "${series.episodes.size} حلقة",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    series.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "تمت مشاهدة ${series.watchedCount} من ${series.episodes.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                val progress = if (series.episodes.isNotEmpty()) {
                    series.watchedCount.toFloat() / series.episodes.size.toFloat()
                } else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (progress >= 1f) BrandWhite else BrandPlatinum,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
            IconButton(onClick = onPlayNext) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "تشغيل الحلقة التالية",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FolderCard(
    folder: FolderGroup,
    isLocked: Boolean,
    onClick: () -> Unit,
    onLock: () -> Unit,
    onRemoveLock: () -> Unit,
    onHide: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = { menuOpen = true }
            ),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isLocked) Icons.Default.Lock else Icons.Default.Folder,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(if (isLocked) 24.dp else 26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    folder.folderName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (isLocked) "${folder.items.size} فيديو • مجلد محمي (بصمة / رمز الجهاز)"
                    else "${folder.items.size} فيديو • ${FormatUtils.formatDuration(folder.totalDurationMs)} • مُشاهَد ${folder.watchedCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "خيارات")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (isLocked) {
                        DropdownMenuItem(
                            text = { Text("إلغاء حماية المجلد") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRemoveLock()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("قفل المجلد (بصمة / رمز)") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onLock()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("إخفاء المجلد من المكتبة") },
                        leadingIcon = { Icon(Icons.Default.VisibilityOff, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onHide()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaRowCard(
    item: MediaItemModel,
    settings: AppSettings,
    onClick: () -> Unit,
    onToggleWatched: () -> Unit,
    onResetProgress: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val displayTitle = if (settings.showFileExtension) item.displayName else item.titleWithoutExt

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(if (item.isAudio) 56.dp else 112.dp)
                    .aspectRatio(if (item.isAudio) 1f else 16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A0A0C))
            ) {
                if (item.isAudio) {
                    Icon(
                        Icons.Default.AudioFile,
                        contentDescription = null,
                        tint = BrandWhite,
                        modifier = Modifier
                            .size(28.dp)
                            .align(Alignment.Center)
                    )
                } else {
                    if (settings.showThumbnails) {
                        MediaThumbnail(item.uri, false, Modifier.fillMaxSize())
                    } else {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = BrandWhite.copy(alpha = 0.7f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            FormatUtils.formatDuration(item.durationMs),
                            color = Color.White,
                            fontSize = 10.sp
                        )
                    }
                    if (settings.showResolutionBadge && item.resolutionLabel != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(BrandWhite.copy(alpha = 0.94f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                item.resolutionLabel!!,
                                color = Color.Black,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (settings.showWatchedBadge && item.isWatched) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = "مشاهَد",
                            tint = BrandWhite,
                            modifier = Modifier
                                .size(18.dp)
                                .align(Alignment.TopEnd)
                                .padding(3.dp)
                        )
                    }
                    if (item.progressFraction > 0.01f && !item.isWatched) {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .align(Alignment.BottomCenter),
                            color = BrandWhite,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    displayTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (item.isWatched) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.episodeLabel != null) {
                        Text(
                            item.episodeLabel!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "${FormatUtils.formatFileSize(item.sizeBytes)}${if (item.isAudio) " • ${FormatUtils.formatDuration(item.durationMs)}" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "خيارات")
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(if (item.isWatched) "تحديد كغير مشاهَد" else "تحديد كمشاهَد") },
                        onClick = {
                            menuOpen = false
                            onToggleWatched()
                        }
                    )
                    if (item.progressFraction > 0f || item.isWatched) {
                        DropdownMenuItem(
                            text = { Text("تصفير التقدم") },
                            onClick = {
                                menuOpen = false
                                onResetProgress()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("مشاركة") },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onShare()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("حذف الملف", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaThumbnail(uri: String, isAudio: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(ThumbnailCache.get(uri)) }

    LaunchedEffect(uri) {
        if (bitmap == null) {
            bitmap = ThumbnailCache.load(context, uri, isAudio)
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(modifier.background(Color(0xFF141417)), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.PlayArrow,
                contentDescription = null,
                tint = BrandWhite.copy(alpha = 0.4f),
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun EmptyStateBox(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 72.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
