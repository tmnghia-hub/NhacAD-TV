package com.example.tvmusic.ui.screens.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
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
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.RepeatMode
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.TvArtworkImage
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.components.formatTrackDuration
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme
import java.util.Locale

@Composable
fun NowPlayingRoute(viewModel: NowPlayingViewModel = hiltViewModel()) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    NowPlayingScreen(playbackState, favoriteIds, viewModel::togglePlayPause, viewModel::seekToNext, viewModel::seekToPrevious, viewModel::seekForward10s, viewModel::seekBackward10s, viewModel::toggleShuffle, viewModel::cycleRepeatMode, viewModel::toggleFavorite, viewModel::playFromQueue, viewModel::clearError)
}

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    favoriteIds: Set<String>,
    onTogglePlayPause: () -> Unit,
    onSeekNext: () -> Unit,
    onSeekPrevious: () -> Unit,
    onSeekForward10s: () -> Unit,
    onSeekBackward10s: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTrack = playbackState.currentTrack
    val playPauseFocusRequester = remember { FocusRequester() }
    var showLyrics by remember(currentTrack?.id) { mutableStateOf(false) }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(currentTrack != null) {
        if (currentTrack != null && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            runCatching { playPauseFocusRequester.requestFocus() }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(TvColors.Background).padding(horizontal = TvOverscan.Horizontal, vertical = TvOverscan.Vertical)) {
        if (currentTrack == null) {
            TvEmptyState("Chưa có bài hát hoặc đài Radio nào đang phát", "Hãy chọn bài từ Google Drive, Radio, Audius, Jamendo hoặc Internet Archive.")
        } else {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(36.dp)) {
                Column(modifier = Modifier.weight(0.46f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                    TvArtworkImage(currentTrack.artworkUrl, currentTrack.title, currentTrack.isLive, Modifier.size(384.dp, 216.dp), 14.dp, 480, source = currentTrack.source, bottomRightLabel = currentTrack.formatLabel)
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.SurfaceVariant).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(text = currentTrack.source.displayName, style = MaterialTheme.typography.labelLarge, color = TvColors.Secondary)
                        }
                        currentTrack.formatLabel?.let { fmt ->
                            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.PrimaryContainer).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(text = fmt, style = MaterialTheme.typography.labelLarge, color = TvColors.TextPrimary)
                            }
                        }
                        currentTrack.bitrateKbps?.let { Text(text = "${it} kbps", style = MaterialTheme.typography.labelLarge, color = TvColors.TextSecondary) }
                        currentTrack.fileSizeBytes?.let { bytes -> Text(text = String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0)), style = MaterialTheme.typography.labelLarge, color = TvColors.TextSecondary) }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = currentTrack.title, style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = currentTrack.artist, style = MaterialTheme.typography.titleLarge, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(18.dp))
                    PlaybackProgressSection(playbackState, currentTrack)
                    Spacer(modifier = Modifier.height(18.dp))
                    TransportControlsRow(playbackState, currentTrack, currentTrack.id in favoriteIds, playPauseFocusRequester, onTogglePlayPause, onSeekNext, onSeekPrevious, onSeekForward10s, onSeekBackward10s, onToggleShuffle, onCycleRepeat) { onToggleFavorite(currentTrack) }
                    playbackState.errorMessage?.let { errorMsg ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(text = errorMsg, style = MaterialTheme.typography.bodyMedium, color = TvColors.Error, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Button(onClick = onClearError, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Text("Đóng") }
                        }
                    }
                }
                Column(modifier = Modifier.weight(0.54f).fillMaxHeight().clip(RoundedCornerShape(14.dp)).background(TvColors.Surface).padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(imageVector = if (showLyrics) Icons.Rounded.Lyrics else Icons.Rounded.QueueMusic, contentDescription = null, tint = TvColors.Primary)
                            Text(text = if (showLyrics) "Lời bài hát" else "Danh sách phát (${playbackState.queue.size})", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
                        }
                        if (!currentTrack.lyrics.isNullOrBlank()) {
                            Button(onClick = { showLyrics = !showLyrics }, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
                                Text(if (showLyrics) "Xem danh sách" else "Xem lời bài hát")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    if (showLyrics && !currentTrack.lyrics.isNullOrBlank()) {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            Text(text = currentTrack.lyrics, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextPrimary)
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            itemsIndexed(items = playbackState.queue, key = { index, item -> "${index}_${item.id}" }, contentType = { _, _ -> "queue_item" }) { index, track ->
                                TvTrackListItem(track = track, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = index == playbackState.currentIndex, onClick = { onPlayQueueIndex(index) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackProgressSection(playbackState: PlaybackState, currentTrack: Track) {
    if (currentTrack.isLive) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(TvColors.LiveBadge))
            Text(text = if (playbackState.isBuffering) "ĐANG KẾT NỐI LUỒNG RADIO TRỰC TIẾP..." else "● ĐANG PHÁT TRỰC TIẾP 24/7", style = MaterialTheme.typography.labelLarge, color = TvColors.LiveBadge)
        }
    } else {
        val duration = playbackState.durationMs.coerceAtLeast(1L)
        val progress = (playbackState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(TvColors.SurfaceVariant)) {
                Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(50)).background(TvColors.Primary))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = formatTrackDuration(playbackState.currentPositionMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
                Text(text = if (playbackState.isBuffering) "Đang nạp bộ đệm..." else formatTrackDuration(playbackState.durationMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun TransportControlsRow(
    playbackState: PlaybackState,
    currentTrack: Track,
    isFavorite: Boolean,
    playPauseFocusRequester: FocusRequester,
    onTogglePlayPause: () -> Unit,
    onSeekNext: () -> Unit,
    onSeekPrevious: () -> Unit,
    onSeekForward10s: () -> Unit,
    onSeekBackward10s: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        IconButton(onClick = onToggleShuffle, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.shuffleEnabled) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Shuffle, "Ngẫu nhiên") }
        IconButton(onClick = onSeekPrevious, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipPrevious, "Bài trước") }
        if (!currentTrack.isLive) {
            IconButton(onClick = onSeekBackward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Replay10, "Tua lùi 10 giây") }
        }
        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(56.dp).focusRequester(playPauseFocusRequester), colors = IconButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (playbackState.isPlaying) "Tạm dừng" else "Phát", modifier = Modifier.size(30.dp))
        }
        if (!currentTrack.isLive) {
            IconButton(onClick = onSeekForward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Forward10, "Tua tới 10 giây") }
        }
        IconButton(onClick = onSeekNext, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipNext, "Bài tiếp theo") }
        IconButton(onClick = onCycleRepeat, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.repeatMode != RepeatMode.OFF) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Lặp lại")
        }
        IconButton(onClick = onToggleFavorite, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (isFavorite) TvColors.LiveBadge else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Yêu thích")
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun NowPlayingScreenPreview() {
    val track1 = Track("gdrive_1", "1", "Dạ Khúc Cho Tình Nhân (Master 24-bit)", "Kho Google Drive", "Lossless", null, "https://example.com/1.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC", fileSizeBytes = 48_500_000L)
    TvMusicTheme {
        NowPlayingScreen(PlaybackState(track1, listOf(track1), 0, isPlaying = true, currentPositionMs = 95_000L, durationMs = 240_000L), setOf("gdrive_1"), {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
