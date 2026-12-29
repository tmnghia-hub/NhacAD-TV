package com.example.tvmusic.ui.screens.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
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
import com.example.tvmusic.updater.UpdateUiState
import java.io.File
import java.util.Calendar
import java.util.Locale

@Composable
fun HomeRoute(
    onOpenNowPlaying: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onOpenFolder: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState, playbackState = playbackState,
        onSelectSectionFilter = viewModel::selectSectionFilter, onSyncNow = viewModel::syncNow,
        onToggleAutoSync = viewModel::toggleAutoSync,
        onTrackClick = { track, queue ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) onOpenNowPlaying()
            else viewModel.playTrack(track, queue)
        },
        onOpenFolder = onOpenFolder, onOpenNowPlaying = onOpenNowPlaying, onOpenGoogleDrive = onOpenGoogleDrive,
        updateState = updateState, onCheckUpdate = viewModel::checkForUpdate,
        onDownloadUpdate = viewModel::downloadAndInstallUpdate, onInstallUpdate = viewModel::installReadyUpdate,
        onDismissUpdate = viewModel::dismissUpdateBanner
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState, playbackState: PlaybackState,
    onSelectSectionFilter: (String?) -> Unit, onSyncNow: () -> Unit, onToggleAutoSync: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit, onOpenFolder: (String) -> Unit,
    onOpenNowPlaying: () -> Unit, onOpenGoogleDrive: () -> Unit,
    updateState: UpdateUiState = UpdateUiState.Idle, onCheckUpdate: () -> Unit = {},
    onDownloadUpdate: (String, String) -> Unit = { _, _ -> }, onInstallUpdate: (File, String) -> Unit = { _, _ -> },
    onDismissUpdate: () -> Unit = {}, modifier: Modifier = Modifier
) {
    val firstContentFocusRequester = remember { FocusRequester() }
    val emptyDriveFocusRequester = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    val folderSections = remember(uiState.allSections) { uiState.allSections.filter { it.id.startsWith("folder_") } }
    val quickPicks = remember(uiState.allSections) {
        val recent = uiState.allSections.firstOrNull { it.id == "recent_played" }?.tracks.orEmpty()
        (recent.ifEmpty { uiState.allSections.firstOrNull()?.tracks.orEmpty() }).take(6)
    }

    LaunchedEffect(uiState.visibleSections.isNotEmpty()) {
        if (uiState.visibleSections.isNotEmpty() && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            runCatching { firstContentFocusRequester.requestFocus() }
        }
    }
    LaunchedEffect(uiState.allSections.isEmpty(), uiState.isSyncing) {
        if (uiState.allSections.isEmpty() && !uiState.isSyncing) runCatching { emptyDriveFocusRequester.requestFocus() }
    }

    Box(modifier = modifier.fillMaxSize().background(TvAmbientBackgroundBrush)) {
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = TvOverscan.Vertical), verticalArrangement = Arrangement.spacedBy(22.dp)) {
            item(key = "home_header", contentType = "header") {
                HomeHeader(uiState, playbackState, onSelectSectionFilter, onSyncNow, onToggleAutoSync, onCheckUpdate, onOpenNowPlaying, onOpenGoogleDrive)
            }
            if (updateState != UpdateUiState.Idle) {
                item(key = "in_app_update_banner", contentType = "update_banner") {
                    InAppUpdateBanner(updateState, onDownloadUpdate, onInstallUpdate, onCheckUpdate, onDismissUpdate)
                }
            }
            if (uiState.allSections.isEmpty()) {
                item(key = "home_drive_onboarding") { DriveOnboardingCard(uiState.isSyncing, emptyDriveFocusRequester, onOpenGoogleDrive) }
            } else {
                if (uiState.selectedSectionId == null && quickPicks.isNotEmpty()) {
                    item(key = "home_quick_grid", contentType = "quick_grid") {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            quickPicks.chunked(3).forEachIndexed { rowIdx, rowTracks ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    rowTracks.forEachIndexed { colIdx, track ->
                                        val isPlaying = track.id == playbackState.currentTrack?.id
                                        Surface(
                                            onClick = { onTrackClick(track, quickPicks) },
                                            modifier = Modifier.weight(1f).height(56.dp).then(if (rowIdx == 0 && colIdx == 0) Modifier.focusRequester(firstContentFocusRequester) else Modifier),
                                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                                            colors = ClickableSurfaceDefaults.colors(
                                                containerColor = if (isPlaying) Color(0xFF2F2A1C) else TvColors.SurfaceVariant,
                                                contentColor = TvColors.TextPrimary, focusedContainerColor = Color(0xFF363636), focusedContentColor = TvColors.FocusWhite
                                            ),
                                            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.01f),
                                            border = ClickableSurfaceDefaults.border(focusedBorder = Border(BorderStroke(2.dp, TvColors.FocusWhite), shape = RoundedCornerShape(8.dp)))
                                        ) {
                                            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                                TvArtworkImage(track.artworkUrl, track.title, false, Modifier.size(56.dp), 0.dp, 120, embeddedArtwork = if (isPlaying) playbackState.embeddedArtwork else null, toneKey = track.album)
                                                Text(track.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = if (isPlaying) TvColors.Primary else TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
                                                if (isPlaying) Icon(Icons.Rounded.GraphicEq, null, tint = TvColors.Primary, modifier = Modifier.padding(end = 12.dp).size(18.dp))
                                            }
                                        }
                                    }
                                    repeat(3 - rowTracks.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                }

                val heroTrack = uiState.featuredTrack
                val heroQueue = uiState.visibleSections.firstOrNull()?.tracks.orEmpty()
                if (heroTrack != null) {
                    item(key = "home_hero_spotlight", contentType = "hero") {
                        HeroSpotlightCard(heroTrack, heroTrack.id == playbackState.currentTrack?.id, if (heroTrack.id == playbackState.currentTrack?.id) playbackState.embeddedArtwork else null, { onTrackClick(heroTrack, heroQueue) }, { onOpenFolder(heroTrack.album.ifBlank { "__ALL__" }) })
                    }
                }

                if (uiState.selectedSectionId == null && folderSections.isNotEmpty()) {
                    item(key = "home_album_shelf", contentType = "album_shelf") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Album & Thư mục của bạn", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary, modifier = Modifier.padding(horizontal = TvOverscan.Horizontal))
                            Spacer(Modifier.height(12.dp))
                            LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                items(folderSections, key = { "tv_alb_${it.id}" }) { folderSec ->
                                    val cover = folderSec.tracks.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
                                    val shape = RoundedCornerShape(10.dp)
                                    Card(
                                        onClick = { onOpenFolder(folderSec.title) }, modifier = Modifier.width(164.dp), shape = CardDefaults.shape(shape),
                                        colors = CardDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.SurfaceVariant, focusedContentColor = TvColors.FocusWhite),
                                        scale = CardDefaults.scale(focusedScale = 1.02f), border = CardDefaults.border(focusedBorder = Border(BorderStroke(2.5.dp, TvColors.FocusWhite), shape = shape))
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            TvArtworkImage(cover, folderSec.title, false, Modifier.fillMaxWidth().aspectRatio(1f), 8.dp, 220, bottomRightLabel = "${folderSec.tracks.size} BÀI")
                                            Spacer(Modifier.height(10.dp))
                                            Text(folderSec.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Album • ${folderSec.tracks.size} bài", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                itemsIndexed(items = uiState.visibleSections, key = { _, section -> section.id }, contentType = { _, _ -> "section_row" }) { index, section ->
                    SectionRow(section, playbackState.currentTrack?.id, onTrackClick, firstItemFocusRequester = if (index == 0 && quickPicks.isEmpty()) firstContentFocusRequester else null)
                }
            }
        }
    }
}

@Composable
private fun InAppUpdateBanner(state: UpdateUiState, onDownload: (String, String) -> Unit, onInstall: (File, String) -> Unit, onRetryCheck: () -> Unit, onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal).clip(shape).background(TvColors.PrimaryContainer).border(BorderStroke(1.5.dp, TvColors.Primary), shape).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Rounded.SystemUpdate, null, tint = TvColors.Primary, modifier = Modifier.size(26.dp))
        Column(modifier = Modifier.weight(1f)) {
            when (state) {
                UpdateUiState.Checking -> Text("Đang kiểm tra bản cập nhật mới từ GitHub...", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                is UpdateUiState.UpToDate -> Text("Ứng dụng đang ở phiên bản mới nhất (${state.currentVersion}).", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                is UpdateUiState.Available -> {
                    val sizeMb = if (state.sizeBytes > 0L) String.format(Locale.US, " • %.1f MB", state.sizeBytes / (1024.0 * 1024.0)) else ""
                    Text("Đã có bản cập nhật mới ${state.versionName}$sizeMb", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                    if (state.releaseNotes.isNotBlank()) Text(state.releaseNotes, style = MaterialTheme.typography.bodyMedium, color = TvColors.OnPrimaryContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                is UpdateUiState.Downloading -> {
                    Text("Đang tải bản cập nhật ${state.versionName}: ${state.progressPercent}%", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(TvColors.Surface)) {
                        Box(modifier = Modifier.fillMaxWidth((state.progressPercent / 100f).coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(TvColors.Primary))
                    }
                }
                is UpdateUiState.PermissionRequired -> Text("Hãy bật 'Cho phép từ nguồn này' trong Cài đặt TV rồi bấm Cài đặt ngay.", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                is UpdateUiState.ReadyToInstall -> Text("Đã tải xong ${state.versionName} • Sẵn sàng cài đặt!", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                is UpdateUiState.Error -> Text(state.message, style = MaterialTheme.typography.bodyLarge, color = TvColors.Error)
                UpdateUiState.Idle -> Unit
            }
        }
        when (state) {
            is UpdateUiState.Available -> Button(onClick = { onDownload(state.versionName, state.apkUrl) }, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Tải & Cài đặt")
            }
            is UpdateUiState.PermissionRequired -> Button(onClick = { onInstall(state.apkFile, state.versionName) }, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Text("Cài đặt ngay") }
            is UpdateUiState.ReadyToInstall -> Button(onClick = { onInstall(state.apkFile, state.versionName) }, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Text("Cài đặt ngay") }
            is UpdateUiState.Error -> Button(onClick = onRetryCheck, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) { Text("Thử lại") }
            else -> Unit
        }
        if (state !is UpdateUiState.Downloading) {
            IconButton(onClick = onDismiss, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Close, "Ẩn") }
        }
    }
}

@Composable
private fun HomeHeader(
    uiState: HomeUiState, playbackState: PlaybackState, onSelectSectionFilter: (String?) -> Unit,
    onSyncNow: () -> Unit, onToggleAutoSync: () -> Unit, onCheckUpdate: () -> Unit,
    onOpenNowPlaying: () -> Unit, onOpenGoogleDrive: () -> Unit
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Chào buổi sáng"; in 12..17 -> "Chào buổi chiều"; else -> "Chào buổi tối"
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(modifier = Modifier.clip(RoundedCornerShape(50)).background(TvColors.SurfaceVariant).padding(horizontal = 12.dp, vertical = 5.dp)) {
                    Text(if (uiState.isSyncing) "● Sync..." else "● Drive", style = MaterialTheme.typography.labelMedium, color = TvColors.Primary, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onToggleAutoSync, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (uiState.autoSyncEnabled) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text(if (uiState.autoSyncEnabled) "Sync: Bật" else "Sync: Tắt", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                Button(onClick = onOpenGoogleDrive, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Icon(Icons.Rounded.AddToDrive, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("Drive", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
                playbackState.currentTrack?.let { current ->
                    Button(onClick = onOpenNowPlaying, colors = ButtonDefaults.colors(containerColor = TvColors.PrimaryContainer, contentColor = TvColors.Primary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
                        Icon(Icons.Rounded.GraphicEq, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                        Text(current.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(96.dp))
                    }
                }
                IconButton(onClick = onSyncNow, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Refresh, "Đồng bộ ngay") }
                IconButton(onClick = onCheckUpdate, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.Primary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SystemUpdate, "Kiểm tra cập nhật app") }
            }
        }
        if (uiState.allSections.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item(key = "filter_all") { TvFilterPill("Tất cả", uiState.selectedSectionId == null, { onSelectSectionFilter(null) }) }
                items(uiState.allSections, key = { it.id }) { section -> TvFilterPill(section.title, uiState.selectedSectionId == section.id, { onSelectSectionFilter(section.id) }) }
            }
        }
    }
}

@Composable
private fun HeroSpotlightCard(track: Track, isPlayingNow: Boolean, embeddedArtwork: ByteArray?, onPlayClick: () -> Unit, onOpenFolderClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal).clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFF332C1C), TvColors.Surface))).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        TvArtworkImage(track.artworkUrl, track.title, false, Modifier.size(116.dp), 10.dp, 240, source = track.source, bottomRightLabel = track.formatLabel, embeddedArtwork = embeddedArtwork, toneKey = track.album)
        Column(modifier = Modifier.weight(1f)) {
            Text("TIẾP TỤC NGHE • ${track.album.ifBlank { "GOOGLE DRIVE" }.uppercase()}", style = MaterialTheme.typography.labelLarge, color = TvColors.Primary)
            Spacer(modifier = Modifier.height(6.dp))
            Text(track.title, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(track.artist, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = onPlayClick, colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp)); Spacer(Modifier.width(6.dp))
                    Text(if (isPlayingNow) "Đang phát" else "Phát Ngay", style = MaterialTheme.typography.labelLarge)
                }
                Button(onClick = onOpenFolderClick, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                    Text("Xem Album", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DriveOnboardingCard(isSyncing: Boolean, focusRequester: FocusRequester, onOpenGoogleDrive: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal).clip(RoundedCornerShape(16.dp)).background(TvColors.Surface).border(BorderStroke(1.dp, TvColors.BorderMuted), RoundedCornerShape(16.dp)).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Rounded.AddToDrive, null, tint = TvColors.Primary, modifier = Modifier.size(56.dp))
        Text(if (isSyncing) "Đang đồng bộ kho nhạc Google Drive..." else "Chưa có thư mục nhạc Google Drive", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
        Text("Dán link thư mục Google Drive (MP3, FLAC, WAV, ALAC, M4A, OGG, OPUS, AC3, DTS) kèm ảnh bìa & lời .lrc.", style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary)
        Button(onClick = onOpenGoogleDrive, modifier = Modifier.focusRequester(focusRequester), colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(Icons.Rounded.AddToDrive, null); Spacer(Modifier.width(8.dp)); Text("Thêm thư mục Google Drive ngay", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val gdriveTracks = (1..4).map { i -> Track("gdrive_$i", "$i", "Diễm Xưa #$i", "Nhạc Trịnh • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC") }
    TvMusicTheme { HomeScreen(HomeUiState(allSections = listOf(HomeSection("folder_1", "Nhạc Trịnh", "4 bài", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, gdriveTracks))), PlaybackState(currentTrack = gdriveTracks.first(), isPlaying = true), {}, {}, {}, { _, _ -> }, {}, {}, {}) }
}
