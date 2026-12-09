package com.example.tvmusic.data.local

import androidx.annotation.Keep
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.SectionStyle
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
    val sourceName: String,
    val isLive: Boolean = false,
    val tags: List<String> = emptyList(),
    val country: String? = null,
    val bitrateKbps: Int? = null,
    val lyrics: String? = null,
    val formatLabel: String? = null,
    val fileSizeBytes: Long? = null
)

@Keep
@Serializable
data class StoredHomeSectionDto(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val sourceName: String? = null,
    val styleName: String = SectionStyle.HORIZONTAL_CARDS.name,
    val tracks: List<StoredTrackDto> = emptyList()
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
    private val cachedHomeKey = stringPreferencesKey("cached_home_sections_json")
    private val driveEntriesKey = stringPreferencesKey("drive_entries_json")
    private val driveTracksKey = stringPreferencesKey("drive_tracks_json")
    private val driveApiKeyPref = stringPreferencesKey("drive_api_key")
    private val maxRecentCount = 50

    fun observeFavorites(): Flow<List<Track>> = dataStore.data.map { decodeTracks(it[favoritesKey]) }
    fun observeFavoriteIds(): Flow<Set<String>> = observeFavorites().map { tracks -> tracks.map { it.id }.toSet() }

    suspend fun toggleFavorite(track: Track) {
        dataStore.edit { prefs ->
            val current = decodeTracks(prefs[favoritesKey]).toMutableList()
            val existingIndex = current.indexOfFirst { it.id == track.id }
            if (existingIndex >= 0) current.removeAt(existingIndex) else current.add(0, track)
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

    suspend fun getCachedHomeSections(): List<HomeSection> {
        val raw = dataStore.data.first()[cachedHomeKey] ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<StoredHomeSectionDto>>(raw).map { dto ->
                HomeSection(
                    id = dto.id,
                    title = dto.title,
                    subtitle = dto.subtitle,
                    source = dto.sourceName?.let { name -> MusicSource.entries.firstOrNull { it.name == name } },
                    style = SectionStyle.entries.firstOrNull { it.name == dto.styleName } ?: SectionStyle.HORIZONTAL_CARDS,
                    tracks = dto.tracks.map { it.toDomain() }
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveCachedHomeSections(sections: List<HomeSection>) {
        if (sections.isEmpty()) return
        val dtos = sections.map { s ->
            StoredHomeSectionDto(
                id = s.id,
                title = s.title,
                subtitle = s.subtitle,
                sourceName = s.source?.name,
                styleName = s.style.name,
                tracks = s.tracks.take(20).map { it.toStored() }
            )
        }
        dataStore.edit { prefs -> prefs[cachedHomeKey] = json.encodeToString(dtos) }
    }

    fun observeDriveEntries(): Flow<List<DriveEntry>> = dataStore.data.map { decodeDriveEntries(it[driveEntriesKey]) }
    fun observeDriveTracks(): Flow<List<Track>> = dataStore.data.map { decodeTracks(it[driveTracksKey]) }
    fun observeDriveApiKey(): Flow<String> = dataStore.data.map { it[driveApiKeyPref].orEmpty() }

    suspend fun getDriveEntriesSnapshot(): List<DriveEntry> = decodeDriveEntries(dataStore.data.first()[driveEntriesKey])
    suspend fun getDriveTracksSnapshot(): List<Track> = decodeTracks(dataStore.data.first()[driveTracksKey])
    suspend fun getDriveApiKeySnapshot(): String = dataStore.data.first()[driveApiKeyPref].orEmpty()

    suspend fun saveDriveApiKey(apiKey: String) {
        dataStore.edit { prefs -> prefs[driveApiKeyPref] = apiKey.trim() }
    }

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
        }
    }

    suspend fun replaceAllDriveTracks(entries: List<DriveEntry>, allTracks: List<Track>) {
        dataStore.edit { prefs ->
            prefs[driveEntriesKey] = json.encodeToString(entries.map {
                StoredDriveEntryDto(it.id, it.driveId, it.title, it.isFolder, it.originalUrl, it.trackCount)
            })
            prefs[driveTracksKey] = encodeTracks(allTracks)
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
        source = MusicSource.entries.firstOrNull { it.name == sourceName } ?: MusicSource.RADIO_BROWSER,
        isLive = isLive, tags = tags, country = country, bitrateKbps = bitrateKbps,
        lyrics = lyrics, formatLabel = formatLabel, fileSizeBytes = fileSizeBytes
    )

    private fun Track.toStored(): StoredTrackDto = StoredTrackDto(
        id = id, sourceId = sourceId, title = title, artist = artist, album = album,
        artworkUrl = artworkUrl, streamUrl = streamUrl, durationMs = durationMs,
        sourceName = source.name, isLive = isLive, tags = tags, country = country,
        bitrateKbps = bitrateKbps, lyrics = lyrics, formatLabel = formatLabel, fileSizeBytes = fileSizeBytes
    )
}
