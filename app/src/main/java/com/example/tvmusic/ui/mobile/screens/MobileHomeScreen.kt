package com.example.tvmusic.ui.mobile.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.*
import com.example.tvmusic.ui.mobile.components.*
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.home.HomeUiState
import com.example.tvmusic.ui.screens.home.HomeViewModel
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.updater.UpdateUiState
import java.io.File
import java.util.Calendar

@Composable
fun MobileHomeRoute(
    onOpenNowPlaying: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onOpenFolder: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()

    MobileHomeScreen(
        uiState = uiState, playbackState = playbackState, updateState = updateState,
        onSelectSectionFilter = viewModel::selectSectionFilter, onSyncNow = viewModel::syncNow,
        onCheckUpdate = viewModel::checkForUpdate, onDownloadUpdate = viewModel::downloadAndInstallUpdate,
        onInstallUpdate = viewModel::installReadyUpdate, onDismissUpdate = viewModel::dismissUpdateBanner,
        onTrackClick = { track, queue ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) onOpenNowPlaying()
            else viewModel.playTrack(track, queue)
        },
        onOpenFolder = onOpenFolder, onOpenGoogleDrive = onOpenGoogleDrive
    )
}

@Composable
fun MobileHomeScreen(
    uiState: HomeUiState, playbackState: PlaybackState, updateState: UpdateUiState,
    onSelectSectionFilter: (String?) -> Unit, onSyncNow: () -> Unit, onCheckUpdate: () -> Unit,
    onDownloadUpdate: (String, String) -> Unit, onInstallUpdate: (File, String) -> Unit,
    onDismissUpdate: () -> Unit, onTrackClick: (Track, List<Track>) -> Unit,
    onOpenFolder: (String) -> Unit, onOpenGoogleDrive: () -> Unit, modifier: Modifier = Modifier
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Chào buổi sáng"
            in 12..17 -> "Chào buổi chiều"
            else -> "Chào buổi tối"
        }
    }
    val topGradient = Brush.verticalGradient(listOf(Color(0xFF1F382B), TvColors.Background, TvColors.Background))
    val folderSections = remember(uiState.allSections) { uiState.allSections.filter { it.id.startsWith("folder_") } }
    val quickPicks = remember(uiState.allSections) {
        val recent = uiState.allSections.firstOrNull { it.id == "recent_played" }?.tracks.orEmpty()
        (recent.ifEmpty { uiState.allSections.firstOrNull()?.tracks.orEmpty() }).take(6)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(topGradient),
        contentPadding = PaddingValues(top = 14.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "m_header") {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(greeting, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
                    if (uiState.isSyncing) Text("● Đang đồng bộ kho Drive...", style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenGoogleDrive) { Icon(Icons.Rounded.AddToDrive, "Quản lý Drive", tint = TvColors.TextPrimary) }
                    IconButton(onClick = onSyncNow) { Icon(Icons.Rounded.Refresh, "Đồng bộ ngay", tint = TvColors.TextPrimary) }
                    IconButton(onClick = onCheckUpdate) { Icon(Icons.Rounded.SystemUpdate, "Kiểm tra cập nhật", tint = TvColors.Primary) }
                }
            }
        }

        if (updateState != UpdateUiState.Idle) {
            item(key = "m_update_banner") {
                MobileUpdateBanner(updateState, onDownloadUpdate, onInstallUpdate, onCheckUpdate, onDismissUpdate, Modifier.padding(horizontal = 16.dp))
            }
        }

        if (uiState.allSections.isEmpty()) {
            item(key = "m_onboarding") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(14.dp))
                        .background(TvColors.Surface).border(BorderStroke(1.dp, TvColors.BorderMuted), RoundedCornerShape(14.dp)).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AddToDrive, null, tint = TvColors.Primary, modifier = Modifier.size(48.dp))
                    Text("Chưa có thư mục Google Drive", style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary)
                    Text("Dán link thư mục Google Drive (FLAC, WAV, MP3...) kèm ảnh bìa & lời .lrc để phát ngay.", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
                    Button(onClick = onOpenGoogleDrive, colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)) {
                        Text("Thêm thư mục Google Drive", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            item(key = "m_filter_chips") {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "all") {
                        FilterChip(
                            selected = uiState.selectedSectionId == null, onClick = { onSelectSectionFilter(null) },
                            shape = RoundedCornerShape(50), border = null, label = { Text("Tất cả") },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TvColors.Primary, selectedLabelColor = TvColors.OnPrimary, containerColor = TvColors.SurfaceVariant, labelColor = TvColors.TextPrimary)
                        )
                    }
                    items(uiState.allSections, key = { it.id }) { section ->
                        FilterChip(
                            selected = uiState.selectedSectionId == section.id, onClick = { onSelectSectionFilter(section.id) },
                            shape = RoundedCornerShape(50), border = null, label = { Text(section.title, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TvColors.Primary, selectedLabelColor = TvColors.OnPrimary, containerColor = TvColors.SurfaceVariant, labelColor = TvColors.TextPrimary)
                        )
                    }
                }
            }

            if (uiState.selectedSectionId == null && quickPicks.isNotEmpty()) {
                item(key = "m_quick_grid") {
                    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickPicks.chunked(2).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { track ->
                                    val isPlaying = track.id == playbackState.currentTrack?.id
                                    Row(
                                        modifier = Modifier.weight(1f).height(54.dp).clip(RoundedCornerShape(6.dp))
                                            .background(if (isPlaying) Color(0xFF213829) else TvColors.SurfaceVariant)
                                            .clickable { onTrackClick(track, quickPicks) },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MobileArtworkImage(track.artworkUrl, track.title, Modifier.size(54.dp), 0.dp, 140, embeddedArtwork = if (isPlaying) playbackState.embeddedArtwork else null)
                                        Text(track.title, style = MaterialTheme.typography.labelLarge, color = if (isPlaying) TvColors.Primary else TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                                        if (isPlaying) Icon(Icons.Rounded.GraphicEq, null, tint = TvColors.Primary, modifier = Modifier.padding(end = 8.dp).size(16.dp))
                                    }
                                }
                                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (uiState.selectedSectionId == null && folderSections.isNotEmpty()) {
                item(key = "m_album_shelf") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text("Album & Thư mục của bạn", style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary, modifier = Modifier.padding(horizontal = 16.dp))
                        Spacer(Modifier.height(10.dp))
                        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(folderSections, key = { "alb_${it.id}" }) { folderSec ->
                                val cover = folderSec.tracks.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl
                                Column(modifier = Modifier.width(148.dp).clip(RoundedCornerShape(8.dp)).clickable { onOpenFolder(folderSec.title) }) {
                                    MobileArtworkImage(cover, folderSec.title, Modifier.fillMaxWidth().aspectRatio(1f), 8.dp, 300, "${folderSec.tracks.size} BÀI")
                                    Spacer(Modifier.height(8.dp))
                                    Text(folderSec.title, style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Album • ${folderSec.tracks.size} bài", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            items(uiState.visibleSections, key = { it.id }) { section ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth().clickable(enabled = section.id.startsWith("folder_")) { onOpenFolder(section.title) }.padding(horizontal = 16.dp)) {
                        Text(section.title, style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        section.subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(section.tracks, key = { "${section.id}_${it.id}" }) { track ->
                            MobileTrackCard(track = track, isPlayingNow = track.id == playbackState.currentTrack?.id, onClick = { onTrackClick(track, section.tracks) })
                        }
                    }
                }
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileHomeScreenPreview() {
    val tracks = (1..4).map { Track("g_$it", "$it", "Diễm Xưa #$it", "Nhạc Trịnh • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC") }
    val state = HomeUiState(allSections = listOf(HomeSection("folder_1", "Nhạc Trịnh", "4 bài • Google Drive", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, tracks)))
    MobileMusicTheme { Box(Modifier.background(TvColors.Background)) { MobileHomeScreen(state, PlaybackState(currentTrack = tracks.first()), UpdateUiState.Idle, {}, {}, {}, { _, _ -> }, { _, _ -> }, {}, { _, _ -> }, {}, {}) } }
}
