package com.jayveerraj.tv.presentation.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayveerraj.tv.data.channels.ChannelRepository
import com.jayveerraj.tv.domain.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(
    private val channelRepository: ChannelRepository,
) : ViewModel() {

    /** Null until loaded. */
    val favorites: StateFlow<List<Channel>?> = channelRepository.library
        .map { library ->
            library.sortFavorites(
                (library.official + library.community).filter { it.id in library.favoriteIds }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun save(channels: List<Channel>) {
        viewModelScope.launch { channelRepository.setFavoriteOrder(channels.map { it.id }) }
    }
}
