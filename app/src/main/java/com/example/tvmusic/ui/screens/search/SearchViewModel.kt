package com.example.tvmusic.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val sourceFilter: MusicSource? = null,
    val isLoading: Boolean = false,
    val searchResult: SearchResult? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState

    val favoriteIds: StateFlow<Set<String>> = musicRepository.observeFavoriteIds()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptySet()
        )

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
    }

    fun selectSourceFilter(source: MusicSource?) {
        _uiState.update { it.copy(sourceFilter = source) }
        if (_uiState.value.query.isNotBlank()) {
            executeSearch()
        }
    }

    fun searchQuickSuggestion(keyword: String) {
        _uiState.update { it.copy(query = keyword) }
        executeSearch()
    }

    fun executeSearch() {
        val currentQuery = _uiState.value.query.trim()
        if (currentQuery.isBlank()) return

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            musicRepository.searchAll(
                query = currentQuery,
                sourceFilter = _uiState.value.sourceFilter
            ).onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        searchResult = result,
                        errorMessage = null
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = error.localizedMessage ?: "Tìm kiếm thất bại"
                    )
                }
            }
        }
    }

    fun clearQuery() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                query = "",
                isLoading = false,
                searchResult = null,
                errorMessage = null
            )
        }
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

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            musicRepository.toggleFavorite(track)
        }
    }
}
