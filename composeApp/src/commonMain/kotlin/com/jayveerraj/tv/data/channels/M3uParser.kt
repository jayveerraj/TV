package com.jayveerraj.tv.data.channels

import com.jayveerraj.tv.domain.Channel

const val OTHER_CATEGORY = "Other"

private val attributeRegex = Regex("""([\w-]+)="([^"]*)"""")
private val qualityRegex = Regex("""\((\d+)p\)""")
private val titleTagRegex = Regex("""\s*\[[^\]]*]|\s*\([^)]*\)""")
private val indianIdRegex = Regex("""\.in(@|$)""")

internal data class M3uEntry(
    val attributes: Map<String, String>,
    val title: String,
    val url: String,
    val userAgent: String?,
    val referrer: String?,
)

internal fun parseM3u(text: String): List<M3uEntry> {
    val entries = mutableListOf<M3uEntry>()
    var info: String? = null
    var userAgent: String? = null
    var referrer: String? = null
    for (raw in text.lineSequence()) {
        val line = raw.trim()
        when {
            line.startsWith("#EXTINF") -> {
                info = line
                userAgent = null
                referrer = null
            }

            line.startsWith("#EXTVLCOPT:") -> {
                val option = line.removePrefix("#EXTVLCOPT:")
                val value = option.substringAfter("=", "")
                when (option.substringBefore("=")) {
                    "http-user-agent" -> userAgent = value
                    "http-referrer" -> referrer = value
                }
            }

            line.isNotEmpty() && !line.startsWith("#") && info != null -> {
                val attributes = attributeRegex.findAll(info).associate { it.groupValues[1] to it.groupValues[2] }
                entries += M3uEntry(
                    attributes = attributes,
                    title = info.substringAfterLast("\",", info.substringAfter(",")).trim(),
                    url = line,
                    userAgent = userAgent ?: attributes["http-user-agent"],
                    referrer = referrer ?: attributes["http-referrer"],
                )
                info = null
            }
        }
    }
    return entries
}

/**
 * Turns iptv-org playlists (one per language) into Indian channels. A channel listed in several
 * playlists gets all their languages; when a channel has several https streams, the highest quality
 * one is used and the next one becomes the backup. Plain http streams are dropped.
 */
fun parseIptvOrgPlaylists(playlists: List<Pair<String, String>>): List<Channel> {
    val streams = LinkedHashMap<String, MutableList<M3uEntry>>()
    val languages = HashMap<String, MutableList<String>>()
    for ((language, text) in playlists) {
        for (entry in parseM3u(text)) {
            val id = entry.attributes["tvg-id"]?.trim().orEmpty()
            if (!indianIdRegex.containsMatchIn(id) || !entry.url.isHttpsUrl()) continue
            streams.getOrPut(id) { mutableListOf() } += entry
            val channelLanguages = languages.getOrPut(id) { mutableListOf() }
            if (language !in channelLanguages) channelLanguages += language
        }
    }
    return streams.map { (id, entries) ->
        val ranked = entries.distinctBy { it.url }.sortedByDescending { it.quality }
        val best = ranked.first()
        Channel(
            id = id,
            name = best.title.replace(titleTagRegex, "").trim().ifEmpty { id },
            language = languages[id].orEmpty().joinToString(", "),
            category = best.attributes["group-title"]
                ?.substringBefore(";")
                ?.trim()
                ?.takeIf { it.isNotEmpty() && it != "Undefined" }
                ?: OTHER_CATEGORY,
            official = false,
            streamUrl = best.url,
            backupUrl = ranked.getOrNull(1)?.url,
            // iptv-org logos live on many third-party servers, so they are not loaded.
            logoPath = null,
            userAgent = best.userAgent?.takeIf { it.isNotBlank() },
            referrer = best.referrer?.takeIf { it.isNotBlank() },
        )
    }.sortedBy { it.name.lowercase() }
}

private val M3uEntry.quality: Int
    get() = qualityRegex.find(title)?.groupValues?.get(1)?.toIntOrNull() ?: 0
