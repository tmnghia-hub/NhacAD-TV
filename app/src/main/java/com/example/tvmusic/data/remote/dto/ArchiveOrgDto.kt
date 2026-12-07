package com.example.tvmusic.data.remote.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

@Serializable
data class ArchiveSearchResponse(
    val response: ArchiveSearchBodyDto = ArchiveSearchBodyDto()
)

@Serializable
data class ArchiveSearchBodyDto(
    val docs: List<ArchiveDocDto> = emptyList()
)

@Serializable
data class ArchiveDocDto(
    val identifier: String = "",
    val title: JsonElement? = null,
    val creator: JsonElement? = null,
    val date: JsonElement? = null
) {
    fun titleText(): String = title.asText().ifBlank { identifier }
    fun creatorText(): String = creator.asText().ifBlank { "Internet Archive" }
}

@Serializable
data class ArchiveMetadataResponse(
    val metadata: ArchiveItemMetadataDto? = null,
    val files: List<ArchiveFileDto> = emptyList()
)

@Serializable
data class ArchiveItemMetadataDto(
    val identifier: String = "",
    val title: JsonElement? = null,
    val creator: JsonElement? = null,
    val subject: JsonElement? = null
)

@Serializable
data class ArchiveFileDto(
    val name: String = "",
    val format: String = "",
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val length: String? = null
)

fun JsonElement?.asText(): String {
    return when (this) {
        is JsonPrimitive -> contentOrNull.orEmpty().trim()
        is JsonArray -> mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
            .filter { it.isNotBlank() }
            .joinToString(", ")
        else -> ""
    }
}

fun JsonElement?.asTagList(): List<String> {
    return when (this) {
        is JsonPrimitive -> contentOrNull.orEmpty()
            .split(",", ";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        is JsonArray -> mapNotNull { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull()?.trim() }
            .filter { it.isNotBlank() }
        else -> emptyList()
    }
}
