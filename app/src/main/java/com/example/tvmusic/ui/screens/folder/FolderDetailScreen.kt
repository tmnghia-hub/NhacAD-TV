package com.example.tvmusic.ui.screens.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.TvArtworkImage
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvAmbientBackgroundBrush
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun FolderDetailRoute(
    onOpenNowPlaying: () -> Unit,
    viewModel: FolderDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    FolderDetailScreen(
        uiState = uiState,
        playbackState = playbackState,
        favoriteIds = favoriteIds,
        onPlayAll = viewModel::playAll,
        onPlayShuffled = viewModel::playShuffled,
        onSyncFolder = viewModel::syncFolder,
        onTrackClick = { track ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) onOpenNowPlaying()
            else viewModel.playTrack(track)
        },
        onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun FolderDetailScreen(
    uiState: FolderDetailUiState,
    playbackState: PlaybackState,
    favoriteIds: Set<String>,
    onPlayAll: () -> Unit,
    onPlayShuffled: () -> Unit,
    onSyncFolder: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val playFocusRequester = remember { FocusRequester() }
    LaunchedEffect(uiState.tracks.isNotEmpty()) {
        if (uiState.tracks.isNotEmpty()) runCatching { playFocusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvAmbientBackgroundBrush)
            .padding(horizontal = TvOverscan.Horizontal, vertical = TvOverscan.Vertical)
    ) {
        if (uiState.tracks.isEmpty()) {
            TvEmptyState(
                title = "Thư mục \"${uiState.folderName}\" chưa có bài hát",
                subtitle = "Hãy kiểm tra lại quyền chia sẻ công khai trên Google Drive hoặc bấm quay lại để chọn thư mục khác."
            )
        } else {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                Column(
                    modifier = Modifier.weight(0.35f).fillMaxHeight(),
                    verticalArrangement = Arrangement.Center
                ) {
                    TvArtworkImage(
                        artworkUrl = uiState.coverUrl,
                        contentDescription = uiState.folderName,
                        isLive = false,
                        modifier = Modifier.size(220.dp),
                        cornerRadius = 18.dp,
                        targetSizePx = 420
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "THƯ MỤC • GOOGLE DRIVE",
                        style = MaterialTheme.typography.labelLarge,
                        color = TvColors.Primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = uiState.folderName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TvColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val meta = buildList {
                        add("${uiState.tracks.size} bài hát")
                        if (uiState.formatsSummary.isNotBlank()) add(uiState.formatsSummary)
                        if (uiState.totalSizeSummary.isNotBlank()) add(uiState.totalSizeSummary)
                    }.joinToString(" • ")
                    Text(text = meta, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = onPlayAll,
                            modifier = Modifier.focusRequester(playFocusRequester),
                            colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Phát Ngay", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = onPlayShuffled,
                            colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ngẫu nhiên", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onSyncFolder,
                        enabled = !uiState.isSyncing,
                        colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextSecondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (uiState.isSyncing) "Đang quét lại..." else "Quét lại thư mục", style = MaterialTheme.typography.labelLarge)
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(0.65f).fillMaxHeight(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(
                        items = uiState.tracks,
                        key = { _, track -> track.id },
                        contentType = { _, _ -> "folder_track_item" }
                    ) { index, track ->
                        TvTrackListItem(
                            track = track,
                            indexLabel = (index + 1).toString().padStart(2, '0'),
                            isPlayingNow = track.id == playbackState.currentTrack?.id,
                            isFavorite = track.id in favoriteIds,
                            onClick = { onTrackClick(track) },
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
private fun FolderDetailScreenPreview() {
    val sampleTracks = (1..6).map { i ->
        Track("gdrive_$i", "$i", if (i == 2) "Diễm Xưa (Master 24-bit)" else "Tình Khúc Nhạc Trịnh #$i", "Khánh Ly • FLAC", "Nhạc Trịnh Lossless", null, "https://example.com/$i.flac", 252_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    }
    TvMusicTheme {
        FolderDetailScreen(
            uiState = FolderDetailUiState("Nhạc Trịnh Lossless", sampleTracks, null, "FLAC, WAV", "1.24 GB"),
            playbackState = PlaybackState(currentTrack = sampleTracks[1], isPlaying = true),
            favoriteIds = setOf("gdrive_2"),
            onPlayAll = {}, onPlayShuffled = {}, onSyncFolder = {}, onTrackClick = {}, onToggleFavorite = {}
        )
    }
}
