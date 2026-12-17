package com.example.tvmusic.ui.screens.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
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
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.TvArtworkImage
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvAmbientBackgroundBrush
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun LibraryRoute(
    requestedTab: LibraryTab? = null,
    onRequestedTabConsumed: () -> Unit = {},
    onOpenFolder: (String) -> Unit = {},
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) { viewModel.selectTab(requestedTab); onRequestedTabConsumed() }
    }
    LibraryScreen(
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
fun LibraryScreen(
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
    val firstTabFocusRequester = remember { FocusRequester() }
    val favoriteIds = remember(uiState.favorites) { uiState.favorites.map { it.id }.toSet() }
    LaunchedEffect(Unit) { runCatching { firstTabFocusRequester.requestFocus() } }

    Column(modifier = modifier.fillMaxSize().background(TvAmbientBackgroundBrush).padding(vertical = TvOverscan.Vertical)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = "Kho nhạc Google Drive", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = onToggleAutoSync,
                    colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (uiState.autoSyncEnabled) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                ) {
                    Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.autoSyncEnabled) "Tự đồng bộ: Bật" else "Tự đồng bộ: Tắt")
                }
                val activeList = when (uiState.selectedTab) {
                    LibraryTab.FOLDERS, LibraryTab.GOOGLE_DRIVE -> uiState.driveTracks
                    LibraryTab.FAVORITES -> uiState.favorites
                    LibraryTab.RECENT -> uiState.recentTracks
                }
                if (activeList.isNotEmpty()) {
                    Button(onClick = { onPlayAll(activeList) }, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Phát tất cả (${activeList.size})")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(LibraryTab.entries, key = { _, tab -> tab.name }) { index, tab ->
                TvFilterPill(label = tab.title, selected = uiState.selectedTab == tab, onClick = { onSelectTab(tab) }, modifier = if (index == 0) Modifier.focusRequester(firstTabFocusRequester) else Modifier)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.weight(1f)) {
            when (uiState.selectedTab) {
                LibraryTab.FOLDERS -> FoldersGridContent(uiState.folderSummaries, onOpenFolder) { onSelectTab(LibraryTab.GOOGLE_DRIVE) }
                LibraryTab.GOOGLE_DRIVE -> GoogleDriveTabContent(uiState, playbackState.currentTrack?.id, favoriteIds, onDriveUrlChange, onDriveTitleChange, onAddDriveLink, onRefreshDrive, onRemoveDriveEntry, onSaveDriveApiKey, onTrackClick, onToggleFavorite)
                LibraryTab.FAVORITES -> if (uiState.favorites.isEmpty()) TvEmptyState("Chưa có bài hát yêu thích", "Bấm biểu tượng trái tim ở màn hình Đang phát hoặc Tìm kiếm để lưu vào đây.") else TrackLibraryList(uiState.favorites, playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
                LibraryTab.RECENT -> if (uiState.recentTracks.isEmpty()) TvEmptyState("Chưa có lịch sử phát", "Các bài hát Google Drive bạn vừa nghe sẽ tự động hiển thị tại đây.") else TrackLibraryList(uiState.recentTracks, playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
            }
        }
    }
}

@Composable
private fun FoldersGridContent(
    folders: List<DriveFolderSummary>,
    onOpenFolder: (String) -> Unit,
    onGoToManageDrive: () -> Unit
) {
    if (folders.isEmpty()) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = TvOverscan.Horizontal), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("Chưa có thư mục nhạc nào", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Chuyển sang tab 'Quản lý Drive' để dán link thư mục Google Drive của bạn.", style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onGoToManageDrive, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                Text("Mở Quản lý Drive")
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(folders, key = { it.routeArg }) { folder ->
                val shape = RoundedCornerShape(14.dp)
                Card(
                    onClick = { onOpenFolder(folder.routeArg) },
                    shape = CardDefaults.shape(shape = shape),
                    colors = CardDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.SurfaceVariant, focusedContentColor = TvColors.FocusWhite),
                    scale = CardDefaults.scale(focusedScale = 1.04f),
                    border = CardDefaults.border(focusedBorder = Border(border = BorderStroke(2.5.dp, TvColors.Primary), shape = shape))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        TvArtworkImage(
                            artworkUrl = folder.coverUrl,
                            contentDescription = folder.name,
                            isLive = false,
                            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f),
                            cornerRadius = 10.dp,
                            targetSizePx = 300,
                            bottomRightLabel = "${folder.trackCount} BÀI"
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(text = folder.name, style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(text = folder.formatsText.ifBlank { "Google Drive" }, style = MaterialTheme.typography.bodyMedium, color = TvColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleDriveTabContent(
    uiState: LibraryUiState,
    currentPlayingTrackId: String?,
    favoriteIds: Set<String>,
    onDriveUrlChange: (String) -> Unit,
    onDriveTitleChange: (String) -> Unit,
    onAddDriveLink: () -> Unit,
    onRefreshDrive: () -> Unit,
    onRemoveDriveEntry: (String) -> Unit,
    onSaveDriveApiKey: (String) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var showApiKeyPanel by remember { mutableStateOf(false) }
    var apiKeyDraft by remember(uiState.driveApiKey) { mutableStateOf(uiState.driveApiKey) }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "drive_input_panel") {
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TvColors.Surface).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Dán link Thư mục hoặc File nhạc Google Drive (FLAC, WAV, ALAC, MP3, M4A, OGG, OPUS, AC3, DTS + ảnh bìa & lời .lrc)", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                Text("Mẹo: Bật chia sẻ 'Bất kỳ ai có đường liên kết'. App sẽ tự quét cả thư mục con khi có nhạc mới.", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvTextInputBox(uiState.driveInputUrl, onDriveUrlChange, "Dán link Drive (https://drive.google.com/drive/folders/...) hoặc ID", ImeAction.Done, { keyboardController?.hide(); onAddDriveLink() }, Modifier.weight(1.4f))
                    TvTextInputBox(uiState.driveInputTitle, onDriveTitleChange, "Tên gợi nhớ (tùy chọn)", ImeAction.Done, { keyboardController?.hide(); onAddDriveLink() }, Modifier.weight(0.6f))
                    Button(onClick = { keyboardController?.hide(); onAddDriveLink() }, enabled = !uiState.isSyncingDrive, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (uiState.isSyncingDrive) "Đang tải..." else "Thêm")
                    }
                    IconButton(onClick = onRefreshDrive, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
                        Icon(Icons.Rounded.Refresh, "Đồng bộ lại")
                    }
                    IconButton(onClick = { showApiKeyPanel = !showApiKeyPanel }, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = if (uiState.driveApiKey.isNotBlank()) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
                        Icon(Icons.Rounded.Key, "Drive API Key")
                    }
                }
                if (showApiKeyPanel) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvTextInputBox(apiKeyDraft, { apiKeyDraft = it }, "Google Drive API Key (tùy chọn, dùng khi thư mục >100 bài)", ImeAction.Done, { keyboardController?.hide(); onSaveDriveApiKey(apiKeyDraft) }, Modifier.weight(1f))
                        Button(onClick = { keyboardController?.hide(); onSaveDriveApiKey(apiKeyDraft) }, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) { Text("Lưu Key") }
                    }
                }
                uiState.driveStatusMessage?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium, color = TvColors.Primary) }
            }
        }
        if (uiState.driveEntries.isNotEmpty()) {
            item(key = "drive_saved_sources") {
                LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uiState.driveEntries, key = { it.id }) { entry ->
                        Row(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(TvColors.SurfaceVariant).padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${entry.title} (${entry.trackCount} bài)", style = MaterialTheme.typography.labelLarge, color = TvColors.TextPrimary)
                            IconButton(onClick = { onRemoveDriveEntry(entry.id) }, modifier = Modifier.size(30.dp), colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextSecondary, focusedContainerColor = TvColors.Error, focusedContentColor = TvColors.OnError)) {
                                Icon(Icons.Rounded.Delete, "Xóa nguồn", Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
        if (uiState.driveTracks.isEmpty()) {
            item(key = "drive_empty") { TvEmptyState("Kho Google Drive đang trống", "Hãy dán link thư mục hoặc link bài hát Google Drive ở ô phía trên để phát ngay.", Modifier.height(200.dp)) }
        } else {
            itemsIndexed(items = uiState.driveTracks, key = { _, track -> "gdrive_${track.id}" }, contentType = { _, _ -> "track_list_item" }) { index, track ->
                TvTrackListItem(track, { onTrackClick(track, uiState.driveTracks) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = track.id == currentPlayingTrackId, isFavorite = track.id in favoriteIds, onToggleFavorite = { onToggleFavorite(track) })
            }
        }
    }
}

@Composable
private fun TvTextInputBox(value: String, onValueChange: (String) -> Unit, placeholder: String, imeAction: ImeAction, onImeDone: () -> Unit, modifier: Modifier = Modifier) {
    var isFocused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier.height(48.dp).background(TvColors.Background, RoundedCornerShape(8.dp))
            .border(BorderStroke(if (isFocused) 2.dp else 1.dp, if (isFocused) TvColors.Primary else TvColors.BorderMuted), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        BasicTextField(
            value = value, onValueChange = onValueChange, singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TvColors.TextPrimary),
            cursorBrush = SolidColor(TvColors.Primary),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(onDone = { onImeDone() }),
            modifier = Modifier.fillMaxWidth().onFocusChanged { isFocused = it.isFocused }
        )
    }
}

@Composable
private fun TrackLibraryList(tracks: List<Track>, currentPlayingTrackId: String?, favoriteIds: Set<String>, onTrackClick: (Track, List<Track>) -> Unit, onToggleFavorite: (Track) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(items = tracks, key = { _, track -> track.id }, contentType = { _, _ -> "track_list_item" }) { index, track ->
            TvTrackListItem(track, { onTrackClick(track, tracks) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = track.id == currentPlayingTrackId, isFavorite = track.id in favoriteIds, onToggleFavorite = { onToggleFavorite(track) })
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun LibraryScreenPreview() {
    val folders = listOf(
        DriveFolderSummary("Nhạc Trịnh Lossless", "Nhạc Trịnh Lossless", 32, null, "FLAC • WAV"),
        DriveFolderSummary("Bolero & Quê Hương", "Bolero & Quê Hương", 48, null, "FLAC • MP3"),
        DriveFolderSummary("Lofi & Chill", "Lofi & Chill", 24, null, "M4A • OPUS"),
        DriveFolderSummary("Nhạc Không Lời", "Nhạc Không Lời", 18, null, "WAV • FLAC")
    )
    val sampleTracks = listOf(Track("gdrive_1", "1", "Diễm Xưa (24-bit Master)", "Nhạc Trịnh • 62.4 MB", "Nhạc Trịnh", null, "https://example.com/1.flac", 270_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC"))
    TvMusicTheme {
        LibraryScreen(LibraryUiState(LibraryTab.FOLDERS, folders, driveEntries = listOf(DriveEntry("e1", "folder1", "Kho Tổng", true, "", 122)), driveTracks = sampleTracks), PlaybackState(currentTrack = sampleTracks.first()), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})
    }
}
