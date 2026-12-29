package com.example.tvmusic.ui.mobile.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tvmusic.ui.screens.library.LibraryUiState
import com.example.tvmusic.ui.theme.TvColors

/** Quản lý Drive gọn: đồng bộ và danh sách nguồn ở trên, phần thêm nguồn / API key chỉ mở khi cần. */
@Composable
internal fun MobileDriveTab(
    uiState: LibraryUiState,
    onDriveUrlChange: (String) -> Unit, onDriveTitleChange: (String) -> Unit, onAddDriveLink: () -> Unit,
    onRefreshDrive: () -> Unit, onToggleAutoSync: () -> Unit, onRemoveDriveEntry: (String) -> Unit,
    onSaveDriveApiKey: (String) -> Unit
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var showAdd by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    var keyDraft by remember(uiState.driveApiKey) { mutableStateOf(uiState.driveApiKey) }
    var removing by remember { mutableStateOf<Pair<String, String>?>(null) }
    val card = Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(TvColors.SurfaceElevated).padding(16.dp)

    removing?.let { (id, title) ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Xóa nguồn này?") },
            text = { Text("\"$title\" sẽ bị gỡ khỏi app. File trên Drive không bị xóa.") },
            confirmButton = { TextButton(onClick = { onRemoveDriveEntry(id); removing = null }) { Text("Xóa", color = TvColors.Error) } },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Giữ lại") } }
        )
    }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "sync") {
            Column(card, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${uiState.driveTracks.size} bài · ${uiState.driveEntries.size} nguồn", style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary)
                Button(onClick = onRefreshDrive, enabled = !uiState.isSyncingDrive, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(if (uiState.isSyncingDrive) "Đang đồng bộ…" else "Đồng bộ ngay")
                }
                if (uiState.isSyncingDrive) LinearProgressIndicator(Modifier.fillMaxWidth())
                uiState.driveStatusMessage?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = TvColors.Primary) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tự đồng bộ khi mở app", Modifier.weight(1f), color = TvColors.TextPrimary)
                    Switch(checked = uiState.autoSyncEnabled, onCheckedChange = { onToggleAutoSync() })
                }
            }
        }
        items(uiState.driveEntries, key = { it.id }) { entry ->
            Row(card, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${entry.trackCount} bài", color = TvColors.TextSecondary)
                }
                IconButton(onClick = { removing = entry.id to entry.title }) { Icon(Icons.Rounded.Delete, "Xóa nguồn", tint = TvColors.TextSecondary) }
            }
        }
        item(key = "add") {
            Column(card, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val open = showAdd || uiState.driveEntries.isEmpty()
                TextButton(onClick = { showAdd = !showAdd }) { Text("＋ Thêm thư mục Drive") }
                if (open) {
                    OutlinedTextField(uiState.driveInputUrl, onDriveUrlChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Dán link thư mục hoặc file") })
                    OutlinedTextField(uiState.driveInputTitle, onDriveTitleChange, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Tên gợi nhớ (tùy chọn)") })
                    Button(onClick = { keyboard?.hide(); onAddDriveLink() }, enabled = !uiState.isSyncingDrive && uiState.driveInputUrl.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Thêm") }
                }
                TextButton(onClick = { showKey = !showKey }) { Text(if (uiState.driveApiKey.isBlank()) "Cài API key (quét đủ hơn)" else "API key: đã cài") }
                if (showKey) {
                    OutlinedTextField(keyDraft, { keyDraft = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Google Drive API key") })
                    Button(onClick = { keyboard?.hide(); onSaveDriveApiKey(keyDraft); showKey = false }) { Text("Lưu key") }
                }
            }
        }
    }
}
