package com.example.tvmusic.data.remote.api

import com.example.tvmusic.data.remote.dto.ArchiveMetadataResponse
import com.example.tvmusic.data.remote.dto.ArchiveSearchResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ArchiveOrgApi {

    @GET("advancedsearch.php")
    suspend fun searchAudioItems(
        @Query("q") query: String,
        @Query("fl[]") fields: List<String> = listOf("identifier", "title", "creator", "date"),
        @Query("sort[]") sort: String = "downloads desc",
        @Query("rows") rows: Int = 12,
        @Query("output") output: String = "json"
    ): ArchiveSearchResponse

    @GET("metadata/{identifier}")
    suspend fun getItemMetadata(
        @Path("identifier") identifier: String
    ): ArchiveMetadataResponse
}
