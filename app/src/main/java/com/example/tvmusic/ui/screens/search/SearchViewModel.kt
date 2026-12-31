package com.example.tvmusic.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(val query: String = "", val results: List<Track> = emptyList())

private val diacriticRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
private val whitespaceRegex = Regex("\\s+")

fun normalizeVietnamese(input: String): String {
    if (input.isBlank()) return ""
    return diacriticRegex.replace(Normalizer.normalize(input, Normalizer.Form.NFD), "")
        .replace('đ', 'd').replace('Đ', 'd').lowercase(Locale.ROOT).trim()
}

/** Bỏ dấu tốn kém nên chỉ làm một lần mỗi khi danh sách bài đổi, không làm lại sau mỗi phím gõ. */
private class IndexedTrack(val track: Track) {
    val title = normalizeVietnamese(track.title)
    val album = normalizeVietnamese(track.album)
    val all = "$title $album " + normalizeVietnamese("${track.artist} ${track.formatLabel.orEmpty()} ${track.lyrics.orEmpty()}")
}

private fun search(index: List<IndexedTrack>, query: String): List<Track> {
    val normalized = normalizeVietnamese(query)
    if (normalized.isEmpty()) return index.map { it.track }
    val words = normalized.split(whitespaceRegex)
    return index.filter { item -> words.all { it in item.all } }
        .sortedByDescending { item ->
            (if (item.title.startsWith(normalized)) 100 else if (normalized in item.title) 60 else 0) +
                (if (normalized in item.album) 30 else 0)
        }
        .map { it.track }
}

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val index = musicRepository.observeDriveTracks().debounce(250)
        .map { tracks -> tracks.map(::IndexedTrack) }
    private val results = combine(index, query.debounce(180).distinctUntilChanged()) { items, text -> search(items, text) }
        .flowOn(Dispatchers.Default)

    // Ô nhập hiện chữ ngay; chỉ việc lọc mới trễ một chút để gõ không giật.
    val uiState: StateFlow<SearchUiState> = combine(query, results) { text, list -> SearchUiState(text, list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    val playbackState: StateFlow<PlaybackState> = playbackConnection.nowPlayingMeta

    val favoriteIds: StateFlow<Set<String>> = musicRepository.observeFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun onQueryChange(newQuery: String) { query.value = newQuery }

    fun submitSearch() {
        val keyword = query.value.trim()
        if (keyword.isNotEmpty()) viewModelScope.launch { musicRepository.recordSearchHistory(keyword) }
    }

    fun playTrack(track: Track) {
        val queue = uiState.value.results.ifEmpty { listOf(track) }
        playbackConnection.playQueue(queue, queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0))
        submitSearch()
        viewModelScope.launch { musicRepository.recordPlayHistory(track) }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { musicRepository.toggleFavorite(track) }
    }
}
