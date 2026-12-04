package com.jayveerraj.tv.data.channels

import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.domain.LANGUAGES
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ChannelListDto(
    val channels: List<ChannelDto> = emptyList(),
)

@Serializable
private data class ChannelDto(
    val id: String = "",
    val name: String = "",
    val language: String = "",
    val category: String = "",
    val official: Boolean = false,
    val streamUrl: String = "",
    val backupUrl: String? = null,
    val logoUrl: String? = null,
    val userAgent: String? = null,
    val referrer: String? = null,
)

private val channelJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

private fun String?.cleanOrNull() = this?.trim()?.takeIf { it.isNotEmpty() }

private fun String.isHttpUrl() = startsWith("https://") || startsWith("http://")

/**
 * Parses a channels.json document. Only Gujarati/Hindi/English channels with a valid
 * stream are kept. Returns null when the document is unusable so callers can fall back
 * to another source.
 */
fun parseChannels(text: String): List<Channel>? {
    val dto = runCatching { channelJson.decodeFromString<ChannelListDto>(text) }.getOrNull()
        ?: return null
    val channels = dto.channels
        .asSequence()
        .filter { it.id.isNotBlank() && it.name.isNotBlank() }
        .filter { it.streamUrl.trim().isHttpUrl() }
        .filter { channel -> LANGUAGES.any { channel.language.contains(it, ignoreCase = true) } }
        .distinctBy { it.id.trim() }
        .map {
            Channel(
                id = it.id.trim(),
                name = it.name.trim(),
                language = it.language.trim(),
                category = it.category.cleanOrNull() ?: OTHER_CATEGORY,
                official = it.official,
                streamUrl = it.streamUrl.trim(),
                backupUrl = it.backupUrl.cleanOrNull()?.takeIf { url -> url.isHttpUrl() },
                logoUrl = it.logoUrl.cleanOrNull(),
                userAgent = it.userAgent.cleanOrNull(),
                referrer = it.referrer.cleanOrNull(),
            )
        }
        .toList()
    return channels.ifEmpty { null }
}

fun encodeChannels(channels: List<Channel>): String =
    channelJson.encodeToString(
        ChannelListDto.serializer(),
        ChannelListDto(
            channels.map {
                ChannelDto(
                    id = it.id,
                    name = it.name,
                    language = it.language,
                    category = it.category,
                    official = it.official,
                    streamUrl = it.streamUrl,
                    backupUrl = it.backupUrl,
                    logoUrl = it.logoUrl,
                    userAgent = it.userAgent,
                    referrer = it.referrer,
                )
            }
        ),
    )
