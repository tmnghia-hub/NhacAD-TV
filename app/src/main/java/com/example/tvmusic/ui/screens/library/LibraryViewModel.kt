package com.example.tvmusic.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LibraryTab(val title: String) {
    FOLDERS("Thư mục"),
    GOOGLE_DRIVE("Quản lý Drive"),
    FAVORITES("Yêu thích"),
    RECENT("Nghe gần đây"),
    PLAYLISTS("Danh sách")
}

data class DriveFolderSummary(
    val name: String,
    val routeArg: String,
    val trackCount: Int,
    val coverUrl: String?,
    val formatsText: String
)

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.FOLDERS,
    val folderSummaries: List<DriveFolderSummary> = emptyList(),
    val favorites: List<Track> = emptyList(),
    val recentTracks: List<Track> = emptyList(),
    val driveEntries: List<DriveEntry> = emptyList(),
    val driveTracks: List<Track> = emptyList(),
    val driveApiKey: String = "",
    val autoSyncEnabled: Boolean = true,
    val driveInputUrl: String = "",
    val driveInputTitle: String = "",
    val isSyncingDrive: Boolean = false,
    val driveStatusMessage: String? = null
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val selectedTab = MutableStateFlow(LibraryTab.FOLDERS)
    private val driveInputUrl = MutableStateFlow("")
    private val driveInputTitle = MutableStateFlow("")
    private val isSyncingDrive = MutableStateFlow(false)
    private val driveStatusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LibraryUiState> = combine(
        selectedTab,
        musicRepository.observeFavorites(),
        musicRepository.observeRecentTracks(),
        musicRepository.observeDriveEntries(),
        musicRepository.observeDriveTracks(),
        musicRepository.observeDriveApiKey(),
        musicRepository.observeAutoSyncEnabled(),
        driveInputUrl,
        driveInputTitle,
        isSyncingDrive,
        driveStatusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val driveTracks = values[4] as List<Track>
        val summaries = buildFolderSummaries(driveTracks)

        @Suppress("UNCHECKED_CAST")
        LibraryUiState(
            selectedTab = values[0] as LibraryTab,
            folderSummaries = summaries,
            favorites = values[1] as List<Track>,
            recentTracks = values[2] as List<Track>,
            driveEntries = values[3] as List<DriveEntry>,
            driveTracks = driveTracks,
            driveApiKey = values[5] as String,
            autoSyncEnabled = values[6] as Boolean,
            driveInputUrl = values[7] as String,
            driveInputTitle = values[8] as String,
            isSyncingDrive = values[9] as Boolean,
            driveStatusMessage = values[10] as String?
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    val playbackState: StateFlow<PlaybackState> = playbackConnection.nowPlayingMeta

    fun selectTab(tab: LibraryTab) { selectedTab.value = tab }

    fun onDriveInputUrlChange(value: String) {
        driveInputUrl.value = value
        driveStatusMessage.value = null
    }

    fun onDriveInputTitleChange(value: String) { driveInputTitle.value = value }

    fun toggleAutoSync() {
        viewModelScope.launch {
            val next = !uiState.value.autoSyncEnabled
            musicRepository.setAutoSyncEnabled(next)
            driveStatusMessage.value = if (next) "Đã bật tự động đồng bộ Google Drive." else "Đã tắt tự động đồng bộ."
        }
    }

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
            driveStatusMessage.value = "Đang đọc kho nhạc & thư mục con trên Google Drive..."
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
            driveStatusMessage.value = "Đang kiểm tra thư mục & bài hát mới trên Google Drive..."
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

    fun playTrack(track: Track, queue: List<Track>) {
        playbackConnection.playTrack(track, queue)
        viewModelScope.launch { musicRepository.recordPlayHistory(track) }
    }

    fun playAll(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        playbackConnection.playQueue(tracks, 0)
        viewModelScope.launch { musicRepository.recordPlayHistory(tracks.first()) }
    }

    fun toggleFavorite(track: Track) { viewModelScope.launch { musicRepository.toggleFavorite(track) } }

    private fun buildFolderSummaries(tracks: List<Track>): List<DriveFolderSummary> {
        if (tracks.isEmpty()) return emptyList()
        val grouped = tracks.groupBy { it.album.ifBlank { "Google Drive" } }
        return buildList {
            if (grouped.size > 1) {
                add(
                    DriveFolderSummary(
                        name = "Tất cả bài hát",
                        routeArg = "__ALL__",
                        trackCount = tracks.size,
                        coverUrl = tracks.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
                        formatsText = tracks.mapNotNull { it.formatLabel }.distinct().take(3).joinToString(" • ")
                    )
                )
            }
            grouped.forEach { (folder, list) ->
                add(
                    DriveFolderSummary(
                        name = folder,
                        routeArg = folder,
                        trackCount = list.size,
                        coverUrl = list.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
                        formatsText = list.mapNotNull { it.formatLabel }.distinct().take(3).joinToString(" • ")
                    )
                )
            }
        }
    }
}
