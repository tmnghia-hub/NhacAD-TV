package com.example.tvmusic.ui.mobile.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.mobile.components.MobileArtworkImage
import com.example.tvmusic.ui.mobile.components.MobileTrackListItem
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.library.DriveFolderSummary
import com.example.tvmusic.ui.screens.library.LibraryTab
import com.example.tvmusic.ui.screens.library.LibraryUiState
import com.example.tvmusic.ui.screens.library.LibraryViewModel
import com.example.tvmusic.ui.theme.TvColors

@Composable
fun MobileLibraryRoute(
    requestedTab: LibraryTab? = null,
    onRequestedTabConsumed: () -> Unit = {},
    onOpenFolder: (String) -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            viewModel.selectTab(requestedTab)
            onRequestedTabConsumed()
        }
    }

    MobileLibraryScreen(
        uiState = uiState,
        playbackState = playbackState,
        onSelectTab = viewModel::selectTab,
        onOpenFolder = onOpenFolder,
        onDriveUrlChange = viewModel::onDriveInputUrlChange,
        onDriveTitleChange = viewModel::onDriveInputTitleChange,
        onAddDriveLink = viewModel::addGoogleDriveLink,
        onRefreshDrive = viewModel::refreshGoogleDrive,
        onToggleAutoSync = viewModel::toggleAutoSync,
        onRemoveDriveEntry = viewModel::removeDriveEntry,
        onSaveDriveApiKey = viewModel::saveDriveApiKey,
        onPlayAll = viewModel::playAll,
        onTrackClick = viewModel::playTrack,
        onToggleFavorite = viewModel::toggleFavorite
    )
}

@Composable
fun MobileLibraryScreen(
    uiState: LibraryUiState,
    playbackState: PlaybackState,
    onSelectTab: (LibraryTab) -> Unit,
    onOpenFolder: (String) -> Unit,
    onDriveUrlChange: (String) -> Unit,
    onDriveTitleChange: (String) -> Unit,
    onAddDriveLink: () -> Unit,
    onRefreshDrive: () -> Unit,
    onToggleAutoSync: () -> Unit,
    onRemoveDriveEntry: (String) -> Unit,
    onSaveDriveApiKey: (String) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val favoriteIds = remember(uiState.favorites) { uiState.favorites.map { it.id }.toSet() }

    Column(modifier = modifier.fillMaxSize().padding(top = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Kho nhạc", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
            val activeList = when (uiState.selectedTab) {
                LibraryTab.FOLDERS, LibraryTab.GOOGLE_DRIVE -> uiState.driveTracks
                LibraryTab.FAVORITES -> uiState.favorites
                LibraryTab.RECENT -> uiState.recentTracks
            }
            if (activeList.isNotEmpty()) {
                Button(
                    onClick = { onPlayAll(activeList) },
                    colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Phát (${activeList.size})")
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        ScrollableTabRow(
            selectedTabIndex = uiState.selectedTab.ordinal,
            containerColor = TvColors.Background,
            contentColor = TvColors.Primary,
            edgePadding = 16.dp
        ) {
            LibraryTab.entries.forEach { tab ->
                Tab(
                    selected = uiState.selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = {
                        Text(
                            text = tab.title,
                            color = if (uiState.selectedTab == tab) TvColors.Primary else TvColors.TextSecondary
                        )
                    }
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (uiState.selectedTab) {
                LibraryTab.FOLDERS -> MobileFoldersGrid(uiState.folderSummaries, onOpenFolder) { onSelectTab(LibraryTab.GOOGLE_DRIVE) }
                LibraryTab.GOOGLE_DRIVE -> MobileManageDriveTab(uiState, playbackState.currentTrack?.id, favoriteIds, onDriveUrlChange, onDriveTitleChange, onAddDriveLink, onRefreshDrive, onToggleAutoSync, onRemoveDriveEntry, onSaveDriveApiKey, onTrackClick, onToggleFavorite)
                LibraryTab.FAVORITES -> MobileTrackListOnly(uiState.favorites, "Chưa có bài hát yêu thích", playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
                LibraryTab.RECENT -> MobileTrackListOnly(uiState.recentTracks, "Chưa có lịch sử phát", playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
            }
        }
    }
}

@Composable
private fun MobileFoldersGrid(
    folders: List<DriveFolderSummary>,
    onOpenFolder: (String) -> Unit,
    onGoManage: () -> Unit
) {
    if (folders.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Chưa có thư mục nào", style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text("Chuyển sang 'Quản lý Drive' để dán link thư mục Google Drive của bạn.", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, textAlign = TextAlign.Center)
            Spacer(Modifier.height(14.dp))
            Button(onClick = onGoManage, colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)) {
                Text("Mở Quản lý Drive")
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(folders, key = { it.routeArg }) { folder ->
                Card(
                    onClick = { onOpenFolder(folder.routeArg) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary),
                    border = BorderStroke(1.dp, TvColors.BorderMuted)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        MobileArtworkImage(folder.coverUrl, folder.name, Modifier.fillMaxWidth().aspectRatio(1f), 10.dp, 260, "${folder.trackCount} BÀI")
                        Spacer(Modifier.height(8.dp))
                        Text(folder.name, style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(folder.formatsText.ifBlank { "Google Drive" }, style = MaterialTheme.typography.bodyMedium, color = TvColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileManageDriveTab(
    uiState: LibraryUiState,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onDriveUrlChange: (String) -> Unit,
    onDriveTitleChange: (String) -> Unit,
    onAddDriveLink: () -> Unit,
    onRefreshDrive: () -> Unit,
    onToggleAutoSync: () -> Unit,
    onRemoveDriveEntry: (String) -> Unit,
    onSaveDriveApiKey: (String) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var showApiKey by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(uiState.driveApiKey) { mutableStateOf(uiState.driveApiKey) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "m_drive_form") {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TvColors.Surface).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tự động đồng bộ", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                        Text("Tự quét bài & thư mục mới khi mở app", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
                    }
                    Switch(
                        checked = uiState.autoSyncEnabled,
                        onCheckedChange = { onToggleAutoSync() },
                        colors = SwitchDefaults.colors(checkedThumbColor = TvColors.OnPrimary, checkedTrackColor = TvColors.Primary)
                    )
                }

                OutlinedTextField(
                    value = uiState.driveInputUrl,
                    onValueChange = onDriveUrlChange,
                    singleLine = true,
                    label = { Text("Link thư mục / file Google Drive") },
                    placeholder = { Text("https://drive.google.com/drive/folders/...") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TvColors.Primary, unfocusedBorderColor = TvColors.BorderMuted, focusedTextColor = TvColors.TextPrimary, unfocusedTextColor = TvColors.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.driveInputTitle,
                    onValueChange = onDriveTitleChange,
                    singleLine = true,
                    label = { Text("Tên gợi nhớ (tùy chọn)") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TvColors.Primary, unfocusedBorderColor = TvColors.BorderMuted, focusedTextColor = TvColors.TextPrimary, unfocusedTextColor = TvColors.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); onAddDriveLink() }),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { keyboard?.hide(); onAddDriveLink() },
                        enabled = !uiState.isSyncingDrive,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)
                    ) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (uiState.isSyncingDrive) "Đang tải..." else "Thêm nguồn")
                    }
                    OutlinedButton(onClick = onRefreshDrive) {
                        Icon(Icons.Rounded.Refresh, "Đồng bộ", tint = TvColors.TextPrimary)
                    }
                    OutlinedButton(onClick = { showApiKey = !showApiKey }) {
                        Icon(Icons.Rounded.Key, "API Key", tint = if (uiState.driveApiKey.isNotBlank()) TvColors.Primary else TvColors.TextSecondary)
                    }
                }

                if (showApiKey) {
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it },
                        singleLine = true,
                        label = { Text("Google Drive API Key (tùy chọn)") },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = TvColors.Primary, unfocusedBorderColor = TvColors.BorderMuted, focusedTextColor = TvColors.TextPrimary, unfocusedTextColor = TvColors.TextPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { keyboard?.hide(); onSaveDriveApiKey(apiKeyDraft) }, modifier = Modifier.align(Alignment.End)) {
                        Text("Lưu Key")
                    }
                }

                uiState.driveStatusMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TvColors.Primary) }
            }
        }

        if (uiState.driveEntries.isNotEmpty()) {
            items(uiState.driveEntries, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(TvColors.SurfaceVariant).padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${entry.title} (${entry.trackCount} bài)", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconButton(onClick = { onRemoveDriveEntry(entry.id) }) {
                        Icon(Icons.Rounded.Delete, "Xóa", tint = TvColors.Error)
                    }
                }
            }
        }

        itemsIndexed(uiState.driveTracks, key = { _, t -> "md_${t.id}" }) { index, track ->
            MobileTrackListItem(
                track = track,
                indexLabel = (index + 1).toString().padStart(2, '0'),
                isPlayingNow = track.id == currentTrackId,
                isFavorite = track.id in favoriteIds,
                onClick = { onTrackClick(track, uiState.driveTracks) },
                onToggleFavorite = { onToggleFavorite(track) }
            )
        }
    }
}

@Composable
private fun MobileTrackListOnly(
    tracks: List<Track>,
    emptyMessage: String,
    currentTrackId: String?,
    favoriteIds: Set<String>,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    if (tracks.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(emptyMessage, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(tracks, key = { _, t -> t.id }) { index, track ->
                MobileTrackListItem(
                    track = track,
                    indexLabel = (index + 1).toString().padStart(2, '0'),
                    isPlayingNow = track.id == currentTrackId,
                    isFavorite = track.id in favoriteIds,
                    onClick = { onTrackClick(track, tracks) },
                    onToggleFavorite = { onToggleFavorite(track) }
                )
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileLibraryPreview() {
    val folders = listOf(
        DriveFolderSummary("Nhạc Trịnh", "Nhạc Trịnh", 32, null, "FLAC • WAV"),
        DriveFolderSummary("Bolero FLAC", "Bolero FLAC", 48, null, "FLAC • MP3")
    )
    MobileMusicTheme {
        Box(Modifier.background(TvColors.Background)) {
            MobileLibraryScreen(LibraryUiState(LibraryTab.FOLDERS, folders, driveEntries = listOf(DriveEntry("1", "d1", "Kho Tổng", true, "", 80))), PlaybackState(), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})
        }
    }
}
