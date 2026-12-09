package com.example.tvmusic.ui.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvErrorState
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvLoadingState
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

private val quickKeywords = listOf("FLAC", "VOV", "Xone FM", "Lofi", "EDM", "Jazz", "Piano", "Vietnam")

@Composable
fun SearchRoute(viewModel: SearchViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    SearchScreen(uiState, playbackState, favoriteIds, viewModel::onQueryChange, viewModel::executeSearch, viewModel::clearQuery, viewModel::selectSourceFilter, viewModel::searchQuickSuggestion, viewModel::playTrack, viewModel::toggleFavorite)
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    playbackState: PlaybackState,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onExecuteSearch: () -> Unit,
    onClearQuery: () -> Unit,
    onSelectSourceFilter: (MusicSource?) -> Unit,
    onSelectSuggestion: (String) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchFieldFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var isInputFocused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { runCatching { searchFieldFocusRequester.requestFocus() } }

    Column(modifier = modifier.fillMaxSize().background(TvColors.Background).padding(vertical = TvOverscan.Vertical)) {
        Column(modifier = Modifier.padding(horizontal = TvOverscan.Horizontal)) {
            Text(text = "Tìm kiếm trên 5 nguồn nhạc", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.weight(1f).height(54.dp).background(TvColors.Surface, RoundedCornerShape(10.dp))
                        .border(BorderStroke(if (isInputFocused) 2.dp else 1.dp, if (isInputFocused) TvColors.FocusWhite else TvColors.BorderMuted), RoundedCornerShape(10.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, tint = if (isInputFocused) TvColors.FocusWhite else TvColors.TextSecondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.query.isEmpty()) Text("Tìm bài hát, đài Radio hoặc nhạc Google Drive (VD: FLAC, VOV, Lofi)...", style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
                            BasicTextField(
                                value = uiState.query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(color = TvColors.TextPrimary),
                                cursorBrush = SolidColor(TvColors.Primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide(); onExecuteSearch() }),
                                modifier = Modifier.fillMaxWidth().focusRequester(searchFieldFocusRequester).onFocusChanged { isInputFocused = it.isFocused }
                            )
                        }
                    }
                }
                if (uiState.query.isNotEmpty()) {
                    IconButton(onClick = onClearQuery, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                        Icon(Icons.Rounded.Clear, "Xóa")
                    }
                }
                Button(onClick = { keyboardController?.hide(); onExecuteSearch() }, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Text("Tìm kiếm", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "src_all") { TvFilterPill(label = "Tất cả nguồn", selected = uiState.sourceFilter == null, onClick = { onSelectSourceFilter(null) }) }
            items(MusicSource.entries, key = { it.name }) { source ->
                TvFilterPill(label = source.displayName, selected = uiState.sourceFilter == source, onClick = { onSelectSourceFilter(source) })
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(quickKeywords, key = { it }) { keyword ->
                TvFilterPill(
                    label = "# $keyword",
                    selected = uiState.query.equals(keyword, ignoreCase = true),
                    onClick = {
                        keyboardController?.hide()
                        onSelectSuggestion(keyword)
                    }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.weight(1f)) {
            when {
                uiState.isLoading -> TvLoadingState("Đang tìm kiếm trên Google Drive, Radio, Audius, Jamendo & Archive...")
                uiState.errorMessage != null -> TvErrorState(uiState.errorMessage, onExecuteSearch)
                uiState.searchResult == null -> TvEmptyState("Chọn gợi ý nhanh hoặc nhập từ khóa", "Ví dụ: FLAC, VOV, Xone FM, Lofi, EDM, Jazz")
                uiState.searchResult.isEmpty -> TvEmptyState("Không tìm thấy kết quả cho \"${uiState.searchResult.query}\"", "Thử rút ngắn từ khóa hoặc chuyển sang Tất cả nguồn.")
                else -> SearchResultsList(uiState.searchResult, playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
            }
        }
    }
}

@Composable
private fun SearchResultsList(result: SearchResult, currentPlayingTrackId: String?, favoriteIds: Set<String>, onTrackClick: (Track, List<Track>) -> Unit, onToggleFavorite: (Track) -> Unit) {
    val groups = listOf(
        "Google Drive (${result.driveTracks.size})" to result.driveTracks,
        "Đài Radio (${result.radioStations.size})" to result.radioStations,
        "Audius (${result.audiusTracks.size})" to result.audiusTracks,
        "Jamendo (${result.jamendoTracks.size})" to result.jamendoTracks,
        "Internet Archive (${result.archiveTracks.size})" to result.archiveTracks
    ).filter { it.second.isNotEmpty() }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        groups.forEach { (groupTitle, tracks) ->
            item(key = "header_$groupTitle") {
                Text(text = groupTitle, style = MaterialTheme.typography.titleLarge, color = TvColors.Secondary, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
            }
            itemsIndexed(items = tracks, key = { _, track -> "${groupTitle}_${track.id}" }, contentType = { _, _ -> "track_list_item" }) { index, track ->
                TvTrackListItem(track, { onTrackClick(track, tracks) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = track.id == currentPlayingTrackId, isFavorite = track.id in favoriteIds, onToggleFavorite = { onToggleFavorite(track) })
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun SearchScreenPreview() {
    val sampleTrack = Track("gdrive_1", "1", "Tình Khúc Vàng (FLAC)", "Kho Google Drive", "Drive", null, "https://example.com/1.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    TvMusicTheme { SearchScreen(SearchUiState("FLAC", searchResult = SearchResult("FLAC", driveTracks = listOf(sampleTrack))), PlaybackState(), setOf("gdrive_1"), {}, {}, {}, {}, {}, { _, _ -> }, {}) }
}
