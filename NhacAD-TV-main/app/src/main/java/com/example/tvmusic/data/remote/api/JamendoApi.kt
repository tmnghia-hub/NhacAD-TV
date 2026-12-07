package com.example.tvmusic.data.remote.api

import com.example.tvmusic.data.remote.dto.JamendoAlbumsResponse
import com.example.tvmusic.data.remote.dto.JamendoTracksResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface JamendoApi {

    @GET("tracks/")
    suspend fun getTracks(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 25,
        @Query("order") order: String? = "popularity_week",
        @Query("fuzzytags") fuzzyTags: String? = null,
        @Query("search") search: String? = null,
        @Query("album_id") albumId: String? = null,
        @Query("audioformat") audioFormat: String = "mp32",
        @Query("imagesize") imageSize: Int = 400,
        @Query("include") include: String = "musicinfo+lyrics",
        @Query("groupby") groupBy: String? = null
    ): JamendoTracksResponse

    @GET("albums/")
    suspend fun getAlbums(
        @Query("client_id") clientId: String,
        @Query("format") format: String = "json",
        @Query("limit") limit: Int = 20,
        @Query("order") order: String = "popularity_month",
        @Query("imagesize") imageSize: Int = 400
    ): JamendoAlbumsResponse
}
