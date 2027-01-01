package com.example.tvmusic.ui.mobile.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.*
import com.example.tvmusic.ui.mobile.components.*
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.library.*
import com.example.tvmusic.ui.theme.TvColors

@Composable
fun MobileLibraryRoute(
    requestedTab: LibraryTab? = null,
    onRequestedTabConsumed: () -> Unit = {},
    onOpenFolder: (String) -> Unit = {},
    title: String = "Thư viện",
    visibleTabs: List<LibraryTab> = LibraryTab.entries,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) { viewModel.selectTab(requestedTab); onRequestedTabConsumed() }
    }
    MobileLibraryScreen(
        title = title, visibleTabs = visibleTabs, uiState = uiState, playbackState = playbackState, onSelectTab = viewModel::selectTab,
        onOpenFolder = onOpenFolder, onDriveUrlChange = viewModel::onDriveInputUrlChange,
        onDriveTitleChange = viewModel::onDriveInputTitleChange, onAddDriveLink = viewModel::addGoogleDriveLink,
        onRefreshDrive = viewModel::refreshGoogleDrive, onToggleAutoSync = viewModel::toggleAutoSync,
        onRemoveDriveEntry = viewModel::removeDriveEntry, onSaveDriveApiKey = viewModel::saveDriveApiKey,
        onPlayAll = viewModel::playAll, onTrackClick = viewModel::playTrack, onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun MobileLibraryScreen(
    uiState: LibraryUiState, playbackState: PlaybackState, onSelectTab: (LibraryTab) -> Unit,
    onOpenFolder: (String) -> Unit, onDriveUrlChange: (String) -> Unit, onDriveTitleChange: (String) -> Unit,
    onAddDriveLink: () -> Unit, onRefreshDrive: () -> Unit, onToggleAutoSync: () -> Unit,
    onRemoveDriveEntry: (String) -> Unit, onSaveDriveApiKey: (String) -> Unit,
    onPlayAll: (List<Track>) -> Unit, onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit, modifier: Modifier = Modifier,
    title: String = "Thư viện", visibleTabs: List<LibraryTab> = LibraryTab.entries
) {
    val favoriteIds = remember(uiState.favorites) { uiState.favorites.map { it.id }.toSet() }

    Column(modifier = modifier.fillMaxSize().padding(top = 14.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
            val activeList = when (uiState.selectedTab) {
                LibraryTab.FOLDERS, LibraryTab.GOOGLE_DRIVE -> uiState.driveTracks
                LibraryTab.FAVORITES -> uiState.favorites
                LibraryTab.RECENT -> uiState.recentTracks
                LibraryTab.PLAYLISTS -> emptyList()
            }
            if (activeList.isNotEmpty()) {
                Button(onClick = { onPlayAll(activeList) }, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Phát (${activeList.size})", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(visibleTabs, key = { it.name }) { tab ->
                FilterChip(
                    selected = uiState.selectedTab == tab, onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(50), border = null, label = { Text(tab.title) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TvColors.Primary, selectedLabelColor = TvColors.OnPrimary, containerColor = TvColors.SurfaceVariant, labelColor = TvColors.TextPrimary)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.weight(1f)) {
            when (uiState.selectedTab) {
                LibraryTab.FOLDERS -> MobileFoldersView(uiState.folderSummaries, { name -> onPlayAll(uiState.driveTracks.filter { name == "__ALL__" || it.album.ifBlank { "Google Drive" } == name }) }, onOpenFolder) { onSelectTab(LibraryTab.GOOGLE_DRIVE) }
                LibraryTab.GOOGLE_DRIVE -> MobileDriveTab(uiState, onDriveUrlChange, onDriveTitleChange, onAddDriveLink, onRefreshDrive, onToggleAutoSync, onRemoveDriveEntry, onSaveDriveApiKey)
                LibraryTab.FAVORITES -> MobileLikedSongsTab(uiState.favorites, playbackState.currentTrack?.id, favoriteIds, { onPlayAll(uiState.favorites) }, onTrackClick, onToggleFavorite)
                LibraryTab.PLAYLISTS -> com.example.tvmusic.ui.components.PlaylistsView()
                LibraryTab.RECENT -> MobileTrackListOnly(uiState.recentTracks, "Chưa có lịch sử phát", playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
            }
        }
    }
}

@Composable
private fun MobileLikedSongsTab(favorites: List<Track>, currentTrackId: String?, favoriteIds: Set<String>, onPlayAll: () -> Unit, onTrackClick: (Track, List<Track>) -> Unit, onToggleFavorite: (Track) -> Unit) {
    if (favorites.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("Chưa có bài hát yêu thích.\nBấm biểu tượng ♥ để lưu vào đây.", style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary, textAlign = TextAlign.Center)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "liked_banner") {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFF453A22)))).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bài hát đã thích", style = MaterialTheme.typography.headlineSmall, color = TvColors.TextPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text("${favorites.size} bài hát yêu thích", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextPrimary.copy(alpha = 0.85f))
                    }
                    Box(modifier = Modifier.size(48.dp).clip(CircleShape).background(TvColors.Primary).clickable(onClick = onPlayAll), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, "Phát tất cả", tint = TvColors.OnPrimary, modifier = Modifier.size(28.dp))
                    }
                }
            }
            itemsIndexed(favorites, key = { _, t -> t.id }) { index, track ->
                MobileTrackListItem(track, { onTrackClick(track, favorites) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = track.id == currentTrackId, isFavorite = track.id in favoriteIds, onToggleFavorite = { onToggleFavorite(track) })
            }
        }
    }
}

@Composable
private fun MobileTrackListOnly(tracks: List<Track>, emptyMessage: String, currentTrackId: String?, favoriteIds: Set<String>, onTrackClick: (Track, List<Track>) -> Unit, onToggleFavorite: (Track) -> Unit) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) { Text(emptyMessage, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary) }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                MobileTrackListItem(track, { onTrackClick(track, tracks) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = track.id == currentTrackId, isFavorite = track.id in favoriteIds, onToggleFavorite = { onToggleFavorite(track) })
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileLibraryPreview() {
    val folders = listOf(DriveFolderSummary("Nhạc Trịnh", "Nhạc Trịnh", 32, null, "FLAC • WAV"))
    MobileMusicTheme { Box(Modifier.background(TvColors.Background)) { MobileLibraryScreen(LibraryUiState(LibraryTab.FOLDERS, folders, driveEntries = listOf(DriveEntry("1", "d1", "Kho Tổng", true, "", 80))), PlaybackState(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {}) } }
}
