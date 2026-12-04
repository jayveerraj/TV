package com.jayveerraj.tv.app.utils

import kotlinx.coroutines.flow.StateFlow

data class NetworkStatus(
    /** Connected and the connection actually reaches the internet. */
    val online: Boolean,
    /** Mobile data or another connection that may cost money. */
    val metered: Boolean,
)

interface NetworkMonitor {
    val status: StateFlow<NetworkStatus>
}
