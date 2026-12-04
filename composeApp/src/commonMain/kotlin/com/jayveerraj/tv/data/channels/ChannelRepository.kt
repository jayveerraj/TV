package com.jayveerraj.tv.data.channels

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.domain.DEFAULT_USER_AGENT
import com.jayveerraj.tv.resources.Res
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Edit this file on GitHub to change channels on installed apps without a new release.
 * The same file is bundled into the APK as the offline fallback.
 */
const val REMOTE_CHANNELS_URL =
    "https://raw.githubusercontent.com/jayveerraj/TV/main/composeApp/src/commonMain/composeResources/files/channels.json"

/** Only downloaded when "Show more channels" is turned on. */
private val IPTV_ORG_PLAYLISTS = listOf(
    "Gujarati" to "https://iptv-org.github.io/iptv/languages/guj.m3u",
    "Hindi" to "https://iptv-org.github.io/iptv/languages/hin.m3u",
    "English" to "https://iptv-org.github.io/iptv/languages/eng.m3u",
)

private const val PLAYLIST_TIMEOUT_MS = 60_000L
private const val SCAN_PARALLELISM = 8
private const val SCAN_TIMEOUT_MS = 10_000L

data class Library(
    val official: List<Channel> = emptyList(),
    val community: List<Channel> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val offlineIds: Set<String> = emptySet(),
    val showMore: Boolean = false,
)

sealed interface MoreChannels {
    data object Idle : MoreChannels
    data object Loading : MoreChannels
    data object Failed : MoreChannels
    data class Loaded(val channels: List<Channel>) : MoreChannels
}

data class ScanResult(
    val total: Int,
    val offline: List<String>,
)

class ChannelRepository(
    private val httpClient: HttpClient,
    private val dataStore: DataStore<Preferences>,
) {
    private val cachedChannelsKey = stringPreferencesKey("cached_channels_json")
    private val addedChannelsKey = stringPreferencesKey("added_channels_json")
    private val removedIdsKey = stringSetPreferencesKey("removed_channel_ids")
    private val favoritesKey = stringSetPreferencesKey("favorite_channel_ids")
    private val offlineKey = stringSetPreferencesKey("offline_channel_ids")
    private val showMoreKey = booleanPreferencesKey("show_more_channels")

    private val bundledMutex = Mutex()
    private var bundledChannels: List<Channel>? = null
    private val refreshMutex = Mutex()
    private var refreshedThisSession = false

    private val moreMutex = Mutex()
    private val _moreChannels = MutableStateFlow<MoreChannels>(MoreChannels.Idle)
    val moreChannels: StateFlow<MoreChannels> = _moreChannels.asStateFlow()

    val library: Flow<Library> = dataStore.data.map { preferences ->
        val picked = picked(preferences)
        val official = picked.filter { it.official }
        val officialIds = official.mapTo(HashSet()) { it.id }
        val removed = preferences[removedIdsKey].orEmpty()
        val added = preferences[addedChannelsKey]?.let(::parseChannels).orEmpty()
        val community = (picked.filter { !it.official && it.id !in removed } + added)
            .filter { it.id !in officialIds }
            .distinctBy { it.id }
        Library(
            official = official,
            community = community,
            favoriteIds = preferences[favoritesKey].orEmpty(),
            offlineIds = preferences[offlineKey].orEmpty(),
            showMore = preferences[showMoreKey] ?: false,
        )
    }

    val showMore: Flow<Boolean> = dataStore.data.map { it[showMoreKey] ?: false }

    /** Fetches the latest channel list from GitHub at most once per app session. */
    suspend fun refresh() {
        refreshMutex.withLock {
            if (!refreshedThisSession) refreshedThisSession = downloadChannelList()
        }
    }

    /** Downloads every Indian Gujarati/Hindi/English channel from iptv-org, once per session. */
    suspend fun loadMoreChannels(force: Boolean = false) {
        moreMutex.withLock {
            val current = _moreChannels.value
            if (!force && current is MoreChannels.Loaded) return
            _moreChannels.value = MoreChannels.Loading
            _moreChannels.value = try {
                val playlists = coroutineScope {
                    IPTV_ORG_PLAYLISTS.map { (language, url) ->
                        async { language to downloadPlaylist(url) }
                    }.awaitAll()
                }
                val channels = parseIptvOrgPlaylists(playlists)
                if (channels.isEmpty()) MoreChannels.Failed else MoreChannels.Loaded(channels)
            } catch (e: CancellationException) {
                _moreChannels.value = MoreChannels.Idle
                throw e
            } catch (e: Exception) {
                MoreChannels.Failed
            }
        }
    }

    /**
     * Downloads the latest channel list and checks which Official and Community channels work.
     * Returns null when neither GitHub nor any channel could be reached (no internet).
     */
    suspend fun scan(): ScanResult? {
        val listUpdated = refreshMutex.withLock {
            downloadChannelList().also { if (it) refreshedThisSession = true }
        }
        val library = library.first()
        val channels = library.official + library.community
        val semaphore = Semaphore(SCAN_PARALLELISM)
        val offline = coroutineScope {
            channels.map { channel ->
                async { semaphore.withPermit { channel.takeUnless { isWorking(it) } } }
            }.awaitAll().filterNotNull()
        }
        if (!listUpdated && channels.isNotEmpty() && offline.size == channels.size) return null
        dataStore.edit { it[offlineKey] = offline.mapTo(HashSet()) { channel -> channel.id } }
        return ScanResult(total = channels.size, offline = offline.map { it.name })
    }

    suspend fun setOffline(channelId: String, offline: Boolean) {
        dataStore.edit { preferences ->
            val current = preferences[offlineKey].orEmpty()
            if ((channelId in current) != offline) {
                preferences[offlineKey] = if (offline) current + channelId else current - channelId
            }
        }
    }

    suspend fun toggleFavorite(channelId: String) {
        dataStore.edit { preferences ->
            val current = preferences[favoritesKey].orEmpty()
            preferences[favoritesKey] = if (channelId in current) current - channelId else current + channelId
        }
    }

    /** Adds a channel from the More tab to Community, or takes it out again. */
    suspend fun toggleInCommunity(channel: Channel) {
        dataStore.edit { preferences ->
            val picked = picked(preferences).firstOrNull { it.id == channel.id }
            if (picked != null) {
                if (picked.official) return@edit
                val removed = preferences[removedIdsKey].orEmpty()
                preferences[removedIdsKey] = if (channel.id in removed) removed - channel.id else removed + channel.id
            } else {
                val added = preferences[addedChannelsKey]?.let(::parseChannels).orEmpty()
                val updated = if (added.any { it.id == channel.id }) {
                    added.filterNot { it.id == channel.id }
                } else {
                    added + channel.copy(official = false)
                }
                if (updated.isEmpty()) {
                    preferences.remove(addedChannelsKey)
                } else {
                    preferences[addedChannelsKey] = encodeChannels(updated)
                }
            }
        }
    }

    suspend fun setShowMore(enabled: Boolean) {
        dataStore.edit { it[showMoreKey] = enabled }
    }

    suspend fun clearUserData() {
        dataStore.edit { preferences ->
            preferences.remove(favoritesKey)
            preferences.remove(offlineKey)
            preferences.remove(addedChannelsKey)
            preferences.remove(removedIdsKey)
            preferences.remove(cachedChannelsKey)
        }
        refreshMutex.withLock { refreshedThisSession = false }
    }

    private suspend fun picked(preferences: Preferences): List<Channel> =
        preferences[cachedChannelsKey]?.let(::parseChannels) ?: bundled()

    private suspend fun downloadChannelList(): Boolean =
        try {
            val response = httpClient.get(REMOTE_CHANNELS_URL)
            val text = if (response.status.isSuccess()) response.bodyAsText() else null
            if (text != null && parseChannels(text) != null) {
                dataStore.edit { it[cachedChannelsKey] = text }
                true
            } else {
                false
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Offline or GitHub unreachable: keep using the cached or bundled list.
            false
        }

    private suspend fun downloadPlaylist(url: String): String {
        val response = httpClient.get(url) {
            timeout { requestTimeoutMillis = PLAYLIST_TIMEOUT_MS }
        }
        check(response.status.isSuccess()) { "HTTP ${response.status.value} for $url" }
        return response.bodyAsText()
    }

    private suspend fun isWorking(channel: Channel): Boolean =
        channel.streamUrls.any { url ->
            try {
                httpClient.prepareGet(url) {
                    header(HttpHeaders.UserAgent, channel.userAgent ?: DEFAULT_USER_AGENT)
                    channel.referrer?.let { header(HttpHeaders.Referrer, it) }
                    timeout { requestTimeoutMillis = SCAN_TIMEOUT_MS }
                }.execute { response ->
                    when {
                        !response.status.isSuccess() -> false
                        // Playlists are small; other stream types are endless, so only their status is checked.
                        url.contains("m3u8", ignoreCase = true) ->
                            response.bodyAsText().trimStart().startsWith("#EXTM3U")
                        else -> true
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
        }

    @OptIn(ExperimentalResourceApi::class)
    private suspend fun bundled(): List<Channel> = bundledMutex.withLock {
        bundledChannels ?: (
            runCatching { parseChannels(Res.readBytes("files/channels.json").decodeToString()) }
                .getOrNull()
                .orEmpty()
            ).also { bundledChannels = it }
    }
}
