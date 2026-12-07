package com.example.tvmusic.data.mapper

import android.net.Uri
import com.example.tvmusic.data.remote.dto.ArchiveDocDto
import com.example.tvmusic.data.remote.dto.ArchiveFileDto
import com.example.tvmusic.data.remote.dto.ArchiveMetadataResponse
import com.example.tvmusic.data.remote.dto.AudiusTrackDto
import com.example.tvmusic.data.remote.dto.JamendoAlbumDto
import com.example.tvmusic.data.remote.dto.JamendoTrackDto
import com.example.tvmusic.data.remote.dto.RadioStationDto
import com.example.tvmusic.data.remote.dto.asTagList
import com.example.tvmusic.data.remote.dto.asText
import com.example.tvmusic.domain.model.Album
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track

fun RadioStationDto.toTrackOrNull(): Track? {
    val resolvedStream = urlResolved.ifBlank { url }.trim()
    if (stationUuid.isBlank() || resolvedStream.isBlank()) return null

    val tagList = tags.split(",")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .take(5)

    val subtitleParts = buildList {
        if (country.isNotBlank()) add(country)
        if (codec.isNotBlank()) add(codec.uppercase())
        if (bitrate > 0) add("${bitrate} kbps")
    }

    return Track(
        id = "radio_$stationUuid",
        sourceId = stationUuid,
        title = name.trim().ifBlank { "Đài Radio" },
        artist = subtitleParts.joinToString(" • ").ifBlank { "Radio trực tuyến" },
        album = if (hls == 1 || resolvedStream.contains(".m3u8", ignoreCase = true)) {
            "Phát trực tiếp (HLS)"
        } else {
            "Phát trực tiếp"
        },
        artworkUrl = favicon.trim().takeIf { it.startsWith("http") },
        streamUrl = resolvedStream,
        durationMs = 0L,
        source = MusicSource.RADIO_BROWSER,
        isLive = true,
        tags = tagList,
        country = country.takeIf { it.isNotBlank() },
        bitrateKbps = bitrate.takeIf { it > 0 }
    )
}

fun AudiusTrackDto.toTrackOrNull(streamHost: String): Track? {
    if (id.isBlank() || !isStreamable) return null

    val cleanHost = streamHost.trimEnd('/')
    val streamUrl = "$cleanHost/v1/tracks/$id/stream?app_name=TvMusic"
    val artworkUrl = artwork?.medium
        ?: artwork?.small
        ?: artwork?.large

    val tagList = buildList {
        genre?.takeIf { it.isNotBlank() }?.let(::add)
        mood?.takeIf { it.isNotBlank() }?.let(::add)
        tags?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() }?.forEach(::add)
    }.distinct().take(5)

    return Track(
        id = "audius_$id",
        sourceId = id,
        title = title.ifBlank { "Audius Track" },
        artist = user?.name?.ifBlank { user.handle } ?: "Audius Artist",
        album = genre?.ifBlank { "Audius" } ?: "Audius",
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        durationMs = duration.coerceAtLeast(0) * 1000L,
        source = MusicSource.AUDIUS,
        isLive = false,
        tags = tagList,
        bitrateKbps = 320
    )
}

fun JamendoTrackDto.toTrackOrNull(): Track? {
    if (id.isBlank() || audio.isBlank()) return null

    val tagList = buildList {
        musicInfo?.tags?.genres?.forEach(::add)
        musicInfo?.tags?.varTags?.forEach(::add)
    }.distinct().take(5)

    return Track(
        id = "jamendo_$id",
        sourceId = id,
        title = name.ifBlank { "Jamendo Track" },
        artist = artistName.ifBlank { "Jamendo Artist" },
        album = albumName.ifBlank { "Jamendo" },
        artworkUrl = albumImage.ifBlank { image }.takeIf { it.isNotBlank() },
        streamUrl = audio,
        durationMs = durationSeconds().coerceAtLeast(0L) * 1000L,
        source = MusicSource.JAMENDO,
        isLive = false,
        tags = tagList,
        lyrics = lyrics?.takeIf { it.isNotBlank() }
    )
}

fun JamendoAlbumDto.toAlbumOrNull(): Album? {
    if (id.isBlank()) return null
    return Album(
        id = "jamendo_album_$id",
        sourceId = id,
        title = name.ifBlank { "Jamendo Album" },
        artist = artistName.ifBlank { "Jamendo Artist" },
        artworkUrl = image.takeIf { it.isNotBlank() },
        source = MusicSource.JAMENDO,
        releaseDate = releaseDate?.takeIf { it.isNotBlank() }
    )
}

fun ArchiveMetadataResponse.toTracks(
    fallbackDoc: ArchiveDocDto,
    maxFilesPerItem: Int = 5
): List<Track> {
    val identifier = metadata?.identifier?.ifBlank { fallbackDoc.identifier }
        ?: fallbackDoc.identifier
    if (identifier.isBlank()) return emptyList()

    val itemTitle = metadata?.title.asText().ifBlank { fallbackDoc.titleText() }
    val itemArtist = metadata?.creator.asText().ifBlank { fallbackDoc.creatorText() }
    val itemTags = metadata?.subject.asTagList().take(5)
    val coverUrl = "https://archive.org/services/img/$identifier"

    val preferredAudioFiles = files
        .filter { file -> isSupportedArchiveAudio(file) }
        .sortedBy { priorityForArchiveFormat(it) }
        .distinctBy { it.name.substringBeforeLast('.') }
        .take(maxFilesPerItem)

    return preferredAudioFiles.map { file ->
        val encodedName = Uri.encode(file.name, "/")
        val streamUrl = "https://archive.org/download/$identifier/$encodedName"
        val cleanFileTitle = file.title?.takeIf { it.isNotBlank() }
            ?: file.name.substringAfterLast('/').substringBeforeLast('.')
                .replace('_', ' ')
                .trim()

        Track(
            id = "archive_${identifier}_${file.name.hashCode()}",
            sourceId = identifier,
            title = cleanFileTitle.ifBlank { itemTitle },
            artist = file.artist?.takeIf { it.isNotBlank() } ?: itemArtist,
            album = file.album?.takeIf { it.isNotBlank() } ?: itemTitle,
            artworkUrl = coverUrl,
            streamUrl = streamUrl,
            durationMs = parseArchiveLengthMs(file.length),
            source = MusicSource.INTERNET_ARCHIVE,
            isLive = false,
            tags = itemTags
        )
    }
}

private fun isSupportedArchiveAudio(file: ArchiveFileDto): Boolean {
    val nameLower = file.name.lowercase()
    val formatLower = file.format.lowercase()
    if (nameLower.endsWith("_64kb.mp3")) return false
    return formatLower in setOf("vbr mp3", "mp3", "128kbps mp3", "320kbps mp3", "flac", "ogg vorbis") ||
        nameLower.endsWith(".mp3") ||
        nameLower.endsWith(".flac")
}

private fun priorityForArchiveFormat(file: ArchiveFileDto): Int {
    return when (file.format.lowercase()) {
        "vbr mp3", "320kbps mp3" -> 0
        "mp3", "128kbps mp3" -> 1
        "flac" -> 2
        else -> 3
    }
}

private fun parseArchiveLengthMs(raw: String?): Long {
    if (raw.isNullOrBlank()) return 0L
    val trimmed = raw.trim()
    val parts = trimmed.split(":")
    return when (parts.size) {
        3 -> {
            val h = parts[0].toLongOrNull() ?: 0L
            val m = parts[1].toLongOrNull() ?: 0L
            val s = parts[2].toDoubleOrNull()?.toLong() ?: 0L
            (h * 3600L + m * 60L + s) * 1000L
        }
        2 -> {
            val m = parts[0].toLongOrNull() ?: 0L
            val s = parts[1].toDoubleOrNull()?.toLong() ?: 0L
            (m * 60L + s) * 1000L
        }
        else -> (trimmed.toDoubleOrNull()?.toLong() ?: 0L) * 1000L
    }
}
