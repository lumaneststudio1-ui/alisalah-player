package com.alisalah.player.player

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.alisalah.player.MainActivity
import com.alisalah.player.PlayerApplication
import com.alisalah.player.R

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.app_name)
            .setNotificationId(NOTIFICATION_ID)
            .build()
        notificationProvider.setSmallIcon(R.drawable.ic_notif_player)
        setMediaNotificationProvider(notificationProvider)

        buildAndAttachSession()
        PlayerHolder.onPlayerRebuilt = {
            buildAndAttachSession()
        }
    }

    private fun buildAndAttachSession() {
        val app = applicationContext as PlayerApplication
        val basePlayer = PlayerHolder.getOrCreatePlayer(this)

        mediaSession?.let { old ->
            runCatching { removeSession(old) }
            runCatching { old.release() }
        }

        // ربط قائمة التشغيل كاملة بأزرار الإشعار والبلوتوث (السابق / التالي)
        val sessionPlayer = object : ForwardingPlayer(basePlayer) {
            private fun canSkipNext(): Boolean =
                PlayerHolder.computeNextIndex(
                    repeatMode = app.settings.current.repeatMode,
                    shuffleEnabled = app.settings.current.shuffleEnabled
                ) != null

            private fun canSkipPrev(): Boolean =
                PlayerHolder.playlist.value.isNotEmpty() &&
                    (PlayerHolder.computePrevIndex(app.settings.current.repeatMode) != null || currentPosition > 3000L)

            override fun getAvailableCommands(): Player.Commands {
                val builder = super.getAvailableCommands().buildUpon()
                if (canSkipNext()) {
                    builder.add(Player.COMMAND_SEEK_TO_NEXT)
                    builder.add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                }
                if (canSkipPrev()) {
                    builder.add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    builder.add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                }
                return builder.build()
            }

            override fun isCommandAvailable(command: Int): Boolean {
                return when (command) {
                    Player.COMMAND_SEEK_TO_NEXT,
                    Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> canSkipNext()
                    Player.COMMAND_SEEK_TO_PREVIOUS,
                    Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> canSkipPrev()
                    else -> super.isCommandAvailable(command)
                }
            }

            override fun hasNextMediaItem(): Boolean = canSkipNext()

            override fun hasPreviousMediaItem(): Boolean = canSkipPrev()

            override fun seekToNext() {
                val next = PlayerHolder.computeNextIndex(
                    repeatMode = app.settings.current.repeatMode,
                    shuffleEnabled = app.settings.current.shuffleEnabled
                ) ?: return
                PlayerHolder.requestSkipTo(this@PlaybackService, next)
            }

            override fun seekToNextMediaItem() = seekToNext()

            override fun seekToPrevious() {
                if (currentPosition > 3000L) {
                    seekTo(0L)
                    return
                }
                val prev = PlayerHolder.computePrevIndex(app.settings.current.repeatMode)
                    ?: run {
                        seekTo(0L)
                        return
                    }
                PlayerHolder.requestSkipTo(this@PlaybackService, prev)
            }

            override fun seekToPreviousMediaItem() = seekToPrevious()
        }

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_PLAYER, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val session = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(pendingIntent)
            .build()
        mediaSession = session
        // مهم جداً في Media3: بدون addSession لا يعرف MediaNotificationManager بالجلسة ولا يظهر الإشعار في الستارة
        addSession(session)
        if (session.player.mediaItemCount > 0) {
            onUpdateNotification(session, false)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val result = super.onStartCommand(intent, flags, startId)
        val session = mediaSession
        if (session == null || session.player.mediaItemCount == 0) {
            return START_NOT_STICKY
        }
        return result
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        PlayerHolder.onPlayerRebuilt = null
        mediaSession?.let { session ->
            runCatching { removeSession(session) }
            runCatching { session.release() }
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "extra_open_player"
        private const val CHANNEL_ID = "alisalah_playback_channel"
        private const val NOTIFICATION_ID = 2001
    }
}
