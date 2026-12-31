package com.alisalah.player

import android.Manifest
import android.app.KeyguardManager
import android.app.PictureInPictureParams
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Rational
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.alisalah.player.media.FolderGroup
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.player.PlaybackService
import com.alisalah.player.player.PlayerHolder
import com.alisalah.player.root.RootMediaCache
import com.alisalah.player.root.RootShell
import com.alisalah.player.ui.library.LibraryScreen
import com.alisalah.player.ui.library.LibraryViewModel
import com.alisalah.player.ui.player.PlayerScreen
import com.alisalah.player.ui.settings.SettingsScreen
import com.alisalah.player.ui.theme.AliSalahPlayerTheme
import com.alisalah.player.ui.theme.isOneUiDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AppRoute {
    LIBRARY, PLAYER, SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
class MainActivity : ComponentActivity() {
    private val libraryViewModel: LibraryViewModel by viewModels()
    private val app get() = application as PlayerApplication

    private var currentRoute by mutableStateOf(AppRoute.LIBRARY)
    private var previousRoute by mutableStateOf(AppRoute.LIBRARY)
    private var isInPipMode by mutableStateOf(false)
    private var hasMediaPermission by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hasMediaPermission = checkMediaPermission()
        handleIncomingIntent(intent)

        setContent {
            val settings by app.settings.settings.collectAsState()
            val darkTheme = isOneUiDark(settings.themeMode, isSystemInDarkTheme())
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            val libraryState by libraryViewModel.uiState.collectAsState()
            val backgroundMode by PlayerHolder.isBackgroundMode.collectAsState()
            val currentPlaylist by PlayerHolder.playlist.collectAsState()
            val currentIdx by PlayerHolder.currentIndex.collectAsState()

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                hasMediaPermission = checkMediaPermission()
                if (hasMediaPermission) {
                    libraryViewModel.refresh()
                }
            }

            val openDocumentLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    openExternalUri(uri)
                }
            }

            var pendingAuthAction by remember { mutableStateOf<(() -> Unit)?>(null) }
            var pendingDelete by remember { mutableStateOf(false) }
            var pendingFolderDelete by remember { mutableStateOf(false) }

            val deviceAuthLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val action = pendingAuthAction
                pendingAuthAction = null
                if (result.resultCode == RESULT_OK && action != null) {
                    action()
                } else if (result.resultCode != RESULT_OK) {
                    Toast.makeText(this@MainActivity, "لم يتم التحقق من الهوية", Toast.LENGTH_SHORT).show()
                }
            }

            val requestDeviceAuth: (() -> Unit) -> Unit = { onVerified ->
                val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (km == null || !km.isDeviceSecure) {
                    Toast.makeText(
                        this@MainActivity,
                        "فعّل قفل الشاشة (رمز / نمط / بصمة) أولاً لحماية المجلدات",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    val intent = km.createConfirmDeviceCredentialIntent(
                        "مجلد محمي",
                        "أكّد هويتك للمتابعة"
                    )
                    if (intent != null) {
                        pendingAuthAction = onVerified
                        runCatching { deviceAuthLauncher.launch(intent) }
                            .onFailure {
                                pendingAuthAction = null
                                Toast.makeText(this@MainActivity, "تعذر فتح شاشة التحقق", Toast.LENGTH_SHORT).show()
                            }
                    } else {
                        Toast.makeText(this@MainActivity, "تعذر فتح شاشة التحقق", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            val deleteLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (pendingDelete) {
                    pendingDelete = false
                    if (result.resultCode == RESULT_OK) {
                        Toast.makeText(this@MainActivity, "تم حذف الملف", Toast.LENGTH_SHORT).show()
                        libraryViewModel.refresh()
                    }
                }
            }

            val folderDeleteLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (pendingFolderDelete) {
                    pendingFolderDelete = false
                    Toast.makeText(
                        this@MainActivity,
                        if (result.resultCode == RESULT_OK) "تم حذف المجلد" else "لم يتم حذف جميع الملفات",
                        Toast.LENGTH_SHORT
                    ).show()
                    if (result.resultCode == RESULT_OK) libraryViewModel.refresh()
                }
            }

            val deleteItemNormally: (MediaItemModel) -> Unit = { item ->
                val uri = Uri.parse(item.uri)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    runCatching {
                        val pi = MediaStore.createDeleteRequest(contentResolver, listOf(uri))
                        pendingDelete = true
                        deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                    }.onFailure {
                        pendingDelete = false
                        Toast.makeText(this@MainActivity, "تعذر حذف الملف", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    lifecycleScope.launch {
                        val ok = runCatching { contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)
                        Toast.makeText(
                            this@MainActivity,
                            if (ok) "تم حذف الملف" else "تعذر حذف الملف",
                            Toast.LENGTH_SHORT
                        ).show()
                        if (ok) libraryViewModel.refresh()
                    }
                }
            }

            val deleteItem: (MediaItemModel) -> Unit = { item ->
                val localPath = item.localPath
                if (settings.rootEnabled && !localPath.isNullOrBlank()) {
                    lifecycleScope.launch {
                        val ok = RootShell.deleteFile(localPath)
                        if (ok) {
                            runCatching {
                                MediaScannerConnection.scanFile(
                                    this@MainActivity,
                                    arrayOf(localPath),
                                    null,
                                    null
                                )
                            }
                            if (!item.isRootFile) {
                                runCatching { contentResolver.delete(Uri.parse(item.uri), null, null) }
                            }
                            Toast.makeText(this@MainActivity, "تم حذف الملف", Toast.LENGTH_SHORT).show()
                            delay(300)
                            libraryViewModel.refresh()
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                "تعذر الحذف المباشر — محاولة الطريقة العادية",
                                Toast.LENGTH_SHORT
                            ).show()
                            deleteItemNormally(item)
                        }
                    }
                } else {
                    deleteItemNormally(item)
                }
            }

            val launchShare: (Uri, String, String) -> Unit = { uri, name, mime ->
                runCatching {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, name)
                        clipData = ClipData.newRawUri(name, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(sendIntent, "مشاركة الملف"))
                }.onFailure {
                    Toast.makeText(this@MainActivity, "تعذرت المشاركة", Toast.LENGTH_SHORT).show()
                }
            }

            val shareItem: (MediaItemModel) -> Unit = { item ->
                val mime = item.mimeType.ifBlank { if (item.isAudio) "audio/*" else "video/*" }
                if (item.isRootFile) {
                    lifecycleScope.launch {
                        val cached = RootMediaCache.prepare(this@MainActivity, item)
                        if (cached != null) {
                            runCatching {
                                val shareUri = FileProvider.getUriForFile(
                                    this@MainActivity,
                                    "${this@MainActivity.packageName}.files",
                                    cached
                                )
                                launchShare(shareUri, item.displayName, mime)
                            }.onFailure {
                                Toast.makeText(this@MainActivity, "تعذرت المشاركة", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(
                                this@MainActivity,
                                "تعذر تجهيز الملف للمشاركة",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                } else {
                    launchShare(Uri.parse(item.uri), item.displayName, mime)
                }
            }

            val shareFolder: (FolderGroup) -> Unit = { folder ->
                val items = folder.items
                val mime = when {
                    items.all { it.isAudio } -> "audio/*"
                    items.none { it.isAudio } -> "video/*"
                    else -> "*/*"
                }
                lifecycleScope.launch {
                    val uris = ArrayList<Uri>()
                    for (item in items) {
                        if (item.isRootFile) {
                            val cached = RootMediaCache.prepare(this@MainActivity, item)
                            if (cached != null) {
                                runCatching {
                                    uris += FileProvider.getUriForFile(
                                        this@MainActivity,
                                        "${this@MainActivity.packageName}.files",
                                        cached
                                    )
                                }
                            }
                        } else {
                            runCatching { uris += Uri.parse(item.uri) }
                        }
                    }
                    if (uris.isEmpty()) {
                        Toast.makeText(
                            this@MainActivity,
                            "تعذر تجهيز الملفات للمشاركة",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        runCatching {
                            val clip = ClipData.newRawUri(folder.folderName, uris.first())
                            for (i in 1 until uris.size) clip.addItem(ClipData.Item(uris[i]))
                            val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                type = mime
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                putExtra(Intent.EXTRA_SUBJECT, folder.folderName)
                                clipData = clip
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(sendIntent, "مشاركة ${folder.folderName}"))
                        }.onFailure {
                            Toast.makeText(this@MainActivity, "تعذرت المشاركة", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            val deleteFolder: (FolderGroup) -> Unit = { folder ->
                val items = folder.items
                lifecycleScope.launch {
                    val fallback = ArrayList<MediaItemModel>()
                    var deleted = 0
                    var failedRoot = 0
                    if (settings.rootEnabled) {
                        for (item in items) {
                            val path = item.localPath
                            if (!path.isNullOrBlank()) {
                                val ok = RootShell.deleteFile(path)
                                if (ok) {
                                    deleted++
                                    runCatching {
                                        MediaScannerConnection.scanFile(
                                            this@MainActivity,
                                            arrayOf(path),
                                            null,
                                            null
                                        )
                                    }
                                } else if (item.isRootFile) {
                                    failedRoot++
                                } else {
                                    fallback += item
                                }
                            } else if (item.isRootFile) {
                                failedRoot++
                            } else {
                                fallback += item
                            }
                        }
                        if (failedRoot == 0 && fallback.isEmpty() && deleted > 0) {
                            runCatching {
                                RootShell.run("rmdir -- " + RootShell.shellQuote(folder.folderPath), 10_000L)
                            }
                        }
                    } else {
                        fallback.addAll(items)
                    }

                    val fallbackUris = fallback.map { Uri.parse(it.uri) }
                    if (fallbackUris.isNotEmpty()) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            runCatching {
                                val pi = MediaStore.createDeleteRequest(contentResolver, fallbackUris)
                                pendingFolderDelete = true
                                folderDeleteLauncher.launch(
                                    IntentSenderRequest.Builder(pi.intentSender).build()
                                )
                            }.onFailure {
                                pendingFolderDelete = false
                                Toast.makeText(
                                    this@MainActivity,
                                    if (deleted > 0) "تم حذف $deleted من ${items.size} ملف" else "تعذر حذف المجلد",
                                    Toast.LENGTH_SHORT
                                ).show()
                                if (deleted > 0) libraryViewModel.refresh()
                            }
                        } else {
                            var okCount = 0
                            for (uri in fallbackUris) {
                                if (runCatching { contentResolver.delete(uri, null, null) > 0 }.getOrDefault(false)) {
                                    okCount++
                                }
                            }
                            deleted += okCount
                            Toast.makeText(
                                this@MainActivity,
                                if (deleted >= items.size) "تم حذف المجلد" else "تم حذف $deleted من ${items.size} ملف",
                                Toast.LENGTH_SHORT
                            ).show()
                            if (deleted > 0) {
                                delay(300)
                                libraryViewModel.refresh()
                            }
                        }
                    } else if (deleted > 0) {
                        Toast.makeText(
                            this@MainActivity,
                            if (failedRoot == 0) "تم حذف المجلد" else "تم حذف $deleted من ${items.size} ملف",
                            Toast.LENGTH_SHORT
                        ).show()
                        delay(300)
                        libraryViewModel.refresh()
                    } else {
                        Toast.makeText(this@MainActivity, "تعذر حذف المجلد", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            LaunchedEffect(hasMediaPermission, settings.rootEnabled) {
                if (hasMediaPermission) {
                    libraryViewModel.refresh()
                }
            }

            BackHandler {
                when (currentRoute) {
                    AppRoute.SETTINGS -> currentRoute = previousRoute
                    AppRoute.PLAYER -> {
                        if (!backgroundMode) {
                            PlayerHolder.getExistingPlayer()?.pause()
                        }
                        currentRoute = AppRoute.LIBRARY
                    }
                    AppRoute.LIBRARY -> {
                        if (!libraryViewModel.navigateUp()) {
                            finish()
                        }
                    }
                }
            }

            val nowPlayingTitle = if (backgroundMode) {
                currentPlaylist.getOrNull(currentIdx)?.titleWithoutExt
            } else null

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AliSalahPlayerTheme(themeMode = settings.themeMode) {
                    when (currentRoute) {
                        AppRoute.LIBRARY -> LibraryScreen(
                            state = libraryState,
                            settings = settings,
                            hasPermission = hasMediaPermission,
                            nowPlayingTitle = nowPlayingTitle,
                            onRequestPermission = {
                                permissionLauncher.launch(requiredPermissions())
                            },
                            onSelectTab = libraryViewModel::selectTab,
                            onSearchChange = libraryViewModel::updateSearch,
                            onOpenFolder = libraryViewModel::openFolder,
                            onOpenSeries = libraryViewModel::openSeries,
                            onNavigateUp = { libraryViewModel.navigateUp() },
                            onRefresh = libraryViewModel::refresh,
                            onPlayQueue = { items, index ->
                                PlayerHolder.setBackgroundMode(false)
                                PlayerHolder.setPlaylist(items, index)
                                startPlaybackService()
                                currentRoute = AppRoute.PLAYER
                            },
                            onToggleWatched = libraryViewModel::toggleWatched,
                            onResetProgress = libraryViewModel::resetProgress,
                            onHideFolder = libraryViewModel::hideFolder,
                            onOpenLockedFolder = { folder ->
                                requestDeviceAuth { libraryViewModel.openUnlockedFolder(folder.folderPath) }
                            },
                            onLockFolder = { path ->
                                libraryViewModel.lockFolder(path)
                                Toast.makeText(this@MainActivity, "تم قفل المجلد", Toast.LENGTH_SHORT).show()
                            },
                            onRequestRemoveFolderLock = { path ->
                                requestDeviceAuth {
                                    libraryViewModel.removeFolderLock(path)
                                    Toast.makeText(this@MainActivity, "تم إلغاء حماية المجلد", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onShareItem = shareItem,
                            onDeleteItem = deleteItem,
                            onShareFolder = shareFolder,
                            onDeleteFolder = deleteFolder,
                            onUpdateSort = libraryViewModel::updateSort,
                            onOpenExternalFile = {
                                openDocumentLauncher.launch(arrayOf("video/*", "audio/*"))
                            },
                            onOpenSettings = {
                                previousRoute = AppRoute.LIBRARY
                                currentRoute = AppRoute.SETTINGS
                            },
                            onResumeNowPlaying = {
                                PlayerHolder.setBackgroundMode(false)
                                currentRoute = AppRoute.PLAYER
                            }
                        )

                        AppRoute.PLAYER -> PlayerScreen(
                            settings = settings,
                            isInPipMode = isInPipMode,
                            onUpdateSettings = { transform -> app.settings.update(transform) },
                            onEnterPip = { enterPipIfSupported() },
                            onEnterBackgroundAudio = {
                                PlayerHolder.setBackgroundMode(true)
                                startPlaybackService()
                                currentRoute = AppRoute.LIBRARY
                            },
                            onOpenSettings = {
                                previousRoute = AppRoute.PLAYER
                                currentRoute = AppRoute.SETTINGS
                            },
                            onBack = {
                                if (!backgroundMode) {
                                    PlayerHolder.getExistingPlayer()?.pause()
                                }
                                currentRoute = AppRoute.LIBRARY
                            }
                        )

                        AppRoute.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onUpdate = { transform -> app.settings.update(transform) },
                            onExportJson = { app.settings.exportJson() },
                            onImportJson = { json -> app.settings.importJson(json) },
                            onResetSettings = { app.settings.reset() },
                            onClearHistory = {
                                lifecycleScope.launch { app.database.historyDao().clearAll() }
                            },
                            onRemoveFolderLock = { path ->
                                requestDeviceAuth {
                                    libraryViewModel.removeFolderLock(path)
                                    Toast.makeText(this@MainActivity, "تم إلغاء حماية المجلد", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onBack = { currentRoute = previousRoute }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (currentRoute == AppRoute.PLAYER) {
            val player = PlayerHolder.getExistingPlayer()
            if (player?.isPlaying == true) {
                if (app.settings.current.autoPipOnExit && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    enterPipIfSupported()
                } else if (app.settings.current.backgroundPlayOnHome) {
                    PlayerHolder.setBackgroundMode(true)
                    startPlaybackService()
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            // إعادة قفل المجلدات المحمية فور مغادرة التطبيق
            libraryViewModel.relockAll()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing && !PlayerHolder.isBackgroundMode.value) {
            PlayerHolder.releaseAll()
            stopService(Intent(this, PlaybackService::class.java))
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(PlaybackService.EXTRA_OPEN_PLAYER, false)) {
            if (PlayerHolder.playlist.value.isNotEmpty()) {
                PlayerHolder.setBackgroundMode(false)
                currentRoute = AppRoute.PLAYER
            }
            return
        }
        val uri = intent.data ?: return
        if (intent.action == Intent.ACTION_VIEW) {
            openExternalUri(uri, intent.type)
        }
    }

    private fun openExternalUri(uri: Uri, mimeOverride: String? = null) {
        val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "ملف وسائط"
        val dotIdx = displayName.lastIndexOf('.')
        val titleWithoutExt = if (dotIdx > 0) displayName.substring(0, dotIdx) else displayName
        val ext = if (dotIdx > 0) displayName.substring(dotIdx + 1).lowercase() else ""
        val mime = mimeOverride ?: contentResolver.getType(uri) ?: "video/*"
        val item = MediaItemModel(
            id = uri.hashCode().toLong(),
            uri = uri.toString(),
            displayName = displayName,
            titleWithoutExt = titleWithoutExt,
            extension = ext,
            folderPath = "",
            folderName = "ملف خارجي",
            durationMs = 0L,
            sizeBytes = 0L,
            dateModifiedSec = 0L,
            width = 0,
            height = 0,
            isAudio = mime.startsWith("audio/"),
            mimeType = mime
        )
        PlayerHolder.setBackgroundMode(false)
        PlayerHolder.setPlaylist(listOf(item), 0)
        startPlaybackService()
        currentRoute = AppRoute.PLAYER
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    private fun startPlaybackService() {
        val intent = Intent(this, PlaybackService::class.java)
        runCatching { startService(intent) }
    }

    private fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_AUDIO,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    private fun checkMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }
}
