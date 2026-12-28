package com.example.tvmusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tvmusic.player.ResumeManager
import com.example.tvmusic.ui.theme.TvColors
import java.util.Locale
import kotlinx.coroutines.delay

/** Thẻ "Nghe tiếp" nổi ở đáy màn hình: một lần bấm là phát đúng chỗ đang dở. */
@Composable
fun ResumeCard(manager: ResumeManager, focusOnShow: Boolean, modifier: Modifier = Modifier) {
    val pending by remember(manager) { manager.pending }.collectAsStateWithLifecycle(initialValue = null)
    val item = pending ?: return
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    if (focusOnShow) {
        LaunchedEffect(Unit) {
            delay(700)
            runCatching { focus.requestFocus() }
        }
    }
    val seconds = item.positionMs / 1000
    Surface(
        modifier = modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp),
        shape = RoundedCornerShape(16.dp), color = Color(0xFF3D2E18), shadowElevation = 8.dp,
        border = if (focused) BorderStroke(3.dp, TvColors.FocusWhite) else null
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(
                Modifier.weight(1f).focusRequester(focus).onFocusChanged { focused = it.isFocused }
                    .clickable { manager.resume(item) }.padding(16.dp)
            ) {
                Text("▶  Nghe tiếp từ " + String.format(Locale.US, "%d:%02d", seconds / 60, seconds % 60), color = TvColors.Primary, fontSize = 13.sp)
                Text(item.track.title, color = TvColors.FocusWhite, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text("✕", color = TvColors.FocusWhite, fontSize = 18.sp, modifier = Modifier.clickable { manager.dismiss() }.padding(18.dp))
        }
    }
}
