package com.example.tvmusic.ui.mobile.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.basicMarquee
import com.example.tvmusic.ui.theme.artworkToneBrush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import com.example.tvmusic.domain.model.MusicSource
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.domain.model.PlaybackProgress
import com.example.tvmusic.domain.model.PlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.updater.UpdateUiState
import java.io.File
import java.util.Locale

@Composable
fun MobileArtworkImage(
    artworkUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 8.dp,
    targetSizePx: Int = 280,
    badgeLabel: String? = null,
    embeddedArtwork: ByteArray? = null,
    toneKey: String? = contentDescription
) {
    val context = LocalContext.current
    val modelData: Any? = embeddedArtwork ?: artworkUrl?.takeIf { it.isNotBlank() }
    val request = remember(modelData, targetSizePx) {
        modelData?.let {
            ImageRequest.Builder(context).data(it).size(targetSizePx, targetSizePx).allowRgb565(true).build()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(artworkToneBrush(toneKey)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = TvColors.Primary.copy(alpha = 0.7f),
            modifier = Modifier.size(30.dp)
        )
        if (request != null) {
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!badgeLabel.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(text = badgeLabel, style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
            }
        }
    }
}

@Composable
fun MobileTrackCard(
    track: Track,
    isPlayingNow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(152.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp)
    ) {
        MobileArtworkImage(
            artworkUrl = track.artworkUrl,
            contentDescription = track.title,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            cornerRadius = 8.dp,
            targetSizePx = 300,
            badgeLabel = track.formatLabel
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleMedium,
            color = if (isPlayingNow) TvColors.Primary else TvColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodyMedium,
            color = TvColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MobileTrackListItem(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indexLabel: String? = null,
    isPlayingNow: Boolean = false,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val actions = LocalTrackActions.current
    var showMenu by remember { mutableStateOf(false) }
    if (showMenu && actions != null) TrackMenuSheet(track, actions, isFavorite, onToggleFavorite) { showMenu = false }
    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isPlayingNow) Color(0xFF1F2B23) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = { showMenu = actions != null })
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isPlayingNow) {
            Icon(Icons.Rounded.GraphicEq, null, tint = TvColors.Primary, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(10.dp))
        } else if (!indexLabel.isNullOrBlank()) {
            Text(indexLabel, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, modifier = Modifier.width(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }

        MobileArtworkImage(track.artworkUrl, track.title, Modifier.size(48.dp), cornerRadius = 6.dp, targetSizePx = 140, toneKey = track.album)
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlayingNow) TvColors.Primary else TvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!track.formatLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(TvColors.SurfaceVariant)
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(track.formatLabel, style = MaterialTheme.typography.labelMedium, color = TvColors.TextPrimary)
                    }
                }
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TvColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (onToggleFavorite != null) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Yêu thích",
                    tint = if (isFavorite) TvColors.Primary else TvColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun MobileMiniPlayerBar(
    playbackState: PlaybackState,
    progressFlow: StateFlow<PlaybackProgress>,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onOpenNowPlaying),
        color = Color(0xFF282828),
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MobileArtworkImage(
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(42.dp),
                    cornerRadius = 6.dp,
                    targetSizePx = 120,
                    embeddedArtwork = playbackState.embeddedArtwork
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TvColors.TextPrimary,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
                    )
                    Text(
                        text = buildList {
                            add(track.album.ifBlank { "Google Drive" })
                            track.formatLabel?.let(::add)
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Tạm dừng" else "Phát",
                        tint = TvColors.FocusWhite,
                        modifier = Modifier.size(28.dp)
                    )
                }
                IconButton(onClick = onSeekNext) {
                    Icon(Icons.Rounded.SkipNext, "Bài tiếp", tint = TvColors.TextSecondary)
                }
            }
            MiniProgressBar(progressFlow)
        }
    }
}

/** Vẽ tiến độ ở pha draw (drawBehind) nên không gây recompose mỗi nhịp cập nhật. */
@Composable
private fun MiniProgressBar(progressFlow: StateFlow<PlaybackProgress>) {
    val progressState = progressFlow.collectAsStateWithLifecycle()
    Box(
        modifier = Modifier.fillMaxWidth().height(2.dp).padding(horizontal = 8.dp).background(Color(0xFF444444))
            .drawBehind {
                val p = progressState.value
                val fraction = (p.positionMs.toFloat() / p.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                drawRect(color = TvColors.FocusWhite, size = Size(size.width * fraction, size.height))
            }
    )
}

@Composable
fun MobileUpdateBanner(
    state: UpdateUiState,
    onDownload: (String, String) -> Unit,
    onInstall: (File, String) -> Unit,
    onRetryCheck: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (state == UpdateUiState.Idle) return
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TvColors.PrimaryContainer)
            .border(BorderStroke(1.dp, TvColors.Primary), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.SystemUpdate, null, tint = TvColors.Primary, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                when (state) {
                    UpdateUiState.Checking -> Text("Đang kiểm tra bản cập nhật...", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                    is UpdateUiState.UpToDate -> Text("Đang ở bản mới nhất (${state.currentVersion}).", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                    is UpdateUiState.Available -> {
                        val mb = if (state.sizeBytes > 0L) String.format(Locale.US, " • %.1f MB", state.sizeBytes / (1024.0 * 1024.0)) else ""
                        Text("Có bản mới ${state.versionName}$mb", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                        if (state.releaseNotes.isNotBlank()) Text(state.releaseNotes, style = MaterialTheme.typography.bodyMedium, color = TvColors.OnPrimaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    is UpdateUiState.Downloading -> Text("Đang tải ${state.versionName}: ${state.progressPercent}%", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                    is UpdateUiState.PermissionRequired -> Text("Bật 'Cho phép từ nguồn này' rồi bấm Cài đặt ngay.", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                    is UpdateUiState.ReadyToInstall -> Text("Đã tải xong ${state.versionName}!", style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary)
                    is UpdateUiState.Error -> Text(state.message, style = MaterialTheme.typography.bodyMedium, color = TvColors.Error)
                    UpdateUiState.Idle -> Unit
                }
            }
            if (state !is UpdateUiState.Downloading) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Close, "Ẩn", tint = TvColors.TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        when (state) {
            is UpdateUiState.Available -> Button(
                onClick = { onDownload(state.versionName, state.apkUrl) },
                colors = ButtonDefaults.buttonColors(containerColor = TvColors.Primary, contentColor = TvColors.OnPrimary)
            ) {
                Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Tải & Cài đặt ngay")
            }
            is UpdateUiState.PermissionRequired -> Button(onClick = { onInstall(state.apkFile, state.versionName) }) { Text("Cài đặt ngay") }
            is UpdateUiState.ReadyToInstall -> Button(onClick = { onInstall(state.apkFile, state.versionName) }) { Text("Cài đặt ngay") }
            is UpdateUiState.Error -> Button(onClick = onRetryCheck) { Text("Thử lại") }
            is UpdateUiState.Downloading -> Box(modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)).background(TvColors.Surface)) {
                Box(modifier = Modifier.fillMaxWidth((state.progressPercent / 100f).coerceIn(0f, 1f)).fillMaxHeight().background(TvColors.Primary))
            }
            else -> Unit
        }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileComponentsPreview() {
    val track = Track("1", "1", "Diễm Xưa (24-bit Master)", "Nhạc Trịnh • FLAC", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    MobileMusicTheme {
        Column(modifier = Modifier.background(TvColors.Background).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MobileTrackListItem(track = track, onClick = {}, indexLabel = "01", isPlayingNow = true, isFavorite = true, onToggleFavorite = {})
            MobileMiniPlayerBar(PlaybackState(currentTrack = track, isPlaying = true), MutableStateFlow(PlaybackProgress(80_000L, 240_000L)), {}, {}, {})
        }
    }
}
