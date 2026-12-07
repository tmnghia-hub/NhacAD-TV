package com.example.tvmusic.data.datasource

import com.example.tvmusic.BuildConfig
import com.example.tvmusic.data.mapper.toAlbumOrNull
import com.example.tvmusic.data.mapper.toTrackOrNull
import com.example.tvmusic.data.remote.api.JamendoApi
import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.Track
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JamendoDataSource @Inject constructor(
    private val api: JamendoApi
) {
    private val clientId: String
        get() = BuildConfig.JAMENDO_CLIENT_ID.trim()

    val isConfigured: Boolean
        get() = clientId.isNotBlank()

    suspend fun getFeaturedTracks(
        fuzzyTags: String? = null,
        limit: Int = 25
    ): List<Track> {
        if (!isConfigured) return emptyList()
        return api.getTracks(
            clientId = clientId,
            limit = limit,
            fuzzyTags = fuzzyTags,
            groupBy = "artist_id"
        ).results.mapNotNull { it.toTrackOrNull() }
    }

    suspend fun searchTracks(query: String, limit: Int = 25): List<Track> {
        if (!isConfigured) return emptyList()
        return api.getTracks(
            clientId = clientId,
            limit = limit,
            order = null,
            search = query
        ).results.mapNotNull { it.toTrackOrNull() }
    }

    suspend fun getPopularAlbums(limit: Int = 20): List<Album> {
        if (!isConfigured) return emptyList()
        return api.getAlbums(
            clientId = clientId,
            limit = limit
        ).results.mapNotNull { it.toAlbumOrNull() }
    }

    suspend fun getAlbumTracks(albumId: String): List<Track> {
        if (!isConfigured || albumId.isBlank()) return emptyList()
        return api.getTracks(
            clientId = clientId,
            limit = 50,
            order = null,
            albumId = albumId
        ).results.mapNotNull { it.toTrackOrNull() }
    }
}
