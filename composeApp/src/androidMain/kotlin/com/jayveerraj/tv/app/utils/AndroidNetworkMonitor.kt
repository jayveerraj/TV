package com.jayveerraj.tv.app.utils

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Uses ACCESS_NETWORK_STATE only to know whether there is internet and whether it is mobile data. */
class AndroidNetworkMonitor(context: Context) : NetworkMonitor {
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    private val _status = MutableStateFlow(
        connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork).toStatus()
    )
    override val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    init {
        connectivityManager.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                _status.value = capabilities.toStatus()
            }

            override fun onLost(network: Network) {
                _status.value = NetworkStatus(online = false, metered = _status.value.metered)
            }
        })
    }

    private fun NetworkCapabilities?.toStatus() = NetworkStatus(
        online = this != null &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
        metered = this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) != true,
    )
}
