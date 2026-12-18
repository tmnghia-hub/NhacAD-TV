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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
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
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvAmbientBackgroundBrush
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun SearchRoute(viewModel: SearchViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    SearchScreen(
        uiState = uiState,
        playbackState = playbackState,
        favoriteIds = favoriteIds,
        onQueryChange = viewModel::onQueryChange,
        onSubmitSearch = viewModel::submitSearch,
        onApplyQuickQuery = viewModel::applyQuickQuery,
        onClearHistory = viewModel::clearSearchHistory,
        onSelectScope = viewModel::selectScope,
        onSelectFolderFilter = viewModel::selectFolderFilter,
        onSelectFormatFilter = viewModel::selectFormatFilter,
        onCycleSortMode = viewModel::cycleSortMode,
        onClearAllFilters = viewModel::clearAllFilters,
        onTrackClick = viewModel::playTrack,
        onPlayAll = viewModel::playAllResults,
        onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    playbackState: PlaybackState,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onApplyQuickQuery: (String) -> Unit,
    onClearHistory: () -> Unit,
    onSelectScope: (SearchScope) -> Unit,
    onSelectFolderFilter: (String?) -> Unit,
    onSelectFormatFilter: (String?) -> Unit,
    onCycleSortMode: () -> Unit,
    onClearAllFilters: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onPlayAll: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchFieldFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    var isInputFocused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { runCatching { searchFieldFocusRequester.requestFocus() } }

    Column(modifier = modifier.fillMaxSize().background(TvAmbientBackgroundBrush).padding(vertical = TvOverscan.Vertical)) {
        Column(modifier = Modifier.padding(horizontal = TvOverscan.Horizontal)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Tìm kiếm đa hướng", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onCycleSortMode, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.Secondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
                        Icon(Icons.Rounded.Sort, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(uiState.sortMode.title, style = MaterialTheme.typography.labelLarge)
                    }
                    if (uiState.results.isNotEmpty()) {
                        Button(onClick = onPlayAll, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Phát tất cả (${uiState.results.size})", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.weight(1f).height(52.dp).background(TvColors.Surface, RoundedCornerShape(12.dp))
                        .border(BorderStroke(if (isInputFocused) 2.dp else 1.dp, if (isInputFocused) TvColors.Primary else TvColors.BorderMuted), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Search, null, tint = if (isInputFocused) TvColors.Primary else TvColors.TextSecondary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (uiState.query.isEmpty()) Text("Gõ không dấu đều được (VD: 'diem xua', 'trinh flac')...", style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
                            BasicTextField(
                                value = uiState.query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(color = TvColors.TextPrimary),
                                cursorBrush = SolidColor(TvColors.Primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide(); onSubmitSearch() }),
                                modifier = Modifier.fillMaxWidth().focusRequester(searchFieldFocusRequester).onFocusChanged { isInputFocused = it.isFocused }
                            )
                        }
                    }
                }
                if (uiState.hasActiveFilters) {
                    IconButton(onClick = onClearAllFilters, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
                        Icon(Icons.Rounded.Clear, "Xóa hết bộ lọc")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hàng 1: Phạm vi tìm kiếm
        LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(SearchScope.entries, key = { it.name }) { sc ->
                TvFilterPill(label = sc.title, selected = uiState.scope == sc, onClick = { onSelectScope(sc) })
            }
            items(uiState.availableFormats, key = { "fmt_$it" }) { fmt ->
                TvFilterPill(label = fmt, selected = uiState.formatFilter == fmt, onClick = { onSelectFormatFilter(if (uiState.formatFilter == fmt) null else fmt) })
            }
        }

        // Hàng 2: Lọc theo Thư mục Drive (nếu có > 1 thư mục)
        if (uiState.availableFolders.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "folder_all") { TvFilterPill("Mọi thư mục", uiState.folderFilter == null, { onSelectFolderFilter(null) }) }
                items(uiState.availableFolders, key = { "fld_$it" }) { folder ->
                    TvFilterPill(label = folder, selected = uiState.folderFilter == folder, onClick = { onSelectFolderFilter(if (uiState.folderFilter == folder) null else folder) })
                }
            }
        }

        // Hàng 3: Lịch sử tìm kiếm & Gợi ý nhanh 1 chạm
        if (uiState.searchHistory.isNotEmpty() || uiState.quickSuggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (uiState.searchHistory.isNotEmpty()) {
                    item(key = "history_clear") {
                        IconButton(onClick = onClearHistory, modifier = Modifier.size(36.dp), colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextSecondary, focusedContainerColor = TvColors.Error, focusedContentColor = TvColors.OnError)) {
                            Icon(Icons.Rounded.DeleteSweep, "Xóa lịch sử tìm kiếm", Modifier.size(18.dp))
                        }
                    }
                    items(uiState.searchHistory, key = { "hist_$it" }) { kw ->
                        TvFilterPill(label = "↺ $kw", selected = uiState.query.equals(kw, true), onClick = { keyboardController?.hide(); onApplyQuickQuery(kw) })
                    }
                }
                items(uiState.quickSuggestions.filter { s -> uiState.searchHistory.none { it.equals(s, true) } }, key = { "sug_$it" }) { kw ->
                    TvFilterPill(label = "# $kw", selected = uiState.query.equals(kw, true), onClick = { keyboardController?.hide(); onApplyQuickQuery(kw) })
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.results.isEmpty()) {
                TvEmptyState(
                    title = if (uiState.totalDriveCount == 0) "Kho Google Drive đang trống" else "Không tìm thấy bài hát phù hợp",
                    subtitle = if (uiState.totalDriveCount == 0) "Hãy vào Kho Drive để dán link thư mục nhạc trước khi tìm kiếm." else "Thử gõ từ khóa không dấu ngắn gọn hơn hoặc bấm Xóa bộ lọc."
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(items = uiState.results, key = { _, track -> track.id }, contentType = { _, _ -> "track_list_item" }) { index, track ->
                        TvTrackListItem(
                            track = track,
                            indexLabel = (index + 1).toString().padStart(2, '0'),
                            isPlayingNow = track.id == playbackState.currentTrack?.id,
                            isFavorite = track.id in favoriteIds,
                            onClick = { keyboardController?.hide(); onTrackClick(track) },
                            onToggleFavorite = { onToggleFavorite(track) }
                        )
                    }
                }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun SearchScreenPreview() {
    val sampleTrack = Track("gdrive_1", "1", "Diễm Xưa (Master 24-bit)", "Nhạc Trịnh • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    TvMusicTheme {
        SearchScreen(
            uiState = SearchUiState("diem xua", SearchScope.ALL, null, null, SearchSortMode.RELEVANCE, listOf("Nhạc Trịnh", "Bolero"), listOf("FLAC", "MP3"), listOf("diem xua", "bolero"), listOf("FLAC", "24-bit"), listOf(sampleTrack), 12),
            playbackState = PlaybackState(), favoriteIds = setOf("gdrive_1"),
            onQueryChange = {}, onSubmitSearch = {}, onApplyQuickQuery = {}, onClearHistory = {}, onSelectScope = {}, onSelectFolderFilter = {}, onSelectFormatFilter = {}, onCycleSortMode = {}, onClearAllFilters = {}, onTrackClick = {}, onPlayAll = {}, onToggleFavorite = {}
        )
    }
}
