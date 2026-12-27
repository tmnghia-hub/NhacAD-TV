package com.example.tvmusic.ui.mobile.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.mobile.components.MobileTrackListItem
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.search.SearchScope
import com.example.tvmusic.ui.screens.search.SearchSortMode
import com.example.tvmusic.ui.screens.search.SearchUiState
import com.example.tvmusic.ui.screens.search.SearchViewModel
import com.example.tvmusic.ui.theme.TvColors

@Composable
fun MobileSearchRoute(viewModel: SearchViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    MobileSearchScreen(
        uiState = uiState,
        playbackState = playbackState,
        favoriteIds = favoriteIds,
        onQueryChange = viewModel::onQueryChange,
        onSubmitSearch = viewModel::submitSearch,
        onApplyQuickQuery = viewModel::applyQuickQuery,
        onRemoveHistoryItem = viewModel::removeHistoryItem,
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
fun MobileSearchScreen(
    uiState: SearchUiState,
    playbackState: PlaybackState,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onApplyQuickQuery: (String) -> Unit,
    onRemoveHistoryItem: (String) -> Unit,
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
    val keyboardController = LocalSoftwareKeyboardController.current
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = TvColors.Primary,
        selectedLabelColor = TvColors.OnPrimary,
        selectedLeadingIconColor = TvColors.OnPrimary,
        selectedTrailingIconColor = TvColors.OnPrimary,
        containerColor = TvColors.Surface,
        labelColor = TvColors.TextPrimary,
        iconColor = TvColors.TextSecondary
    )

    Column(modifier = modifier.fillMaxSize().padding(top = 12.dp)) {
        // Chỉ một ô tìm kiếm
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Tìm bài hát",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TvColors.Primary) },
                trailingIcon = {
                    if (uiState.hasActiveFilters) {
                        IconButton(
                            onClick = {
                                if (uiState.query.isNotEmpty()) onQueryChange("") else onClearAllFilters()
                            }
                        ) {
                            Icon(Icons.Rounded.Clear, "Xóa tìm kiếm", tint = TvColors.TextSecondary)
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TvColors.Primary,
                    unfocusedBorderColor = TvColors.BorderMuted,
                    focusedContainerColor = TvColors.Surface,
                    unfocusedContainerColor = TvColors.Surface,
                    focusedTextColor = TvColors.TextPrimary,
                    unfocusedTextColor = TvColors.TextPrimary
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        keyboardController?.hide()
                        onSubmitSearch()
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Danh sách kết quả hoặc trạng thái trống
            if (uiState.results.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Không tìm thấy", style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
                    }
                }
            } else {
                itemsIndexed(
                    items = uiState.results,
                    key = { _, track -> track.id }
                ) { index, track ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MobileTrackListItem(
                            track = track,
                            indexLabel = (index + 1).toString().padStart(2, '0'),
                            isPlayingNow = track.id == playbackState.currentTrack?.id,
                            isFavorite = track.id in favoriteIds,
                            onClick = {
                                keyboardController?.hide()
                                onTrackClick(track)
                            },
                            onToggleFavorite = { onToggleFavorite(track) }
                        )
                    }
                }
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileSearchPreview() {
    val t = Track(
        id = "1",
        sourceId = "1",
        title = "Diễm Xưa (Master 24-bit)",
        artist = "Nhạc Trịnh • FLAC",
        album = "Nhạc Trịnh",
        artworkUrl = null,
        streamUrl = "",
        durationMs = 240_000L,
        source = MusicSource.GOOGLE_DRIVE,
        formatLabel = "FLAC"
    )
    MobileMusicTheme {
        Box(Modifier.background(TvColors.Background)) {
            MobileSearchScreen(
                uiState = SearchUiState(
                    query = "diem xua",
                    scope = SearchScope.ALL,
                    folderFilter = null,
                    formatFilter = null,
                    sortMode = SearchSortMode.RELEVANCE,
                    availableFolders = listOf("Nhạc Trịnh", "Bolero"),
                    availableFormats = listOf("FLAC", "MP3"),
                    searchHistory = listOf("diem xua", "bolero"),
                    quickSuggestions = listOf("FLAC", "24-bit"),
                    results = listOf(t),
                    totalDriveCount = 12
                ),
                playbackState = PlaybackState(),
                favoriteIds = setOf("1"),
                onQueryChange = {},
                onSubmitSearch = {},
                onApplyQuickQuery = {},
                onRemoveHistoryItem = {},
                onClearHistory = {},
                onSelectScope = {},
                onSelectFolderFilter = {},
                onSelectFormatFilter = {},
                onCycleSortMode = {},
                onClearAllFilters = {},
                onTrackClick = {},
                onPlayAll = {},
                onToggleFavorite = {}
            )
        }
    }
}
