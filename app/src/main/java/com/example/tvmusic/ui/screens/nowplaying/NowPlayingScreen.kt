package com.example.tvmusic.ui.screens.nowplaying

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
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
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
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
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.components.formatTrackDuration
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme
import java.util.Locale

data class LrcLine(val timeMs: Long, val text: String)

private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

fun parseLrcLyrics(raw: String): List<LrcLine> {
    val result = mutableListOf<LrcLine>()
    for (line in raw.lines()) {
        val match = lrcLineRegex.find(line.trim()) ?: continue
        val min = match.groupValues[1].toLongOrNull() ?: continue
        val sec = match.groupValues[2].toLongOrNull() ?: continue
        val fracRaw = match.groupValues[3]
        val ms = when (fracRaw.length) {
            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
            3 -> fracRaw.toLongOrNull() ?: 0L
            else -> 0L
        }
        val text = match.groupValues[4].trim()
        if (text.isNotBlank()) {
            result += LrcLine(timeMs = (min * 60L + sec) * 1000L + ms, text = text)
        }
    }
    return result.sortedBy { it.timeMs }
}

@Composable
fun NowPlayingRoute(viewModel: NowPlayingViewModel = hiltViewModel()) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val sidecarLyrics by viewModel.sidecarLyrics.collectAsStateWithLifecycle()

    NowPlayingScreen(
        playbackState = playbackState,
        sidecarLyrics = sidecarLyrics,
        favoriteIds = favoriteIds,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSeekNext = viewModel::seekToNext,
        onSeekPrevious = viewModel::seekToPrevious,
        onSeekForward10s = viewModel::seekForward10s,
        onSeekBackward10s = viewModel::seekBackward10s,
        onToggleShuffle = viewModel::toggleShuffle,
        onCycleRepeat = viewModel::cycleRepeatMode,
        onCycleSpeed = viewModel::cyclePlaybackSpeed,
        onToggleMute = viewModel::toggleMute,
        onCycleSleepTimer = viewModel::cycleSleepTimer,
        onToggleFavorite = viewModel::toggleFavorite,
        onPlayQueueIndex = viewModel::playFromQueue,
        onClearError = viewModel::clearError
    )
}

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    sidecarLyrics: String?,
    favoriteIds: Set<String>,
    onTogglePlayPause: () -> Unit,
    onSeekNext: () -> Unit,
    onSeekPrevious: () -> Unit,
    onSeekForward10s: () -> Unit,
    onSeekBackward10s: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentTrack = playbackState.currentTrack
    val resolvedLyrics = playbackState.embeddedLyrics?.takeIf { it.isNotBlank() }
        ?: sidecarLyrics?.takeIf { it.isNotBlank() }
        ?: currentTrack?.lyrics?.takeIf { it.isNotBlank() }

    val playPauseFocusRequester = remember { FocusRequester() }
    var showLyrics by remember(currentTrack?.id) { mutableStateOf(false) }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(currentTrack?.id, resolvedLyrics != null) {
        if (resolvedLyrics != null) showLyrics = true
    }

    LaunchedEffect(currentTrack != null) {
        if (currentTrack != null && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            runCatching { playPauseFocusRequester.requestFocus() }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(TvColors.Background).padding(horizontal = TvOverscan.Horizontal, vertical = TvOverscan.Vertical)) {
        if (currentTrack == null) {
            TvEmptyState("Chưa có bài hát nào đang phát", "Hãy chọn bài từ Trang chủ, Tìm kiếm hoặc Kho Google Drive.")
        } else {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                Column(modifier = Modifier.weight(0.47f).fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                    TvArtworkImage(
                        artworkUrl = currentTrack.artworkUrl,
                        contentDescription = currentTrack.title,
                        isLive = false,
                        modifier = Modifier.size(356.dp, 200.dp),
                        cornerRadius = 14.dp,
                        targetSizePx = 480,
                        source = currentTrack.source,
                        bottomRightLabel = currentTrack.formatLabel,
                        embeddedArtwork = playbackState.embeddedArtwork
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.SurfaceVariant).padding(horizontal = 10.dp, vertical = 4.dp)) {
                            Text(text = currentTrack.album.ifBlank { "Google Drive" }, style = MaterialTheme.typography.labelLarge, color = TvColors.Secondary)
                        }
                        currentTrack.formatLabel?.let { fmt ->
                            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.PrimaryContainer).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text(text = fmt, style = MaterialTheme.typography.labelLarge, color = TvColors.TextPrimary)
                            }
                        }
                        currentTrack.fileSizeBytes?.let { bytes ->
                            Text(text = String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0)), style = MaterialTheme.typography.labelLarge, color = TvColors.TextSecondary)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = currentTrack.title, style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = currentTrack.artist, style = MaterialTheme.typography.titleMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)

                    Spacer(modifier = Modifier.height(14.dp))
                    SeekableProgressBar(playbackState, onSeekBackward10s, onSeekForward10s)
                    Spacer(modifier = Modifier.height(14.dp))

                    TransportControlsRow(
                        playbackState = playbackState,
                        isFavorite = currentTrack.id in favoriteIds,
                        playPauseFocusRequester = playPauseFocusRequester,
                        onTogglePlayPause = onTogglePlayPause,
                        onSeekNext = onSeekNext,
                        onSeekPrevious = onSeekPrevious,
                        onSeekForward10s = onSeekForward10s,
                        onSeekBackward10s = onSeekBackward10s,
                        onToggleShuffle = onToggleShuffle,
                        onCycleRepeat = onCycleRepeat,
                        onToggleFavorite = { onToggleFavorite(currentTrack) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    UtilityControlsRow(
                        playbackSpeed = playbackState.playbackSpeed,
                        isMuted = playbackState.isMuted,
                        sleepTimerRemainingMs = playbackState.sleepTimerRemainingMs,
                        onCycleSpeed = onCycleSpeed,
                        onToggleMute = onToggleMute,
                        onCycleSleepTimer = onCycleSleepTimer
                    )

                    playbackState.errorMessage?.let { errorMsg ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(text = errorMsg, style = MaterialTheme.typography.bodyMedium, color = TvColors.Error, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Button(onClick = onClearError, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Text("Đóng") }
                        }
                    }
                }

                RightLyricsAndQueuePanel(
                    showLyrics = showLyrics,
                    resolvedLyrics = resolvedLyrics,
                    playbackState = playbackState,
                    onSelectTab = { showLyrics = it },
                    onPlayQueueIndex = onPlayQueueIndex,
                    modifier = Modifier.weight(0.53f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun SeekableProgressBar(playbackState: PlaybackState, onSeekBackward10s: () -> Unit, onSeekForward10s: () -> Unit) {
    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val progress = (playbackState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) TvColors.Surface else TvColors.Background)
            .border(BorderStroke(if (isFocused) 1.5.dp else 0.dp, if (isFocused) TvColors.FocusWhite else TvColors.Background), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> { onSeekBackward10s(); true }
                        Key.DirectionRight -> { onSeekForward10s(); true }
                        else -> false
                    }
                } else false
            }
            .focusable()
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(TvColors.SurfaceVariant)) {
            Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(50)).background(if (isFocused) TvColors.FocusWhite else TvColors.Primary))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = formatTrackDuration(playbackState.currentPositionMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
            Text(
                text = when {
                    isFocused -> "Bấm ◀ / ▶ để tua 10 giây"
                    playbackState.isBuffering -> "Đang tải từ Google Drive..."
                    else -> formatTrackDuration(playbackState.durationMs)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isFocused) TvColors.FocusWhite else TvColors.TextSecondary
            )
        }
    }
}

@Composable
private fun TransportControlsRow(
    playbackState: PlaybackState,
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onToggleShuffle, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.shuffleEnabled) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Shuffle, "Trộn bài") }
        IconButton(onClick = onSeekPrevious, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipPrevious, "Bài trước") }
        IconButton(onClick = onSeekBackward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Replay10, "Tua lùi 10s") }
        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(54.dp).focusRequester(playPauseFocusRequester), colors = IconButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (playbackState.isPlaying) "Tạm dừng" else "Phát", modifier = Modifier.size(30.dp))
        }
        IconButton(onClick = onSeekForward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Forward10, "Tua tới 10s") }
        IconButton(onClick = onSeekNext, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipNext, "Bài tiếp") }
        IconButton(onClick = onCycleRepeat, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.repeatMode != RepeatMode.OFF) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Lặp lại")
        }
        IconButton(onClick = onToggleFavorite, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (isFavorite) TvColors.LiveBadge else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "Yêu thích")
        }
    }
}

@Composable
private fun UtilityControlsRow(
    playbackSpeed: Float,
    isMuted: Boolean,
    sleepTimerRemainingMs: Long?,
    onCycleSpeed: () -> Unit,
    onToggleMute: () -> Unit,
    onCycleSleepTimer: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onCycleSpeed,
            colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = if (playbackSpeed != 1.0f) TvColors.Secondary else TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)
        ) {
            Icon(Icons.Rounded.Speed, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(String.format(Locale.US, "%.2gx", playbackSpeed).replace(".00", ""), style = MaterialTheme.typography.labelLarge)
        }
        Button(
            onClick = onToggleMute,
            colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = if (isMuted) TvColors.Error else TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)
        ) {
            Icon(if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isMuted) "Đã tắt tiếng" else "Âm thanh", style = MaterialTheme.typography.labelLarge)
        }
        Button(
            onClick = onCycleSleepTimer,
            colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, contentColor = if (sleepTimerRemainingMs != null) TvColors.Secondary else TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)
        ) {
            Icon(Icons.Rounded.Bedtime, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (sleepTimerRemainingMs != null) "Tắt sau ${formatTrackDuration(sleepTimerRemainingMs)}" else "Hẹn giờ",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun RightLyricsAndQueuePanel(
    showLyrics: Boolean,
    resolvedLyrics: String?,
    playbackState: PlaybackState,
    onSelectTab: (Boolean) -> Unit,
    onPlayQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.clip(RoundedCornerShape(14.dp)).background(TvColors.Surface).padding(20.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvFilterPill(label = "Lời bài hát", selected = showLyrics, onClick = { onSelectTab(true) })
            TvFilterPill(label = "Danh sách (${playbackState.queue.size})", selected = !showLyrics, onClick = { onSelectTab(false) })
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (showLyrics) {
            if (resolvedLyrics.isNullOrBlank()) {
                TvEmptyState(
                    title = "Chưa có lời bài hát",
                    subtitle = "Hãy đặt file .lrc hoặc .txt cùng tên bài hát trong thư mục Google Drive, hoặc dùng file có nhúng sẵn lời."
                )
            } else {
                val lrcLines = remember(resolvedLyrics) { parseLrcLyrics(resolvedLyrics) }
                if (lrcLines.isNotEmpty()) {
                    val activeIdx = remember(lrcLines, playbackState.currentPositionMs) {
                        val pos = playbackState.currentPositionMs
                        var idx = 0
                        for (i in lrcLines.indices) {
                            if (lrcLines[i].timeMs <= pos) idx = i else break
                        }
                        idx
                    }
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeIdx) {
                        runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) }
                    }
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(lrcLines, key = { index, item -> "${index}_${item.timeMs}" }) { index, line ->
                            val isActive = index == activeIdx
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (isActive) Icon(Icons.Rounded.Lyrics, null, tint = TvColors.Primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = line.text,
                                    style = if (isActive) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.titleLarge,
                                    color = if (isActive) TvColors.FocusWhite else TvColors.TextSecondary.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text(text = resolvedLyrics, style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary)
                    }
                }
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

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun NowPlayingScreenPreview() {
    val track1 = Track("gdrive_1", "1", "Dạ Khúc Cho Tình Nhân (Master 24-bit)", "Nhạc Vàng • FLAC", "Nhạc Vàng", null, "https://example.com/1.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC", fileSizeBytes = 48_500_000L)
    val sampleLrc = "[00:10.00]Ngày xưa anh nói yêu em trọn đời\n[00:18.50]Dù cho giông tố phong ba chẳng rời\n[00:26.00]Mà nay sao bỗng chia ly đôi ngả"
    TvMusicTheme {
        NowPlayingScreen(PlaybackState(track1, listOf(track1), 0, isPlaying = true, currentPositionMs = 20_000L, durationMs = 240_000L), sampleLrc, setOf("gdrive_1"), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
