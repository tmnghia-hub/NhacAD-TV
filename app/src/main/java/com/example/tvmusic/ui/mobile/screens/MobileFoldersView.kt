package com.example.tvmusic.ui.mobile.screens

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tvmusic.ui.mobile.components.MobileArtworkImage
import com.example.tvmusic.ui.screens.library.DriveFolderSummary
import com.example.tvmusic.ui.screens.search.normalizeVietnamese
import com.example.tvmusic.ui.theme.TvColors
import kotlinx.coroutines.launch

private val viewNames = listOf("Lưới", "Danh sách", "A–Z")

private fun letterOf(name: String): String {
    val c = normalizeVietnamese(name).firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c.toString() else "#"
}

/** Mục Thư mục: ô tìm thư mục và 3 kiểu xem (lưới 3 cột, danh sách, theo chữ cái). App nhớ kiểu đã chọn. */
@Composable
fun MobileFoldersView(
    folders: List<DriveFolderSummary>,
    onPlayFolder: (String) -> Unit,
    onOpenFolder: (String) -> Unit,
    onGoManage: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("folder_view", Context.MODE_PRIVATE) }
    var mode by remember { mutableIntStateOf(prefs.getInt("mode", 0)) }
    var query by rememberSaveable { mutableStateOf("") }
    val all = remember(folders) { folders.filterNot { it.routeArg == "__ALL__" } }
    val shown = remember(all, query) {
        val q = normalizeVietnamese(query)
        all.filter { q.isEmpty() || normalizeVietnamese(it.name).contains(q) }
    }

    if (all.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Text("Chưa có thư mục nào", style = MaterialTheme.typography.titleLarge, color = TvColors.TextPrimary)
            Spacer(Modifier.height(14.dp))
            Button(onClick = onGoManage) { Text("Mở Quản lý Drive") }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it }, singleLine = true,
            placeholder = { Text("Tìm trong ${all.size} thư mục") },
            shape = RoundedCornerShape(50),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(50)).background(TvColors.SurfaceElevated).padding(4.dp)
        ) {
            viewNames.forEachIndexed { index, name ->
                Box(
                    Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(50))
                        .background(if (mode == index) TvColors.Primary else Color.Transparent)
                        .clickable { mode = index; prefs.edit().putInt("mode", index).apply() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(name, fontWeight = FontWeight.Bold, color = if (mode == index) TvColors.OnPrimary else TvColors.TextSecondary)
                }
            }
        }
        when (mode) {
            0 -> LazyVerticalGrid(
                columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(shown, key = { it.routeArg }) { folder ->
                    Column(Modifier.clickable { onOpenFolder(folder.routeArg) }) {
                        MobileArtworkImage(folder.coverUrl, folder.name, Modifier.fillMaxWidth().aspectRatio(1f), 16.dp, 240)
                        Spacer(Modifier.height(6.dp))
                        Text(folder.name, style = MaterialTheme.typography.labelLarge, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            1 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
                items(shown, key = { it.routeArg }) { FolderRow(it, onPlayFolder, onOpenFolder) }
            }
            else -> {
                val groups = remember(shown) { shown.sortedBy { normalizeVietnamese(it.name) }.groupBy { letterOf(it.name) }.toSortedMap() }
                // Vị trí của tiêu đề mỗi chữ cái trong danh sách, để bấm dải bên phải là nhảy tới
                val starts = remember(groups) {
                    var next = 0
                    groups.map { (letter, list) -> (letter to next).also { next += list.size + 1 } }
                }
                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()
                Row(Modifier.fillMaxSize()) {
                    LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(start = 16.dp, end = 4.dp, bottom = 8.dp)) {
                        groups.forEach { (letter, list) ->
                            item(key = "letter_$letter") {
                                Text(letter, color = TvColors.Primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
                            }
                            items(list, key = { it.routeArg }) { FolderRow(it, onPlayFolder, onOpenFolder) }
                        }
                    }
                    Column(Modifier.width(32.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                        starts.forEach { (letter, position) ->
                            Text(
                                letter, color = TvColors.Primary, fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth().clickable { scope.launch { listState.scrollToItem(position) } }.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FolderRow(folder: DriveFolderSummary, onPlayFolder: (String) -> Unit, onOpenFolder: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onOpenFolder(folder.routeArg) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MobileArtworkImage(folder.coverUrl, folder.name, Modifier.size(56.dp), 14.dp, 160)
        Column(Modifier.weight(1f)) {
            Text(folder.name, style = MaterialTheme.typography.titleMedium, color = TvColors.TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${folder.trackCount} bài", style = MaterialTheme.typography.bodyMedium, color = TvColors.TextSecondary)
        }
        IconButton(onClick = { onPlayFolder(folder.routeArg) }) {
            Icon(Icons.Rounded.PlayArrow, "Phát thư mục", tint = TvColors.Primary)
        }
    }
}
