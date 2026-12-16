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
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val playbackSpeed: Float = 1.0f,
    val isMuted: Boolean = false,
    val sleepTimerRemainingMs: Long? = null,
    val embeddedArtwork: ByteArray? = null,
    val embeddedLyrics: String? = null,
    val errorMessage: String? = null
)
