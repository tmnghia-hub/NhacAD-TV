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
        // Header + Nút Sắp xếp & Phát tất cả
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tìm kiếm",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TvColors.TextPrimary
                    )
                    Text(
                        text = "${uiState.results.size} / ${uiState.totalDriveCount} bài hát",
                        style = MaterialTheme.typography.labelMedium,
                        color = TvColors.TextSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onCycleSortMode,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TvColors.Secondary)
                    ) {
                        Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = uiState.sortMode.title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (uiState.results.isNotEmpty()) {
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                onPlayAll()
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TvColors.Primary,
                                contentColor = TvColors.OnPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Phát hết", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Gõ không dấu đều được (vd: diem xua flac)...",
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

        // Hàng Phạm vi tìm kiếm cố định để chuyển nhanh
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(SearchScope.entries, key = { it.name }) { sc ->
                FilterChip(
                    selected = uiState.scope == sc,
                    onClick = { onSelectScope(sc) },
                    label = { Text(sc.title, maxLines = 1) },
                    colors = chipColors
                )
            }
            if (uiState.hasActiveFilters) {
                item(key = "reset_filters") {
                    TextButton(onClick = onClearAllFilters) {
                        Icon(Icons.Rounded.Clear, null, modifier = Modifier.size(16.dp), tint = TvColors.Error)
                        Spacer(Modifier.width(4.dp))
                        Text("Xóa lọc", color = TvColors.Error, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Vùng cuộn: Thư mục, Định dạng, Lịch sử, Gợi ý & Kết quả
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Lọc theo Thư mục Drive (nếu có > 1 thư mục)
            if (uiState.availableFolders.size > 1) {
                item(key = "row_folders") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "folder_all") {
                            FilterChip(
                                selected = uiState.folderFilter == null,
                                onClick = { onSelectFolderFilter(null) },
                                leadingIcon = { Icon(Icons.Rounded.Folder, null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Mọi thư mục", maxLines = 1) },
                                colors = chipColors
                            )
                        }
                        items(uiState.availableFolders, key = { "fld_$it" }) { folder ->
                            FilterChip(
                                selected = uiState.folderFilter == folder,
                                onClick = {
                                    onSelectFolderFilter(if (uiState.folderFilter == folder) null else folder)
                                },
                                label = { Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = chipColors
                            )
                        }
                    }
                }
            }

            // Lọc theo Định dạng (FLAC, WAV, MP3...)
            if (uiState.availableFormats.isNotEmpty()) {
                item(key = "row_formats") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item(key = "fmt_all") {
                            FilterChip(
                                selected = uiState.formatFilter == null,
                                onClick = { onSelectFormatFilter(null) },
                                leadingIcon = { Icon(Icons.Rounded.MusicNote, null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Mọi định dạng", maxLines = 1) },
                                colors = chipColors
                            )
                        }
                        items(uiState.availableFormats, key = { "fmt_$it" }) { fmt ->
                            FilterChip(
                                selected = uiState.formatFilter == fmt,
                                onClick = {
                                    onSelectFormatFilter(if (uiState.formatFilter == fmt) null else fmt)
                                },
                                label = { Text(fmt, maxLines = 1) },
                                colors = chipColors
                            )
                        }
                    }
                }
            }

            // Lịch sử tìm kiếm & Gợi ý nhanh 1 chạm
            val filteredSuggestions = uiState.quickSuggestions.filter { s ->
                uiState.searchHistory.none { it.equals(s, ignoreCase = true) }
            }
            if (uiState.searchHistory.isNotEmpty() || filteredSuggestions.isNotEmpty()) {
                item(key = "row_history_suggestions") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.searchHistory.isNotEmpty()) {
                            item(key = "clear_history") {
                                IconButton(
                                    onClick = onClearHistory,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = "Xóa lịch sử tìm kiếm",
                                        tint = TvColors.TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            items(uiState.searchHistory, key = { "hist_$it" }) { kw ->
                                FilterChip(
                                    selected = uiState.query.equals(kw, ignoreCase = true),
                                    onClick = {
                                        keyboardController?.hide()
                                        onApplyQuickQuery(kw)
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.History, null, modifier = Modifier.size(16.dp))
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Xóa $kw",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onRemoveHistoryItem(kw) }
                                        )
                                    },
                                    label = { Text(kw, maxLines = 1) },
                                    colors = chipColors
                                )
                            }
                        }
                        items(filteredSuggestions, key = { "sug_$it" }) { kw ->
                            FilterChip(
                                selected = uiState.query.equals(kw, ignoreCase = true),
                                onClick = {
                                    keyboardController?.hide()
                                    onApplyQuickQuery(kw)
                                },
                                label = { Text("# $kw", maxLines = 1) },
                                colors = chipColors
                            )
                        }
                    }
                }
            }

            if (uiState.query.isBlank() && uiState.folderFilter == null && uiState.availableFolders.isNotEmpty()) {
                item(key = "browse_folders") {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Duyệt thư mục", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                        uiState.availableFolders.take(6).chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { folder ->
                                    Box(
                                        modifier = Modifier.weight(1f).height(72.dp)
                                            .background(TvColors.SurfaceVariant, RoundedCornerShape(12.dp))
                                            .clickable { onSelectFolderFilter(folder) }.padding(12.dp),
                                        contentAlignment = Alignment.BottomStart
                                    ) {
                                        Text(folder, style = MaterialTheme.typography.titleSmall, color = TvColors.TextPrimary, maxLines = 2)
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Danh sách kết quả hoặc trạng thái trống
            if (uiState.results.isEmpty()) {
                item(key = "empty_state") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (uiState.totalDriveCount == 0) {
                                "Kho Google Drive đang trống.\nHãy vào mục Kho Drive để dán link thư mục nhạc."
                            } else {
                                "Không tìm thấy bài hát phù hợp.\nThử gõ từ khóa không dấu ngắn gọn hơn hoặc bấm Xóa lọc."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = TvColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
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
