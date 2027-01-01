package com.example.tvmusic.ui.screens.nowplaying

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.key.*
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class LrcLine(val timeMs: Long, val text: String)

private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

fun parseLrcLyrics(raw: String): List<LrcLine> {
    val result = mutableListOf<LrcLine>()
    for (line in raw.lines()) {
        // Một dòng có thể mang nhiều mốc: [00:10.00][01:20.00]Điệp khúc
        var rest = line.trim()
        val times = mutableListOf<Long>()
        while (true) {
            val match = lrcLineRegex.find(rest) ?: break
            if (match.range.first != 0) break
            val min = match.groupValues[1].toLongOrNull() ?: break
            val sec = match.groupValues[2].toLongOrNull() ?: break
            val ms = match.groupValues[3].take(3).padEnd(3, '0').toLongOrNull() ?: 0L
            times += (min * 60L + sec) * 1000L + ms
            rest = match.groupValues[4].trim()
        }
        if (rest.isNotBlank()) times.forEach { result += LrcLine(it, rest.replace(com.example.tvmusic.ui.lyrics.BILINGUAL_BREAK, "\n")) }
    }
    return result.sortedBy { it.timeMs }
}

@Composable
fun NowPlayingRoute(onOpenAlbum: (String) -> Unit = {}, viewModel: NowPlayingViewModel = hiltViewModel()) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val sidecarLyrics by viewModel.sidecarLyrics.collectAsStateWithLifecycle()

    NowPlayingScreen(
        playbackState = playbackState, progressFlow = viewModel.progress, sidecarLyrics = sidecarLyrics, favoriteIds = favoriteIds,
        onTogglePlayPause = viewModel::togglePlayPause, onSeekNext = viewModel::seekToNext, onSeekPrevious = viewModel::seekToPrevious,
        onSeekForward10s = viewModel::seekForward10s, onSeekBackward10s = viewModel::seekBackward10s, onToggleShuffle = viewModel::toggleShuffle,
        onCycleRepeat = viewModel::cycleRepeatMode, onCycleSpeed = viewModel::cyclePlaybackSpeed, onToggleMute = viewModel::toggleMute,
        onCycleSleepTimer = viewModel::cycleSleepTimer, onToggleFavorite = viewModel::toggleFavorite, onPlayQueueIndex = viewModel::playFromQueue,
        onClearError = viewModel::clearError, onOpenAlbum = onOpenAlbum
    )
}

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState, progressFlow: StateFlow<PlaybackProgress>, sidecarLyrics: String?, favoriteIds: Set<String>,
    onTogglePlayPause: () -> Unit, onSeekNext: () -> Unit, onSeekPrevious: () -> Unit,
    onSeekForward10s: () -> Unit, onSeekBackward10s: () -> Unit, onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit, onCycleSpeed: () -> Unit, onToggleMute: () -> Unit,
    onCycleSleepTimer: () -> Unit, onToggleFavorite: (Track) -> Unit, onPlayQueueIndex: (Int) -> Unit,
    onClearError: () -> Unit, onOpenAlbum: (String) -> Unit = {}, modifier: Modifier = Modifier
) {
    val currentTrack = playbackState.currentTrack
    val resolvedLyrics = playbackState.embeddedLyrics?.takeIf { it.isNotBlank() }
        ?: sidecarLyrics?.takeIf { it.isNotBlank() }
        ?: currentTrack?.lyrics?.takeIf { it.isNotBlank() }

    val playPauseFocusRequester = remember { FocusRequester() }
    // Mặc định hiện lời; nếu người dùng chuyển sang Hàng đợi thì giữ nguyên khi đổi bài
    var showLyrics by remember { mutableStateOf(true) }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(currentTrack != null) {
        if (currentTrack != null && !hasRequestedInitialFocus) { hasRequestedInitialFocus = true; runCatching { playPauseFocusRequester.requestFocus() } }
    }

    val immersiveBg = Brush.radialGradient(colors = listOf(Color(0xFF332C1C), TvColors.BackgroundGradientEnd))

    Box(modifier = modifier.fillMaxSize().background(immersiveBg).padding(horizontal = TvOverscan.Horizontal, vertical = TvOverscan.Vertical)) {
        if (currentTrack == null) {
            TvEmptyState("Chưa có bài hát nào đang phát", "Hãy chọn bài từ Trang chủ, Thư mục Google Drive hoặc Tìm kiếm.")
        } else {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(0.44f), horizontalAlignment = Alignment.Start) {
                        TvArtworkImage(currentTrack.artworkUrl, currentTrack.title, false, Modifier.size(192.dp), 12.dp, 360, source = currentTrack.source, embeddedArtwork = playbackState.embeddedArtwork, toneKey = currentTrack.album)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(currentTrack.title, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(currentTrack.artist, style = MaterialTheme.typography.titleMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(modifier = Modifier.height(10.dp))
                        val formatInfo = buildList {
                            add(currentTrack.album.ifBlank { "Google Drive" })
                            currentTrack.formatLabel?.let(::add)
                            currentTrack.fileSizeBytes?.let { add(String.format(Locale.US, "%.1f MB", it / (1024.0 * 1024.0))) }
                        }.joinToString(" • ")
                        Button(onClick = { onOpenAlbum(currentTrack.album.ifBlank { "Google Drive" }) }) {
                            Text("$formatInfo  ›  Xem album", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    RightLyricsAndQueuePanel(showLyrics, resolvedLyrics, playbackState, progressFlow, { showLyrics = it }, onPlayQueueIndex, Modifier.weight(0.56f).fillMaxHeight())
                }

                Spacer(modifier = Modifier.height(12.dp))
                playbackState.errorMessage?.let { errorMsg ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        Text(errorMsg, style = MaterialTheme.typography.bodyMedium, color = TvColors.Error, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Button(onClick = onClearError, colors = ButtonDefaults.colors(containerColor = TvColors.SurfaceVariant, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Text("Đóng") }
                    }
                }

                SeekableProgressBar(playbackState.isBuffering, progressFlow, onSeekBackward10s, onSeekForward10s)
                Spacer(modifier = Modifier.height(8.dp))

                val nextIdx = if (playbackState.currentIndex >= 0 && playbackState.currentIndex + 1 < playbackState.queue.size) playbackState.currentIndex + 1 else -1
                val nextTrack = playbackState.queue.getOrNull(nextIdx)

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        TransportControlsRow(playbackState, currentTrack.id in favoriteIds, playPauseFocusRequester, onTogglePlayPause, onSeekNext, onSeekPrevious, onSeekForward10s, onSeekBackward10s, onToggleShuffle, onCycleRepeat, { onToggleFavorite(currentTrack) })
                        UtilityControlsRow(playbackState.playbackSpeed, playbackState.isMuted, progressFlow, onCycleSpeed, onToggleMute, onCycleSleepTimer) { com.example.tvmusic.ui.lyrics.TranslateButton(currentTrack, resolvedLyrics) }
                    }
                    if (nextTrack != null && nextIdx >= 0) {
                        Spacer(modifier = Modifier.width(16.dp))
                        UpNextMiniCard(nextTrack) { onPlayQueueIndex(nextIdx) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeekableProgressBar(isBuffering: Boolean, progressFlow: StateFlow<PlaybackProgress>, onSeekBackward10s: () -> Unit, onSeekForward10s: () -> Unit) {
    // Chỉ composable này đọc tiến độ mỗi 500ms, phần còn lại của màn hình không bị recompose.
    val playback by progressFlow.collectAsStateWithLifecycle()
    val duration = playback.durationMs.coerceAtLeast(1L)
    val progress = (playback.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    var isFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(if (isFocused) TvColors.Surface else Color.Transparent)
            .border(BorderStroke(if (isFocused) 1.5.dp else 0.dp, if (isFocused) TvColors.FocusWhite else Color.Transparent), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp).onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.DirectionLeft -> { onSeekBackward10s(); true }
                        Key.DirectionRight -> { onSeekForward10s(); true }
                        else -> false
                    }
                } else false
            }.focusable()
    ) {
        Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(Color(0xFF444444))) {
            Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(50)).background(if (isFocused) TvColors.Primary else TvColors.FocusWhite))
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTrackDuration(playback.positionMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
            Text(when { isFocused -> "Bấm ◀ / ▶ để tua 10 giây"; isBuffering -> "Đang nạp..."; else -> formatTrackDuration(playback.durationMs) }, style = MaterialTheme.typography.labelMedium, color = if (isFocused) TvColors.Primary else TvColors.TextSecondary)
        }
    }
}

@Composable
private fun TransportControlsRow(
    playbackState: PlaybackState, isFavorite: Boolean, playPauseFocusRequester: FocusRequester,
    onTogglePlayPause: () -> Unit, onSeekNext: () -> Unit, onSeekPrevious: () -> Unit,
    onSeekForward10s: () -> Unit, onSeekBackward10s: () -> Unit, onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit, onToggleFavorite: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton(onClick = onToggleShuffle, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.shuffleEnabled) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(AppIcons.Shuffle, "Trộn bài") }
        IconButton(onClick = onSeekPrevious, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipPrevious, "Bài trước") }
        IconButton(onClick = onSeekBackward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Replay10, "Tua lùi 10s") }
        IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(50.dp).focusRequester(playPauseFocusRequester), colors = IconButtonDefaults.colors(containerColor = TvColors.FocusWhite, contentColor = TvColors.FocusContentDark, focusedContainerColor = TvColors.Primary, focusedContentColor = TvColors.OnPrimary)) {
            Icon(if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playbackState.isPlaying) "Tạm dừng" else "Phát", modifier = Modifier.size(30.dp))
        }
        IconButton(onClick = onSeekForward10s, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.Forward10, "Tua tới 10s") }
        IconButton(onClick = onSeekNext, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) { Icon(Icons.Rounded.SkipNext, "Bài tiếp") }
        IconButton(onClick = onCycleRepeat, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackState.repeatMode != RepeatMode.OFF) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else AppIcons.Repeat, "Lặp lại")
        }
        IconButton(onClick = onToggleFavorite, colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (isFavorite) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Yêu thích")
        }
    }
}

@Composable
private fun UtilityControlsRow(playbackSpeed: Float, isMuted: Boolean, progressFlow: StateFlow<PlaybackProgress>, onCycleSpeed: () -> Unit, onToggleMute: () -> Unit, onCycleSleepTimer: () -> Unit, extra: @Composable () -> Unit = {}) {
    val progressState = progressFlow.collectAsStateWithLifecycle()
    val sleepTimerRemainingMs by remember { derivedStateOf { progressState.value.sleepTimerRemainingMs } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(onClick = onCycleSpeed, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (playbackSpeed != 1.0f) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(Icons.Rounded.Speed, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
            Text(String.format(Locale.US, "%.2gx", playbackSpeed).replace(".00", ""), style = MaterialTheme.typography.labelLarge)
        }
        Button(onClick = onToggleMute, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (isMuted) TvColors.Error else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
            Text(if (isMuted) "Đã tắt tiếng" else "Âm thanh", style = MaterialTheme.typography.labelLarge)
        }
        Button(onClick = onCycleSleepTimer, colors = ButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (sleepTimerRemainingMs != null) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)) {
            Icon(Icons.Rounded.Bedtime, null, Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
            Text(sleepTimerRemainingMs?.let { "Tắt sau ${formatTrackDuration(it)}" } ?: "Hẹn giờ", style = MaterialTheme.typography.labelLarge)
        }
        extra()
    }
}

@Composable
private fun UpNextMiniCard(track: Track, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Surface(onClick = onClick, modifier = Modifier.width(220.dp), shape = ClickableSurfaceDefaults.shape(shape), colors = ClickableSurfaceDefaults.colors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary, focusedContainerColor = TvColors.SurfaceVariant, focusedContentColor = TvColors.FocusWhite), scale = ClickableSurfaceDefaults.scale(focusedScale = 1.03f), border = ClickableSurfaceDefaults.border(border = Border(BorderStroke(1.dp, TvColors.BorderMuted), shape = shape), focusedBorder = Border(BorderStroke(2.dp, TvColors.FocusWhite), shape = shape))) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvArtworkImage(track.artworkUrl, track.title, false, Modifier.size(44.dp), 6.dp, 120, false, track.source, toneKey = track.album)
            Column(modifier = Modifier.weight(1f)) {
                Text("Tiếp theo:", style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
                Text(track.title, style = MaterialTheme.typography.labelLarge, color = TvColors.TextPrimary, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                Text(track.artist, style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun RightLyricsAndQueuePanel(showLyrics: Boolean, resolvedLyrics: String?, playbackState: PlaybackState, progressFlow: StateFlow<PlaybackProgress>, onSelectTab: (Boolean) -> Unit, onPlayQueueIndex: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    val panelBg = if (showLyrics) Color(0xFF1C1F28) else TvColors.Surface.copy(alpha = 0.9f)
    Column(modifier = modifier.clip(shape).background(panelBg).padding(20.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TvFilterPill("Lời bài hát", showLyrics, { onSelectTab(true) })
            TvFilterPill("Hàng đợi (${playbackState.queue.size})", !showLyrics, { onSelectTab(false) })
            if (showLyrics) com.example.tvmusic.ui.lyrics.LyricsTools(playbackState.currentTrack, resolvedLyrics)
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (showLyrics) {
            if (resolvedLyrics.isNullOrBlank()) {
                com.example.tvmusic.ui.lyrics.LyricsFinder(playbackState.currentTrack)
            } else {
                val shown = com.example.tvmusic.ui.lyrics.displayedLyrics(playbackState.currentTrack, resolvedLyrics) ?: resolvedLyrics
                val lrcLines = remember(shown) { parseLrcLyrics(shown) }
                if (lrcLines.isNotEmpty()) {
                    val progressState = progressFlow.collectAsStateWithLifecycle()
                    // derivedStateOf: chỉ recompose khi dòng lời đang hát đổi, không phải mỗi nhịp tiến độ.
                    val activeIdx by remember(lrcLines) {
                        derivedStateOf {
                            val pos = progressState.value.positionMs
                            var idx = 0
                            for (i in lrcLines.indices) if (lrcLines[i].timeMs <= pos) idx = i else break
                            idx
                        }
                    }
                    val listState = rememberLazyListState()
                    LaunchedEffect(activeIdx) { runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) } }
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        itemsIndexed(lrcLines, key = { index, item -> "${index}_${item.timeMs}" }) { index, line ->
                            val isActive = index == activeIdx
                            Text(line.text, style = if (isActive) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.titleLarge, color = if (isActive) TvColors.FocusWhite else Color(0x99FFFFFF))
                        }
                    }
                } else {
                    // Lời thường (không có mốc thời gian): cho phép cuộn bằng phím ▲/▼ của điều khiển từ xa.
                    val scrollState = rememberScrollState()
                    val scrollScope = rememberCoroutineScope()
                    Column(
                        modifier = Modifier.fillMaxSize()
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                when {
                                    event.key == Key.DirectionDown && scrollState.canScrollForward -> { scrollScope.launch { scrollState.animateScrollBy(260f) }; true }
                                    event.key == Key.DirectionUp && scrollState.canScrollBackward -> { scrollScope.launch { scrollState.animateScrollBy(-260f) }; true }
                                    else -> false
                                }
                            }
                            .focusable()
                            .verticalScroll(scrollState)
                    ) { Text(shown, style = MaterialTheme.typography.titleLarge, color = TvColors.FocusWhite) }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "sound", contentType = "sound") { com.example.tvmusic.ui.components.SoundToggles() }
                itemsIndexed(items = playbackState.queue, key = { index, item -> "${index}_${item.id}" }, contentType = { _, _ -> "queue_item" }) { index, track ->
                    TvTrackListItem(track, { onPlayQueueIndex(index) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = index == playbackState.currentIndex)
                }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun NowPlayingScreenPreview() {
    val track1 = Track("gdrive_1", "1", "Dạ Khúc Cho Tình Nhân", "Nhạc Vàng • FLAC", "Nhạc Vàng", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC", fileSizeBytes = 48_500_000L)
    val sampleLrc = "[00:10.00]Ngày xưa anh nói yêu em trọn đời\n[00:18.50]Dù cho giông tố phong ba chẳng rời"
    TvMusicTheme { NowPlayingScreen(PlaybackState(track1, listOf(track1), 0, isPlaying = true), MutableStateFlow(PlaybackProgress(20_000L, 240_000L)), sampleLrc, setOf("gdrive_1"), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
}
