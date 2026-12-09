package com.example.tvmusic.ui.screens.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.TvArtworkImage
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvLoadingState
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun LibraryRoute(
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    LibraryScreen(
        uiState = uiState,
        playbackState = playbackState,
        onSelectTab = viewModel::selectTab,
        onSelectAlbum = viewModel::selectAlbum,
        onPlayAll = viewModel::playAll,
        onTrackClick = viewModel::playTrack,
        onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    playbackState: PlaybackState,
    onSelectTab: (LibraryTab) -> Unit,
    onSelectAlbum: (Album) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstTabFocusRequester = remember { FocusRequester() }
    val favoriteIds = remember(uiState.favorites) {
        uiState.favorites.map { it.id }.toSet()
    }

    LaunchedEffect(Unit) {
        runCatching { firstTabFocusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(vertical = TvOverscan.Vertical)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TvOverscan.Horizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Thư viện cá nhân",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            val activeList = when (uiState.selectedTab) {
                LibraryTab.FAVORITES -> uiState.favorites
                LibraryTab.RECENT -> uiState.recentTracks
                LibraryTab.ALBUMS -> uiState.selectedAlbumTracks
            }
            if (activeList.isNotEmpty()) {
                Button(
                    onClick = { onPlayAll(activeList) },
                    colors = ButtonDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        focusedContainerColor = MaterialTheme.colorScheme.primary,
                        focusedContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Phát tất cả (${activeList.size})")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .focusRestorer(),
            contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(LibraryTab.entries, key = { _, tab -> tab.name }) { index, tab ->
                TvFilterPill(
                    label = tab.title,
                    selected = uiState.selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    modifier = if (index == 0) Modifier.focusRequester(firstTabFocusRequester) else Modifier
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Box(modifier = Modifier.weight(1f)) {
            when (uiState.selectedTab) {
                LibraryTab.FAVORITES -> {
                    if (uiState.favorites.isEmpty()) {
                        TvEmptyState(
                            title = "Chưa có bài hát hoặc đài yêu thích",
                            subtitle = "Bấm biểu tượng trái tim ở màn hình Đang phát hoặc Tìm kiếm để lưu vào đây."
                        )
                    } else {
                        TrackLibraryList(
                            tracks = uiState.favorites,
                            currentPlayingTrackId = playbackState.currentTrack?.id,
                            favoriteIds = favoriteIds,
                            onTrackClick = onTrackClick,
                            onToggleFavorite = onToggleFavorite
                        )
                    }
                }

                LibraryTab.RECENT -> {
                    if (uiState.recentTracks.isEmpty()) {
                        TvEmptyState(
                            title = "Chưa có lịch sử phát",
                            subtitle = "Các đài Radio và bài hát bạn vừa nghe sẽ tự động hiển thị tại đây."
                        )
                    } else {
                        TrackLibraryList(
                            tracks = uiState.recentTracks,
                            currentPlayingTrackId = playbackState.currentTrack?.id,
                            favoriteIds = favoriteIds,
                            onTrackClick = onTrackClick,
                            onToggleFavorite = onToggleFavorite
                        )
                    }
                }

                LibraryTab.ALBUMS -> {
                    AlbumsTabContent(
                        uiState = uiState,
                        currentPlayingTrackId = playbackState.currentTrack?.id,
                        favoriteIds = favoriteIds,
                        onSelectAlbum = onSelectAlbum,
                        onTrackClick = onTrackClick,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackLibraryList(
    tracks: List<Track>,
    currentPlayingTrackId: String?,
    favoriteIds: Set<String>,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(tracks, key = { _, track -> track.id }) { index, track ->
            TvTrackListItem(
                track = track,
                indexLabel = (index + 1).toString().padStart(2, '0'),
                isPlayingNow = track.id == currentPlayingTrackId,
                isFavorite = track.id in favoriteIds,
                onClick = { onTrackClick(track, tracks) },
                onToggleFavorite = { onToggleFavorite(track) }
            )
        }
    }
}

@Composable
private fun AlbumsTabContent(
    uiState: LibraryUiState,
    currentPlayingTrackId: String?,
    favoriteIds: Set<String>,
    onSelectAlbum: (Album) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    when {
        uiState.isLoadingAlbums && uiState.albums.isEmpty() -> {
            TvLoadingState(message = "Đang tải danh sách Album Jamendo...")
        }

        uiState.albums.isEmpty() -> {
            TvEmptyState(
                title = "Chưa tải được Album Jamendo",
                subtitle = "Hãy kiểm tra JAMENDO_CLIENT_ID trong local.properties / GitHub Secrets hoặc kết nối mạng."
            )
        }

        else -> {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRestorer(),
                    contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(uiState.albums, key = { it.id }) { album ->
                        val isSelected = uiState.selectedAlbum?.id == album.id
                        val shape = RoundedCornerShape(12.dp)
                        Card(
                            onClick = { onSelectAlbum(album) },
                            modifier = Modifier.width(180.dp),
                            shape = CardDefaults.shape(shape = shape),
                            colors = CardDefaults.colors(
                                containerColor = if (isSelected) TvColors.SurfaceVariant else TvColors.Surface,
                                focusedContainerColor = TvColors.SurfaceVariant
                            ),
                            border = CardDefaults.border(
                                border = if (isSelected) {
                                    Border(
                                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary),
                                        shape = shape
                                    )
                                } else {
                                    Border.None
                                },
                                focusedBorder = Border(
                                    border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary),
                                    shape = shape
                                )
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                TvArtworkImage(
                                    artworkUrl = album.artworkUrl,
                                    contentDescription = album.title,
                                    isLive = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(120.dp),
                                    targetSizePx = 300
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = album.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = album.artist,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (uiState.isLoadingAlbums) {
                    TvLoadingState(message = "Đang tải bài hát trong album...")
                } else {
                    TrackLibraryList(
                        tracks = uiState.selectedAlbumTracks,
                        currentPlayingTrackId = currentPlayingTrackId,
                        favoriteIds = favoriteIds,
                        onTrackClick = onTrackClick,
                        onToggleFavorite = onToggleFavorite
                    )
                }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun LibraryScreenPreview() {
    val sampleTracks = listOf(
        Track(
            id = "audius_fav1",
            sourceId = "fav1",
            title = "Da Nang Sunset Drive",
            artist = "Viet Synthwave",
            album = "Electronic",
            artworkUrl = null,
            streamUrl = "https://example.com/1.mp3",
            durationMs = 198_000L,
            source = MusicSource.AUDIUS
        ),
        Track(
            id = "radio_fav2",
            sourceId = "fav2",
            title = "VOH FM 99.9 MHz",
            artist = "Vietnam • AAC",
            album = "Phát trực tiếp",
            artworkUrl = null,
            streamUrl = "https://example.com/2.m3u8",
            durationMs = 0L,
            source = MusicSource.RADIO_BROWSER,
            isLive = true
        )
    )

    TvMusicTheme {
        LibraryScreen(
            uiState = LibraryUiState(
                selectedTab = LibraryTab.FAVORITES,
                favorites = sampleTracks
            ),
            playbackState = PlaybackState(currentTrack = sampleTracks.first()),
            onSelectTab = {},
            onSelectAlbum = {},
            onPlayAll = {},
            onTrackClick = { _, _ -> },
            onToggleFavorite = {}
        )
    }
}
