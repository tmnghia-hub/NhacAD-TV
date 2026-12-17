package com.example.tvmusic.ui.mobile.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.mobile.components.MobileArtworkImage
import com.example.tvmusic.ui.mobile.components.MobileTrackCard
import com.example.tvmusic.ui.mobile.components.MobileUpdateBanner
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.home.HomeUiState
import com.example.tvmusic.ui.screens.home.HomeViewModel
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.updater.UpdateUiState
import java.io.File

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
        uiState = uiState,
        playbackState = playbackState,
        updateState = updateState,
        onSelectSectionFilter = viewModel::selectSectionFilter,
        onSyncNow = viewModel::syncNow,
        onCheckUpdate = viewModel::checkForUpdate,
        onDownloadUpdate = viewModel::downloadAndInstallUpdate,
        onInstallUpdate = viewModel::installReadyUpdate,
        onDismissUpdate = viewModel::dismissUpdateBanner,
        onTrackClick = { track, queue ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) onOpenNowPlaying()
            else viewModel.playTrack(track, queue)
        },
        onOpenFolder = onOpenFolder,
        onOpenGoogleDrive = onOpenGoogleDrive
    )
}

@Composable
fun MobileHomeScreen(
    uiState: HomeUiState,
    playbackState: PlaybackState,
    updateState: UpdateUiState,
    onSelectSectionFilter: (String?) -> Unit,
    onSyncNow: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: (String, String) -> Unit,
    onInstallUpdate: (File, String) -> Unit,
    onDismissUpdate: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenGoogleDrive: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "m_header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("TV MUSIC", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
                    Text(
                        text = if (uiState.isSyncing) "Đang đồng bộ Google Drive..." else "Kho nhạc Google Drive",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvColors.Primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenGoogleDrive) {
                        Icon(Icons.Rounded.AddToDrive, "Quản lý Drive", tint = TvColors.TextPrimary)
                    }
                    IconButton(onClick = onSyncNow) {
                        Icon(Icons.Rounded.Refresh, "Đồng bộ ngay", tint = TvColors.TextPrimary)
                    }
                    IconButton(onClick = onCheckUpdate) {
                        Icon(Icons.Rounded.SystemUpdate, "Kiểm tra cập nhật", tint = TvColors.Secondary)
                    }
                }
            }
        }

        if (updateState != UpdateUiState.Idle) {
            item(key = "m_update_banner") {
                MobileUpdateBanner(
                    state = updateState,
                    onDownload = onDownloadUpdate,
                    onInstall = onInstallUpdate,
                    onRetryCheck = onCheckUpdate,
                    onDismiss = onDismissUpdate,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        if (uiState.allSections.isEmpty()) {
            item(key = "m_onboarding") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(TvColors.Surface)
                        .border(BorderStroke(1.dp, TvColors.BorderMuted), RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.AddToDrive, null, tint = TvColors.Primary, modifier = Modifier.size(48.dp))
                    Text("Chưa có thư mục Google Drive", style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary)
                    Text(
                        "Dán link thư mục Google Drive (FLAC, WAV, ALAC, MP3, M4A, OGG, OPUS) kèm ảnh bìa & lời .lrc để phát ngay.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvColors.TextSecondary
                    )
                    Button(
                        onClick = onOpenGoogleDrive,
                        colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)
                    ) {
                        Text("Thêm thư mục Google Drive")
                    }
                }
            }
        } else {
            item(key = "m_filter_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "all") {
                        FilterChip(
                            selected = uiState.selectedSectionId == null,
                            onClick = { onSelectSectionFilter(null) },
                            label = { Text("Tất cả") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TvColors.Primary,
                                selectedLabelColor = TvColors.OnPrimary,
                                containerColor = TvColors.Surface,
                                labelColor = TvColors.TextPrimary
                            )
                        )
                    }
                    items(uiState.allSections, key = { it.id }) { section ->
                        FilterChip(
                            selected = uiState.selectedSectionId == section.id,
                            onClick = { onSelectSectionFilter(section.id) },
                            label = { Text(section.title) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TvColors.Primary,
                                selectedLabelColor = TvColors.OnPrimary,
                                containerColor = TvColors.Surface,
                                labelColor = TvColors.TextPrimary
                            )
                        )
                    }
                }
            }

            val heroTrack = uiState.featuredTrack
            val heroQueue = uiState.visibleSections.firstOrNull()?.tracks.orEmpty()
            if (heroTrack != null) {
                item(key = "m_hero") {
                    MobileHeroCard(
                        track = heroTrack,
                        isPlayingNow = heroTrack.id == playbackState.currentTrack?.id,
                        embeddedArtwork = if (heroTrack.id == playbackState.currentTrack?.id) playbackState.embeddedArtwork else null,
                        onPlay = { onTrackClick(heroTrack, heroQueue) },
                        onOpenFolder = { onOpenFolder(heroTrack.album.ifBlank { "__ALL__" }) }
                    )
                }
            }

            items(uiState.visibleSections, key = { it.id }) { section ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(section.title, style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            section.subtitle?.let {
                                Text(it, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(section.tracks, key = { "${section.id}_${it.id}" }) { track ->
                            MobileTrackCard(
                                track = track,
                                isPlayingNow = track.id == playbackState.currentTrack?.id,
                                onClick = { onTrackClick(track, section.tracks) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileHeroCard(
    track: Track,
    isPlayingNow: Boolean,
    embeddedArtwork: ByteArray?,
    onPlay: () -> Unit,
    onOpenFolder: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(TvColors.SurfaceVariant, TvColors.Surface)))
            .border(BorderStroke(1.dp, TvColors.BorderMuted), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            MobileArtworkImage(
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.size(84.dp),
                cornerRadius = 12.dp,
                targetSizePx = 220,
                badgeLabel = track.formatLabel,
                embeddedArtwork = embeddedArtwork
            )
            Column(modifier = Modifier.weight(1f)) {
                Text("TIẾP TỤC NGHE", style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
                Spacer(Modifier.height(2.dp))
                Text(track.title, style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onPlay,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)
            ) {
                Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isPlayingNow) "Đang phát" else "Phát Ngay")
            }
            OutlinedButton(
                onClick = onOpenFolder,
                modifier = Modifier.weight(1f),
                border = BorderStroke(1.dp, TvColors.BorderMuted)
            ) {
                Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp), tint = TvColors.TextPrimary)
                Spacer(Modifier.width(4.dp))
                Text("Xem Thư mục", color = TvColors.TextPrimary)
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileHomeScreenPreview() {
    val tracks = (1..4).map { Track("g_$it", "$it", "Diễm Xưa #$it", "Nhạc Trịnh • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC") }
    val state = HomeUiState(allSections = listOf(HomeSection("trinh", "Nhạc Trịnh", "4 bài • Google Drive", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, tracks)))
    MobileMusicTheme {
        Box(Modifier.background(TvColors.Background)) {
            MobileHomeScreen(state, PlaybackState(currentTrack = tracks.first()), UpdateUiState.Idle, {}, {}, {}, { _, _ -> }, { _, _ -> }, {}, { _, _ -> }, {}, {})
        }
    }
}
