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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.DriveEntry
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
fun LibraryRoute(requestedTab: LibraryTab? = null, onRequestedTabConsumed: () -> Unit = {}, viewModel: LibraryViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) { viewModel.selectTab(requestedTab); onRequestedTabConsumed() }
    }
    LibraryScreen(uiState, playbackState, viewModel::selectTab, viewModel::onDriveInputUrlChange, viewModel::onDriveInputTitleChange, viewModel::addGoogleDriveLink, viewModel::refreshGoogleDrive, viewModel::removeDriveEntry, viewModel::saveDriveApiKey, viewModel::selectAlbum, viewModel::playAll, viewModel::playTrack, viewModel::toggleFavorite)
}

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    playbackState: PlaybackState,
    onSelectTab: (LibraryTab) -> Unit,
    onDriveUrlChange: (String) -> Unit,
    onDriveTitleChange: (String) -> Unit,
    onAddDriveLink: () -> Unit,
    onRefreshDrive: () -> Unit,
    onRemoveDriveEntry: (String) -> Unit,
    onSaveDriveApiKey: (String) -> Unit,
    onSelectAlbum: (Album) -> Unit,
    onPlayAll: (List<Track>) -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val firstTabFocusRequester = remember { FocusRequester() }
    val favoriteIds = remember(uiState.favorites) { uiState.favorites.map { it.id }.toSet() }
    LaunchedEffect(Unit) { runCatching { firstTabFocusRequester.requestFocus() } }

    Column(modifier = modifier.fillMaxSize().background(TvColors.Background).padding(vertical = TvOverscan.Vertical)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = "Thư viện & Kho Google Drive", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
            val activeList = when (uiState.selectedTab) {
                LibraryTab.GOOGLE_DRIVE -> uiState.driveTracks
                LibraryTab.FAVORITES -> uiState.favorites
                LibraryTab.RECENT -> uiState.recentTracks
                LibraryTab.ALBUMS -> uiState.selectedAlbumTracks
            }
            if (activeList.isNotEmpty()) {
                Button(onClick = { onPlayAll(activeList) }, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Phát tất cả (${activeList.size})")
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(LibraryTab.entries, key = { _, tab -> tab.name }) { index, tab ->
                TvFilterPill(tab.title, uiState.selectedTab == tab, { onSelectTab(tab) }, if (index == 0) Modifier.focusRequester(firstTabFocusRequester) else Modifier)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Box(modifier = Modifier.weight(1f)) {
            when (uiState.selectedTab) {
                LibraryTab.GOOGLE_DRIVE -> GoogleDriveTabContent(uiState, playbackState.currentTrack?.id, favoriteIds, onDriveUrlChange, onDriveTitleChange, onAddDriveLink, onRefreshDrive, onRemoveDriveEntry, onSaveDriveApiKey, onTrackClick, onToggleFavorite)
                LibraryTab.FAVORITES -> if (uiState.favorites.isEmpty()) TvEmptyState("Chưa có bài hát hoặc đài yêu thích", "Bấm biểu tượng trái tim ở màn hình Đang phát hoặc Tìm kiếm để lưu vào đây.") else TrackLibraryList(uiState.favorites, playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
                LibraryTab.RECENT -> if (uiState.recentTracks.isEmpty()) TvEmptyState("Chưa có lịch sử phát", "Các đài Radio và bài hát bạn vừa nghe sẽ tự động hiển thị tại đây.") else TrackLibraryList(uiState.recentTracks, playbackState.currentTrack?.id, favoriteIds, onTrackClick, onToggleFavorite)
                LibraryTab.ALBUMS -> AlbumsTabContent(uiState, playbackState.currentTrack?.id, favoriteIds, onSelectAlbum, onTrackClick, onToggleFavorite)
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
                Text("Thêm link Thư mục hoặc File nhạc Google Drive (FLAC, WAV, ALAC, MP3, M4A, OGG, OPUS, AC3, DTS...)", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                Text("Mẹo: Bật chia sẻ 'Bất kỳ ai có đường liên kết' trên Drive, rồi dán link (hoặc dùng app Google TV trên điện thoại để dán nhanh).", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvTextInputBox(uiState.driveInputUrl, onDriveUrlChange, "Dán link Drive (https://drive.google.com/drive/folders/...) hoặc ID", ImeAction.Done, { keyboardController?.hide(); onAddDriveLink() }, Modifier.weight(1.4f))
                    TvTextInputBox(uiState.driveInputTitle, onDriveTitleChange, "Tên gợi nhớ (tùy chọn)", ImeAction.Done, { keyboardController?.hide(); onAddDriveLink() }, Modifier.weight(0.6f))
                    Button(onClick = { keyboardController?.hide(); onAddDriveLink() }, enabled = !uiState.isSyncingDrive, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                        Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (uiState.isSyncingDrive) "Đang tải..." else "Thêm")
                    }
                    IconButton(onClick = onRefreshDrive, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                        Icon(Icons.Rounded.Refresh, "Đồng bộ lại")
                    }
                    IconButton(onClick = { showApiKeyPanel = !showApiKeyPanel }, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = if (uiState.driveApiKey.isNotBlank()) TvColors.Secondary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                        Icon(Icons.Rounded.Key, "Drive API Key")
                    }
                }
                if (showApiKeyPanel) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvTextInputBox(apiKeyDraft, { apiKeyDraft = it }, "Google Drive API Key (tùy chọn, dùng khi thư mục >100 bài)", ImeAction.Done, { keyboardController?.hide(); onSaveDriveApiKey(apiKeyDraft) }, Modifier.weight(1f))
                        Button(onClick = { keyboardController?.hide(); onSaveDriveApiKey(apiKeyDraft) }, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Text("Lưu Key") }
                    }
                }
                uiState.driveStatusMessage?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium, color = TvColors.Secondary) }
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
            item(key = "drive_empty") { TvEmptyState("Kho Google Drive đang trống", "Hãy dán link thư mục hoặc link bài hát Google Drive ở ô phía trên để phát ngay.", Modifier.height(220.dp)) }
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
            .border(BorderStroke(if (isFocused) 2.dp else 1.dp, if (isFocused) TvColors.FocusWhite else TvColors.BorderMuted), RoundedCornerShape(8.dp))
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

@Composable
private fun AlbumsTabContent(uiState: LibraryUiState, currentPlayingTrackId: String?, favoriteIds: Set<String>, onSelectAlbum: (Album) -> Unit, onTrackClick: (Track, List<Track>) -> Unit, onToggleFavorite: (Track) -> Unit) {
    when {
        uiState.isLoadingAlbums && uiState.albums.isEmpty() -> TvLoadingState("Đang tải danh sách Album Jamendo...")
        uiState.albums.isEmpty() -> TvEmptyState("Chưa tải được Album Jamendo", "Hãy kiểm tra JAMENDO_CLIENT_ID trong local.properties / GitHub Secrets hoặc kết nối mạng.")
        else -> {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(uiState.albums, key = { it.id }) { album ->
                        val isSelected = uiState.selectedAlbum?.id == album.id
                        val shape = RoundedCornerShape(12.dp)
                        Card(
                            onClick = { onSelectAlbum(album) },
                            modifier = Modifier.width(200.dp),
                            shape = CardDefaults.shape(shape = shape),
                            colors = CardDefaults.colors(containerColor = if (isSelected) TvColors.SurfaceVariant else TvColors.Surface, focusedContainerColor = TvColors.SurfaceVariant),
                            border = CardDefaults.border(
                                border = if (isSelected) Border(border = BorderStroke(2.dp, TvColors.Secondary), shape = shape) else Border.None,
                                focusedBorder = Border(border = BorderStroke(2.5.dp, TvColors.FocusWhite), shape = shape)
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                TvArtworkImage(album.artworkUrl, album.title, false, Modifier.fillMaxWidth().height(112.dp), targetSizePx = 260)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(album.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(album.artist, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                if (uiState.isLoadingAlbums) TvLoadingState("Đang tải bài hát trong album...")
                else TrackLibraryList(uiState.selectedAlbumTracks, currentPlayingTrackId, favoriteIds, onTrackClick, onToggleFavorite)
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun LibraryScreenPreview() {
    val sampleTracks = listOf(Track("gdrive_1", "1", "Diễm Xưa (24-bit Master)", "Kho Drive • 62.4 MB", "Drive", null, "https://example.com/1.flac", 270_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC"))
    TvMusicTheme {
        LibraryScreen(LibraryUiState(LibraryTab.GOOGLE_DRIVE, driveEntries = listOf(DriveEntry("e1", "folder1", "Nhạc Lossless", true, "", 1)), driveTracks = sampleTracks), PlaybackState(currentTrack = sampleTracks.first()), {}, {}, {}, {}, {}, {}, {}, {}, {}, { _, _ -> }, {})
    }
}
