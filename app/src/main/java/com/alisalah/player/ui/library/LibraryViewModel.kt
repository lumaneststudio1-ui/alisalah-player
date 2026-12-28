package com.alisalah.player.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alisalah.player.PlayerApplication
import com.alisalah.player.data.db.PlaybackHistoryEntity
import com.alisalah.player.data.settings.LibraryTab
import com.alisalah.player.data.settings.SortField
import com.alisalah.player.media.FolderGroup
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.MediaScanner
import com.alisalah.player.media.SeriesGroup
import com.alisalah.player.media.SeriesParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LibraryUiState(
    val isLoading: Boolean = true,
    val selectedTab: LibraryTab = LibraryTab.SERIES,
    val searchQuery: String = "",
    val activeFolder: FolderGroup? = null,
    val activeSeries: SeriesGroup? = null,
    val continueWatching: List<MediaItemModel> = emptyList(),
    val seriesGroups: List<SeriesGroup> = emptyList(),
    val folderGroups: List<FolderGroup> = emptyList(),
    val allVideos: List<MediaItemModel> = emptyList(),
    val allAudio: List<MediaItemModel> = emptyList(),
    val sortField: SortField = SortField.NAME,
    val sortAscending: Boolean = true,
    val totalHiddenCount: Int = 0
)

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as PlayerApplication
    private val scanner = MediaScanner(application)
    private val historyDao = app.database.historyDao()

    private val rawVideos = MutableStateFlow<List<MediaItemModel>>(emptyList())
    private val rawAudio = MutableStateFlow<List<MediaItemModel>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val selectedTab = MutableStateFlow(app.settings.current.defaultTab)
    private val searchQuery = MutableStateFlow("")
    private val activeFolderPath = MutableStateFlow<String?>(null)
    private val activeSeriesKey = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LibraryUiState> = combine(
        rawVideos,
        rawAudio,
        historyDao.observeAll(),
        app.settings.settings,
        combine(isLoading, selectedTab, searchQuery, activeFolderPath, activeSeriesKey) { loading, tab, query, folder, series ->
            NavFilter(loading, tab, query, folder, series)
        }
    ) { videos, audio, historyList, settings, nav ->
        val historyMap: Map<String, PlaybackHistoryEntity> = historyList.associateBy { it.uri }
        val minDurMs = settings.minVideoDurationSec * 1000L
        val q = nav.query.trim().lowercase()

        val filteredVideos = videos
            .filter { it.folderPath !in settings.hiddenFolders && it.durationMs >= minDurMs }
            .map { it.copy(history = historyMap[it.uri]) }

        val filteredAudio = audio
            .filter { it.folderPath !in settings.hiddenFolders }
            .map { it.copy(history = historyMap[it.uri]) }

        val sortComparator = buildComparator(settings.sortField, settings.sortAscending)

        val searchedVideos = if (q.isEmpty()) filteredVideos else {
            filteredVideos.filter {
                it.displayName.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    (it.parsedSeriesName?.lowercase()?.contains(q) == true)
            }
        }
        val searchedAudio = if (q.isEmpty()) filteredAudio else {
            filteredAudio.filter {
                it.displayName.lowercase().contains(q) || it.folderName.lowercase().contains(q)
            }
        }

        val sortedVideos = searchedVideos.sortedWith(sortComparator)
        val sortedAudio = searchedAudio.sortedWith(sortComparator)

        val folders = filteredVideos
            .groupBy { it.folderPath }
            .map { (path, items) ->
                val sortedItems = items.sortedWith(sortComparator)
                FolderGroup(
                    folderPath = path,
                    folderName = sortedItems.first().folderName,
                    items = sortedItems,
                    totalDurationMs = sortedItems.sumOf { it.durationMs },
                    watchedCount = sortedItems.count { it.isWatched },
                    previewUri = sortedItems.first().uri
                )
            }
            .filter { q.isEmpty() || it.folderName.lowercase().contains(q) || it.items.any { item -> item.displayName.lowercase().contains(q) } }
            .sortedWith(
                if (settings.sortAscending) {
                    Comparator { a, b -> SeriesParser.naturalCompare(a.folderName, b.folderName) }
                } else {
                    Comparator { a, b -> SeriesParser.naturalCompare(b.folderName, a.folderName) }
                }
            )

        val series = if (settings.autoGroupSeries) {
            SeriesParser.buildSeriesGroups(filteredVideos)
                .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.episodes.any { ep -> ep.displayName.lowercase().contains(q) } }
        } else {
            emptyList()
        }

        val byUri = (filteredVideos + filteredAudio).associateBy { it.uri }
        val continueList = historyList
            .filter { !it.watched && it.positionMs > 3000L }
            .mapNotNull { h -> byUri[h.uri]?.copy(history = h) }
            .take(15)

        val openFolder = nav.folderPath?.let { path -> folders.firstOrNull { it.folderPath == path } }
        val openSeries = nav.seriesKey?.let { key -> series.firstOrNull { it.key == key } }

        LibraryUiState(
            isLoading = nav.loading,
            selectedTab = nav.tab,
            searchQuery = nav.query,
            activeFolder = openFolder,
            activeSeries = openSeries,
            continueWatching = continueList,
            seriesGroups = series,
            folderGroups = folders,
            allVideos = sortedVideos,
            allAudio = sortedAudio,
            sortField = settings.sortField,
            sortAscending = settings.sortAscending,
            totalHiddenCount = settings.hiddenFolders.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    fun refresh() {
        viewModelScope.launch {
            isLoading.value = true
            val videos = scanner.scanVideos()
            val audio = scanner.scanAudio()
            rawVideos.value = videos
            rawAudio.value = audio
            isLoading.value = false
        }
    }

    fun selectTab(tab: LibraryTab) {
        selectedTab.value = tab
        activeFolderPath.value = null
        activeSeriesKey.value = null
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun openFolder(folder: FolderGroup) {
        activeFolderPath.value = folder.folderPath
        activeSeriesKey.value = null
    }

    fun openSeries(series: SeriesGroup) {
        activeSeriesKey.value = series.key
        activeFolderPath.value = null
    }

    fun navigateUp(): Boolean {
        if (activeSeriesKey.value != null) {
            activeSeriesKey.value = null
            return true
        }
        if (activeFolderPath.value != null) {
            activeFolderPath.value = null
            return true
        }
        if (searchQuery.value.isNotEmpty()) {
            searchQuery.value = ""
            return true
        }
        return false
    }

    fun toggleWatched(item: MediaItemModel) {
        viewModelScope.launch {
            val existing = historyDao.getByUri(item.uri)
            val newWatched = !(existing?.watched ?: false)
            historyDao.upsert(
                PlaybackHistoryEntity(
                    uri = item.uri,
                    displayName = item.displayName,
                    folderPath = item.folderPath,
                    positionMs = if (newWatched) 0L else (existing?.positionMs ?: 0L),
                    durationMs = item.durationMs,
                    watched = newWatched,
                    lastPlayedAt = existing?.lastPlayedAt ?: System.currentTimeMillis(),
                    subtitleUri = existing?.subtitleUri,
                    audioLanguage = existing?.audioLanguage,
                    playbackSpeed = existing?.playbackSpeed ?: 1.0f,
                    isAudio = item.isAudio
                )
            )
        }
    }

    fun resetProgress(item: MediaItemModel) {
        viewModelScope.launch {
            historyDao.deleteByUri(item.uri)
        }
    }

    fun hideFolder(folderPath: String) {
        app.settings.update { it.copy(hiddenFolders = it.hiddenFolders + folderPath) }
        if (activeFolderPath.value == folderPath) {
            activeFolderPath.value = null
        }
    }

    fun updateSort(field: SortField, ascending: Boolean) {
        app.settings.update { it.copy(sortField = field, sortAscending = ascending) }
    }

    private fun buildComparator(field: SortField, ascending: Boolean): Comparator<MediaItemModel> {
        val base = when (field) {
            SortField.NAME -> Comparator<MediaItemModel> { a, b ->
                SeriesParser.naturalCompare(a.displayName, b.displayName)
            }
            SortField.DATE -> compareBy<MediaItemModel> { it.dateModifiedSec }
            SortField.SIZE -> compareBy<MediaItemModel> { it.sizeBytes }
            SortField.DURATION -> compareBy<MediaItemModel> { it.durationMs }
        }
        return if (ascending) base else base.reversed()
    }

    private data class NavFilter(
        val loading: Boolean,
        val tab: LibraryTab,
        val query: String,
        val folderPath: String?,
        val seriesKey: String?
    )
}
