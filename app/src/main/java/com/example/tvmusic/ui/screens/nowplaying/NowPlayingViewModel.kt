package com.example.tvmusic.ui.screens.nowplaying

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.PlaybackProgress
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NowPlayingViewModel @Inject constructor(
    private val playbackConnection: PlaybackConnection,
    private val musicRepository: MusicRepository,
    private val lyricsStore: com.example.tvmusic.data.local.LyricsStore
) : ViewModel() {

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState
    val progress: StateFlow<PlaybackProgress> = playbackConnection.progress

    val favoriteIds: StateFlow<Set<String>> = musicRepository.observeFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _sidecarLyrics = MutableStateFlow<String?>(null)
    val sidecarLyrics: StateFlow<String?> = _sidecarLyrics.asStateFlow()

    init {
        viewModelScope.launch {
            val tracks = playbackState.map { it.currentTrack }.distinctUntilChangedBy { it?.id }
            kotlinx.coroutines.flow.combine(tracks, lyricsStore.saved) { track, saved -> track to saved[track?.id] }
                .distinctUntilChanged()
                .collectLatest { (track, local) ->
                    _sidecarLyrics.value = local
                    if (local == null && track != null) _sidecarLyrics.value = musicRepository.getTrackLyrics(track)
                }
        }
    }

    fun togglePlayPause() = playbackConnection.togglePlayPause()
    fun seekToNext() = playbackConnection.seekToNext()
    fun seekToPrevious() = playbackConnection.seekToPrevious()
    fun seekForward10s() = playbackConnection.seekForward10s()
    fun seekBackward10s() = playbackConnection.seekBackward10s()
    fun seekTo(positionMs: Long) = playbackConnection.seekTo(positionMs)
    fun toggleShuffle() = playbackConnection.toggleShuffle()
    fun cycleRepeatMode() = playbackConnection.cycleRepeatMode()
    fun cyclePlaybackSpeed() = playbackConnection.cyclePlaybackSpeed()
    fun toggleMute() = playbackConnection.toggleMute()
    fun cycleSleepTimer() = playbackConnection.cycleSleepTimer()
    fun clearError() = playbackConnection.clearError()

    fun playFromQueue(index: Int) {
        val queue = playbackState.value.queue
        if (index in queue.indices) {
            playbackConnection.skipToQueueIndex(index)
            viewModelScope.launch { musicRepository.recordPlayHistory(queue[index]) }
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { musicRepository.toggleFavorite(track) }
    }

    /** Lấy tên thư mục hiện tại của bài (bản lưu trong "Nghe gần đây" có thể còn tên cũ). */
    fun openAlbum(fallback: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val id = playbackState.value.currentTrack?.id
            val album = musicRepository.observeDriveTracks().first().firstOrNull { it.id == id }?.album ?: fallback
            onReady(album.ifBlank { "Google Drive" })
        }
    }
}
