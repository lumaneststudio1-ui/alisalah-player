package com.alisalah.player.ui.library

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.LibraryTab
import com.alisalah.player.data.settings.SortField
import com.alisalah.player.media.FileClipboard
import com.alisalah.player.media.FolderGroup
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.SeriesGroup
import com.alisalah.player.media.ThumbnailCache
import com.alisalah.player.media.TransferMode
import com.alisalah.player.media.TransferProgress
import com.alisalah.player.ui.theme.BrandWhite
import com.alisalah.player.ui.theme.OneUiBlueDark
import com.alisalah.player.ui.theme.OneUiCard
import com.alisalah.player.ui.theme.OneUiCircularIconButton
import com.alisalah.player.ui.theme.OneUiIconBadge
import com.alisalah.player.ui.theme.OneUiPillButton
import com.alisalah.player.ui.util.FormatUtils

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    settings: AppSettings,
    hasPermission: Boolean,
    nowPlayingTitle: String?,
    nowPlayingIsPlaying: Boolean,
    nowPlayingHasNext: Boolean,
    clipboard: FileClipboard?,
    transferProgress: TransferProgress?,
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
    onHideFolders: (List<String>) -> Unit,
    onOpenLockedFolder: (FolderGroup) -> Unit,
    onLockFolder: (String) -> Unit,
    onLockFolders: (List<String>) -> Unit,
    onRequestRemoveFolderLock: (String) -> Unit,
    onShareItem: (MediaItemModel) -> Unit,
    onDeleteItem: (MediaItemModel) -> Unit,
    onShareFolder: (FolderGroup) -> Unit,
    onDeleteFolder: (FolderGroup) -> Unit,
    onShareItems: (List<MediaItemModel>) -> Unit,
    onDeleteItems: (List<MediaItemModel>) -> Unit,
    onCopyItems: (List<MediaItemModel>) -> Unit,
    onCutItems: (List<MediaItemModel>) -> Unit,
    onCopyFolders: (List<FolderGroup>) -> Unit,
    onCutFolders: (List<FolderGroup>) -> Unit,
    onPasteTo: (String) -> Unit,
    onClearClipboard: () -> Unit,
    onMarkItemsWatched: (List<MediaItemModel>, Boolean) -> Unit,
    onResetItemsProgress: (List<MediaItemModel>) -> Unit,
    onSetSeriesSkipIntro: (String, Int) -> Unit,
    onRenameItem: (MediaItemModel, String) -> Unit,
    onRenameFolder: (FolderGroup, String) -> Unit,
    onOpenStreamUrl: (String) -> Unit,
    onUpdateSort: (SortField, Boolean) -> Unit,
    onOpenExternalFile: () -> Unit,
    onOpenSettings: () -> Unit,
    onResumeNowPlaying: () -> Unit,
    onToggleNowPlaying: () -> Unit,
    onNextNowPlaying: () -> Unit,
    onCloseNowPlaying: () -> Unit
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MediaItemModel?>(null) }
    var detailsFolder by remember { mutableStateOf<FolderGroup?>(null) }
    var deleteFolderTarget by remember { mutableStateOf<FolderGroup?>(null) }
    var renameItemTarget by remember { mutableStateOf<MediaItemModel?>(null) }
    var renameFolderTarget by remember { mutableStateOf<FolderGroup?>(null) }
    var skipIntroSeriesTarget by remember { mutableStateOf<SeriesGroup?>(null) }
    var showStreamDialog by remember { mutableStateOf(false) }
    var showPastePicker by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedFolderPaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedSeriesKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectionMode by remember { mutableStateOf(false) }
    var bulkDeleteConfirm by remember { mutableStateOf(false) }

    val inDetail = state.activeFolder != null || state.activeSeries != null
    val isFolderSelectionView = !inDetail && state.selectedTab == LibraryTab.FOLDERS
    val isSeriesSelectionView = !inDetail && state.selectedTab == LibraryTab.SERIES

    fun clearSelection() {
        selectionMode = false
        selectedUris = emptySet()
        selectedFolderPaths = emptySet()
        selectedSeriesKeys = emptySet()
    }

    // زر الرجوع يلغي وضع التحديد أولاً قبل الخروج من المجلد أو التطبيق
    BackHandler(enabled = selectionMode) {
        clearSelection()
    }

    // حفظ مواضع التمرير حتى لا ترجع القائمة للأعلى عند الخروج من مجلد/مسلسل
    val rootListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val detailListStates = remember { mutableMapOf<String, LazyListState>() }
    var lastRootTab by remember { mutableStateOf(state.selectedTab) }
    LaunchedEffect(state.selectedTab, state.activeFolder?.folderPath, state.activeSeries?.key) {
        clearSelection()
        if (state.selectedTab != lastRootTab) {
            lastRootTab = state.selectedTab
            rootListState.scrollToItem(0)
        }
    }

    val currentVisibleItems: List<MediaItemModel> = when {
        state.activeSeries != null -> state.activeSeries.episodes
        state.activeFolder != null -> state.activeFolder.items
        state.selectedTab == LibraryTab.VIDEOS -> state.allVideos
        state.selectedTab == LibraryTab.AUDIO -> state.allAudio
        else -> emptyList()
    }
    val selectedItems = currentVisibleItems.filter { it.uri in selectedUris }
    val selectedFolders = if (isFolderSelectionView) {
        state.folderGroups.filter { it.folderPath in selectedFolderPaths }
    } else emptyList()
    val unlockedSelectedFolders = selectedFolders.filter { it.folderPath !in state.lockedFolders }
    val selectedSeriesList = if (isSeriesSelectionView) {
        state.seriesGroups.filter { it.key in selectedSeriesKeys }
    } else emptyList()
    val selectedSeriesEpisodes = selectedSeriesList.flatMap { it.episodes }

    val selectedCount = when {
        isFolderSelectionView -> selectedFolders.size
        isSeriesSelectionView -> selectedSeriesList.size
        else -> selectedItems.size
    }
    val totalSelectableCount = when {
        isFolderSelectionView -> state.folderGroups.size
        isSeriesSelectionView -> state.seriesGroups.size
        else -> currentVisibleItems.size
    }

    fun toggleSelection(item: MediaItemModel) {
        selectedUris = if (item.uri in selectedUris) selectedUris - item.uri else selectedUris + item.uri
        if (selectedUris.isEmpty()) selectionMode = false
    }
    fun toggleFolderSelection(folder: FolderGroup) {
        selectedFolderPaths = if (folder.folderPath in selectedFolderPaths) {
            selectedFolderPaths - folder.folderPath
        } else {
            selectedFolderPaths + folder.folderPath
        }
        if (selectedFolderPaths.isEmpty()) selectionMode = false
    }
    fun toggleSeriesSelection(series: SeriesGroup) {
        selectedSeriesKeys = if (series.key in selectedSeriesKeys) {
            selectedSeriesKeys - series.key
        } else {
            selectedSeriesKeys + series.key
        }
        if (selectedSeriesKeys.isEmpty()) selectionMode = false
    }

    val topTitle = when {
        state.activeSeries != null -> state.activeSeries.title
        state.activeFolder != null -> state.activeFolder.folderName
        else -> "مشغّلي"
    }
    val topSubtitle = when {
        state.activeSeries != null -> "${state.activeSeries.episodes.size} حلقة • تمت مشاهدة ${state.activeSeries.watchedCount}"
        state.activeFolder != null -> "${state.activeFolder.items.size} ملف • ${FormatUtils.formatDuration(state.activeFolder.totalDurationMs)}"
        else -> null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (selectionMode) {
                SelectionTopBar(
                    selectedCount = selectedCount,
                    allSelected = totalSelectableCount > 0 && selectedCount == totalSelectableCount,
                    onClose = { clearSelection() },
                    onSelectAll = {
                        when {
                            isFolderSelectionView -> {
                                selectedFolderPaths = if (selectedFolders.size == state.folderGroups.size) {
                                    emptySet()
                                } else {
                                    state.folderGroups.map { it.folderPath }.toSet()
                                }
                            }
                            isSeriesSelectionView -> {
                                selectedSeriesKeys = if (selectedSeriesList.size == state.seriesGroups.size) {
                                    emptySet()
                                } else {
                                    state.seriesGroups.map { it.key }.toSet()
                                }
                            }
                            else -> {
                                selectedUris = if (selectedItems.size == currentVisibleItems.size) {
                                    emptySet()
                                } else {
                                    currentVisibleItems.map { it.uri }.toSet()
                                }
                            }
                        }
                    }
                )
            } else {
                LibraryTopBar(
                    title = topTitle,
                    subtitle = topSubtitle,
                    inDetail = inDetail,
                    canSelect = totalSelectableCount > 0,
                    searchExpanded = searchExpanded,
                    searchQuery = state.searchQuery,
                    onSearchChange = onSearchChange,
                    onToggleSearch = {
                        if (searchExpanded) onSearchChange("")
                        searchExpanded = !searchExpanded
                    },
                    onStartSelection = { selectionMode = true },
                    onNavigateUp = onNavigateUp,
                    sortMenuExpanded = sortMenuExpanded,
                    onSortMenuChange = { sortMenuExpanded = it },
                    sortField = state.sortField,
                    sortAscending = state.sortAscending,
                    onUpdateSort = onUpdateSort,
                    onOpenStreamUrl = { showStreamDialog = true },
                    onRefresh = onRefresh,
                    onOpenSettings = onOpenSettings
                )
            }
        },
        floatingActionButton = {
            if (hasPermission && !inDetail && !selectionMode) {
                FloatingActionButton(
                    onClick = onOpenExternalFile,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(4.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = "فتح ملف")
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (inDetail || selectionMode) Modifier.navigationBarsPadding() else Modifier)
            ) {
                if (selectionMode) {
                    when {
                        isFolderSelectionView -> FolderSelectionActionBar(
                            enabled = selectedFolders.isNotEmpty(),
                            hasUnlocked = unlockedSelectedFolders.isNotEmpty(),
                            onCopy = {
                                onCopyFolders(unlockedSelectedFolders)
                                clearSelection()
                            },
                            onCut = {
                                onCutFolders(unlockedSelectedFolders)
                                clearSelection()
                            },
                            onLock = {
                                onLockFolders(selectedFolders.map { it.folderPath })
                                clearSelection()
                            },
                            onHide = {
                                onHideFolders(selectedFolders.map { it.folderPath })
                                clearSelection()
                            },
                            onDelete = { bulkDeleteConfirm = true }
                        )
                        isSeriesSelectionView -> SelectionActionBar(
                            enabled = selectedSeriesEpisodes.isNotEmpty(),
                            onCopy = {
                                onCopyItems(selectedSeriesEpisodes)
                                clearSelection()
                            },
                            onCut = {
                                onCutItems(selectedSeriesEpisodes)
                                clearSelection()
                            },
                            onMarkWatched = {
                                onMarkItemsWatched(selectedSeriesEpisodes, true)
                                clearSelection()
                            },
                            onShare = {
                                onShareItems(selectedSeriesEpisodes)
                                clearSelection()
                            },
                            onDelete = { bulkDeleteConfirm = true }
                        )
                        else -> SelectionActionBar(
                            enabled = selectedItems.isNotEmpty(),
                            onCopy = {
                                onCopyItems(selectedItems)
                                clearSelection()
                            },
                            onCut = {
                                onCutItems(selectedItems)
                                clearSelection()
                            },
                            onMarkWatched = {
                                onMarkItemsWatched(selectedItems, true)
                                clearSelection()
                            },
                            onShare = {
                                onShareItems(selectedItems)
                                clearSelection()
                            },
                            onDelete = { bulkDeleteConfirm = true }
                        )
                    }
                } else {
                    if (clipboard != null && !clipboard.isEmpty) {
                        val activeFolderPath = state.activeFolder?.folderPath
                        val canPasteHere = !activeFolderPath.isNullOrBlank() &&
                            activeFolderPath !in state.lockedFolders
                        PasteClipboardBar(
                            clipboard = clipboard,
                            canPasteHere = canPasteHere,
                            onPasteHere = { activeFolderPath?.let(onPasteTo) },
                            onChooseFolder = { showPastePicker = true },
                            onClear = onClearClipboard
                        )
                    }
                    if (!nowPlayingTitle.isNullOrBlank()) {
                        NowPlayingBar(
                            title = nowPlayingTitle,
                            isPlaying = nowPlayingIsPlaying,
                            hasNext = nowPlayingHasNext,
                            onClick = onResumeNowPlaying,
                            onTogglePlay = onToggleNowPlaying,
                            onNext = onNextNowPlaying,
                            onClose = onCloseNowPlaying
                        )
                    }
                    if (!inDetail) {
                        OneUiBottomBar(
                            selectedTab = state.selectedTab,
                            onSelectTab = onSelectTab
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (!hasPermission) {
            PermissionGate(
                onRequestPermission = onRequestPermission,
                onOpenExternalFile = onOpenExternalFile,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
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
                    val detailState = detailListStates.getOrPut("series:${series.key}") { LazyListState() }
                    LazyColumn(
                        state = detailState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            OneUiCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onPlayQueue(series.episodes, nextIdx) },
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            if (series.nextEpisode.progressFraction > 0.01f && !series.nextEpisode.isWatched)
                                                "متابعة ${series.nextEpisode.episodeLabel ?: series.nextEpisode.titleWithoutExt}"
                                            else
                                                "تشغيل ${series.nextEpisode.episodeLabel ?: series.nextEpisode.titleWithoutExt}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            series.nextEpisode.displayName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.85f),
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
                                selectionMode = selectionMode,
                                isSelected = item.uri in selectedUris,
                                onClick = {
                                    if (selectionMode) toggleSelection(item)
                                    else onPlayQueue(series.episodes, idx)
                                },
                                onStartMultiSelect = {
                                    selectionMode = true
                                    selectedUris = selectedUris + item.uri
                                },
                                onToggleWatched = { onToggleWatched(item) },
                                onResetProgress = { onResetProgress(item) },
                                onCopy = { onCopyItems(listOf(item)) },
                                onCut = { onCutItems(listOf(item)) },
                                onRename = { renameItemTarget = item },
                                onShare = { onShareItem(item) },
                                onDelete = { deleteTarget = item }
                            )
                        }
                    }
                }

                state.activeFolder != null -> {
                    val folder = state.activeFolder
                    val detailState = detailListStates.getOrPut("folder:${folder.folderPath}") { LazyListState() }
                    LazyColumn(
                        state = detailState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(folder.items, key = { _, item -> item.uri }) { idx, item ->
                            MediaRowCard(
                                item = item,
                                settings = settings,
                                selectionMode = selectionMode,
                                isSelected = item.uri in selectedUris,
                                onClick = {
                                    if (selectionMode) toggleSelection(item)
                                    else onPlayQueue(folder.items, idx)
                                },
                                onStartMultiSelect = {
                                    selectionMode = true
                                    selectedUris = selectedUris + item.uri
                                },
                                onToggleWatched = { onToggleWatched(item) },
                                onResetProgress = { onResetProgress(item) },
                                onCopy = { onCopyItems(listOf(item)) },
                                onCut = { onCutItems(listOf(item)) },
                                onRename = { renameItemTarget = item },
                                onShare = { onShareItem(item) },
                                onDelete = { deleteTarget = item }
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = rootListState,
                        contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.continueWatching.isNotEmpty() && state.searchQuery.isEmpty() && state.selectedTab != LibraryTab.AUDIO) {
                            item {
                                Text(
                                    "متابعة المشاهدة",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 2.dp)
                                )
                            }
                            item {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                            }
                            item { Spacer(Modifier.height(2.dp)) }
                        }

                        when (state.selectedTab) {
                            LibraryTab.SERIES -> {
                                if (state.seriesGroups.isEmpty()) {
                                    item {
                                        EmptyStateBox(
                                            if (settings.autoGroupSeries)
                                                "لا توجد مسلسلات مجمّعة تلقائياً بعد.\nضع الحلقات في مجلد واحد أو اختر تبويب «المجلدات»."
                                            else
                                                "تجميع المسلسلات متوقف من الإعدادات.",
                                            Icons.Default.VideoLibrary
                                        )
                                    }
                                } else {
                                    items(state.seriesGroups, key = { it.key }) { series ->
                                        val isFolderLocked = series.folderPath in state.lockedFolders
                                        Box(Modifier.padding(horizontal = 16.dp)) {
                                            SeriesCard(
                                                series = series,
                                                showThumbnail = settings.showThumbnails,
                                                isFolderLocked = isFolderLocked,
                                                selectionMode = selectionMode,
                                                isSelected = series.key in selectedSeriesKeys,
                                                onClick = {
                                                    if (selectionMode) toggleSeriesSelection(series)
                                                    else onOpenSeries(series)
                                                },
                                                onStartMultiSelect = {
                                                    selectionMode = true
                                                    selectedSeriesKeys = selectedSeriesKeys + series.key
                                                },
                                                onPlayNext = {
                                                    val nextIdx = series.episodes.indexOfFirst { it.uri == series.nextEpisode.uri }.coerceAtLeast(0)
                                                    onPlayQueue(series.episodes, nextIdx)
                                                },
                                                onMarkAllWatched = {
                                                    val allWatched = series.watchedCount == series.episodes.size
                                                    onMarkItemsWatched(series.episodes, !allWatched)
                                                },
                                                onResetSeries = { onResetItemsProgress(series.episodes) },
                                                onEditSkipIntro = { skipIntroSeriesTarget = series },
                                                onCopySeries = { onCopyItems(series.episodes) },
                                                onCutSeries = { onCutItems(series.episodes) },
                                                onShareSeries = { onShareItems(series.episodes) },
                                                onLockFolder = { onLockFolder(series.folderPath) },
                                                onUnlockFolder = { onRequestRemoveFolderLock(series.folderPath) }
                                            )
                                        }
                                    }
                                }
                            }

                            LibraryTab.FOLDERS -> {
                                if (state.folderGroups.isEmpty()) {
                                    item { EmptyStateBox("لا توجد مجلدات فيديو", Icons.Default.Folder) }
                                } else {
                                    items(state.folderGroups, key = { it.folderPath }) { folder ->
                                        val locked = folder.folderPath in state.lockedFolders
                                        Box(Modifier.padding(horizontal = 16.dp)) {
                                            FolderCard(
                                                folder = folder,
                                                isLocked = locked,
                                                selectionMode = selectionMode,
                                                isSelected = folder.folderPath in selectedFolderPaths,
                                                onClick = {
                                                    if (selectionMode) toggleFolderSelection(folder)
                                                    else if (locked) onOpenLockedFolder(folder) else onOpenFolder(folder)
                                                },
                                                onStartMultiSelect = {
                                                    selectionMode = true
                                                    selectedFolderPaths = selectedFolderPaths + folder.folderPath
                                                },
                                                onLock = { onLockFolder(folder.folderPath) },
                                                onRemoveLock = { onRequestRemoveFolderLock(folder.folderPath) },
                                                onHide = { onHideFolder(folder.folderPath) },
                                                onCopy = { onCopyFolders(listOf(folder)) },
                                                onCut = { onCutFolders(listOf(folder)) },
                                                onRename = { renameFolderTarget = folder },
                                                onShare = { onShareFolder(folder) },
                                                onDetails = { detailsFolder = folder },
                                                onDelete = { deleteFolderTarget = folder }
                                            )
                                        }
                                    }
                                }
                            }

                            LibraryTab.VIDEOS -> {
                                if (state.allVideos.isEmpty()) {
                                    item { EmptyStateBox("لا توجد فيديوهات مطابقة", Icons.Default.PlayCircle) }
                                } else {
                                    itemsIndexed(state.allVideos, key = { _, item -> item.uri }) { idx, item ->
                                        Box(Modifier.padding(horizontal = 16.dp)) {
                                            MediaRowCard(
                                                item = item,
                                                settings = settings,
                                                selectionMode = selectionMode,
                                                isSelected = item.uri in selectedUris,
                                                onClick = {
                                                    if (selectionMode) toggleSelection(item)
                                                    else onPlayQueue(state.allVideos, idx)
                                                },
                                                onStartMultiSelect = {
                                                    selectionMode = true
                                                    selectedUris = selectedUris + item.uri
                                                },
                                                onToggleWatched = { onToggleWatched(item) },
                                                onResetProgress = { onResetProgress(item) },
                                                onCopy = { onCopyItems(listOf(item)) },
                                                onCut = { onCutItems(listOf(item)) },
                                                onRename = { renameItemTarget = item },
                                                onShare = { onShareItem(item) },
                                                onDelete = { deleteTarget = item }
                                            )
                                        }
                                    }
                                }
                            }

                            LibraryTab.AUDIO -> {
                                if (state.allAudio.isEmpty()) {
                                    item { EmptyStateBox("لا توجد ملفات صوتية", Icons.Default.Audiotrack) }
                                } else {
                                    itemsIndexed(state.allAudio, key = { _, item -> item.uri }) { idx, item ->
                                        Box(Modifier.padding(horizontal = 16.dp)) {
                                            MediaRowCard(
                                                item = item,
                                                settings = settings,
                                                selectionMode = selectionMode,
                                                isSelected = item.uri in selectedUris,
                                                onClick = {
                                                    if (selectionMode) toggleSelection(item)
                                                    else onPlayQueue(state.allAudio, idx)
                                                },
                                                onStartMultiSelect = {
                                                    selectionMode = true
                                                    selectedUris = selectedUris + item.uri
                                                },
                                                onToggleWatched = { onToggleWatched(item) },
                                                onResetProgress = { onResetProgress(item) },
                                                onCopy = { onCopyItems(listOf(item)) },
                                                onCut = { onCutItems(listOf(item)) },
                                                onRename = { renameItemTarget = item },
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
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "حذف الملف؟",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = { Text("سيتم حذف «${target.displayName}» من الجهاز نهائياً.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteItem(target)
                    deleteTarget = null
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    detailsFolder?.let { folder ->
        AlertDialog(
            onDismissRequest = { detailsFolder = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "تفاصيل المجلد",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text(
                        folder.folderName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FolderDetailRow("المسار", folder.folderPath)
                    FolderDetailRow("عدد الملفات", "${folder.items.size} ملف")
                    FolderDetailRow("الحجم", FormatUtils.formatFileSize(folder.items.sumOf { it.sizeBytes }))
                    FolderDetailRow("المدة الإجمالية", FormatUtils.formatDuration(folder.totalDurationMs))
                    FolderDetailRow("تمت مشاهدته", "${folder.watchedCount} من ${folder.items.size}")
                }
            },
            confirmButton = {
                TextButton(onClick = { detailsFolder = null }) {
                    Text("حسناً", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    deleteFolderTarget?.let { folder ->
        AlertDialog(
            onDismissRequest = { deleteFolderTarget = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    "حذف المجلد؟",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    "سيتم حذف جميع ملفات «${folder.folderName}» (${folder.items.size} ملف • " +
                        "${FormatUtils.formatFileSize(folder.items.sumOf { it.sizeBytes })}) من الجهاز نهائياً."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteFolder(folder)
                    deleteFolderTarget = null
                }) {
                    Text("حذف الكل", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteFolderTarget = null }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    val bulkDeleteItems: List<MediaItemModel> = when {
        isFolderSelectionView -> unlockedSelectedFolders.flatMap { it.items }
        isSeriesSelectionView -> selectedSeriesEpisodes
        else -> selectedItems
    }
    if (bulkDeleteConfirm && bulkDeleteItems.isNotEmpty()) {
        val confirmTitle = when {
            isFolderSelectionView -> "حذف ${unlockedSelectedFolders.size} مجلد؟"
            isSeriesSelectionView -> "حذف حلقات ${selectedSeriesList.size} مسلسل؟"
            else -> "حذف ${selectedItems.size} ملف؟"
        }
        AlertDialog(
            onDismissRequest = { bulkDeleteConfirm = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(confirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text("سيتم حذف جميع الملفات المحددة (${bulkDeleteItems.size} ملف) من الجهاز نهائياً.") },
            confirmButton = {
                TextButton(onClick = {
                    val itemsToDelete = bulkDeleteItems.toList()
                    bulkDeleteConfirm = false
                    clearSelection()
                    onDeleteItems(itemsToDelete)
                }) {
                    Text("حذف الكل", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { bulkDeleteConfirm = false }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }

    renameItemTarget?.let { target ->
        var newName by remember(target.uri) { mutableStateOf(target.titleWithoutExt) }
        AlertDialog(
            onDismissRequest = { renameItemTarget = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("إعادة تسمية الملف", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("الاسم الجديد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newName.trim()
                    if (clean.isNotEmpty()) {
                        val finalName = if (target.extension.isNotBlank() && !clean.endsWith(".${target.extension}", ignoreCase = true)) {
                            "$clean.${target.extension}"
                        } else clean
                        onRenameItem(target, finalName)
                    }
                    renameItemTarget = null
                }) {
                    Text("حفظ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameItemTarget = null }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    renameFolderTarget?.let { folder ->
        var newName by remember(folder.folderPath) { mutableStateOf(folder.folderName) }
        AlertDialog(
            onDismissRequest = { renameFolderTarget = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("إعادة تسمية المجلد", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم المجلد الجديد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = newName.trim()
                    if (clean.isNotEmpty()) onRenameFolder(folder, clean)
                    renameFolderTarget = null
                }) {
                    Text("حفظ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameFolderTarget = null }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    skipIntroSeriesTarget?.let { series ->
        var secValue by remember(series.key) {
            mutableStateOf(settings.effectiveSkipIntroSeconds(series.key).toFloat())
        }
        AlertDialog(
            onDismissRequest = { skipIntroSeriesTarget = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("تخطي المقدمة — ${series.title}", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        if (secValue.toInt() == 0) "إيقاف زر تخطي المقدمة لهذا المسلسل"
                        else "${secValue.toInt()} ثانية",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = secValue,
                        onValueChange = { secValue = ((it / 5f).toInt() * 5).toFloat() },
                        valueRange = 0f..180f,
                        steps = 35,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetSeriesSkipIntro(series.key, secValue.toInt())
                    skipIntroSeriesTarget = null
                }) {
                    Text("حفظ", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { skipIntroSeriesTarget = null }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }

    if (showStreamDialog) {
        var urlText by remember { mutableStateOf("https://") }
        AlertDialog(
            onDismissRequest = { showStreamDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("تشغيل رابط بث مباشر", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("رابط فيديو / صوت / HLS (.m3u8)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val clean = urlText.trim()
                    if (clean.startsWith("http://") || clean.startsWith("https://")) {
                        onOpenStreamUrl(clean)
                        showStreamDialog = false
                    }
                }) {
                    Text("تشغيل", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStreamDialog = false }) {
                    Text("إلغاء", color = MaterialTheme.colorScheme.primary)
                }
            }
        )
    }
    if (showPastePicker && clipboard != null && !clipboard.isEmpty) {
        val availableFolders = state.folderGroups.filter { it.folderPath !in state.lockedFolders }
        PasteDestinationDialog(
            clipboard = clipboard,
            folders = availableFolders,
            onSelectPath = { path ->
                showPastePicker = false
                onPasteTo(path)
            },
            onDismiss = { showPastePicker = false }
        )
    }

    transferProgress?.let { prog ->
        AlertDialog(
            onDismissRequest = {},
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(prog.mode.verbProgressAr, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (prog.currentName.isNotBlank()) {
                        Text(
                            prog.currentName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    val fraction = if (prog.totalCount > 0) {
                        (prog.doneCount.toFloat() / prog.totalCount.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        "${prog.doneCount} من ${prog.totalCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
private fun PasteClipboardBar(
    clipboard: FileClipboard,
    canPasteHere: Boolean,
    onPasteHere: () -> Unit,
    onChooseFolder: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (clipboard.mode == TransferMode.COPY) {
                Icons.Default.ContentCopy
            } else {
                Icons.Default.ContentCut
            },
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            clipboard.summaryAr,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (canPasteHere) {
            TextButton(onClick = onPasteHere) {
                Text("لصق هنا", fontWeight = FontWeight.Bold)
            }
        }
        TextButton(onClick = onChooseFolder) {
            Text(if (canPasteHere) "مجلد..." else "لصق في...", fontWeight = FontWeight.Bold)
        }
        IconButton(onClick = onClear, modifier = Modifier.size(34.dp)) {
            Icon(
                Icons.Default.Close,
                contentDescription = "إلغاء",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PasteDestinationDialog(
    clipboard: FileClipboard,
    folders: List<FolderGroup>,
    onSelectPath: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var customPath by remember { mutableStateOf("/storage/emulated/0/Movies/") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("اختر مجلد اللصق (${clipboard.mode.labelAr})", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customPath,
                        onValueChange = { customPath = it },
                        label = { Text("مسار مجلد جديد أو مخصص") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        val clean = customPath.trim().trimEnd('/')
                        if (clean.startsWith("/")) onSelectPath(clean)
                    }) {
                        Icon(
                            Icons.Default.CreateNewFolder,
                            contentDescription = "لصق هنا",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (folders.isEmpty()) {
                    Text(
                        "اكتب مسار المجلد بالأعلى واضغط الأيقونة للصق فيه.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(folders, key = { it.folderPath }) { folder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .clickable { onSelectPath(folder.folderPath) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.ContentPaste,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        folder.folderName,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${folder.items.size} ملف • ${folder.folderPath}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MaterialTheme.colorScheme.primary)
            }
        }
    )
}

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OneUiCircularIconButton(
            icon = Icons.Default.Close,
            contentDescription = "إلغاء",
            onClick = onClose
        )
        Spacer(Modifier.width(12.dp))
        Text(
            "تم تحديد $selectedCount",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onSelectAll) {
            Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (allSelected) "إلغاء الكل" else "تحديد الكل", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SelectionActionBar(
    enabled: Boolean,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onMarkWatched: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SelectionActionItem(Icons.Default.ContentCopy, "نسخ", enabled, Modifier.weight(1f), onClick = onCopy)
            SelectionActionItem(Icons.Default.ContentCut, "قص", enabled, Modifier.weight(1f), onClick = onCut)
            SelectionActionItem(Icons.Default.CheckCircle, "مشاهَد", enabled, Modifier.weight(1f), onClick = onMarkWatched)
            SelectionActionItem(Icons.Default.Share, "مشاركة", enabled, Modifier.weight(1f), onClick = onShare)
            SelectionActionItem(
                icon = Icons.Default.DeleteOutline,
                label = "حذف",
                enabled = enabled,
                modifier = Modifier.weight(1f),
                tint = MaterialTheme.colorScheme.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun FolderSelectionActionBar(
    enabled: Boolean,
    hasUnlocked: Boolean,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onLock: () -> Unit,
    onHide: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            SelectionActionItem(Icons.Default.ContentCopy, "نسخ", hasUnlocked, Modifier.weight(1f), onClick = onCopy)
            SelectionActionItem(Icons.Default.ContentCut, "قص", hasUnlocked, Modifier.weight(1f), onClick = onCut)
            SelectionActionItem(Icons.Default.Lock, "قفل", enabled, Modifier.weight(1f), onClick = onLock)
            SelectionActionItem(Icons.Default.VisibilityOff, "إخفاء", enabled, Modifier.weight(1f), onClick = onHide)
            SelectionActionItem(
                icon = Icons.Default.DeleteOutline,
                label = "حذف",
                enabled = hasUnlocked,
                modifier = Modifier.weight(1f),
                tint = MaterialTheme.colorScheme.error,
                onClick = onDelete
            )
        }
    }
}

@Composable
private fun SelectionActionItem(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    val effectiveTint = if (enabled) tint else tint.copy(alpha = 0.38f)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = effectiveTint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = effectiveTint,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun FolderDetailRow(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun LibraryTopBar(
    title: String,
    subtitle: String?,
    inDetail: Boolean,
    canSelect: Boolean,
    searchExpanded: Boolean,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onToggleSearch: () -> Unit,
    onStartSelection: () -> Unit,
    onNavigateUp: () -> Unit,
    sortMenuExpanded: Boolean,
    onSortMenuChange: (Boolean) -> Unit,
    sortField: SortField,
    sortAscending: Boolean,
    onUpdateSort: (SortField, Boolean) -> Unit,
    onOpenStreamUrl: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 10.dp, bottom = 8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (inDetail) {
                OneUiCircularIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    onClick = onNavigateUp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                if (!searchExpanded) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                OneUiCircularIconButton(
                    icon = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = "بحث",
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onToggleSearch
                )
                Spacer(Modifier.width(5.dp))
            }

            if (canSelect) {
                OneUiCircularIconButton(
                    icon = Icons.Default.Checklist,
                    contentDescription = "تحديد متعدد",
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onStartSelection
                )
                Spacer(Modifier.width(5.dp))
            }

            Box {
                OneUiCircularIconButton(
                    icon = Icons.AutoMirrored.Filled.Sort,
                    contentDescription = "فرز",
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = { onSortMenuChange(true) }
                )
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { onSortMenuChange(false) },
                    shape = RoundedCornerShape(22.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    SortField.entries.forEach { field ->
                        val selected = sortField == field
                        DropdownMenuItem(
                            text = {
                                val marker = if (selected) {
                                    if (sortAscending) " ↑" else " ↓"
                                } else ""
                                Text(
                                    "${field.labelAr}$marker",
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                if (selected) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Spacer(Modifier.size(24.dp))
                                }
                            },
                            onClick = {
                                val asc = if (sortField == field) !sortAscending else true
                                onUpdateSort(field, asc)
                                onSortMenuChange(false)
                            }
                        )
                    }
                }
            }

            if (!inDetail) {
                Spacer(Modifier.width(5.dp))
                OneUiCircularIconButton(
                    icon = Icons.Default.Link,
                    contentDescription = "رابط بث مباشر",
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onOpenStreamUrl
                )
                Spacer(Modifier.width(5.dp))
                OneUiCircularIconButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "تحديث",
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onRefresh
                )
                Spacer(Modifier.width(5.dp))
                OneUiCircularIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = "الإعدادات",
                    size = 36.dp,
                    iconSize = 18.dp,
                    onClick = onOpenSettings
                )
            }
        }

        if (!inDetail && searchExpanded) {
            Spacer(Modifier.height(12.dp))
            OneUiSearchField(value = searchQuery, onValueChange = onSearchChange)
        }
    }
}

@Composable
private fun OneUiSearchField(
    value: String,
    onValueChange: (String) -> Unit
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            "ابحث في الفيديوهات والمسلسلات...",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        }
    )
}

@Composable
private fun PermissionGate(
    onRequestPermission: () -> Unit,
    onOpenExternalFile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(104.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.VideoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            "السماح بالوصول إلى الفيديوهات والصوتيات",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "يحتاج المشغّل إذن قراءة ملفات الوسائط المحلية لعرض المسلسلات والمجلدات وتشغيلها فوراً بدون إنترنت.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(26.dp))
        OneUiPillButton(
            text = "منح الإذن",
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        OneUiPillButton(
            text = "أو فتح ملف مباشرة",
            onClick = onOpenExternalFile,
            modifier = Modifier.fillMaxWidth(),
            filled = false
        )
    }
}

@Composable
private fun OneUiBottomBar(
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                LibraryTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .width(58.dp)
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                tabIcon(tab),
                                contentDescription = tab.labelAr,
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tab.labelAr,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: LibraryTab): ImageVector {
    return when (tab) {
        LibraryTab.SERIES -> Icons.Default.VideoLibrary
        LibraryTab.FOLDERS -> Icons.Default.Folder
        LibraryTab.VIDEOS -> Icons.Default.PlayCircle
        LibraryTab.AUDIO -> Icons.Default.Audiotrack
    }
}

@Composable
private fun NowPlayingBar(
    title: String,
    isPlaying: Boolean,
    hasNext: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OneUiIconBadge(
            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            size = 40.dp,
            iconSize = 20.dp,
            corner = 14.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (isPlaying) "قيد التشغيل في الخلفية" else "متوقف مؤقتاً",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onTogglePlay, modifier = Modifier.size(38.dp)) {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        if (hasNext) {
            IconButton(onClick = onNext, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Default.SkipNext,
                    contentDescription = "التالي",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
        IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
            Icon(
                Icons.Default.Close,
                contentDescription = "إغلاق التشغيل",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    item: MediaItemModel,
    showThumbnail: Boolean,
    onClick: () -> Unit
) {
    OneUiCard(
        modifier = Modifier.width(190.dp),
        onClick = onClick
    ) {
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
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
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
                    .padding(8.dp)
            )
            LinearProgressIndicator(
                progress = { item.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .align(Alignment.BottomCenter),
                color = OneUiBlueDark,
                trackColor = Color.White.copy(alpha = 0.25f)
            )
        }
        Text(
            text = item.episodeLabel?.let { "${item.parsedSeriesName ?: item.folderName} • $it" }
                ?: item.titleWithoutExt,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun SeriesCard(
    series: SeriesGroup,
    showThumbnail: Boolean,
    isFolderLocked: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onStartMultiSelect: () -> Unit,
    onPlayNext: () -> Unit,
    onMarkAllWatched: () -> Unit,
    onResetSeries: () -> Unit,
    onEditSkipIntro: () -> Unit,
    onCopySeries: () -> Unit,
    onCutSeries: () -> Unit,
    onShareSeries: () -> Unit,
    onLockFolder: () -> Unit,
    onUnlockFolder: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val allWatched = series.episodes.isNotEmpty() && series.watchedCount == series.episodes.size
    OneUiCard(
        modifier = Modifier.fillMaxWidth(),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        onClick = onClick,
        onLongClick = { if (selectionMode) onClick() else menuOpen = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                SelectionCheckbox(isSelected = isSelected)
            }
            Box(
                modifier = Modifier
                    .width(124.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(18.dp))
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
                        .padding(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "${series.episodes.size} حلقة",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    series.title,
                    style = MaterialTheme.typography.titleMedium,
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
                Spacer(Modifier.height(10.dp))
                val progress = if (series.episodes.isNotEmpty()) {
                    series.watchedCount.toFloat() / series.episodes.size.toFloat()
                } else 0f
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
            }
            Spacer(Modifier.width(6.dp))
            if (!selectionMode) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onPlayNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "تشغيل الحلقة التالية",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "خيارات المسلسل",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("تحديد متعدد") },
                            leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onStartMultiSelect()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (allWatched) "تحديد الكل كغير مشاهَد" else "تحديد الكل كمشاهَد") },
                        leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onMarkAllWatched()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("تصفير تقدم المسلسل") },
                        onClick = {
                            menuOpen = false
                            onResetSeries()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("مدة تخطي المقدمة...") },
                        leadingIcon = { Icon(Icons.Default.FastForward, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onEditSkipIntro()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("نسخ الحلقات") },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onCopySeries()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("قص الحلقات") },
                        leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onCutSeries()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("مشاركة الحلقات") },
                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onShareSeries()
                        }
                    )
                    if (isFolderLocked) {
                        DropdownMenuItem(
                            text = { Text("إلغاء حماية المجلد") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onUnlockFolder()
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("قفل مجلد المسلسل") },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onLockFolder()
                            }
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun folderBadgeColors(folderPath: String, isLocked: Boolean): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    if (isLocked) return scheme.errorContainer to scheme.error
    return when ((folderPath.hashCode() and 0x7fffffff) % 4) {
        0 -> scheme.primaryContainer to scheme.primary
        1 -> scheme.tertiaryContainer to scheme.tertiary
        2 -> scheme.secondaryContainer to scheme.onSecondaryContainer
        else -> scheme.primaryContainer to scheme.primary
    }
}

@Composable
private fun SelectionCheckbox(isSelected: Boolean) {
    Box(
        modifier = Modifier
            .padding(end = 8.dp)
            .size(24.dp)
            .clip(CircleShape)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant
            ),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun FolderCard(
    folder: FolderGroup,
    isLocked: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onStartMultiSelect: () -> Unit,
    onLock: () -> Unit,
    onRemoveLock: () -> Unit,
    onHide: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDetails: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val (badgeBg, badgeTint) = folderBadgeColors(folder.folderPath, isLocked)
    OneUiCard(
        modifier = Modifier.fillMaxWidth(),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        onClick = onClick,
        onLongClick = { if (selectionMode) onClick() else menuOpen = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                SelectionCheckbox(isSelected = isSelected)
            }
            OneUiIconBadge(
                icon = if (isLocked) Icons.Default.Lock else Icons.Default.Folder,
                tint = badgeTint,
                background = badgeBg,
                size = 50.dp,
                iconSize = 26.dp,
                corner = 17.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    folder.folderName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    if (isLocked) "${folder.items.size} فيديو • مجلد محمي (بصمة / رمز الجهاز)"
                    else "${folder.items.size} فيديو • ${FormatUtils.formatDuration(folder.totalDurationMs)} • مُشاهَد ${folder.watchedCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!selectionMode) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "خيارات",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("تحديد متعدد") },
                            leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onStartMultiSelect()
                            }
                        )
                        if (!isLocked) {
                        DropdownMenuItem(
                            text = { Text("نسخ المجلد") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onCopy()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("قص المجلد") },
                            leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onCut()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("مشاركة الملفات") },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onShare()
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("تفاصيل المجلد") },
                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                        onClick = {
                            menuOpen = false
                            onDetails()
                        }
                    )
                    if (!isLocked) {
                        DropdownMenuItem(
                            text = { Text("إعادة تسمية المجلد") },
                            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRename()
                            }
                        )
                    }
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
                    if (!isLocked) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        DropdownMenuItem(
                            text = { Text("حذف المجلد", color = MaterialTheme.colorScheme.error) },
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
    }
}

@Composable
private fun MediaRowCard(
    item: MediaItemModel,
    settings: AppSettings,
    selectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onStartMultiSelect: () -> Unit,
    onToggleWatched: () -> Unit,
    onResetProgress: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val displayTitle = if (settings.showFileExtension) item.displayName else item.titleWithoutExt

    OneUiCard(
        modifier = Modifier.fillMaxWidth(),
        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        onClick = onClick,
        onLongClick = { if (selectionMode) onClick() else menuOpen = true }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectionMode) {
                Box(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(if (item.isAudio) 60.dp else 122.dp)
                    .aspectRatio(if (item.isAudio) 1f else 16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF0A0A0C))
            ) {
                if (item.isAudio) {
                    Icon(
                        Icons.Default.Audiotrack,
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
                            .padding(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.75f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            FormatUtils.formatDuration(item.durationMs),
                            color = Color.White,
                            fontSize = 9.sp
                        )
                    }
                    if (settings.showResolutionBadge && item.resolutionLabel != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.92f))
                                .padding(horizontal = 5.dp, vertical = 2.dp)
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
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = "مشاهَد",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (item.progressFraction > 0.01f && !item.isWatched) {
                        LinearProgressIndicator(
                            progress = { item.progressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .align(Alignment.BottomCenter),
                            color = OneUiBlueDark,
                            trackColor = Color.White.copy(alpha = 0.2f)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = if (item.isWatched) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(5.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.episodeLabel != null) {
                        Text(
                            item.episodeLabel!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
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
            if (!selectionMode) {
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "خيارات",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("تحديد متعدد") },
                            leadingIcon = { Icon(Icons.Default.SelectAll, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onStartMultiSelect()
                            }
                        )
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
                            text = { Text("نسخ") },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onCopy()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("قص") },
                            leadingIcon = { Icon(Icons.Default.ContentCut, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onCut()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("إعادة تسمية") },
                            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onRename()
                            }
                        )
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
private fun EmptyStateBox(message: String, icon: ImageVector = Icons.Default.VideoLibrary) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp, horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(74.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
