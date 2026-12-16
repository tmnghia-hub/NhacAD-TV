package com.example.tvmusic.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val formatFilter: String? = null,
    val availableFormats: List<String> = emptyList(),
    val searchResult: SearchResult = SearchResult("")
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val queryState = MutableStateFlow("")
    private val formatFilterState = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SearchUiState> = combine(
        queryState,
        formatFilterState,
        musicRepository.observeDriveTracks()
    ) { query, formatFilter, allTracks ->
        val trimmed = query.trim()
        val formats = allTracks.mapNotNull { it.formatLabel?.takeIf { f -> f.isNotBlank() } }.distinct().sorted()
        val filtered = allTracks.filter { track ->
            val matchText = trimmed.isBlank() ||
                track.title.contains(trimmed, ignoreCase = true) ||
                track.artist.contains(trimmed, ignoreCase = true) ||
                track.album.contains(trimmed, ignoreCase = true) ||
                (track.formatLabel?.contains(trimmed, ignoreCase = true) == true)
            val matchFormat = formatFilter.isNullOrBlank() || track.formatLabel.equals(formatFilter, ignoreCase = true)
            matchText && matchFormat
        }
        SearchUiState(
            query = query,
            formatFilter = formatFilter,
            availableFormats = formats,
            searchResult = SearchResult(query = trimmed, driveTracks = filtered)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState

    val favoriteIds: StateFlow<Set<String>> = musicRepository.observeFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun onQueryChange(newQuery: String) { queryState.value = newQuery }

    fun selectFormatFilter(format: String?) { formatFilterState.value = format }

    fun clearQuery() {
        queryState.value = ""
        formatFilterState.value = null
    }

    fun playTrack(track: Track, queue: List<Track>) {
        playbackConnection.playTrack(track, queue)
        viewModelScope.launch { musicRepository.recordPlayHistory(track) }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { musicRepository.toggleFavorite(track) }
    }
}
