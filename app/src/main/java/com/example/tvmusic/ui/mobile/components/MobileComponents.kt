package com.example.tvmusic.ui.mobile.components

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.formatTrackDuration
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
    cornerRadius: Dp = 10.dp,
    targetSizePx: Int = 280,
    badgeLabel: String? = null,
    embeddedArtwork: ByteArray? = null
) {
    val context = LocalContext.current
    val modelData: Any? = embeddedArtwork ?: artworkUrl?.takeIf { it.isNotBlank() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(listOf(TvColors.SurfaceVariant, TvColors.Surface))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = TvColors.Primary.copy(alpha = 0.65f),
            modifier = Modifier.size(32.dp)
        )
        if (modelData != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(modelData)
                    .size(targetSizePx, targetSizePx)
                    .allowRgb565(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!badgeLabel.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xD90A101D))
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
    Card(
        onClick = onClick,
        modifier = modifier.width(156.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = TvColors.Surface, contentColor = TvColors.TextPrimary),
        border = if (isPlayingNow) BorderStroke(1.5.dp, TvColors.Primary) else null
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            MobileArtworkImage(
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                cornerRadius = 10.dp,
                targetSizePx = 280,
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
}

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
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (isPlayingNow) TvColors.SurfaceVariant else TvColors.Surface)
            .then(if (isPlayingNow) Modifier.border(BorderStroke(1.dp, TvColors.Primary.copy(alpha = 0.6f)), shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isPlayingNow) {
            Icon(Icons.Rounded.GraphicEq, null, tint = TvColors.Primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(10.dp))
        } else if (!indexLabel.isNullOrBlank()) {
            Text(indexLabel, style = MaterialTheme.typography.labelLarge, color = TvColors.TextSecondary, modifier = Modifier.width(24.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }

        MobileArtworkImage(track.artworkUrl, track.title, Modifier.size(46.dp), cornerRadius = 8.dp, targetSizePx = 140)
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlayingNow) TvColors.Primary else TvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = TvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (!track.formatLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.BadgeHiRes).padding(horizontal = 6.dp, vertical = 2.dp)) {
                Text(track.formatLabel, style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
            }
        }

        if (onToggleFavorite != null) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Yêu thích",
                    tint = if (isFavorite) TvColors.Error else TvColors.TextSecondary
                )
            }
        }
    }
}

@Composable
fun MobileMiniPlayerBar(
    playbackState: PlaybackState,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack ?: return
    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val progress = (playbackState.currentPositionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenNowPlaying),
        color = TvColors.SurfaceVariant,
        tonalElevation = 4.dp,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TvColors.BorderMuted)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MobileArtworkImage(
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 8.dp,
                    targetSizePx = 120,
                    embeddedArtwork = playbackState.embeddedArtwork
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(track.title, style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = buildList {
                            add(track.album.ifBlank { "Google Drive" })
                            track.formatLabel?.let(::add)
                        }.joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TvColors.Primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onTogglePlayPause) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Tạm dừng" else "Phát",
                        tint = TvColors.Primary
                    )
                }
                IconButton(onClick = onSeekNext) {
                    Icon(Icons.Rounded.SkipNext, "Bài tiếp", tint = TvColors.TextPrimary)
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(2.5.dp).background(TvColors.Surface)) {
                Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().background(TvColors.Primary))
            }
        }
    }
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
    val shape = RoundedCornerShape(14.dp)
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
            MobileMiniPlayerBar(PlaybackState(currentTrack = track, isPlaying = true, currentPositionMs = 80_000L, durationMs = 240_000L), {}, {}, {})
        }
    }
}
