package com.example.tvmusic.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun TvArtworkImage(
    artworkUrl: String?,
    contentDescription: String?,
    isLive: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    targetSizePx: Int = 280,
    showLiveBadge: Boolean = true,
    source: MusicSource? = null,
    bottomRightLabel: String? = null
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(colors = listOf(TvColors.SurfaceVariant, TvColors.Surface))),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = when {
                isLive -> Icons.Rounded.Radio
                source == MusicSource.GOOGLE_DRIVE -> Icons.Rounded.AddToDrive
                else -> Icons.Rounded.MusicNote
            },
            contentDescription = null,
            tint = when {
                isLive -> TvColors.Primary.copy(alpha = 0.75f)
                source == MusicSource.GOOGLE_DRIVE -> TvColors.Secondary.copy(alpha = 0.85f)
                else -> TvColors.TextSecondary.copy(alpha = 0.65f)
            },
            modifier = Modifier.size(42.dp)
        )

        if (!artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(targetSizePx, targetSizePx)
                    .allowRgb565(true)
                    .build(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isLive && showLiveBadge) {
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(4.dp)).background(TvColors.LiveBadge).padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(text = "● TRỰC TIẾP", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        } else if (!bottomRightLabel.isNullOrBlank()) {
            Box(
                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xCC0F0F0F)).padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(text = bottomRightLabel, style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvArtworkImagePreview() {
    TvMusicTheme {
        Box(modifier = Modifier.background(TvColors.Background).padding(24.dp)) {
            TvArtworkImage(null, "Radio", true, Modifier.size(240.dp, 135.dp), source = MusicSource.GOOGLE_DRIVE, bottomRightLabel = "FLAC")
        }
    }
}
