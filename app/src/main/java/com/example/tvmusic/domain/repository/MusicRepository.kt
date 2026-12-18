package com.example.tvmusic.domain.repository

import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    fun observeHomeSections(forceRefresh: Boolean = false): Flow<List<HomeSection>>
    suspend fun getHomeSections(forceRefresh: Boolean = false): Result<List<HomeSection>>
    suspend fun searchDrive(query: String, folderFilter: String? = null, formatFilter: String? = null): SearchResult
    suspend fun getTrackLyrics(track: Track): String?

    fun observeFavorites(): Flow<List<Track>>
    fun observeFavoriteIds(): Flow<Set<String>>
    suspend fun toggleFavorite(track: Track)

    fun observeRecentTracks(): Flow<List<Track>>
    suspend fun recordPlayHistory(track: Track)

    fun observeSearchHistory(): Flow<List<String>>
    suspend fun recordSearchHistory(query: String)
    suspend fun removeSearchHistory(query: String)
    suspend fun clearSearchHistory()

    fun observeDriveEntries(): Flow<List<DriveEntry>>
    fun observeDriveTracks(): Flow<List<Track>>
    fun observeDriveApiKey(): Flow<String>
    fun observeAutoSyncEnabled(): Flow<Boolean>
    fun observeLastSyncTimeMs(): Flow<Long>

    suspend fun saveDriveApiKey(apiKey: String)
    suspend fun setAutoSyncEnabled(enabled: Boolean)
    suspend fun addGoogleDriveLink(rawInput: String, customTitle: String? = null): Result<Int>
    suspend fun removeGoogleDriveEntry(entryId: String)
    suspend fun refreshGoogleDrive(): Result<Int>
    suspend fun syncDriveIfDue(force: Boolean = false): Result<Int>
}
