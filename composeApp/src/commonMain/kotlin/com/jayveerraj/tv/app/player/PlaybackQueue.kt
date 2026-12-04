package com.jayveerraj.tv.app.player

import com.jayveerraj.tv.domain.Channel

/** The channel list the player was opened from, so it can switch to the previous or next channel. */
class PlaybackQueue {
    var channels: List<Channel> = emptyList()
        private set
    var startIndex: Int = 0
        private set

    fun set(channels: List<Channel>, selected: Channel) {
        this.channels = channels
        startIndex = channels.indexOfFirst { it.id == selected.id }.coerceAtLeast(0)
    }
}
