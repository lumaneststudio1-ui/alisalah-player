package com.alisalah.player

import android.Manifest
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.Icon
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Rational
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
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
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.alisalah.player.data.settings.BackupPayload
import com.alisalah.player.media.FileClipboard
import com.alisalah.player.media.FileOperations
import com.alisalah.player.media.FolderGroup
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.TransferMode
import com.alisalah.player.media.TransferProgress
import com.alisalah.player.player.PipMath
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
class MainActivity : FragmentActivity() {
    private val libraryViewModel: LibraryViewModel by viewModels()
    private val app get() = application as PlayerApplication

    private var currentRoute by mutableStateOf(AppRoute.LIBRARY)
    private var previousRoute by mutableStateOf(AppRoute.LIBRARY)
    private var isInPipMode by mutableStateOf(false)
    private var hasMediaPermission by mutableStateOf(false)
    private var currentVideoWidth: Int = 16
    private var currentVideoHeight: Int = 9

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val player = PlayerHolder.getExistingPlayer() ?: return
            val jump = app.settings.current.doubleTapSeekSeconds * 1000L
            when (intent?.action) {
                ACTION_PIP_PLAY_PAUSE -> {
                    if (player.isPlaying) player.pause() else player.play()
                    updatePipParamsIfActive()
                }
                ACTION_PIP_REWIND -> player.seekTo((player.currentPosition - jump).coerceAtLeast(0L))
                ACTION_PIP_FORWARD -> player.seekTo((player.currentPosition + jump).coerceAtMost(player.duration.coerceAtLeast(0L)))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hasMediaPermission = checkMediaPermission()
        registerPipReceiver()
        handleIncomingIntent(intent)

        setContent {
            val settings by app.settings.settings.collectAsState()
            val darkTheme = isOneUiDark(settings.themeMode, isSystemInDarkTheme())
            SideEffect {
                if (currentRoute != AppRoute.PLAYER) {
                    WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !darkTheme
                        isAppearanceLightNavigationBars = !darkTheme
                    }
                }
            }
            val libraryState by libraryViewModel.uiState.collectAsState()
            val backgroundMode by PlayerHolder.isBackgroundMode.collectAsState()
            val isNowPlaying by PlayerHolder.isPlaying.collectAsState()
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
            var pendingBulkDelete by remember { mutableStateOf(false) }
            var fileClipboard by remember { mutableStateOf<FileClipboard?>(null) }
            var transferProgress by remember { mutableStateOf<TransferProgress?>(null) }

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
                    val bm = BiometricManager.from(this@MainActivity)
                    val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        BiometricManager.Authenticators.BIOMETRIC_WEAK or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL
                    } else {
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                    }
                    val canUseBiometricPrompt = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                        bm.canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS
                    if (canUseBiometricPrompt) {
                        val prompt = BiometricPrompt(
                            this@MainActivity,
                            ContextCompat.getMainExecutor(this@MainActivity),
                            object : BiometricPrompt.AuthenticationCallback() {
                                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                                    onVerified()
                                }

                                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON
                                    ) {
                                        Toast.makeText(this@MainActivity, errString, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                        val info = BiometricPrompt.PromptInfo.Builder()
                            .setTitle("مجلد محمي")
                            .setSubtitle("أكّد هويتك للمتابعة")
                            .setAllowedAuthenticators(authenticators)
                            .build()
                        runCatching { prompt.authenticate(info) }.onFailure {
                            Toast.makeText(this@MainActivity, "تعذر فتح شاشة التحقق", Toast.LENGTH_SHORT).show()
                        }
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

            val bulkDeleteLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (pendingBulkDelete) {
                    pendingBulkDelete = false
                    Toast.makeText(
                        this@MainActivity,
                        if (result.resultCode == RESULT_OK) "تم الحذف بنجاح" else "لم يتم حذف جميع الملفات",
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
                            deleteItemNormally(item)
                        }
                    }
                } else {
                    deleteItemNormally(item)
                }
            }

            val deleteItems: (List<MediaItemModel>, String?) -> Unit = { items, emptyFolderToRemove ->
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
                        if (!emptyFolderToRemove.isNullOrBlank() && failedRoot == 0 && fallback.isEmpty() && deleted > 0) {
                            runCatching {
                                RootShell.run("rmdir -- " + RootShell.shellQuote(emptyFolderToRemove), 10_000L)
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
                                pendingBulkDelete = true
                                bulkDeleteLauncher.launch(
                                    IntentSenderRequest.Builder(pi.intentSender).build()
                                )
                            }.onFailure {
                                pendingBulkDelete = false
                                Toast.makeText(
                                    this@MainActivity,
                                    if (deleted > 0) "تم حذف $deleted من ${items.size} ملف" else "تعذر الحذف",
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
                                if (deleted >= items.size) "تم الحذف بنجاح" else "تم حذف $deleted من ${items.size} ملف",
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
                            if (failedRoot == 0) "تم الحذف بنجاح" else "تم حذف $deleted من ${items.size} ملف",
                            Toast.LENGTH_SHORT
                        ).show()
                        delay(300)
                        libraryViewModel.refresh()
                    } else {
                        Toast.makeText(this@MainActivity, "تعذر الحذف", Toast.LENGTH_SHORT).show()
                    }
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
                            Toast.makeText(this@MainActivity, "تعذر تجهيز الملف للمشاركة", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    launchShare(Uri.parse(item.uri), item.displayName, mime)
                }
            }

            val shareItems: (List<MediaItemModel>, String) -> Unit = { items, subject ->
                if (items.size == 1) {
                    shareItem(items.first())
                } else {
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
                            Toast.makeText(this@MainActivity, "تعذر تجهيز الملفات للمشاركة", Toast.LENGTH_SHORT).show()
                        } else {
                            runCatching {
                                val clip = ClipData.newRawUri(subject, uris.first())
                                for (i in 1 until uris.size) clip.addItem(ClipData.Item(uris[i]))
                                val sendIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                    type = mime
                                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                                    putExtra(Intent.EXTRA_SUBJECT, subject)
                                    clipData = clip
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(Intent.createChooser(sendIntent, "مشاركة $subject"))
                            }.onFailure {
                                Toast.makeText(this@MainActivity, "تعذرت المشاركة", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }

            val renameItem: (MediaItemModel, String) -> Unit = { item, newFileName ->
                lifecycleScope.launch {
                    val oldPath = item.localPath
                    var renamed = false
                    if (settings.rootEnabled && !oldPath.isNullOrBlank()) {
                        val parent = oldPath.substringBeforeLast('/', "")
                        val newPath = if (parent.isNotBlank()) "$parent/$newFileName" else newFileName
                        renamed = RootShell.renamePath(oldPath, newPath)
                        if (renamed) {
                            runCatching {
                                MediaScannerConnection.scanFile(
                                    this@MainActivity,
                                    arrayOf(oldPath, newPath),
                                    null,
                                    null
                                )
                            }
                        }
                    }
                    if (!renamed && !item.isRootFile) {
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, newFileName)
                        }
                        renamed = runCatching {
                            contentResolver.update(Uri.parse(item.uri), values, null, null) > 0
                        }.getOrDefault(false)
                    }
                    Toast.makeText(
                        this@MainActivity,
                        if (renamed) "تمت إعادة التسمية" else "تعذرت إعادة التسمية (فعّل وضع الروت للملفات المحمية)",
                        Toast.LENGTH_SHORT
                    ).show()
                    if (renamed) {
                        delay(250)
                        libraryViewModel.refresh()
                    }
                }
            }

            val renameFolder: (FolderGroup, String) -> Unit = { folder, newName ->
                lifecycleScope.launch {
                    if (!settings.rootEnabled) {
                        Toast.makeText(
                            this@MainActivity,
                            "إعادة تسمية المجلدات تتطلب تفعيل وضع الروت من الإعدادات",
                            Toast.LENGTH_LONG
                        ).show()
                        return@launch
                    }
                    val oldPath = folder.folderPath.trimEnd('/')
                    val parent = oldPath.substringBeforeLast('/', "")
                    val newPath = "$parent/$newName"
                    val ok = RootShell.renamePath(oldPath, newPath)
                    if (ok) {
                        runCatching {
                            MediaScannerConnection.scanFile(
                                this@MainActivity,
                                arrayOf(oldPath, newPath),
                                null,
                                null
                            )
                        }
                        Toast.makeText(this@MainActivity, "تمت إعادة تسمية المجلد", Toast.LENGTH_SHORT).show()
                        delay(300)
                        libraryViewModel.refresh()
                    } else {
                        Toast.makeText(this@MainActivity, "تعذرت إعادة تسمية المجلد", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            val executePasteTo: (String) -> Unit = { destDir ->
                val clip = fileClipboard
                if (clip != null && !clip.isEmpty && transferProgress == null) {
                    lifecycleScope.launch {
                        val result = FileOperations.executeTransfer(
                            context = this@MainActivity,
                            clipboard = clip,
                            destDirRaw = destDir,
                            rootEnabled = settings.rootEnabled,
                            onProgress = { prog -> transferProgress = prog }
                        )
                        transferProgress = null

                        // نقل سجل المشاهدة لملفات الروت عند القص
                        if (result.movedRootPairs.isNotEmpty()) {
                            val dao = app.database.historyDao()
                            for ((oldUri, newUri) in result.movedRootPairs) {
                                val old = dao.getByUri(oldUri) ?: continue
                                dao.upsert(
                                    old.copy(
                                        uri = newUri,
                                        folderPath = newUri.removePrefix(MediaItemModel.ROOT_URI_PREFIX)
                                            .substringBeforeLast('/', old.folderPath)
                                    )
                                )
                                dao.deleteByUri(oldUri)
                            }
                        }

                        val summary = when {
                            result.errorMessage != null && result.succeeded == 0 -> result.errorMessage
                            result.succeeded > 0 && result.failed == 0 && result.skipped == 0 ->
                                if (clip.mode == TransferMode.COPY) "تم النسخ بنجاح (${result.succeeded})"
                                else "تم النقل بنجاح (${result.succeeded})"
                            result.succeeded > 0 || result.skipped > 0 || result.failed > 0 ->
                                buildString {
                                    append(if (clip.mode == TransferMode.COPY) "نُسخ ${result.succeeded}" else "نُقل ${result.succeeded}")
                                    if (result.skipped > 0) append(" • تخطّي ${result.skipped}")
                                    if (result.failed > 0) append(" • فشل ${result.failed}")
                                    result.errorMessage?.let { append(" ($it)") }
                                }
                            else -> "لم يتم تنفيذ أي عملية"
                        }
                        Toast.makeText(this@MainActivity, summary, Toast.LENGTH_LONG).show()
                        if (result.succeeded > 0 || (result.failed == 0 && result.skipped > 0)) {
                            fileClipboard = null
                            delay(300)
                            libraryViewModel.refresh()
                        }
                    }
                }
            }

            LaunchedEffect(hasMediaPermission, settings.rootEnabled, settings.customRootFolders) {
                if (hasMediaPermission) {
                    libraryViewModel.refresh()
                }
            }

            // طلب إذن الإشعارات عند التحديث على أندرويد 13+ ليظهر إشعار التحكم في الخلفية
            LaunchedEffect(hasMediaPermission) {
                if (hasMediaPermission &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                }
            }

            val leavePlayerToLibrary: () -> Unit = {
                val player = PlayerHolder.getExistingPlayer()
                PlayerHolder.isForegroundVideoVisible = false
                PlayerHolder.setVideoTrackEnabled(false)
                if (settings.backgroundPlayOnHome && player != null && (player.isPlaying || player.playWhenReady)) {
                    PlayerHolder.setBackgroundMode(true)
                    startPlaybackService()
                } else if (!backgroundMode) {
                    player?.pause()
                }
                currentRoute = AppRoute.LIBRARY
            }

            BackHandler {
                when (currentRoute) {
                    AppRoute.SETTINGS -> currentRoute = previousRoute
                    AppRoute.PLAYER -> leavePlayerToLibrary()
                    AppRoute.LIBRARY -> {
                        if (!libraryViewModel.navigateUp()) {
                            finish()
                        }
                    }
                }
            }

            val activeMediaItem = currentPlaylist.getOrNull(currentIdx)
            val nowPlayingTitle = if (activeMediaItem != null && (backgroundMode || isNowPlaying)) {
                activeMediaItem.titleWithoutExt.ifBlank { activeMediaItem.displayName }
            } else null
            val nowPlayingHasNext = PlayerHolder.computeNextIndex(
                repeatMode = settings.repeatMode,
                shuffleEnabled = settings.shuffleEnabled
            ) != null

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AliSalahPlayerTheme(themeMode = settings.themeMode, amoledDark = settings.amoledDark) {
                    when (currentRoute) {
                        AppRoute.LIBRARY -> LibraryScreen(
                            state = libraryState,
                            settings = settings,
                            hasPermission = hasMediaPermission,
                            nowPlayingTitle = nowPlayingTitle,
                            nowPlayingIsPlaying = isNowPlaying,
                            nowPlayingHasNext = nowPlayingHasNext,
                            clipboard = fileClipboard,
                            transferProgress = transferProgress,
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
                                PlayerHolder.isForegroundVideoVisible = true
                                PlayerHolder.setVideoTrackEnabled(true)
                                PlayerHolder.setPlaylist(items, index)
                                startPlaybackService()
                                currentRoute = AppRoute.PLAYER
                            },
                            onToggleWatched = libraryViewModel::toggleWatched,
                            onResetProgress = libraryViewModel::resetProgress,
                            onHideFolder = libraryViewModel::hideFolder,
                            onHideFolders = { paths ->
                                libraryViewModel.hideFolders(paths)
                                Toast.makeText(this@MainActivity, "تم إخفاء ${paths.size} مجلد", Toast.LENGTH_SHORT).show()
                            },
                            onOpenLockedFolder = { folder ->
                                requestDeviceAuth { libraryViewModel.openUnlockedFolder(folder.folderPath) }
                            },
                            onLockFolder = { path ->
                                libraryViewModel.lockFolder(path)
                                Toast.makeText(this@MainActivity, "تم قفل المجلد", Toast.LENGTH_SHORT).show()
                            },
                            onLockFolders = { paths ->
                                libraryViewModel.lockFolders(paths)
                                Toast.makeText(this@MainActivity, "تم قفل ${paths.size} مجلد", Toast.LENGTH_SHORT).show()
                            },
                            onRequestRemoveFolderLock = { path ->
                                requestDeviceAuth {
                                    libraryViewModel.removeFolderLock(path)
                                    Toast.makeText(this@MainActivity, "تم إلغاء حماية المجلد", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onShareItem = shareItem,
                            onDeleteItem = deleteItem,
                            onShareFolder = { folder -> shareItems(folder.items, folder.folderName) },
                            onDeleteFolder = { folder -> deleteItems(folder.items, folder.folderPath) },
                            onShareItems = { items -> shareItems(items, "${items.size} ملف") },
                            onDeleteItems = { items -> deleteItems(items, null) },
                            onCopyItems = { items ->
                                if (items.isNotEmpty()) {
                                    fileClipboard = FileClipboard(TransferMode.COPY, items = items)
                                    Toast.makeText(this@MainActivity, "تم النسخ — افتح المجلد الوجهة واضغط لصق", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onCutItems = { items ->
                                if (items.isNotEmpty()) {
                                    fileClipboard = FileClipboard(TransferMode.CUT, items = items)
                                    Toast.makeText(this@MainActivity, "تم القص — افتح المجلد الوجهة واضغط لصق", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onCopyFolders = { folders ->
                                if (folders.isNotEmpty()) {
                                    fileClipboard = FileClipboard(TransferMode.COPY, folders = folders)
                                    val msg = if (folders.size == 1) "تم نسخ المجلد — اختر وجهة اللصق"
                                    else "تم نسخ ${folders.size} مجلدات — اختر وجهة اللصق"
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onCutFolders = { folders ->
                                if (folders.isNotEmpty()) {
                                    fileClipboard = FileClipboard(TransferMode.CUT, folders = folders)
                                    val msg = if (folders.size == 1) "تم قص المجلد — اختر وجهة اللصق"
                                    else "تم قص ${folders.size} مجلدات — اختر وجهة اللصق"
                                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            onPasteTo = executePasteTo,
                            onClearClipboard = { fileClipboard = null },
                            onMarkItemsWatched = libraryViewModel::markItemsWatched,
                            onResetItemsProgress = libraryViewModel::resetItemsProgress,
                            onSetSeriesSkipIntro = libraryViewModel::setSeriesSkipIntro,
                            onRenameItem = renameItem,
                            onRenameFolder = renameFolder,
                            onOpenStreamUrl = { url -> openExternalUri(Uri.parse(url)) },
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
                                PlayerHolder.isForegroundVideoVisible = true
                                PlayerHolder.setVideoTrackEnabled(true)
                                currentRoute = AppRoute.PLAYER
                            },
                            onToggleNowPlaying = {
                                val player = PlayerHolder.getExistingPlayer() ?: return@LibraryScreen
                                if (player.isPlaying) {
                                    player.pause()
                                } else {
                                    PlayerHolder.setBackgroundMode(true)
                                    startPlaybackService()
                                    player.play()
                                }
                            },
                            onNextNowPlaying = {
                                val nextIdx = PlayerHolder.computeNextIndex(
                                    repeatMode = settings.repeatMode,
                                    shuffleEnabled = settings.shuffleEnabled
                                ) ?: return@LibraryScreen
                                PlayerHolder.requestSkipTo(this@MainActivity, nextIdx)
                            },
                            onCloseNowPlaying = {
                                PlayerHolder.stopPlaybackAndClear()
                                stopService(Intent(this@MainActivity, PlaybackService::class.java))
                            }
                        )

                        AppRoute.PLAYER -> PlayerScreen(
                            settings = settings,
                            isInPipMode = isInPipMode,
                            onUpdateSettings = { transform -> app.settings.update(transform) },
                            onVideoSizeChanged = { w, h ->
                                currentVideoWidth = w
                                currentVideoHeight = h
                                updatePipParamsIfActive()
                            },
                            onEnterPip = { enterPipIfSupported() },
                            onEnterBackgroundAudio = {
                                PlayerHolder.isForegroundVideoVisible = false
                                PlayerHolder.setVideoTrackEnabled(false)
                                PlayerHolder.setBackgroundMode(true)
                                startPlaybackService()
                                currentRoute = AppRoute.LIBRARY
                            },
                            onOpenSettings = {
                                previousRoute = AppRoute.PLAYER
                                currentRoute = AppRoute.SETTINGS
                            },
                            onBack = leavePlayerToLibrary
                        )

                        AppRoute.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onUpdate = { transform -> app.settings.update(transform) },
                            onExportBackupJson = {
                                val history = app.database.historyDao().getAll()
                                BackupPayload(
                                    settings = app.settings.current,
                                    history = history,
                                    includesHistory = true
                                ).toJson()
                            },
                            onImportBackupJson = { json ->
                                runCatching {
                                    val payload = BackupPayload.fromJson(json)
                                    app.settings.importJson(payload.settings.toJson()).getOrThrow()
                                    if (payload.includesHistory && payload.history.isNotEmpty()) {
                                        app.database.historyDao().upsertAll(payload.history)
                                    }
                                    payload.history.size
                                }
                            },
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

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (currentRoute == AppRoute.PLAYER && !isInPipMode && event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    PlayerHolder.emitVolumeKey(+1)
                    return true
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    PlayerHolder.emitVolumeKey(-1)
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        if (currentRoute == AppRoute.PLAYER) {
            PlayerHolder.isForegroundVideoVisible = true
            PlayerHolder.setVideoTrackEnabled(true)
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val player = PlayerHolder.getExistingPlayer()
        val active = player != null && (player.isPlaying || player.playWhenReady)
        if (!active) return
        if (app.settings.current.backgroundPlayOnHome) {
            PlayerHolder.isForegroundVideoVisible = false
            PlayerHolder.setVideoTrackEnabled(false)
            PlayerHolder.setBackgroundMode(true)
            startPlaybackService()
        } else if (currentRoute == AppRoute.PLAYER &&
            app.settings.current.autoPipOnExit &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        ) {
            enterPipIfSupported()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            if (!isInPipMode) {
                PlayerHolder.isForegroundVideoVisible = false
                PlayerHolder.setVideoTrackEnabled(false)
            }
            libraryViewModel.relockAll()
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            PlayerHolder.isForegroundVideoVisible = true
            PlayerHolder.setVideoTrackEnabled(true)
            updatePipParamsIfActive()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipActionReceiver) }
        super.onDestroy()
        val player = PlayerHolder.getExistingPlayer()
        val keepPlaying = PlayerHolder.isBackgroundMode.value ||
            (app.settings.current.backgroundPlayOnHome && player != null && (player.isPlaying || player.playWhenReady))
        if (isFinishing && !keepPlaying) {
            PlayerHolder.releaseAll()
            stopService(Intent(this, PlaybackService::class.java))
        }
    }

    private fun registerPipReceiver() {
        val filter = IntentFilter().apply {
            addAction(ACTION_PIP_PLAY_PAUSE)
            addAction(ACTION_PIP_REWIND)
            addAction(ACTION_PIP_FORWARD)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                pipActionReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
    }

    private fun buildPipParams(): PictureInPictureParams? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val (num, den) = PipMath.clampedAspectRatio(currentVideoWidth, currentVideoHeight)
        val playing = PlayerHolder.getExistingPlayer()?.isPlaying == true
        val actions = listOf(
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_rew),
                "ترجيع",
                "ترجيع",
                PendingIntent.getBroadcast(
                    this, 10, Intent(ACTION_PIP_REWIND).setPackage(packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            ),
            RemoteAction(
                Icon.createWithResource(
                    this,
                    if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
                ),
                if (playing) "إيقاف" else "تشغيل",
                if (playing) "إيقاف مؤقت" else "تشغيل",
                PendingIntent.getBroadcast(
                    this, 11, Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            ),
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_ff),
                "تقديم",
                "تقديم",
                PendingIntent.getBroadcast(
                    this, 12, Intent(ACTION_PIP_FORWARD).setPackage(packageName),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        )
        return PictureInPictureParams.Builder()
            .setAspectRatio(Rational(num, den))
            .setActions(actions)
            .build()
    }

    private fun updatePipParamsIfActive() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPipMode) {
            buildPipParams()?.let { runCatching { setPictureInPictureParams(it) } }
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
        val isHttp = uri.scheme == "http" || uri.scheme == "https"
        val displayName = if (isHttp) {
            uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: uri.host ?: "بث مباشر"
        } else {
            queryDisplayName(uri) ?: uri.lastPathSegment ?: "ملف وسائط"
        }
        val dotIdx = displayName.lastIndexOf('.')
        val titleWithoutExt = if (dotIdx > 0) displayName.substring(0, dotIdx) else displayName
        val ext = if (dotIdx > 0) displayName.substring(dotIdx + 1).lowercase() else ""
        val mime = mimeOverride
            ?: if (isHttp) {
                when (ext) {
                    "mp3", "m4a", "aac", "flac", "ogg", "opus", "wav" -> "audio/*"
                    else -> "video/*"
                }
            } else {
                contentResolver.getType(uri) ?: "video/*"
            }
        val item = MediaItemModel(
            id = uri.hashCode().toLong(),
            uri = uri.toString(),
            displayName = displayName,
            titleWithoutExt = titleWithoutExt,
            extension = ext,
            folderPath = "",
            folderName = if (isHttp) "بث مباشر" else "ملف خارجي",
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
            buildPipParams()?.let { params ->
                runCatching { enterPictureInPictureMode(params) }
            }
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

    companion object {
        private const val ACTION_PIP_PLAY_PAUSE = "com.alisalah.player.PIP_PLAY_PAUSE"
        private const val ACTION_PIP_REWIND = "com.alisalah.player.PIP_REWIND"
        private const val ACTION_PIP_FORWARD = "com.alisalah.player.PIP_FORWARD"
    }
}
