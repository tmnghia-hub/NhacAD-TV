package com.example.tvmusic.data.local

import androidx.annotation.Keep
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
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
    val sourceName: String = MusicSource.GOOGLE_DRIVE.name,
    val isLive: Boolean = false,
    val tags: List<String> = emptyList(),
    val country: String? = null,
    val bitrateKbps: Int? = null,
    val lyrics: String? = null,
    val lyricsUrl: String? = null,
    val formatLabel: String? = null,
    val fileSizeBytes: Long? = null
)

@Keep
@Serializable
data class StoredDriveEntryDto(
    val id: String,
    val driveId: String,
    val title: String,
    val isFolder: Boolean,
    val originalUrl: String,
    val trackCount: Int = 0
)

@Singleton
class LocalLibraryDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) {
    private val favoritesKey = stringPreferencesKey("favorite_tracks_json")
    private val recentKey = stringPreferencesKey("recent_tracks_json")
    private val searchHistoryKey = stringPreferencesKey("search_history_json")
    private val driveEntriesKey = stringPreferencesKey("drive_entries_json")
    private val driveTracksKey = stringPreferencesKey("drive_tracks_json")
    private val driveApiKeyPref = stringPreferencesKey("drive_api_key")
    private val autoSyncPref = booleanPreferencesKey("drive_auto_sync_enabled")
    private val lastSyncMsPref = longPreferencesKey("drive_last_sync_ms")
    private val maxRecentCount = 60
    private val maxSearchHistoryCount = 10

    fun observeFavorites(): Flow<List<Track>> = dataStore.data.map { decodeTracks(it[favoritesKey]) }
    fun observeFavoriteIds(): Flow<Set<String>> = observeFavorites().map { tracks -> tracks.map { it.id }.toSet() }

    suspend fun toggleFavorite(track: Track) {
        dataStore.edit { prefs ->
            val current = decodeTracks(prefs[favoritesKey]).toMutableList()
            val idx = current.indexOfFirst { it.id == track.id }
            if (idx >= 0) current.removeAt(idx) else current.add(0, track)
            prefs[favoritesKey] = encodeTracks(current)
        }
    }

    fun observeRecentTracks(): Flow<List<Track>> = dataStore.data.map { decodeTracks(it[recentKey]) }

    suspend fun recordPlayHistory(track: Track) {
        dataStore.edit { prefs ->
            val current = decodeTracks(prefs[recentKey]).toMutableList()
            current.removeAll { it.id == track.id }
            current.add(0, track)
            prefs[recentKey] = encodeTracks(current.take(maxRecentCount))
        }
    }

    fun observeSearchHistory(): Flow<List<String>> = dataStore.data.map { decodeStringList(it[searchHistoryKey]) }

    suspend fun recordSearchHistory(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        dataStore.edit { prefs ->
            val current = decodeStringList(prefs[searchHistoryKey]).toMutableList()
            current.removeAll { it.equals(trimmed, ignoreCase = true) }
            current.add(0, trimmed)
            prefs[searchHistoryKey] = json.encodeToString(current.take(maxSearchHistoryCount))
        }
    }

    suspend fun removeSearchHistory(query: String) {
        dataStore.edit { prefs ->
            val current = decodeStringList(prefs[searchHistoryKey]).toMutableList()
            current.removeAll { it.equals(query, ignoreCase = true) }
            prefs[searchHistoryKey] = json.encodeToString(current)
        }
    }

    suspend fun clearSearchHistory() {
        dataStore.edit { prefs -> prefs.remove(searchHistoryKey) }
    }

    fun observeDriveEntries(): Flow<List<DriveEntry>> = dataStore.data.map { decodeDriveEntries(it[driveEntriesKey]) }
    fun observeDriveTracks(): Flow<List<Track>> = dataStore.data.map { decodeTracks(it[driveTracksKey]) }
    fun observeDriveApiKey(): Flow<String> = dataStore.data.map { it[driveApiKeyPref].orEmpty() }
    fun observeAutoSyncEnabled(): Flow<Boolean> = dataStore.data.map { it[autoSyncPref] ?: true }
    fun observeLastSyncTimeMs(): Flow<Long> = dataStore.data.map { it[lastSyncMsPref] ?: 0L }

    suspend fun getDriveEntriesSnapshot(): List<DriveEntry> = decodeDriveEntries(dataStore.data.first()[driveEntriesKey])
    suspend fun getDriveTracksSnapshot(): List<Track> = decodeTracks(dataStore.data.first()[driveTracksKey])
    suspend fun getDriveApiKeySnapshot(): String = dataStore.data.first()[driveApiKeyPref].orEmpty()
    suspend fun isAutoSyncEnabledSnapshot(): Boolean = dataStore.data.first()[autoSyncPref] ?: true
    suspend fun getLastSyncTimeMsSnapshot(): Long = dataStore.data.first()[lastSyncMsPref] ?: 0L

    suspend fun saveDriveApiKey(apiKey: String) { dataStore.edit { it[driveApiKeyPref] = apiKey.trim() } }
    suspend fun setAutoSyncEnabled(enabled: Boolean) { dataStore.edit { it[autoSyncPref] = enabled } }

    suspend fun upsertDriveEntry(entry: DriveEntry, tracksForEntry: List<Track>) {
        dataStore.edit { prefs ->
            val entries = decodeDriveEntries(prefs[driveEntriesKey]).toMutableList()
            entries.removeAll { it.driveId == entry.driveId || it.id == entry.id }
            entries.add(0, entry.copy(trackCount = tracksForEntry.size))
            prefs[driveEntriesKey] = json.encodeToString(entries.map {
                StoredDriveEntryDto(it.id, it.driveId, it.title, it.isFolder, it.originalUrl, it.trackCount)
            })
            val existingTracks = decodeTracks(prefs[driveTracksKey]).toMutableList()
            val newIds = tracksForEntry.map { it.id }.toSet()
            existingTracks.removeAll { it.id in newIds }
            existingTracks.addAll(0, tracksForEntry)
            prefs[driveTracksKey] = encodeTracks(existingTracks)
            prefs[lastSyncMsPref] = System.currentTimeMillis()
        }
    }

    suspend fun replaceAllDriveTracks(entries: List<DriveEntry>, allTracks: List<Track>, syncTimeMs: Long) {
        dataStore.edit { prefs ->
            prefs[driveEntriesKey] = json.encodeToString(entries.map {
                StoredDriveEntryDto(it.id, it.driveId, it.title, it.isFolder, it.originalUrl, it.trackCount)
            })
            prefs[driveTracksKey] = encodeTracks(allTracks)
            prefs[lastSyncMsPref] = syncTimeMs
        }
    }

    suspend fun removeDriveEntry(entryId: String) {
        dataStore.edit { prefs ->
            val entries = decodeDriveEntries(prefs[driveEntriesKey]).toMutableList()
            val removed = entries.firstOrNull { it.id == entryId }
            entries.removeAll { it.id == entryId }
            prefs[driveEntriesKey] = json.encodeToString(entries.map {
                StoredDriveEntryDto(it.id, it.driveId, it.title, it.isFolder, it.originalUrl, it.trackCount)
            })
            if (removed != null && !removed.isFolder) {
                val tracks = decodeTracks(prefs[driveTracksKey]).toMutableList()
                tracks.removeAll { it.sourceId == removed.driveId }
                prefs[driveTracksKey] = encodeTracks(tracks)
            }
        }
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeDriveEntries(raw: String?): List<DriveEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<StoredDriveEntryDto>>(raw).map {
                DriveEntry(it.id, it.driveId, it.title, it.isFolder, it.originalUrl, it.trackCount)
            }
        }.getOrDefault(emptyList())
    }

    private fun decodeTracks(raw: String?): List<Track> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<StoredTrackDto>>(raw).map { it.toDomain() } }.getOrDefault(emptyList())
    }

    private fun encodeTracks(tracks: List<Track>): String = json.encodeToString(tracks.map { it.toStored() })

    private fun StoredTrackDto.toDomain(): Track = Track(
        id = id, sourceId = sourceId, title = title, artist = artist, album = album,
        artworkUrl = artworkUrl, streamUrl = streamUrl, durationMs = durationMs,
        source = MusicSource.GOOGLE_DRIVE, isLive = false, tags = tags, country = country,
        bitrateKbps = bitrateKbps, lyrics = lyrics, lyricsUrl = lyricsUrl,
        formatLabel = formatLabel, fileSizeBytes = fileSizeBytes
    )

    private fun Track.toStored(): StoredTrackDto = StoredTrackDto(
        id = id, sourceId = sourceId, title = title, artist = artist, album = album,
        artworkUrl = artworkUrl, streamUrl = streamUrl, durationMs = durationMs,
        sourceName = source.name, isLive = false, tags = tags, country = country,
        bitrateKbps = bitrateKbps, lyrics = lyrics, lyricsUrl = lyricsUrl,
        formatLabel = formatLabel, fileSizeBytes = fileSizeBytes
    )
}
