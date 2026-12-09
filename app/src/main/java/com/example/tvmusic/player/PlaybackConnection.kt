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
        val existing = mediaController
        if (existing != null && existing.isConnected) return
        if (existing != null && !existing.isConnected) {
            existing.removeListener(playerListener)
            mediaController = null
            controllerFuture = null
        }
        if (controllerFuture != null) return

        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicPlaybackService::class.java)
        )
        val future = MediaController.Builder(context, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    stopProgressPolling()
                    controller.removeListener(playerListener)
                    if (mediaController === controller) {
                        mediaController = null
                        controllerFuture = null
                        controllerDeferred = CompletableDeferred()
                    }
                }
            })
            .buildAsync()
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

    fun skipToQueueIndex(index: Int) {
        scope.launch {
            val controller = awaitController() ?: return@launch
            if (index in 0 until controller.mediaItemCount) {
                controller.seekToDefaultPosition(index)
                if (controller.playbackState == Player.STATE_IDLE ||
                    controller.playbackState == Player.STATE_ENDED
                ) {
                    controller.prepare()
                }
                controller.play()
                _playbackState.update { it.copy(errorMessage = null) }
            }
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
        controllerDeferred = CompletableDeferred()
    }

    private suspend fun awaitController(): MediaController? {
        mediaController?.takeIf { it.isConnected }?.let { return it }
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
