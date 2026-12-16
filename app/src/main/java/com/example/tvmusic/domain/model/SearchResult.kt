package com.example.tvmusic.domain.model

data class SearchResult(
    val query: String,
    val driveTracks: List<Track> = emptyList()
) {
    val isEmpty: Boolean
        get() = driveTracks.isEmpty()
}
