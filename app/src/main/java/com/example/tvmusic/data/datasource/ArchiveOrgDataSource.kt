package com.example.tvmusic.data.datasource

import com.example.tvmusic.data.mapper.toTracks
import com.example.tvmusic.data.remote.api.ArchiveOrgApi
import com.example.tvmusic.data.remote.dto.ArchiveDocDto
import com.example.tvmusic.domain.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArchiveOrgDataSource @Inject constructor(
    private val api: ArchiveOrgApi
) {
    suspend fun getCuratedClassicalAndJazz(limitItems: Int = 4): List<Track> {
        val query = "mediatype:audio AND (subject:classical OR subject:jazz OR subject:piano) AND format:(MP3 OR \"VBR MP3\") AND -access-restricted-item:true"
        val docs = api.searchAudioItems(query = query, rows = limitItems).response.docs
        return resolveTracksFromDocs(docs, maxFilesPerItem = 3)
    }

    suspend fun searchTracks(query: String, limitItems: Int = 4): List<Track> {
        val sanitized = query.replace(Regex("""[+\-&|!(){}\[\]^"~*?:\\/]"""), " ").trim()
        if (sanitized.isBlank()) return emptyList()
        val luceneQuery = "($sanitized) AND mediatype:audio AND format:(MP3 OR \"VBR MP3\" OR Flac) AND -access-restricted-item:true"
        val docs = api.searchAudioItems(query = luceneQuery, rows = limitItems).response.docs
        return resolveTracksFromDocs(docs, maxFilesPerItem = 3)
    }

    private suspend fun resolveTracksFromDocs(
        docs: List<ArchiveDocDto>,
        maxFilesPerItem: Int
    ): List<Track> = supervisorScope {
        docs.filter { it.identifier.isNotBlank() }
            .map { doc ->
                async {
                    try {
                        withTimeoutOrNull(3_500L) {
                            api.getItemMetadata(doc.identifier)
                                .toTracks(fallbackDoc = doc, maxFilesPerItem = maxFilesPerItem)
                        }.orEmpty()
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                        emptyList()
                    }
                }
            }
            .awaitAll()
            .flatten()
    }
}
