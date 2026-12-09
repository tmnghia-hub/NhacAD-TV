package com.example.tvmusic.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import com.example.tvmusic.domain.model.MusicSource
import com.example.tvmusic.domain.model.Track

private const val EXTRA_SOURCE_ID = "extra_source_id"
private const val EXTRA_SOURCE_NAME = "extra_source_name"
private const val EXTRA_STREAM_URL = "extra_stream_url"
private const val EXTRA_DURATION_MS = "extra_duration_ms"
private const val EXTRA_IS_LIVE = "extra_is_live"
private const val EXTRA_COUNTRY = "extra_country"
private const val EXTRA_BITRATE_KBPS = "extra_bitrate_kbps"
private const val EXTRA_TAGS = "extra_tags"
private const val EXTRA_LYRICS = "extra_lyrics"
private const val EXTRA_FORMAT_LABEL = "extra_format_label"
private const val EXTRA_FILE_SIZE_BYTES = "extra_file_size_bytes"

fun Track.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putString(EXTRA_SOURCE_ID, sourceId)
        putString(EXTRA_SOURCE_NAME, source.name)
        putString(EXTRA_STREAM_URL, streamUrl)
        putLong(EXTRA_DURATION_MS, durationMs)
        putBoolean(EXTRA_IS_LIVE, isLive)
        country?.let { putString(EXTRA_COUNTRY, it) }
        bitrateKbps?.let { putInt(EXTRA_BITRATE_KBPS, it) }
        if (tags.isNotEmpty()) putStringArrayList(EXTRA_TAGS, ArrayList(tags))
        lyrics?.let { putString(EXTRA_LYRICS, it) }
        formatLabel?.let { putString(EXTRA_FORMAT_LABEL, it) }
        fileSizeBytes?.let { putLong(EXTRA_FILE_SIZE_BYTES, it) }
    }

    val metadataBuilder = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setIsPlayable(true)
        .setMediaType(if (isLive) MediaMetadata.MEDIA_TYPE_RADIO_STATION else MediaMetadata.MEDIA_TYPE_MUSIC)
        .setExtras(extras)

    artworkUrl?.takeIf { it.isNotBlank() }?.let { metadataBuilder.setArtworkUri(Uri.parse(it)) }

    val itemBuilder = MediaItem.Builder()
        .setMediaId(id)
        .setUri(streamUrl)
        .setMediaMetadata(metadataBuilder.build())

    when {
        streamUrl.contains(".m3u8", ignoreCase = true) -> itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        streamUrl.contains(".mpd", ignoreCase = true) -> itemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
    }

    return itemBuilder.build()
}

fun MediaItem.toTrack(): Track? {
    val metadata = mediaMetadata
    val extras = metadata.extras
    val streamUrl = extras?.getString(EXTRA_STREAM_URL)
        ?: localConfiguration?.uri?.toString()
        ?: return null
    val sourceName = extras?.getString(EXTRA_SOURCE_NAME)
    val source = MusicSource.entries.firstOrNull { it.name == sourceName } ?: MusicSource.RADIO_BROWSER
    val hasBitrate = extras?.containsKey(EXTRA_BITRATE_KBPS) == true
    val hasSize = extras?.containsKey(EXTRA_FILE_SIZE_BYTES) == true

    return Track(
        id = mediaId,
        sourceId = extras?.getString(EXTRA_SOURCE_ID) ?: mediaId,
        title = metadata.title?.toString().orEmpty().ifBlank { "Không rõ tiêu đề" },
        artist = metadata.artist?.toString().orEmpty().ifBlank { "Không rõ nghệ sĩ" },
        album = metadata.albumTitle?.toString().orEmpty(),
        artworkUrl = metadata.artworkUri?.toString(),
        streamUrl = streamUrl,
        durationMs = extras?.getLong(EXTRA_DURATION_MS) ?: 0L,
        source = source,
        isLive = extras?.getBoolean(EXTRA_IS_LIVE) ?: false,
        tags = extras?.getStringArrayList(EXTRA_TAGS)?.toList().orEmpty(),
        country = extras?.getString(EXTRA_COUNTRY),
        bitrateKbps = if (hasBitrate) extras?.getInt(EXTRA_BITRATE_KBPS) else null,
        lyrics = extras?.getString(EXTRA_LYRICS),
        formatLabel = extras?.getString(EXTRA_FORMAT_LABEL),
        fileSizeBytes = if (hasSize) extras?.getLong(EXTRA_FILE_SIZE_BYTES) else null
    )
}
