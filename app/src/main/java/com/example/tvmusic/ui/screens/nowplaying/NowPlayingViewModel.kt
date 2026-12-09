package com.example.tvmusic.ui.screens.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NowPlayingViewModel @Inject constructor(
    private val playbackConnection: PlaybackConnection,
    private val musicRepository: MusicRepository
) : ViewModel() {

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState

    val favoriteIds: StateFlow<Set<String>> = musicRepository.observeFavoriteIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    fun togglePlayPause() = playbackConnection.togglePlayPause()

    fun seekToNext() = playbackConnection.seekToNext()

    fun seekToPrevious() = playbackConnection.seekToPrevious()

    fun seekForward10s() {
        val state = playbackState.value
        if (state.currentTrack?.isLive == true) return
        val maxDur = state.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
        playbackConnection.seekTo((state.currentPositionMs + 10_000L).coerceAtMost(maxDur))
    }

    fun seekBackward10s() {
        val state = playbackState.value
        if (state.currentTrack?.isLive == true) return
        playbackConnection.seekTo((state.currentPositionMs - 10_000L).coerceAtLeast(0L))
    }

    fun toggleShuffle() = playbackConnection.toggleShuffle()

    fun cycleRepeatMode() = playbackConnection.cycleRepeatMode()

    fun clearError() = playbackConnection.clearError()

    fun playFromQueue(index: Int) {
        val queue = playbackState.value.queue
        if (index in queue.indices) {
            val target = queue[index]
            playbackConnection.skipToQueueIndex(index)
            viewModelScope.launch {
                musicRepository.recordPlayHistory(target)
                if (target.source == MusicSource.RADIO_BROWSER) {
                    musicRepository.registerRadioClick(target.sourceId)
                }
            }
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            musicRepository.toggleFavorite(track)
        }
    }
}
