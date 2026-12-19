package com.example.tvmusic.ui.screens.search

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
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject

enum class SearchScope(val title: String) {
    ALL("Tất cả"),
    TITLE("Tên bài"),
    FOLDER("Thư mục"),
    FAVORITES("Yêu thích"),
    WITH_LYRICS("Có lời .LRC")
}

enum class SearchSortMode(val title: String) {
    RELEVANCE("Liên quan nhất"),
    TITLE_ASC("Tên A–Z"),
    LOSSLESS_FIRST("Lossless trước")
}

data class SearchUiState(
    val query: String = "",
    val scope: SearchScope = SearchScope.ALL,
    val folderFilter: String? = null,
    val formatFilter: String? = null,
    val sortMode: SearchSortMode = SearchSortMode.RELEVANCE,
    val availableFolders: List<String> = emptyList(),
    val availableFormats: List<String> = emptyList(),
    val searchHistory: List<String> = emptyList(),
    val quickSuggestions: List<String> = emptyList(),
    val results: List<Track> = emptyList(),
    val totalDriveCount: Int = 0
) {
    val hasActiveFilters: Boolean
        get() = query.isNotBlank() || scope != SearchScope.ALL || folderFilter != null || formatFilter != null
}

private val diacriticRegex = Regex("\\p{InCombiningDiacriticalMarks}+")
private val losslessFormats = setOf("FLAC", "WAV", "ALAC", "DSD", "APE", "AIFF")

fun normalizeVietnamese(input: String): String {
    if (input.isBlank()) return ""
    val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
    return diacriticRegex.replace(decomposed, "")
        .replace('đ', 'd')
        .replace('Đ', 'd')
        .lowercase(Locale.ROOT)
        .trim()
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val musicRepository: MusicRepository,
    private val playbackConnection: PlaybackConnection
) : ViewModel() {

    private val queryState = MutableStateFlow("")
    private val scopeState = MutableStateFlow(SearchScope.ALL)
    private val folderFilterState = MutableStateFlow<String?>(null)
    private val formatFilterState = MutableStateFlow<String?>(null)
    private val sortModeState = MutableStateFlow(SearchSortMode.RELEVANCE)

    val uiState: StateFlow<SearchUiState> = combine(
        queryState,
        scopeState,
        folderFilterState,
        formatFilterState,
        sortModeState,
        musicRepository.observeDriveTracks(),
        musicRepository.observeFavoriteIds(),
        musicRepository.observeSearchHistory()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val query = values[0] as String
        val scope = values[1] as SearchScope
        val folderFilter = values[2] as String?
        val formatFilter = values[3] as String?
        val sortMode = values[4] as SearchSortMode
        @Suppress("UNCHECKED_CAST")
        val allTracks = values[5] as List<Track>
        @Suppress("UNCHECKED_CAST")
        val favoriteIds = values[6] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val history = values[7] as List<String>

        val folders = allTracks.map { it.album.ifBlank { "Google Drive" } }.distinct().sorted()
        val formats = allTracks.mapNotNull { it.formatLabel?.takeIf { f -> f.isNotBlank() } }.distinct().sorted()

        val suggestions = buildList {
            formats.take(3).forEach(::add)
            folders.take(4).forEach(::add)
            listOf("24-bit", "Remix", "Acoustic", "Lofi", "Bolero").forEach { kw ->
                if (none { it.equals(kw, ignoreCase = true) }) add(kw)
            }
        }.take(8)

        val normQuery = normalizeVietnamese(query)
        val tokens = normQuery.split(Regex("\\s+")).filter { it.isNotBlank() }

        val matched = allTracks.mapNotNull { track ->
            if (folderFilter != null && !track.album.ifBlank { "Google Drive" }.equals(folderFilter, ignoreCase = true)) {
                return@mapNotNull null
            }
            if (formatFilter != null && !track.formatLabel.equals(formatFilter, ignoreCase = true)) {
                return@mapNotNull null
            }
            if (scope == SearchScope.FAVORITES && track.id !in favoriteIds) {
                return@mapNotNull null
            }
            if (scope == SearchScope.WITH_LYRICS && track.lyrics.isNullOrBlank() && track.lyricsUrl.isNullOrBlank()) {
                return@mapNotNull null
            }

            if (tokens.isEmpty()) {
                track to 0
            } else {
                val normTitle = normalizeVietnamese(track.title)
                val normAlbum = normalizeVietnamese(track.album)
                val normArtist = normalizeVietnamese(track.artist)
                val normFormat = normalizeVietnamese(track.formatLabel.orEmpty())
                val normLyrics = if (track.lyrics.isNullOrBlank()) "" else normalizeVietnamese(track.lyrics)

                val searchPool = when (scope) {
                    SearchScope.TITLE -> normTitle
                    SearchScope.FOLDER -> normAlbum
                    SearchScope.ALL, SearchScope.FAVORITES, SearchScope.WITH_LYRICS ->
                        "$normTitle $normArtist $normAlbum $normFormat $normLyrics"
                }

                if (tokens.all { searchPool.contains(it) }) {
                    var score = 0
                    if (normTitle.startsWith(normQuery)) score += 100
                    else if (normTitle.contains(normQuery)) score += 60
                    if (normAlbum.contains(normQuery)) score += 30
                    if (track.formatLabel in losslessFormats) score += 10
                    track to score
                } else null
            }
        }

        val sortedResults = when (sortMode) {
            SearchSortMode.RELEVANCE -> matched.sortedWith(compareByDescending<Pair<Track, Int>> { it.second }.thenBy { it.first.title.lowercase(Locale.ROOT) }).map { it.first }
            SearchSortMode.TITLE_ASC -> matched.map { it.first }.sortedBy { normalizeVietnamese(it.title) }
            SearchSortMode.LOSSLESS_FIRST -> matched.map { it.first }.sortedWith(
                compareByDescending<Track> { it.formatLabel in losslessFormats }
                    .thenByDescending { it.fileSizeBytes ?: 0L }
                    .thenBy { normalizeVietnamese(it.title) }
            )
        }

        SearchUiState(
            query = query,
            scope = scope,
            folderFilter = folderFilter,
            formatFilter = formatFilter,
            sortMode = sortMode,
            availableFolders = folders,
            availableFormats = formats,
            searchHistory = history,
            quickSuggestions = suggestions,
            results = sortedResults,
            totalDriveCount = allTracks.size
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    val playbackState: StateFlow<PlaybackState> = playbackConnection.nowPlayingMeta

    val favoriteIds: StateFlow<Set<String>> = musicRepository.observeFavoriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun onQueryChange(newQuery: String) { queryState.value = newQuery }

    fun submitSearch() {
        val current = queryState.value.trim()
        if (current.length >= 2) {
            viewModelScope.launch { musicRepository.recordSearchHistory(current) }
        }
    }

    fun applyQuickQuery(keyword: String) {
        queryState.value = keyword
        viewModelScope.launch { musicRepository.recordSearchHistory(keyword) }
    }

    fun removeHistoryItem(keyword: String) {
        viewModelScope.launch { musicRepository.removeSearchHistory(keyword) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { musicRepository.clearSearchHistory() }
    }

    fun selectScope(scope: SearchScope) { scopeState.value = scope }
    fun selectFolderFilter(folder: String?) { folderFilterState.value = folder }
    fun selectFormatFilter(format: String?) { formatFilterState.value = format }

    fun cycleSortMode() {
        val entries = SearchSortMode.entries
        sortModeState.value = entries[(sortModeState.value.ordinal + 1) % entries.size]
    }

    fun clearAllFilters() {
        queryState.value = ""
        scopeState.value = SearchScope.ALL
        folderFilterState.value = null
        formatFilterState.value = null
        sortModeState.value = SearchSortMode.RELEVANCE
    }

    fun playTrack(track: Track) {
        val currentQueue = uiState.value.results.ifEmpty { listOf(track) }
        playbackConnection.playTrack(track, currentQueue)
        viewModelScope.launch {
            musicRepository.recordPlayHistory(track)
            val q = queryState.value.trim()
            if (q.length >= 2) musicRepository.recordSearchHistory(q)
        }
    }

    fun playAllResults() {
        val list = uiState.value.results
        if (list.isEmpty()) return
        playbackConnection.playQueue(list, 0)
        viewModelScope.launch {
            musicRepository.recordPlayHistory(list.first())
            val q = queryState.value.trim()
            if (q.length >= 2) musicRepository.recordSearchHistory(q)
        }
    }

    fun toggleFavorite(track: Track) {
        viewModelScope.launch { musicRepository.toggleFavorite(track) }
    }
}
