package com.example.tvmusic.ui.navigation

import androidx.tv.material3.Text
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.dp
import androidx.tv.material3.*
import com.example.tvmusic.domain.model.*
import com.example.tvmusic.ui.theme.*

object TvOverscan {
    val Horizontal = 28.dp
    val Vertical = 20.dp
}

@Composable
fun TvNavigationShell(
    currentDestination: TvMusicDestination,
    nowPlayingTrack: Track?,
    isPlaying: Boolean,
    onSelectDestination: (TvMusicDestination) -> Unit,
    modifier: Modifier = Modifier,
    drawerState: DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed),
    content: @Composable () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val currentItem = remember { FocusRequester() }
    Row(modifier = modifier.fillMaxSize().background(TvColors.Background)) {
        Column(
            modifier = Modifier
                .onFocusChanged { state ->
                    // Bấm ◀ vào menu: nhảy thẳng tới mục đang mở thay vì mục ngang hàng
                    if (state.hasFocus && !expanded) runCatching { currentItem.requestFocus() }
                    expanded = state.hasFocus
                }
                .width(if (expanded) 190.dp else 76.dp)
                .fillMaxHeight()
                .background(TvColors.SurfaceElevated)
                .padding(horizontal = 8.dp, vertical = TvOverscan.Vertical)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Spacer(Modifier.height(10.dp))

            TvMusicDestination.entries.forEach { destination ->
                val isSelected = currentDestination == destination
                val isNowPlayingItem = destination == TvMusicDestination.NOW_PLAYING
                val showLiveDot = isNowPlayingItem && nowPlayingTrack != null
                val shape = RoundedCornerShape(50)

                Surface(
                    onClick = { onSelectDestination(destination) },
                    modifier = Modifier.height(56.dp).fillMaxWidth()
                        .then(if (isSelected) Modifier.focusRequester(currentItem) else Modifier),
                    shape = ClickableSurfaceDefaults.shape(shape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) TvColors.Primary else Color.Transparent,
                        contentColor = if (isSelected) TvColors.OnPrimary else TvColors.TextSecondary,
                        focusedContainerColor = TvColors.FocusWhite,
                        focusedContentColor = TvColors.FocusContentDark
                    ),
                    border = ClickableSurfaceDefaults.border(
                        focusedBorder = Border(BorderStroke(2.dp, TvColors.Primary), shape = shape)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 17.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box {
                            Icon(destination.icon, destination.title, modifier = Modifier.size(26.dp))
                            if (showLiveDot && !isSelected) {
                                Box(modifier = Modifier.align(Alignment.TopEnd).size(7.dp).clip(CircleShape).background(if (isPlaying) TvColors.Primary else TvColors.TextSecondary))
                            }
                        }
                        if (expanded) Text(destination.title, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            content()
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvNavigationShellPreview() {
    val sampleTrack = Track("gdrive_1", "1", "Diễm Xưa (FLAC)", "Nhạc Trịnh", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    TvMusicTheme {
        TvNavigationShell(TvMusicDestination.HOME, sampleTrack, true, {}) {
            Box(Modifier.fillMaxSize().background(TvAmbientBackgroundBrush).padding(28.dp)) { Text("Non-overlapping Sidebar", color = TvColors.TextPrimary) }
        }
    }
}
