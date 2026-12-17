package com.example.tvmusic.ui.screens.home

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.SectionRow
import com.example.tvmusic.ui.components.TvArtworkImage
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvAmbientBackgroundBrush
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun HomeRoute(
    onOpenNowPlaying: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    onOpenFolder: (String) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        playbackState = playbackState,
        onSelectSectionFilter = viewModel::selectSectionFilter,
        onSyncNow = viewModel::syncNow,
        onToggleAutoSync = viewModel::toggleAutoSync,
        onTrackClick = { track, queue ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) onOpenNowPlaying()
            else viewModel.playTrack(track, queue)
        },
        onOpenFolder = onOpenFolder,
        onOpenNowPlaying = onOpenNowPlaying,
        onOpenGoogleDrive = onOpenGoogleDrive
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    playbackState: PlaybackState,
    onSelectSectionFilter: (String?) -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstContentFocusRequester = remember { FocusRequester() }
    val emptyDriveFocusRequester = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.visibleSections.isNotEmpty()) {
        if (uiState.visibleSections.isNotEmpty() && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            runCatching { firstContentFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(uiState.allSections.isEmpty(), uiState.isSyncing) {
        if (uiState.allSections.isEmpty() && !uiState.isSyncing) {
            runCatching { emptyDriveFocusRequester.requestFocus() }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(TvAmbientBackgroundBrush)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = TvOverscan.Vertical),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            item(key = "home_header", contentType = "header") {
                HomeHeader(uiState, playbackState, onSelectSectionFilter, onSyncNow, onToggleAutoSync, onOpenNowPlaying, onOpenGoogleDrive)
            }

            if (uiState.allSections.isEmpty()) {
                item(key = "home_drive_onboarding") {
                    DriveOnboardingCard(uiState.isSyncing, emptyDriveFocusRequester, onOpenGoogleDrive)
                }
            } else {
                val heroTrack = uiState.featuredTrack
                val heroQueue = uiState.visibleSections.firstOrNull()?.tracks.orEmpty()
                if (heroTrack != null) {
                    item(key = "home_hero_spotlight", contentType = "hero") {
                        HeroSpotlightCard(
                            track = heroTrack,
                            isPlayingNow = heroTrack.id == playbackState.currentTrack?.id,
                            embeddedArtwork = if (heroTrack.id == playbackState.currentTrack?.id) playbackState.embeddedArtwork else null,
                            onPlayClick = { onTrackClick(heroTrack, heroQueue) },
                            onOpenFolderClick = { onOpenFolder(heroTrack.album.ifBlank { "__ALL__" }) }
                        )
                    }
                }
                itemsIndexed(
                    items = uiState.visibleSections,
                    key = { _, section -> section.id },
                    contentType = { _, _ -> "section_row" }
                ) { index, section ->
                    SectionRow(
                        section = section,
                        currentPlayingTrackId = playbackState.currentTrack?.id,
                        onTrackClick = onTrackClick,
                        firstItemFocusRequester = if (index == 0) firstContentFocusRequester else null
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    uiState: HomeUiState,
    playbackState: PlaybackState,
    onSelectSectionFilter: (String?) -> Unit,
    onSyncNow: () -> Unit,
    onToggleAutoSync: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenGoogleDrive: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Text(text = "TV MUSIC", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(TvColors.Surface)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = if (uiState.isSyncing) "● Đang đồng bộ Drive..." else "● Google Drive",
                        style = MaterialTheme.typography.labelLarge,
                        color = TvColors.Primary
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onToggleAutoSync,
                    colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (uiState.autoSyncEnabled) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                ) {
                    Icon(Icons.Rounded.Sync, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.autoSyncEnabled) "Tự đồng bộ: Bật" else "Tự đồng bộ: Tắt", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onOpenGoogleDrive,
                    colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                ) {
                    Icon(Icons.Rounded.AddToDrive, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quản lý Drive", style = MaterialTheme.typography.labelLarge)
                }
                playbackState.currentTrack?.let { current ->
                    Button(
                        onClick = onOpenNowPlaying,
                        colors = ButtonDefaults.colors(containerColor = TvColors.PrimaryContainer, contentColor = TvColors.OnPrimaryContainer, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                    ) {
                        Icon(Icons.Rounded.GraphicEq, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(current.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(140.dp))
                    }
                }
                IconButton(
                    onClick = onSyncNow,
                    colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                ) {
                    Icon(Icons.Rounded.Refresh, "Đồng bộ ngay")
                }
            }
        }
        if (uiState.allSections.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth().focusRestorer(),
                contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "filter_all") { TvFilterPill(label = "Tất cả", selected = uiState.selectedSectionId == null, onClick = { onSelectSectionFilter(null) }) }
                items(uiState.allSections, key = { it.id }) { section ->
                    TvFilterPill(label = section.title, selected = uiState.selectedSectionId == section.id, onClick = { onSelectSectionFilter(section.id) })
                }
            }
        }
    }
}

@Composable
private fun HeroSpotlightCard(
    track: Track,
    isPlayingNow: Boolean,
    embeddedArtwork: ByteArray?,
    onPlayClick: () -> Unit,
    onOpenFolderClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TvOverscan.Horizontal)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(TvColors.SurfaceVariant, TvColors.Surface)))
            .border(BorderStroke(1.dp, TvColors.BorderMuted), shape)
            .padding(22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        TvArtworkImage(
            artworkUrl = track.artworkUrl,
            contentDescription = track.title,
            isLive = false,
            modifier = Modifier.size(144.dp),
            cornerRadius = 14.dp,
            targetSizePx = 320,
            source = track.source,
            bottomRightLabel = track.formatLabel,
            embeddedArtwork = embeddedArtwork
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "TIẾP TỤC NGHE • ${track.album.ifBlank { "GOOGLE DRIVE" }.uppercase()}",
                style = MaterialTheme.typography.labelLarge,
                color = TvColors.Primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = track.title, style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = track.artist, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = onPlayClick,
                    colors = ButtonDefaults.colors(containerColor = TvColors.FocusWhite, contentColor = TvColors.FocusContentDark, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPlayingNow) "Đang phát" else "Phát Ngay", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onOpenFolderClick,
                    colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)
                ) {
                    Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Xem Thư mục", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun DriveOnboardingCard(isSyncing: Boolean, focusRequester: FocusRequester, onOpenGoogleDrive: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal)
            .clip(RoundedCornerShape(18.dp)).background(TvColors.Surface).border(BorderStroke(1.dp, TvColors.BorderMuted), RoundedCornerShape(18.dp)).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(Icons.Rounded.AddToDrive, null, tint = TvColors.Primary, modifier = Modifier.size(56.dp))
        Text(
            text = if (isSyncing) "Đang đồng bộ kho nhạc Google Drive..." else "Chưa có thư mục nhạc Google Drive",
            style = MaterialTheme.typography.headlineMedium,
            color = TvColors.TextPrimary
        )
        Text(
            text = "Dán link thư mục Google Drive (MP3, FLAC, WAV, ALAC, M4A, OGG, OPUS, AC3, DTS) kèm ảnh bìa & lời .lrc. App tự quét thêm bài mới mỗi lần mở.",
            style = MaterialTheme.typography.bodyLarge,
            color = TvColors.TextSecondary
        )
        Button(
            onClick = onOpenGoogleDrive,
            modifier = Modifier.focusRequester(focusRequester),
            colors = ButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)
        ) {
            Icon(Icons.Rounded.AddToDrive, null)
            Spacer(Modifier.width(8.dp))
            Text("Thêm thư mục Google Drive ngay", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val gdriveTracks = (1..4).map { i ->
        Track("gdrive_$i", "$i", if (i == 1) "Diễm Xưa (Master 24-bit)" else "Nhạc Trịnh #$i", "Nhạc Trịnh • FLAC • 42 MB", "Nhạc Trịnh", null, "https://example.com/$i.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    }
    val previewState = HomeUiState(allSections = listOf(HomeSection("nhac_trinh", "Nhạc Trịnh", "4 bài hát • Google Drive", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, gdriveTracks)))
    TvMusicTheme { HomeScreen(previewState, PlaybackState(currentTrack = gdriveTracks.first(), isPlaying = true), {}, {}, {}, { _, _ -> }, {}, {}, {}) }
}
