package com.example.tvmusic.data.repository

import com.example.tvmusic.data.datasource.ArchiveOrgDataSource
import com.example.tvmusic.data.datasource.AudiusDataSource
import com.example.tvmusic.data.datasource.JamendoDataSource
import com.example.tvmusic.data.datasource.RadioBrowserDataSource
import com.example.tvmusic.data.local.LocalLibraryDataSource
import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.HomeSection
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.SearchResult
import com.example.tvmusic.domain.model.SectionStyle
import com.example.tvmusic.domain.model.Track
import com.example.tvmusic.domain.repository.MusicRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepositoryImpl @Inject constructor(
    private val radioDataSource: RadioBrowserDataSource,
    private val audiusDataSource: AudiusDataSource,
    private val jamendoDataSource: JamendoDataSource,
    private val archiveDataSource: ArchiveOrgDataSource,
    private val localLibrary: LocalLibraryDataSource
) : MusicRepository {

    private val cacheMutex = Mutex()
    private var cachedHomeSections: List<HomeSection>? = null

    override suspend fun getHomeSections(forceRefresh: Boolean): Result<List<HomeSection>> {
        if (!forceRefresh) {
            cacheMutex.withLock {
                cachedHomeSections?.let { return Result.success(it) }
            }
        }

        return withContext(Dispatchers.IO) {
            try {
                val sections = supervisorScope {
                    val vnRadioDeferred = async {
                        safeCall { radioDataSource.getVietnamStations(limit = 30) }
                    }
                    val worldRadioDeferred = async {
                        safeCall { radioDataSource.getTopInternationalStations(limit = 25) }
                    }
                    val audiusTrendingDeferred = async {
                        safeCall { audiusDataSource.getTrendingTracks(genre = null, limit = 25) }
                    }
                    val audiusElectronicDeferred = async {
                        safeCall { audiusDataSource.getTrendingTracks(genre = "Electronic", limit = 20) }
                    }
                    val jamendoDeferred = async {
                        safeCall { jamendoDataSource.getFeaturedTracks(limit = 25) }
                    }
                    val archiveDeferred = async {
                        safeCall { archiveDataSource.getCuratedClassicalAndJazz(limitItems = 5) }
                    }

                    val vnRadio = vnRadioDeferred.await()
                    val worldRadio = worldRadioDeferred.await()
                    val audiusTrending = audiusTrendingDeferred.await()
                    val audiusElectronic = audiusElectronicDeferred.await()
                    val jamendoTracks = jamendoDeferred.await()
                    val archiveTracks = archiveDeferred.await()

                    buildList {
                        if (vnRadio.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "vn_radio",
                                    title = "Radio Việt Nam 24/7",
                                    subtitle = "VOV, Xone FM, VOH & các kênh phát trực tiếp",
                                    source = MusicSource.RADIO_BROWSER,
                                    style = SectionStyle.RADIO_STATION_ROW,
                                    tracks = vnRadio
                                )
                            )
                        }
                        if (audiusTrending.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "audius_trending",
                                    title = "Thịnh hành trên Audius",
                                    subtitle = "Nhạc độc lập chất lượng cao 320kbps",
                                    source = MusicSource.AUDIUS,
                                    style = SectionStyle.HORIZONTAL_CARDS,
                                    tracks = audiusTrending
                                )
                            )
                        }
                        if (jamendoTracks.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "jamendo_featured",
                                    title = "Jamendo Creative Commons",
                                    subtitle = "Tuyển chọn theo cộng đồng nghệ sĩ độc lập",
                                    source = MusicSource.JAMENDO,
                                    style = SectionStyle.HORIZONTAL_CARDS,
                                    tracks = jamendoTracks
                                )
                            )
                        }
                        if (worldRadio.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "world_radio",
                                    title = "Đài phát thanh Quốc tế nổi bật",
                                    subtitle = "Hàng nghìn kênh Radio được yêu thích nhất",
                                    source = MusicSource.RADIO_BROWSER,
                                    style = SectionStyle.RADIO_STATION_ROW,
                                    tracks = worldRadio
                                )
                            )
                        }
                        if (audiusElectronic.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "audius_electronic",
                                    title = "Audius Electronic & EDM",
                                    subtitle = "Âm thanh sôi động cho phòng khách",
                                    source = MusicSource.AUDIUS,
                                    style = SectionStyle.HORIZONTAL_CARDS,
                                    tracks = audiusElectronic
                                )
                            )
                        }
                        if (archiveTracks.isNotEmpty()) {
                            add(
                                HomeSection(
                                    id = "archive_classical",
                                    title = "Cổ điển & Jazz (Internet Archive)",
                                    subtitle = "Kho lưu trữ âm thanh công cộng",
                                    source = MusicSource.INTERNET_ARCHIVE,
                                    style = SectionStyle.HORIZONTAL_CARDS,
                                    tracks = archiveTracks
                                )
                            )
                        }
                    }
                }

                if (sections.isEmpty()) {
                    Result.failure(IllegalStateException("Không tải được dữ liệu từ các nguồn nhạc. Hãy kiểm tra kết nối mạng."))
                } else {
                    cacheMutex.withLock { cachedHomeSections = sections }
                    Result.success(sections)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }
    }

    override suspend fun getTracksBySource(source: MusicSource): Result<List<Track>> {
        return withContext(Dispatchers.IO) {
            runCatching {
                when (source) {
                    MusicSource.RADIO_BROWSER -> radioDataSource.getVietnamStations(40)
                    MusicSource.AUDIUS -> audiusDataSource.getTrendingTracks(limit = 30)
                    MusicSource.JAMENDO -> jamendoDataSource.getFeaturedTracks(limit = 30)
                    MusicSource.INTERNET_ARCHIVE -> archiveDataSource.getCuratedClassicalAndJazz(limitItems = 8)
                }
            }
        }
    }

    override suspend fun searchAll(query: String, sourceFilter: MusicSource?): Result<SearchResult> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) {
            return Result.success(SearchResult(query = ""))
        }

        return withContext(Dispatchers.IO) {
            try {
                val result = supervisorScope {
                    val radioDeferred = async {
                        if (sourceFilter == null || sourceFilter == MusicSource.RADIO_BROWSER) {
                            safeCall { radioDataSource.searchStations(trimmed) }
                        } else emptyList()
                    }
                    val audiusDeferred = async {
                        if (sourceFilter == null || sourceFilter == MusicSource.AUDIUS) {
                            safeCall { audiusDataSource.searchTracks(trimmed) }
                        } else emptyList()
                    }
                    val jamendoDeferred = async {
                        if (sourceFilter == null || sourceFilter == MusicSource.JAMENDO) {
                            safeCall { jamendoDataSource.searchTracks(trimmed) }
                        } else emptyList()
                    }
                    val archiveDeferred = async {
                        if (sourceFilter == null || sourceFilter == MusicSource.INTERNET_ARCHIVE) {
                            safeCall { archiveDataSource.searchTracks(trimmed) }
                        } else emptyList()
                    }

                    SearchResult(
                        query = trimmed,
                        radioStations = radioDeferred.await(),
                        audiusTracks = audiusDeferred.await(),
                        jamendoTracks = jamendoDeferred.await(),
                        archiveTracks = archiveDeferred.await()
                    )
                }
                Result.success(result)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Result.failure(t)
            }
        }
    }

    override suspend fun getJamendoAlbums(limit: Int): Result<List<Album>> {
        return withContext(Dispatchers.IO) {
            runCatching { jamendoDataSource.getPopularAlbums(limit) }
        }
    }

    override suspend fun getAlbumTracks(album: Album): Result<List<Track>> {
        return withContext(Dispatchers.IO) {
            runCatching {
                when (album.source) {
                    MusicSource.JAMENDO -> jamendoDataSource.getAlbumTracks(album.sourceId)
                    else -> emptyList()
                }
            }
        }
    }

    override suspend fun registerRadioClick(stationUuid: String) {
        withContext(Dispatchers.IO) {
            radioDataSource.registerClick(stationUuid)
        }
    }

    override fun observeFavorites(): Flow<List<Track>> = localLibrary.observeFavorites()

    override fun observeFavoriteIds(): Flow<Set<String>> = localLibrary.observeFavoriteIds()

    override suspend fun toggleFavorite(track: Track) {
        localLibrary.toggleFavorite(track)
    }

    override fun observeRecentTracks(): Flow<List<Track>> = localLibrary.observeRecentTracks()

    override suspend fun recordPlayHistory(track: Track) {
        localLibrary.recordPlayHistory(track)
    }

    private suspend fun safeCall(block: suspend () -> List<Track>): List<Track> {
        return try {
            block()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            emptyList()
        }
    }
}
