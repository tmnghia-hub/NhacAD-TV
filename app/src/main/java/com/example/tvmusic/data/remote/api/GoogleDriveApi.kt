package com.example.tvmusic.data.remote.api

import com.example.tvmusic.data.remote.dto.GoogleDriveFileListResponse
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.HEAD
import retrofit2.http.Query
import retrofit2.http.Url

interface GoogleDriveApi {
    @GET("drive/v3/files")
    suspend fun listFiles(
        @Query("q") query: String,
        @Query("key") apiKey: String,
        @Query("fields") fields: String = "nextPageToken,files(id,name,mimeType,size,thumbnailLink)",
        @Query("pageSize") pageSize: Int = 100,
        @Query("pageToken") pageToken: String? = null,
        @Query("orderBy") orderBy: String = "folder,name"
    ): GoogleDriveFileListResponse

    @GET
    suspend fun downloadBody(@Url url: String): ResponseBody

    @HEAD
    suspend fun headFile(@Url url: String): Response<Void>
}
