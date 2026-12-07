package com.example.tvmusic.data.local

import androidx.annotation.Keep
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Keep
@Serializable
data class StoredTrackDto(
    val id: String,
    val sourceId: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUrl: String? = null,
    val streamUrl: String,
    val durationMs: Long,
    val sourceName: String,
    val isLive: Boolean = false,
    val tags: List<String> = emptyList(),
    val country: String? = null,
    val bitrateKbps: Int? = null,
    val lyrics: String? = null
)

@Singleton
class LocalLibraryDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private val favoritesKey = stringPreferencesKey("favorite_tracks_json")
    private val recentKey = stringPreferencesKey("recent_tracks_json")
    private val maxRecentCount = 50

    fun observeFavorites(): Flow<List<Track>> {
        return dataStore.data.map { prefs ->
            decodeTracks(prefs[favoritesKey])
        }
    }

    fun observeFavoriteIds(): Flow<Set<String>> {
        return observeFavorites().map { tracks -> tracks.map { it.id }.toSet() }
    }

    suspend fun toggleFavorite(track: Track) {
        dataStore.edit { prefs ->
            val current = decodeTracks(prefs[favoritesKey]).toMutableList()
            val existingIndex = current.indexOfFirst { it.id == track.id }
            if (existingIndex >= 0) {
                current.removeAt(existingIndex)
            } else {
                current.add(0, track)
            }
            prefs[favoritesKey] = encodeTracks(current)
        }
    }

    fun observeRecentTracks(): Flow<List<Track>> {
        return dataStore.data.map { prefs ->
            decodeTracks(prefs[recentKey])
        }
    }

    suspend fun recordPlayHistory(track: Track) {
        dataStore.edit { prefs ->
            val current = decodeTracks(prefs[recentKey]).toMutableList()
            current.removeAll { it.id == track.id }
            current.add(0, track)
            val trimmed = current.take(maxRecentCount)
            prefs[recentKey] = encodeTracks(trimmed)
        }
    }

    private fun decodeTracks(raw: String?): List<Track> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<StoredTrackDto>>(raw).map { dto ->
                Track(
                    id = dto.id,
                    sourceId = dto.sourceId,
                    title = dto.title,
                    artist = dto.artist,
                    album = dto.album,
                    artworkUrl = dto.artworkUrl,
                    streamUrl = dto.streamUrl,
                    durationMs = dto.durationMs,
                    source = MusicSource.entries.firstOrNull { it.name == dto.sourceName }
                        ?: MusicSource.RADIO_BROWSER,
                    isLive = dto.isLive,
                    tags = dto.tags,
                    country = dto.country,
                    bitrateKbps = dto.bitrateKbps,
                    lyrics = dto.lyrics
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeTracks(tracks: List<Track>): String {
        val dtos = tracks.map { track ->
            StoredTrackDto(
                id = track.id,
                sourceId = track.sourceId,
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUrl = track.artworkUrl,
                streamUrl = track.streamUrl,
                durationMs = track.durationMs,
                sourceName = track.source.name,
                isLive = track.isLive,
                tags = track.tags,
                country = track.country,
                bitrateKbps = track.bitrateKbps,
                lyrics = track.lyrics
            )
        }
        return json.encodeToString(dtos)
    }
}
