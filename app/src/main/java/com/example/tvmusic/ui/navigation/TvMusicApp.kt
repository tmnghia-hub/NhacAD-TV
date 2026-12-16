package com.example.tvmusic.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.rememberDrawerState
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.player.PlaybackConnection
import com.example.tvmusic.ui.screens.home.HomeRoute
import com.example.tvmusic.ui.screens.home.HomeScreen
import com.example.tvmusic.ui.screens.home.HomeUiState
import com.example.tvmusic.ui.screens.library.LibraryRoute
import com.example.tvmusic.ui.screens.library.LibraryTab
import com.example.tvmusic.ui.screens.nowplaying.NowPlayingRoute
import com.example.tvmusic.ui.screens.search.SearchRoute
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun TvMusicApp(
    playbackConnection: PlaybackConnection,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentDestination = TvMusicDestination.entries.firstOrNull { it.route == currentRoute } ?: TvMusicDestination.HOME

    val playbackState by playbackConnection.playbackState.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var requestedLibraryTab by remember { mutableStateOf<LibraryTab?>(null) }

    BackHandler(enabled = drawerState.currentValue == DrawerValue.Open) {
        drawerState.setValue(DrawerValue.Closed)
    }

    fun navigateTo(destination: TvMusicDestination) {
        drawerState.setValue(DrawerValue.Closed)
        if (currentDestination != destination) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    TvNavigationShell(
        currentDestination = currentDestination,
        nowPlayingTrack = playbackState.currentTrack,
        isPlaying = playbackState.isPlaying,
        onSelectDestination = ::navigateTo,
        drawerState = drawerState,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            NavHost(navController = navController, startDestination = TvMusicDestination.HOME.route) {
                composable(TvMusicDestination.HOME.route) {
                    HomeRoute(
                        onOpenNowPlaying = { navigateTo(TvMusicDestination.NOW_PLAYING) },
                        onOpenGoogleDrive = {
                            requestedLibraryTab = LibraryTab.GOOGLE_DRIVE
                            navigateTo(TvMusicDestination.LIBRARY)
                        }
                    )
                }
                composable(TvMusicDestination.SEARCH.route) { SearchRoute() }
                composable(TvMusicDestination.LIBRARY.route) {
                    LibraryRoute(requestedTab = requestedLibraryTab, onRequestedTabConsumed = { requestedLibraryTab = null })
                }
                composable(TvMusicDestination.NOW_PLAYING.route) { NowPlayingRoute() }
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvMusicAppPreview() {
    TvMusicTheme {
        TvNavigationShell(TvMusicDestination.HOME, null, false, {}) {
            HomeScreen(
                uiState = HomeUiState(),
                playbackState = PlaybackState(),
                onSelectSectionFilter = {},
                onSyncNow = {},
                onToggleAutoSync = {},
                onTrackClick = { _, _ -> },
                onOpenNowPlaying = {},
                onOpenGoogleDrive = {}
            )
        }
    }
}
