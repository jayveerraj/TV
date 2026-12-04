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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
    val favorites: List<Channel> = emptyList(),
    val others: List<Channel> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val communityIds: Set<String> = emptySet(),
    val offlineIds: Set<String> = emptySet(),
    val isMoreLoading: Boolean = false,
    val isMoreFailed: Boolean = false,
    val isLoaded: Boolean = false,
)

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
            HomeTab.More -> (more as? MoreChannels.Loaded)?.channels.orEmpty().filter { it.id !in officialIds }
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
        HomeUiState(
            tabs = tabs,
            tab = tab,
            language = current.language,
            categories = categories,
            category = category,
            favorites = if (showFavorites) visible.filter { it.id in library.favoriteIds } else emptyList(),
            others = if (showFavorites) visible.filterNot { it.id in library.favoriteIds } else visible,
            favoriteIds = library.favoriteIds,
            communityIds = library.community.mapTo(HashSet()) { it.id },
            offlineIds = library.offlineIds,
            isMoreLoading = tab == HomeTab.More && (more is MoreChannels.Loading || more is MoreChannels.Idle),
            isMoreFailed = tab == HomeTab.More && more is MoreChannels.Failed,
            isLoaded = true,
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

    fun toggleFavorite(channelId: String) {
        viewModelScope.launch { channelRepository.toggleFavorite(channelId) }
    }

    fun toggleInCommunity(channel: Channel) {
        viewModelScope.launch { channelRepository.toggleInCommunity(channel) }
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
