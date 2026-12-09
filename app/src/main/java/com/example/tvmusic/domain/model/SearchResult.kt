package com.example.tvmusic.domain.model

data class SearchResult(
    val query: String,
    val driveTracks: List<Track> = emptyList(),
    val radioStations: List<Track> = emptyList(),
    val audiusTracks: List<Track> = emptyList(),
    val jamendoTracks: List<Track> = emptyList(),
    val archiveTracks: List<Track> = emptyList()
) {
    val isEmpty: Boolean
        get() = driveTracks.isEmpty() &&
            radioStations.isEmpty() &&
            audiusTracks.isEmpty() &&
            jamendoTracks.isEmpty() &&
            archiveTracks.isEmpty()
}
