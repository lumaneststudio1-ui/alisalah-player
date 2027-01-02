package com.alisalah.player.ui.library

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.alisalah.player.PlayerApplication
import com.alisalah.player.data.db.PlaybackHistoryEntity
import com.alisalah.player.data.settings.FolderAccess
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
    val totalHiddenCount: Int = 0,
    val lockedFolders: Set<String> = emptySet(),
    val unlockedFolders: Set<String> = emptySet()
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
    private val unlockedFolders = MutableStateFlow<Set<String>>(emptySet())

    private val navFilter = combine(
        isLoading,
        selectedTab,
        searchQuery,
        activeFolderPath,
        combine(activeSeriesKey, unlockedFolders) { series, unlocked -> series to unlocked }
    ) { loading, tab, query, folder, seriesAndUnlocked ->
        NavFilter(
            loading = loading,
            tab = tab,
            query = query,
            folderPath = folder,
            seriesKey = seriesAndUnlocked.first,
            unlockedFolders = seriesAndUnlocked.second
        )
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        rawVideos,
        rawAudio,
        historyDao.observeAll(),
        app.settings.settings,
        navFilter
    ) { videos, audio, historyList, settings, nav ->
        val historyMap: Map<String, PlaybackHistoryEntity> = historyList.associateBy { it.uri }
        val minDurMs = settings.minVideoDurationSec * 1000L
        val q = nav.query.trim().lowercase()
        val hidden = settings.hiddenFolders
        val locked = settings.lockedFolders
        val unlocked = nav.unlockedFolders

        val allVideosDecorated = videos
            .map { item ->
                val h = historyMap[item.uri]
                item.copy(
                    history = h,
                    durationMs = if (item.durationMs <= 0L && h != null && h.durationMs > 0L) {
                        h.durationMs
                    } else {
                        item.durationMs
                    }
                )
            }
            .filter { FolderAccess.isFolderListed(it.folderPath, hidden) && it.durationMs >= minDurMs }
        val accessibleVideos = allVideosDecorated
            .filter { FolderAccess.isContentAccessible(it.folderPath, hidden, locked, unlocked) }

        val allAudioDecorated = audio
            .map { item ->
                val h = historyMap[item.uri]
                item.copy(
                    history = h,
                    durationMs = if (item.durationMs <= 0L && h != null && h.durationMs > 0L) {
                        h.durationMs
                    } else {
                        item.durationMs
                    }
                )
            }
            .filter { FolderAccess.isFolderListed(it.folderPath, hidden) }
        val accessibleAudio = allAudioDecorated
            .filter { FolderAccess.isContentAccessible(it.folderPath, hidden, locked, unlocked) }

        val sortComparator = buildComparator(settings.sortField, settings.sortAscending)

        val searchedVideos = if (q.isEmpty()) accessibleVideos else {
            accessibleVideos.filter {
                it.displayName.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q) ||
                    (it.parsedSeriesName?.lowercase()?.contains(q) == true)
            }
        }
        val searchedAudio = if (q.isEmpty()) accessibleAudio else {
            accessibleAudio.filter {
                it.displayName.lowercase().contains(q) || it.folderName.lowercase().contains(q)
            }
        }

        val sortedVideos = searchedVideos.sortedWith(sortComparator)
        val sortedAudio = searchedAudio.sortedWith(sortComparator)

        val folderBaseComparator = when (settings.sortField) {
            SortField.NAME -> Comparator<FolderGroup> { a, b ->
                SeriesParser.naturalCompare(a.folderName, b.folderName)
            }
            SortField.DATE -> compareBy<FolderGroup> { folder ->
                folder.items.maxOfOrNull { it.dateModifiedSec } ?: 0L
            }
            SortField.SIZE -> compareBy<FolderGroup> { folder ->
                folder.items.sumOf { it.sizeBytes }
            }
            SortField.DURATION -> compareBy<FolderGroup> { folder -> folder.totalDurationMs }
        }
        val folderComparator = folderBaseComparator.thenComparator { a, b ->
            SeriesParser.naturalCompare(a.folderName, b.folderName)
        }.let { comparator ->
            if (settings.sortAscending) comparator else comparator.reversed()
        }

        val folders = allVideosDecorated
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
            .sortedWith(folderComparator)

        val seriesBaseComparator = when (settings.sortField) {
            SortField.NAME -> Comparator<SeriesGroup> { a, b ->
                SeriesParser.naturalCompare(a.title, b.title)
            }
            SortField.DATE -> compareBy<SeriesGroup> { group ->
                group.episodes.maxOfOrNull { it.dateModifiedSec } ?: 0L
            }
            SortField.SIZE -> compareBy<SeriesGroup> { group ->
                group.episodes.sumOf { it.sizeBytes }
            }
            SortField.DURATION -> compareBy<SeriesGroup> { group ->
                group.episodes.sumOf { it.durationMs }
            }
        }
        val seriesComparator = seriesBaseComparator.thenComparator { a, b ->
            SeriesParser.naturalCompare(a.title, b.title)
        }.let { comparator ->
            if (settings.sortAscending) comparator else comparator.reversed()
        }

        val series = if (settings.autoGroupSeries) {
            SeriesParser.buildSeriesGroups(accessibleVideos)
                .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.episodes.any { ep -> ep.displayName.lowercase().contains(q) } }
                .sortedWith(seriesComparator)
        } else {
            emptyList()
        }

        val byUri = (accessibleVideos + accessibleAudio).associateBy { it.uri }
        val continueList = historyList
            .filter { !it.watched && it.positionMs > 3000L }
            .mapNotNull { h -> byUri[h.uri]?.copy(history = h) }
            .take(15)

        val openFolder = nav.folderPath?.let { path ->
            if (FolderAccess.isContentAccessible(path, hidden, locked, unlocked)) {
                folders.firstOrNull { it.folderPath == path }
            } else null
        }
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
            totalHiddenCount = settings.hiddenFolders.size,
            lockedFolders = locked,
            unlockedFolders = unlocked
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    fun refresh() {
        viewModelScope.launch {
            isLoading.value = true
            val settings = app.settings.current
            val videos = scanner.scanVideos(settings.rootEnabled, settings.customRootFolders)
            val audio = scanner.scanAudio(settings.rootEnabled, settings.customRootFolders)
            rawVideos.value = videos
            rawAudio.value = audio
            isLoading.value = false
        }
    }

    fun selectTab(tab: LibraryTab) {
        selectedTab.value = tab
        activeFolderPath.value = null
        activeSeriesKey.value = null
        unlockedFolders.value = emptySet()
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun openFolder(folder: FolderGroup) {
        activeFolderPath.value = folder.folderPath
        activeSeriesKey.value = null
    }

    /** يُستدعى بعد نجاح التحقق من هوية الجهاز لفتح مجلد محمي خلال الجلسة الحالية. */
    fun openUnlockedFolder(path: String) {
        unlockedFolders.value = unlockedFolders.value + path
        activeFolderPath.value = path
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
        activeFolderPath.value?.let { path ->
            // عند الخروج من المجلد المحمي يُقفل مرة أخرى فوراً
            unlockedFolders.value = unlockedFolders.value - path
            activeFolderPath.value = null
            return true
        }
        if (searchQuery.value.isNotEmpty()) {
            searchQuery.value = ""
            return true
        }
        return false
    }

    /** قفل مجلد (يتطلب التحقق فقط عند فتحه أو إلغاء حمايته). */
    fun lockFolder(path: String) {
        app.settings.update { it.copy(lockedFolders = it.lockedFolders + path) }
        unlockedFolders.value = unlockedFolders.value - path
        if (activeFolderPath.value == path) activeFolderPath.value = null
        val key = activeSeriesKey.value
        if (key != null && key.startsWith("$path|")) activeSeriesKey.value = null
    }

    fun lockFolders(paths: Collection<String>) {
        if (paths.isEmpty()) return
        val pathSet = paths.toSet()
        app.settings.update { it.copy(lockedFolders = it.lockedFolders + pathSet) }
        unlockedFolders.value = unlockedFolders.value - pathSet
        if (activeFolderPath.value in pathSet) activeFolderPath.value = null
        val key = activeSeriesKey.value
        if (key != null && pathSet.any { key.startsWith("$it|") }) activeSeriesKey.value = null
    }

    /** إزالة الحماية نهائياً (يُستدعى بعد التحقق من الهوية). */
    fun removeFolderLock(path: String) {
        app.settings.update { it.copy(lockedFolders = it.lockedFolders - path) }
    }

    /** إعادة قفل كل المجلدات المحمية (عند مغادرة التطبيق). */
    fun relockAll() {
        unlockedFolders.value = emptySet()
        val path = activeFolderPath.value
        if (path != null && path in app.settings.current.lockedFolders) {
            activeFolderPath.value = null
        }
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

    fun markItemsWatched(items: List<MediaItemModel>, watched: Boolean) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entities = items.map { item ->
                val existing = historyDao.getByUri(item.uri)
                PlaybackHistoryEntity(
                    uri = item.uri,
                    displayName = item.displayName,
                    folderPath = item.folderPath,
                    positionMs = if (watched) 0L else (existing?.positionMs ?: 0L),
                    durationMs = item.durationMs,
                    watched = watched,
                    lastPlayedAt = existing?.lastPlayedAt ?: now,
                    audioLanguage = existing?.audioLanguage,
                    playbackSpeed = existing?.playbackSpeed ?: 1.0f,
                    isAudio = item.isAudio
                )
            }
            historyDao.upsertAll(entities)
        }
    }

    fun resetItemsProgress(items: List<MediaItemModel>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            historyDao.deleteByUris(items.map { it.uri })
        }
    }

    fun setSeriesSkipIntro(seriesKey: String, seconds: Int) {
        app.settings.update { s ->
            s.copy(seriesSkipIntroSeconds = s.seriesSkipIntroSeconds + (seriesKey to seconds.coerceIn(0, 300)))
        }
    }

    fun hideFolder(folderPath: String) {
        app.settings.update { it.copy(hiddenFolders = it.hiddenFolders + folderPath) }
        if (activeFolderPath.value == folderPath) {
            activeFolderPath.value = null
        }
    }

    fun hideFolders(folderPaths: Collection<String>) {
        if (folderPaths.isEmpty()) return
        val pathSet = folderPaths.toSet()
        app.settings.update { it.copy(hiddenFolders = it.hiddenFolders + pathSet) }
        if (activeFolderPath.value in pathSet) {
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
                .thenComparator { a, b -> SeriesParser.naturalCompare(a.displayName, b.displayName) }
            SortField.SIZE -> compareBy<MediaItemModel> { it.sizeBytes }
                .thenComparator { a, b -> SeriesParser.naturalCompare(a.displayName, b.displayName) }
            SortField.DURATION -> compareBy<MediaItemModel> { it.durationMs }
                .thenComparator { a, b -> SeriesParser.naturalCompare(a.displayName, b.displayName) }
        }
        return if (ascending) base else base.reversed()
    }

    private data class NavFilter(
        val loading: Boolean,
        val tab: LibraryTab,
        val query: String,
        val folderPath: String?,
        val seriesKey: String?,
        val unlockedFolders: Set<String>
    )
}
