package com.example.tvmusic.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LibraryTab(val title: String) {
    GOOGLE_DRIVE("Google Drive"),
    FAVORITES("Yêu thích"),
    RECENT("Nghe gần đây"),
    ALBUMS("Album Jamendo")
}

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.GOOGLE_DRIVE,
    val favorites: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val driveEntries: List<DriveEntry> = emptyList(),
    val driveTracks: List<Track> = emptyList(),
    val driveApiKey: String = "",
    val driveInputUrl: String = "",
    val driveInputTitle: String = "",
    val isSyncingDrive: Boolean = false,
    val driveStatusMessage: String? = null,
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

    private val selectedTab = MutableStateFlow(LibraryTab.GOOGLE_DRIVE)
    private val driveInputUrl = MutableStateFlow("")
    private val driveInputTitle = MutableStateFlow("")
    private val isSyncingDrive = MutableStateFlow(false)
    private val driveStatusMessage = MutableStateFlow<String?>(null)
    private val albumsState = MutableStateFlow<List<Album>>(emptyList())
    private val selectedAlbum = MutableStateFlow<Album?>(null)
    private val selectedAlbumTracks = MutableStateFlow<List<Track>>(emptyList())
    private val isLoadingAlbums = MutableStateFlow(false)
    private var albumTracksJob: Job? = null

    val uiState: StateFlow<LibraryUiState> = combine(
        selectedTab,
        musicRepository.observeFavorites(),
        musicRepository.observeRecentTracks(),
        musicRepository.observeDriveEntries(),
        musicRepository.observeDriveTracks(),
        musicRepository.observeDriveApiKey(),
        driveInputUrl,
        driveInputTitle,
        isSyncingDrive,
        driveStatusMessage,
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
            driveEntries = values[3] as List<DriveEntry>,
            driveTracks = values[4] as List<Track>,
            driveApiKey = values[5] as String,
            driveInputUrl = values[6] as String,
            driveInputTitle = values[7] as String,
            isSyncingDrive = values[8] as Boolean,
            driveStatusMessage = values[9] as String?,
            albums = values[10] as List<Album>,
            selectedAlbum = values[11] as Album?,
            selectedAlbumTracks = values[12] as List<Track>,
            isLoadingAlbums = values[13] as Boolean
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    val playbackState: StateFlow<PlaybackState> = playbackConnection.playbackState

    fun selectTab(tab: LibraryTab) {
        selectedTab.value = tab
        if (tab == LibraryTab.ALBUMS && albumsState.value.isEmpty() && !isLoadingAlbums.value) loadJamendoAlbums()
    }

    fun onDriveInputUrlChange(value: String) {
        driveInputUrl.value = value
        driveStatusMessage.value = null
    }

    fun onDriveInputTitleChange(value: String) { driveInputTitle.value = value }

    fun saveDriveApiKey(apiKey: String) {
        viewModelScope.launch {
            musicRepository.saveDriveApiKey(apiKey)
            driveStatusMessage.value = if (apiKey.isBlank()) "Đã xóa Google Drive API Key." else "Đã lưu Google Drive API Key."
        }
    }

    fun addGoogleDriveLink() {
        val raw = driveInputUrl.value.trim()
        if (raw.isBlank()) {
            driveStatusMessage.value = "Hãy dán link thư mục hoặc link file Google Drive."
            return
        }
        viewModelScope.launch {
            isSyncingDrive.value = true
            driveStatusMessage.value = "Đang đọc kho nhạc từ Google Drive..."
            musicRepository.addGoogleDriveLink(raw, driveInputTitle.value.trim().ifBlank { null })
                .onSuccess { count ->
                    driveInputUrl.value = ""
                    driveInputTitle.value = ""
                    driveStatusMessage.value = "Đã thêm thành công $count bài hát từ Google Drive!"
                }
                .onFailure { err ->
                    driveStatusMessage.value = err.localizedMessage ?: "Không đọc được link Google Drive."
                }
            isSyncingDrive.value = false
        }
    }

    fun refreshGoogleDrive() {
        viewModelScope.launch {
            isSyncingDrive.value = true
            driveStatusMessage.value = "Đang đồng bộ lại Google Drive..."
            musicRepository.refreshGoogleDrive()
                .onSuccess { count -> driveStatusMessage.value = "Đã đồng bộ $count bài hát từ Google Drive." }
                .onFailure { err -> driveStatusMessage.value = err.localizedMessage ?: "Đồng bộ thất bại." }
            isSyncingDrive.value = false
        }
    }

    fun removeDriveEntry(entryId: String) {
        viewModelScope.launch {
            musicRepository.removeGoogleDriveEntry(entryId)
            driveStatusMessage.value = "Đã xóa nguồn Google Drive."
        }
    }

    fun selectAlbum(album: Album) {
        selectedAlbum.value = album
        albumTracksJob?.cancel()
        albumTracksJob = viewModelScope.launch {
            isLoadingAlbums.value = true
            musicRepository.getAlbumTracks(album).onSuccess { selectedAlbumTracks.value = it }.onFailure { selectedAlbumTracks.value = emptyList() }
            isLoadingAlbums.value = false
        }
    }

    fun playTrack(track: Track, queue: List<Track>) {
        playbackConnection.playTrack(track, queue)
        viewModelScope.launch {
            musicRepository.recordPlayHistory(track)
            if (track.source == MusicSource.RADIO_BROWSER) musicRepository.registerRadioClick(track.sourceId)
        }
    }

    fun playAll(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playbackConnection.playQueue(tracks, 0)
        viewModelScope.launch { musicRepository.recordPlayHistory(tracks.first()) }
    }

    fun toggleFavorite(track: Track) { viewModelScope.launch { musicRepository.toggleFavorite(track) } }

    private fun loadJamendoAlbums() {
        viewModelScope.launch {
            isLoadingAlbums.update { true }
            musicRepository.getJamendoAlbums(limit = 20)
                .onSuccess { albums ->
                    albumsState.value = albums
                    if (albums.isNotEmpty() && selectedAlbum.value == null) selectAlbum(albums.first())
                    else isLoadingAlbums.value = false
                }
                .onFailure { isLoadingAlbums.value = false }
        }
    }
}
