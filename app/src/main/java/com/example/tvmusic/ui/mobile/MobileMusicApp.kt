package com.example.tvmusic.ui.mobile

import com.example.tvmusic.ui.mobile.components.TrackActions
import com.example.tvmusic.ui.mobile.components.LocalTrackActions
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.example.tvmusic.ui.theme.AppIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackProgress
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.tvmusic.player.PlaybackConnection
import com.example.tvmusic.ui.mobile.components.MobileMiniPlayerBar
import com.example.tvmusic.ui.mobile.screens.MobileFolderDetailRoute
import com.example.tvmusic.ui.mobile.screens.MobileHomeRoute
import com.example.tvmusic.ui.mobile.screens.MobileLibraryRoute
import com.example.tvmusic.ui.mobile.screens.MobileNowPlayingRoute
import com.example.tvmusic.ui.mobile.screens.MobileSearchRoute
import com.example.tvmusic.ui.mobile.theme.MobileMusicTheme
import com.example.tvmusic.ui.screens.folder.encodeFolderArg
import com.example.tvmusic.ui.screens.library.LibraryTab
import com.example.tvmusic.ui.theme.TvColors

private enum class MobileTab(val route: String, val title: String, val icon: ImageVector) {
    HOME("m_home", "Trang chủ", AppIcons.Home),
    SEARCH("m_search", "Tìm kiếm", AppIcons.Search),
    FOLDERS("m_folders", "Thư mục", AppIcons.Folder),
    FAVORITES("m_favorites", "Yêu thích", AppIcons.Favorite)
}

private const val ROUTE_MOBILE_FOLDER = "m_folder/{folderArg}"
private const val ROUTE_MOBILE_PLAYER = "m_now_playing"

@Composable
fun MobileMusicApp(
    playbackConnection: PlaybackConnection,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val playbackState by playbackConnection.playbackState.collectAsStateWithLifecycle()
    var requestedTab by remember { mutableStateOf<LibraryTab?>(null) }

    val showBottomBars = currentRoute != ROUTE_MOBILE_PLAYER

    fun navigateTab(route: String) {
        // Đang ở màn con (album/trình phát) của tab này: chỉ cần lùi về, khỏi bấm nhiều lần
        if (currentRoute != route && !navController.popBackStack(route, inclusive = false)) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun openFolder(folderName: String) {
        navController.navigate("m_folder/${encodeFolderArg(folderName)}")
    }

    val trackActions = TrackActions(
        playNext = playbackConnection::playNext,
        addToQueue = playbackConnection::addToQueue,
        openAlbum = { openFolder(it.album.ifBlank { "Google Drive" }) }
    )
    CompositionLocalProvider(LocalTrackActions provides trackActions) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = TvColors.Background,
        bottomBar = {
            if (showBottomBars) {
                Column(
                    modifier = Modifier.background(
                        Brush.verticalGradient(listOf(Color(0xE6121212), TvColors.SurfaceElevated))
                    )
                ) {
                    // Vuốt ngang trên thanh phát nhỏ để chuyển bài
                    Box(modifier = Modifier.pointerInput(Unit) {
                        var total = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = {
                                if (total < -120f) playbackConnection.seekToNext()
                                else if (total > 120f) playbackConnection.seekToPrevious()
                            }
                        ) { _, amount -> total += amount }
                    }) {
                    MobileMiniPlayerBar(
                        playbackState = playbackState,
                        progressFlow = playbackConnection.progress,
                        onOpenNowPlaying = { navController.navigate(ROUTE_MOBILE_PLAYER) { launchSingleTop = true } },
                        onTogglePlayPause = playbackConnection::togglePlayPause,
                        onSeekNext = playbackConnection::seekToNext
                    )
                    }
                    // Menu dạng viên nổi: mục đang chọn mở rộng và hiện tên
                    Row(
                        modifier = Modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
                            .fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(TvColors.SurfaceElevated).padding(6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MobileTab.entries.forEach { tab ->
                            val selected = currentRoute == tab.route ||
                                (tab == MobileTab.FOLDERS && currentRoute == ROUTE_MOBILE_FOLDER)
                            Row(
                                modifier = Modifier.height(48.dp).clip(RoundedCornerShape(24.dp))
                                    .background(if (selected) TvColors.Primary else Color.Transparent)
                                    .selectable(selected = selected, onClick = { navigateTab(tab.route) })
                                    .padding(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(tab.icon, contentDescription = tab.title, tint = if (selected) TvColors.OnPrimary else TvColors.TextSecondary)
                                if (selected) Text(tab.title, color = TvColors.OnPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TvColors.Background)
                .padding(innerPadding)
        ) {
            NavHost(navController = navController, startDestination = MobileTab.HOME.route) {
                composable(MobileTab.HOME.route) {
                    MobileHomeRoute(
                        onOpenNowPlaying = { navController.navigate(ROUTE_MOBILE_PLAYER) },
                        onOpenGoogleDrive = {
                            requestedTab = LibraryTab.GOOGLE_DRIVE
                            navigateTab(MobileTab.FOLDERS.route)
                        },
                        onOpenFolder = ::openFolder
                    )
                }
                composable(MobileTab.SEARCH.route) { MobileSearchRoute() }
                composable(MobileTab.FOLDERS.route) {
                    MobileLibraryRoute(
                        requestedTab = requestedTab,
                        onRequestedTabConsumed = { requestedTab = null },
                        onOpenFolder = ::openFolder,
                        title = "Thư mục",
                        visibleTabs = listOf(LibraryTab.FOLDERS, LibraryTab.GOOGLE_DRIVE)
                    )
                }
                composable(MobileTab.FAVORITES.route) {
                    MobileLibraryRoute(
                        requestedTab = LibraryTab.FAVORITES,
                        onOpenFolder = ::openFolder,
                        title = "Yêu thích",
                        visibleTabs = listOf(LibraryTab.FAVORITES, LibraryTab.RECENT)
                    )
                }
                composable(
                    route = ROUTE_MOBILE_FOLDER,
                    arguments = listOf(navArgument("folderArg") { type = NavType.StringType })
                ) {
                    MobileFolderDetailRoute(
                        onBack = { navController.popBackStack() },
                        onOpenNowPlaying = { navController.navigate(ROUTE_MOBILE_PLAYER) }
                    )
                }
                composable(ROUTE_MOBILE_PLAYER) {
                    MobileNowPlayingRoute(onBack = { navController.popBackStack() }, onOpenAlbum = { album ->
                        // Đóng màn Đang phát trước, để nút Back từ album quay về đúng chỗ cũ
                        navController.popBackStack()
                        openFolder(album)
                    })
                }
            }
        }
    }
    }
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileMusicBottomShellPreview() {
    val track = Track("1", "1", "Diễm Xưa (FLAC)", "Nhạc Trịnh", "Nhạc Trịnh", null, "", 240_000L, MusicSource.GOOGLE_DRIVE, formatLabel = "FLAC")
    MobileMusicTheme {
        Scaffold(
            containerColor = TvColors.Background,
            bottomBar = {
                Column(modifier = Modifier.background(TvColors.SurfaceElevated)) {
                    MobileMiniPlayerBar(PlaybackState(currentTrack = track, isPlaying = true), MutableStateFlow(PlaybackProgress(95_000L, 240_000L)), {}, {}, {})
                    NavigationBar(containerColor = TvColors.SurfaceElevated) {
                        MobileTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(selected = idx == 0, onClick = {}, icon = { Icon(tab.icon, null) }, label = { Text(tab.title) })
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding))
        }
    }
}
