package com.example.tvmusic.ui.mobile.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tvmusic.ui.theme.TvAmbientBackgroundBrush
import com.example.tvmusic.ui.theme.TvColors

private val MobileDarkColorScheme = darkColorScheme(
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
    outline = TvColors.BorderMuted
)

private val MobileTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun MobileMusicTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MobileDarkColorScheme,
        typography = MobileTypography,
        content = content
    )
}

@Preview(device = Devices.PIXEL_7, showBackground = true)
@Composable
private fun MobileThemePreview() {
    MobileMusicTheme {
        Column(
            modifier = Modifier.fillMaxSize().background(TvAmbientBackgroundBrush).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("TV Music Mobile", style = MaterialTheme.typography.headlineMedium, color = TvColors.TextPrimary)
            Text("Spotify-style Lossless Player", style = MaterialTheme.typography.titleMedium, color = TvColors.Primary)
        }
    }
}
