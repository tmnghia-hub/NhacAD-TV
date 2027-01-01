package com.example.tvmusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.tvmusic.player.AudioPrefs
import com.example.tvmusic.ui.theme.TvColors

@Composable
fun SoundToggles() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SoundToggle("Mờ dần", AudioPrefs.FADE)
        SoundToggle("Cân bằng âm lượng", AudioPrefs.LEVEL)
    }
}

@Composable
private fun SoundToggle(label: String, key: String) {
    val context = LocalContext.current
    val prefs = remember { AudioPrefs.of(context) }
    var on by remember { mutableStateOf(prefs.getBoolean(key, true)) }
    var focused by remember { mutableStateOf(false) }
    Button(
        onClick = { on = !on; prefs.edit().putBoolean(key, on).apply() },
        modifier = Modifier.onFocusChanged { focused = it.isFocused },
        colors = ButtonDefaults.buttonColors(
            containerColor = if (on) TvColors.Primary else TvColors.SurfaceVariant,
            contentColor = if (on) TvColors.OnPrimary else TvColors.TextPrimary
        ),
        border = if (focused) BorderStroke(3.dp, TvColors.FocusWhite) else null
    ) { Text(if (on) "✓ $label" else label) }
}
