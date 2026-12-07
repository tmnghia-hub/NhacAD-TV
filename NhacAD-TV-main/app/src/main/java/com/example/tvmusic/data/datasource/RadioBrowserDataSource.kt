package com.example.tvmusic.data.datasource

import com.example.tvmusic.data.mapper.toTrackOrNull
import com.example.tvmusic.data.remote.api.RadioBrowserApi
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RadioBrowserDataSource @Inject constructor(
    private val api: RadioBrowserApi
) {
    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    suspend fun getVietnamStations(limit: Int = 35): List<Track> {
        return withMirrorFailover { baseUrl ->
            api.getStationsByCountry(
                url = "$baseUrl/json/stations/bycountrycodeexact/VN",
                limit = limit
            )
        }.mapNotNull { it.toTrackOrNull() }
    }

    suspend fun getTopInternationalStations(limit: Int = 30): List<Track> {
        return withMirrorFailover { baseUrl ->
            api.getTopVotedStations(
                url = "$baseUrl/json/stations/topvote/$limit"
            )
        }.mapNotNull { it.toTrackOrNull() }
    }

    suspend fun searchStations(query: String, limit: Int = 30): List<Track> {
        return withMirrorFailover { baseUrl ->
            api.searchStations(
                url = "$baseUrl/json/stations/search",
                name = query,
                limit = limit
            )
        }.mapNotNull { it.toTrackOrNull() }
    }

    suspend fun registerClick(stationUuid: String) {
        if (stationUuid.isBlank()) return
        runCatching {
            withMirrorFailover { baseUrl ->
                api.registerClick("$baseUrl/json/url/$stationUuid")
            }
        }
    }

    private suspend fun <T> withMirrorFailover(block: suspend (String) -> T): T {
        var lastError: Throwable? = null
        for (baseUrl in mirrors) {
            try {
                return block(baseUrl)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
            }
        }
        throw lastError ?: IllegalStateException("Không thể kết nối Radio Browser")
    }
}
