package com.example.tvmusic.ui.screens.folder

import android.util.Base64
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import java.util.Locale
import javax.inject.Inject

fun encodeFolderArg(folderName: String): String =
    Base64.encodeToString(folderName.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)

fun decodeFolderArg(encoded: String): String = runCatching {
    String(Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
}.getOrDefault(encoded)

data class FolderDetailUiState(
    val folderName: String = "",
    val tracks: List<Track> = emptyList(),
    val coverUrl: String? = null,
    val formatsSummary: String = "",
    val totalSizeSummary: String = "",
    val isSyncing: Boolean = false
)

@HiltViewModel
class FolderDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val folderName: String = decodeFolderArg(savedStateHandle.get<String>("folderArg").orEmpty())
        .ifBlank { "Google Drive" }

    private val isSyncing = MutableStateFlow(false)

    val uiState: StateFlow<FolderDetailUiState> = combine(
        musicRepository.observeDriveTracks(),
        isSyncing
    ) { allTracks, syncing ->
        val filtered = if (folderName == "__ALL__") {
            allTracks
        } else {
            allTracks.filter { it.album.ifBlank { "Google Drive" } == folderName }
        }
        val formats = filtered.mapNotNull { it.formatLabel?.takeIf { f -> f.isNotBlank() } }.distinct().take(4).joinToString(", ")
        val totalBytes = filtered.mapNotNull { it.fileSizeBytes }.sum()
        val sizeSummary = if (totalBytes > 0L) {
            val mb = totalBytes / (1024.0 * 1024.0)
            if (mb >= 1024.0) String.format(Locale.US, "%.2f GB", mb / 1024.0)
            else String.format(Locale.US, "%.1f MB", mb)
        } else ""

        FolderDetailUiState(
            folderName = if (folderName == "__ALL__") "Tất cả nhạc Google Drive" else folderName,
            tracks = filtered,
            coverUrl = filtered.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl,
            formatsSummary = formats,
            totalSizeSummary = sizeSummary,
            isSyncing = syncing
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FolderDetailUiState(folderName = folderName))

    val playbackState: StateFlow<PlaybackState> = playbackConnection.nowPlayingMeta

    val favoriteIds: StateFlow<Set<String>> = musicRepository.observeFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun playAll() {
        val list = uiState.value.tracks
        if (list.isEmpty()) return
        playbackConnection.playQueue(list, 0)
        viewModelScope.launch { musicRepository.recordPlayHistory(list.first()) }
    }

    fun playShuffled() {
        val list = uiState.value.tracks
        if (list.isEmpty()) return
        val shuffled = list.shuffled()
        playbackConnection.playQueue(shuffled, 0)
        viewModelScope.launch { musicRepository.recordPlayHistory(shuffled.first()) }
    }

    fun playTrack(track: Track) {
        val list = uiState.value.tracks
        playbackConnection.playTrack(track, list)
        viewModelScope.launch { musicRepository.recordPlayHistory(track) }
    }

    fun syncFolder() {
        viewModelScope.launch {
            isSyncing.value = true
            musicRepository.refreshGoogleDrive()
            isSyncing.value = false
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { musicRepository.toggleFavorite(track) }
    }
}
