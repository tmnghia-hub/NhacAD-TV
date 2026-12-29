package com.example.tvmusic.player

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.tvmusic.domain.model.PlaybackProgress
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.RepeatMode
import com.example.tvmusic.domain.model.Track
import com.google.common.util.concurrent.FutureCallback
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
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaybackConnection @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    /** Tiến độ (vị trí/thời lượng/hẹn giờ) tách riêng: chỉ thanh tiến độ & lời bài hát nên đọc flow này. */
    private val _progress = MutableStateFlow(PlaybackProgress())
    val progress: StateFlow<PlaybackProgress> = _progress.asStateFlow()

    /** Giữ tên cũ cho tương thích: [playbackState] nay không còn đổi mỗi giây nên dùng trực tiếp. */
    val nowPlayingMeta: StateFlow<PlaybackState> get() = playbackState

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controllerDeferred = CompletableDeferred<MediaController>()
    private var mediaController: MediaController? = null
    private var progressPollingJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var cachedQueue: List<Track> = emptyList()
    private var lastTrackId: String? = null
    private var embeddedArtworkBytes: ByteArray? = null
    private var embeddedLyricsText: String? = null

    private val speedSteps = listOf(0.75f, 1.0f, 1.25f, 1.5f)

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem?.mediaId != lastTrackId) {
                lastTrackId = mediaItem?.mediaId
                embeddedArtworkBytes = mediaItem?.mediaMetadata?.artworkData
                embeddedLyricsText = null
            }
            _progress.update { it.copy(positionMs = 0L, durationMs = 0L) }
            syncStateFromPlayer(rebuildQueue = false)
            // Sang bài mới thì lỗi của bài trước không còn liên quan.
            _playbackState.update { if (it.errorMessage != null) it.copy(errorMessage = null) else it }
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            mediaMetadata.artworkData?.let { bytes ->
                embeddedArtworkBytes = bytes
                _playbackState.update { it.copy(embeddedArtwork = bytes) }
            }
        }

        // Chỉ dựng lại hàng đợi khi danh sách thật sự đổi; cập nhật thời lượng (SOURCE_UPDATE) không cần.
        override fun onTimelineChanged(timeline: Timeline, reason: Int) =
            syncStateFromPlayer(rebuildQueue = reason == Player.TIMELINE_CHANGE_REASON_PLAYLIST_CHANGED)

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer(rebuildQueue = false)
            if (isPlaying) {
                startProgressPolling()
                _playbackState.update { if (it.errorMessage != null) it.copy(errorMessage = null) else it }
            } else {
                stopProgressPolling()
                publishProgress()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) = syncStateFromPlayer(rebuildQueue = false)
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = syncStateFromPlayer(rebuildQueue = false)
        override fun onRepeatModeChanged(repeatMode: Int) = syncStateFromPlayer(rebuildQueue = false)
        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) = syncStateFromPlayer(rebuildQueue = false)

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(isPlaying = false, isBuffering = false, errorMessage = error.localizedMessage ?: "Không thể phát tệp âm thanh này")
            }
            stopProgressPolling()
        }
    }

    init { connect() }

    fun connect() {
        val existing = mediaController
        if (existing != null && existing.isConnected) return
        if (existing != null && !existing.isConnected) {
            existing.removeListener(playerListener)
            mediaController = null
            controllerFuture = null
        }
        if (controllerFuture != null) return

        val sessionToken = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
                    val mediaId = extras.getString(SESSION_EXTRA_MEDIA_ID)
                    val lyrics = extras.getString(SESSION_EXTRA_LYRICS)
                    if (mediaId == _playbackState.value.currentTrack?.id && !lyrics.isNullOrBlank()) {
                        embeddedLyricsText = lyrics
                        _playbackState.update { it.copy(embeddedLyrics = lyrics) }
                    }
                }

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
            object : FutureCallback<MediaController> {
                override fun onSuccess(result: MediaController) {
                    mediaController = result
                    result.addListener(playerListener)
                    if (!controllerDeferred.isCompleted) controllerDeferred.complete(result)
                    embeddedArtworkBytes = result.currentMediaItem?.mediaMetadata?.artworkData
                    syncStateFromPlayer(rebuildQueue = true)
                    if (result.isPlaying) startProgressPolling()
                }

                override fun onFailure(t: Throwable) {
                    controllerFuture = null
                    if (!controllerDeferred.isCompleted) controllerDeferred.completeExceptionally(t)
                    controllerDeferred = CompletableDeferred()
                    _playbackState.update { it.copy(errorMessage = "Không thể kết nối dịch vụ phát nhạc") }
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

    fun playQueue(tracks: List<Track>, startIndex: Int = 0, startPositionMs: Long = 0L) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val maxQueueSize = 250
        val (windowedTracks, adjustedIndex) = if (tracks.size > maxQueueSize) {
            val half = maxQueueSize / 2
            val start = (safeIndex - half).coerceIn(0, tracks.size - maxQueueSize)
            tracks.subList(start, start + maxQueueSize).toList() to (safeIndex - start)
        } else {
            tracks to safeIndex
        }
        scope.launch {
            val controller = awaitController() ?: return@launch
            val mediaItems = withContext(Dispatchers.Default) { windowedTracks.map { it.toMediaItem() } }
            cachedQueue = windowedTracks
            lastTrackId = windowedTracks[adjustedIndex].id
            embeddedArtworkBytes = null
            embeddedLyricsText = null
            controller.setMediaItems(mediaItems, adjustedIndex, startPositionMs)
            controller.prepare()
            controller.play()
            _playbackState.update { it.copy(errorMessage = null, embeddedArtwork = null, embeddedLyrics = null) }
        }
    }

    fun skipToQueueIndex(index: Int) {
        scope.launch {
            val controller = awaitController() ?: return@launch
            if (index in 0 until controller.mediaItemCount) {
                embeddedArtworkBytes = null
                embeddedLyricsText = null
                controller.seekToDefaultPosition(index)
                if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) controller.prepare()
                controller.play()
                _playbackState.update { it.copy(errorMessage = null, embeddedArtwork = null, embeddedLyrics = null) }
            }
        }
    }

    /** Chèn bài vào ngay sau bài đang phát; chưa phát gì thì phát luôn. */
    fun playNext(track: Track) {
        val controller = mediaController
        if (controller == null || controller.mediaItemCount == 0) playQueue(listOf(track))
        else controller.addMediaItem(controller.currentMediaItemIndex + 1, track.toMediaItem())
    }

    fun addToQueue(track: Track) {
        val controller = mediaController
        if (controller == null || controller.mediaItemCount == 0) playQueue(listOf(track))
        else controller.addMediaItem(track.toMediaItem())
    }

    fun togglePlayPause() {
        scope.launch {
            val controller = awaitController() ?: return@launch
            if (controller.isPlaying) controller.pause()
            else {
                if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) controller.prepare()
                controller.play()
            }
        }
    }

    fun play() {
        scope.launch {
            val controller = awaitController() ?: return@launch
            if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) controller.prepare()
            controller.play()
        }
    }

    fun pause() { mediaController?.pause() }

    fun seekToNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            resumeIfStopped(controller)
        }
    }

    fun seekToPrevious() {
        val controller = mediaController ?: return
        if (controller.hasPreviousMediaItem() && controller.currentPosition < 4_000L) {
            controller.seekToPreviousMediaItem()
            resumeIfStopped(controller)
        } else {
            controller.seekTo(0L)
        }
    }

    /** Sau lỗi phát player ở trạng thái IDLE: chuyển bài phải prepare() lại thì mới phát tiếp. */
    private fun resumeIfStopped(controller: MediaController) {
        if (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED) {
            controller.prepare()
        }
        controller.play()
    }

    fun seekForward10s() {
        val controller = mediaController ?: return
        val maxDur = resolveDuration(controller).takeIf { it > 0L } ?: Long.MAX_VALUE
        seekTo((controller.currentPosition + 10_000L).coerceAtMost(maxDur))
    }

    fun seekBackward10s() {
        val controller = mediaController ?: return
        seekTo((controller.currentPosition - 10_000L).coerceAtLeast(0L))
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val safePos = positionMs.coerceAtLeast(0L)
        controller.seekTo(safePos)
        _progress.update { it.copy(positionMs = safePos) }
    }

    fun toggleShuffle() {
        mediaController?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        controller.repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun cyclePlaybackSpeed() {
        val controller = mediaController ?: return
        val current = controller.playbackParameters.speed
        val idx = speedSteps.indexOfFirst { kotlin.math.abs(it - current) < 0.05f }
        val nextSpeed = speedSteps[(idx + 1) % speedSteps.size]
        controller.setPlaybackSpeed(nextSpeed)
        _playbackState.update { it.copy(playbackSpeed = nextSpeed) }
    }

    fun toggleMute() {
        val controller = mediaController ?: return
        val newMuted = !_playbackState.value.isMuted
        controller.volume = if (newMuted) 0f else 1f
        _playbackState.update { it.copy(isMuted = newMuted) }
    }

    fun cycleSleepTimer() {
        val currentMin = _progress.value.sleepTimerRemainingMs?.let { (it / 60_000L).toInt() }
        val nextMin = when {
            currentMin == null -> 15
            currentMin <= 15 -> 30
            currentMin <= 30 -> 60
            else -> null
        }
        setSleepTimerMinutes(nextMin)
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _progress.update { it.copy(sleepTimerRemainingMs = null) }
            return
        }
        var remainingMs = minutes * 60_000L
        _progress.update { it.copy(sleepTimerRemainingMs = remainingMs) }
        sleepTimerJob = scope.launch {
            while (remainingMs > 0L && isActive) {
                delay(1_000L)
                remainingMs -= 1_000L
                _progress.update { it.copy(sleepTimerRemainingMs = remainingMs.coerceAtLeast(0L)) }
            }
            if (isActive) {
                pause()
                _progress.update { it.copy(sleepTimerRemainingMs = null) }
            }
        }
    }

    fun clearError() { _playbackState.update { it.copy(errorMessage = null) } }

    fun handleMediaKeyEvent(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlayPause(); true }
            KeyEvent.KEYCODE_MEDIA_PLAY -> { play(); true }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> { pause(); true }
            KeyEvent.KEYCODE_MEDIA_NEXT -> { seekToNext(); true }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { seekToPrevious(); true }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { seekForward10s(); true }
            KeyEvent.KEYCODE_MEDIA_REWIND -> { seekBackward10s(); true }
            KeyEvent.KEYCODE_MEDIA_STOP -> { mediaController?.stop(); true }
            else -> false
        }
    }

    fun release() {
        stopProgressPolling()
        sleepTimerJob?.cancel()
        cachedQueue = emptyList()
        embeddedArtworkBytes = null
        embeddedLyricsText = null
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
                publishProgress()
                delay(500L)
            }
        }
    }

    private fun publishProgress() {
        val controller = mediaController ?: return
        val pos = controller.currentPosition.coerceAtLeast(0L)
        val dur = resolveDuration(controller)
        _progress.update { if (it.positionMs == pos && it.durationMs == dur) it else it.copy(positionMs = pos, durationMs = dur) }
    }

    private fun stopProgressPolling() {
        progressPollingJob?.cancel()
        progressPollingJob = null
    }

    private fun syncStateFromPlayer(rebuildQueue: Boolean) {
        val controller = mediaController ?: return
        val count = controller.mediaItemCount
        if (rebuildQueue || cachedQueue.size != count) {
            // Hàng đợi do chính app đặt (playQueue) đã được cache sẵn: so nhanh đầu/cuối để khỏi parse lại toàn bộ.
            val sameAsCache = count > 0 && cachedQueue.size == count &&
                cachedQueue.first().id == controller.getMediaItemAt(0).mediaId &&
                cachedQueue.last().id == controller.getMediaItemAt(count - 1).mediaId
            if (!sameAsCache) {
                cachedQueue = buildList(count) {
                    for (index in 0 until count) controller.getMediaItemAt(index).toTrack()?.let(::add)
                }
            }
        }
        val currentIndex = if (controller.currentMediaItemIndex in cachedQueue.indices) controller.currentMediaItemIndex else -1
        val currentTrack = cachedQueue.getOrNull(currentIndex) ?: controller.currentMediaItem?.toTrack()
        val repeatMode = when (controller.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }

        _playbackState.update { previous ->
            previous.copy(
                currentTrack = currentTrack,
                queue = cachedQueue,
                currentIndex = currentIndex,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = repeatMode,
                playbackSpeed = controller.playbackParameters.speed,
                embeddedArtwork = embeddedArtworkBytes,
                embeddedLyrics = embeddedLyricsText,
                nextIndex = controller.nextMediaItemIndex
            )
        }
        publishProgress()
    }

    private fun resolveDuration(controller: MediaController, currentTrack: Track? = _playbackState.value.currentTrack): Long {
        val playerDuration = controller.duration
        return if (playerDuration > 0L) playerDuration else (currentTrack?.durationMs ?: 0L)
    }
}
