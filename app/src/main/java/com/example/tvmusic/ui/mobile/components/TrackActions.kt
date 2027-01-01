package com.example.tvmusic.ui.mobile.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.theme.TvColors

class TrackActions(val playNext: (Track) -> Unit, val addToQueue: (Track) -> Unit, val openAlbum: (Track) -> Unit)

val LocalTrackActions = staticCompositionLocalOf<TrackActions?> { null }

/** Menu hiện khi nhấn giữ một bài hát. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackMenuSheet(track: Track, actions: TrackActions, isFavorite: Boolean, onToggleFavorite: (() -> Unit)?, onDismiss: () -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    if (choosing) {
        com.example.tvmusic.ui.components.AddToPlaylistDialog(track, onDismiss)
        return
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = TvColors.SurfaceElevated) {
        Column(Modifier.padding(bottom = 24.dp)) {
            Text(track.title, style = MaterialTheme.typography.titleMedium, color = TvColors.Primary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            MenuRow("Phát tiếp theo") { actions.playNext(track); onDismiss() }
            MenuRow("Thêm vào hàng đợi") { actions.addToQueue(track); onDismiss() }
            MenuRow("Thêm vào danh sách phát") { choosing = true }
            MenuRow("Xem album") { onDismiss(); actions.openAlbum(track) }
            if (onToggleFavorite != null) MenuRow(if (isFavorite) "Bỏ yêu thích" else "Yêu thích") { onToggleFavorite(); onDismiss() }
        }
    }
}

@Composable
private fun MenuRow(label: String, onClick: () -> Unit) {
    Text(label, style = MaterialTheme.typography.bodyLarge, color = TvColors.TextPrimary, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 24.dp, vertical = 16.dp))
}
