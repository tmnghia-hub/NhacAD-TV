package com.example.tvmusic.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.rememberDrawerState
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.player.PlaybackConnection
import com.example.tvmusic.ui.screens.folder.FolderDetailRoute
import com.example.tvmusic.ui.screens.folder.encodeFolderArg
import com.example.tvmusic.ui.screens.home.HomeRoute
import com.example.tvmusic.ui.screens.home.HomeScreen
import com.example.tvmusic.ui.screens.home.HomeUiState
import com.example.tvmusic.ui.screens.library.LibraryRoute
import com.example.tvmusic.ui.screens.library.LibraryTab
import com.example.tvmusic.ui.screens.nowplaying.NowPlayingRoute
import com.example.tvmusic.ui.screens.search.SearchRoute
import com.example.tvmusic.ui.theme.TvAmbientBackgroundBrush
import com.example.tvmusic.ui.theme.TvMusicTheme

private const val ROUTE_FOLDER_DETAIL = "folder_detail/{folderArg}"

@Composable
fun TvMusicApp(
    playbackConnection: PlaybackConnection,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentDestination = TvMusicDestination.entries.firstOrNull { it.route == currentRoute }
        ?: if (currentRoute == ROUTE_FOLDER_DETAIL) TvMusicDestination.FOLDERS else TvMusicDestination.HOME

    val playbackState by playbackConnection.nowPlayingMeta.collectAsStateWithLifecycle()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var requestedLibraryTab by remember { mutableStateOf<LibraryTab?>(null) }

    BackHandler(enabled = drawerState.currentValue == DrawerValue.Open) {
        drawerState.setValue(DrawerValue.Closed)
    }

    fun navigateTo(destination: TvMusicDestination) {
        drawerState.setValue(DrawerValue.Closed)
        // Không khôi phục ngăn xếp cũ: chọn mục nào thì luôn về đúng màn chính của mục đó.
        // (restoreState trước đây dựng lại màn album/trình phát vừa đóng nên bấm Trang chủ như không ăn.)
        val route = navController.currentBackStackEntry?.destination?.route
        if (route != destination.route && !navController.popBackStack(destination.route, inclusive = false)) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id)
                launchSingleTop = true
            }
        }
    }

    fun openFolderDetail(folderName: String) {
        drawerState.setValue(DrawerValue.Closed)
        navController.navigate("folder_detail/${encodeFolderArg(folderName)}")
    }

    TvNavigationShell(
        currentDestination = currentDestination,
        nowPlayingTrack = playbackState.currentTrack,
        isPlaying = playbackState.isPlaying,
        onSelectDestination = ::navigateTo,
        drawerState = drawerState,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize().background(TvAmbientBackgroundBrush)) {
            Column(modifier = Modifier.fillMaxSize()) {
            NavHost(navController = navController, startDestination = TvMusicDestination.HOME.route, modifier = Modifier.weight(1f)) {
                composable(TvMusicDestination.HOME.route) {
                    HomeRoute(
                        onOpenNowPlaying = { navigateTo(TvMusicDestination.NOW_PLAYING) },
                        onOpenGoogleDrive = {
                            requestedLibraryTab = LibraryTab.GOOGLE_DRIVE
                            navigateTo(TvMusicDestination.FOLDERS)
                        },
                        onOpenFolder = ::openFolderDetail
                    )
                }
                composable(TvMusicDestination.SEARCH.route) { SearchRoute() }
                composable(TvMusicDestination.FOLDERS.route) {
                    LibraryRoute(
                        requestedTab = requestedLibraryTab,
                        onRequestedTabConsumed = { requestedLibraryTab = null },
                        onOpenFolder = ::openFolderDetail,
                        title = "Thư mục",
                        visibleTabs = listOf(LibraryTab.FOLDERS, LibraryTab.GOOGLE_DRIVE)
                    )
                }
                composable(TvMusicDestination.FAVORITES.route) {
                    LibraryRoute(
                        requestedTab = LibraryTab.FAVORITES,
                        onOpenFolder = ::openFolderDetail,
                        title = "Yêu thích",
                        visibleTabs = listOf(LibraryTab.FAVORITES, LibraryTab.RECENT, LibraryTab.PLAYLISTS)
                    )
                }
                composable(
                    route = ROUTE_FOLDER_DETAIL,
                    arguments = listOf(navArgument("folderArg") { type = NavType.StringType })
                ) {
                    FolderDetailRoute(
                        onOpenNowPlaying = { navigateTo(TvMusicDestination.NOW_PLAYING) }
                    )
                }
                composable(TvMusicDestination.NOW_PLAYING.route) { NowPlayingRoute(onOpenAlbum = ::openFolderDetail) }
            }
            val track = playbackState.currentTrack
            if (track != null && currentRoute != TvMusicDestination.NOW_PLAYING.route) {
                TvMiniPlayer(
                    track = track,
                    isPlaying = playbackState.isPlaying,
                    onOpen = { navigateTo(TvMusicDestination.NOW_PLAYING) },
                    onTogglePlayPause = playbackConnection::togglePlayPause,
                    onNext = playbackConnection::seekToNext
                )
            }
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
                onOpenFolder = {},
                onOpenNowPlaying = {},
                onOpenGoogleDrive = {}
            )
        }
    }
}
