package com.alisalah.player.ui.player

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.view.View
import android.view.WindowManager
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.FastForward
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.media3.ui.PlayerView
import com.alisalah.player.PlayerApplication
import com.alisalah.player.data.db.PlaybackHistoryEntity
import com.alisalah.player.data.settings.AppSettings
import com.alisalah.player.data.settings.DecoderMode
import com.alisalah.player.data.settings.EqPreset
import com.alisalah.player.data.settings.OrientationSetting
import com.alisalah.player.data.settings.ResizeModeSetting
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.media.VideoFramePreview
import com.alisalah.player.media.TrackOption
import com.alisalah.player.player.PlayerHolder
import com.alisalah.player.player.SeekMath
import com.alisalah.player.player.SleepTimer
import com.alisalah.player.player.SleepTimerMode
import com.alisalah.player.ui.theme.BrandWhite
import com.alisalah.player.ui.theme.OneUiBlue
import com.alisalah.player.ui.theme.OneUiBlueDark
import com.alisalah.player.ui.util.FormatUtils
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class PlayerSheet {
    NONE, TRACKS, AUDIO_EQ, SPEED, SLEEP, INFO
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

    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableStateOf(settings.defaultResizeMode) }
    var playbackSpeed by remember { mutableFloatStateOf(settings.defaultSpeed) }
    var isTempSpeedActive by remember { mutableStateOf(false) }
    var activeSheet by remember { mutableStateOf(PlayerSheet.NONE) }
    var userOrientationOverride by remember { mutableStateOf<Int?>(null) }

    var audioTracks by remember { mutableStateOf<List<TrackOption>>(emptyList()) }
    var tracksSnapshot by remember { mutableStateOf<Tracks?>(null) }

    val sleepState by SleepTimer.state.collectAsState()
    var lastSleepFinished by remember { mutableLongStateOf(SleepTimer.state.value.finishedEvent) }

    // Volume & boost state (0..volumeBoostMaxPercent)
    var currentVolumePercent by remember {
        mutableIntStateOf(
            if (settings.rememberBoostVolume) settings.lastVolumePercent
            else ((audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxSysVol) * 100).toInt()
        )
    }

    // Gesture HUD state
    var hudText by remember { mutableStateOf<String?>(null) }
    var hudKind by remember { mutableStateOf("") } // "brightness", "volume", "seek", "tap"
    var hudProgress by remember { mutableFloatStateOf(0f) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var seekPreviewMs by remember { mutableLongStateOf(0L) }
    var hudSubText by remember { mutableStateOf<String?>(null) }
    var isGestureSeeking by remember { mutableStateOf(false) }
    var gestureSeekStartMs by remember { mutableLongStateOf(0L) }
    var seekFrame by remember { mutableStateOf<ImageBitmap?>(null) }
    var seekFramePos by remember { mutableLongStateOf(-1L) }
    var autoNextCountdown by remember { mutableIntStateOf(0) }
    var skipIntroDismissed by remember(currentItem?.uri) { mutableStateOf(false) }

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
                    audioLanguage = existing?.audioLanguage,
                    playbackSpeed = playbackSpeed,
                    isAudio = item.isAudio
                )
            )
        }
    }

    fun applyAudioTracks(tracks: Tracks) {
        tracksSnapshot = tracks
        val list = mutableListOf<TrackOption>()
        tracks.groups.forEachIndexed { gIdx, group ->
            if (group.type != C.TRACK_TYPE_AUDIO) return@forEachIndexed
            for (tIdx in 0 until group.length) {
                val format = group.getTrackFormat(tIdx)
                val lang = format.language
                val label = buildString {
                    if (!format.label.isNullOrBlank()) append(format.label)
                    else if (!lang.isNullOrBlank()) append(lang.uppercase())
                    else append("مسار ${tIdx + 1}")
                    if (format.channelCount > 0) {
                        append(" (${format.channelCount}ch)")
                    }
                }
                list.add(
                    TrackOption(
                        groupIndex = gIdx,
                        trackIndex = tIdx,
                        label = label,
                        language = lang,
                        mimeType = format.sampleMimeType,
                        isSelected = group.isTrackSelected(tIdx)
                    )
                )
            }
        }
        audioTracks = list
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
            val mediaItem = PlayerHolder.buildMediaItem(context, item)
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
            applyAudioTracks(player.currentTracks)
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
                durationMs = player.duration.coerceAtLeast(0L)
                if (state == Player.STATE_READY) {
                    PlayerHolder.audioEffects.attachToSession(player.audioSessionId)
                }
                if (state == Player.STATE_ENDED) {
                    saveCurrentPosition(markWatchedIfNearEnd = true)
                    val hasNext = currentIndex < playlist.lastIndex
                    if (SleepTimer.onItemEnded()) {
                        autoNextCountdown = 0
                        controlsVisible = true
                    } else if (hasNext && latestSettings.autoPlayNext) {
                        autoNextCountdown = 5
                    } else {
                        controlsVisible = true
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                applyAudioTracks(tracks)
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
            isPlaying = player.isPlaying
            tick++
            if (tick % 6 == 0 && player.isPlaying) {
                saveCurrentPosition(markWatchedIfNearEnd = false)
            }
            delay(500)
        }
    }

    // Auto-hide controls — never hide while the user is dragging the seek bar
    LaunchedEffect(controlsVisible, isPlaying, activeSheet, isLocked, isDraggingSeek) {
        if (controlsVisible && isPlaying && activeSheet == PlayerSheet.NONE && !isLocked && !isDraggingSeek) {
            delay(4000)
            controlsVisible = false
        }
    }

    // Auto-clear HUD overlay
    LaunchedEffect(hudText) {
        if (hudText != null && !isDraggingSeek) {
            delay(900)
            hudText = null
            hudSubText = null
        }
    }

    // XPlayer-style frame preview during horizontal seek gesture
    LaunchedEffect(isGestureSeeking, seekPreviewMs, currentItem?.uri) {
        val item = currentItem
        if (!isGestureSeeking || item == null) {
            if (!isGestureSeeking) {
                seekFrame = null
                seekFramePos = -1L
            }
            return@LaunchedEffect
        }
        delay(120)
        if (seekPreviewMs != seekFramePos) {
            VideoFramePreview.frame(context, item.uri, seekPreviewMs)?.let { bitmap ->
                seekFrame = bitmap
                seekFramePos = seekPreviewMs
            }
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

    // Sleep timer finished notification
    LaunchedEffect(sleepState.finishedEvent) {
        if (sleepState.finishedEvent > lastSleepFinished) {
            lastSleepFinished = sleepState.finishedEvent
            hudKind = "tap"
            hudText = "⏰ انتهى مؤقت النوم"
            controlsVisible = true
        }
    }

    val hasPrev = currentIndex > 0
    val hasNext = currentIndex < playlist.lastIndex
    val sleepLabel = when (sleepState.mode) {
        SleepTimerMode.DURATION -> FormatUtils.formatDuration(sleepState.remainingMs)
        SleepTimerMode.END_OF_ITEM -> "نهاية"
        SleepTimerMode.OFF -> "النوم"
    }
    val showSkipIntro = settings.skipIntroSeconds > 0 && !skipIntroDismissed &&
        currentPosMs < 300_000L && durationMs > 120_000L
    // أثناء أي إيماءة أو رسالة HUD نخفي طبقة الأزرار كاملة حتى لا تتراكب العناصر
    val isGestureFeedback = hudText != null || isTempSpeedActive || isGestureSeeking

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
                    subtitleView?.visibility = View.GONE
                }
            },
            update = { view ->
                if (view.player !== player) view.player = player
                view.resizeMode = when (resizeMode) {
                    ResizeModeSetting.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    ResizeModeSetting.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    ResizeModeSetting.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
                // الترجمة أُزيلت نهائياً من التطبيق
                view.subtitleView?.visibility = View.GONE
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture overlay (MX Player style) — LTR coordinates for consistent seek/volume/brightness
        if (!isInPipMode) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isLocked, player, maxSysVol) {
                            var lastTapTime = 0L
                            var lastTapX = 0f
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downPos = down.position
                                val downTime = System.currentTimeMillis()
                                val viewW = size.width.toFloat().coerceAtLeast(1f)
                                val viewH = size.height.toFloat().coerceAtLeast(1f)
                                val dm = context.resources.displayMetrics
                                val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
                                val seekDpi = (if (isLandscape) dm.xdpi else dm.ydpi).takeIf { it > 0f }
                                    ?: dm.densityDpi.toFloat().coerceAtLeast(1f)

                                var dragMode = "" // "", "brightness", "volume", "seek", "pinch"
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

                                        if (!isLocked && dragMode.isEmpty() && (abs(dx) > 28f || abs(dy) > 28f)) {
                                            longPressJob?.cancel()
                                            if (longPressed) continue
                                            dragMode = if (abs(dx) >= abs(dy)) {
                                                if (latestSettings.gestureSeek) "seek" else "ignored"
                                            } else {
                                                if (downPos.x < viewW * 0.5f) {
                                                    if (latestSettings.gestureBrightness) "brightness" else "ignored"
                                                } else {
                                                    if (latestSettings.gestureVolume) "volume" else "ignored"
                                                }
                                            }
                                            if (dragMode == "seek") {
                                                // أثناء السحب لا نلمس المشغّل إطلاقاً: الفيديو يبقى شغالاً،
                                                // والقفز إلى الموضع الجديد يتم مرة واحدة فقط عند رفع الإصبع.
                                                seekPreviewMs = startSeekPos
                                                gestureSeekStartMs = startSeekPos
                                                isDraggingSeek = true
                                                isGestureSeeking = true
                                            }
                                        }

                                        when (dragMode) {
                                            "brightness" -> {
                                                val delta = -dy / viewH
                                                val target = (startBright + delta).coerceIn(0.01f, 1f)
                                                activity?.window?.let { w ->
                                                    val lp = w.attributes
                                                    lp.screenBrightness = target
                                                    w.attributes = lp
                                                }
                                                val pct = (target * 100).toInt()
                                                hudKind = "brightness"
                                                hudProgress = target
                                                hudText = "$pct%"
                                                change.consume()
                                            }
                                            "volume" -> {
                                                val maxBoost = latestSettings.volumeBoostMaxPercent
                                                val delta = ((-dy / viewH) * maxBoost.toFloat()).toInt()
                                                val target = (startVolPct + delta).coerceIn(0, maxBoost)
                                                applySystemAndBoostVolume(target)
                                                hudKind = "volume"
                                                hudProgress = (target.toFloat() / maxBoost.toFloat()).coerceIn(0f, 1f)
                                                hudText = if (target > 100) "$target% 🔥" else "$target%"
                                                change.consume()
                                            }
                                            "seek" -> {
                                                val maxDur = player.duration.coerceAtLeast(durationMs).coerceAtLeast(0L)
                                                val targetMs = SeekMath.gestureSeekTarget(
                                                    startPosMs = startSeekPos,
                                                    dxPx = dx,
                                                    dpi = seekDpi,
                                                    durationMs = maxDur
                                                )
                                                val deltaMs = targetMs - startSeekPos
                                                seekPreviewMs = targetMs
                                                hudKind = "seek"
                                                hudText = FormatUtils.formatDuration(targetMs)
                                                hudSubText = FormatUtils.formatSignedDuration(deltaMs)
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
                                    // قفزة واحدة عند رفع الإصبع مع إبقاء حالة التشغيل كما هي (بدون إيقاف)
                                    val maxDur = player.duration.coerceAtLeast(durationMs).coerceAtLeast(0L)
                                    val target = seekPreviewMs.coerceIn(0L, maxDur)
                                    if (abs(target - gestureSeekStartMs) >= 500L) {
                                        player.seekTo(target)
                                        currentPosMs = target
                                    }
                                    isDraggingSeek = false
                                    isGestureSeeking = false
                                    hudText = null
                                    hudSubText = null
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

        // Long-press speed pill
        TempSpeedPill(
            visible = isTempSpeedActive && !isInPipMode,
            speed = settings.longPressSpeed,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 64.dp)
        )

        // Center HUD for Gestures (XPlayer style)
        GestureHud(
            visible = hudText != null && !isInPipMode,
            hudKind = hudKind,
            hudText = hudText,
            hudSubText = hudSubText,
            modifier = Modifier.align(Alignment.Center)
        )

        // XPlayer-style side indicator: brightness on the physical left, volume on the physical right
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                GestureSideIndicator(
                    visible = (hudKind == "brightness" || hudKind == "volume") && hudText != null && !isInPipMode,
                    kind = hudKind,
                    progress = hudProgress,
                    modifier = Modifier
                        .align(
                            if (hudKind == "brightness") Alignment.CenterStart else Alignment.CenterEnd
                        )
                        .padding(horizontal = 8.dp)
                )
            }
        }

        // Auto-next episode countdown card
        AutoNextCard(
            visible = autoNextCountdown > 0 && hasNext && !isInPipMode,
            seconds = autoNextCountdown,
            nextTitle = playlist.getOrNull(currentIndex + 1)?.titleWithoutExt.orEmpty(),
            onPlayNow = { loadPlaylistItem(currentIndex + 1) },
            onCancel = { autoNextCountdown = 0 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 14.dp, bottom = 128.dp)
        )

        // Locked Screen Unlock Button
        if (isLocked && controlsVisible && !isInPipMode) {
            LockedUnlockButton(
                onUnlock = { isLocked = false },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(18.dp)
            )
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible && !isLocked && !isInPipMode && !isGestureFeedback,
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
                // Top Bar (compact)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerGlassIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        size = 38.dp,
                        iconSize = 20.dp
                    ) {
                        saveCurrentPosition()
                        onBack()
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = currentItem?.titleWithoutExt ?: "مشغّل الفيديو",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = currentItem?.episodeLabel?.let { "${currentItem.parsedSeriesName ?: ""} • $it" }
                            ?: currentItem?.folderName
                        if (!sub.isNullOrBlank()) {
                            Text(
                                text = sub,
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    // Decoder quick toggle chip (HW / AUTO / FF)
                    Surface(
                        color = Color.Black.copy(alpha = 0.40f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.clickable {
                            val next = when (settings.decoderMode) {
                                DecoderMode.AUTO -> DecoderMode.PREFER_FFMPEG
                                DecoderMode.PREFER_FFMPEG -> DecoderMode.PREFER_HW
                                DecoderMode.PREFER_HW -> DecoderMode.AUTO
                            }
                            onUpdateSettings { it.copy(decoderMode = next) }
                            hudKind = "tap"
                            hudText = "المحرّك: ${next.labelAr}"
                        }
                    ) {
                        Text(
                            text = when (settings.decoderMode) {
                                DecoderMode.AUTO -> "HW+"
                                DecoderMode.PREFER_HW -> "HW"
                                DecoderMode.PREFER_FFMPEG -> "SW"
                            },
                            color = BrandWhite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    PlayerGlassIconButton(
                        icon = Icons.Default.Headphones,
                        contentDescription = "تشغيل بالخلفية",
                        size = 36.dp,
                        iconSize = 19.dp
                    ) { onEnterBackgroundAudio() }
                    Spacer(Modifier.width(6.dp))
                    PlayerGlassIconButton(
                        icon = Icons.Default.PictureInPictureAlt,
                        contentDescription = "صورة داخل صورة",
                        size = 36.dp,
                        iconSize = 19.dp
                    ) { onEnterPip() }
                    Spacer(Modifier.width(6.dp))
                    PlayerGlassIconButton(
                        icon = Icons.Default.Info,
                        contentDescription = "معلومات الملف",
                        size = 36.dp,
                        iconSize = 19.dp
                    ) { activeSheet = PlayerSheet.INFO }
                }

                // Chips row under the top bar: skip intro + sleep timer (never overlap the controls)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 62.dp, start = 12.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showSkipIntro) {
                        SkipIntroChip(
                            seconds = settings.skipIntroSeconds,
                            onClick = {
                                skipIntroDismissed = true
                                val target = (player.currentPosition + settings.skipIntroSeconds * 1000L)
                                    .coerceAtMost(durationMs.coerceAtLeast(0L))
                                player.seekTo(target)
                                hudKind = "tap"
                                hudText = "تم تخطي ${settings.skipIntroSeconds}ث"
                            }
                        )
                    }
                    if (sleepState.isActive) {
                        SleepTimerChip(
                            state = sleepState,
                            onClick = { activeSheet = PlayerSheet.SLEEP }
                        )
                    }
                }

                // Side Floating Lock & Rotate Buttons (One UI glass)
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerGlassIconButton(
                        icon = Icons.Default.LockOpen,
                        contentDescription = "قفل اللمس",
                        size = 40.dp,
                        iconSize = 18.dp
                    ) { isLocked = true }
                    PlayerGlassIconButton(
                        icon = Icons.Default.ScreenRotation,
                        contentDescription = "تدوير الشاشة",
                        size = 40.dp,
                        iconSize = 18.dp
                    ) {
                        val current = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        userOrientationOverride = if (current == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE || current == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    }
                }

                // Center Playback Controls (compact)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (hasPrev) loadPlaylistItem(currentIndex - 1) },
                            enabled = hasPrev,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipPrevious,
                                contentDescription = "السابق",
                                tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val jump = settings.doubleTapSeekSeconds * 1000L
                                player.seekTo((player.currentPosition - jump).coerceAtLeast(0L))
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Default.Replay10,
                                contentDescription = "ترجيع",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = { if (player.isPlaying) player.pause() else player.play() },
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(OneUiBlue)
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "تشغيل/إيقاف",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val jump = settings.doubleTapSeekSeconds * 1000L
                                player.seekTo((player.currentPosition + jump).coerceAtMost(durationMs))
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                Icons.Default.Forward10,
                                contentDescription = "تقديم",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = { if (hasNext) loadPlaylistItem(currentIndex + 1) },
                            enabled = hasNext,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.SkipNext,
                                contentDescription = "التالي",
                                tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.3f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                // Bottom Bar (One UI slim seekbar + quick tools)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                FormatUtils.formatDuration(if (isDraggingSeek) seekPreviewMs else currentPosMs),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                            OneUiPlayerSeekBar(
                                positionMs = if (isDraggingSeek) seekPreviewMs else currentPosMs,
                                durationMs = durationMs,
                                onSeekPreview = { ms ->
                                    isDraggingSeek = true
                                    seekPreviewMs = ms
                                },
                                onSeekCommit = { target ->
                                    val safeTarget = target.coerceIn(0L, durationMs.coerceAtLeast(0L))
                                    player.seekTo(safeTarget)
                                    currentPosMs = safeTarget
                                    isDraggingSeek = false
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )
                            Text(
                                FormatUtils.formatDuration(durationMs),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerToolButton(
                            icon = Icons.Default.Speed,
                            label = FormatUtils.formatSpeed(playbackSpeed),
                            modifier = Modifier.weight(1f),
                            active = abs(playbackSpeed - 1f) > 0.01f
                        ) { activeSheet = PlayerSheet.SPEED }
                        PlayerToolButton(
                            icon = Icons.Default.Audiotrack,
                            label = "المسارات",
                            modifier = Modifier.weight(1f)
                        ) {
                            applyAudioTracks(player.currentTracks)
                            activeSheet = PlayerSheet.TRACKS
                        }
                        PlayerToolButton(
                            icon = Icons.Default.Bedtime,
                            label = sleepLabel,
                            modifier = Modifier.weight(1f),
                            active = sleepState.isActive
                        ) { activeSheet = PlayerSheet.SLEEP }
                        PlayerToolButton(
                            icon = Icons.Default.GraphicEq,
                            label = if (currentVolumePercent > 100) "$currentVolumePercent%" else "الصوت",
                            modifier = Modifier.weight(1f),
                            active = currentVolumePercent > 100 || settings.eqEnabled
                        ) { activeSheet = PlayerSheet.AUDIO_EQ }
                        PlayerToolButton(
                            icon = Icons.Default.AspectRatio,
                            label = resizeMode.labelAr,
                            modifier = Modifier.weight(1f),
                            active = resizeMode != ResizeModeSetting.FIT
                        ) {
                            resizeMode = when (resizeMode) {
                                ResizeModeSetting.FIT -> ResizeModeSetting.FILL
                                ResizeModeSetting.FILL -> ResizeModeSetting.ZOOM
                                ResizeModeSetting.ZOOM -> ResizeModeSetting.FIT
                            }
                            hudKind = "tap"
                            hudText = resizeMode.labelAr
                        }
                        PlayerToolButton(
                            icon = Icons.Default.Settings,
                            label = "إعدادات",
                            modifier = Modifier.weight(1f)
                        ) {
                            saveCurrentPosition()
                            onOpenSettings()
                        }
                    }
                }
            }
        }

        // XPlayer-style bottom preview bubble during horizontal swipe seek
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            GestureSeekPreview(
                visible = isGestureSeeking && !isInPipMode,
                targetMs = seekPreviewMs,
                durationMs = durationMs,
                deltaMs = seekPreviewMs - gestureSeekStartMs,
                frame = seekFrame,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 14.dp)
            )
        }
    }

    // Bottom Sheets
    if (activeSheet != PlayerSheet.NONE) {
        ModalBottomSheet(
            onDismissRequest = { activeSheet = PlayerSheet.NONE },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            scrimColor = Color.Black.copy(alpha = 0.45f)
        ) {
            when (activeSheet) {
                PlayerSheet.TRACKS -> AudioTracksSheetContent(
                    audioTracks = audioTracks,
                    onSelectAudio = { opt ->
                        val groups = tracksSnapshot?.groups ?: return@AudioTracksSheetContent
                        val group = groups.getOrNull(opt.groupIndex) ?: return@AudioTracksSheetContent
                        val selector = PlayerHolder.getTrackSelector() ?: return@AudioTracksSheetContent
                        selector.parameters = selector.parameters.buildUpon()
                            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, opt.trackIndex))
                            .build()
                        activeSheet = PlayerSheet.NONE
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

                PlayerSheet.SLEEP -> SleepTimerSheetContent(
                    state = sleepState,
                    onStartMinutes = { SleepTimer.startDuration(it) },
                    onEndOfItem = { SleepTimer.startEndOfItem() },
                    onCancel = { SleepTimer.cancel() }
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
