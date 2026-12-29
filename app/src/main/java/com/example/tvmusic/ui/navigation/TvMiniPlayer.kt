package com.example.tvmusic.ui.navigation

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.theme.TvColors

/** Thanh phát nhỏ ở đáy màn hình TV: chọn vào tên bài để mở màn Đang phát. */
@Composable
fun TvMiniPlayer(track: Track, isPlaying: Boolean, onOpen: () -> Unit, onTogglePlayPause: () -> Unit, onNext: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 40.dp, top = 6.dp, bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onOpen,
            modifier = Modifier.weight(1f),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TvColors.SurfaceVariant,
                contentColor = TvColors.TextPrimary,
                focusedContainerColor = TvColors.FocusWhite,
                focusedContentColor = TvColors.FocusContentDark
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(track.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE))
                Text(track.artist, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = onTogglePlayPause) { Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "Phát / Tạm dừng") }
        IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, "Bài tiếp") }
    }
}
