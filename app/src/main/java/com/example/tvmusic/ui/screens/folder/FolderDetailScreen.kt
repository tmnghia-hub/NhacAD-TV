package com.example.tvmusic.ui.screens.folder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.*
import com.example.tvmusic.domain.model.*
import com.example.tvmusic.ui.components.*
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.*

@Composable
fun FolderDetailRoute(onOpenNowPlaying: () -> Unit, viewModel: FolderDetailViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    FolderDetailScreen(
        uiState = uiState, playbackState = playbackState, favoriteIds = favoriteIds,
        onPlayAll = viewModel::playAll, onPlayShuffled = viewModel::playShuffled, onSyncFolder = viewModel::syncFolder,
        onTrackClick = { track ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) onOpenNowPlaying()
            else viewModel.playTrack(track)
        },
        onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun FolderDetailScreen(
    uiState: FolderDetailUiState, playbackState: PlaybackState, favoriteIds: Set<String>,
    onPlayAll: () -> Unit, onPlayShuffled: () -> Unit, onSyncFolder: () -> Unit,
    onTrackClick: (Track) -> Unit, onToggleFavorite: (Track) -> Unit, modifier: Modifier = Modifier
) {
    val playFocusRequester = remember { FocusRequester() }
    LaunchedEffect(uiState.tracks.isNotEmpty()) { if (uiState.tracks.isNotEmpty()) runCatching { playFocusRequester.requestFocus() } }
    val albumBg = Brush.radialGradient(colors = listOf(Color(0xFF443219), TvColors.Background))

    Box(modifier = modifier.fillMaxSize().background(albumBg).padding(horizontal = TvOverscan.Horizontal, vertical = TvOverscan.Vertical)) {
        if (uiState.tracks.isEmpty()) {
            TvEmptyState("Album \"${uiState.folderName}\" chưa có bài hát", "Hãy kiểm tra lại quyền chia sẻ công khai trên Google Drive hoặc quay lại chọn thư mục khác.")
        } else {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(modifier = Modifier.weight(0.36f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                    TvArtworkImage(uiState.coverUrl, uiState.folderName, false, Modifier.size(192.dp), 12.dp, 320)
                    Spacer(modifier = Modifier.height(18.dp))
                    Text("ALBUM • GOOGLE DRIVE", style = MaterialTheme.typography.labelLarge, color = TvColors.Primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(uiState.folderName, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(6.dp))
                    val meta = buildList {
                        add("${uiState.tracks.size} bài hát")
                        if (uiState.formatsSummary.isNotBlank()) add(uiState.formatsSummary)
                        if (uiState.totalSizeSummary.isNotBlank()) add(uiState.totalSizeSummary)
                    }.joinToString(" • ")
                    Text(meta, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(onClick = onPlayAll, modifier = Modifier.focusRequester(playFocusRequester), colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(22.dp)); Spacer(Modifier.width(6.dp))
                            Text("Phát", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        IconButton(onClick = onPlayShuffled, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.Primary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Shuffle, "Phát ngẫu nhiên") }
                        IconButton(onClick = onSyncFolder, enabled = !uiState.isSyncing, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Refresh, "Quét lại thư mục") }
                    }
                }
                LazyColumn(modifier = Modifier.weight(0.64f).fillMaxHeight(), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(items = uiState.tracks, key = { _, track -> track.id }, contentType = { _, _ -> "folder_track_item" }) { index, track ->
                        TvTrackListItem(track, { onTrackClick(track) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = track.id == playbackState.currentTrack?.id, isFavorite = track.id in favoriteIds, onToggleFavorite = { onToggleFavorite(track) })
                    }
                }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun FolderDetailScreenPreview() {
    val sampleTracks = (1..4).map { i -> Track("gdrive_$i", "$i", "Diễm Xưa #$i", "Khánh Ly • FLAC", "Nhạc Trịnh", null, "", 252_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC") }
    TvMusicTheme { FolderDetailScreen(FolderDetailUiState("Nhạc Trịnh", sampleTracks, null, "FLAC", "1.2 GB"), PlaybackState(currentTrack = sampleTracks.first(), isPlaying = true), setOf("gdrive_1"), {}, {}, {}, {}, {}) }
}
