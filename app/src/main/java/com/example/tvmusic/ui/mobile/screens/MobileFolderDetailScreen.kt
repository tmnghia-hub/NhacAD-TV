package com.example.tvmusic.ui.mobile.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.*
import com.example.tvmusic.ui.mobile.components.*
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
        uiState = uiState, playbackState = playbackState, favoriteIds = favoriteIds,
        onBack = onBack, onPlayAll = viewModel::playAll, onPlayShuffled = viewModel::playShuffled, onSyncFolder = viewModel::syncFolder,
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
    uiState: FolderDetailUiState, playbackState: PlaybackState, favoriteIds: Set<String>,
    onBack: () -> Unit, onPlayAll: () -> Unit, onPlayShuffled: () -> Unit, onSyncFolder: () -> Unit,
    onTrackClick: (Track) -> Unit, onToggleFavorite: (Track) -> Unit, modifier: Modifier = Modifier
) {
    val headerBrush = Brush.verticalGradient(listOf(Color(0xFF443219), TvColors.Background))

    LazyColumn(
        modifier = modifier.fillMaxSize().background(TvColors.Background),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "m_folder_header") {
            Column(modifier = Modifier.fillMaxWidth().background(headerBrush)) {
                TopAppBar(
                    title = {},
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Quay lại", tint = TvColors.TextPrimary) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        MobileArtworkImage(uiState.coverUrl, uiState.folderName, Modifier.size(112.dp), 10.dp, 280)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(uiState.folderName, style = MaterialTheme.typography.headlineSmall, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                    val meta = buildList {
                        add("Kho Google Drive")
                        add("${uiState.tracks.size} bài hát")
                        if (uiState.formatsSummary.isNotBlank()) add(uiState.formatsSummary)
                        if (uiState.totalSizeSummary.isNotBlank()) add(uiState.totalSizeSummary)
                    }.joinToString(" • ")
                            Text(meta, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onPlayShuffled) { Icon(Icons.Rounded.Shuffle, "Phát ngẫu nhiên", tint = TvColors.Primary, modifier = Modifier.size(26.dp)) }
                            IconButton(onClick = onSyncFolder, enabled = !uiState.isSyncing) { Icon(Icons.Rounded.Refresh, "Quét lại", tint = TvColors.TextSecondary, modifier = Modifier.size(24.dp)) }
                        }
                        Box(modifier = Modifier.size(54.dp).clip(CircleShape).background(TvColors.Primary).clickable(onClick = onPlayAll), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, "Phát tất cả", tint = TvColors.OnPrimary, modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }

        itemsIndexed(uiState.tracks, key = { _, track -> track.id }) { index, track ->
            Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                MobileTrackListItem(
                    track = track, indexLabel = (index + 1).toString().padStart(2, '0'),
                    isPlayingNow = track.id == playbackState.currentTrack?.id, isFavorite = track.id in favoriteIds,
                    onClick = { onTrackClick(track) }, onToggleFavorite = { onToggleFavorite(track) }
                )
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileFolderDetailPreview() {
    val tracks = (1..5).map { Track("g_$it", "$it", "Diễm Xưa #$it", "Khánh Ly • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC") }
    MobileMusicTheme { Box(Modifier.background(TvColors.Background)) { MobileFolderDetailScreen(FolderDetailUiState("Nhạc Trịnh", tracks, null, "FLAC", "420 MB"), PlaybackState(currentTrack = tracks.first()), setOf("g_1"), {}, {}, {}, {}, {}, {}) } }
}
