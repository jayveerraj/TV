package com.jayveerraj.tv.presentation.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayveerraj.tv.app.player.PlaybackQueue
import com.jayveerraj.tv.data.channels.ChannelRepository
import com.jayveerraj.tv.data.channels.MoreChannels
import com.jayveerraj.tv.domain.Channel
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class HomeTab { Official, Community, More }

data class HomeFilters(
    val tab: HomeTab = HomeTab.Official,
    val language: String? = null,
    val category: String? = null,
    val query: String = "",
)

data class HomeUiState(
    val tabs: List<HomeTab> = listOf(HomeTab.Official, HomeTab.Community),
    val tab: HomeTab = HomeTab.Official,
    val language: String? = null,
    val categories: List<String> = emptyList(),
    val category: String? = null,
    val recent: List<Channel> = emptyList(),
    val favorites: List<Channel> = emptyList(),
    val others: List<Channel> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val communityIds: Set<String> = emptySet(),
    val offlineIds: Set<String> = emptySet(),
    val isMoreLoading: Boolean = false,
    val isMoreFailed: Boolean = false,
    val isLoaded: Boolean = false,
    val isFiltered: Boolean = false,
)

private const val ISSUES_URL = "https://github.com/jayveerraj/TV/issues/new"

class HomeViewModel(
    private val channelRepository: ChannelRepository,
    private val playbackQueue: PlaybackQueue,
) : ViewModel() {

    var filters by mutableStateOf(HomeFilters())
        private set

    var isSearchActive by mutableStateOf(false)
        private set

    val uiState: StateFlow<HomeUiState> = combine(
        channelRepository.library,
        channelRepository.moreChannels,
        snapshotFlow { filters },
    ) { library, more, current ->
        val tabs = if (library.showMore) HomeTab.entries.toList() else listOf(HomeTab.Official, HomeTab.Community)
        val tab = current.tab.takeIf { it in tabs } ?: HomeTab.Official
        val officialIds = library.official.mapTo(HashSet()) { it.id }
        val source = when (tab) {
            HomeTab.Official -> library.official
            HomeTab.Community -> library.community
            HomeTab.More -> (more as? MoreChannels.Loaded)?.channels.orEmpty()
                .filter { it.id !in officialIds && it.id !in library.hiddenIds }
        }
        val inLanguage = source.filter { current.language == null || it.language.contains(current.language) }
        val categories = inLanguage.groupingBy { it.category }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }
        val category = current.category?.takeIf { it in categories }
        val visible = inLanguage
            .filter { category == null || it.category == category }
            .filter { it.matches(current.query) }
        // The More tab is for browsing and adding, so it doesn't pull favourites to the top.
        val showFavorites = tab != HomeTab.More
        val isFiltered = current.query.isNotBlank() || current.language != null || category != null
        HomeUiState(
            tabs = tabs,
            tab = tab,
            language = current.language,
            categories = categories,
            category = category,
            recent = if (showFavorites && !isFiltered) library.recent else emptyList(),
            favorites = if (showFavorites) library.sortFavorites(visible.filter { it.id in library.favoriteIds }) else emptyList(),
            others = if (showFavorites) visible.filterNot { it.id in library.favoriteIds } else visible,
            favoriteIds = library.favoriteIds,
            communityIds = library.community.mapTo(HashSet()) { it.id },
            offlineIds = library.offlineIds,
            isMoreLoading = tab == HomeTab.More && (more is MoreChannels.Loading || more is MoreChannels.Idle),
            isMoreFailed = tab == HomeTab.More && more is MoreChannels.Failed,
            isLoaded = true,
            isFiltered = isFiltered,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch { channelRepository.refresh() }
    }

    fun selectTab(tab: HomeTab) {
        filters = filters.copy(tab = tab, category = null)
        if (tab == HomeTab.More) loadMore(force = false)
    }

    fun selectLanguage(language: String?) {
        filters = filters.copy(language = language)
    }

    fun selectCategory(category: String?) {
        filters = filters.copy(category = category)
    }

    fun retryMore() = loadMore(force = true)

    fun clearFilters() {
        filters = filters.copy(language = null, category = null, query = "")
    }

    fun openSearch() {
        isSearchActive = true
    }

    fun closeSearch() {
        isSearchActive = false
        filters = filters.copy(query = "")
    }

    fun onSearchQueryChange(query: String) {
        filters = filters.copy(query = query)
    }

    /** Remembers the visible list so the player can switch to the previous/next channel. */
    fun open(channel: Channel) {
        val state = uiState.value
        playbackQueue.set(state.favorites + state.others, channel)
    }

    fun openRecent(channel: Channel) {
        playbackQueue.set(uiState.value.recent, channel)
    }

    /** Returns true when the last watched channel should start playing now ("Open last channel at start"). */
    suspend fun prepareLaunchChannel(): Boolean {
        if (playbackQueue.launchHandled) return false
        playbackQueue.launchHandled = true
        val library = channelRepository.library.first()
        if (!library.openLastAtLaunch) return false
        val last = library.recent.firstOrNull() ?: return false
        val all = library.official + library.community
        playbackQueue.set(if (all.any { it.id == last.id }) all else library.recent, last)
        return true
    }

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch { channelRepository.toggleFavorite(channelId) }
    }

    fun toggleInCommunity(channel: Channel) {
        viewModelScope.launch { channelRepository.toggleInCommunity(channel) }
    }

    fun hide(channel: Channel) {
        viewModelScope.launch { channelRepository.hide(channel) }
    }

    fun toggleWorking(channel: Channel) {
        val offline = channel.id in uiState.value.offlineIds
        viewModelScope.launch { channelRepository.setOffline(channel.id, !offline) }
    }

    /** A pre-filled GitHub issue; only opened when the user asks for it. */
    fun reportUrl(channel: Channel): String {
        val title = "Not working: ${channel.name}"
        val body = "Channel: ${channel.name}\nID: ${channel.id}\nLanguage: ${channel.language}\n\nWhat happens:\n"
        return "$ISSUES_URL?title=${title.encodeURLParameter()}&body=${body.encodeURLParameter()}"
    }

    private fun loadMore(force: Boolean) {
        viewModelScope.launch { channelRepository.loadMoreChannels(force) }
    }

    private fun Channel.matches(query: String): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        return name.contains(trimmed, ignoreCase = true) ||
            category.contains(trimmed, ignoreCase = true) ||
            language.contains(trimmed, ignoreCase = true)
    }
}
