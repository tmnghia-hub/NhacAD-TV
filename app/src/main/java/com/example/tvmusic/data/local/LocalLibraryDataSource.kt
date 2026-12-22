package com.example.tvmusic.data.local

import android.content.Context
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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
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
    @ApplicationContext private val context: Context,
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

    // Danh sách bài Drive có thể lên tới hàng nghìn bài (hàng trăm KB JSON). DataStore ghi lại TOÀN BỘ file
    // mỗi lần sửa (kể cả chỉ bấm yêu thích), nên tách riêng ra một file để thao tác nhỏ không phải ghi lại cả khối này.
    private val driveTracksFile = File(context.filesDir, "drive_tracks_v1.json")

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val loadMutex = Mutex()
    private val writeMutex = Mutex()
    @Volatile
    private var isLoaded = false

    private val favoritesFlow = MutableStateFlow<List<Track>>(emptyList())
    private val recentFlow = MutableStateFlow<List<Track>>(emptyList())
    private val searchHistoryFlow = MutableStateFlow<List<String>>(emptyList())
    private val driveEntriesFlow = MutableStateFlow<List<DriveEntry>>(emptyList())
    private val driveTracksFlow = MutableStateFlow<List<Track>>(emptyList())
    private val driveApiKeyFlow = MutableStateFlow("")
    private val autoSyncFlow = MutableStateFlow(true)
    private val lastSyncMsFlow = MutableStateFlow(0L)

    init {
        ioScope.launch { ensureLoaded() }
    }

    private suspend fun ensureLoaded() {
        if (isLoaded) return
        loadMutex.withLock {
            if (isLoaded) return
            val prefs = withContext(Dispatchers.IO) { dataStore.data.first() }
            withContext(Dispatchers.Default) {
                favoritesFlow.value = decodeTracks(prefs[favoritesKey])
                recentFlow.value = decodeTracks(prefs[recentKey])
                searchHistoryFlow.value = decodeStringList(prefs[searchHistoryKey])
                driveEntriesFlow.value = decodeDriveEntries(prefs[driveEntriesKey])
                val fileJson = readDriveTracksFile()
                val legacyJson = prefs[driveTracksKey]
                driveTracksFlow.value = decodeTracks(fileJson ?: legacyJson)
                if (fileJson == null && !legacyJson.isNullOrBlank()) {
                    // Di chuyển dữ liệu cũ từ DataStore sang file riêng (chỉ làm một lần).
                    writeDriveTracksFile(legacyJson)
                    runCatching { dataStore.edit { it.remove(driveTracksKey) } }
                }
                driveApiKeyFlow.value = prefs[driveApiKeyPref].orEmpty()
                autoSyncFlow.value = prefs[autoSyncPref] ?: true
                lastSyncMsFlow.value = prefs[lastSyncMsPref] ?: 0L
            }
            isLoaded = true
        }
    }

    fun observeFavorites(): Flow<List<Track>> = favoritesFlow.asStateFlow()
    fun observeFavoriteIds(): Flow<Set<String>> = favoritesFlow.map { tracks -> tracks.map { it.id }.toSet() }

    suspend fun toggleFavorite(track: Track) {
        ensureLoaded()
        writeMutex.withLock {
            val current = favoritesFlow.value.toMutableList()
            val idx = current.indexOfFirst { it.id == track.id }
            if (idx >= 0) current.removeAt(idx) else current.add(0, track)
            favoritesFlow.value = current
            val encoded = withContext(Dispatchers.Default) { encodeTracks(current) }
            withContext(Dispatchers.IO) { dataStore.edit { it[favoritesKey] = encoded } }
        }
    }

    fun observeRecentTracks(): Flow<List<Track>> = recentFlow.asStateFlow()

    suspend fun recordPlayHistory(track: Track) {
        ensureLoaded()
        writeMutex.withLock {
            val current = recentFlow.value.toMutableList()
            current.removeAll { it.id == track.id }
            current.add(0, track)
            val trimmed = current.take(maxRecentCount)
            recentFlow.value = trimmed
            val encoded = withContext(Dispatchers.Default) { encodeTracks(trimmed) }
            withContext(Dispatchers.IO) { dataStore.edit { it[recentKey] = encoded } }
        }
    }

    fun observeSearchHistory(): Flow<List<String>> = searchHistoryFlow.asStateFlow()

    suspend fun recordSearchHistory(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        ensureLoaded()
        writeMutex.withLock {
            val current = searchHistoryFlow.value.toMutableList()
            current.removeAll { it.equals(trimmed, ignoreCase = true) }
            current.add(0, trimmed)
            val updated = current.take(maxSearchHistoryCount)
            searchHistoryFlow.value = updated
            val encoded = json.encodeToString(updated)
            withContext(Dispatchers.IO) { dataStore.edit { it[searchHistoryKey] = encoded } }
        }
    }

    suspend fun removeSearchHistory(query: String) {
        ensureLoaded()
        writeMutex.withLock {
            val current = searchHistoryFlow.value.toMutableList()
            current.removeAll { it.equals(query, ignoreCase = true) }
            searchHistoryFlow.value = current
            val encoded = json.encodeToString(current)
            withContext(Dispatchers.IO) { dataStore.edit { it[searchHistoryKey] = encoded } }
        }
    }

    suspend fun clearSearchHistory() {
        ensureLoaded()
        writeMutex.withLock {
            searchHistoryFlow.value = emptyList()
            withContext(Dispatchers.IO) { dataStore.edit { it.remove(searchHistoryKey) } }
        }
    }

    fun observeDriveEntries(): Flow<List<DriveEntry>> = driveEntriesFlow.asStateFlow()
    fun observeDriveTracks(): Flow<List<Track>> = driveTracksFlow.asStateFlow()
    fun observeDriveApiKey(): Flow<String> = driveApiKeyFlow.asStateFlow()
    fun observeAutoSyncEnabled(): Flow<Boolean> = autoSyncFlow.asStateFlow()
    fun observeLastSyncTimeMs(): Flow<Long> = lastSyncMsFlow.asStateFlow()

    suspend fun getDriveEntriesSnapshot(): List<DriveEntry> { ensureLoaded(); return driveEntriesFlow.value }
    suspend fun getDriveTracksSnapshot(): List<Track> { ensureLoaded(); return driveTracksFlow.value }
    suspend fun getRecentTracksSnapshot(): List<Track> { ensureLoaded(); return recentFlow.value }
    suspend fun getFavoritesSnapshot(): List<Track> { ensureLoaded(); return favoritesFlow.value }
    suspend fun getDriveApiKeySnapshot(): String { ensureLoaded(); return driveApiKeyFlow.value }
    suspend fun isAutoSyncEnabledSnapshot(): Boolean { ensureLoaded(); return autoSyncFlow.value }
    suspend fun getLastSyncTimeMsSnapshot(): Long { ensureLoaded(); return lastSyncMsFlow.value }

    suspend fun saveDriveApiKey(apiKey: String) {
        ensureLoaded()
        val trimmed = apiKey.trim()
        writeMutex.withLock {
            driveApiKeyFlow.value = trimmed
            withContext(Dispatchers.IO) { dataStore.edit { it[driveApiKeyPref] = trimmed } }
        }
    }

    suspend fun setAutoSyncEnabled(enabled: Boolean) {
        ensureLoaded()
        writeMutex.withLock {
            autoSyncFlow.value = enabled
            withContext(Dispatchers.IO) { dataStore.edit { it[autoSyncPref] = enabled } }
        }
    }

    suspend fun appendProgressiveDriveTracks(tracks: List<Track>) {
        if (tracks.isEmpty()) return
        ensureLoaded()
        writeMutex.withLock {
            val current = driveTracksFlow.value
            val existingIds = current.mapTo(HashSet(current.size)) { it.id }
            val added = tracks.filter { it.id !in existingIds }
            if (added.isNotEmpty()) {
                driveTracksFlow.value = current + added
            }
        }
    }

    suspend fun upsertDriveEntry(entry: DriveEntry, tracksForEntry: List<Track>) {
        ensureLoaded()
        writeMutex.withLock {
            val entries = driveEntriesFlow.value.toMutableList()
            entries.removeAll { it.driveId == entry.driveId || it.id == entry.id }
            entries.add(0, entry.copy(trackCount = tracksForEntry.size))

            val existingTracks = driveTracksFlow.value.toMutableList()
            val newIds = tracksForEntry.mapTo(HashSet(tracksForEntry.size)) { it.id }
            existingTracks.removeAll { it.id in newIds }
            existingTracks.addAll(0, tracksForEntry)

            val now = System.currentTimeMillis()
            driveEntriesFlow.value = entries
            driveTracksFlow.value = existingTracks
            lastSyncMsFlow.value = now

            val (encodedEntries, encodedTracks) = withContext(Dispatchers.Default) {
                encodeDriveEntries(entries) to encodeTracks(existingTracks)
            }
            withContext(Dispatchers.IO) {
                writeDriveTracksFile(encodedTracks)
                dataStore.edit { prefs ->
                    prefs[driveEntriesKey] = encodedEntries
                    prefs[lastSyncMsPref] = now
                }
            }
        }
    }

    suspend fun replaceAllDriveTracks(entries: List<DriveEntry>, allTracks: List<Track>, syncTimeMs: Long) {
        ensureLoaded()
        writeMutex.withLock {
            // Dữ liệu không đổi sau khi đồng bộ (trường hợp phổ biến nhất): chỉ cập nhật mốc thời gian,
            // không mã hoá JSON và ghi đĩa lại toàn bộ.
            val unchanged = driveEntriesFlow.value == entries && driveTracksFlow.value == allTracks
            lastSyncMsFlow.value = syncTimeMs
            if (unchanged) {
                withContext(Dispatchers.IO) { dataStore.edit { it[lastSyncMsPref] = syncTimeMs } }
                return@withLock
            }

            driveEntriesFlow.value = entries
            driveTracksFlow.value = allTracks

            val (encodedEntries, encodedTracks) = withContext(Dispatchers.Default) {
                encodeDriveEntries(entries) to encodeTracks(allTracks)
            }
            withContext(Dispatchers.IO) {
                writeDriveTracksFile(encodedTracks)
                dataStore.edit { prefs ->
                    prefs[driveEntriesKey] = encodedEntries
                    prefs[lastSyncMsPref] = syncTimeMs
                }
            }
        }
    }

    suspend fun removeDriveEntry(entryId: String) {
        ensureLoaded()
        writeMutex.withLock {
            val entries = driveEntriesFlow.value.toMutableList()
            val removed = entries.firstOrNull { it.id == entryId }
            entries.removeAll { it.id == entryId }
            driveEntriesFlow.value = entries

            val updatedTracks = if (removed != null && !removed.isFolder) {
                driveTracksFlow.value.filterNot { it.sourceId == removed.driveId }.also {
                    driveTracksFlow.value = it
                }
            } else null

            val encodedEntries = withContext(Dispatchers.Default) { encodeDriveEntries(entries) }
            val encodedTracks = updatedTracks?.let { withContext(Dispatchers.Default) { encodeTracks(it) } }
            withContext(Dispatchers.IO) {
                if (encodedTracks != null) writeDriveTracksFile(encodedTracks)
                dataStore.edit { prefs -> prefs[driveEntriesKey] = encodedEntries }
            }
        }
    }

    private fun readDriveTracksFile(): String? = runCatching {
        if (driveTracksFile.exists()) driveTracksFile.readText() else null
    }.getOrNull()

    /** Ghi qua file tạm rồi đổi tên để không bao giờ để lại file dở dang nếu app bị tắt giữa chừng. */
    private fun writeDriveTracksFile(encoded: String) {
        runCatching {
            val tmp = File(driveTracksFile.parentFile, driveTracksFile.name + ".tmp")
            tmp.writeText(encoded)
            if (!tmp.renameTo(driveTracksFile)) {
                driveTracksFile.writeText(encoded)
                tmp.delete()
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

    private fun encodeDriveEntries(entries: List<DriveEntry>): String = json.encodeToString(entries.map {
        StoredDriveEntryDto(it.id, it.driveId, it.title, it.isFolder, it.originalUrl, it.trackCount)
    })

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
