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

/** Only encrypted links are used; the app blocks plain http. */
internal fun String.isHttpsUrl() = startsWith("https://")

/** Logos are bundled files, so no logo server ever sees the user. */
private fun String.isLogoPath() = startsWith(LOGO_DIR) && !contains("..")

const val LOGO_DIR = "logos/"

/**
 * Parses a channels.json document. Only Gujarati/Hindi/English channels with an https
 * stream are kept. Returns null when the document is unusable so callers can fall back
 * to another source.
 */
fun parseChannels(text: String): List<Channel>? {
    val dto = runCatching { channelJson.decodeFromString<ChannelListDto>(text) }.getOrNull()
        ?: return null
    val channels = dto.channels
        .asSequence()
        .filter { it.id.isNotBlank() && it.name.isNotBlank() }
        .filter { it.streamUrl.trim().isHttpsUrl() }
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
                backupUrl = it.backupUrl.cleanOrNull()?.takeIf { url -> url.isHttpsUrl() },
                logoPath = it.logoUrl.cleanOrNull()?.takeIf { path -> path.isLogoPath() },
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
                    logoUrl = it.logoPath,
                    userAgent = it.userAgent,
                    referrer = it.referrer,
                )
            }
        ),
    )
