package com.example.tvmusic.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme

private val TvDarkColorScheme = darkColorScheme(
    primary = TvColors.Primary,
    onPrimary = TvColors.OnPrimary,
    primaryContainer = TvColors.PrimaryContainer,
    onPrimaryContainer = TvColors.OnPrimaryContainer,
    secondary = TvColors.Secondary,
    onSecondary = TvColors.OnSecondary,
    background = TvColors.Background,
    onBackground = TvColors.TextPrimary,
    surface = TvColors.Surface,
    onSurface = TvColors.TextPrimary,
    surfaceVariant = TvColors.SurfaceVariant,
    onSurfaceVariant = TvColors.TextSecondary,
    error = TvColors.Error,
    onError = TvColors.OnError,
    border = TvColors.BorderMuted
)

val TvAmbientBackgroundBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF221E15), TvColors.Background, TvColors.BackgroundGradientEnd)
)

@Composable
fun TvMusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = TvDarkColorScheme, typography = TvMusicTypography, content = {
            // Ô nhập, hộp thoại, nút của material3 cần bảng màu tối, nếu không chữ đen chìm vào nền
            androidx.compose.material3.MaterialTheme(
                colorScheme = androidx.compose.material3.darkColorScheme(
                    primary = TvColors.Primary, onPrimary = TvColors.OnPrimary,
                    background = TvColors.Background, onBackground = TvColors.TextPrimary,
                    surface = TvColors.SurfaceElevated, onSurface = TvColors.TextPrimary,
                    surfaceVariant = TvColors.SurfaceVariant, onSurfaceVariant = TvColors.TextSecondary,
                    outline = TvColors.TextSecondary
                ),
                content = {
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.material3.LocalContentColor provides TvColors.TextPrimary, content = content
                    )
                }
            )
        })
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvMusicThemePreview() {
    TvMusicTheme {
        Column(
            modifier = Modifier.fillMaxSize().background(TvAmbientBackgroundBrush).padding(horizontal = 48.dp, vertical = 27.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "TV Music • Spotify Dark & Green", style = MaterialTheme.typography.headlineLarge, color = TvColors.TextPrimary)
            Text(text = "Google Drive Lossless • FLAC / WAV / ALAC / MP3", style = MaterialTheme.typography.titleLarge, color = TvColors.Primary)
        }
    }
}
