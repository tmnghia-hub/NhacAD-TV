package com.example.tvmusic.player

import android.app.PendingIntent
import android.content.Intent
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.IntentCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MusicPlaybackService : MediaSessionService() {

    @Inject
    lateinit var audioAttributes: AudioAttributes

    @Inject
    lateinit var mediaSourceFactory: MediaSource.Factory

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player = exoPlayer

        val sessionBuilder = MediaSession.Builder(this, exoPlayer)
            .setCallback(TvMediaSessionCallback())

        packageManager.getLaunchIntentForPackage(packageName)?.let { launchIntent ->
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            sessionBuilder.setSessionActivity(pendingIntent)
        }

        mediaSession = sessionBuilder.build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = mediaSession?.player
        if (currentPlayer == null ||
            !currentPlayer.playWhenReady ||
            currentPlayer.mediaItemCount == 0 ||
            currentPlayer.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    @UnstableApi
    private inner class TvMediaSessionCallback : MediaSession.Callback {

        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent
        ): Boolean {
            val keyEvent = IntentCompat.getParcelableExtra(
                intent,
                Intent.EXTRA_KEY_EVENT,
                KeyEvent::class.java
            ) ?: return super.onMediaButtonEvent(session, controllerInfo, intent)

            if (keyEvent.action != KeyEvent.ACTION_DOWN) {
                return super.onMediaButtonEvent(session, controllerInfo, intent)
            }

            val sessionPlayer = session.player
            return when (keyEvent.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    if (sessionPlayer.isPlaying) {
                        sessionPlayer.pause()
                    } else {
                        if (sessionPlayer.playbackState == Player.STATE_IDLE ||
                            sessionPlayer.playbackState == Player.STATE_ENDED
                        ) {
                            sessionPlayer.prepare()
                        }
                        sessionPlayer.play()
                    }
                    true
                }

                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    if (sessionPlayer.playbackState == Player.STATE_IDLE ||
                        sessionPlayer.playbackState == Player.STATE_ENDED
                    ) {
                        sessionPlayer.prepare()
                    }
                    sessionPlayer.play()
                    true
                }

                KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                    sessionPlayer.pause()
                    true
                }

                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    if (sessionPlayer.hasNextMediaItem()) {
                        sessionPlayer.seekToNextMediaItem()
                    }
                    true
                }

                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    if (sessionPlayer.hasPreviousMediaItem()) {
                        sessionPlayer.seekToPreviousMediaItem()
                    } else {
                        sessionPlayer.seekTo(0L)
                    }
                    true
                }

                KeyEvent.KEYCODE_MEDIA_STOP -> {
                    sessionPlayer.stop()
                    true
                }

                else -> super.onMediaButtonEvent(session, controllerInfo, intent)
            }
        }
    }
}
