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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
                LibraryTab.FOLDERS -> MobileFoldersGrid(uiState.folderSummaries, uiState.favorites.size, { name -> onPlayAll(uiState.driveTracks.filter { name == "__ALL__" || it.album.ifBlank { "Google Drive" } == name }) }, onOpenFolder, { onSelectTab(LibraryTab.FAVORITES) }) { onSelectTab(LibraryTab.GOOGLE_DRIVE) }
                LibraryTab.GOOGLE_DRIVE -> MobileManageDriveTab(uiState, playbackState.currentTrack?.id, favoriteIds, onDriveUrlChange, onDriveTitleChange, onAddDriveLink, onRefreshDrive, onToggleAutoSync, onRemoveDriveEntry, onSaveDriveApiKey, onTrackClick, onToggleFavorite)
                LibraryTab.FAVORITES -> MobileLikedSongsTab(uiState.favorites, playbackState.currentTrack?.id, favoriteIds, { onPlayAll(uiState.favorites) }, onTrackClick, onToggleFavorite)
                LibraryTab.RECENT -> MobileTrackListOnly(uiState.recentTracks, "Chưa có lịch sử phát", playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
            }
        }
    }
}

@Composable
private fun MobileFoldersGrid(folders: List<DriveFolderSummary>, favoriteCount: Int, onPlayFolder: (String) -> Unit, onOpenFolder: (String) -> Unit, onOpenFavorites: () -> Unit, onGoManage: () -> Unit) {
    if (folders.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Chưa có album / thư mục nào", style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text("Chuyển sang 'Quản lý Drive' để dán link thư mục Google Drive của bạn.", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Button(onClick = onGoManage, shape = RoundedCornerShape(50), colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)) {
                Text("Mở Quản lý Drive", fontWeight = FontWeight.Bold)
            }
        }
    } else {
        LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (favoriteCount > 0) {
                item(key = "__liked__") {
                    Column(modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onOpenFavorites)) {
                        Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(Brush.linearGradient(listOf(Color(0xFF450AF5), Color(0xFF8E8EE5), TvColors.Primary))), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Favorite, null, tint = TvColors.FocusWhite, modifier = Modifier.size(52.dp))
                        }
                        Spacer(Modifier.height(8.dp))
                        Text("Bài hát đã thích", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 1)
                        Text("Playlist • $favoriteCount bài", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1)
                    }
                }
            }
            items(folders, key = { it.routeArg }) { folder ->
                Column(modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onOpenFolder(folder.routeArg) }) {
                    Box {
                        MobileArtworkImage(folder.coverUrl, folder.name, Modifier.fillMaxWidth().aspectRatio(1f), 8.dp, 280, "${folder.trackCount} BÀI")
                        IconButton(
                            onClick = { onPlayFolder(folder.routeArg) },
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(48.dp).background(TvColors.Primary, RoundedCornerShape(50))
                        ) { Icon(Icons.Rounded.PlayArrow, "Phát thư mục", tint = TvColors.OnPrimary) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(folder.name, style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("Album • ${folder.formatsText.ifBlank { "${folder.trackCount} bài" }}", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
private fun MobileManageDriveTab(
    uiState: LibraryUiState, currentTrackId: String?, favoriteIds: Set<String>,
    onDriveUrlChange: (String) -> Unit, onDriveTitleChange: (String) -> Unit, onAddDriveLink: () -> Unit,
    onRefreshDrive: () -> Unit, onToggleAutoSync: () -> Unit, onRemoveDriveEntry: (String) -> Unit,
    onSaveDriveApiKey: (String) -> Unit, onTrackClick: (Track, List<Track>) -> Unit, onToggleFavorite: (Track) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var showApiKey by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(uiState.driveApiKey) { mutableStateOf(uiState.driveApiKey) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "m_drive_form") {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(TvColors.Surface).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tự động đồng bộ", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                        Text("Tự quét bài & thư mục mới khi mở app", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
                    }
                    Switch(checked = uiState.autoSyncEnabled, onCheckedChange = { onToggleAutoSync() }, colors = SwitchDefaults.colors(checkedThumbColor = TvColors.OnPrimary, checkedTrackColor = TvColors.Primary))
                }
                OutlinedTextField(
                    value = uiState.driveInputUrl, onValueChange = onDriveUrlChange, singleLine = true,
                    label = { Text("Link thư mục / file Google Drive") }, placeholder = { Text("https://drive.google.com/drive/folders/...") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TvColors.Primary, unfocusedBorderColor = TvColors.BorderMuted, focusedTextColor = TvColors.TextPrimary, unfocusedTextColor = TvColors.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next), modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.driveInputTitle, onValueChange = onDriveTitleChange, singleLine = true, label = { Text("Tên gợi nhớ (tùy chọn)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TvColors.Primary, unfocusedBorderColor = TvColors.BorderMuted, focusedTextColor = TvColors.TextPrimary, unfocusedTextColor = TvColors.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); onAddDriveLink() }), modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = { keyboard?.hide(); onAddDriveLink() }, enabled = !uiState.isSyncingDrive, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                        Text(if (uiState.isSyncingDrive) "Đang tải..." else "Thêm nguồn", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(onClick = onRefreshDrive) { Icon(Icons.Rounded.Refresh, "Đồng bộ", tint = TvColors.TextPrimary) }
                    OutlinedButton(onClick = { showApiKey = !showApiKey }) { Icon(Icons.Rounded.Key, "API Key", tint = if (uiState.driveApiKey.isNotBlank()) TvColors.Primary else TvColors.TextSecondary) }
                }
                if (showApiKey) {
                    OutlinedTextField(value = apiKeyDraft, onValueChange = { apiKeyDraft = it }, singleLine = true, label = { Text("Google Drive API Key (tùy chọn)") }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TvColors.Primary, unfocusedBorderColor = TvColors.BorderMuted, focusedTextColor = TvColors.TextPrimary, unfocusedTextColor = TvColors.TextPrimary), modifier = Modifier.fillMaxWidth())
                    Button(onClick = { keyboard?.hide(); onSaveDriveApiKey(apiKeyDraft) }, modifier = Modifier.align(Alignment.End)) { Text("Lưu Key") }
                }
                uiState.driveStatusMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TvColors.Primary) }
            }
        }
        items(uiState.driveEntries, key = { it.id }) { entry ->
            Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(TvColors.SurfaceVariant).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${entry.title} (${entry.trackCount} bài)", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                IconButton(onClick = { onRemoveDriveEntry(entry.id) }) { Icon(Icons.Rounded.Delete, "Xóa", tint = TvColors.Error) }
            }
        }
        itemsIndexed(uiState.driveTracks, key = { _, t -> "md_${t.id}" }) { index, track ->
            MobileTrackListItem(track, { onTrackClick(track, uiState.driveTracks) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = track.id == currentTrackId, isFavorite = track.id in favoriteIds, onToggleFavorite = { onToggleFavorite(track) })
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
