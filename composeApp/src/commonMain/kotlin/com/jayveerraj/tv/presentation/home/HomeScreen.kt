package com.jayveerraj.tv.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.jayveerraj.tv.app.navigation.Route
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.domain.LANGUAGES
import com.jayveerraj.tv.presentation.home.components.CardAction
import com.jayveerraj.tv.presentation.home.components.ChannelCard
import com.jayveerraj.tv.presentation.home.components.FilterRow
import com.jayveerraj.tv.presentation.home.components.HomeTopAppBar
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.all
import com.jayveerraj.tv.resources.channels
import com.jayveerraj.tv.resources.favourites
import com.jayveerraj.tv.resources.more_failed
import com.jayveerraj.tv.resources.more_loading
import com.jayveerraj.tv.resources.no_channels_found
import com.jayveerraj.tv.resources.retry
import com.jayveerraj.tv.resources.tab_community
import com.jayveerraj.tv.resources.tab_more
import com.jayveerraj.tv.resources.tab_official
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(
    rootNavController: NavController,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val allLabel = stringResource(Res.string.all)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            HomeTopAppBar(
                isSearchActive = viewModel.isSearchActive,
                searchQuery = viewModel.filters.query,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onOpenSearch = viewModel::openSearch,
                onCloseSearch = viewModel::closeSearch,
                onSettingsClick = { rootNavController.navigate(Route.Settings) },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = uiState.tabs.indexOf(uiState.tab).coerceAtLeast(0)) {
                uiState.tabs.forEach { tab ->
                    Tab(
                        selected = tab == uiState.tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = { Text(stringResource(tab.title)) },
                    )
                }
            }
            FilterRow(
                options = LANGUAGES,
                selected = uiState.language,
                allLabel = allLabel,
                onSelect = viewModel::selectLanguage,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (uiState.categories.size > 1) {
                FilterRow(
                    options = uiState.categories,
                    selected = uiState.category,
                    allLabel = allLabel,
                    onSelect = viewModel::selectCategory,
                )
            }
            when {
                uiState.isMoreLoading -> Message(
                    text = stringResource(Res.string.more_loading),
                    showProgress = true,
                )

                uiState.isMoreFailed -> Message(
                    text = stringResource(Res.string.more_failed),
                    onRetry = viewModel::retryMore,
                )

                else -> ChannelGrid(
                    uiState = uiState,
                    onOpen = { channel ->
                        viewModel.open(channel)
                        rootNavController.navigate(Route.Player)
                    },
                    onFavoriteClick = viewModel::toggleFavorite,
                    onCommunityClick = viewModel::toggleInCommunity,
                )
            }
        }
    }
}

private val HomeTab.title: StringResource
    get() = when (this) {
        HomeTab.Official -> Res.string.tab_official
        HomeTab.Community -> Res.string.tab_community
        HomeTab.More -> Res.string.tab_more
    }

@Composable
private fun ChannelGrid(
    uiState: HomeUiState,
    onOpen: (Channel) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onCommunityClick: (Channel) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        channelSection("favourites", { stringResource(Res.string.favourites) }, uiState.favorites, uiState, onOpen, onFavoriteClick, onCommunityClick)
        channelSection("channels", { stringResource(Res.string.channels) }, uiState.others, uiState, onOpen, onFavoriteClick, onCommunityClick)
        if (uiState.isLoaded && uiState.favorites.isEmpty() && uiState.others.isEmpty()) {
            fullWidthItem(key = "empty") {
                Text(
                    text = stringResource(Res.string.no_channels_found),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                )
            }
        }
    }
}

private fun LazyGridScope.channelSection(
    key: String,
    title: @Composable () -> String,
    channels: List<Channel>,
    uiState: HomeUiState,
    onOpen: (Channel) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onCommunityClick: (Channel) -> Unit,
) {
    if (channels.isEmpty()) return
    val isMore = uiState.tab == HomeTab.More
    fullWidthItem(key = "$key-title") { SectionTitle(title()) }
    items(channels, key = { "$key-${it.id}" }) { channel ->
        ChannelCard(
            channel = channel,
            action = if (isMore) CardAction.Community else CardAction.Favorite,
            isActive = if (isMore) channel.id in uiState.communityIds else channel.id in uiState.favoriteIds,
            isOffline = channel.id in uiState.offlineIds,
            onClick = { onOpen(channel) },
            onActionClick = { if (isMore) onCommunityClick(channel) else onFavoriteClick(channel.id) },
        )
    }
}

private fun LazyGridScope.fullWidthItem(key: String, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp),
    )
}

@Composable
private fun Message(
    text: String,
    showProgress: Boolean = false,
    onRetry: (() -> Unit)? = null,
) {
    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (showProgress) CircularProgressIndicator()
            Text(text = text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
            if (onRetry != null) {
                Button(onClick = onRetry) { Text(stringResource(Res.string.retry)) }
            }
        }
    }
}
