package com.example.tvmusic.domain.model

enum class SectionStyle {
    HORIZONTAL_CARDS,
    RADIO_STATION_ROW
}

data class HomeSection(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val source: MusicSource? = null,
    val style: SectionStyle = SectionStyle.HORIZONTAL_CARDS,
    val tracks: List<Track>
)
