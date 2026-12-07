package com.example.tvmusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.tv.material3.Glow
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
    cardWidth: Dp = 196.dp
) {
    val shape = RoundedCornerShape(14.dp)

    Card(
        onClick = onClick,
        modifier = modifier.width(cardWidth),
        shape = CardDefaults.shape(shape = shape),
        colors = CardDefaults.colors(
            containerColor = TvColors.Surface,
            contentColor = TvColors.TextPrimary,
            focusedContainerColor = TvColors.SurfaceVariant,
            focusedContentColor = TvColors.TextPrimary
        ),
        scale = CardDefaults.scale(focusedScale = 1.06f),
        border = CardDefaults.border(
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary),
                shape = shape
            )
        ),
        glow = CardDefaults.glow(
            focusedGlow = Glow(
                elevationColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.40f),
                elevation = 16.dp
            )
        )
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            TvArtworkImage(
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                isLive = track.isLive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                cornerRadius = 10.dp,
                targetSizePx = 360
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlayingNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(TvColors.SurfaceVariant)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = track.source.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1
                    )
                }

                if (isPlayingNow) {
                    Text(
                        text = "Đang phát",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TrackCardPreview() {
    val sampleTracks = listOf(
        Track(
            id = "radio_xone",
            sourceId = "xone",
            title = "Xone FM Vietnam",
            artist = "Vietnam • AAC • 128 kbps",
            album = "Phát trực tiếp",
            artworkUrl = null,
            streamUrl = "https://example.com/xone.m3u8",
            durationMs = 0L,
            source = MusicSource.RADIO_BROWSER,
            isLive = true
        ),
        Track(
            id = "audius_1",
            sourceId = "1",
            title = "Midnight Saigon Lofi",
            artist = "V-Indie Producer",
            album = "Electronic",
            artworkUrl = null,
            streamUrl = "https://example.com/audius.mp3",
            durationMs = 215_000L,
            source = MusicSource.AUDIUS,
            isLive = false
        )
    )

    TvMusicTheme {
        Row(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 48.dp, vertical = 27.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            TrackCard(
                track = sampleTracks[0],
                onClick = {},
                isPlayingNow = true
            )
            TrackCard(
                track = sampleTracks[1],
                onClick = {}
            )
        }
    }
}
