package com.example.tvmusic.ui.components

import com.example.tvmusic.ui.theme.artworkToneBrush
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.*
import androidx.compose.ui.unit.*
import androidx.tv.material3.*
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowRgb565
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.ui.theme.*

@Composable
fun TvArtworkImage(
    artworkUrl: String?,
    contentDescription: String?,
    isLive: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    targetSizePx: Int = 240,
    showLiveBadge: Boolean = true,
    source: MusicSource? = MusicSource.GOOGLE_DRIVE,
    bottomRightLabel: String? = null,
    embeddedArtwork: ByteArray? = null,
    toneKey: String? = contentDescription
) {
    val context = LocalContext.current
    val modelData: Any? = embeddedArtwork ?: artworkUrl?.takeIf { it.isNotBlank() }
    val request = remember(modelData, targetSizePx) {
        modelData?.let {
            ImageRequest.Builder(context)
                .data(it)
                .size(targetSizePx, targetSizePx)
                .allowRgb565(true)
                .build()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(artworkToneBrush(toneKey)),
        contentAlignment = Alignment.Center
    ) {
        Icon(Icons.Rounded.MusicNote, null, tint = TvColors.Primary.copy(alpha = 0.65f), modifier = Modifier.size(34.dp))
        if (request != null) {
            AsyncImage(model = request, contentDescription = contentDescription, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        if (!bottomRightLabel.isNullOrBlank()) {
            Box(modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(5.dp)).background(Color(0xD9000000)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                Text(bottomRightLabel, style = MaterialTheme.typography.labelMedium, color = TvColors.Primary)
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvArtworkImagePreview() {
    TvMusicTheme { Box(Modifier.background(TvColors.Background).padding(24.dp)) { TvArtworkImage(null, "Album Art", false, Modifier.size(160.dp), bottomRightLabel = "FLAC") } }
}
