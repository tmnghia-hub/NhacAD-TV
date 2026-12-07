package com.example.tvmusic.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val allSections: List<HomeSection> = emptyList(),
    val selectedSourceFilter: MusicSource? = null,
    val errorMessage: String? = null
) {
    val visibleSections: List<HomeSection>
        get() = if (selectedSourceFilter == null) {
            allSections
        } else {
            allSections.filter { it.source == selectedSourceFilter }
        }
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState

    init {
        loadHome(forceRefresh = false)
    }

    fun loadHome(forceRefresh: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            musicRepository.getHomeSections(forceRefresh = forceRefresh)
                .onSuccess { sections ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            allSections = sections,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage ?: "Không thể tải trang chủ"
                        )
                    }
                }
        }
    }

    fun selectSourceFilter(source: MusicSource?) {
        _uiState.update { it.copy(selectedSourceFilter = source) }
    }

    fun playTrack(track: Track, queue: List<Track>) {
        playbackConnection.playTrack(track, queue)
        viewModelScope.launch {
            musicRepository.recordPlayHistory(track)
            if (track.source == MusicSource.RADIO_BROWSER) {
                musicRepository.registerRadioClick(track.sourceId)
            }
        }
    }
}
