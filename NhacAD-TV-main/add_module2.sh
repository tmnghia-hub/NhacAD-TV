# add_module2.sh
set -euo pipefail

mkdir -p app/src/main/java/com/example/tvmusic/player
mkdir -p app/src/main/java/com/example/tvmusic/di

cat << 'EOF' > app/src/main/java/com/example/tvmusic/player/MediaItemMapper.kt
package com.example.tvmusic.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track

private const val EXTRA_SOURCE_ID = "extra_source_id"
private const val EXTRA_SOURCE_NAME = "extra_source_name"
private const val EXTRA_STREAM_URL = "extra_stream_url"
private const val EXTRA_DURATION_MS = "extra_duration_ms"
private const val EXTRA_IS_LIVE = "extra_is_live"
private const val EXTRA_COUNTRY = "extra_country"
private const val EXTRA_BITRATE_KBPS = "extra_bitrate_kbps"
private const val EXTRA_TAGS = "extra_tags"
private const val EXTRA_LYRICS = "extra_lyrics"

fun Track.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putString(EXTRA_SOURCE_ID, sourceId)
        putString(EXTRA_SOURCE_NAME, source.name)
        putString(EXTRA_STREAM_URL, streamUrl)
        putLong(EXTRA_DURATION_MS, durationMs)
        putBoolean(EXTRA_IS_LIVE, isLive)
        country?.let { putString(EXTRA_COUNTRY, it) }
        bitrateKbps?.let { putInt(EXTRA_BITRATE_KBPS, it) }
        if (tags.isNotEmpty()) {
            putStringArrayList(EXTRA_TAGS, ArrayList(tags))
        }
        lyrics?.let { putString(EXTRA_LYRICS, it) }
    }

    val metadataBuilder = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setIsPlayable(true)
        .setMediaType(
            if (isLive) MediaMetadata.MEDIA_TYPE_RADIO_STATION
            else MediaMetadata.MEDIA_TYPE_MUSIC
        )
        .setExtras(extras)

    artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
        metadataBuilder.setArtworkUri(Uri.parse(url))
    }

    val itemBuilder = MediaItem.Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        .setMediaMetadata(metadataBuilder.build())

    if (streamUrl.contains(".m3u8", ignoreCase = true)) {
        itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
    }

    return itemBuilder.build()
}

fun MediaItem.toTrack(): Track? {
    val metadata = mediaMetadata
    val extras = metadata.extras
    val streamUrl = extras?.getString(EXTRA_STREAM_URL)
        ?: localConfiguration?.uri?.toString()
        ?: return null

    val sourceName = extras?.getString(EXTRA_SOURCE_NAME)
    val source = MusicSource.entries.firstOrNull { it.name == sourceName }
        ?: MusicSource.RADIO_BROWSER

    val hasBitrate = extras?.containsKey(EXTRA_BITRATE_KBPS) == true

    return Track(
        id = mediaId,
        sourceId = extras?.getString(EXTRA_SOURCE_ID) ?: mediaId,
        title = metadata.title?.toString().orEmpty().ifBlank { "Không rõ tiêu đề" },
        artist = metadata.artist?.toString().orEmpty().ifBlank { "Không rõ nghệ sĩ" },
        album = metadata.albumTitle?.toString().orEmpty(),
        artworkUrl = metadata.artworkUri?.toString(),
        streamUrl = streamUrl,
        durationMs = extras?.getLong(EXTRA_DURATION_MS) ?: 0L,
        source = source,
        isLive = extras?.getBoolean(EXTRA_IS_LIVE) ?: false,
        tags = extras?.getStringArrayList(EXTRA_TAGS)?.toList().orEmpty(),
        country = extras?.getString(EXTRA_COUNTRY),
        bitrateKbps = if (hasBitrate) extras?.getInt(EXTRA_BITRATE_KBPS) else null,
        lyrics = extras?.getString(EXTRA_LYRICS)
    )
}
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/player/MusicPlaybackService.kt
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
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/player/PlaybackConnection.kt
package com.example.tvmusic.player

import android.content.ComponentName
import android.content.Context
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.RepeatMode
import com.example.tvmusic.domain.model.Track
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaybackConnection @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controllerDeferred = CompletableDeferred<MediaController>()
    private var mediaController: MediaController? = null
    private var progressPollingJob: Job? = null

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncStateFromPlayer()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncStateFromPlayer()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer()
            if (isPlaying) startProgressPolling() else stopProgressPolling()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncStateFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncStateFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncStateFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update { state ->
                state.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Không thể phát nguồn âm thanh này"
                )
            }
            stopProgressPolling()
        }
    }

    init {
        connect()
    }

    fun connect() {
        if (mediaController != null || controllerFuture != null) return

        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future

        Futures.addCallback(
            future,
            object : com.google.common.util.concurrent.FutureCallback<MediaController> {
                override fun onSuccess(result: MediaController) {
                    mediaController = result
                    result.addListener(playerListener)
                    if (!controllerDeferred.isCompleted) {
                        controllerDeferred.complete(result)
                    }
                    syncStateFromPlayer()
                    if (result.isPlaying) {
                        startProgressPolling()
                    }
                }

                override fun onFailure(t: Throwable) {
                    controllerFuture = null
                    if (!controllerDeferred.isCompleted) {
                        controllerDeferred.completeExceptionally(t)
                    }
                    controllerDeferred = CompletableDeferred()
                    _playbackState.update {
                        it.copy(errorMessage = "Không thể kết nối dịch vụ phát nhạc")
                    }
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        val resolvedQueue = if (queue.isEmpty()) listOf(track) else queue
        val targetIndex = resolvedQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playQueue(resolvedQueue, targetIndex)
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)

        scope.launch {
            val controller = awaitController() ?: return@launch
            val mediaItems = tracks.map { it.toMediaItem() }
            controller.setMediaItems(mediaItems, safeIndex, 0L)
            controller.prepare()
            controller.play()
            _playbackState.update { it.copy(errorMessage = null) }
        }
    }

    fun togglePlayPause() {
        scope.launch {
            val controller = awaitController() ?: return@launch
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_IDLE ||
                    controller.playbackState == Player.STATE_ENDED
                ) {
                    controller.prepare()
                }
                controller.play()
            }
        }
    }

    fun play() {
        scope.launch {
            val controller = awaitController() ?: return@launch
            if (controller.playbackState == Player.STATE_IDLE ||
                controller.playbackState == Player.STATE_ENDED
            ) {
                controller.prepare()
            }
            controller.play()
        }
    }

    fun pause() {
        mediaController?.pause()
    }

    fun seekToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun seekToPrevious() {
        val controller = mediaController ?: return
        if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val currentTrack = _playbackState.value.currentTrack
        if (currentTrack?.isLive == true) return
        val safePos = positionMs.coerceAtLeast(0L)
        controller.seekTo(safePos)
        _playbackState.update { it.copy(currentPositionMs = safePos) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun clearError() {
        _playbackState.update { it.copy(errorMessage = null) }
    }

    fun handleMediaKeyEvent(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                togglePlayPause()
                true
            }

            KeyEvent.KEYCODE_MEDIA_PLAY -> {
                play()
                true
            }

            KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                pause()
                true
            }

            KeyEvent.KEYCODE_MEDIA_NEXT -> {
                seekToNext()
                true
            }

            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                seekToPrevious()
                true
            }

            KeyEvent.KEYCODE_MEDIA_STOP -> {
                mediaController?.stop()
                true
            }

            else -> false
        }
    }

    fun release() {
        stopProgressPolling()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private suspend fun awaitController(): MediaController? {
        mediaController?.let { return it }
        connect()
        return runCatching { controllerDeferred.await() }.getOrNull()
    }

    private fun startProgressPolling() {
        if (progressPollingJob?.isActive == true) return
        progressPollingJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val isLive = _playbackState.value.currentTrack?.isLive == true
                    if (!isLive) {
                        val pos = controller.currentPosition.coerceAtLeast(0L)
                        val dur = resolveDuration(controller)
                        _playbackState.update { state ->
                            state.copy(
                                currentPositionMs = pos,
                                durationMs = dur
                            )
                        }
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressPollingJob?.cancel()
        progressPollingJob = null
    }

    private fun syncStateFromPlayer() {
        val controller = mediaController ?: return
        val queue = buildList {
            for (index in 0 until controller.mediaItemCount) {
                controller.getMediaItemAt(index).toTrack()?.let(::add)
            }
        }
        val currentTrack = controller.currentMediaItem?.toTrack()
        val currentIndex = if (controller.currentMediaItemIndex in queue.indices) {
            controller.currentMediaItemIndex
        } else {
            -1
        }
        val repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }

        _playbackState.update { previous ->
            previous.copy(
                currentTrack = currentTrack,
                queue = queue,
                currentIndex = currentIndex,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                currentPositionMs = if (currentTrack?.isLive == true) {
                    0L
                } else {
                    controller.currentPosition.coerceAtLeast(0L)
                },
                durationMs = if (currentTrack?.isLive == true) {
                    0L
                } else {
                    resolveDuration(controller, currentTrack)
                },
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = repeatMode
            )
        }
    }

    private fun resolveDuration(
        controller: MediaController,
        currentTrack: Track? = _playbackState.value.currentTrack
    ): Long {
        val playerDuration = controller.duration
        return if (playerDuration > 0L) {
            playerDuration
        } else {
            currentTrack?.durationMs ?: 0L
        }
    }
}
EOF

cat << 'EOF' > app/src/main/java/com/example/tvmusic/di/MediaModule.kt
package com.example.tvmusic.di

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object MediaModule {

    @Provides
    @Singleton
    fun provideAudioAttributes(): AudioAttributes {
        return AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
    }

    @Provides
    @Singleton
    @OptIn(UnstableApi::class)
    fun provideHttpDataSourceFactory(): DefaultHttpDataSource.Factory {
        return DefaultHttpDataSource.Factory()
            .setUserAgent("TvMusic/1.0 (AndroidTV; Media3)")
            .setConnectTimeoutMs(15_000)
            .setReadTimeoutMs(20_000)
            .setAllowCrossProtocolRedirects(true)
    }

    @Provides
    @Singleton
    @OptIn(UnstableApi::class)
    fun provideMediaSourceFactory(
        @ApplicationContext context: Context,
        httpDataSourceFactory: DefaultHttpDataSource.Factory
    ): MediaSource.Factory {
        val dataSourceFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)
        return DefaultMediaSourceFactory(dataSourceFactory)
    }
}
EOF

echo "==> Da them xong 4 file cua Module 2!"