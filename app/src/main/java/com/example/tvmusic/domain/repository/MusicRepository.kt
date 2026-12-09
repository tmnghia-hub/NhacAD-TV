package com.example.tvmusic.domain.repository

import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.flow.Flow

interface MusicRepository {
    fun observeHomeSections(forceRefresh: Boolean = false): Flow<List<HomeSection>>
    suspend fun getHomeSections(forceRefresh: Boolean = false): Result<List<HomeSection>>
    suspend fun getTracksBySource(source: MusicSource): Result<List<Track>>
    suspend fun searchAll(query: String, sourceFilter: MusicSource? = null): Result<SearchResult>
    suspend fun getJamendoAlbums(limit: Int = 20): Result<List<Album>>
    suspend fun getAlbumTracks(album: Album): Result<List<Track>>
    suspend fun registerRadioClick(stationUuid: String)

    fun observeFavorites(): Flow<List<Track>>
    fun observeFavoriteIds(): Flow<Set<String>>
    suspend fun toggleFavorite(track: Track)

    fun observeRecentTracks(): Flow<List<Track>>
    suspend fun recordPlayHistory(track: Track)

    fun observeDriveEntries(): Flow<List<DriveEntry>>
    fun observeDriveTracks(): Flow<List<Track>>
    fun observeDriveApiKey(): Flow<String>
    suspend fun saveDriveApiKey(apiKey: String)
    suspend fun addGoogleDriveLink(rawInput: String, customTitle: String? = null): Result<Int>
    suspend fun removeGoogleDriveEntry(entryId: String)
    suspend fun refreshGoogleDrive(): Result<Int>
}
