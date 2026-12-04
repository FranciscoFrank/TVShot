package com.tvshot.launcher.core.system

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NetworkKind { Ethernet, WiFi, Other, None }

/** Вибір типу для чипа з набору активних мереж: Ethernet важливіший за Wi-Fi, далі інше. */
fun pickNetworkKind(active: Collection<NetworkKind>): NetworkKind = when {
    NetworkKind.Ethernet in active -> NetworkKind.Ethernet
    NetworkKind.WiFi in active -> NetworkKind.WiFi
    NetworkKind.Other in active -> NetworkKind.Other
    else -> NetworkKind.None
}

fun networkKindOf(ethernet: Boolean, wifi: Boolean): NetworkKind = when {
    ethernet -> NetworkKind.Ethernet
    wifi -> NetworkKind.WiFi
    else -> NetworkKind.Other
}

/**
 * Тип мережі через `registerNetworkCallback(NetworkRequest)` (API 23; `registerDefaultNetworkCallback`
 * з'явився лише в API 24). Зареєстрований лише між [start] і [stop].
 */
class NetworkMonitor(context: Context) {
    private val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val _kind = MutableStateFlow(NetworkKind.None)
    val kind: StateFlow<NetworkKind> = _kind.asStateFlow()

    private val active = HashMap<Network, NetworkKind>()
    private var callback: ConnectivityManager.NetworkCallback? = null

    private fun update(network: Network, caps: NetworkCapabilities) {
        val kind = networkKindOf(
            ethernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
        )
        synchronized(active) { active[network] = kind }
        publish()
    }

    private fun publish() {
        _kind.value = synchronized(active) { pickNetworkKind(active.values) }
    }

    /** З головного потоку. */
    fun start() {
        if (callback != null) return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                // На Android 6 onCapabilitiesChanged при реєстрації може не прийти: питаємо самі.
                cm.getNetworkCapabilities(network)?.let { update(network, it) }
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                update(network, caps)
            }

            override fun onLost(network: Network) {
                synchronized(active) { active.remove(network) }
                publish()
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm.registerNetworkCallback(request, cb)
            callback = cb
        } catch (_: SecurityException) {
            // Немає ACCESS_NETWORK_STATE: лишаємо «Немає мережі».
        }
    }

    fun stop() {
        callback?.let { try { cm.unregisterNetworkCallback(it) } catch (_: IllegalArgumentException) { } }
        callback = null
        synchronized(active) { active.clear() }
        _kind.value = NetworkKind.None
    }
}
