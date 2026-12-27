package com.example.tvmusic.domain.model

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

@Suppress("ArrayInDataClass")
data class PlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val isMuted: Boolean = false,
    val embeddedArtwork: ByteArray? = null,
    val embeddedLyrics: String? = null,
    val errorMessage: String? = null,
    val nextIndex: Int = -1
)

/**
 * Tiến độ phát được tách riêng khỏi [PlaybackState] để chỉ những composable thật sự cần
 * (thanh tiến độ, lời bài hát, hẹn giờ) mới bị recompose mỗi nhịp; phần còn lại của UI
 * (danh sách, thẻ bài hát...) không bị vẽ lại mỗi giây.
 */
data class PlaybackProgress(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val sleepTimerRemainingMs: Long? = null
)
