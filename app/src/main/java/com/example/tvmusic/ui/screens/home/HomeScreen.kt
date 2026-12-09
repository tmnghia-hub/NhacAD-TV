package com.example.tvmusic.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.GraphicEq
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
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.SectionRow
import com.example.tvmusic.ui.components.TvArtworkImage
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvErrorState
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvLoadingState
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun HomeRoute(onOpenNowPlaying: () -> Unit, onOpenGoogleDrive: () -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        playbackState = playbackState,
        onSelectSourceFilter = viewModel::selectSourceFilter,
        onRefresh = { viewModel.loadHome(forceRefresh = true) },
        onTrackClick = { track, queue ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) onOpenNowPlaying()
            else viewModel.playTrack(track, queue)
        },
        onOpenNowPlaying = onOpenNowPlaying,
        onOpenGoogleDrive = onOpenGoogleDrive
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    playbackState: PlaybackState,
    onSelectSourceFilter: (MusicSource?) -> Unit,
    onRefresh: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenGoogleDrive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstContentFocusRequester = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading, uiState.visibleSections.isNotEmpty()) {
        if (!uiState.isLoading && uiState.visibleSections.isNotEmpty() && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            runCatching { firstContentFocusRequester.requestFocus() }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(TvColors.Background)) {
        when {
            uiState.isLoading -> TvLoadingState("Đang tải kênh Radio & Kho nhạc...")
            uiState.errorMessage != null && uiState.allSections.isEmpty() -> TvErrorState(uiState.errorMessage, onRefresh)
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = TvOverscan.Vertical),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    item(key = "home_header", contentType = "header") {
                        HomeHeader(playbackState, uiState.isRefreshing, uiState.selectedSourceFilter, onSelectSourceFilter, onRefresh, onOpenNowPlaying, onOpenGoogleDrive)
                    }
                    val heroTrack = uiState.featuredTrack
                    val heroQueue = uiState.visibleSections.firstOrNull()?.tracks.orEmpty()
                    if (heroTrack != null) {
                        item(key = "youtube_hero_spotlight", contentType = "hero") {
                            YouTubeHeroBanner(heroTrack, heroTrack.id == playbackState.currentTrack?.id) { onTrackClick(heroTrack, heroQueue) }
                        }
                    }
                    if (uiState.visibleSections.isEmpty()) {
                        item(key = "home_filter_empty") {
                            TvEmptyState(
                                title = if (uiState.selectedSourceFilter == MusicSource.GOOGLE_DRIVE) "Bạn chưa thêm kho nhạc Google Drive" else "Chưa có nội dung cho nguồn này",
                                subtitle = if (uiState.selectedSourceFilter == MusicSource.GOOGLE_DRIVE) "Bấm nút 'Kho Google Drive' ở góc trên để dán link thư mục hoặc file nhạc (MP3, FLAC, WAV, ALAC...)." else "Thử chọn nguồn khác hoặc bấm Làm mới.",
                                modifier = Modifier.height(260.dp)
                            )
                        }
                    } else {
                        itemsIndexed(items = uiState.visibleSections, key = { _, section -> section.id }, contentType = { _, _ -> "section_row" }) { index, section ->
                            SectionRow(section, playbackState.currentTrack?.id, onTrackClick, firstItemFocusRequester = if (index == 0) firstContentFocusRequester else null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    playbackState: PlaybackState,
    isRefreshing: Boolean,
    selectedSource: MusicSource?,
    onSelectSourceFilter: (MusicSource?) -> Unit,
    onRefresh: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenGoogleDrive: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Text(text = "TV Music", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
                if (isRefreshing) Text(text = "• Đang cập nhật...", style = MaterialTheme.typography.labelLarge, color = TvColors.Secondary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onOpenGoogleDrive, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.Secondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Icon(Icons.Rounded.AddToDrive, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kho Google Drive", style = MaterialTheme.typography.labelLarge)
                }
                playbackState.currentTrack?.let { current ->
                    Button(onClick = onOpenNowPlaying, colors = ButtonDefaults.colors(containerColor = TvColors.PrimaryContainer, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
                        Icon(Icons.Rounded.GraphicEq, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(current.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(150.dp))
                    }
                }
                IconButton(onClick = onRefresh, colors = IconButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                    Icon(Icons.Rounded.Refresh, "Làm mới")
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        LazyRow(modifier = Modifier.fillMaxWidth().focusRestorer(), contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            item(key = "filter_all") { TvFilterPill("Tất cả", selectedSource == null, { onSelectSourceFilter(null) }) }
            items(MusicSource.entries, key = { it.name }) { source -> TvFilterPill(source.displayName, selectedSource == source, { onSelectSourceFilter(source) }) }
        }
    }
}

@Composable
private fun YouTubeHeroBanner(track: Track, isPlayingNow: Boolean, onPlayClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onPlayClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = TvOverscan.Horizontal),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.SurfaceVariant, focusedContentColor = TvColors.FocusWhite),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.015f),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(border = BorderStroke(2.5.dp, TvColors.FocusWhite), shape = shape))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(TvColors.SurfaceVariant, TvColors.Surface))).padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            TvArtworkImage(track.artworkUrl, track.title, track.isLive, Modifier.size(256.dp, 144.dp), 10.dp, 360, source = track.source, bottomRightLabel = track.formatLabel)
            Column(modifier = Modifier.weight(1f)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(if (track.isLive) TvColors.LiveBadge else TvColors.PrimaryContainer).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text(text = if (track.isLive) "● ĐANG PHÁT TRỰC TIẾP" else "ĐỀ XUẤT HÔM NAY", style = MaterialTheme.typography.labelMedium, color = TvColors.TextPrimary)
                    }
                    Text(text = track.source.displayName, style = MaterialTheme.typography.labelLarge, color = TvColors.Secondary)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = track.title, style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = track.artist, style = MaterialTheme.typography.titleMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(TvColors.FocusWhite).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = TvColors.FocusContentDark, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(text = if (isPlayingNow) "Đang phát • Mở trình phát" else "Phát ngay", style = MaterialTheme.typography.labelLarge, color = TvColors.FocusContentDark)
                    }
                }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val gdriveTracks = listOf(Track("gdrive_1", "1", "Chiều Nay Không Có Mưa Bay (24-bit)", "Kho Google Drive • FLAC • 42 MB", "Drive", null, "https://example.com/1.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC"))
    val previewState = HomeUiState(isLoading = false, allSections = listOf(HomeSection("google_drive", "Kho nhạc Google Drive của bạn", "FLAC, WAV, ALAC, MP3", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, gdriveTracks)))
    TvMusicTheme { HomeScreen(previewState, PlaybackState(currentTrack = gdriveTracks.first(), isPlaying = true), {}, {}, { _, _ -> }, {}, {}) }
}
