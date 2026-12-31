package com.example.tvmusic.ui.screens.search

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.ui.components.TvTrackListItem
import com.example.tvmusic.ui.theme.TvColors

/** Tìm kiếm trên TV: giống điện thoại, một ô nhập và danh sách kết quả. */
@Composable
fun SearchRoute(viewModel: SearchViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current
    val fieldFocus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(50)

    LaunchedEffect(Unit) { runCatching { fieldFocus.requestFocus() } }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 27.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).background(TvColors.Surface, shape)
                .border(if (focused) 3.dp else 1.dp, if (focused) TvColors.Primary else TvColors.BorderMuted, shape)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Rounded.Search, null, tint = TvColors.Primary)
            Box(Modifier.weight(1f)) {
                if (uiState.query.isEmpty()) Text("Tìm bài hát", style = MaterialTheme.typography.titleMedium, color = TvColors.TextSecondary)
                BasicTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = TvColors.TextPrimary),
                    cursorBrush = SolidColor(TvColors.Primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch(); keyboard?.hide() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(fieldFocus).onFocusChanged { focused = it.isFocused }
                )
            }
        }
        if (uiState.results.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Không tìm thấy", color = TvColors.TextSecondary)
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(4.dp)) {
                itemsIndexed(uiState.results, key = { _, track -> track.id }) { index, track ->
                    TvTrackListItem(
                        track = track,
                        indexLabel = (index + 1).toString().padStart(2, '0'),
                        isPlayingNow = track.id == playbackState.currentTrack?.id,
                        isFavorite = track.id in favoriteIds,
                        onClick = { keyboard?.hide(); viewModel.playTrack(track) },
                        onToggleFavorite = { viewModel.toggleFavorite(track) }
                    )
                }
            }
        }
    }
}
