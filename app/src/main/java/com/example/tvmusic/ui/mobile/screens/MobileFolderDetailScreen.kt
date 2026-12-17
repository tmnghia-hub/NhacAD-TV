package com.example.tvmusic.ui.mobile.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.tvmusic.ui.mobile.components.MobileArtworkImage
import com.example.tvmusic.ui.mobile.components.MobileTrackListItem
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.folder.FolderDetailUiState
import com.example.tvmusic.ui.screens.folder.FolderDetailViewModel
import com.example.tvmusic.ui.theme.TvColors

@Composable
fun MobileFolderDetailRoute(
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    viewModel: FolderDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()

    MobileFolderDetailScreen(
        uiState = uiState,
        playbackState = playbackState,
        favoriteIds = favoriteIds,
        onBack = onBack,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileFolderDetailScreen(
    uiState: FolderDetailUiState,
    playbackState: PlaybackState,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onPlayShuffled: () -> Unit,
    onSyncFolder: () -> Unit,
    onTrackClick: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(uiState.folderName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Quay lại", tint = TvColors.TextPrimary)
                }
            },
            actions = {
                IconButton(onClick = onSyncFolder, enabled = !uiState.isSyncing) {
                    Icon(Icons.Rounded.Refresh, "Quét lại", tint = TvColors.Primary)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = TvColors.TextPrimary)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "m_folder_header") {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    MobileArtworkImage(
                        artworkUrl = uiState.coverUrl,
                        contentDescription = uiState.folderName,
                        modifier = Modifier.size(176.dp),
                        cornerRadius = 16.dp,
                        targetSizePx = 380
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(uiState.folderName, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(4.dp))
                    val meta = buildList {
                        add("${uiState.tracks.size} bài hát")
                        if (uiState.formatsSummary.isNotBlank()) add(uiState.formatsSummary)
                        if (uiState.totalSizeSummary.isNotBlank()) add(uiState.totalSizeSummary)
                    }.joinToString(" • ")
                    Text(meta, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onPlayAll,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Phát Ngay")
                        }
                        OutlinedButton(onClick = onPlayShuffled, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp), tint = TvColors.TextPrimary)
                            Spacer(Modifier.width(4.dp))
                            Text("Ngẫu nhiên", color = TvColors.TextPrimary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            itemsIndexed(uiState.tracks, key = { _, track -> track.id }) { index, track ->
                MobileTrackListItem(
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

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileFolderDetailPreview() {
    val tracks = (1..5).map { Track("g_$it", "$it", "Diễm Xưa #$it", "Khánh Ly • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC") }
    MobileMusicTheme {
        Box(Modifier.background(TvColors.Background)) {
            MobileFolderDetailScreen(FolderDetailUiState("Nhạc Trịnh", tracks, null, "FLAC", "420 MB"), PlaybackState(currentTrack = tracks.first()), setOf("g_1"), {}, {}, {}, {}, {}, {})
        }
    }
}
