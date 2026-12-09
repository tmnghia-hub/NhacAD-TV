package com.example.tvmusic.data.repository

import com.example.tvmusic.BuildConfig
import com.example.tvmusic.data.datasource.ArchiveOrgDataSource
import com.example.tvmusic.data.datasource.AudiusDataSource
import com.example.tvmusic.data.datasource.GoogleDriveDataSource
import com.example.tvmusic.data.datasource.JamendoDataSource
import com.example.tvmusic.data.datasource.RadioBrowserDataSource
import com.example.tvmusic.data.local.LocalLibraryDataSource
import com.example.tvmusic.domain.model.Album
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
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val radioDataSource: RadioBrowserDataSource,
    private val audiusDataSource: AudiusDataSource,
    private val jamendoDataSource: JamendoDataSource,
    private val archiveDataSource: ArchiveOrgDataSource,
    private val googleDriveDataSource: GoogleDriveDataSource,
    private val localLibrary: LocalLibraryDataSource
) : MusicRepository {

    private val cacheMutex = Mutex()
    private var memorySections: List<HomeSection>? = null

    private val sectionOrder = listOf(
        "google_drive", "vn_radio", "audius_trending", "jamendo_featured",
        "world_radio", "audius_electronic", "archive_classical"
    )

    override fun observeHomeSections(forceRefresh: Boolean): Flow<List<HomeSection>> = channelFlow {
        ensureDefaultDriveSeeded()

        val initialCached = cacheMutex.withLock { memorySections }
            ?: localLibrary.getCachedHomeSections().also { disk ->
                if (disk.isNotEmpty()) cacheMutex.withLock { memorySections = disk }
            }

        val currentMap = initialCached.associateBy { it.id }.toMutableMap()
        val driveTracksNow = localLibrary.getDriveTracksSnapshot()
        if (driveTracksNow.isNotEmpty()) currentMap["google_drive"] = buildDriveSection(driveTracksNow)
        if (currentMap.isNotEmpty()) send(sortSections(currentMap.values.toList()))

        if (!forceRefresh && memorySections != null && currentMap.size >= 4) return@channelFlow

        val mapMutex = Mutex()
        supervisorScope {
            suspend fun emitSection(section: HomeSection?) {
                if (section == null || section.tracks.isEmpty()) return
                val updated = mapMutex.withLock {
                    currentMap[section.id] = section
                    sortSections(currentMap.values.toList())
                }
                send(updated)
            }

            launch {
                val tracks = safeCallTimeout(7_000L) { radioDataSource.getVietnamStations(limit = 25) }
                if (tracks.isNotEmpty()) emitSection(HomeSection("vn_radio", "Radio Việt Nam 24/7", "VOV, Xone FM, VOH & các kênh phát trực tiếp", MusicSource.RADIO_BROWSER, SectionStyle.RADIO_STATION_ROW, tracks))
            }
            launch {
                val tracks = safeCallTimeout(7_000L) { audiusDataSource.getTrendingTracks(genre = null, limit = 20) }
                if (tracks.isNotEmpty()) emitSection(HomeSection("audius_trending", "Thịnh hành trên Audius", "Nhạc độc lập chất lượng cao 320kbps", MusicSource.AUDIUS, SectionStyle.HORIZONTAL_CARDS, tracks))
            }
            launch {
                val tracks = safeCallTimeout(6_500L) { jamendoDataSource.getFeaturedTracks(limit = 20) }
                if (tracks.isNotEmpty()) emitSection(HomeSection("jamendo_featured", "Jamendo Creative Commons", "Tuyển chọn nghệ sĩ độc lập", MusicSource.JAMENDO, SectionStyle.HORIZONTAL_CARDS, tracks))
            }
            launch {
                val tracks = safeCallTimeout(7_000L) { radioDataSource.getTopInternationalStations(limit = 20) }
                if (tracks.isNotEmpty()) emitSection(HomeSection("world_radio", "Đài Radio Quốc tế nổi bật", "Hàng nghìn kênh Radio được yêu thích", MusicSource.RADIO_BROWSER, SectionStyle.RADIO_STATION_ROW, tracks))
            }
            launch {
                val tracks = safeCallTimeout(7_000L) { audiusDataSource.getTrendingTracks(genre = "Electronic", limit = 18) }
                if (tracks.isNotEmpty()) emitSection(HomeSection("audius_electronic", "Audius Electronic & Chill", "Âm thanh sôi động cho phòng khách", MusicSource.AUDIUS, SectionStyle.HORIZONTAL_CARDS, tracks))
            }
            launch {
                val tracks = safeCallTimeout(7_000L) { archiveDataSource.getCuratedClassicalAndJazz(limitItems = 4) }
                if (tracks.isNotEmpty()) emitSection(HomeSection("archive_classical", "Cổ điển & Jazz (Internet Archive)", "Kho lưu trữ công cộng", MusicSource.INTERNET_ARCHIVE, SectionStyle.HORIZONTAL_CARDS, tracks))
            }
        }

        val finalSections = sortSections(currentMap.values.toList())
        if (finalSections.isNotEmpty()) {
            cacheMutex.withLock { memorySections = finalSections }
            localLibrary.saveCachedHomeSections(finalSections)
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun getHomeSections(forceRefresh: Boolean): Result<List<HomeSection>> {
        var latest: List<HomeSection> = emptyList()
        observeHomeSections(forceRefresh).collect { latest = it }
        return if (latest.isEmpty()) Result.failure(IllegalStateException("Không tải được dữ liệu từ các nguồn nhạc."))
        else Result.success(latest)
    }

    override suspend fun getTracksBySource(source: MusicSource): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching {
            when (source) {
                MusicSource.RADIO_BROWSER -> radioDataSource.getVietnamStations(30)
                MusicSource.GOOGLE_DRIVE -> localLibrary.getDriveTracksSnapshot()
                MusicSource.AUDIUS -> audiusDataSource.getTrendingTracks(limit = 25)
                MusicSource.JAMENDO -> jamendoDataSource.getFeaturedTracks(limit = 25)
                MusicSource.INTERNET_ARCHIVE -> archiveDataSource.getCuratedClassicalAndJazz(limitItems = 5)
            }
        }
    }

    override suspend fun searchAll(query: String, sourceFilter: MusicSource?): Result<SearchResult> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return Result.success(SearchResult(query = ""))

        return withContext(Dispatchers.IO) {
            try {
                val result = supervisorScope {
                    val driveDeferred = async {
                        if (sourceFilter == null || sourceFilter == MusicSource.GOOGLE_DRIVE) {
                            localLibrary.getDriveTracksSnapshot().filter {
                                it.title.contains(trimmed, ignoreCase = true) ||
                                    it.artist.contains(trimmed, ignoreCase = true) ||
                                    (it.formatLabel?.contains(trimmed, ignoreCase = true) == true)
                            }
                        } else emptyList()
                    }
                    val radioDeferred = async { if (sourceFilter == null || sourceFilter == MusicSource.RADIO_BROWSER) safeCallTimeout(6_000L) { radioDataSource.searchStations(trimmed) } else emptyList() }
                    val audiusDeferred = async { if (sourceFilter == null || sourceFilter == MusicSource.AUDIUS) safeCallTimeout(6_000L) { audiusDataSource.searchTracks(trimmed) } else emptyList() }
                    val jamendoDeferred = async { if (sourceFilter == null || sourceFilter == MusicSource.JAMENDO) safeCallTimeout(6_000L) { jamendoDataSource.searchTracks(trimmed) } else emptyList() }
                    val archiveDeferred = async { if (sourceFilter == null || sourceFilter == MusicSource.INTERNET_ARCHIVE) safeCallTimeout(6_000L) { archiveDataSource.searchTracks(trimmed) } else emptyList() }

                    SearchResult(trimmed, driveDeferred.await(), radioDeferred.await(), audiusDeferred.await(), jamendoDeferred.await(), archiveDeferred.await())
                }
                Result.success(result)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }
    }

    override suspend fun getJamendoAlbums(limit: Int): Result<List<Album>> = withContext(Dispatchers.IO) {
        runCatching { jamendoDataSource.getPopularAlbums(limit) }
    }

    override suspend fun getAlbumTracks(album: Album): Result<List<Track>> = withContext(Dispatchers.IO) {
        runCatching { if (album.source == MusicSource.JAMENDO) jamendoDataSource.getAlbumTracks(album.sourceId) else emptyList() }
    }

    override suspend fun registerRadioClick(stationUuid: String) {
        withContext(Dispatchers.IO) { radioDataSource.registerClick(stationUuid) }
    }

    override fun observeFavorites(): Flow<List<Track>> = localLibrary.observeFavorites()
    override fun observeFavoriteIds(): Flow<Set<String>> = localLibrary.observeFavoriteIds()
    override suspend fun toggleFavorite(track: Track) = localLibrary.toggleFavorite(track)
    override fun observeRecentTracks(): Flow<List<Track>> = localLibrary.observeRecentTracks()
    override suspend fun recordPlayHistory(track: Track) = localLibrary.recordPlayHistory(track)

    override fun observeDriveEntries(): Flow<List<DriveEntry>> = localLibrary.observeDriveEntries()
    override fun observeDriveTracks(): Flow<List<Track>> = localLibrary.observeDriveTracks()
    override fun observeDriveApiKey(): Flow<String> = localLibrary.observeDriveApiKey()

    override suspend fun saveDriveApiKey(apiKey: String) = localLibrary.saveDriveApiKey(apiKey)

    override suspend fun addGoogleDriveLink(rawInput: String, customTitle: String?): Result<Int> = withContext(Dispatchers.IO) {
        val entry = googleDriveDataSource.parseEntry(rawInput, customTitle)
            ?: return@withContext Result.failure(IllegalArgumentException("Link hoặc ID Google Drive không hợp lệ."))

        val apiKey = localLibrary.getDriveApiKeySnapshot()
        val tracks = runCatching { googleDriveDataSource.fetchTracksForEntry(entry, apiKey) }.getOrElse {
            return@withContext Result.failure(it)
        }
        if (entry.isFolder && tracks.isEmpty()) {
            return@withContext Result.failure(
                IllegalStateException("Không đọc được bài hát nào trong thư mục. Hãy bật chia sẻ 'Bất kỳ ai có đường liên kết' hoặc nhập thêm Google Drive API Key.")
            )
        }
        localLibrary.upsertDriveEntry(entry, tracks)
        invalidateDriveHomeCache(localLibrary.getDriveTracksSnapshot())
        Result.success(tracks.size)
    }

    override suspend fun removeGoogleDriveEntry(entryId: String) {
        withContext(Dispatchers.IO) {
            localLibrary.removeDriveEntry(entryId)
            refreshGoogleDrive()
        }
    }

    override suspend fun refreshGoogleDrive(): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = localLibrary.getDriveEntriesSnapshot()
            val apiKey = localLibrary.getDriveApiKeySnapshot()
            val updatedEntries = mutableListOf<DriveEntry>()
            val allTracks = mutableListOf<Track>()

            supervisorScope {
                entries.map { entry ->
                    async {
                        val tracks = runCatching { googleDriveDataSource.fetchTracksForEntry(entry, apiKey) }.getOrDefault(emptyList())
                        entry.copy(trackCount = tracks.size) to tracks
                    }
                }.awaitAll().forEach { (updatedEntry, tracks) ->
                    updatedEntries += updatedEntry
                    allTracks += tracks
                }
            }
            val uniqueTracks = allTracks.distinctBy { it.id }
            localLibrary.replaceAllDriveTracks(updatedEntries, uniqueTracks)
            invalidateDriveHomeCache(uniqueTracks)
            uniqueTracks.size
        }
    }

    private suspend fun ensureDefaultDriveSeeded() {
        val defaultFolder = BuildConfig.GOOGLE_DRIVE_FOLDER_ID.trim()
        if (defaultFolder.isNotBlank() && localLibrary.getDriveEntriesSnapshot().isEmpty()) {
            addGoogleDriveLink(defaultFolder, "Kho Google Drive mặc định")
        }
    }

    private suspend fun invalidateDriveHomeCache(driveTracks: List<Track>) {
        cacheMutex.withLock {
            val current = memorySections?.toMutableList() ?: return
            current.removeAll { it.id == "google_drive" }
            if (driveTracks.isNotEmpty()) current.add(0, buildDriveSection(driveTracks))
            memorySections = current
        }
    }

    private fun buildDriveSection(tracks: List<Track>) = HomeSection(
        id = "google_drive",
        title = "Kho nhạc Google Drive của bạn",
        subtitle = "Lossless FLAC, WAV, ALAC, MP3, M4A, OPUS • ${tracks.size} bài",
        source = MusicSource.GOOGLE_DRIVE,
        style = SectionStyle.HORIZONTAL_CARDS,
        tracks = tracks
    )

    private fun sortSections(sections: List<HomeSection>): List<HomeSection> =
        sections.sortedBy { s -> sectionOrder.indexOf(s.id).let { if (it == -1) 99 else it } }

    private suspend fun safeCallTimeout(timeoutMs: Long, block: suspend () -> List<Track>): List<Track> = try {
        withTimeoutOrNull(timeoutMs) { block() }.orEmpty()
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
        emptyList()
    }
}
