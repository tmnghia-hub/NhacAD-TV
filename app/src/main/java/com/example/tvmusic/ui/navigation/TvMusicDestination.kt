package com.example.tvmusic.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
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
        icon = Icons.Rounded.Home
    ),
    SEARCH(
        route = "search",
        title = "Tìm kiếm",
        icon = Icons.Rounded.Search
    ),
    LIBRARY(
        route = "library",
        title = "Thư viện",
        icon = Icons.Rounded.LibraryMusic
    ),
    NOW_PLAYING(
        route = "now_playing",
        title = "Đang phát",
        icon = Icons.Rounded.GraphicEq
    )
}
