package com.example.tvmusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun TrackCard(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPlayingNow: Boolean = false,
    cardWidth: Dp = 256.dp
) {
    val shape = RoundedCornerShape(12.dp)
    val badgeLabel = when {
        track.isLive -> null
        !track.formatLabel.isNullOrBlank() -> track.formatLabel
        track.durationMs > 0L -> formatTrackDuration(track.durationMs)
        else -> null
    }

    Card(
        onClick = onClick,
        modifier = modifier.width(cardWidth),
        shape = CardDefaults.shape(shape = shape),
        colors = CardDefaults.colors(
            containerColor = TvColors.Surface,
            contentColor = TvColors.TextPrimary,
            focusedContainerColor = TvColors.SurfaceVariant,
            focusedContentColor = TvColors.FocusWhite
        ),
        scale = CardDefaults.scale(focusedScale = 1.04f),
        border = CardDefaults.border(focusedBorder = Border(border = BorderStroke(2.5.dp, TvColors.FocusWhite), shape = shape))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            TvArtworkImage(
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                isLive = track.isLive,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                cornerRadius = 8.dp,
                targetSizePx = 280,
                source = track.source,
                bottomRightLabel = badgeLabel
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlayingNow) TvColors.Primary else TvColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = TvColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(TvColors.SurfaceVariant).padding(horizontal = 6.dp, vertical = 2.dp)) {
                    Text(
                        text = track.source.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (track.source == MusicSource.GOOGLE_DRIVE) TvColors.Secondary else TvColors.TextSecondary,
                        maxLines = 1
                    )
                }
                if (isPlayingNow) {
                    Text(text = "● Đang phát", style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
                }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TrackCardPreview() {
    val t1 = Track("radio_xone", "xone", "Xone FM Vietnam 24/7", "Vietnam • AAC • 128 kbps", "Live", null, "https://example.com/xone.m3u8", 0L, MusicSource.RADIO_BROWSER, isLive = true)
    val t2 = Track("gdrive_1", "1", "Chiều Nay Không Có Mưa Bay (24-bit)", "Kho Drive • FLAC • 42.5 MB", "Lossless", null, "https://example.com/1.flac", 265_000L, MusicSource.GOOGLE_DRIVE, isLive = false, formatLabel = "FLAC")
    TvMusicTheme {
        Row(modifier = Modifier.background(TvColors.Background).padding(horizontal = 48.dp, vertical = 27.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            TrackCard(track = t1, onClick = {}, isPlayingNow = true)
            TrackCard(track = t2, onClick = {})
        }
    }
}
