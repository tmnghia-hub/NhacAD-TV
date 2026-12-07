package com.example.tvmusic.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RadioStationDto(
    @SerialName("stationuuid")
    val stationUuid: String = "",
    val name: String = "",
    val url: String = "",
    @SerialName("url_resolved")
    val urlResolved: String = "",
    val favicon: String = "",
    val tags: String = "",
    val country: String = "",
    @SerialName("countrycode")
    val countryCode: String = "",
    val codec: String = "",
    val bitrate: Int = 0,
    val hls: Int = 0,
    @SerialName("lastcheckok")
    val lastCheckOk: Int = 1,
    val votes: Int = 0
)
