package com.example.tvmusic.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Bộ icon nét mảnh của app (họa tiết sóng âm). Màu lấy theo tint của nơi dùng. */
object AppIcons {
    val Home = line("Home", "M3 11l9-7 9 7v9H3z M6 15h2l2-3 3 5 2-3h3")
    val Search = line("Search", "M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14 M16 16l4 4 M8 11h1l1-2 2 4 1-2h1")
    val Folder = line("Folder", "M3 6h6l2 2h10v11H3z M7 14h2l2-2 2 4 2-2h2")
    val Favorite = line("Favorite", "M12 20L4 12a5 5 0 0 1 8-6a5 5 0 0 1 8 6z M7 11h2l1.5-2 3 4 1.5-2h2")
    val NowPlaying = line("NowPlaying", "M4 10v4 M8 6v12 M12 9v6 M16 4v16 M20 10v4")
    val Shuffle = line("Shuffle", "M3 7h4l10 10h4 M3 17h4L17 7h4 M19 5l2 2-2 2 M19 15l2 2-2 2")
    val Repeat = line("Repeat", "M4 12V7h15l-3-3 M20 12v5H5l3 3")

    private fun line(name: String, path: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
            .build()
}
