package com.example.tvmusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme
import java.util.Locale

@Composable
fun TvTrackListItem(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    indexLabel: String? = null,
    isPlayingNow: Boolean = false,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(10.dp)
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.weight(1f),
            shape = ClickableSurfaceDefaults.shape(shape = shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (isPlayingNow) Color(0xFF1F2B23) else TvColors.Surface,
                contentColor = TvColors.TextPrimary,
                focusedContainerColor = TvColors.SurfaceVariant,
                focusedContentColor = TvColors.FocusWhite
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
            border = ClickableSurfaceDefaults.border(
                border = if (isPlayingNow) Border(BorderStroke(1.dp, TvColors.Primary.copy(alpha = 0.6f)), shape = shape) else Border.None,
                focusedBorder = Border(border = BorderStroke(2.dp, TvColors.FocusWhite), shape = shape)
            )
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (isPlayingNow) {
                    Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, tint = TvColors.Primary, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                } else if (!indexLabel.isNullOrBlank()) {
                    Text(text = indexLabel, style = MaterialTheme.typography.labelLarge, color = TvColors.TextSecondary, modifier = Modifier.width(28.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                }
                TvArtworkImage(track.artworkUrl, track.title, false, Modifier.size(44.dp), 6.dp, 120, false, track.source, bottomRightLabel = null, toneKey = track.album)
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = track.title, style = MaterialTheme.typography.titleMedium, color = if (isPlayingNow) TvColors.Primary else TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(text = track.artist, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(modifier = Modifier.width(12.dp))
                if (isPlayingNow) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.PrimaryContainer).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text(text = "ĐANG PHÁT", style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }
                if (!track.formatLabel.isNullOrBlank()) {
                    Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.SurfaceVariant).padding(horizontal = 8.dp, vertical = 3.dp)) {
                        Text(text = track.formatLabel, style = MaterialTheme.typography.labelMedium, color = TvColors.TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Text(text = formatTrackDuration(track.durationMs), style = MaterialTheme.typography.labelLarge, color = TvColors.TextSecondary)
            }
        }
        if (onToggleFavorite != null) {
            IconButton(
                onClick = onToggleFavorite,
                colors = IconButtonDefaults.colors(containerColor = TvColors.Surface, contentColor = if (isFavorite) TvColors.Primary else TvColors.TextSecondary, focusedContainerColor = TvColors.FocusWhite, focusedContentColor = TvColors.FocusContentDark)
            ) {
                Icon(imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = if (isFavorite) "Bỏ yêu thích" else "Thêm yêu thích")
            }
        }
    }
}

fun formatTrackDuration(durationMs: Long): String {
    if (durationMs <= 0L) return "--:--"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    else String.format(Locale.US, "%02d:%02d", minutes, seconds)
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvTrackListItemPreview() {
    val sampleTrack = Track("gdrive_101", "101", "Bài Thánh Ca Buồn (Lossless 24-bit)", "Bolero • 45.2 MB", "Bolero", null, "https://example.com/1.flac", 245_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    TvMusicTheme {
        Column(modifier = Modifier.background(TvColors.Background).padding(horizontal = 48.dp, vertical = 27.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TvTrackListItem(sampleTrack, {}, indexLabel = "01", isPlayingNow = true, isFavorite = true, onToggleFavorite = {})
            TvTrackListItem(sampleTrack.copy(id = "gdrive_102", title = "Diễm Xưa", formatLabel = "WAV"), {}, indexLabel = "02", isPlayingNow = false, isFavorite = false, onToggleFavorite = {})
        }
    }
}
