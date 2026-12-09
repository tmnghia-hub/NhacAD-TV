package com.example.tvmusic.data.datasource

import com.example.tvmusic.BuildConfig
import com.example.tvmusic.data.remote.api.GoogleDriveApi
import com.example.tvmusic.domain.model.DriveEntry
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track
import java.net.URLDecoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GoogleDriveDataSource @Inject constructor(
    private val api: GoogleDriveApi
) {
    private val audioExtensions = setOf(
        "mp3", "flac", "wav", "m4a", "aac", "ogg", "opus", "wma",
        "ape", "alac", "mka", "webm", "ac3", "dts", "dsf", "dff", "aiff", "wv", "amr"
    )

    private val folderRegex = Regex("""/folders/([A-Za-z0-9_-]{10,})""")
    private val fileRegex = Regex("""/file/d/([A-Za-z0-9_-]{10,})""")
    private val idParamRegex = Regex("""[?&]id=([A-Za-z0-9_-]{10,})""")
    private val rawIdRegex = Regex("""^[A-Za-z0-9_-]{18,}$""")

    fun parseEntry(rawInput: String, customTitle: String? = null): DriveEntry? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val folderMatch = folderRegex.find(trimmed)
        if (folderMatch != null) {
            val id = folderMatch.groupValues[1]
            return DriveEntry(
                id = "gdrive_folder_$id",
                driveId = id,
                title = customTitle?.takeIf { it.isNotBlank() } ?: "Thư mục Drive (${id.take(6)}...)",
                isFolder = true,
                originalUrl = trimmed
            )
        }

        val fileMatch = fileRegex.find(trimmed) ?: idParamRegex.find(trimmed)
        if (fileMatch != null) {
            val id = fileMatch.groupValues[1]
            return DriveEntry(
                id = "gdrive_file_$id",
                driveId = id,
                title = customTitle?.takeIf { it.isNotBlank() } ?: "Google Drive Audio (${id.take(6)}...)",
                isFolder = false,
                originalUrl = trimmed
            )
        }

        if (rawIdRegex.matches(trimmed)) {
            return DriveEntry(
                id = "gdrive_folder_$trimmed",
                driveId = trimmed,
                title = customTitle?.takeIf { it.isNotBlank() } ?: "Thư mục Drive (${trimmed.take(6)}...)",
                isFolder = true,
                originalUrl = "https://drive.google.com/drive/folders/$trimmed"
            )
        }

        return null
    }

    suspend fun fetchTracksForEntry(entry: DriveEntry, userApiKey: String): List<Track> {
        val effectiveApiKey = userApiKey.trim().ifBlank { BuildConfig.GOOGLE_DRIVE_API_KEY.trim() }

        return if (entry.isFolder) {
            if (effectiveApiKey.isNotBlank()) {
                val apiTracks = fetchFolderViaApi(entry.driveId, entry.title, effectiveApiKey, 0)
                if (apiTracks.isNotEmpty()) apiTracks else fetchFolderViaPublicHtml(entry.driveId, entry.title)
            } else {
                fetchFolderViaPublicHtml(entry.driveId, entry.title)
            }
        } else {
            listOf(buildSingleFileTrack(entry.driveId, entry.title))
        }
    }

    private suspend fun fetchFolderViaApi(
        folderId: String,
        folderTitle: String,
        apiKey: String,
        depth: Int
    ): List<Track> {
        if (depth > 2) return emptyList()
        val tracks = mutableListOf<Track>()
        var pageToken: String? = null

        do {
            val resp = api.listFiles(
                query = "'$folderId' in parents and trashed = false",
                apiKey = apiKey,
                pageToken = pageToken
            )
            for (file in resp.files) {
                if (file.mimeType == "application/vnd.google-apps.folder") {
                    if (depth < 2) {
                        tracks += fetchFolderViaApi(file.id, file.name.ifBlank { folderTitle }, apiKey, depth + 1)
                    }
                } else if (isAudioFile(file.name, file.mimeType)) {
                    tracks += buildTrackFromDriveMeta(file.id, file.name, folderTitle, file.size?.toLongOrNull())
                }
            }
            pageToken = resp.nextPageToken
        } while (!pageToken.isNullOrBlank() && tracks.size < 250)

        return tracks
    }

    private suspend fun fetchFolderViaPublicHtml(folderId: String, folderTitle: String): List<Track> {
        val html = runCatching {
            api.getPublicFolderHtml("https://drive.google.com/embeddedfolderview?id=$folderId#list").string()
        }.getOrElse { return emptyList() }

        val entryPattern = Regex(
            """id="entry-([A-Za-z0-9_-]{10,})".*?class="flip-entry-title"[^>]*>([^<]+)<""",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )
        val linkPattern = Regex(
            """href="https://drive\.google\.com/file/d/([A-Za-z0-9_-]{10,})/[^"]*"[^>]*>.*?<div[^>]*class="flip-entry-title"[^>]*>([^<]+)<""",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )

        val matches = entryPattern.findAll(html).toList().ifEmpty { linkPattern.findAll(html).toList() }
        val results = mutableListOf<Track>()
        for (m in matches) {
            val id = m.groupValues[1]
            val rawName = decodeHtmlEntities(m.groupValues[2].trim())
            if (isAudioFile(rawName, "") || !rawName.contains('.')) {
                results += buildTrackFromDriveMeta(id, rawName, folderTitle, null)
            }
        }
        return results.distinctBy { it.id }
    }

    private suspend fun buildSingleFileTrack(fileId: String, fallbackTitle: String): Track {
        val directUrl = buildDirectStreamUrl(fileId)
        val detectedName = runCatching {
            val head = api.headFile(directUrl)
            extractFileNameFromDisposition(head.headers()["Content-Disposition"])
        }.getOrNull()

        return buildTrackFromDriveMeta(fileId, detectedName?.takeIf { it.isNotBlank() } ?: fallbackTitle, "Google Drive", null)
    }

    private fun buildTrackFromDriveMeta(
        fileId: String,
        fileName: String,
        folderName: String,
        sizeBytes: Long?
    ): Track {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val formatLabel = resolveFormatLabel(ext)
        val cleanTitle = if (ext in audioExtensions) {
            fileName.substringBeforeLast('.').replace('_', ' ').trim()
        } else {
            fileName.trim()
        }.ifBlank { "Google Drive Track" }

        val sizeText = sizeBytes?.let(::formatSizeLabel)
        val artistLine = buildList {
            add(folderName)
            formatLabel?.let(::add)
            sizeText?.let(::add)
        }.joinToString(" • ")

        return Track(
            id = "gdrive_$fileId",
            sourceId = fileId,
            title = cleanTitle,
            artist = artistLine,
            album = folderName,
            artworkUrl = null,
            streamUrl = buildDirectStreamUrl(fileId),
            durationMs = 0L,
            source = MusicSource.GOOGLE_DRIVE,
            isLive = false,
            tags = listOfNotNull(formatLabel, "Google Drive"),
            formatLabel = formatLabel ?: "AUDIO",
            fileSizeBytes = sizeBytes
        )
    }

    fun buildDirectStreamUrl(fileId: String): String =
        "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=t"

    private fun isAudioFile(fileName: String, mimeType: String): Boolean {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        if (ext in audioExtensions) return true
        if (mimeType.startsWith("audio/")) return true
        return mimeType in setOf("application/ogg", "application/x-flac", "video/webm")
    }

    private fun resolveFormatLabel(ext: String): String? = when (ext) {
        "flac" -> "FLAC"
        "wav" -> "WAV"
        "alac" -> "ALAC"
        "m4a" -> "M4A"
        "mp3" -> "MP3"
        "aac" -> "AAC"
        "ogg" -> "OGG"
        "opus" -> "OPUS"
        "wma" -> "WMA"
        "ape" -> "APE"
        "mka", "webm" -> "MKA"
        "ac3" -> "AC3"
        "dts" -> "DTS"
        "dsf", "dff" -> "DSD"
        "aiff" -> "AIFF"
        "wv" -> "WV"
        "amr" -> "AMR"
        else -> null
    }

    private fun extractFileNameFromDisposition(disposition: String?): String? {
        if (disposition.isNullOrBlank()) return null
        val utf8Match = Regex("""filename\*=UTF-8''([^;]+)""", RegexOption.IGNORE_CASE).find(disposition)
        if (utf8Match != null) return runCatching { URLDecoder.decode(utf8Match.groupValues[1], "UTF-8") }.getOrNull()
        return Regex("""filename="([^"]+)"""", RegexOption.IGNORE_CASE).find(disposition)?.groupValues?.get(1)
    }

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
        .replace("&lt;", "<").replace("&gt;", ">")

    private fun formatSizeLabel(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB", mb) else "${bytes / 1024} KB"
    }
}
