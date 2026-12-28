package com.alisalah.player.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.media.AudioManager
import android.net.Uri
import android.util.TypedValue
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.alisalah.player.PlayerApplication
import com.alisalah.player.data.db.PlaybackHistoryEntity
import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.DecoderMode
import com.alisalah.player.data.settings.EqPreset
import com.alisalah.player.data.settings.OrientationSetting
import com.alisalah.player.data.settings.ResizeModeSetting
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.MediaScanner
import com.alisalah.player.media.TrackOption
import com.alisalah.player.player.PlayerHolder
import com.alisalah.player.ui.theme.AmberBoost
import com.alisalah.player.ui.theme.CyanPrimary
import com.alisalah.player.ui.util.FormatUtils
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PlayerSheet {
    NONE, TRACKS, AUDIO_EQ, SPEED, SUB_STYLE, INFO
}

@OptIn(UnstableApi::class)
@ExperimentalMaterial3Api
@Composable
fun PlayerScreen(
    settings: AppSettings,
    isInPipMode: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onEnterPip: () -> Unit,
    onEnterBackgroundAudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val app = context.applicationContext as PlayerApplication
    val historyDao = app.database.historyDao()
    val scanner = remember { MediaScanner(context) }
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxSysVol = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    val latestSettings by rememberUpdatedState(settings)

    var player by remember { mutableStateOf(PlayerHolder.getOrCreatePlayer(context, settings.decoderMode)) }
    var playlist by remember { mutableStateOf(PlayerHolder.playlist.value) }
    var currentIndex by remember { mutableIntStateOf(PlayerHolder.currentIndex.value) }
    val currentItem: MediaItemModel? = playlist.getOrNull(currentIndex)

    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var currentPosMs by remember { mutableLongStateOf(player.currentPosition.coerceAtLeast(0L)) }
    var durationMs by remember { mutableLongStateOf(player.duration.coerceAtLeast(0L)) }
    var bufferedPosMs by remember { mutableLongStateOf(player.bufferedPosition.coerceAtLeast(0L)) }
    var isBuffering by remember { mutableStateOf(player.playbackState == Player.STATE_BUFFERING) }

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(settings.defaultResizeMode) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.defaultSpeed) }
    var isTempSpeedActive by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }
    var userOrientationOverride by remember { mutableStateOf<Int?>(null) }

    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var subtitleTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var tracksSnapshot by remember { mutableStateOf<Tracks?>(null) }

    // Volume & boost state (0..volumeBoostMaxPercent)
    var currentVolumePercent by remember {
        mutableIntStateOf(
            if (settings.rememberBoostVolume) settings.lastVolumePercent
            else ((audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxSysVol) * 100).toInt()
        )
    }

    // Gesture HUD state
    var brightnessPercent by remember { mutableIntStateOf(-1) }
    var hudText by remember { mutableStateOf<String?>(null) }
    var hudKind by remember { mutableStateOf("") } // "brightness", "volume", "seek", "tap"
    var hudProgress by remember { mutableFloatStateOf(0f) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var seekPreviewMs by remember { mutableLongStateOf(0L) }
    var autoNextCountdown by remember { mutableIntStateOf(0) }

    val externalSubLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val item = currentItem ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val pos = player.currentPosition.coerceAtLeast(0L)
            val newMediaItem = PlayerHolder.buildMediaItem(item, uri)
            player.setMediaItem(newMediaItem, pos)
            player.prepare()
            player.play()
            scope.launch {
                val existing = historyDao.getByUri(item.uri)
                historyDao.upsert(
                    PlaybackHistoryEntity(
                        uri = item.uri,
                        displayName = item.displayName,
                        folderPath = item.folderPath,
                        positionMs = pos,
                        durationMs = player.duration.coerceAtLeast(item.durationMs),
                        watched = false,
                        lastPlayedAt = System.currentTimeMillis(),
                        subtitleUri = uri.toString(),
                        audioLanguage = existing?.audioLanguage,
                        playbackSpeed = playbackSpeed,
                        isAudio = item.isAudio
                    )
                )
            }
        }
    }

    fun saveCurrentPosition(markWatchedIfNearEnd: Boolean = true) {
        val item = currentItem ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.coerceAtLeast(item.durationMs)
        val watched = markWatchedIfNearEnd && dur > 15_000L && pos >= (dur * 0.92f).toLong()
        scope.launch {
            val existing = historyDao.getByUri(item.uri)
            historyDao.upsert(
                PlaybackHistoryEntity(
                    uri = item.uri,
                    displayName = item.displayName,
                    folderPath = item.folderPath,
                    positionMs = if (watched) 0L else pos,
                    durationMs = dur,
                    watched = watched || (existing?.watched == true && pos < 3000L),
                    lastPlayedAt = System.currentTimeMillis(),
                    subtitleUri = existing?.subtitleUri,
                    audioLanguage = existing?.audioLanguage,
                    playbackSpeed = playbackSpeed,
                    isAudio = item.isAudio
                )
            )
        }
    }

    fun applyTracksList(tracks: Tracks) {
        tracksSnapshot = tracks
        val aList = mutableListOf<TrackOption>()
        val sList = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { gIdx, group ->
            for (tIdx in 0 until group.length) {
                val format = group.getTrackFormat(tIdx)
                val lang = format.language
                val label = buildString {
                    if (!format.label.isNullOrBlank()) append(format.label)
                    else if (!lang.isNullOrBlank()) append(lang.uppercase())
                    else append("مسار ${tIdx + 1}")
                    if (format.channelCount > 0 && group.type == C.TRACK_TYPE_AUDIO) {
                        append(" (${format.channelCount}ch)")
                    }
                }
                val opt = TrackOption(
                    groupIndex = gIdx,
                    trackIndex = tIdx,
                    label = label,
                    language = lang,
                    mimeType = format.sampleMimeType,
                    isSelected = group.isTrackSelected(tIdx),
                    isExternal = format.label == "ترجمة خارجية"
                )
                when (group.type) {
                    C.TRACK_TYPE_AUDIO -> aList.add(opt)
                    C.TRACK_TYPE_TEXT -> sList.add(opt)
                }
            }
        }
        audioTracks = aList
        subtitleTracks = sList
    }

    fun applySystemAndBoostVolume(targetPercent: Int) {
        val capped = targetPercent.coerceIn(0, latestSettings.volumeBoostMaxPercent)
        currentVolumePercent = capped
        val sysRatio = (capped.coerceAtMost(100)) / 100f
        val targetSys = (sysRatio * maxSysVol).toInt().coerceIn(0, maxSysVol)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetSys, 0)
        PlayerHolder.audioEffects.setVolumeBoostPercent(capped)
        if (latestSettings.rememberBoostVolume) {
            onUpdateSettings { it.copy(lastVolumePercent = capped) }
        }
    }

    fun loadPlaylistItem(index: Int, autoResume: Boolean = settings.autoResume) {
        val list = PlayerHolder.playlist.value
        if (index !in list.indices) return
        val item = list[index]
        currentIndex = index
        PlayerHolder.updateCurrentIndex(index)
        autoNextCountdown = 0

        scope.launch {
            val saved = historyDao.getByUri(item.uri)
            val savedSubUri = saved?.subtitleUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            val sidecarSub = savedSubUri ?: if (latestSettings.subtitleAutoLoadExternal) {
                scanner.findMatchingSubtitle(item)
            } else null

            val mediaItem = PlayerHolder.buildMediaItem(item, sidecarSub)
            val resumePos = if (autoResume && saved != null && !saved.watched && saved.positionMs > 3000L) {
                saved.positionMs
            } else 0L

            player.setMediaItem(mediaItem, resumePos)
            player.setPlaybackSpeed(
                if (latestSettings.rememberSpeedPerFile && saved != null) saved.playbackSpeed
                else latestSettings.defaultSpeed
            )
            playbackSpeed = player.playbackParameters.speed
            player.prepare()
            player.playWhenReady = true
            PlayerHolder.audioEffects.attachToSession(player.audioSessionId)
        }
    }

    // Apply orientation & fullscreen immersive mode
    DisposableEffect(activity, settings.orientationMode, userOrientationOverride, settings.keepScreenOn) {
        val window = activity?.window
        if (window != null) {
            if (settings.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())

            val desired = userOrientationOverride ?: when (settings.orientationMode) {
                OrientationSetting.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                OrientationSetting.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                OrientationSetting.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                OrientationSetting.SENSOR_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            }
            activity.requestedOrientation = desired
        }

        onDispose {
            saveCurrentPosition()
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val lp = window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Rebuild player if decoder mode changed
    LaunchedEffect(settings.decoderMode) {
        val rebuilt = PlayerHolder.getOrCreatePlayer(context, settings.decoderMode)
        if (rebuilt !== player) {
            player = rebuilt
        }
    }

    // Apply EQ settings reactively
    LaunchedEffect(settings.eqEnabled, settings.eqBandsMb) {
        PlayerHolder.audioEffects.setEqualizer(settings.eqEnabled, settings.eqBandsMb)
    }

    // Initial playback load if player doesn't match active playlist item
    LaunchedEffect(Unit) {
        playlist = PlayerHolder.playlist.value
        val startIdx = PlayerHolder.currentIndex.value
        val expectedUri = playlist.getOrNull(startIdx)?.uri
        val activeUri = player.currentMediaItem?.mediaId
        if (expectedUri != null && activeUri != expectedUri) {
            loadPlaylistItem(startIdx)
        } else {
            playbackSpeed = player.playbackParameters.speed
            applyTracksList(player.currentTracks)
        }
    }

    // Player listener
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (!playing) saveCurrentPosition()
            }

            override fun onPlaybackStateChanged(state: Int) {
                isBuffering = state == Player.STATE_BUFFERING
                durationMs = player.duration.coerceAtLeast(0L)
                if (state == Player.STATE_READY) {
                    PlayerHolder.audioEffects.attachToSession(player.audioSessionId)
                }
                if (state == Player.STATE_ENDED) {
                    saveCurrentPosition(markWatchedIfNearEnd = true)
                    val hasNext = currentIndex < playlist.lastIndex
                    if (hasNext && latestSettings.autoPlayNext) {
                        autoNextCountdown = 5
                    } else {
                        controlsVisible = true
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                applyTracksList(tracks)
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    // Poll progress & auto-save every 3s
    LaunchedEffect(player) {
        var tick = 0
        while (true) {
            if (!isDraggingSeek) {
                currentPosMs = player.currentPosition.coerceAtLeast(0L)
            }
            durationMs = player.duration.coerceAtLeast(0L)
            bufferedPosMs = player.bufferedPosition.coerceAtLeast(0L)
            isPlaying = player.isPlaying
            tick++
            if (tick % 6 == 0 && player.isPlaying) {
                saveCurrentPosition(markWatchedIfNearEnd = false)
            }
            delay(500)
        }
    }

    // Auto-hide controls
    LaunchedEffect(controlsVisible, isPlaying, activeSheet, isLocked) {
        if (controlsVisible && isPlaying && activeSheet == PlayerSheet.NONE && !isLocked) {
            delay(4000)
            controlsVisible = false
        }
    }

    // Auto-clear HUD overlay
    LaunchedEffect(hudText) {
        if (hudText != null && !isDraggingSeek) {
            delay(900)
            hudText = null
        }
    }

    // Auto-next countdown
    LaunchedEffect(autoNextCountdown) {
        if (autoNextCountdown > 0) {
            delay(1000)
            if (autoNextCountdown == 1) {
                autoNextCountdown = 0
                loadPlaylistItem(currentIndex + 1)
            } else {
                autoNextCountdown -= 1
            }
        }
    }

    // Apply subtitle enabled setting on track selector
    LaunchedEffect(settings.subtitleEnabled, player) {
        val selector = PlayerHolder.getTrackSelector() ?: return@LaunchedEffect
        selector.parameters = selector.parameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !settings.subtitleEnabled)
            .build()
    }

    val hasPrev = currentIndex > 0
    val hasNext = currentIndex < playlist.lastIndex

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    this.player = player
                    setBackgroundColor(AndroidColor.BLACK)
                }
            },
            update = { view ->
                if (view.player !== player) view.player = player
                view.resizeMode = when (resizeMode) {
                    ResizeModeSetting.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    ResizeModeSetting.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    ResizeModeSetting.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
                view.subtitleView?.let { subView ->
                    val bgAlpha = ((settings.subtitleBgOpacity / 100f) * 255).toInt().coerceIn(0, 255)
                    val bgColor = AndroidColor.argb(bgAlpha, 0, 0, 0)
                    val fgColor = (settings.subtitleTextColor or 0xFF000000L).toInt()
                    val edgeType = if (settings.subtitleShadow) {
                        CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
                    } else {
                        CaptionStyleCompat.EDGE_TYPE_NONE
                    }
                    val typeface = if (settings.subtitleBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                    subView.setStyle(
                        CaptionStyleCompat(
                            fgColor,
                            bgColor,
                            AndroidColor.TRANSPARENT,
                            edgeType,
                            AndroidColor.BLACK,
                            typeface
                        )
                    )
                    subView.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, settings.subtitleFontSizeSp)
                    val padPx = TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        settings.subtitleBottomPaddingDp.toFloat(),
                        view.resources.displayMetrics
                    ).toInt()
                    subView.setPadding(padPx / 2, 0, padPx / 2, padPx)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture overlay (MX Player style) — LTR coordinates for consistent seek/volume/brightness
        if (!isInPipMode) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isLocked, player, durationMs, maxSysVol) {
                            var lastTapTime = 0L
                            var lastTapX = 0f
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val downTime = System.currentTimeMillis()
                                val viewW = size.width.toFloat().coerceAtLeast(1f)
                                val viewH = size.height.toFloat().coerceAtLeast(1f)

                                var dragMode = "" // "", "brightness", "volume", "seek", "pinch"
                                var totalDx = 0f
                                var totalDy = 0f
                                val startSeekPos = player.currentPosition.coerceAtLeast(0L)
                                val startVolPct = currentVolumePercent
                                val currentWinBright = activity?.window?.attributes?.screenBrightness ?: -1f
                                val startBright = if (currentWinBright in 0f..1f) currentWinBright else 0.5f
                                var longPressed = false

                                val longPressJob = if (!isLocked && latestSettings.gestureLongPressSpeed) {
                                    scope.launch {
                                        delay(420)
                                        if (dragMode.isEmpty() && player.isPlaying) {
                                            longPressed = true
                                            isTempSpeedActive = true
                                            player.setPlaybackSpeed(latestSettings.longPressSpeed)
                                        }
                                    }
                                } else null

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val activePointers = event.changes.filter { it.pressed }
                                        if (activePointers.isEmpty()) break

                                        if (!isLocked && latestSettings.gesturePinchZoom && activePointers.size >= 2) {
                                            longPressJob?.cancel()
                                            val zoom = event.calculateZoom()
                                            if (abs(zoom - 1f) > 0.06f) {
                                                dragMode = "pinch"
                                                resizeMode = if (zoom > 1f) ResizeModeSetting.ZOOM else ResizeModeSetting.FIT
                                                hudKind = "tap"
                                                hudText = resizeMode.labelAr
                                                event.changes.forEach { it.consume() }
                                            }
                                            continue
                                        }

                                        val change = activePointers.first()
                                        val dx = change.position.x - downPos.x
                                        val dy = change.position.y - downPos.y
                                        totalDx = dx
                                        totalDy = dy

                                        if (!isLocked && dragMode.isEmpty() && (abs(dx) > 28f || abs(dy) > 28f)) {
                                            longPressJob?.cancel()
                                            if (longPressed) continue
                                            dragMode = if (abs(dx) > abs(dy) * 1.25f) {
                                                if (latestSettings.gestureSeek) "seek" else "ignored"
                                            } else {
                                                if (downPos.x < viewW * 0.5f) {
                                                    if (latestSettings.gestureBrightness) "brightness" else "ignored"
                                                } else {
                                                    if (latestSettings.gestureVolume) "volume" else "ignored"
                                                }
                                            }
                                        }

                                        when (dragMode) {
                                            "brightness" -> {
                                                val delta = (-dy / (viewH * 0.7f))
                                                val target = (startBright + delta).coerceIn(0.02f, 1f)
                                                activity?.window?.let { w ->
                                                    val lp = w.attributes
                                                    lp.screenBrightness = target
                                                    w.attributes = lp
                                                }
                                                val pct = (target * 100).toInt()
                                                brightnessPercent = pct
                                                hudKind = "brightness"
                                                hudProgress = target
                                                hudText = "$pct%"
                                                change.consume()
                                            }
                                            "volume" -> {
                                                val maxBoost = latestSettings.volumeBoostMaxPercent
                                                val delta = ((-dy / (viewH * 0.65f)) * maxBoost).toInt()
                                                val target = (startVolPct + delta).coerceIn(0, maxBoost)
                                                applySystemAndBoostVolume(target)
                                                hudKind = "volume"
                                                hudProgress = (target.toFloat() / maxBoost.toFloat()).coerceIn(0f, 1f)
                                                hudText = if (target > 100) "$target% 🔥" else "$target%"
                                                change.consume()
                                            }
                                            "seek" -> {
                                                isDraggingSeek = true
                                                val sensSec = when (latestSettings.seekSensitivity) {
                                                    1 -> 60f
                                                    3 -> 180f
                                                    else -> 110f
                                                }
                                                val deltaMs = ((dx / viewW) * sensSec * 1000f).toLong()
                                                val maxDur = player.duration.coerceAtLeast(durationMs)
                                                val targetMs = (startSeekPos + deltaMs).coerceIn(0L, maxDur.coerceAtLeast(0L))
                                                seekPreviewMs = targetMs
                                                hudKind = "seek"
                                                hudText = "${FormatUtils.formatDuration(targetMs)}  (${FormatUtils.formatSignedDuration(deltaMs)})"
                                                change.consume()
                                            }
                                        }
                                    }
                                } finally {
                                    longPressJob?.cancel()
                                    if (longPressed) {
                                        isTempSpeedActive = false
                                        player.setPlaybackSpeed(playbackSpeed)
                                    }
                                }

                                if (dragMode == "seek") {
                                    player.seekTo(seekPreviewMs)
                                    currentPosMs = seekPreviewMs
                                    isDraggingSeek = false
                                    hudText = null
                                } else if (dragMode.isEmpty() && !longPressed) {
                                    val elapsed = System.currentTimeMillis() - downTime
                                    if (elapsed < 300) {
                                        val now = System.currentTimeMillis()
                                        if (!isLocked && latestSettings.gestureDoubleTap && now - lastTapTime < 280 && abs(downPos.x - lastTapX) < viewW * 0.35f) {
                                            lastTapTime = 0L
                                            val jumpMs = latestSettings.doubleTapSeekSeconds * 1000L
                                            when {
                                                downPos.x < viewW * 0.33f -> {
                                                    val target = (player.currentPosition - jumpMs).coerceAtLeast(0L)
                                                    player.seekTo(target)
                                                    hudKind = "tap"
                                                    hudText = "⏪ -${latestSettings.doubleTapSeekSeconds}ث"
                                                }
                                                downPos.x > viewW * 0.67f -> {
                                                    val maxDur = player.duration.coerceAtLeast(0L)
                                                    val target = (player.currentPosition + jumpMs).coerceAtMost(maxDur)
                                                    player.seekTo(target)
                                                    hudKind = "tap"
                                                    hudText = "+${latestSettings.doubleTapSeekSeconds}ث ⏩"
                                                }
                                                else -> {
                                                    if (player.isPlaying) player.pause() else player.play()
                                                    hudKind = "tap"
                                                    hudText = if (player.isPlaying) "تشغيل" else "إيقاف مؤقت"
                                                }
                                            }
                                        } else {
                                            lastTapTime = now
                                            lastTapX = downPos.x
                                            controlsVisible = !controlsVisible
                                        }
                                    }
                                }
                            }
                        }
                )
            }
        }

        // Long-press 2x speed pill
        AnimatedVisibility(
            visible = isTempSpeedActive && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 28.dp)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.FastForward, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "تسريع مؤقت ${FormatUtils.formatSpeed(settings.longPressSpeed)}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Center HUD for Gestures
        AnimatedVisibility(
            visible = hudText != null && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    when (hudKind) {
                        "brightness" -> {
                            Icon(Icons.Default.BrightnessHigh, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(hudText.orEmpty(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { hudProgress },
                                modifier = Modifier.width(120.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = CyanPrimary,
                                trackColor = Color.White.copy(alpha = 0.25f)
                            )
                        }
                        "volume" -> {
                            val boostActive = currentVolumePercent > 100
                            val tint = if (boostActive) AmberBoost else CyanPrimary
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(hudText.orEmpty(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { hudProgress },
                                modifier = Modifier.width(120.dp).height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = tint,
                                trackColor = Color.White.copy(alpha = 0.25f)
                            )
                        }
                        else -> {
                            Text(
                                hudText.orEmpty(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }
                }
            }
        }

        // Auto-next episode countdown card
        AnimatedVisibility(
            visible = autoNextCountdown > 0 && hasNext && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xEE111827)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "الحلقة التالية خلال $autoNextCountdown ث...",
                        color = CyanPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        playlist.getOrNull(currentIndex + 1)?.titleWithoutExt.orEmpty(),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(220.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { loadPlaylistItem(currentIndex + 1) }) {
                            Text("تشغيل الآن")
                        }
                        OutlinedButton(onClick = { autoNextCountdown = 0 }) {
                            Text("إلغاء", color = Color.White)
                        }
                    }
                }
            }
        }

        // Locked Screen Unlock Button
        if (isLocked && controlsVisible && !isInPipMode) {
            IconButton(
                onClick = { isLocked = false },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(24.dp)
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
            ) {
                Icon(Icons.Default.Lock, contentDescription = "فتح القفل", tint = AmberBoost)
            }
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.72f),
                                Color.Transparent,
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.82f)
                            )
                        )
                    )
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        saveCurrentPosition()
                        onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = currentItem?.titleWithoutExt ?: "مشغّل الفيديو",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = currentItem?.episodeLabel?.let { "${currentItem.parsedSeriesName ?: ""} • $it" }
                            ?: currentItem?.folderName
                        if (!sub.isNullOrBlank()) {
                            Text(
                                text = sub,
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Decoder quick toggle chip (HW / AUTO / FF)
                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable {
                                val next = when (settings.decoderMode) {
                                    DecoderMode.AUTO -> DecoderMode.PREFER_FFMPEG
                                    DecoderMode.PREFER_FFMPEG -> DecoderMode.PREFER_HW
                                    DecoderMode.PREFER_HW -> DecoderMode.AUTO
                                }
                                onUpdateSettings { it.copy(decoderMode = next) }
                                hudKind = "tap"
                                hudText = "المحرّك: ${next.labelAr}"
                            }
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = when (settings.decoderMode) {
                                DecoderMode.AUTO -> "HW+"
                                DecoderMode.PREFER_HW -> "HW"
                                DecoderMode.PREFER_FFMPEG -> "SW"
                            },
                            color = CyanPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(onClick = onEnterBackgroundAudio) {
                        Icon(Icons.Default.Headphones, contentDescription = "تشغيل بالخلفية", tint = Color.White)
                    }
                    IconButton(onClick = onEnterPip) {
                        Icon(Icons.Default.PictureInPictureAlt, contentDescription = "صورة داخل صورة", tint = Color.White)
                    }
                    IconButton(onClick = { activeSheet = PlayerSheet.INFO }) {
                        Icon(Icons.Default.Info, contentDescription = "معلومات الملف", tint = Color.White)
                    }
                }

                // Side Floating Lock & Rotate Buttons
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(
                        onClick = { isLocked = true },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                    ) {
                        Icon(Icons.Default.LockOpen, contentDescription = "قفل اللمس", tint = Color.White)
                    }
                    IconButton(
                        onClick = {
                            val current = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            userOrientationOverride = if (current == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE || current == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                    ) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = "تدوير الشاشة", tint = Color.White)
                    }
                }

                // Skip Intro floating chip
                if (settings.skipIntroSeconds > 0 && currentPosMs < 300_000L && durationMs > 120_000L) {
                    Surface(
                        color = CyanPrimary.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .clickable {
                                val target = (player.currentPosition + settings.skipIntroSeconds * 1000L)
                                    .coerceAtMost(durationMs)
                                player.seekTo(target)
                                hudKind = "tap"
                                hudText = "تم تخطي ${settings.skipIntroSeconds}ث"
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "تخطي المقدمة +${settings.skipIntroSeconds}ث",
                                color = Color.Black,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.FastForward, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Center Playback Controls (Prev / -10 / Play-Pause / +10 / Next)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (hasPrev) loadPlaylistItem(currentIndex - 1) },
                            enabled = hasPrev,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "السابق",
                                tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val jump = settings.doubleTapSeekSeconds * 1000L
                                player.seekTo((player.currentPosition - jump).coerceAtLeast(0L))
                            },
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(Icons.Default.Replay10, contentDescription = "ترجيع", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(
                            onClick = { if (player.isPlaying) player.pause() else player.play() },
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(CyanPrimary)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "تشغيل/إيقاف",
                                tint = Color.Black,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val jump = settings.doubleTapSeekSeconds * 1000L
                                player.seekTo((player.currentPosition + jump).coerceAtMost(durationMs))
                            },
                            modifier = Modifier.size(46.dp)
                        ) {
                            Icon(Icons.Default.Forward10, contentDescription = "تقديم", tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        IconButton(
                            onClick = { if (hasNext) loadPlaylistItem(currentIndex + 1) },
                            enabled = hasNext,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "التالي",
                                tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }

                // Bottom Bar (Seekbar + Quick Tools)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                FormatUtils.formatDuration(if (isDraggingSeek) seekPreviewMs else currentPosMs),
                                color = Color.White,
                                fontSize = 12.sp
                            )
                            Slider(
                                value = if (durationMs > 0L) {
                                    ((if (isDraggingSeek) seekPreviewMs else currentPosMs).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                } else 0f,
                                onValueChange = { frac ->
                                    isDraggingSeek = true
                                    seekPreviewMs = (frac * durationMs).toLong()
                                },
                                onValueChangeFinished = {
                                    player.seekTo(seekPreviewMs)
                                    currentPosMs = seekPreviewMs
                                    isDraggingSeek = false
                                },
                                colors = SliderDefaults.colors(
                                    thumbColor = CyanPrimary,
                                    activeTrackColor = CyanPrimary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                FormatUtils.formatDuration(durationMs),
                                color = Color.White,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerToolButton(Icons.Default.Speed, FormatUtils.formatSpeed(playbackSpeed)) {
                            activeSheet = PlayerSheet.SPEED
                        }
                        PlayerToolButton(Icons.Default.Subtitles, "المسارات") {
                            applyTracksList(player.currentTracks)
                            activeSheet = PlayerSheet.TRACKS
                        }
                        PlayerToolButton(Icons.Default.ClosedCaption, "الترجمة") {
                            activeSheet = PlayerSheet.SUB_STYLE
                        }
                        PlayerToolButton(
                            Icons.Default.GraphicEq,
                            if (currentVolumePercent > 100) "$currentVolumePercent%" else "الصوت"
                        ) {
                            activeSheet = PlayerSheet.AUDIO_EQ
                        }
                        PlayerToolButton(Icons.Default.AspectRatio, resizeMode.labelAr) {
                            resizeMode = when (resizeMode) {
                                ResizeModeSetting.FIT -> ResizeModeSetting.FILL
                                ResizeModeSetting.FILL -> ResizeModeSetting.ZOOM
                                ResizeModeSetting.ZOOM -> ResizeModeSetting.FIT
                            }
                            hudKind = "tap"
                            hudText = resizeMode.labelAr
                        }
                        PlayerToolButton(Icons.Default.Settings, "إعدادات") {
                            saveCurrentPosition()
                            onOpenSettings()
                        }
                    }
                }
            }
        }
    }

    // Bottom Sheets
    if (activeSheet != PlayerSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PlayerSheet.NONE },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            when (activeSheet) {
                PlayerSheet.TRACKS -> TracksSheetContent(
                    audioTracks = audioTracks,
                    subtitleTracks = subtitleTracks,
                    subtitleEnabled = settings.subtitleEnabled,
                    onSelectAudio = { opt ->
                        val groups = tracksSnapshot?.groups ?: return@TracksSheetContent
                        val group = groups.getOrNull(opt.groupIndex) ?: return@TracksSheetContent
                        val selector = PlayerHolder.getTrackSelector() ?: return@TracksSheetContent
                        selector.parameters = selector.parameters.buildUpon()
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, opt.trackIndex))
                            .build()
                        activeSheet = PlayerSheet.NONE
                    },
                    onSelectSubtitle = { opt ->
                        val groups = tracksSnapshot?.groups ?: return@TracksSheetContent
                        val group = groups.getOrNull(opt.groupIndex) ?: return@TracksSheetContent
                        val selector = PlayerHolder.getTrackSelector() ?: return@TracksSheetContent
                        onUpdateSettings { it.copy(subtitleEnabled = true) }
                        selector.parameters = selector.parameters.buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, opt.trackIndex))
                            .build()
                        activeSheet = PlayerSheet.NONE
                    },
                    onDisableSubtitle = {
                        onUpdateSettings { it.copy(subtitleEnabled = false) }
                        activeSheet = PlayerSheet.NONE
                    },
                    onPickExternalSubtitle = {
                        activeSheet = PlayerSheet.NONE
                        externalSubLauncher.launch(arrayOf("*/*"))
                    }
                )

                PlayerSheet.SPEED -> SpeedSheetContent(
                    currentSpeed = playbackSpeed,
                    onSpeedChange = { sp ->
                        playbackSpeed = sp
                        player.setPlaybackSpeed(sp)
                    }
                )

                PlayerSheet.AUDIO_EQ -> AudioEqSheetContent(
                    settings = settings,
                    currentVolumePercent = currentVolumePercent,
                    onVolumeChange = { applySystemAndBoostVolume(it) },
                    onToggleEq = { onUpdateSettings { s -> s.copy(eqEnabled = it) } },
                    onSelectPreset = { preset ->
                        onUpdateSettings { s -> s.copy(eqPreset = preset, eqBandsMb = preset.bandsMb) }
                    },
                    onBandChange = { idx, mb ->
                        val updated = settings.eqBandsMb.toMutableList()
                        if (idx in updated.indices) updated[idx] = mb
                        onUpdateSettings { s -> s.copy(eqPreset = EqPreset.CUSTOM, eqBandsMb = updated) }
                    }
                )

                PlayerSheet.SUB_STYLE -> SubtitleStyleSheetContent(
                    settings = settings,
                    onUpdate = onUpdateSettings
                )

                PlayerSheet.INFO -> FileInfoSheetContent(
                    item = currentItem,
                    durationMs = durationMs,
                    decoderMode = settings.decoderMode
                )

                PlayerSheet.NONE -> {}
            }
        }
    }
}

@Composable
private fun PlayerToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, color = Color.White.copy(alpha = 0.88f), fontSize = 10.sp, maxLines = 1)
    }
}

@Composable
private fun TracksSheetContent(
    audioTracks: List<TrackOption>,
    subtitleTracks: List<TrackOption>,
    subtitleEnabled: Boolean,
    onSelectAudio: (TrackOption) -> Unit,
    onSelectSubtitle: (TrackOption) -> Unit,
    onDisableSubtitle: () -> Unit,
    onPickExternalSubtitle: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text("مسارات الصوت والترجمة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("الصوت", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        if (audioTracks.isEmpty()) {
            Text("لا توجد مسارات صوت إضافية", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            audioTracks.forEach { opt ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectAudio(opt) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = opt.isSelected, onClick = { onSelectAudio(opt) })
                    Text(opt.label, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        HorizontalDivider()
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("الترجمة", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            TextButton(onClick = onPickExternalSubtitle) { Text("+ ملف ترجمة خارجي") }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onDisableSubtitle)
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(selected = !subtitleEnabled, onClick = onDisableSubtitle)
            Text("إيقاف الترجمة", style = MaterialTheme.typography.bodyMedium)
        }
        subtitleTracks.forEach { opt ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectSubtitle(opt) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = subtitleEnabled && opt.isSelected, onClick = { onSelectSubtitle(opt) })
                Text(opt.label, style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedSheetContent(currentSpeed: Float, onSpeedChange: (Float) -> Unit) {
    val presets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            "سرعة التشغيل: ${FormatUtils.formatSpeed(currentSpeed)}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { p ->
                FilterChip(
                    selected = abs(currentSpeed - p) < 0.03f,
                    onClick = { onSpeedChange(p) },
                    label = { Text(FormatUtils.formatSpeed(p)) }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Slider(
            value = currentSpeed,
            onValueChange = onSpeedChange,
            valueRange = 0.25f..3.0f
        )
        Spacer(Modifier.height(18.dp))
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AudioEqSheetContent(
    settings: AppSettings,
    currentVolumePercent: Int,
    onVolumeChange: (Int) -> Unit,
    onToggleEq: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit
) {
    val labels = remember { PlayerHolder.audioEffects.getBandLabelsHz() }
    val range = remember { PlayerHolder.audioEffects.getBandLevelRange() }
    val minMb = range.first.toFloat()
    val maxMb = range.second.toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("رفع الصوت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "$currentVolumePercent%",
                color = if (currentVolumePercent > 100) AmberBoost else CyanPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Slider(
            value = currentVolumePercent.toFloat(),
            onValueChange = { onVolumeChange(it.toInt()) },
            valueRange = 0f..settings.volumeBoostMaxPercent.toFloat()
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("معادل الصوت (EQ)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Switch(checked = settings.eqEnabled, onCheckedChange = onToggleEq)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EqPreset.entries.filter { it != EqPreset.CUSTOM }.forEach { preset ->
                FilterChip(
                    selected = settings.eqPreset == preset,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(preset.labelAr) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        labels.forEachIndexed { idx, hz ->
            val currentMb = settings.eqBandsMb.getOrElse(idx) { 0 }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(hz, modifier = Modifier.width(58.dp), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = currentMb.toFloat().coerceIn(minMb, maxMb),
                    onValueChange = { onBandChange(idx, it.toInt()) },
                    valueRange = minMb..maxMb,
                    enabled = settings.eqEnabled,
                    modifier = Modifier.weight(1f)
                )
                Text("${currentMb / 100}dB", modifier = Modifier.width(46.dp), style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SubtitleStyleSheetContent(
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text("مظهر الترجمة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(10.dp))
        Text("الحجم: ${settings.subtitleFontSizeSp.toInt()} sp", style = MaterialTheme.typography.bodySmall)
        Slider(
            value = settings.subtitleFontSizeSp,
            onValueChange = { onUpdate { s -> s.copy(subtitleFontSizeSp = it) } },
            valueRange = 14f..36f
        )
        Text("شفافية الخلفية: ${settings.subtitleBgOpacity}%", style = MaterialTheme.typography.bodySmall)
        Slider(
            value = settings.subtitleBgOpacity.toFloat(),
            onValueChange = { onUpdate { s -> s.copy(subtitleBgOpacity = it.toInt()) } },
            valueRange = 0f..100f
        )
        Text("الارتفاع من الأسفل: ${settings.subtitleBottomPaddingDp} dp", style = MaterialTheme.typography.bodySmall)
        Slider(
            value = settings.subtitleBottomPaddingDp.toFloat(),
            onValueChange = { onUpdate { s -> s.copy(subtitleBottomPaddingDp = it.toInt()) } },
            valueRange = 8f..100f
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("خط عريض")
            Switch(checked = settings.subtitleBold, onCheckedChange = { onUpdate { s -> s.copy(subtitleBold = it) } })
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ظل الحروف")
            Switch(checked = settings.subtitleShadow, onCheckedChange = { onUpdate { s -> s.copy(subtitleShadow = it) } })
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FileInfoSheetContent(
    item: MediaItemModel?,
    durationMs: Long,
    decoderMode: DecoderMode
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("معلومات الملف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        if (item == null) {
            Text("لا توجد بيانات")
        } else {
            InfoLine("الاسم", item.displayName)
            InfoLine("المجلد", item.folderPath)
            InfoLine("المدة", FormatUtils.formatDuration(durationMs.coerceAtLeast(item.durationMs)))
            InfoLine("الحجم", FormatUtils.formatFileSize(item.sizeBytes))
            if (!item.isAudio && item.width > 0) {
                InfoLine("الدقة", "${item.width} × ${item.height} (${item.resolutionLabel ?: ""})")
            }
            InfoLine("النوع", item.mimeType)
            InfoLine("المحرّك", decoderMode.labelAr)
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            "$label: ",
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodySmall
        )
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
