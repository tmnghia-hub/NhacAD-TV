package com.example.tvmusic.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.annotation.OptIn
import androidx.core.content.IntentCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Metadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.extractor.metadata.id3.BinaryFrame
import androidx.media3.extractor.metadata.id3.CommentFrame
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dagger.hilt.android.AndroidEntryPoint
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import java.nio.charset.Charset
import javax.inject.Inject

const val SESSION_EXTRA_LYRICS = "session_extra_embedded_lyrics"
const val SESSION_EXTRA_MEDIA_ID = "session_extra_embedded_media_id"

@AndroidEntryPoint
class MusicPlaybackService : MediaSessionService() {

    @Inject lateinit var audioAttributes: AudioAttributes
    @Inject lateinit var mediaSourceFactory: MediaSource.Factory

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    private var enhancer: AudioEnhancer? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val renderersFactory = NextRenderersFactory(this)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
            .setEnableDecoderFallback(true)

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(20_000, 60_000, 700, 2_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val exoPlayer = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        // Đệm trước 10 giây của bài kế tiếp để chuyển bài gần như không phải chờ
        exoPlayer.setPreloadConfiguration(ExoPlayer.PreloadConfiguration(10_000_000L))
        player = exoPlayer
        enhancer = AudioEnhancer(this, exoPlayer)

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

        val session = sessionBuilder.build()
        mediaSession = session

        exoPlayer.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                session.setSessionExtras(Bundle.EMPTY)
            }

            override fun onMetadata(metadata: Metadata) {
                val extractedLyrics = extractLyricsFromMetadata(metadata) ?: return
                val currentId = exoPlayer.currentMediaItem?.mediaId ?: return
                val extras = Bundle().apply {
                    putString(SESSION_EXTRA_LYRICS, extractedLyrics)
                    putString(SESSION_EXTRA_MEDIA_ID, currentId)
                }
                session.setSessionExtras(extras)
            }
        })
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Người dùng vuốt đóng app: dừng nhạc và tắt dịch vụ
        mediaSession?.player?.run { pause(); stop() }
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        enhancer?.release()
        enhancer = null
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }

    @UnstableApi
    private fun extractLyricsFromMetadata(metadata: Metadata): String? {
        for (i in 0 until metadata.length()) {
            when (val entry = metadata.get(i)) {
                is VorbisComment -> {
                    if (entry.key.equals("LYRICS", true) || entry.key.equals("UNSYNCEDLYRICS", true) || entry.key.equals("SYNCEDLYRICS", true)) {
                        if (entry.value.isNotBlank()) return entry.value.trim()
                    }
                }
                is TextInformationFrame -> {
                    val desc = entry.description.orEmpty()
                    if (entry.id.equals("USLT", true) || (entry.id.equals("TXXX", true) && desc.contains("lyric", ignoreCase = true))) {
                        val text = entry.values.joinToString("\n").trim()
                        if (text.isNotBlank()) return text
                    }
                }
                is CommentFrame -> {
                    if (entry.description.contains("lyric", ignoreCase = true) && entry.text.isNotBlank()) {
                        return entry.text.trim()
                    }
                }
                is BinaryFrame -> {
                    if (entry.id.equals("USLT", true)) {
                        parseId3Uslt(entry.data)?.let { return it }
                    }
                }
            }
        }
        return null
    }

    private fun parseId3Uslt(data: ByteArray): String? {
        if (data.size <= 5) return null
        val encoding = data[0].toInt() and 0xFF
        val charset: Charset = when (encoding) {
            1 -> Charsets.UTF_16
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.ISO_8859_1
        }
        var offset = 4 // skip encoding + 3-byte language
        if (encoding == 1 || encoding == 2) {
            while (offset + 1 < data.size) {
                if (data[offset] == 0.toByte() && data[offset + 1] == 0.toByte()) {
                    offset += 2
                    break
                }
                offset += 2
            }
        } else {
            while (offset < data.size) {
                if (data[offset] == 0.toByte()) {
                    offset += 1
                    break
                }
                offset++
            }
        }
        if (offset >= data.size) return null
        return String(data, offset, data.size - offset, charset).trim().takeIf { it.isNotBlank() }
    }

    @UnstableApi
    private inner class TvMediaSessionCallback : MediaSession.Callback {
        override fun onMediaButtonEvent(
            session: MediaSession,
            controllerInfo: MediaSession.ControllerInfo,
            intent: Intent
        ): Boolean {
            val keyEvent = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                ?: return super.onMediaButtonEvent(session, controllerInfo, intent)
            if (keyEvent.action != KeyEvent.ACTION_DOWN) return super.onMediaButtonEvent(session, controllerInfo, intent)

            val sessionPlayer = session.player
            return when (keyEvent.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                    if (sessionPlayer.isPlaying) sessionPlayer.pause()
                    else {
                        if (sessionPlayer.playbackState == Player.STATE_IDLE || sessionPlayer.playbackState == Player.STATE_ENDED) sessionPlayer.prepare()
                        sessionPlayer.play()
                    }
                    true
                }
                KeyEvent.KEYCODE_MEDIA_PLAY -> {
                    if (sessionPlayer.playbackState == Player.STATE_IDLE || sessionPlayer.playbackState == Player.STATE_ENDED) sessionPlayer.prepare()
                    sessionPlayer.play()
                    true
                }
                KeyEvent.KEYCODE_MEDIA_PAUSE -> { sessionPlayer.pause(); true }
                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    if (sessionPlayer.hasNextMediaItem()) sessionPlayer.seekToNextMediaItem()
                    true
                }
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    if (sessionPlayer.hasPreviousMediaItem()) sessionPlayer.seekToPreviousMediaItem() else sessionPlayer.seekTo(0L)
                    true
                }
                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                    val dur = sessionPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                    sessionPlayer.seekTo((sessionPlayer.currentPosition + 10_000L).coerceAtMost(dur))
                    true
                }
                KeyEvent.KEYCODE_MEDIA_REWIND -> {
                    sessionPlayer.seekTo((sessionPlayer.currentPosition - 10_000L).coerceAtLeast(0L))
                    true
                }
                KeyEvent.KEYCODE_MEDIA_STOP -> { sessionPlayer.stop(); true }
                else -> super.onMediaButtonEvent(session, controllerInfo, intent)
            }
        }
    }
}
