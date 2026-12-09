package com.example.tvmusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun TvFilterPill(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) TvColors.FocusWhite else TvColors.SurfaceVariant,
            contentColor = if (selected) TvColors.FocusContentDark else TvColors.TextPrimary,
            focusedContainerColor = TvColors.FocusWhite,
            focusedContentColor = TvColors.FocusContentDark
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.04f),
        border = ClickableSurfaceDefaults.border(focusedBorder = Border(border = BorderStroke(2.dp, TvColors.Primary), shape = shape))
    ) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun TvFilterPillPreview() {
    TvMusicTheme {
        Row(modifier = Modifier.background(TvColors.Background).padding(24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvFilterPill("Tất cả", true, {})
            TvFilterPill("Google Drive", false, {})
            TvFilterPill("Radio trực tuyến", false, {})
        }
    }
}
