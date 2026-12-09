package com.example.tvmusic.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val allSections: List<HomeSection> = emptyList(),
    val selectedSourceFilter: MusicSource? = null,
    val errorMessage: String? = null
) {
    val visibleSections: List<HomeSection>
        get() = if (selectedSourceFilter == null) allSections else allSections.filter { it.source == selectedSourceFilter }

    val featuredTrack: Track?
        get() = visibleSections.firstOrNull()?.tracks?.firstOrNull()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val _rawState = MutableStateFlow(HomeUiState())

    val uiState: StateFlow<HomeUiState> = combine(
        _rawState,
        musicRepository.observeDriveTracks()
    ) { raw, driveTracks ->
        val mergedSections = raw.allSections.filterNot { it.id == "google_drive" }.toMutableList()
        if (driveTracks.isNotEmpty()) {
            mergedSections.add(
                0,
                HomeSection(
                    id = "google_drive",
                    title = "Kho nhạc Google Drive của bạn",
                    subtitle = "Lossless FLAC, WAV, ALAC, MP3, M4A, OPUS • ${driveTracks.size} bài",
                    source = MusicSource.GOOGLE_DRIVE,
                    style = SectionStyle.HORIZONTAL_CARDS,
                    tracks = driveTracks
                )
            )
        }
        raw.copy(
            isLoading = raw.isLoading && mergedSections.isEmpty(),
            allSections = mergedSections
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState
    private var loadJob: Job? = null

    init { loadHome(forceRefresh = false) }

    fun loadHome(forceRefresh: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _rawState.update { it.copy(isLoading = it.allSections.isEmpty(), isRefreshing = true, errorMessage = null) }
            musicRepository.observeHomeSections(forceRefresh = forceRefresh)
                .catch { error ->
                    _rawState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = if (it.allSections.isEmpty()) error.localizedMessage ?: "Không thể tải trang chủ" else null) }
                }
                .onCompletion { cause ->
                    if (cause == null) {
                        _rawState.update { it.copy(isLoading = false, isRefreshing = false, errorMessage = if (it.allSections.isEmpty()) "Không tải được dữ liệu. Hãy kiểm tra kết nối mạng." else null) }
                    }
                }
                .collect { sections ->
                    _rawState.update { it.copy(isLoading = false, allSections = sections, errorMessage = null) }
                }
        }
    }

    fun selectSourceFilter(source: MusicSource?) { _rawState.update { it.copy(selectedSourceFilter = source) } }

    fun playTrack(track: Track, queue: List<Track>) {
        playbackConnection.playTrack(track, queue)
        viewModelScope.launch {
            musicRepository.recordPlayHistory(track)
            if (track.source == MusicSource.RADIO_BROWSER) musicRepository.registerRadioClick(track.sourceId)
        }
    }
}
