package com.example.tvmusic.domain.model

data class Track(
    val id: String,
    val sourceId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String?,
    val streamUrl: String,
    val durationMs: Long,
    val source: MusicSource = MusicSource.GOOGLE_DRIVE,
    val isLive: Boolean = false,
    val tags: List<String> = emptyList(),
    val country: String? = null,
    val bitrateKbps: Int? = null,
    val lyrics: String? = null,
    val lyricsUrl: String? = null,
    val formatLabel: String? = null,
    val fileSizeBytes: Long? = null
)
