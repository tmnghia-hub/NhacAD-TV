package com.example.tvmusic.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

@Serializable
data class JamendoTracksResponse(
    val results: List<JamendoTrackDto> = emptyList()
)

@Serializable
data class JamendoTrackDto(
    val id: String = "",
    val name: String = "",
    @SerialName("duration")
    val durationRaw: JsonPrimitive? = null,
    @SerialName("artist_name")
    val artistName: String = "",
    @SerialName("album_name")
    val albumName: String = "",
    @SerialName("album_image")
    val albumImage: String = "",
    val image: String = "",
    val audio: String = "",
    val lyrics: String? = null,
    @SerialName("musicinfo")
    val musicInfo: JamendoMusicInfoDto? = null
) {
    fun durationSeconds(): Long {
        val raw = durationRaw?.intOrNull
        if (raw != null) return raw.toLong()
        val text = durationRaw?.content ?: return 0L
        val parts = text.split(":")
        return if (parts.size == 2) {
            val min = parts[0].toLongOrNull() ?: 0L
            val sec = parts[1].toLongOrNull() ?: 0L
            min * 60L + sec
        } else {
            text.toLongOrNull() ?: 0L
        }
    }
}

@Serializable
data class JamendoMusicInfoDto(
    val tags: JamendoTagsDto? = null
)

@Serializable
data class JamendoTagsDto(
    val genres: List<String> = emptyList(),
    @SerialName("vartags")
    val varTags: List<String> = emptyList()
)

@Serializable
data class JamendoAlbumsResponse(
    val results: List<JamendoAlbumDto> = emptyList()
)

@Serializable
data class JamendoAlbumDto(
    val id: String = "",
    val name: String = "",
    @SerialName("artist_name")
    val artistName: String = "",
    val image: String = "",
    @SerialName("releasedate")
    val releaseDate: String? = null
)
