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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.RepeatMode
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.formatTrackDuration
import com.example.tvmusic.ui.mobile.components.MobileArtworkImage
import com.example.tvmusic.ui.mobile.components.MobileTrackListItem
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.nowplaying.NowPlayingViewModel
import com.example.tvmusic.ui.screens.nowplaying.parseLrcLyrics
import com.example.tvmusic.ui.theme.TvColors
import java.util.Locale

@Composable
fun MobileNowPlayingRoute(
    onBack: () -> Unit,
    viewModel: NowPlayingViewModel = hiltViewModel()
) {
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val sidecarLyrics by viewModel.sidecarLyrics.collectAsStateWithLifecycle()

    MobileNowPlayingScreen(
        playbackState = playbackState,
        sidecarLyrics = sidecarLyrics,
        favoriteIds = favoriteIds,
        onBack = onBack,
        onTogglePlayPause = viewModel::togglePlayPause,
        onSeekTo = viewModel::seekTo,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MobileNowPlayingScreen(
    playbackState: PlaybackState,
    sidecarLyrics: String?,
    favoriteIds: Set<String>,
    onBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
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

    // 0 = Đang phát, 1 = Lời bài hát, 2 = Danh sách
    var selectedSection by remember { mutableIntStateOf(0) }
    val bgBrush = Brush.verticalGradient(listOf(Color(0xFF162844), TvColors.Background))

    Column(modifier = modifier.fillMaxSize().background(bgBrush)) {
        TopAppBar(
            title = {
                Text(
                    text = currentTrack?.album?.ifBlank { "Google Drive" } ?: "Đang phát",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Thu gọn", tint = TvColors.TextPrimary, modifier = Modifier.size(30.dp))
                }
            },
            actions = {
                currentTrack?.let { track ->
                    val isFav = track.id in favoriteIds
                    IconButton(onClick = { onToggleFavorite(track) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Yêu thích",
                            tint = if (isFav) TvColors.Error else TvColors.TextPrimary
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent, titleContentColor = TvColors.TextSecondary)
        )

        if (currentTrack == null) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Chưa có bài hát nào đang phát.", style = MaterialTheme.typography.titleLarge, color = TvColors.TextSecondary)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                listOf("Đang phát", "Lời bài hát", "Danh sách (${playbackState.queue.size})").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TvColors.Primary,
                            selectedLabelColor = TvColors.OnPrimary,
                            containerColor = TvColors.Surface,
                            labelColor = TvColors.TextPrimary
                        )
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)) {
                when (selectedSection) {
                    0 -> Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MobileArtworkImage(
                            artworkUrl = currentTrack.artworkUrl,
                            contentDescription = currentTrack.title,
                            modifier = Modifier.size(256.dp),
                            cornerRadius = 20.dp,
                            targetSizePx = 512,
                            embeddedArtwork = playbackState.embeddedArtwork
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(currentTrack.title, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(currentTrack.artist, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextSecondary, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(10.dp))
                        val badgeText = buildList {
                            currentTrack.formatLabel?.let(::add)
                            currentTrack.fileSizeBytes?.let { add(String.format(Locale.US, "%.1f MB", it / (1024.0 * 1024.0))) }
                        }.joinToString(" • ")
                        if (badgeText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(TvColors.BadgeHiRes)
                                    .border(BorderStroke(1.dp, TvColors.BorderMuted), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(badgeText, style = MaterialTheme.typography.labelLarge, color = TvColors.Primary)
                            }
                        }
                    }

                    1 -> MobileLyricsBox(resolvedLyrics = resolvedLyrics, currentPositionMs = playbackState.currentPositionMs)

                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(playbackState.queue, key = { idx, item -> "${idx}_${item.id}" }) { index, track ->
                            MobileTrackListItem(
                                track = track,
                                indexLabel = (index + 1).toString().padStart(2, '0'),
                                isPlayingNow = index == playbackState.currentIndex,
                                onClick = { onPlayQueueIndex(index) }
                            )
                        }
                    }
                }
            }

            playbackState.errorMessage?.let { err ->
                Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(err, style = MaterialTheme.typography.bodyMedium, color = TvColors.Error, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Button(onClick = onClearError) { Text("Đóng") }
                }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
                val duration = playbackState.durationMs.coerceAtLeast(1L)
                var isDragging by remember { mutableStateOf(false) }
                var sliderPos by remember { mutableFloatStateOf(0f) }
                val activePos = if (isDragging) sliderPos else (playbackState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

                Slider(
                    value = activePos,
                    onValueChange = { isDragging = true; sliderPos = it },
                    onValueChangeFinished = {
                        isDragging = false
                        onSeekTo((sliderPos * duration).toLong())
                    },
                    colors = SliderDefaults.colors(thumbColor = TvColors.Primary, activeTrackColor = TvColors.Primary, inactiveTrackColor = TvColors.SurfaceVariant)
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTrackDuration(if (isDragging) (sliderPos * duration).toLong() else playbackState.currentPositionMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
                    Text(if (playbackState.isBuffering) "Đang nạp..." else formatTrackDuration(playbackState.durationMs), style = MaterialTheme.typography.labelMedium, color = TvColors.TextSecondary)
                }

                Spacer(Modifier.height(10.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleShuffle) {
                        Icon(Icons.Rounded.Shuffle, "Trộn bài", tint = if (playbackState.shuffleEnabled) TvColors.Primary else TvColors.TextSecondary)
                    }
                    IconButton(onClick = onSeekPrevious) {
                        Icon(Icons.Rounded.SkipPrevious, "Bài trước", tint = TvColors.TextPrimary, modifier = Modifier.size(32.dp))
                    }
                    Box(
                        modifier = Modifier.size(64.dp).clip(CircleShape).background(TvColors.Primary),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = onTogglePlayPause, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Tạm dừng" else "Phát",
                                tint = TvColors.OnPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    IconButton(onClick = onSeekNext) {
                        Icon(Icons.Rounded.SkipNext, "Bài tiếp", tint = TvColors.TextPrimary, modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = onCycleRepeat) {
                        Icon(
                            imageVector = if (playbackState.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = "Lặp lại",
                            tint = if (playbackState.repeatMode != RepeatMode.OFF) TvColors.Primary else TvColors.TextSecondary
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSeekBackward10s) { Icon(Icons.Rounded.Replay10, "-10s", tint = TvColors.TextSecondary) }
                    Button(
                        onClick = onCycleSpeed,
                        colors = ButtonDefaults.buttonColors(containerColor = TvColors.Surface, contentColor = if (playbackState.playbackSpeed != 1f) TvColors.Primary else TvColors.TextSecondary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Speed, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(String.format(Locale.US, "%.2gx", playbackState.playbackSpeed).replace(".00", ""))
                    }
                    IconButton(onClick = onToggleMute) {
                        Icon(if (playbackState.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, "Âm thanh", tint = if (playbackState.isMuted) TvColors.Error else TvColors.TextSecondary)
                    }
                    Button(
                        onClick = onCycleSleepTimer,
                        colors = ButtonDefaults.buttonColors(containerColor = TvColors.Surface, contentColor = if (playbackState.sleepTimerRemainingMs != null) TvColors.Primary else TvColors.TextSecondary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Rounded.Bedtime, null, Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(playbackState.sleepTimerRemainingMs?.let { formatTrackDuration(it) } ?: "Hẹn giờ")
                    }
                    IconButton(onClick = onSeekForward10s) { Icon(Icons.Rounded.Forward10, "+10s", tint = TvColors.TextSecondary) }
                }
            }
        }
    }
}

@Composable
private fun MobileLyricsBox(resolvedLyrics: String?, currentPositionMs: Long) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(TvColors.Surface.copy(alpha = 0.85f))
            .border(BorderStroke(1.dp, TvColors.BorderMuted), shape)
            .padding(16.dp)
    ) {
        if (resolvedLyrics.isNullOrBlank()) {
            Text(
                text = "Chưa có lời bài hát.\nHãy đặt file .lrc hoặc .txt cùng tên trong thư mục Google Drive.",
                style = MaterialTheme.typography.bodyLarge,
                color = TvColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val lrcLines = remember(resolvedLyrics) { parseLrcLyrics(resolvedLyrics) }
            if (lrcLines.isNotEmpty()) {
                val activeIdx = remember(lrcLines, currentPositionMs) {
                    var idx = 0
                    for (i in lrcLines.indices) {
                        if (lrcLines[i].timeMs <= currentPositionMs) idx = i else break
                    }
                    idx
                }
                val listState = rememberLazyListState()
                LaunchedEffect(activeIdx) { runCatching { listState.animateScrollToItem((activeIdx - 2).coerceAtLeast(0)) } }
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    itemsIndexed(lrcLines, key = { idx, item -> "${idx}_${item.timeMs}" }) { idx, line ->
                        val active = idx == activeIdx
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (active) Icon(Icons.Rounded.Lyrics, null, tint = TvColors.Primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = line.text,
                                style = if (active) MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodyLarge,
                                color = if (active) TvColors.FocusWhite else TvColors.TextSecondary.copy(alpha = 0.65f)
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Text(resolvedLyrics, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextPrimary)
                }
            }
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileNowPlayingPreview() {
    val track = Track("1", "1", "Dạ Khúc Cho Tình Nhân (Master 24-bit)", "Nhạc Vàng • FLAC", "Nhạc Vàng", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC", fileSizeBytes = 48_500_000L)
    MobileMusicTheme {
        MobileNowPlayingScreen(PlaybackState(track, listOf(track), 0, isPlaying = true, currentPositionMs = 82_000L, durationMs = 240_000L), null, setOf("1"), {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})
    }
}
