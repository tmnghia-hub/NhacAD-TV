package com.example.tvmusic.ui.mobile.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.mobile.components.MobileTrackListItem
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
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
        onClearQuery = viewModel::clearQuery,
        onSelectFormatFilter = viewModel::selectFormatFilter,
        onTrackClick = viewModel::playTrack,
        onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun MobileSearchScreen(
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
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(modifier = modifier.fillMaxSize().padding(top = 12.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text("Tìm kiếm", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("Tên bài hát, thư mục hoặc định dạng (FLAC, MP3...)") },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = TvColors.Primary) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty() || uiState.formatFilter != null) {
                        IconButton(onClick = onClearQuery) {
                            Icon(Icons.Rounded.Clear, "Xóa", tint = TvColors.TextSecondary)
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
                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (uiState.availableFormats.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all") {
                    FilterChip(
                        selected = uiState.formatFilter == null,
                        onClick = { onSelectFormatFilter(null) },
                        label = { Text("Tất cả") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TvColors.Primary,
                            selectedLabelColor = TvColors.OnPrimary,
                            containerColor = TvColors.Surface,
                            labelColor = TvColors.TextPrimary
                        )
                    )
                }
                items(uiState.availableFormats, key = { it }) { fmt ->
                    FilterChip(
                        selected = uiState.formatFilter == fmt,
                        onClick = { onSelectFormatFilter(fmt) },
                        label = { Text(fmt) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TvColors.Primary,
                            selectedLabelColor = TvColors.OnPrimary,
                            containerColor = TvColors.Surface,
                            labelColor = TvColors.TextPrimary
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        if (uiState.searchResult.isEmpty) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = if (uiState.query.isBlank() && uiState.formatFilter == null) {
                        "Kho Google Drive đang trống.\nHãy vào mục Kho Drive để dán link thư mục nhạc."
                    } else {
                        "Không tìm thấy bài hát nào khớp với từ khóa."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = TvColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val tracks = uiState.searchResult.driveTracks
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                    MobileTrackListItem(
                        track = track,
                        indexLabel = (index + 1).toString().padStart(2, '0'),
                        isPlayingNow = track.id == playbackState.currentTrack?.id,
                        isFavorite = track.id in favoriteIds,
                        onClick = { keyboardController?.hide(); onTrackClick(track, tracks) },
                        onToggleFavorite = { onToggleFavorite(track) }
                    )
                }
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileSearchPreview() {
    val t = Track("1", "1", "Diễm Xưa", "Nhạc Trịnh • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    MobileMusicTheme {
        Box(Modifier.background(TvColors.Background)) {
            MobileSearchScreen(SearchUiState("Diễm", null, listOf("FLAC", "MP3"), SearchResult("Diễm", listOf(t))), PlaybackState(), setOf("1"), {}, {}, {}, { _, _ -> }, {})
        }
    }
}
