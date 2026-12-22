package com.example.tvmusic.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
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
private val whitespaceRegex = Regex("\\s+")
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

/**
 * Bản "đã chuẩn hoá" của từng bài hát. Việc bỏ dấu tiếng Việt (Normalizer + Regex) rất tốn kém nên chỉ
 * làm MỘT LẦN mỗi khi danh sách bài đổi, thay vì làm lại cho mọi bài sau mỗi phím gõ như trước.
 */
private class IndexedTrack(val track: Track) {
    val folderKey: String = track.album.ifBlank { "Google Drive" }
    val normTitle: String = normalizeVietnamese(track.title)
    val normAlbum: String = normalizeVietnamese(track.album)
    private val normArtist: String = normalizeVietnamese(track.artist)
    private val normFormat: String = normalizeVietnamese(track.formatLabel.orEmpty())
    private val normLyrics: String = if (track.lyrics.isNullOrBlank()) "" else normalizeVietnamese(track.lyrics)
    val poolAll: String = "$normTitle $normArtist $normAlbum $normFormat $normLyrics"
    val isLossless: Boolean = track.formatLabel in losslessFormats
    val hasLyrics: Boolean = !track.lyrics.isNullOrBlank() || !track.lyricsUrl.isNullOrBlank()
    val lowerTitle: String = track.title.lowercase(Locale.ROOT)
}

private class TrackIndex(tracks: List<Track>) {
    val items: List<IndexedTrack> = tracks.map(::IndexedTrack)
    val folders: List<String> = items.map { it.folderKey }.distinct().sorted()
    val formats: List<String> = tracks.mapNotNull { it.formatLabel?.takeIf { f -> f.isNotBlank() } }.distinct().sorted()
    val totalCount: Int get() = items.size
}

private data class SearchCriteria(
    val query: String,
    val scope: SearchScope,
    val folderFilter: String?,
    val formatFilter: String?,
    val sortMode: SearchSortMode
)

@OptIn(FlowPreview::class)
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

    // Chỉ dựng lại chỉ mục khi danh sách bài đổi (gộp các lần đổi liên tiếp khi đang quét Drive).
    private val indexFlow: Flow<TrackIndex> = musicRepository.observeDriveTracks()
        .debounce(250)
        .map { TrackIndex(it) }
        .flowOn(Dispatchers.Default)

    // Ô nhập hiển thị query NGAY LẬP TỨC; chỉ việc lọc mới bị trễ ~180ms để gõ không bị giật.
    private val criteriaFlow: Flow<SearchCriteria> = combine(
        queryState.debounce(180).distinctUntilChanged(),
        scopeState, folderFilterState, formatFilterState, sortModeState
    ) { query, scope, folder, format, sort -> SearchCriteria(query, scope, folder, format, sort) }

    private val resultsFlow: Flow<Pair<TrackIndex, List<Track>>> = combine(
        indexFlow, criteriaFlow, musicRepository.observeFavoriteIds()
    ) { index, criteria, favoriteIds ->
        index to runSearch(index, criteria, favoriteIds)
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<SearchUiState> = combine(
        queryState,
        scopeState,
        folderFilterState,
        formatFilterState,
        sortModeState,
        resultsFlow,
        musicRepository.observeSearchHistory()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val query = values[0] as String
        val scope = values[1] as SearchScope
        val folderFilter = values[2] as String?
        val formatFilter = values[3] as String?
        val sortMode = values[4] as SearchSortMode
        @Suppress("UNCHECKED_CAST")
        val resultPair = values[5] as Pair<TrackIndex, List<Track>>
        @Suppress("UNCHECKED_CAST")
        val history = values[6] as List<String>
        val index = resultPair.first

        val suggestions = buildList {
            index.formats.take(3).forEach(::add)
            index.folders.take(4).forEach(::add)
            listOf("24-bit", "Remix", "Acoustic", "Lofi", "Bolero").forEach { kw ->
                if (none { it.equals(kw, ignoreCase = true) }) add(kw)
            }
        }.take(8)

        SearchUiState(
            query = query,
            scope = scope,
            folderFilter = folderFilter,
            formatFilter = formatFilter,
            sortMode = sortMode,
            availableFolders = index.folders,
            availableFormats = index.formats,
            searchHistory = history,
            quickSuggestions = suggestions,
            results = resultPair.second,
            totalDriveCount = index.totalCount
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    private fun runSearch(index: TrackIndex, criteria: SearchCriteria, favoriteIds: Set<String>): List<Track> {
        val normQuery = normalizeVietnamese(criteria.query)
        val tokens = normQuery.split(whitespaceRegex).filter { it.isNotBlank() }
        val scope = criteria.scope

        val matched = ArrayList<Pair<IndexedTrack, Int>>()
        for (item in index.items) {
            if (criteria.folderFilter != null && !item.folderKey.equals(criteria.folderFilter, ignoreCase = true)) continue
            if (criteria.formatFilter != null && !item.track.formatLabel.equals(criteria.formatFilter, ignoreCase = true)) continue
            if (scope == SearchScope.FAVORITES && item.track.id !in favoriteIds) continue
            if (scope == SearchScope.WITH_LYRICS && !item.hasLyrics) continue

            if (tokens.isEmpty()) {
                matched += item to 0
                continue
            }
            val pool = when (scope) {
                SearchScope.TITLE -> item.normTitle
                SearchScope.FOLDER -> item.normAlbum
                SearchScope.ALL, SearchScope.FAVORITES, SearchScope.WITH_LYRICS -> item.poolAll
            }
            if (tokens.all { pool.contains(it) }) {
                var score = 0
                if (item.normTitle.startsWith(normQuery)) score += 100
                else if (item.normTitle.contains(normQuery)) score += 60
                if (item.normAlbum.contains(normQuery)) score += 30
                if (item.isLossless) score += 10
                matched += item to score
            }
        }

        val sorted = when (criteria.sortMode) {
            SearchSortMode.RELEVANCE -> matched.sortedWith(
                compareByDescending<Pair<IndexedTrack, Int>> { it.second }.thenBy { it.first.lowerTitle }
            ).map { it.first }
            SearchSortMode.TITLE_ASC -> matched.map { it.first }.sortedBy { it.normTitle }
            SearchSortMode.LOSSLESS_FIRST -> matched.map { it.first }.sortedWith(
                compareByDescending<IndexedTrack> { it.isLossless }
                    .thenByDescending { it.track.fileSizeBytes ?: 0L }
                    .thenBy { it.normTitle }
            )
        }
        return sorted.map { it.track }
    }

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
