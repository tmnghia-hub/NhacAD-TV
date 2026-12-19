package com.example.tvmusic.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.DrawerState
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.ModalNavigationDrawer
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.NavigationDrawerItemDefaults
import androidx.tv.material3.Text
import androidx.tv.material3.rememberDrawerState
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.theme.TvAmbientBackgroundBrush
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

object TvOverscan {
    val Horizontal = 48.dp
    val Vertical = 27.dp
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
    ModalNavigationDrawer(
        modifier = modifier.fillMaxSize(),
        drawerState = drawerState,
        scrimBrush = SolidColor(TvColors.Scrim),
        drawerContent = { drawerValue ->
            val isExpanded = drawerValue == DrawerValue.Open
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(TvColors.SurfaceElevated)
                    .padding(horizontal = 12.dp, vertical = TvOverscan.Vertical)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(TvColors.Primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.GraphicEq, contentDescription = null, tint = TvColors.OnPrimary, modifier = Modifier.size(22.dp))
                    }
                    if (isExpanded) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(text = "TV MUSIC", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = TvColors.TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                TvMusicDestination.entries.forEach { destination ->
                    val isSelected = currentDestination == destination
                    val isNowPlayingItem = destination == TvMusicDestination.NOW_PLAYING
                    val showLiveDot = isNowPlayingItem && nowPlayingTrack != null

                    NavigationDrawerItem(
                        selected = isSelected,
                        onClick = { onSelectDestination(destination) },
                        leadingContent = {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(imageVector = destination.icon, contentDescription = destination.title, modifier = Modifier.size(22.dp))
                                if (showLiveDot) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isPlaying) TvColors.Primary else TvColors.TextSecondary))
                                }
                            }
                        },
                        supportingContent = if (isExpanded && isNowPlayingItem && nowPlayingTrack != null) {
                            { Text(text = nowPlayingTrack.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium) }
                        } else null,
                        colors = NavigationDrawerItemDefaults.colors(
                            containerColor = Color.Transparent,
                            contentColor = TvColors.TextSecondary,
                            focusedContainerColor = TvColors.FocusWhite,
                            focusedContentColor = TvColors.FocusContentDark,
                            selectedContainerColor = TvColors.SurfaceVariant,
                            selectedContentColor = TvColors.Primary
                        )
                    ) {
                        Text(text = destination.title, maxLines = 1, style = MaterialTheme.typography.labelLarge)
                    }
                }

                Spacer(modifier = Modifier.weight(1f))
            }
        },
        content = content
    )
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvNavigationShellPreview() {
    val sampleTrack = Track("gdrive_1", "1", "Diễm Xưa (FLAC)", "Nhạc Trịnh", "Nhạc Trịnh", null, "https://example.com/1.flac", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    TvMusicTheme {
        TvNavigationShell(TvMusicDestination.HOME, sampleTrack, true, {}, drawerState = rememberDrawerState(DrawerValue.Open)) {
            Box(Modifier.fillMaxSize().background(TvAmbientBackgroundBrush).padding(48.dp)) {
                Text("Spotify Dark TV Navigation Shell", color = TvColors.TextPrimary)
            }
        }
    }
}
