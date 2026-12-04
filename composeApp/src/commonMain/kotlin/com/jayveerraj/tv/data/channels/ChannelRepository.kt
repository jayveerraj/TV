package com.jayveerraj.tv.data.channels

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
const val REMOTE_FILES_URL =
    "https://raw.githubusercontent.com/jayveerraj/TV/main/composeApp/src/commonMain/composeResources/files/"
const val REMOTE_CHANNELS_URL = REMOTE_FILES_URL + "channels.json"

/** Only downloaded when "Show more channels" is turned on. */
private val IPTV_ORG_PLAYLISTS = listOf(
    "Gujarati" to "https://iptv-org.github.io/iptv/languages/guj.m3u",
    "Hindi" to "https://iptv-org.github.io/iptv/languages/hin.m3u",
    "English" to "https://iptv-org.github.io/iptv/languages/eng.m3u",
)

private const val PLAYLIST_TIMEOUT_MS = 60_000L
private const val SCAN_PARALLELISM = 8
private const val SCAN_TIMEOUT_MS = 10_000L
private const val MAX_RECENT = 12

data class Library(
    val official: List<Channel> = emptyList(),
    val community: List<Channel> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    /** Favourite ids in the order the user arranged them. */
    val favoriteOrder: List<String> = emptyList(),
    val offlineIds: Set<String> = emptySet(),
    val hidden: List<Channel> = emptyList(),
    /** Most recently watched first. */
    val recent: List<Channel> = emptyList(),
    val showMore: Boolean = false,
    val autoUpdate: Boolean = true,
    val openLastAtLaunch: Boolean = false,
) {
    val hiddenIds: Set<String> = hidden.mapTo(HashSet()) { it.id }

    /** Favourites in the user's order; ones without a saved position go last. */
    fun sortFavorites(channels: List<Channel>): List<Channel> {
        val position = favoriteOrder.withIndex().associate { (index, id) -> id to index }
        return channels.sortedBy { position[it.id] ?: Int.MAX_VALUE }
    }
}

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
    private val channelsEtagKey = stringPreferencesKey("cached_channels_etag")
    private val autoUpdateKey = booleanPreferencesKey("auto_update_channels")
    private val addedChannelsKey = stringPreferencesKey("added_channels_json")
    private val removedIdsKey = stringSetPreferencesKey("removed_channel_ids")
    private val favoritesKey = stringSetPreferencesKey("favorite_channel_ids")
    private val favoriteOrderKey = stringPreferencesKey("favorite_channel_order")
    private val offlineKey = stringSetPreferencesKey("offline_channel_ids")
    private val hiddenKey = stringPreferencesKey("hidden_channels_json")
    private val recentKey = stringPreferencesKey("recent_channels_json")
    private val openLastKey = booleanPreferencesKey("open_last_at_launch")
    private val showMoreKey = booleanPreferencesKey("show_more_channels")

    private val bundledMutex = Mutex()
    private var bundledChannels: List<Channel>? = null
    private val refreshMutex = Mutex()
    private var refreshedThisSession = false

    private val moreMutex = Mutex()
    private val _moreChannels = MutableStateFlow<MoreChannels>(MoreChannels.Idle)
    val moreChannels: StateFlow<MoreChannels> = _moreChannels.asStateFlow()

    private val preferences: Flow<Preferences> = dataStore.data.catch { emit(emptyPreferences()) }

    val library: Flow<Library> = preferences.map { preferences ->
        val picked = picked(preferences)
        val official = picked.filter { it.official }
        val officialIds = official.mapTo(HashSet()) { it.id }
        val removed = preferences[removedIdsKey].orEmpty()
        val added = preferences.channels(addedChannelsKey)
        val community = (picked.filter { !it.official && it.id !in removed } + added)
            .filter { it.id !in officialIds }
            .distinctBy { it.id }
        // Saved copies are replaced by the current version, so fixed links are picked up.
        val current = (official + community).associateBy { it.id }
        val hidden = preferences.channels(hiddenKey).map { current[it.id] ?: it }
        val hiddenIds = hidden.mapTo(HashSet()) { it.id }
        Library(
            official = official.filter { it.id !in hiddenIds },
            community = community.filter { it.id !in hiddenIds },
            favoriteIds = preferences[favoritesKey].orEmpty(),
            favoriteOrder = preferences.favoriteOrder(),
            offlineIds = preferences[offlineKey].orEmpty(),
            hidden = hidden,
            recent = preferences.channels(recentKey).map { current[it.id] ?: it }.filter { it.id !in hiddenIds },
            showMore = preferences[showMoreKey] ?: false,
            autoUpdate = preferences[autoUpdateKey] ?: true,
            openLastAtLaunch = preferences[openLastKey] ?: false,
        )
    }

    /** Fetches the latest channel list from GitHub at most once per app session, if allowed. */
    suspend fun refresh() {
        refreshMutex.withLock {
            if (refreshedThisSession || preferences.first()[autoUpdateKey] == false) return
            refreshedThisSession = downloadChannelList()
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
     * Downloads the latest channel list (when auto-update is on) and checks which Official and
     * Community channels work. Returns null when nothing could be reached (no internet).
     */
    suspend fun scan(): ScanResult? {
        val listUpdated = refreshMutex.withLock {
            if (preferences.first()[autoUpdateKey] == false) {
                false
            } else {
                downloadChannelList().also { if (it) refreshedThisSession = true }
            }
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
            val order = preferences.favoriteOrder()
            if (channelId in current) {
                preferences[favoritesKey] = current - channelId
                preferences.setFavoriteOrder(order - channelId)
            } else {
                preferences[favoritesKey] = current + channelId
                preferences.setFavoriteOrder(order - channelId + channelId)
            }
        }
    }

    suspend fun setFavoriteOrder(channelIds: List<String>) {
        dataStore.edit { it.setFavoriteOrder(channelIds) }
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
                val added = preferences.channels(addedChannelsKey)
                val updated = if (added.any { it.id == channel.id }) {
                    added.filterNot { it.id == channel.id }
                } else {
                    added + channel.copy(official = false)
                }
                preferences.setChannels(addedChannelsKey, updated)
            }
        }
    }

    suspend fun hide(channel: Channel) {
        dataStore.edit { preferences ->
            val hidden = preferences.channels(hiddenKey)
            if (hidden.none { it.id == channel.id }) preferences.setChannels(hiddenKey, hidden + channel)
        }
    }

    suspend fun unhide(channelId: String) {
        dataStore.edit { preferences ->
            preferences.setChannels(hiddenKey, preferences.channels(hiddenKey).filterNot { it.id == channelId })
        }
    }

    /** Remembers [channel] as the most recently watched one. */
    suspend fun addRecent(channel: Channel) {
        dataStore.edit { preferences ->
            val recent = preferences.channels(recentKey)
            if (recent.firstOrNull()?.id == channel.id) return@edit
            val updated = (listOf(channel) + recent.filterNot { it.id == channel.id }).take(MAX_RECENT)
            preferences.setChannels(recentKey, updated)
        }
    }

    suspend fun setShowMore(enabled: Boolean) {
        dataStore.edit { it[showMoreKey] = enabled }
    }

    suspend fun setOpenLastAtLaunch(enabled: Boolean) {
        dataStore.edit { it[openLastKey] = enabled }
    }

    /** With auto-update off, the list built into the app is used and GitHub is never contacted for it. */
    suspend fun setAutoUpdate(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[autoUpdateKey] = enabled
            if (!enabled) {
                preferences.remove(cachedChannelsKey)
                preferences.remove(channelsEtagKey)
            }
        }
        refreshMutex.withLock { refreshedThisSession = false }
    }

    suspend fun clearUserData() {
        dataStore.edit { preferences ->
            preferences.remove(favoritesKey)
            preferences.remove(favoriteOrderKey)
            preferences.remove(offlineKey)
            preferences.remove(addedChannelsKey)
            preferences.remove(removedIdsKey)
            preferences.remove(hiddenKey)
            preferences.remove(recentKey)
            preferences.remove(cachedChannelsKey)
            preferences.remove(channelsEtagKey)
        }
        refreshMutex.withLock { refreshedThisSession = false }
    }

    private fun Preferences.channels(key: Preferences.Key<String>): List<Channel> =
        this[key]?.let(::parseChannels).orEmpty()

    private fun MutablePreferences.setChannels(
        key: Preferences.Key<String>,
        channels: List<Channel>,
    ) {
        if (channels.isEmpty()) remove(key) else this[key] = encodeChannels(channels)
    }

    private fun Preferences.favoriteOrder(): List<String> =
        this[favoriteOrderKey]?.split('\n')?.filter { it.isNotBlank() }.orEmpty()

    private fun MutablePreferences.setFavoriteOrder(ids: List<String>) {
        if (ids.isEmpty()) remove(favoriteOrderKey) else this[favoriteOrderKey] = ids.distinct().joinToString("\n")
    }

    private suspend fun picked(preferences: Preferences): List<Channel> =
        preferences.channels(cachedChannelsKey).ifEmpty { bundled() }

    /** Returns true when the saved list is up to date with GitHub. */
    private suspend fun downloadChannelList(): Boolean =
        try {
            val saved = preferences.first()
            val etag = saved[channelsEtagKey]?.takeIf { saved[cachedChannelsKey] != null }
            val response = httpClient.get(REMOTE_CHANNELS_URL) {
                // Lets GitHub answer "not modified" instead of sending the whole list again.
                etag?.let { header(HttpHeaders.IfNoneMatch, it) }
            }
            when {
                response.status == HttpStatusCode.NotModified -> true
                !response.status.isSuccess() -> false
                else -> {
                    val text = response.bodyAsText()
                    if (parseChannels(text) != null) {
                        val newEtag = response.headers[HttpHeaders.ETag]
                        dataStore.edit {
                            it[cachedChannelsKey] = text
                            if (newEtag != null) it[channelsEtagKey] = newEtag else it.remove(channelsEtagKey)
                        }
                        true
                    } else {
                        false
                    }
                }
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
