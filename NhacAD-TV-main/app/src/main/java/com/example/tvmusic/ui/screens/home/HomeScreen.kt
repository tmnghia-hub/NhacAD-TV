package com.example.tvmusic.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.PlaybackState
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.ui.components.SectionRow
import com.example.tvmusic.ui.components.TvEmptyState
import com.example.tvmusic.ui.components.TvErrorState
import com.example.tvmusic.ui.components.TvFilterPill
import com.example.tvmusic.ui.components.TvLoadingState
import com.example.tvmusic.ui.navigation.TvOverscan
import com.example.tvmusic.ui.theme.TvColors
import com.example.tvmusic.ui.theme.TvMusicTheme

@Composable
fun HomeRoute(
    onOpenNowPlaying: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    HomeScreen(
        uiState = uiState,
        playbackState = playbackState,
        onSelectSourceFilter = viewModel::selectSourceFilter,
        onRefresh = { viewModel.loadHome(forceRefresh = true) },
        onTrackClick = { track, queue ->
            if (playbackState.currentTrack?.id == track.id && playbackState.isPlaying) {
                onOpenNowPlaying()
            } else {
                viewModel.playTrack(track, queue)
            }
        },
        onOpenNowPlaying = onOpenNowPlaying
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    playbackState: PlaybackState,
    onSelectSourceFilter: (MusicSource?) -> Unit,
    onRefresh: () -> Unit,
    onTrackClick: (Track, List<Track>) -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val firstContentFocusRequester = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isLoading, uiState.visibleSections.isNotEmpty()) {
        if (!uiState.isLoading && uiState.visibleSections.isNotEmpty() && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            runCatching { firstContentFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        when {
            uiState.isLoading -> {
                TvLoadingState(message = "Đang tải Radio Việt Nam, Audius, Jamendo & Archive...")
            }

            uiState.errorMessage != null && uiState.allSections.isEmpty() -> {
                TvErrorState(
                    message = uiState.errorMessage,
                    onRetry = onRefresh
                )
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = TvOverscan.Vertical),
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    item(key = "home_header") {
                        HomeHeader(
                            playbackState = playbackState,
                            selectedSource = uiState.selectedSourceFilter,
                            onSelectSourceFilter = onSelectSourceFilter,
                            onRefresh = onRefresh,
                            onOpenNowPlaying = onOpenNowPlaying
                        )
                    }

                    if (uiState.visibleSections.isEmpty()) {
                        item(key = "home_filter_empty") {
                            TvEmptyState(
                                title = "Chưa có nội dung cho nguồn này",
                                subtitle = if (uiState.selectedSourceFilter == MusicSource.JAMENDO) {
                                    "Hãy thêm JAMENDO_CLIENT_ID trong GitHub Secrets hoặc local.properties để kích hoạt Jamendo."
                                } else {
                                    "Thử chọn nguồn khác hoặc bấm nút Làm mới ở góc trên bên phải."
                                },
                                modifier = Modifier.height(320.dp)
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.visibleSections,
                            key = { _, section -> section.id }
                        ) { index, section ->
                            SectionRow(
                                section = section,
                                currentPlayingTrackId = playbackState.currentTrack?.id,
                                onTrackClick = onTrackClick,
                                firstItemFocusRequester = if (index == 0) firstContentFocusRequester else null
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(
    playbackState: PlaybackState,
    selectedSource: MusicSource?,
    onSelectSourceFilter: (MusicSource?) -> Unit,
    onRefresh: () -> Unit,
    onOpenNowPlaying: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = TvOverscan.Horizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Khám phá Âm nhạc & Radio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Phát trực tiếp 24/7 và kho nhạc miễn phí đa nguồn",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                playbackState.currentTrack?.let { current ->
                    Button(
                        onClick = onOpenNowPlaying,
                        colors = ButtonDefaults.colors(
                            containerColor = TvColors.SurfaceVariant,
                            contentColor = MaterialTheme.colorScheme.primary,
                            focusedContainerColor = MaterialTheme.colorScheme.primary,
                            focusedContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = current.title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.width(180.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    colors = IconButtonDefaults.colors(
                        containerColor = TvColors.Surface,
                        contentColor = TvColors.TextPrimary,
                        focusedContainerColor = MaterialTheme.colorScheme.primary,
                        focusedContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Làm mới"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .focusRestorer(),
            contentPadding = PaddingValues(horizontal = TvOverscan.Horizontal),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "filter_all") {
                TvFilterPill(
                    label = "Tất cả",
                    selected = selectedSource == null,
                    onClick = { onSelectSourceFilter(null) }
                )
            }
            items(MusicSource.entries, key = { it.name }) { source ->
                TvFilterPill(
                    label = source.displayName,
                    selected = selectedSource == source,
                    onClick = { onSelectSourceFilter(source) }
                )
            }
        }
    }
}

@Preview(device = Devices.TV_1080p, showBackground = true)
@Composable
private fun HomeScreenPreview() {
    val radioTracks = (1..4).map { idx ->
        Track(
            id = "radio_$idx",
            sourceId = "$idx",
            title = if (idx == 1) "VOV3 Âm nhạc" else "Xone FM #$idx",
            artist = "Vietnam • AAC • 128 kbps",
            album = "Phát trực tiếp",
            artworkUrl = null,
            streamUrl = "https://example.com/$idx.m3u8",
            durationMs = 0L,
            source = MusicSource.RADIO_BROWSER,
            isLive = true
        )
    }
    val audiusTracks = (1..4).map { idx ->
        Track(
            id = "audius_$idx",
            sourceId = "$idx",
            title = "Saigon Chill Wave #$idx",
            artist = "Indie Producer",
            album = "Electronic",
            artworkUrl = null,
            streamUrl = "https://example.com/a$idx.mp3",
            durationMs = 210_000L,
            source = MusicSource.AUDIUS,
            isLive = false
        )
    }

    val previewState = HomeUiState(
        isLoading = false,
        allSections = listOf(
            HomeSection(
                id = "vn_radio",
                title = "Radio Việt Nam 24/7",
                subtitle = "VOV, Xone FM, VOH & các kênh phát trực tiếp",
                source = MusicSource.RADIO_BROWSER,
                style = SectionStyle.RADIO_STATION_ROW,
                tracks = radioTracks
            ),
            HomeSection(
                id = "audius_trending",
                title = "Thịnh hành trên Audius",
                subtitle = "Nhạc độc lập chất lượng cao 320kbps",
                source = MusicSource.AUDIUS,
                style = SectionStyle.HORIZONTAL_CARDS,
                tracks = audiusTracks
            )
        )
    )

    TvMusicTheme {
        HomeScreen(
            uiState = previewState,
            playbackState = PlaybackState(currentTrack = radioTracks.first(), isPlaying = true),
            onSelectSourceFilter = {},
            onRefresh = {},
            onTrackClick = { _, _ -> },
            onOpenNowPlaying = {}
        )
    }
}
