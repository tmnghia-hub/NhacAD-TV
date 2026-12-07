package com.example.tvmusic.data.datasource

import com.example.tvmusic.data.mapper.toTrackOrNull
import com.example.tvmusic.data.remote.api.AudiusApi
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudiusDataSource @Inject constructor(
    private val api: AudiusApi
) {
    private val fallbackHost = "https://api.audius.co"

    @Volatile
    private var cachedHost: String? = null

    suspend fun getTrendingTracks(genre: String? = null, limit: Int = 25): List<Track> {
        val host = resolveHost()
        val response = try {
            api.getTrendingTracks(
                url = "$host/v1/tracks/trending",
                genre = genre,
                limit = limit
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            cachedHost = null
            api.getTrendingTracks(
                url = "$fallbackHost/v1/tracks/trending",
                genre = genre,
                limit = limit
            )
        }
        val activeHost = cachedHost ?: fallbackHost
        return response.data.mapNotNull { it.toTrackOrNull(activeHost) }
    }

    suspend fun searchTracks(query: String, limit: Int = 25): List<Track> {
        val host = resolveHost()
        val response = try {
            api.searchTracks(
                url = "$host/v1/tracks/search",
                query = query,
                limit = limit
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            cachedHost = null
            api.searchTracks(
                url = "$fallbackHost/v1/tracks/search",
                query = query,
                limit = limit
            )
        }
        val activeHost = cachedHost ?: fallbackHost
        return response.data.mapNotNull { it.toTrackOrNull(activeHost) }
    }

    private suspend fun resolveHost(): String {
        cachedHost?.let { return it }
        val discovered = runCatching {
            api.getDiscoveryHosts().data.firstOrNull { it.startsWith("https://") }
        }.getOrNull()
        val resolved = (discovered ?: fallbackHost).trimEnd('/')
        cachedHost = resolved
        return resolved
    }
}
