package com.jayveerraj.tv.presentation.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayveerraj.tv.app.player.PlaybackQueue
import com.jayveerraj.tv.data.channels.ChannelRepository
import com.jayveerraj.tv.domain.Channel
import kotlinx.coroutines.launch

class PlayerViewModel(
    playbackQueue: PlaybackQueue,
    private val channelRepository: ChannelRepository,
) : ViewModel() {

    private val channels = playbackQueue.channels

    private var index by mutableIntStateOf(playbackQueue.startIndex)

    var attempt by mutableIntStateOf(0)
        private set

    var state by mutableStateOf(VideoState.Loading)
        private set

    val channel: Channel? get() = channels.getOrNull(index)

    val canSwitch: Boolean get() = channels.size > 1

    fun next() = moveBy(1)

    fun previous() = moveBy(-1)

    fun retry() {
        attempt++
        state = VideoState.Loading
    }

    fun onStateChange(newState: VideoState) {
        state = newState
        val id = channel?.id ?: return
        when (newState) {
            VideoState.Playing -> viewModelScope.launch { channelRepository.setOffline(id, false) }
            VideoState.Failed -> viewModelScope.launch { channelRepository.setOffline(id, true) }
            VideoState.Loading -> Unit
        }
    }

    private fun moveBy(step: Int) {
        if (channels.isEmpty()) return
        index = (index + step).mod(channels.size)
        state = VideoState.Loading
    }
}
