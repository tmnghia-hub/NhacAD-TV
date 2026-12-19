package com.example.tvmusic.ui.navigation

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
    Row(modifier = modifier.fillMaxSize().background(TvColors.Background)) {
        Column(
            modifier = Modifier
                .width(172.dp)
                .fillMaxHeight()
                .background(TvColors.SurfaceElevated)
                .padding(horizontal = 10.dp, vertical = TvOverscan.Vertical)
                .selectableGroup()
                .focusRestorer(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(TvColors.Primary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = TvColors.OnPrimary, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("TV MUSIC", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TvColors.TextPrimary, maxLines = 1)
            }

            Spacer(Modifier.height(10.dp))

            TvMusicDestination.entries.forEach { destination ->
                val isSelected = currentDestination == destination
                val isNowPlayingItem = destination == TvMusicDestination.NOW_PLAYING
                val showLiveDot = isNowPlayingItem && nowPlayingTrack != null
                val shape = RoundedCornerShape(10.dp)

                Surface(
                    onClick = { onSelectDestination(destination) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = ClickableSurfaceDefaults.shape(shape),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) TvColors.SurfaceVariant else Color.Transparent,
                        contentColor = if (isSelected) TvColors.Primary else TvColors.TextSecondary,
                        focusedContainerColor = TvColors.FocusWhite,
                        focusedContentColor = TvColors.FocusContentDark
                    ),
                    border = ClickableSurfaceDefaults.border(
                        focusedBorder = Border(BorderStroke(2.dp, TvColors.Primary), shape = shape)
                    )
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            Icon(destination.icon, destination.title, modifier = Modifier.size(20.dp))
                            if (showLiveDot) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (isPlaying) TvColors.Primary else TvColors.TextSecondary))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(destination.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (isNowPlayingItem && nowPlayingTrack != null) {
                                Text(nowPlayingTrack.title, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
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
