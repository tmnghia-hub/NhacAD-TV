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
import com.example.tvmusic.ui.theme.TvColors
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
            Text(text = section.title, style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
            if (!section.subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = section.subtitle, style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth().focusRestorer(),
            contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            itemsIndexed(
                items = section.tracks,
                key = { _, track -> "${section.id}_${track.id}" },
                contentType = { _, _ -> "youtube_track_card" }
            ) { index, track ->
                val itemModifier = if (index == 0 && firstItemFocusRequester != null) Modifier.focusRequester(firstItemFocusRequester) else Modifier
                TrackCard(track = track, onClick = { onTrackClick(track, section.tracks) }, modifier = itemModifier, isPlayingNow = track.id == currentPlayingTrackId, cardWidth = 252.dp)
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun SectionRowPreview() {
    val sampleTracks = (1..4).map { Track("gdrive_$it", "$it", "Bài hát Lossless #$it", "Nhạc Trịnh • FLAC", "Nhạc Trịnh", null, "https://example.com/$it.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC") }
    val sampleSection = HomeSection("nhac_trinh", "Nhạc Trịnh (Google Drive)", "4 bài hát", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, sampleTracks)
    TvMusicTheme {
        Column(modifier = Modifier.background(TvColors.Background).padding(vertical = TvOverscan.Vertical)) {
            SectionRow(sampleSection, "gdrive_1", { _, _ -> })
        }
    }
}
