package com.example.tvmusic.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LibraryTab(val title: String) {
    FAVORITES("Yêu thích"),
    RECENT("Nghe gần đây"),
    ALBUMS("Album Jamendo")
}

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.FAVORITES,
    val favorites: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val selectedAlbum: Album? = null,
    val selectedAlbumTracks: List<Track> = emptyList(),
    val isLoadingAlbums: Boolean = false
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val selectedTab = MutableStateFlow(LibraryTab.FAVORITES)
    private val albumsState = MutableStateFlow<List<Album>>(emptyList())
    private val selectedAlbum = MutableStateFlow<Album?>(null)
    private val selectedAlbumTracks = MutableStateFlow<List<Track>>(emptyList())
    private val isLoadingAlbums = MutableStateFlow(false)
    private var albumTracksJob: kotlinx.coroutines.Job? = null

    val uiState: StateFlow<LibraryUiState> = combine(
        selectedTab,
        musicRepository.observeFavorites(),
        musicRepository.observeRecentTracks(),
        albumsState,
        selectedAlbum,
        selectedAlbumTracks,
        isLoadingAlbums
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        LibraryUiState(
            selectedTab = values[0] as LibraryTab,
            favorites = values[1] as List<Track>,
            recentTracks = values[2] as List<Track>,
            albums = values[3] as List<Album>,
            selectedAlbum = values[4] as Album?,
            selectedAlbumTracks = values[5] as List<Track>,
            isLoadingAlbums = values[6] as Boolean
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState()
    )

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState

    fun selectTab(tab: LibraryTab) {
        selectedTab.value = tab
        if (tab == LibraryTab.ALBUMS && albumsState.value.isEmpty() && !isLoadingAlbums.value) {
            loadJamendoAlbums()
        }
    }

    fun selectAlbum(album: Album) {
        selectedAlbum.value = album
        albumTracksJob?.cancel()
        albumTracksJob = viewModelScope.launch {
            isLoadingAlbums.value = true
            musicRepository.getAlbumTracks(album)
                .onSuccess { tracks -> selectedAlbumTracks.value = tracks }
                .onFailure { selectedAlbumTracks.value = emptyList() }
            isLoadingAlbums.value = false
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

    fun playAll(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playbackConnection.playQueue(tracks, 0)
        viewModelScope.launch {
            musicRepository.recordPlayHistory(tracks.first())
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch {
            musicRepository.toggleFavorite(track)
        }
    }

    private fun loadJamendoAlbums() {
        viewModelScope.launch {
            isLoadingAlbums.update { true }
            musicRepository.getJamendoAlbums(limit = 20)
                .onSuccess { albums ->
                    albumsState.value = albums
                    if (albums.isNotEmpty() && selectedAlbum.value == null) {
                        selectAlbum(albums.first())
                    } else {
                        isLoadingAlbums.value = false
                    }
                }
                .onFailure {
                    isLoadingAlbums.value = false
                }
        }
    }
}
