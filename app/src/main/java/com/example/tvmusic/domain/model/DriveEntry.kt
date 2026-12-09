package com.example.tvmusic.domain.model

data class DriveEntry(
    val id: String,
    val driveId: String,
    val title: String,
    val isFolder: Boolean,
    val originalUrl: String,
    val trackCount: Int = 0
)
