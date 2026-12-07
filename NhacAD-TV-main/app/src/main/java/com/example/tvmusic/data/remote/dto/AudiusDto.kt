package com.example.tvmusic.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AudiusHostsResponse(
    val data: List<String> = emptyList()
)

@Serializable
data class AudiusTracksResponse(
    val data: List<AudiusTrackDto> = emptyList()
)

@Serializable
data class AudiusTrackDto(
    val id: String = "",
    val title: String = "",
    val duration: Int = 0,
    val genre: String? = null,
    val mood: String? = null,
    val tags: String? = null,
    @SerialName("is_streamable")
    val isStreamable: Boolean = true,
    val artwork: AudiusArtworkDto? = null,
    val user: AudiusUserDto? = null
)

@Serializable
data class AudiusArtworkDto(
    @SerialName("150x150")
    val small: String? = null,
    @SerialName("480x480")
    val medium: String? = null,
    @SerialName("1000x1000")
    val large: String? = null
)

@Serializable
data class AudiusUserDto(
    val id: String = "",
    val name: String = "",
    val handle: String = ""
)
