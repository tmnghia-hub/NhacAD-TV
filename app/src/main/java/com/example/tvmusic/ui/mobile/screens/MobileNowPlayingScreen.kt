package com.example.tvmusic.ui.mobile.screens

import com.example.tvmusic.ui.theme.AppIcons
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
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
import androidx.compose.ui.text.style.*
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.*
import com.example.tvmusic.ui.components.formatTrackDuration
import com.example.tvmusic.ui.mobile.components.*
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.nowplaying.NowPlayingViewModel
import com.example.tvmusic.ui.screens.nowplaying.parseLrcLyrics
import com.example.tvmusic.ui.theme.TvColors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

@Composable
fun MobileNowPlayingRoute(onBack: () -> Unit, onOpenAlbum: (String) -> Unit = {}, viewModel: NowPlayingViewModel = hiltViewModel()) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val sidecarLyrics by viewModel.sidecarLyrics.collectAsStateWithLifecycle()

    MobileNowPlayingScreen(
        playbackState = playbackState, progressFlow = viewModel.progress, sidecarLyrics = sidecarLyrics, favoriteIds = favoriteIds, onBack = onBack,
        onTogglePlayPause = viewModel::togglePlayPause, onSeekTo = viewModel::seekTo, onSeekNext = viewModel::seekToNext,
        onSeekPrevious = viewModel::seekToPrevious, onSeekForward10s = viewModel::seekForward10s, onSeekBackward10s = viewModel::seekBackward10s,
        onToggleShuffle = viewModel::toggleShuffle, onCycleRepeat = viewModel::cycleRepeatMode, onCycleSpeed = viewModel::cyclePlaybackSpeed,
        onToggleMute = viewModel::toggleMute, onCycleSleepTimer = viewModel::cycleSleepTimer, onToggleFavorite = viewModel::toggleFavorite,
        onPlayQueueIndex = viewModel::playFromQueue, onClearError = viewModel::clearError, onOpenAlbum = { viewModel.openAlbum(it, onOpenAlbum) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileNowPlayingScreen(
    playbackState: PlaybackState, progressFlow: StateFlow<PlaybackProgress>, sidecarLyrics: String?, favoriteIds: Set<String>, onBack: () -> Unit,
    onTogglePlayPause: () -> Unit, onSeekTo: (Long) -> Unit, onSeekNext: () -> Unit, onSeekPrevious: () -> Unit,
    onSeekForward10s: () -> Unit, onSeekBackward10s: () -> Unit, onToggleShuffle: () -> Unit, onCycleRepeat: () -> Unit,
    onCycleSpeed: () -> Unit, onToggleMute: () -> Unit, onCycleSleepTimer: () -> Unit,
    onToggleFavorite: (Track) -> Unit, onPlayQueueIndex: (Int) -> Unit, onClearError: () -> Unit, onOpenAlbum: (String) -> Unit = {}, modifier: Modifier = Modifier
) {
    val currentTrack = playbackState.currentTrack
    val resolvedLyrics = playbackState.embeddedLyrics?.takeIf { it.isNotBlank() }
        ?: sidecarLyrics?.takeIf { it.isNotBlank() }
        ?: currentTrack?.lyrics?.takeIf { it.isNotBlank() }

    // 3 trang vuốt ngang: ảnh bìa → lời bài hát → danh sách phát
    val pagerState = rememberPagerState { 3 }
    val pagerScope = rememberCoroutineScope()
    val bgBrush = Brush.verticalGradient(listOf(Color(0xFF332C1C), TvColors.Background, TvColors.BackgroundGradientEnd))

    Column(modifier = modifier.fillMaxSize().background(bgBrush)) {
        TopAppBar(
            title = {
                Column(modifier = Modifier.fillMaxWidth().clickable(enabled = currentTrack != null) { onOpenAlbum(currentTrack?.album.orEmpty().ifBlank { "Google Drive" }) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ALBUM · CHẠM ĐỂ XEM ›", style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
                    Text(currentTrack?.album?.ifBlank { "Google Drive" } ?: "Kho nhạc", style = MaterialTheme.typography.labelLarge, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Rounded.KeyboardArrowDown, "Thu gọn", tint = TvColors.FocusWhite, modifier = Modifier.size(30.dp)) } },
            actions = { IconButton(onClick = { pagerScope.launch { pagerState.animateScrollToPage(if (pagerState.currentPage == 2) 0 else 2) } }) { Icon(Icons.Rounded.QueueMusic, "Danh sách phát", tint = if (pagerState.currentPage == 2) TvColors.Primary else TvColors.FocusWhite) } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        if (currentTrack == null) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) { Text("Chưa có bài hát nào đang phát.", style = MaterialTheme.typography.titleLarge, color = TvColors.TextSecondary) }
        } else {
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 22.dp), pageSpacing = 44.dp) { page ->
                when (page) {
                    0 -> Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            MobileArtworkImage(currentTrack.artworkUrl, currentTrack.title, Modifier.fillMaxWidth(0.72f).aspectRatio(1f), 12.dp, 512, embeddedArtwork = playbackState.embeddedArtwork, toneKey = currentTrack.album)
                        }
                        Spacer(Modifier.height(22.dp))
                        val isFav = currentTrack.id in favoriteIds
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(currentTrack.title, style = MaterialTheme.typography.headlineSmall, color = TvColors.TextPrimary, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                                Spacer(Modifier.height(2.dp))
                                Text(currentTrack.artist, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                // Nút lớn, dễ thấy để nghe cả album của bài đang phát
                                TextButton(onClick = { onOpenAlbum(currentTrack.album.ifBlank { "Google Drive" }) }) {
                                    Text("Xem cả album ›", style = MaterialTheme.typography.labelLarge, color = TvColors.Primary)
                                }
                            }
                            IconButton(onClick = { onToggleFavorite(currentTrack) }) {
                                Icon(if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, "Yêu thích", tint = if (isFav) TvColors.Primary else TvColors.TextSecondary, modifier = Modifier.size(28.dp))
                            }
                        }
                        if (!resolvedLyrics.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF332C1D)).clickable { pagerScope.launch { pagerState.animateScrollToPage(1) } }.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.Lyrics, null, tint = TvColors.Primary, modifier = Modifier.size(18.dp))
                                    Text("Xem lời bài hát (.LRC)", style = MaterialTheme.typography.labelLarge, color = TvColors.FocusWhite)
                                }
                                Icon(Icons.Rounded.ChevronRight, null, tint = TvColors.TextSecondary)
                            }
                        }
                    }
                    1 -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.End) {
                        com.example.tvmusic.ui.lyrics.LyricsTools(playbackState.currentTrack, resolvedLyrics)
                        Box(Modifier.weight(1f)) { MobileLyricsBox(resolvedLyrics = com.example.tvmusic.ui.lyrics.displayedLyrics(playbackState.currentTrack, resolvedLyrics), progressFlow = progressFlow, track = playbackState.currentTrack) }
                    }
                    else -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        item(key = "sound", contentType = "sound") { com.example.tvmusic.ui.components.SoundToggles() }
                        itemsIndexed(playbackState.queue, key = { idx, item -> "${idx}_${item.id}" }) { index, track ->
                            MobileTrackListItem(track, { onPlayQueueIndex(index) }, indexLabel = (index + 1).toString().padStart(2, '0'), isPlayingNow = index == playbackState.currentIndex)
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                repeat(3) { i ->
                    val selected = pagerState.currentPage == i
                    Box(Modifier.size(width = if (selected) 22.dp else 8.dp, height = 8.dp).clip(CircleShape).background(if (selected) TvColors.Primary else Color(0xFF55556A)))
                }
            }

            playbackState.errorMessage?.let { err ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(err, style = MaterialTheme.typography.bodyMedium, color = TvColors.Error, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Button(onClick = onClearError) { Text("Đóng") }
                }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 28.dp)) {
                MobileSeekBar(progressFlow = progressFlow, isBuffering = playbackState.isBuffering, onSeekTo = onSeekTo)
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleShuffle) { Icon(AppIcons.Shuffle, "Trộn bài", tint = if (playbackState.shuffleEnabled) TvColors.Primary else TvColors.TextSecondary) }
                    IconButton(onClick = onSeekPrevious) { Icon(Icons.Rounded.SkipPrevious, "Bài trước", tint = TvColors.FocusWhite, modifier = Modifier.size(34.dp)) }
                    Box(modifier = Modifier.size(64.dp).clip(CircleShape).background(TvColors.FocusWhite), contentAlignment = Alignment.Center) {
                        IconButton(onClick = onTogglePlayPause, modifier = Modifier.fillMaxSize()) {
                            if (playbackState.isBuffering) CircularProgressIndicator(Modifier.size(32.dp), color = TvColors.FocusContentDark, strokeWidth = 3.dp) else Icon(if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (playbackState.isPlaying) "Tạm dừng" else "Phát", tint = TvColors.FocusContentDark, modifier = Modifier.size(36.dp))
                        }
                    }
                    IconButton(onClick = onSeekNext) { Icon(Icons.Rounded.SkipNext, "Bài tiếp", tint = TvColors.FocusWhite, modifier = Modifier.size(34.dp)) }
                    IconButton(onClick = onCycleRepeat) { Icon(if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else AppIcons.Repeat, "Lặp lại", tint = if (playbackState.repeatMode != RepeatMode.OFF) TvColors.Primary else TvColors.TextSecondary) }
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSeekBackward10s) { Icon(Icons.Rounded.Replay10, "-10s", tint = TvColors.TextSecondary) }
                    TextButton(onClick = onCycleSpeed) { Text(String.format(Locale.US, "%.2gx", playbackState.playbackSpeed).replace(".00", ""), color = if (playbackState.playbackSpeed != 1f) TvColors.Primary else TvColors.TextSecondary) }
                    IconButton(onClick = onToggleMute) { Icon(if (playbackState.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Âm thanh", tint = if (playbackState.isMuted) TvColors.Error else TvColors.TextSecondary) }
                    MobileSleepTimerButton(progressFlow, onCycleSleepTimer)
                    com.example.tvmusic.ui.lyrics.TranslateButton(playbackState.currentTrack, resolvedLyrics)
                    IconButton(onClick = onSeekForward10s) { Icon(Icons.Rounded.Forward10, "+10s", tint = TvColors.TextSecondary) }
                }
                // Bài kế tiếp (đúng cả khi đang trộn bài); chạm để phát ngay
                playbackState.queue.getOrNull(playbackState.nextIndex)?.let { next ->
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(TvColors.SurfaceVariant)
                            .clickable { onPlayQueueIndex(playbackState.nextIndex) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TIẾP THEO", style = MaterialTheme.typography.labelSmall, color = TvColors.Primary)
                            Text("${next.title} · ${next.artist}", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.ChevronRight, "Phát bài tiếp theo", tint = TvColors.TextSecondary)
                    }
                }
            }
        }
    }
}

/** Thanh tua + mốc thời gian: chỉ phần này recompose theo tiến độ, không kéo theo cả màn hình. */
@Composable
private fun MobileSeekBar(progressFlow: StateFlow<PlaybackProgress>, isBuffering: Boolean, onSeekTo: (Long) -> Unit) {
    val playback by progressFlow.collectAsStateWithLifecycle()
    val duration = playback.durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var sliderPos by remember { mutableFloatStateOf(0f) }
    val activePos = if (isDragging) sliderPos else (playback.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Slider(
        value = activePos, onValueChange = { isDragging = true; sliderPos = it },
        onValueChangeFinished = { isDragging = false; onSeekTo((sliderPos * duration).toLong()) },
        colors = SliderDefaults.colors(thumbColor = TvColors.FocusWhite, activeTrackColor = TvColors.FocusWhite, inactiveTrackColor = Color(0xFF444444))
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatTrackDuration(if (isDragging) (sliderPos * duration).toLong() else playback.positionMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
        Text(if (isBuffering) "Đang nạp..." else formatTrackDuration(playback.durationMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
    }
}

@Composable
private fun MobileSleepTimerButton(progressFlow: StateFlow<PlaybackProgress>, onCycleSleepTimer: () -> Unit) {
    val progressState = progressFlow.collectAsStateWithLifecycle()
    val remaining by remember { derivedStateOf { progressState.value.sleepTimerRemainingMs } }
    TextButton(onClick = onCycleSleepTimer) {
        Text(remaining?.let { formatTrackDuration(it) } ?: "Hẹn giờ", color = if (remaining != null) TvColors.Primary else TvColors.TextSecondary)
    }
}

@Composable
private fun MobileLyricsBox(resolvedLyrics: String?, progressFlow: StateFlow<PlaybackProgress>, track: Track?) {
    Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(14.dp)).background(Color(0xFF1C1F28)).padding(16.dp)) {
        if (resolvedLyrics.isNullOrBlank()) {
            com.example.tvmusic.ui.lyrics.LyricsFinder(track)
        } else {
            val lrcLines = remember(resolvedLyrics) { parseLrcLyrics(resolvedLyrics) }
            if (lrcLines.isNotEmpty()) {
                val progressState = progressFlow.collectAsStateWithLifecycle()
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
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(lrcLines, key = { idx, item -> "${idx}_${item.timeMs}" }) { idx, line ->
                        val active = idx == activeIdx
                        Text(line.text, style = if (active) MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyLarge, color = if (active) TvColors.FocusWhite else Color(0x99FFFFFF))
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Text(resolvedLyrics, style = MaterialTheme.typography.bodyLarge, color = TvColors.FocusWhite) }
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileNowPlayingPreview() {
    val track = Track("1", "1", "Dạ Khúc Cho Tình Nhân (Master 24-bit)", "Nhạc Vàng • FLAC", "Nhạc Vàng", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    MobileMusicTheme { MobileNowPlayingScreen(PlaybackState(track, listOf(track), 0, isPlaying = true), MutableStateFlow(PlaybackProgress(82_000L, 240_000L)), null, setOf("1"), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }
}
