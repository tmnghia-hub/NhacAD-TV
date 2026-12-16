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
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.navigation.TvOverscan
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
        onClearQuery = viewModel::clearQuery,
        onSelectFormatFilter = viewModel::selectFormatFilter,
        onTrackClick = viewModel::playTrack,
        onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun SearchScreen(
    uiState: SearchUiState,
    playbackState: PlaybackState,
    favoriteIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectFormatFilter: (String?) -> Unit,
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
            Text(text = "Tìm kiếm trong kho Google Drive", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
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
                            if (uiState.query.isEmpty()) Text("Nhập tên bài hát, tên thư mục hoặc định dạng (VD: FLAC, Trịnh, Bolero)...", style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
                            BasicTextField(
                                value = uiState.query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleMedium.copy(color = TvColors.TextPrimary),
                                cursorBrush = SolidColor(TvColors.Primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                                modifier = Modifier.fillMaxWidth().focusRequester(searchFieldFocusRequester).onFocusChanged { isInputFocused = it.isFocused }
                            )
                        }
                    }
                }
                if (uiState.query.isNotEmpty() || uiState.formatFilter != null) {
                    IconButton(onClick = onClearQuery, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                        Icon(Icons.Rounded.Clear, "Xóa bộ lọc")
                    }
                }
            }
        }

        if (uiState.availableFormats.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "fmt_all") {
                    TvFilterPill(label = "Tất cả định dạng", selected = uiState.formatFilter == null, onClick = { onSelectFormatFilter(null) })
                }
                items(uiState.availableFormats, key = { it }) { fmt ->
                    TvFilterPill(label = fmt, selected = uiState.formatFilter == fmt, onClick = { onSelectFormatFilter(fmt) })
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.weight(1f)) {
            if (uiState.searchResult.isEmpty) {
                TvEmptyState(
                    title = if (uiState.query.isBlank() && uiState.formatFilter == null) "Chưa có bài hát nào trong kho Google Drive" else "Không tìm thấy kết quả phù hợp",
                    subtitle = if (uiState.query.isBlank() && uiState.formatFilter == null) "Hãy vào Thư viện → Kho Google Drive để dán link thư mục nhạc của bạn." else "Thử từ khóa khác hoặc chọn Tất cả định dạng."
                )
            } else {
                val tracks = uiState.searchResult.driveTracks
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(items = tracks, key = { _, track -> track.id }, contentType = { _, _ -> "track_list_item" }) { index, track ->
                        TvTrackListItem(
                            track = track,
                            onClick = { onTrackClick(track, tracks) },
                            indexLabel = (index + 1).toString().padStart(2, '0'),
                            isPlayingNow = track.id == playbackState.currentTrack?.id,
                            isFavorite = track.id in favoriteIds,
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
    val sampleTrack = Track("gdrive_1", "1", "Diễm Xưa (Master 24-bit)", "Nhạc Trịnh • FLAC • 42 MB", "Nhạc Trịnh", null, "https://example.com/1.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    TvMusicTheme {
        SearchScreen(SearchUiState("Diễm", null, listOf("FLAC", "MP3", "WAV"), SearchResult("Diễm", listOf(sampleTrack))), PlaybackState(), setOf("gdrive_1"), {}, {}, {}, { _, _ -> }, {})
    }
}
