package com.example.tvmusic.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** 5 tông champagne cho ô chưa có ảnh bìa; chọn theo tên thư mục nên quét lại vẫn giữ màu cũ. */
private val artworkTones = listOf(
    Color(0xFF8A713F) to Color(0xFF2A2416),
    Color(0xFF8B5E45) to Color(0xFF2A1C18),
    Color(0xFF6F7450) to Color(0xFF1E2319),
    Color(0xFF80596A) to Color(0xFF261A22),
    Color(0xFF4F6480) to Color(0xFF161E2C)
)

fun artworkToneBrush(key: String?): Brush {
    val (start, end) = artworkTones[Math.floorMod(key.orEmpty().lowercase().hashCode(), artworkTones.size)]
    return Brush.linearGradient(listOf(start, end))
}
