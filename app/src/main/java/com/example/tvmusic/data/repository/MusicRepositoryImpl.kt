package com.example.tvmusic.data.repository

import com.example.tvmusic.BuildConfig
import com.example.tvmusic.data.datasource.GoogleDriveDataSource
import com.example.tvmusic.data.local.LocalLibraryDataSource
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val googleDriveDataSource: GoogleDriveDataSource,
    private val localLibrary: LocalLibraryDataSource
) : MusicRepository {

    private val syncMutex = Mutex()
    private val lyricsCache = ConcurrentHashMap<String, String>()
    private val autoSyncIntervalMs = 30 * 60_000L

    override fun observeHomeSections(forceRefresh: Boolean): Flow<List<HomeSection>> {
        return combine(
            localLibrary.observeDriveTracks(),
            localLibrary.observeRecentTracks(),
            localLibrary.observeFavorites()
        ) { driveTracks, recentTracks, favorites ->
            buildHomeSections(driveTracks, recentTracks, favorites)
        }.flowOn(Dispatchers.Default)
    }

    override suspend fun getHomeSections(forceRefresh: Boolean): Result<List<HomeSection>> {
        if (forceRefresh) refreshGoogleDrive() else syncDriveIfDue(force = false)
        return Result.success(
            buildHomeSections(
                localLibrary.getDriveTracksSnapshot(),
                localLibrary.getRecentTracksSnapshot(),
                localLibrary.getFavoritesSnapshot()
            )
        )
    }

    override suspend fun searchDrive(query: String, folderFilter: String?, formatFilter: String?): SearchResult = withContext(Dispatchers.Default) {
        val trimmed = query.trim()
        val all = localLibrary.getDriveTracksSnapshot()
        val filtered = all.filter { track ->
            val matchesQuery = trimmed.isBlank() ||
                track.title.contains(trimmed, ignoreCase = true) ||
                track.artist.contains(trimmed, ignoreCase = true) ||
                track.album.contains(trimmed, ignoreCase = true) ||
                (track.formatLabel?.contains(trimmed, ignoreCase = true) == true)
            val matchesFolder = folderFilter.isNullOrBlank() || track.album.equals(folderFilter, ignoreCase = true)
            val matchesFormat = formatFilter.isNullOrBlank() || track.formatLabel.equals(formatFilter, ignoreCase = true)
            matchesQuery && matchesFolder && matchesFormat
        }
        SearchResult(query = trimmed, driveTracks = filtered)
    }

    override suspend fun getTrackLyrics(track: Track): String? {
        if (!track.lyrics.isNullOrBlank()) return track.lyrics
        lyricsCache[track.id]?.let { return it }
        val url = track.lyricsUrl ?: return null
        return withContext(Dispatchers.IO) {
            googleDriveDataSource.fetchTextContent(url)?.also {
                if (lyricsCache.size >= 50) lyricsCache.clear()
                lyricsCache[track.id] = it
            }
        }
    }

    override fun observeFavorites(): Flow<List<Track>> = localLibrary.observeFavorites()
    override fun observeFavoriteIds(): Flow<Set<String>> = localLibrary.observeFavoriteIds()
    override suspend fun toggleFavorite(track: Track) = localLibrary.toggleFavorite(track)
    override fun observeRecentTracks(): Flow<List<Track>> = localLibrary.observeRecentTracks()
    override suspend fun recordPlayHistory(track: Track) = localLibrary.recordPlayHistory(track)

    override fun observeSearchHistory(): Flow<List<String>> = localLibrary.observeSearchHistory()
    override suspend fun recordSearchHistory(query: String) = localLibrary.recordSearchHistory(query)
    override suspend fun removeSearchHistory(query: String) = localLibrary.removeSearchHistory(query)
    override suspend fun clearSearchHistory() = localLibrary.clearSearchHistory()

    override fun observeDriveEntries(): Flow<List<DriveEntry>> = localLibrary.observeDriveEntries()
    override fun observeDriveTracks(): Flow<List<Track>> = localLibrary.observeDriveTracks()
    override fun observeDriveApiKey(): Flow<String> = localLibrary.observeDriveApiKey()
    override fun observeAutoSyncEnabled(): Flow<Boolean> = localLibrary.observeAutoSyncEnabled()
    override fun observeLastSyncTimeMs(): Flow<Long> = localLibrary.observeLastSyncTimeMs()

    override suspend fun saveDriveApiKey(apiKey: String) = localLibrary.saveDriveApiKey(apiKey)
    override suspend fun setAutoSyncEnabled(enabled: Boolean) = localLibrary.setAutoSyncEnabled(enabled)

    override suspend fun addGoogleDriveLink(rawInput: String, customTitle: String?): Result<Int> = withContext(Dispatchers.IO) {
        val entry = googleDriveDataSource.parseEntry(rawInput, customTitle)
            ?: return@withContext Result.failure(IllegalArgumentException("Link hoặc ID Google Drive không hợp lệ."))

        val apiKey = localLibrary.getDriveApiKeySnapshot()
        val hadNoTracks = localLibrary.getDriveTracksSnapshot().isEmpty()
        val tracks = try {
            googleDriveDataSource.fetchTracksForEntry(entry, apiKey) { batch ->
                if (hadNoTracks) localLibrary.appendProgressiveDriveTracks(batch)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            return@withContext Result.failure(t)
        }
        if (entry.isFolder && tracks.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Không đọc được bài hát nào trong thư mục. Hãy bật chia sẻ 'Bất kỳ ai có đường liên kết' hoặc thêm Google Drive API Key.")
            )
        }
        localLibrary.upsertDriveEntry(entry, tracks)
        Result.success(tracks.size)
    }

    override suspend fun removeGoogleDriveEntry(entryId: String) {
        withContext(Dispatchers.IO) {
            localLibrary.removeDriveEntry(entryId)
            if (localLibrary.getDriveEntriesSnapshot().isEmpty()) {
                localLibrary.replaceAllDriveTracks(emptyList(), emptyList(), System.currentTimeMillis())
            } else {
                refreshGoogleDrive()
            }
        }
    }

    override suspend fun refreshGoogleDrive(): Result<Int> = syncMutex.withLock {
        withContext(Dispatchers.IO) { refreshGoogleDriveLocked() }
    }

    /** Phải được gọi khi đang giữ [syncMutex]. */
    private suspend fun refreshGoogleDriveLocked(): Result<Int> = withContext(Dispatchers.IO) {
            runCatching {
                ensureDefaultDriveSeededInternal()
                val entries = localLibrary.getDriveEntriesSnapshot()
                if (entries.isEmpty()) {
                    localLibrary.replaceAllDriveTracks(emptyList(), emptyList(), System.currentTimeMillis())
                    return@runCatching 0
                }

                val apiKey = localLibrary.getDriveApiKeySnapshot()
                val oldTracks = localLibrary.getDriveTracksSnapshot()
                val streamProgressive = oldTracks.isEmpty()
                val updatedEntries = mutableListOf<DriveEntry>()
                val allTracks = mutableListOf<Track>()

                supervisorScope {
                    entries.map { entry ->
                        async {
                            val fetched = runCatching {
                                googleDriveDataSource.fetchTracksForEntry(entry, apiKey) { batch ->
                                    if (streamProgressive) localLibrary.appendProgressiveDriveTracks(batch)
                                }
                            }
                            val resolvedTracks = fetched.getOrElse {
                                if (entry.isFolder) oldTracks.filter { it.album == entry.title }
                                else oldTracks.filter { it.sourceId == entry.driveId }
                            }
                            entry.copy(trackCount = resolvedTracks.size) to resolvedTracks
                        }
                    }.awaitAll().forEach { (updatedEntry, tracks) ->
                        updatedEntries += updatedEntry
                        allTracks += tracks
                    }
                }

                val uniqueTracks = allTracks.distinctBy { it.id }
                localLibrary.replaceAllDriveTracks(updatedEntries, uniqueTracks, System.currentTimeMillis())
                uniqueTracks.size
            }
    }

    /**
     * Trước đây MainActivity.onStart, HomeViewModel.init và vòng lặp 30 phút đều gọi hàm này và việc kiểm tra
     * "đến hạn chưa" nằm NGOÀI khoá, nên 2-3 lần quét Drive đầy đủ có thể chạy nối tiếp nhau mỗi lần mở app.
     * Giờ kiểm tra nằm TRONG khoá: lần gọi sau thấy dữ liệu vừa đồng bộ xong sẽ bỏ qua.
     */
    override suspend fun syncDriveIfDue(force: Boolean): Result<Int> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            if (!force && !isSyncDue()) {
                return@withLock Result.success(localLibrary.getDriveTracksSnapshot().size)
            }
            refreshGoogleDriveLocked()
        }
    }

    private suspend fun isSyncDue(): Boolean {
        val hasEntries = localLibrary.getDriveEntriesSnapshot().isNotEmpty()
        val hasDefaultFolder = BuildConfig.GOOGLE_DRIVE_FOLDER_ID.isNotBlank()
        if (!hasEntries && !hasDefaultFolder) return false // chưa có nguồn nào để quét
        if (!hasEntries) return true // lần đầu: cần nạp thư mục mặc định
        if (!localLibrary.isAutoSyncEnabledSnapshot()) return false
        val hasTracks = localLibrary.getDriveTracksSnapshot().isNotEmpty()
        val elapsed = System.currentTimeMillis() - localLibrary.getLastSyncTimeMsSnapshot()
        return elapsed >= autoSyncIntervalMs || !hasTracks
    }

    private suspend fun ensureDefaultDriveSeededInternal() {
        val defaultFolder = BuildConfig.GOOGLE_DRIVE_FOLDER_ID.trim()
        if (defaultFolder.isNotBlank() && localLibrary.getDriveEntriesSnapshot().isEmpty()) {
            val entry = googleDriveDataSource.parseEntry(defaultFolder, "Kho Google Drive")
            if (entry != null) {
                val apiKey = localLibrary.getDriveApiKeySnapshot()
                val tracks = runCatching {
                    googleDriveDataSource.fetchTracksForEntry(entry, apiKey) { batch ->
                        localLibrary.appendProgressiveDriveTracks(batch)
                    }
                }.getOrDefault(emptyList())
                localLibrary.upsertDriveEntry(entry, tracks)
            }
        }
    }

    private fun buildHomeSections(driveTracks: List<Track>, recentTracks: List<Track>, favorites: List<Track>): List<HomeSection> = buildList {
        if (recentTracks.isNotEmpty()) {
            add(HomeSection("recent_played", "Nghe gần đây", "Tiếp tục phát ngay các bài vừa nghe", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, recentTracks.take(20)))
        }
        if (driveTracks.isNotEmpty()) {
            val byFolder = driveTracks.groupBy { it.album.ifBlank { "Google Drive" } }
            if (byFolder.size > 1) {
                add(HomeSection("all_drive", "Khám phá kho nhạc (${driveTracks.size} bài)", "Lossless FLAC, WAV, ALAC, MP3, M4A, OGG, OPUS", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, driveTracks.take(40)))
            }
            byFolder.forEach { (folderName, tracks) ->
                add(HomeSection("folder_${folderName.hashCode()}", folderName, "${tracks.size} bài hát • Google Drive", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, tracks))
            }
        }
        if (favorites.isNotEmpty()) {
            add(HomeSection("favorites_shelf", "Bài hát yêu thích", "${favorites.size} bài đã lưu", MusicSource.GOOGLE_DRIVE, SectionStyle.HORIZONTAL_CARDS, favorites))
        }
    }
}
