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
    private val imageExtensions = setOf("jpg", "jpeg", "png", "webp")
    private val lyricExtensions = setOf("lrc", "txt")

    private val folderRegex = Regex("""/folders/([A-Za-z0-9_-]{10,})""")
    private val fileRegex = Regex("""/file/d/([A-Za-z0-9_-]{10,})""")
    private val idParamRegex = Regex("""[?&]id=([A-Za-z0-9_-]{10,})""")
    private val rawIdRegex = Regex("""^[A-Za-z0-9_-]{18,}$""")

    private data class DriveNode(
        val id: String,
        val name: String,
        val isFolder: Boolean,
        val sizeBytes: Long? = null
    )

    fun parseEntry(rawInput: String, customTitle: String? = null): DriveEntry? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        folderRegex.find(trimmed)?.let { match ->
            val id = match.groupValues[1]
            return DriveEntry(
                id = "gdrive_folder_$id",
                driveId = id,
                title = customTitle?.takeIf { it.isNotBlank() } ?: "Thư mục Drive (${id.take(6)}...)",
                isFolder = true,
                originalUrl = trimmed
            )
        }

        (fileRegex.find(trimmed) ?: idParamRegex.find(trimmed))?.let { match ->
            val id = match.groupValues[1]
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
                if (apiTracks.isNotEmpty()) apiTracks else fetchFolderViaPublicHtml(entry.driveId, entry.title, 0)
            } else {
                fetchFolderViaPublicHtml(entry.driveId, entry.title, 0)
            }
        } else {
            listOf(buildSingleFileTrack(entry.driveId, entry.title))
        }
    }

    suspend fun fetchTextContent(url: String): String? {
        return runCatching {
            val bytes = api.downloadBody(url).bytes()
            val utf8 = String(bytes, Charsets.UTF_8)
            utf8.removePrefix("\uFEFF").trim().takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private suspend fun fetchFolderViaApi(
        folderId: String,
        folderTitle: String,
        apiKey: String,
        depth: Int
    ): List<Track> {
        if (depth > 2) return emptyList()
        val nodes = mutableListOf<DriveNode>()
        var pageToken: String? = null

        do {
            val resp = api.listFiles(
                query = "'$folderId' in parents and trashed = false",
                apiKey = apiKey,
                pageToken = pageToken
            )
            for (file in resp.files) {
                nodes += DriveNode(
                    id = file.id,
                    name = file.name,
                    isFolder = file.mimeType == "application/vnd.google-apps.folder",
                    sizeBytes = file.size?.toLongOrNull()
                )
            }
            pageToken = resp.nextPageToken
        } while (!pageToken.isNullOrBlank() && nodes.size < 300)

        val tracks = buildTracksFromFolderNodes(nodes, folderTitle).toMutableList()
        if (depth < 2) {
            for (sub in nodes.filter { it.isFolder }) {
                tracks += fetchFolderViaApi(sub.id, sub.name.ifBlank { folderTitle }, apiKey, depth + 1)
                if (tracks.size >= 300) break
            }
        }
        return tracks.distinctBy { it.id }
    }

    private suspend fun fetchFolderViaPublicHtml(
        folderId: String,
        folderTitle: String,
        depth: Int
    ): List<Track> {
        if (depth > 2) return emptyList()
        val html = runCatching {
            api.downloadBody("https://drive.google.com/embeddedfolderview?id=$folderId#list").string()
        }.getOrElse { return emptyList() }

        val entryPattern = Regex(
            """id="entry-([A-Za-z0-9_-]{10,})".*?href="([^"]+)".*?class="flip-entry-title"[^>]*>([^<]+)<""",
            setOf(RegexOption.DOT_MATCHES_ALL)
        )

        val nodes = entryPattern.findAll(html).map { m ->
            val id = m.groupValues[1]
            val href = m.groupValues[2]
            val title = decodeHtmlEntities(m.groupValues[3].trim())
            DriveNode(
                id = id,
                name = title,
                isFolder = href.contains("/folders/", ignoreCase = true)
            )
        }.toList()

        val tracks = buildTracksFromFolderNodes(nodes, folderTitle).toMutableList()
        if (depth < 2) {
            for (sub in nodes.filter { it.isFolder }) {
                tracks += fetchFolderViaPublicHtml(sub.id, sub.name.ifBlank { folderTitle }, depth + 1)
                if (tracks.size >= 250) break
            }
        }
        return tracks.distinctBy { it.id }
    }

    private fun buildTracksFromFolderNodes(
        nodes: List<DriveNode>,
        folderName: String
    ): List<Track> {
        val files = nodes.filter { !it.isFolder }
        val imagesByBase = mutableMapOf<String, String>()
        var folderDefaultImageUrl: String? = null
        val lyricsByBase = mutableMapOf<String, Pair<String, String>>() // base -> (ext, id)

        for (f in files) {
            val ext = f.name.substringAfterLast('.', "").lowercase()
            val base = f.name.substringBeforeLast('.').lowercase().trim()
            if (ext in imageExtensions) {
                val thumbUrl = buildThumbnailUrl(f.id)
                imagesByBase[base] = thumbUrl
                if (folderDefaultImageUrl == null || base in setOf("cover", "folder", "front", "artwork", "album", "thumb")) {
                    folderDefaultImageUrl = thumbUrl
                }
            } else if (ext in lyricExtensions) {
                val existing = lyricsByBase[base]
                if (existing == null || ext == "lrc") {
                    lyricsByBase[base] = ext to f.id
                }
            }
        }

        val audioFiles = files.filter { file ->
            val ext = file.name.substringAfterLast('.', "").lowercase()
            ext in audioExtensions || !file.name.contains('.')
        }

        return audioFiles.map { audio ->
            val base = audio.name.substringBeforeLast('.').lowercase().trim()
            val artworkUrl = imagesByBase[base] ?: folderDefaultImageUrl
            val lyricId = lyricsByBase[base]?.second
            buildTrackFromDriveMeta(
                fileId = audio.id,
                fileName = audio.name,
                folderName = folderName,
                sizeBytes = audio.sizeBytes,
                artworkUrl = artworkUrl,
                lyricsUrl = lyricId?.let(::buildDirectStreamUrl)
            )
        }
    }

    private suspend fun buildSingleFileTrack(fileId: String, fallbackTitle: String): Track {
        val directUrl = buildDirectStreamUrl(fileId)
        val detectedName = runCatching {
            val head = api.headFile(directUrl)
            extractFileNameFromDisposition(head.headers()["Content-Disposition"])
        }.getOrNull()

        return buildTrackFromDriveMeta(
            fileId = fileId,
            fileName = detectedName?.takeIf { it.isNotBlank() } ?: fallbackTitle,
            folderName = "Google Drive",
            sizeBytes = null,
            artworkUrl = null,
            lyricsUrl = null
        )
    }

    private fun buildTrackFromDriveMeta(
        fileId: String,
        fileName: String,
        folderName: String,
        sizeBytes: Long?,
        artworkUrl: String?,
        lyricsUrl: String?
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
            artworkUrl = artworkUrl,
            streamUrl = buildDirectStreamUrl(fileId),
            durationMs = 0L,
            source = MusicSource.GOOGLE_DRIVE,
            isLive = false,
            tags = listOfNotNull(formatLabel, "Google Drive"),
            lyricsUrl = lyricsUrl,
            formatLabel = formatLabel ?: "AUDIO",
            fileSizeBytes = sizeBytes
        )
    }

    fun buildDirectStreamUrl(fileId: String): String =
        "https://drive.usercontent.google.com/download?id=$fileId&export=download&confirm=t"

    fun buildThumbnailUrl(fileId: String): String =
        "https://drive.google.com/thumbnail?id=$fileId&sz=w600"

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
