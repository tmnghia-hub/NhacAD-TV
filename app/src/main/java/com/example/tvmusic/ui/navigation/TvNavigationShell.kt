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
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Radio,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    if (isExpanded) {
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "TV Music",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TvMusicDestination.entries.forEach { destination ->
                    val isSelected = currentDestination == destination
                    val isNowPlayingItem = destination == TvMusicDestination.NOW_PLAYING
                    val showLiveDot = isNowPlayingItem && nowPlayingTrack != null

                    NavigationDrawerItem(
                        selected = isSelected,
                        onClick = {
                            onSelectDestination(destination)
                        },
                        leadingContent = {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.title,
                                    modifier = Modifier.size(22.dp)
                                )
                                if (showLiveDot) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isPlaying) TvColors.Primary else TvColors.Secondary
                                            )
                                    )
                                }
                            }
                        },
                        supportingContent = if (isExpanded && isNowPlayingItem && nowPlayingTrack != null) {
                            {
                                Text(
                                    text = nowPlayingTrack.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        } else null,
                        colors = NavigationDrawerItemDefaults.colors(
                            containerColor = Color.Transparent,
                            contentColor = TvColors.TextSecondary,
                            focusedContainerColor = MaterialTheme.colorScheme.primary,
                            focusedContentColor = MaterialTheme.colorScheme.onPrimary,
                            selectedContainerColor = TvColors.SurfaceVariant,
                            selectedContentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = destination.title,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelLarge
                        )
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
    val sampleTrack = Track(
        id = "radio_vov3",
        sourceId = "vov3",
        title = "VOV3 Âm nhạc & Giải trí",
        artist = "Đài Tiếng nói Việt Nam",
        album = "Phát trực tiếp",
        artworkUrl = null,
        streamUrl = "https://example.com/stream.m3u8",
        durationMs = 0L,
        source = MusicSource.RADIO_BROWSER,
        isLive = true
    )

    TvMusicTheme {
        TvNavigationShell(
            currentDestination = TvMusicDestination.HOME,
            nowPlayingTrack = sampleTrack,
            isPlaying = true,
            onSelectDestination = {},
            drawerState = rememberDrawerState(initialValue = DrawerValue.Open)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = TvOverscan.Horizontal, vertical = TvOverscan.Vertical)
            ) {
                Text(
                    text = "Vùng nội dung chính bên phải (Overscan 48dp x 27dp)",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
