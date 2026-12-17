package com.jayveerraj.tv.presentation.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.jayveerraj.tv.app.navigation.Route
import com.jayveerraj.tv.domain.Channel
import com.jayveerraj.tv.domain.LANGUAGES
import com.jayveerraj.tv.presentation.home.components.CardAction
import com.jayveerraj.tv.presentation.home.components.ChannelCard
import com.jayveerraj.tv.presentation.home.components.ChannelMenu
import com.jayveerraj.tv.presentation.home.components.FilterRow
import com.jayveerraj.tv.presentation.home.components.HomeTopAppBar
import com.jayveerraj.tv.presentation.home.components.RecentChannelCard
import com.jayveerraj.tv.presentation.home.components.SkeletonCard
import com.jayveerraj.tv.presentation.home.components.rememberShimmerBrush
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.all
import com.jayveerraj.tv.resources.channels
import com.jayveerraj.tv.resources.clear_filters
import com.jayveerraj.tv.resources.continue_watching
import com.jayveerraj.tv.resources.favourites
import com.jayveerraj.tv.resources.ic_history
import com.jayveerraj.tv.resources.ic_tv
import com.jayveerraj.tv.resources.lang_english
import com.jayveerraj.tv.resources.lang_gujarati
import com.jayveerraj.tv.resources.lang_hindi
import com.jayveerraj.tv.resources.more_failed
import com.jayveerraj.tv.resources.more_loading
import com.jayveerraj.tv.resources.no_channels_found
import com.jayveerraj.tv.resources.reorder
import com.jayveerraj.tv.resources.retry
import com.jayveerraj.tv.resources.tab_community
import com.jayveerraj.tv.resources.tab_more
import com.jayveerraj.tv.resources.tab_official
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val GridPadding = 12.dp
private const val SKELETON_COUNT = 12
private const val TAB_FADE_MS = 180

@Composable
fun HomeScreen(
    rootNavController: NavController,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    var launchChecked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!launchChecked) {
            launchChecked = true
            if (viewModel.prepareLaunchChannel()) rootNavController.navigate(Route.Player)
        }
    }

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
            AnimatedContent(
                targetState = uiState,
                contentKey = { it.tab },
                transitionSpec = { fadeIn(tween(TAB_FADE_MS)) togetherWith fadeOut(tween(TAB_FADE_MS)) },
                label = "tabContent",
            ) { tabState ->
                ChannelGrid(
                    uiState = tabState,
                    onLanguageSelect = viewModel::selectLanguage,
                    onCategorySelect = viewModel::selectCategory,
                    onClearFilters = viewModel::clearFilters,
                    onRetryMore = viewModel::retryMore,
                    onOpen = { channel ->
                        viewModel.open(channel)
                        rootNavController.navigate(Route.Player)
                    },
                    onOpenRecent = { channel ->
                        viewModel.openRecent(channel)
                        rootNavController.navigate(Route.Player)
                    },
                    onReorder = { rootNavController.navigate(Route.Favorites) },
                    onFavoriteClick = viewModel::toggleFavorite,
                    onCommunityClick = viewModel::toggleInCommunity,
                    menuFor = { channel ->
                        ChannelMenu(
                            onHide = { viewModel.hide(channel) },
                            onToggleWorking = { viewModel.toggleWorking(channel) },
                            onReport = { uriHandler.openUri(viewModel.reportUrl(channel)) },
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun languageLabel(language: String): String = when (language) {
    "Gujarati" -> stringResource(Res.string.lang_gujarati)
    "Hindi" -> stringResource(Res.string.lang_hindi)
    "English" -> stringResource(Res.string.lang_english)
    else -> language
}

private val HomeTab.title: StringResource
    get() = when (this) {
        HomeTab.Official -> Res.string.tab_official
        HomeTab.Community -> Res.string.tab_community
        HomeTab.More -> Res.string.tab_more
    }

/** The filters are the first item, so they scroll away with the channels and leave more room for them. */
@Composable
private fun ChannelGrid(
    uiState: HomeUiState,
    onLanguageSelect: (String?) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onClearFilters: () -> Unit,
    onRetryMore: () -> Unit,
    onOpen: (Channel) -> Unit,
    onOpenRecent: (Channel) -> Unit,
    onReorder: () -> Unit,
    onFavoriteClick: (String) -> Unit,
    onCommunityClick: (Channel) -> Unit,
    menuFor: (Channel) -> ChannelMenu,
) {
    val allLabel = stringResource(Res.string.all)
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 140.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = GridPadding, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        fullWidthItem(key = "filters") {
            FilterRow(
                languages = LANGUAGES,
                language = uiState.language,
                categories = uiState.categories,
                category = uiState.category,
                allLabel = allLabel,
                onLanguageSelect = onLanguageSelect,
                onCategorySelect = onCategorySelect,
                modifier = Modifier.bleedHorizontally(GridPadding),
                languageLabel = { languageLabel(it) },
            )
        }
        when {
            uiState.isMoreFailed -> fullWidthItem(key = "failed") {
                Message(
                    text = stringResource(Res.string.more_failed),
                    action = {
                        Button(onClick = onRetryMore) { Text(stringResource(Res.string.retry)) }
                    },
                )
            }

            uiState.isMoreLoading || !uiState.isLoaded -> {
                if (uiState.isMoreLoading) {
                    fullWidthItem(key = "loading") {
                        Text(
                            text = stringResource(Res.string.more_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }
                }
                items(SKELETON_COUNT, key = { "skeleton-$it" }) {
                    SkeletonCard(brush = rememberShimmerBrush())
                }
            }

            else -> channelSections(
                uiState = uiState,
                onClearFilters = onClearFilters,
                onOpen = onOpen,
                onOpenRecent = onOpenRecent,
                onReorder = onReorder,
                onFavoriteClick = onFavoriteClick,
                onCommunityClick = onCommunityClick,
                menuFor = menuFor,
            )
        }
    }
}

private fun LazyGridScope.channelSections(
    uiState: HomeUiState,
    onClearFilters: () -> Unit,
    onOpen: (Channel) -> Unit,
    onOpenRecent: (Channel) -> Unit,
    onReorder: () -> Unit,
    onFavoriteClick: (String) -> Unit,
    onCommunityClick: (Channel) -> Unit,
    menuFor: (Channel) -> ChannelMenu,
) {
    if (uiState.recent.isNotEmpty()) {
        fullWidthItem(key = "recent") {
            Column(modifier = Modifier.animateItem()) {
                Row(
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_history),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(Res.string.continue_watching),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                LazyRow(
                    modifier = Modifier.bleedHorizontally(GridPadding),
                    // Leaves room for the focused card to grow without being cut off.
                    contentPadding = PaddingValues(horizontal = GridPadding, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uiState.recent, key = { it.id }) { channel ->
                        RecentChannelCard(
                            channel = channel,
                            onClick = { onOpenRecent(channel) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
    if (uiState.favorites.isNotEmpty()) {
        fullWidthItem(key = "favourites-title") {
            Row(modifier = Modifier.animateItem(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle(stringResource(Res.string.favourites), Modifier.weight(1f))
                if (uiState.favorites.size > 1) {
                    TextButton(onClick = onReorder) { Text(stringResource(Res.string.reorder)) }
                }
            }
        }
        channelItems("favourites", uiState.favorites, uiState, onOpen, onFavoriteClick, onCommunityClick, menuFor)
    }
    if (uiState.others.isNotEmpty()) {
        fullWidthItem(key = "channels-title") {
            SectionTitle(stringResource(Res.string.channels), Modifier.animateItem())
        }
        channelItems("channels", uiState.others, uiState, onOpen, onFavoriteClick, onCommunityClick, menuFor)
    }
    if (uiState.favorites.isEmpty() && uiState.others.isEmpty()) {
        fullWidthItem(key = "empty") {
            Message(
                text = stringResource(Res.string.no_channels_found),
                showIcon = true,
                action = if (uiState.isFiltered) {
                    { OutlinedButton(onClick = onClearFilters) { Text(stringResource(Res.string.clear_filters)) } }
                } else {
                    null
                },
            )
        }
    }
}

private fun LazyGridScope.channelItems(
    key: String,
    channels: List<Channel>,
    uiState: HomeUiState,
    onOpen: (Channel) -> Unit,
    onFavoriteClick: (String) -> Unit,
    onCommunityClick: (Channel) -> Unit,
    menuFor: (Channel) -> ChannelMenu,
) {
    val isMore = uiState.tab == HomeTab.More
    items(channels, key = { "$key-${it.id}" }) { channel ->
        ChannelCard(
            channel = channel,
            action = if (isMore) CardAction.Community else CardAction.Favorite,
            isActive = if (isMore) channel.id in uiState.communityIds else channel.id in uiState.favoriteIds,
            isOffline = channel.id in uiState.offlineIds,
            onClick = { onOpen(channel) },
            onActionClick = { if (isMore) onCommunityClick(channel) else onFavoriteClick(channel.id) },
            menu = menuFor(channel),
            modifier = Modifier.animateItem(),
        )
    }
}

private fun LazyGridScope.fullWidthItem(key: String, content: @Composable LazyGridItemScope.() -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

/** Lets a horizontal row reach the screen edges instead of stopping at the grid padding. */
private fun Modifier.bleedHorizontally(amount: Dp): Modifier = layout { measurable, constraints ->
    val extra = amount.roundToPx()
    val width = constraints.maxWidth + extra * 2
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp, start = 4.dp),
    )
}

@Composable
private fun Message(
    text: String,
    showIcon: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showIcon) {
            Icon(
                painter = painterResource(Res.drawable.ic_tv),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(64.dp),
            )
        }
        Text(text = text, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
        action?.invoke()
    }
}
