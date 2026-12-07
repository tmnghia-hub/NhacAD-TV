package com.example.tvmusic.domain.model

data class Album(
    val id: String,
    val sourceId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val source: MusicSource,
    val releaseDate: String? = null,
    val trackCount: Int = 0
)
