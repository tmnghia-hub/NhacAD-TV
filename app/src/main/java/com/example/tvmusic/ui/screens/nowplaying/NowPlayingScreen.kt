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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
        if (text.isNotBlank()) result += LrcLine((min * 60L + sec) * 1000L + ms, text)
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

    val immersiveBg = Brush.radialGradient(
        colors = listOf(Color(0xFF162844), TvColors.Background)
    )

    Box(modifier = modifier.fillMaxSize().background(immersiveBg).padding(horizontal = TvOverscan.Horizontal, vertical = TvOverscan.Vertical)) {
        if (currentTrack == null) {
            TvEmptyState("Chưa có bài hát nào đang phát", "Hãy chọn bài từ Trang chủ, Thư mục Google Drive hoặc Tìm kiếm.")
        } else {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(0.45f), horizontalAlignment = Alignment.Start) {
                        TvArtworkImage(
                            artworkUrl = currentTrack.artworkUrl,
                            contentDescription = currentTrack.title,
                            isLive = false,
                            modifier = Modifier.size(236.dp),
                            cornerRadius = 18.dp,
                            targetSizePx = 480,
                            source = currentTrack.source,
                            bottomRightLabel = null,
                            embeddedArtwork = playbackState.embeddedArtwork
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = currentTrack.title, style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = currentTrack.artist, style = MaterialTheme.typography.titleMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(10.dp))

                        val formatInfo = buildList {
                            add(currentTrack.album.ifBlank { "Google Drive" })
                            currentTrack.formatLabel?.let(::add)
                            currentTrack.fileSizeBytes?.let { bytes ->
                                add(String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0)))
                            }
                        }.joinToString(" • ")

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(TvColors.BadgeHiRes)
                                .border(BorderStroke(1.dp, TvColors.BorderMuted), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(text = formatInfo, style = MaterialTheme.typography.labelLarge, color = TvColors.Primary)
                        }
                    }

                    RightLyricsAndQueuePanel(
                        showLyrics = showLyrics,
                        resolvedLyrics = resolvedLyrics,
                        playbackState = playbackState,
                        onSelectTab = { showLyrics = it },
                        onPlayQueueIndex = onPlayQueueIndex,
                        modifier = Modifier.weight(0.55f).fillMaxHeight()
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                playbackState.errorMessage?.let { errorMsg ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        Text(text = errorMsg, style = MaterialTheme.typography.bodyMedium, color = TvColors.Error, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Button(onClick = onClearError, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) { Text("Đóng") }
                    }
                }

                SeekableProgressBar(playbackState, onSeekBackward10s, onSeekForward10s)

                Spacer(modifier = Modifier.height(8.dp))

                val nextIdx = if (playbackState.currentIndex >= 0 && playbackState.currentIndex + 1 < playbackState.queue.size) {
                    playbackState.currentIndex + 1
                } else -1
                val nextTrack = playbackState.queue.getOrNull(nextIdx)

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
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
                        UtilityControlsRow(
                            playbackSpeed = playbackState.playbackSpeed,
                            isMuted = playbackState.isMuted,
                            sleepTimerRemainingMs = playbackState.sleepTimerRemainingMs,
                            onCycleSpeed = onCycleSpeed,
                            onToggleMute = onToggleMute,
                            onCycleSleepTimer = onCycleSleepTimer
                        )
                    }

                    if (nextTrack != null && nextIdx >= 0) {
                        Spacer(modifier = Modifier.width(16.dp))
                        UpNextMiniCard(track = nextTrack, onClick = { onPlayQueueIndex(nextIdx) })
                    }
                }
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
            .background(if (isFocused) TvColors.Surface else Color.Transparent)
            .border(BorderStroke(if (isFocused) 1.5.dp else 0.dp, if (isFocused) TvColors.Primary else Color.Transparent), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp)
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
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = formatTrackDuration(playbackState.currentPositionMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
            Text(
                text = when {
                    isFocused -> "Bấm ◀ / ▶ để tua 10 giây"
                    playbackState.isBuffering -> "Đang nạp bộ đệm..."
                    else -> formatTrackDuration(playbackState.durationMs)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (isFocused) TvColors.Primary else TvColors.TextSecondary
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
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        IconButton(onClick = onToggleShuffle, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.shuffleEnabled) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Shuffle, "Trộn bài") }
        IconButton(onClick = onSeekPrevious, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipPrevious, "Bài trước") }
        IconButton(onClick = onSeekBackward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Replay10, "Tua lùi 10s") }
        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(56.dp).focusRequester(playPauseFocusRequester), colors = IconButtonDefaults.colors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = if (playbackState.isPlaying) "Tạm dừng" else "Phát", modifier = Modifier.size(30.dp))
        }
        IconButton(onClick = onSeekForward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Forward10, "Tua tới 10s") }
        IconButton(onClick = onSeekNext, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipNext, "Bài tiếp") }
        IconButton(onClick = onCycleRepeat, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.repeatMode != RepeatMode.OFF) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, contentDescription = "Lặp lại")
        }
        IconButton(onClick = onToggleFavorite, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (isFavorite) TvColors.Error else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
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
        Button(onClick = onCycleSpeed, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackSpeed != 1.0f) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
            Icon(Icons.Rounded.Speed, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(String.format(Locale.US, "%.2gx", playbackSpeed).replace(".00", ""), style = MaterialTheme.typography.labelLarge)
        }
        Button(onClick = onToggleMute, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (isMuted) TvColors.Error else TvColors.TextSecondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
            Icon(if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isMuted) "Đã tắt tiếng" else "Âm thanh", style = MaterialTheme.typography.labelLarge)
        }
        Button(onClick = onCycleSleepTimer, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (sleepTimerRemainingMs != null) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
            Icon(Icons.Rounded.Bedtime, null, Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (sleepTimerRemainingMs != null) "Tắt sau ${formatTrackDuration(sleepTimerRemainingMs)}" else "Hẹn giờ", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun UpNextMiniCard(track: Track, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        modifier = Modifier.width(270.dp),
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.SurfaceVariant, focusedContentColor = TvColors.FocusWhite),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f),
        border = ClickableSurfaceDefaults.border(border = Border(BorderStroke(1.dp, TvColors.BorderMuted), shape = shape), focusedBorder = Border(BorderStroke(2.dp, TvColors.Primary), shape = shape))
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvArtworkImage(track.artworkUrl, track.title, false, Modifier.size(44.dp), 8.dp, 120, false, track.source)
            Column(modifier = Modifier.weight(1f)) {
                Text("Tiếp theo (Up Next):", style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
                Text(track.title, style = MaterialTheme.typography.labelLarge, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(TvColors.Surface.copy(alpha = 0.85f))
            .border(BorderStroke(1.dp, TvColors.BorderMuted), shape)
            .padding(20.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvFilterPill(label = "Lời bài hát", selected = showLyrics, onClick = { onSelectTab(true) })
            TvFilterPill(label = "Danh sách (${playbackState.queue.size})", selected = !showLyrics, onClick = { onSelectTab(false) })
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (showLyrics) {
            if (resolvedLyrics.isNullOrBlank()) {
                TvEmptyState("Chưa có lời bài hát", "Đặt file .lrc hoặc .txt cùng tên trong thư mục Google Drive, hoặc dùng file có nhúng sẵn lời.")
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
                    LaunchedEffect(activeIdx) { runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) } }
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(lrcLines, key = { index, item -> "${index}_${item.timeMs}" }) { index, line ->
                            val isActive = index == activeIdx
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (isActive) Icon(Icons.Rounded.Lyrics, null, tint = TvColors.Primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = line.text,
                                    style = if (isActive) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.titleLarge,
                                    color = if (isActive) TvColors.FocusWhite else TvColors.TextSecondary.copy(alpha = 0.65f)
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
    val track2 = track1.copy(id = "gdrive_2", title = "Hạ Trắng", artist = "Khánh Ly")
    val sampleLrc = "[00:10.00]Ngày xưa anh nói yêu em trọn đời\n[00:18.50]Dù cho giông tố phong ba chẳng rời\n[00:26.00]Mà nay sao bỗng chia ly đôi ngả"
    TvMusicTheme {
        NowPlayingScreen(PlaybackState(track1, listOf(track1, track2), 0, isPlaying = true, currentPositionMs = 20_000L, durationMs = 240_000L), sampleLrc, setOf("gdrive_1"), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
