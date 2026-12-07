package com.example.tvmusic.data.remote.api

import com.example.tvmusic.data.remote.dto.RadioStationDto
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface RadioBrowserApi {

    @GET
    suspend fun getStationsByCountry(
        @Url url: String,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "votes",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 40
    ): List<RadioStationDto>

    @GET
    suspend fun getTopVotedStations(
        @Url url: String,
        @Query("hidebroken") hideBroken: Boolean = true
    ): List<RadioStationDto>

    @GET
    suspend fun searchStations(
        @Url url: String,
        @Query("name") name: String,
        @Query("hidebroken") hideBroken: Boolean = true,
        @Query("order") order: String = "clickcount",
        @Query("reverse") reverse: Boolean = true,
        @Query("limit") limit: Int = 30
    ): List<RadioStationDto>

    @GET
    suspend fun registerClick(@Url url: String): ResponseBody
}
