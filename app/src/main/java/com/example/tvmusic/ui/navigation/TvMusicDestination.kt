package com.example.tvmusic.ui.navigation

import com.example.tvmusic.ui.theme.AppIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector

enum class TvMusicDestination(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    HOME(
        route = "home",
        title = "Trang chủ",
        icon = AppIcons.Home
    ),
    SEARCH(
        route = "search",
        title = "Tìm kiếm",
        icon = AppIcons.Search
    ),
    FOLDERS(
        route = "folders",
        title = "Thư mục",
        icon = AppIcons.Folder
    ),
    FAVORITES(
        route = "favorites",
        title = "Yêu thích",
        icon = AppIcons.Favorite
    ),
    NOW_PLAYING(
        route = "now_playing",
        title = "Đang phát",
        icon = AppIcons.NowPlaying
    )
}
