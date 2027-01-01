package com.alisalah.player.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.alisalah.player.PlayerApplication
import com.alisalah.player.data.settings.DecoderMode
import com.alisalah.player.data.settings.PlayerRepeatMode
import com.alisalah.player.media.MediaItemModel
import com.alisalah.player.root.RootMediaCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(UnstableApi::class)
object PlayerHolder {
    private var exoPlayer: ExoPlayer? = null
    private var trackSelector: DefaultTrackSelector? = null
    private var builtDecoderMode: DecoderMode? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val audioEffects = AudioEffectsManager()
    val audioDelayProcessor = AudioDelayProcessor()

    private val _playlist = MutableStateFlow<List<MediaItemModel>>(emptyList())
    val playlist: StateFlow<List<MediaItemModel>> = _playlist.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isBackgroundMode = MutableStateFlow(false)
    val isBackgroundMode: StateFlow<Boolean> = _isBackgroundMode.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _volumeKeyEvents = MutableSharedFlow<Int>(extraBufferCapacity = 8)
    val volumeKeyEvents: SharedFlow<Int> = _volumeKeyEvents.asSharedFlow()

    /** آخر لغة مسار صوت اختارها المستخدم خلال الجلسة لتطبيقها تلقائياً على الحلقات التالية. */
    @Volatile
    var preferredAudioLanguage: String? = null

    /** خطّاف اختياري يربطه PlayerScreen لتحديث حالته عند التنقل من الإشعار أو البلوتوث. */
    @Volatile
    var loadRequestHandler: ((Int) -> Unit)? = null

    /** خطّاف يربطه PlaybackService لإعادة ربط الجلسة إذا أُعيد بناء ExoPlayer (تغيير المحرّك). */
    @Volatile
    var onPlayerRebuilt: (() -> Unit)? = null

    /** هل واجهة عرض الفيديو ظاهرة الآن أمام المستخدم (أو في PiP). */
    @Volatile
    var isForegroundVideoVisible: Boolean = false

    @Volatile
    private var videoTrackEnabled: Boolean = true

    @Volatile
    private var recoveredVideoErrorForUri: String? = null

    private var appContextRef: Context? = null

    val currentItem: MediaItemModel?
        get() = _playlist.value.getOrNull(_currentIndex.value)

    fun getTrackSelector(): DefaultTrackSelector? = trackSelector

    fun getExistingPlayer(): ExoPlayer? = exoPlayer

    fun emitVolumeKey(direction: Int) {
        _volumeKeyEvents.tryEmit(direction)
    }

    fun setAudioDelayMs(ms: Int) {
        audioDelayProcessor.delayMs = ms
    }

    /**
     * تعطيل/تفعيل مسار الفيديو لتجنّب فشل c2.qti.avc.decoder واستنزاف الرام عند العمل بالخلفية
     * أو إطفاء الشاشة، مع بقاء الصوت والإشعار والتكرار شغّالة بدون انقطاع.
     */
    fun setVideoTrackEnabled(enabled: Boolean) {
        if (videoTrackEnabled == enabled) return
        videoTrackEnabled = enabled
        val selector = trackSelector ?: return
        selector.parameters = selector.parameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !enabled)
            .build()
    }

    /** مزامنة وضع التكرار الفعلي على ExoPlayer (مع تعطيله مؤقتاً عند مؤقت النوم «نهاية الحلقة»). */
    fun syncRepeatMode(repeatMode: PlayerRepeatMode, sleepEndOfItem: Boolean) {
        val player = exoPlayer ?: return
        player.repeatMode = if (!sleepEndOfItem && repeatMode == PlayerRepeatMode.ONE) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }
    }

    fun syncRepeatModeFromCurrent() {
        val ctx = appContextRef ?: return
        val app = ctx.applicationContext as PlayerApplication
        syncRepeatMode(
            repeatMode = app.settings.current.repeatMode,
            sleepEndOfItem = SleepTimer.state.value.mode == SleepTimerMode.END_OF_ITEM
        )
    }

    fun getOrCreatePlayer(context: Context, decoderMode: DecoderMode? = null): ExoPlayer {
        val app = context.applicationContext as PlayerApplication
        appContextRef = app
        val desiredMode = decoderMode ?: app.settings.current.decoderMode
        val existing = exoPlayer
        if (existing != null && builtDecoderMode == desiredMode) {
            return existing
        }
        val wasRebuilt = existing != null

        // Rebuild preserving playback state if decoder mode changed
        val prevPosition = existing?.currentPosition ?: 0L
        val prevPlayWhenReady = existing?.playWhenReady ?: false
        val prevSpeed = existing?.playbackParameters?.speed ?: app.settings.current.defaultSpeed
        val prevMediaItems = existing?.let { p ->
            List(p.mediaItemCount) { idx -> p.getMediaItemAt(idx) }
        }.orEmpty()
        val prevWindow = existing?.currentMediaItemIndex ?: 0

        existing?.release()
        audioEffects.release()

        val selector = DefaultTrackSelector(context.applicationContext).apply {
            // الترجمة أُزيلت من التطبيق: تعطيل أي مسارات نصية مدمجة نهائياً
            // واحترام حالة مسار الفيديو (معطّل أثناء الخلفية لتحرير الكودك العتادي والرام)
            parameters = parameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !videoTrackEnabled)
                .build()
        }
        val renderersFactory = object : DefaultRenderersFactory(context.applicationContext) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioOutputPlaybackParams: Boolean
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(enableFloatOutput)
                    .setEnableAudioOutputPlaybackParameters(enableAudioOutputPlaybackParams)
                    .setAudioProcessors(arrayOf(audioDelayProcessor))
                    .build()
            }
        }.apply {
            val extMode = when (desiredMode) {
                DecoderMode.AUTO -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON
                DecoderMode.PREFER_HW -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_OFF
                DecoderMode.PREFER_FFMPEG -> DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER
            }
            setExtensionRendererMode(extMode)
            setEnableDecoderFallback(true)
        }

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        audioDelayProcessor.delayMs = app.settings.current.audioDelayMs

        val player = ExoPlayer.Builder(context.applicationContext, renderersFactory)
            .setTrackSelector(selector)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(app.settings.current.doubleTapSeekSeconds * 1000L)
            .setSeekForwardIncrementMs(app.settings.current.doubleTapSeekSeconds * 1000L)
            .build()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                _isPlaying.value = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                // تعافٍ تلقائي من خطأ كودك الفيديو في الخلفية: تعطيل الفيديو ومواصلة الصوت فوراً
                val activeUri = player.currentMediaItem?.mediaId ?: return
                val isVideoCodecFailure = error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_DECODING_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES ||
                    (error.message?.contains("Video", ignoreCase = true) == true)
                if (!isForegroundVideoVisible && videoTrackEnabled && isVideoCodecFailure &&
                    recoveredVideoErrorForUri != activeUri
                ) {
                    recoveredVideoErrorForUri = activeUri
                    val resumePos = player.currentPosition.coerceAtLeast(0L)
                    setVideoTrackEnabled(false)
                    player.seekTo(resumePos)
                    player.prepare()
                    player.playWhenReady = true
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state != Player.STATE_ENDED) return
                // عند عمل التطبيق بالخلفية (بدون PlayerScreen) نُكمل التكرار أو الحلقة التالية تلقائياً
                if (loadRequestHandler != null) return
                if (SleepTimer.onItemEnded()) return
                val mode = app.settings.current.repeatMode
                when (mode) {
                    PlayerRepeatMode.ONE -> {
                        player.seekTo(0L)
                        player.playWhenReady = true
                    }
                    PlayerRepeatMode.ALL -> {
                        val list = _playlist.value
                        if (list.size <= 1) {
                            player.seekTo(0L)
                            player.playWhenReady = true
                        } else {
                            val nextIdx = computeNextIndex(
                                repeatMode = mode,
                                shuffleEnabled = app.settings.current.shuffleEnabled,
                                fromAutoEnd = true
                            )
                            if (nextIdx != null) {
                                serviceScope.launch {
                                    playAtIndex(app, nextIdx, autoResume = false)
                                }
                            }
                        }
                    }
                    PlayerRepeatMode.OFF -> {
                        if (app.settings.current.autoPlayNext) {
                            val nextIdx = computeNextIndex(
                                repeatMode = mode,
                                shuffleEnabled = app.settings.current.shuffleEnabled,
                                fromAutoEnd = true
                            )
                            if (nextIdx != null) {
                                serviceScope.launch {
                                    playAtIndex(app, nextIdx, autoResume = false)
                                }
                            }
                        }
                    }
                }
            }
        })

        player.repeatMode = if (
            app.settings.current.repeatMode == PlayerRepeatMode.ONE &&
            SleepTimer.state.value.mode != SleepTimerMode.END_OF_ITEM
        ) {
            Player.REPEAT_MODE_ONE
        } else {
            Player.REPEAT_MODE_OFF
        }

        player.setPlaybackSpeed(prevSpeed)
        audioEffects.setEqualizer(app.settings.current.eqEnabled, app.settings.current.eqBandsMb)
        if (app.settings.current.rememberBoostVolume && app.settings.current.lastVolumePercent > 100) {
            audioEffects.setVolumeBoostPercent(app.settings.current.lastVolumePercent)
        }
        audioEffects.attachToSession(player.audioSessionId)

        if (prevMediaItems.isNotEmpty()) {
            player.setMediaItems(prevMediaItems, prevWindow.coerceIn(0, prevMediaItems.lastIndex), prevPosition)
            player.playWhenReady = prevPlayWhenReady
            player.prepare()
        }

        exoPlayer = player
        trackSelector = selector
        builtDecoderMode = desiredMode
        if (wasRebuilt) {
            onPlayerRebuilt?.invoke()
        }
        return player
    }

    fun setPlaylist(items: List<MediaItemModel>, startIndex: Int) {
        _playlist.value = items
        _currentIndex.value = startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    }

    fun updateCurrentIndex(index: Int) {
        val list = _playlist.value
        if (list.isNotEmpty() && index in list.indices) {
            _currentIndex.value = index
        }
    }

    fun setBackgroundMode(enabled: Boolean) {
        _isBackgroundMode.value = enabled
    }

    fun computeNextIndex(
        repeatMode: PlayerRepeatMode,
        shuffleEnabled: Boolean,
        fromAutoEnd: Boolean = false
    ): Int? {
        val list = _playlist.value
        if (list.isEmpty()) return null
        val cur = _currentIndex.value
        if (fromAutoEnd && repeatMode == PlayerRepeatMode.ONE) return cur
        if (list.size == 1) {
            return if (repeatMode == PlayerRepeatMode.ALL || repeatMode == PlayerRepeatMode.ONE) cur else null
        }
        if (shuffleEnabled) {
            val candidates = list.indices.filter { it != cur }
            return candidates.getOrNull(Random.nextInt(candidates.size))
        }
        return when {
            cur < list.lastIndex -> cur + 1
            repeatMode == PlayerRepeatMode.ALL -> 0
            else -> null
        }
    }

    fun computePrevIndex(repeatMode: PlayerRepeatMode): Int? {
        val list = _playlist.value
        if (list.isEmpty()) return null
        val cur = _currentIndex.value
        if (cur > 0) return cur - 1
        return if (repeatMode == PlayerRepeatMode.ALL && list.size > 1) list.lastIndex else null
    }

    /** طلب التنقل لحلقة أخرى سواء من PlayerScreen أو من أزرار الإشعار وسماعات البلوتوث. */
    fun requestSkipTo(context: Context, targetIndex: Int) {
        val list = _playlist.value
        if (targetIndex !in list.indices) return
        val handler = loadRequestHandler
        if (handler != null) {
            handler(targetIndex)
            return
        }
        val app = context.applicationContext as PlayerApplication
        serviceScope.launch {
            playAtIndex(context.applicationContext, targetIndex, app.settings.current.autoResume)
        }
    }

    suspend fun playAtIndex(
        context: Context,
        index: Int,
        autoResume: Boolean
    ): MediaItemModel? {
        val app = context.applicationContext as PlayerApplication
        val list = _playlist.value
        if (index !in list.indices) return null
        val item = list[index]
        _currentIndex.value = index
        recoveredVideoErrorForUri = null
        val player = getOrCreatePlayer(context.applicationContext)
        val saved = app.database.historyDao().getByUri(item.uri)
        val mediaItem = buildMediaItem(context.applicationContext, item)
        val resumePos = if (autoResume && saved != null && !saved.watched && saved.positionMs > 3000L) {
            saved.positionMs
        } else 0L
        player.setMediaItem(mediaItem, resumePos)
        player.setPlaybackSpeed(
            if (app.settings.current.rememberSpeedPerFile && saved != null) saved.playbackSpeed
            else app.settings.current.defaultSpeed
        )
        player.prepare()
        player.playWhenReady = true
        audioEffects.attachToSession(player.audioSessionId)
        return item
    }

    suspend fun buildMediaItem(context: Context, item: MediaItemModel): MediaItem {
        val playableUri = if (item.isRootFile) {
            val cached = RootMediaCache.prepare(context.applicationContext, item)
            if (cached != null) Uri.fromFile(cached) else Uri.parse(item.uri)
        } else {
            Uri.parse(item.uri)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(item.titleWithoutExt.ifBlank { item.displayName })
            .setSubtitle(item.parsedSeriesName ?: item.folderName)
            .setArtist(item.parsedSeriesName ?: item.folderName)
            .build()

        return MediaItem.Builder()
            .setUri(playableUri)
            .setMediaId(item.uri)
            .setMediaMetadata(metadata)
            .build()
    }

    fun stopPlaybackAndClear() {
        exoPlayer?.pause()
        exoPlayer?.clearMediaItems()
        _playlist.value = emptyList()
        _currentIndex.value = 0
        _isPlaying.value = false
        _isBackgroundMode.value = false
        recoveredVideoErrorForUri = null
        setVideoTrackEnabled(true)
    }

    fun releaseAll() {
        loadRequestHandler = null
        audioEffects.release()
        exoPlayer?.release()
        exoPlayer = null
        trackSelector = null
        builtDecoderMode = null
        _isPlaying.value = false
        _isBackgroundMode.value = false
        isForegroundVideoVisible = false
        videoTrackEnabled = true
        recoveredVideoErrorForUri = null
    }
}
