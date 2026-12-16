package com.example.tvmusic.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class GoogleDriveFileListResponse(
    val nextPageToken: String? = null,
    val files: List<GoogleDriveFileDto> = emptyList()
)

@Serializable
data class GoogleDriveFileDto(
    val id: String = "",
    val name: String = "",
    val mimeType: String = "",
    val size: String? = null,
    val thumbnailLink: String? = null
)
