package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NetworkStatus(
    val isOnline: Boolean = true,
    val connectionType: String = "Online",
    val isMetered: Boolean = false,
    val downstreamKbps: Int = 0
)

/**
 * Real-time Android ConnectivityManager monitor (API 24-37).
 * Tracks Wi-Fi / 5G-4G / Ethernet / Offline state, metered status, and bandwidth,
 * and triggers automatic reconnection callbacks so feeds & streams recover immediately.
 */
class NetworkConnectivityMonitor(context: Context) {
    private val appCtx = context.applicationContext
    private val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val _status = MutableStateFlow(readCurrentStatus())
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    @Volatile
    var onReconnected: (() -> Unit)? = null

    private var wasOffline = !_status.value.isOnline
    private var registered = false

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshAndNotify()
        }

        override fun onLost(network: Network) {
            refreshAndNotify()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            refreshAndNotify()
        }
    }

    fun start() {
        val manager = cm ?: return
        if (registered) return
        runCatching {
            val req = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            manager.registerNetworkCallback(req, callback)
            registered = true
        }
    }

    fun stop() {
        val manager = cm ?: return
        if (!registered) return
        runCatching {
            manager.unregisterNetworkCallback(callback)
            registered = false
        }
    }

    fun refreshNow(): NetworkStatus = refreshAndNotify()

    fun isOnlineNow(): Boolean = readCurrentStatus().isOnline

    private fun refreshAndNotify(): NetworkStatus {
        val fresh = readCurrentStatus()
        _status.value = fresh
        if (wasOffline && fresh.isOnline) {
            wasOffline = false
            onReconnected?.invoke()
        } else if (!fresh.isOnline) {
            wasOffline = true
        }
        return fresh
    }

    private fun readCurrentStatus(): NetworkStatus {
        val manager = cm ?: return NetworkStatus(isOnline = true, connectionType = "Unknown")
        return runCatching {
            val active = manager.activeNetwork ?: return@runCatching NetworkStatus(
                isOnline = false,
                connectionType = "Offline"
            )
            val caps = manager.getNetworkCapabilities(active) ?: return@runCatching NetworkStatus(
                isOnline = false,
                connectionType = "Offline"
            )
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val type = when {
                !hasInternet -> "Offline"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "5G / 4G"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                else -> "Online"
            }
            NetworkStatus(
                isOnline = hasInternet && (isValidated || type != "Offline"),
                connectionType = type,
                isMetered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
                downstreamKbps = caps.linkDownstreamBandwidthKbps.coerceAtLeast(0)
            )
        }.getOrDefault(NetworkStatus(isOnline = true, connectionType = "Online"))
    }
}
