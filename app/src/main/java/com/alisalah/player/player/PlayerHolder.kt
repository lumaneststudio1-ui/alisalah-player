package com.alisalah.player.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import com.alisalah.player.PlayerApplication
import com.alisalah.player.data.settings.DecoderMode
import com.alisalah.player.media.MediaItemModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(UnstableApi::class)
object PlayerHolder {
    private var exoPlayer: ExoPlayer? = null
    private var trackSelector: DefaultTrackSelector? = null
    private var builtDecoderMode: DecoderMode? = null
    val audioEffects = AudioEffectsManager()

    private val _playlist = MutableStateFlow<List<MediaItemModel>>(emptyList())
    val playlist: StateFlow<List<MediaItemModel>> = _playlist.asStateFlow()

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _isBackgroundMode = MutableStateFlow(false)
    val isBackgroundMode: StateFlow<Boolean> = _isBackgroundMode.asStateFlow()

    val currentItem: MediaItemModel?
        get() = _playlist.value.getOrNull(_currentIndex.value)

    fun getTrackSelector(): DefaultTrackSelector? = trackSelector

    fun getExistingPlayer(): ExoPlayer? = exoPlayer

    fun getOrCreatePlayer(context: Context, decoderMode: DecoderMode? = null): ExoPlayer {
        val app = context.applicationContext as PlayerApplication
        val desiredMode = decoderMode ?: app.settings.current.decoderMode
        val existing = exoPlayer
        if (existing != null && builtDecoderMode == desiredMode) {
            return existing
        }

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

        val selector = DefaultTrackSelector(context.applicationContext)
        val renderersFactory = DefaultRenderersFactory(context.applicationContext).apply {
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

        val player = ExoPlayer.Builder(context.applicationContext, renderersFactory)
            .setTrackSelector(selector)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(app.settings.current.doubleTapSeekSeconds * 1000L)
            .setSeekForwardIncrementMs(app.settings.current.doubleTapSeekSeconds * 1000L)
            .build()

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

    fun buildMediaItem(item: MediaItemModel, externalSubtitleUri: Uri? = null): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(item.titleWithoutExt.ifBlank { item.displayName })
            .setSubtitle(item.parsedSeriesName ?: item.folderName)
            .setArtist(item.parsedSeriesName ?: item.folderName)
            .build()

        val builder = MediaItem.Builder()
            .setUri(Uri.parse(item.uri))
            .setMediaId(item.uri)
            .setMediaMetadata(metadata)

        if (externalSubtitleUri != null) {
            val subMime = guessSubtitleMime(externalSubtitleUri.toString())
            val subConfig = MediaItem.SubtitleConfiguration.Builder(externalSubtitleUri)
                .setMimeType(subMime)
                .setLanguage("ar")
                .setLabel("ترجمة خارجية")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            builder.setSubtitleConfigurations(listOf(subConfig))
        }

        return builder.build()
    }

    fun guessSubtitleMime(uriString: String): String {
        val lower = uriString.lowercase()
        return when {
            lower.endsWith(".vtt") -> MimeTypes.TEXT_VTT
            lower.endsWith(".ass") || lower.endsWith(".ssa") -> MimeTypes.TEXT_SSA
            else -> MimeTypes.APPLICATION_SUBRIP
        }
    }

    fun releaseAll() {
        audioEffects.release()
        exoPlayer?.release()
        exoPlayer = null
        trackSelector = null
        builtDecoderMode = null
        _isBackgroundMode.value = false
    }
}
