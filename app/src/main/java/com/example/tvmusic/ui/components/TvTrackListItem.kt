package com.example.tvmusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
    val shape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onClick,
            modifier = Modifier.weight(1f),
            shape = ClickableSurfaceDefaults.shape(shape = shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = if (isPlayingNow) TvColors.SurfaceVariant else TvColors.Surface,
                contentColor = TvColors.TextPrimary,
                focusedContainerColor = TvColors.SurfaceVariant,
                focusedContentColor = TvColors.TextPrimary
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1.02f),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    shape = shape
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isPlayingNow) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                } else if (!indexLabel.isNullOrBlank()) {
                    Text(
                        text = indexLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(28.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }

                TvArtworkImage(
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    isLive = track.isLive,
                    modifier = Modifier.size(56.dp),
                    cornerRadius = 8.dp,
                    targetSizePx = 160,
                    showLiveBadge = false
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPlayingNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} • ${track.source.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = if (track.isLive) "LIVE" else formatTrackDuration(track.durationMs),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (track.isLive) TvColors.LiveBadge else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (onToggleFavorite != null) {
            IconButton(
                onClick = onToggleFavorite,
                colors = IconButtonDefaults.colors(
                    containerColor = TvColors.Surface,
                    contentColor = if (isFavorite) TvColors.LiveBadge else TvColors.TextSecondary,
                    focusedContainerColor = MaterialTheme.colorScheme.primary,
                    focusedContentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isFavorite) "Bỏ yêu thích" else "Thêm yêu thích"
                )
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
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvTrackListItemPreview() {
    val sampleTrack = Track(
        id = "jamendo_101",
        sourceId = "101",
        title = "Moonlight Over Hanoi (Acoustic Mix)",
        artist = "Indie Composer",
        album = "Evening Sessions",
        artworkUrl = null,
        streamUrl = "https://example.com/track.mp3",
        durationMs = 245_000L,
        source = MusicSource.JAMENDO,
        isLive = false
    )

    TvMusicTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 48.dp, vertical = 27.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TvTrackListItem(
                track = sampleTrack,
                indexLabel = "01",
                isPlayingNow = true,
                isFavorite = true,
                onClick = {},
                onToggleFavorite = {}
            )
            TvTrackListItem(
                track = sampleTrack.copy(id = "radio_voh", title = "VOH FM 99.9 MHz", isLive = true, source = MusicSource.RADIO_BROWSER),
                indexLabel = "02",
                isPlayingNow = false,
                isFavorite = false,
                onClick = {},
                onToggleFavorite = {}
            )
        }
    }
}
