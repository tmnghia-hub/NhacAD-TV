package com.example.tvmusic.data.remote.api

import com.example.tvmusic.data.remote.dto.AudiusHostsResponse
import com.example.tvmusic.data.remote.dto.AudiusTracksResponse
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface AudiusApi {

    @GET
    suspend fun getDiscoveryHosts(@Url url: String = "https://api.audius.co"): AudiusHostsResponse

    @GET
    suspend fun getTrendingTracks(
        @Url url: String,
        @Query("genre") genre: String? = null,
        @Query("limit") limit: Int = 25,
        @Query("app_name") appName: String = "TvMusic"
    ): AudiusTracksResponse

    @GET
    suspend fun searchTracks(
        @Url url: String,
        @Query("query") query: String,
        @Query("limit") limit: Int = 25,
        @Query("app_name") appName: String = "TvMusic"
    ): AudiusTracksResponse
}
