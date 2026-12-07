package com.example.tvmusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun SectionRow(
    section: HomeSection,
    currentPlayingTrackId: String?,
    onTrackClick: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    firstItemFocusRequester: FocusRequester? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = TvOverscan.Horizontal)) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!section.subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = section.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val cardWidth = if (section.style == SectionStyle.RADIO_STATION_ROW) 216.dp else 196.dp

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .focusRestorer(),
            contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            itemsIndexed(
                items = section.tracks,
                key = { _, track -> "${section.id}_${track.id}" }
            ) { index, track ->
                val itemModifier = if (index == 0 && firstItemFocusRequester != null) {
                    Modifier.focusRequester(firstItemFocusRequester)
                } else {
                    Modifier
                }

                TrackCard(
                    track = track,
                    onClick = { onTrackClick(track, section.tracks) },
                    modifier = itemModifier,
                    isPlayingNow = track.id == currentPlayingTrackId,
                    cardWidth = cardWidth
                )
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun SectionRowPreview() {
    val sampleTracks = (1..5).map { index ->
        Track(
            id = "track_$index",
            sourceId = "$index",
            title = "Kênh Radio Việt Nam #$index",
            artist = "Vietnam • MP3 • 128 kbps",
            album = "Phát trực tiếp",
            artworkUrl = null,
            streamUrl = "https://example.com/stream$index.mp3",
            durationMs = 0L,
            source = MusicSource.RADIO_BROWSER,
            isLive = true
        )
    }

    val sampleSection = HomeSection(
        id = "vn_radio",
        title = "Radio Việt Nam 24/7",
        subtitle = "VOV, Xone FM, VOH & các kênh phát trực tiếp",
        source = MusicSource.RADIO_BROWSER,
        style = SectionStyle.RADIO_STATION_ROW,
        tracks = sampleTracks
    )

    TvMusicTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = TvOverscan.Vertical)
        ) {
            SectionRow(
                section = sampleSection,
                currentPlayingTrackId = "track_1",
                onTrackClick = { _, _ -> }
            )
        }
    }
}
