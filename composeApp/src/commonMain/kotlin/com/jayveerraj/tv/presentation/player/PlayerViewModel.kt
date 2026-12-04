package com.jayveerraj.tv.presentation.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jayveerraj.tv.app.player.PlaybackQueue
import com.jayveerraj.tv.app.utils.AppPreferences
import com.jayveerraj.tv.app.utils.NetworkMonitor
import com.jayveerraj.tv.data.channels.ChannelRepository
import com.jayveerraj.tv.domain.Channel
import kotlinx.coroutines.launch

class PlayerViewModel(
    playbackQueue: PlaybackQueue,
    private val channelRepository: ChannelRepository,
    private val appPreferences: AppPreferences,
    private val networkMonitor: NetworkMonitor,
) : ViewModel() {

    private val channels = playbackQueue.channels

    private var index by mutableIntStateOf(playbackQueue.startIndex)

    var attempt by mutableIntStateOf(0)
        private set

    var state by mutableStateOf(VideoState.Loading)
        private set

    /** The last failure happened without internet, so the channel itself may be fine. */
    var noInternet by mutableStateOf(false)
        private set

    var audioTracks by mutableStateOf<List<AudioTrack>>(emptyList())
        private set

    var playing by mutableStateOf(true)
        private set

    var resize by mutableStateOf(VideoResize.Fit)
        private set

    private var audioTrackId by mutableStateOf<String?>(null)
    private var dataSaver by mutableStateOf(true)
    private var metered by mutableStateOf(networkMonitor.status.value.metered)
    private var recordedChannelId: String? = null

    val channel: Channel? get() = channels.getOrNull(index)

    val canSwitch: Boolean get() = channels.size > 1

    val options: VideoOptions
        get() = VideoOptions(
            playing = playing,
            resize = resize,
            audioTrackId = audioTrackId,
            limitQuality = dataSaver && metered,
        )

    init {
        viewModelScope.launch { appPreferences.resize.collect { resize = it } }
        viewModelScope.launch { appPreferences.dataSaver.collect { dataSaver = it } }
        viewModelScope.launch {
            networkMonitor.status.collect { status ->
                metered = status.metered
                // Reconnect by itself when the internet comes back.
                if (status.online && state == VideoState.Failed && noInternet) retry()
            }
        }
    }

    fun next() = moveBy(1)

    fun previous() = moveBy(-1)

    fun retry() {
        attempt++
        playing = true
        noInternet = false
        state = VideoState.Loading
    }

    fun togglePlaying() {
        playing = !playing
    }

    fun onPlayingChange(isPlaying: Boolean) {
        playing = isPlaying
    }

    fun cycleResize() {
        val next = VideoResize.entries[(resize.ordinal + 1) % VideoResize.entries.size]
        resize = next
        viewModelScope.launch { appPreferences.setResize(next) }
    }

    fun onAudioTracksChange(tracks: List<AudioTrack>) {
        audioTracks = tracks
    }

    fun selectAudioTrack(id: String) {
        audioTrackId = id
    }

    fun onStateChange(newState: VideoState) {
        state = newState
        val current = channel ?: return
        when (newState) {
            VideoState.Playing -> {
                noInternet = false
                if (recordedChannelId != current.id) {
                    recordedChannelId = current.id
                    viewModelScope.launch {
                        channelRepository.setOffline(current.id, false)
                        channelRepository.addRecent(current)
                    }
                }
            }

            VideoState.Failed -> {
                // Without internet every channel fails, so don't blame this one.
                val online = networkMonitor.status.value.online
                noInternet = !online
                if (online) viewModelScope.launch { channelRepository.setOffline(current.id, true) }
            }

            VideoState.Loading -> Unit
        }
    }

    private fun moveBy(step: Int) {
        if (channels.isEmpty()) return
        index = (index + step).mod(channels.size)
        recordedChannelId = null
        playing = true
        noInternet = false
        audioTrackId = null
        audioTracks = emptyList()
        state = VideoState.Loading
    }
}
