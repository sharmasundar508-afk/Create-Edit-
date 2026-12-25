package com.example.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NetworkTransportKind(val label: String) {
    WIFI("Wi-Fi Cloud"),
    CELLULAR("5G / Mobile"),
    ETHERNET("Ethernet"),
    OTHER("Online"),
    OFFLINE("No Internet")
}

data class OnlineNetworkState(
    val isOnline: Boolean = true,
    val transport: NetworkTransportKind = NetworkTransportKind.OTHER
)

/**
 * Real-time Android ConnectivityManager monitor enforcing 100% Online Cloud mode.
 * Deduplicates capability ticks so Wi-Fi/5G signal fluctuations never trigger redundant
 * Compose root recompositions, keeping editing buttery smooth with zero lag.
 */
class OnlineNetworkMonitor(context: Context) {

    private val connectivityManager: ConnectivityManager? =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _state = MutableStateFlow(readCurrentNetworkState())
    val state: StateFlow<OnlineNetworkState> = _state.asStateFlow()

    private var callbackRegistered = false

    private fun publishIfChanged(next: OnlineNetworkState) {
        if (_state.value != next) {
            _state.value = next
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            recheckNow()
        }

        override fun onLost(network: Network) {
            recheckNow()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            publishIfChanged(mapCapabilities(networkCapabilities))
        }

        override fun onUnavailable() {
            publishIfChanged(
                OnlineNetworkState(
                    isOnline = false,
                    transport = NetworkTransportKind.OFFLINE
                )
            )
        }
    }

    fun start() {
        if (callbackRegistered) return
        val cm = connectivityManager ?: return
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, networkCallback)
            callbackRegistered = true
        }
        recheckNow()
    }

    fun stop() {
        if (!callbackRegistered) return
        runCatching {
            connectivityManager?.unregisterNetworkCallback(networkCallback)
        }
        callbackRegistered = false
    }

    fun recheckNow(): OnlineNetworkState {
        val current = readCurrentNetworkState()
        publishIfChanged(current)
        return current
    }

    private fun readCurrentNetworkState(): OnlineNetworkState {
        val cm = connectivityManager ?: return OnlineNetworkState(
            isOnline = false,
            transport = NetworkTransportKind.OFFLINE
        )
        return runCatching {
            val activeNetwork = cm.activeNetwork
            val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
            if (caps == null) {
                OnlineNetworkState(
                    isOnline = false,
                    transport = NetworkTransportKind.OFFLINE
                )
            } else {
                mapCapabilities(caps)
            }
        }.getOrElse {
            OnlineNetworkState(
                isOnline = false,
                transport = NetworkTransportKind.OFFLINE
            )
        }
    }

    private fun mapCapabilities(caps: NetworkCapabilities): OnlineNetworkState {
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val online = hasInternet && isValidated
        val transport = when {
            !online -> NetworkTransportKind.OFFLINE
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransportKind.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransportKind.CELLULAR
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransportKind.ETHERNET
            else -> NetworkTransportKind.OTHER
        }
        return OnlineNetworkState(
            isOnline = online,
            transport = transport
        )
    }
}
