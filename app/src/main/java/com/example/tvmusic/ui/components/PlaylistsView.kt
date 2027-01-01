package com.example.tvmusic.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.data.local.PlaylistStore
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import com.example.tvmusic.player.PlaybackConnection
import com.example.tvmusic.ui.theme.TvColors
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

private const val MOST_PLAYED = "★ Nghe nhiều"
private const val NEWEST = "✦ Mới thêm"

@HiltViewModel
class PlaylistsViewModel @Inject constructor(
    val store: PlaylistStore,
    repository: MusicRepository,
    private val connection: PlaybackConnection
) : ViewModel() {
    val tracks = repository.observeDriveTracks()
    fun play(list: List<Track>, index: Int) = connection.playQueue(list, index)
    fun currentTrackId(): String? = connection.playbackState.value.currentTrack?.id
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Choice(label: String, detail: String?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        onClick = onClick, modifier = modifier.onFocusChanged { focused = it.isFocused },
        shape = MaterialTheme.shapes.large, color = TvColors.SurfaceVariant,
        border = if (focused) BorderStroke(3.dp, TvColors.FocusWhite) else null
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(label, color = TvColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (detail != null) Text(detail, color = TvColors.TextSecondary, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Mục "Danh sách": Nghe nhiều, Mới thêm và các danh sách tự tạo. Dùng chung cho TV và điện thoại. */
@Composable
fun PlaylistsView(viewModel: PlaylistsViewModel = hiltViewModel()) {
    val data by viewModel.store.data.collectAsStateWithLifecycle()
    val all by viewModel.tracks.collectAsStateWithLifecycle(initialValue = emptyList())
    var open by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf<String?>(null) }

    creating?.let { draft ->
        AlertDialog(
            onDismissRequest = { creating = null },
            title = { Text("Tạo danh sách mới") },
            text = { OutlinedTextField(draft, { creating = it }, singleLine = true, label = { Text("Tên danh sách") }) },
            confirmButton = {
                TextButton(enabled = draft.isNotBlank(), onClick = { viewModel.store.createPlaylist(draft); creating = null }) { Text("Tạo") }
            },
            dismissButton = { TextButton(onClick = { creating = null }) { Text("Hủy") } }
        )
    }

    val byId = remember(all) { all.associateBy { it.id } }
    val mostPlayed = remember(byId, data.plays) {
        data.plays.entries.sortedByDescending { it.value }.mapNotNull { byId[it.key] }.take(100)
    }
    val newest = remember(byId, data.added) {
        data.added.entries.filter { it.value > 0L }.sortedByDescending { it.value }.mapNotNull { byId[it.key] }.take(100)
    }
    fun songs(name: String) = when (name) {
        MOST_PLAYED -> mostPlayed
        NEWEST -> newest
        else -> data.playlists[name].orEmpty().mapNotNull { byId[it] }
    }

    val name = open
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (name == null) {
            item(key = "new") {
                Choice("＋ Tạo danh sách mới", null, Modifier.fillMaxWidth()) {
                    // Điền sẵn tên để trên TV chỉ cần bấm Tạo, không phải gõ
                    var number = data.playlists.size + 1
                    while ("Danh sách $number" in data.playlists) number++
                    creating = "Danh sách $number"
                }
            }
            items(listOf(MOST_PLAYED, NEWEST) + data.playlists.keys.sorted(), key = { it }) { item ->
                Choice(item, "${songs(item).size} bài", Modifier.fillMaxWidth()) { open = item }
            }
            if (data.playlists.isEmpty()) item {
                Text("Thêm bài: mở một danh sách rồi chọn Thêm bài đang phát, hoặc nhấn giữ một bài trên điện thoại.", color = TvColors.TextSecondary)
            }
        } else {
            val list = songs(name)
            val custom = name != MOST_PLAYED && name != NEWEST
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Choice("‹ Quay lại", null) { open = null }
                    if (list.isNotEmpty()) Choice("▶ Phát tất cả", null) { viewModel.play(list, 0) }
                    if (custom) {
                        Choice("＋ Bài đang phát", null) {
                            viewModel.currentTrackId()?.let { viewModel.store.addToPlaylist(name, it) }
                        }
                        var confirm by remember { mutableStateOf(false) }
                        Choice(if (confirm) "Bấm lần nữa để xóa" else "Xóa danh sách", null) {
                            if (confirm) { open = null; viewModel.store.deletePlaylist(name) } else confirm = true
                        }
                    }
                }
            }
            item { Text(name, style = MaterialTheme.typography.titleLarge, color = TvColors.Primary) }
            if (list.isEmpty()) item {
                Text(
                    when (name) {
                        MOST_PLAYED -> "Bài nghe quá 30 giây sẽ được đếm và hiện ở đây."
                        NEWEST -> "Bài mới thêm vào Drive sau lần quét đầu tiên sẽ hiện ở đây."
                        else -> "Danh sách trống."
                    },
                    color = TvColors.TextSecondary
                )
            }
            items(list, key = { it.id }) { track ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Choice(track.title, track.album, Modifier.weight(1f)) { viewModel.play(list, list.indexOf(track)) }
                    if (custom) Choice("✕", null) { viewModel.store.removeFromPlaylist(name, track.id) }
                }
            }
        }
    }
}

/** Hộp chọn danh sách để thêm một bài, có ô tạo danh sách mới. */
@Composable
fun AddToPlaylistDialog(track: Track, onDismiss: () -> Unit, viewModel: PlaylistsViewModel = hiltViewModel()) {
    val data by viewModel.store.data.collectAsStateWithLifecycle()
    var newName by remember { mutableStateOf("") }
    fun add(name: String) { viewModel.store.addToPlaylist(name, track.id); onDismiss() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm vào danh sách") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(data.playlists.keys.sorted(), key = { it }) { Choice(it, null, Modifier.fillMaxWidth()) { add(it) } }
                item { OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text("Tên danh sách mới") }) }
            }
        },
        confirmButton = { TextButton(enabled = newName.isNotBlank(), onClick = { add(newName) }) { Text("Tạo và thêm") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}
