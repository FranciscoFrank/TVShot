package com.tvshot.launcher.core.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiManager
import com.tvshot.launcher.core.system.net.levelFromRssi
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

/** Одна активна мережа: тип і чи система підтвердила вихід в інтернет (`NET_CAPABILITY_VALIDATED`). */
data class NetSample(val kind: NetworkKind, val validated: Boolean)

/**
 * Стан для чипа й банера: [kind] тип обраної мережі, [hasInternet] є хоч одна підтверджена мережа,
 * [wifiLevel] рівень сигналу Wi-Fi 0..3 (`null`, якщо невідомий або це не Wi-Fi).
 */
data class NetworkState(
    val kind: NetworkKind = NetworkKind.None,
    val hasInternet: Boolean = false,
    val wifiLevel: Int? = null,
) {
    /** Підключені, але інтернет не підтверджено. */
    val connectedWithoutInternet: Boolean get() = kind != NetworkKind.None && !hasInternet
}

/**
 * Зводить активні мережі в один стан. Підтверджені мережі мають перевагу (Ethernet без інтернету
 * не затуляє робочий Wi-Fi); якщо підтверджених немає, тип береться з усіх.
 */
fun summarizeNetworks(samples: Collection<NetSample>, wifiLevel: Int? = null): NetworkState {
    if (samples.isEmpty()) return NetworkState()
    val validated = samples.filter { it.validated }
    val kind = pickNetworkKind((validated.ifEmpty { samples.toList() }).map { it.kind })
    return NetworkState(kind, validated.isNotEmpty(), if (kind == NetworkKind.WiFi) wifiLevel else null)
}

/**
 * Стан мережі через `registerNetworkCallback(NetworkRequest)` (API 23; `registerDefaultNetworkCallback`
 * з'явився лише в API 24). Зареєстрований лише між [start] і [stop]; рівень Wi-Fi оновлює
 * `RSSI_CHANGED_ACTION` лише на цей час.
 */
class NetworkMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val _state = MutableStateFlow(NetworkState())
    val state: StateFlow<NetworkState> = _state.asStateFlow()

    private val active = HashMap<Network, NetSample>()
    private var callback: ConnectivityManager.NetworkCallback? = null
    private var rssiReceiver: BroadcastReceiver? = null

    private fun update(network: Network, caps: NetworkCapabilities) {
        val kind = networkKindOf(
            ethernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET),
            wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
        )
        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        synchronized(active) { active[network] = NetSample(kind, validated) }
        publish()
    }

    private fun publish() {
        val samples = synchronized(active) { active.values.toList() }
        _state.value = summarizeNetworks(samples, currentWifiLevel())
    }

    private fun currentWifiLevel(): Int? = try {
        levelFromRssi(wifi.connectionInfo?.rssi)
    } catch (_: SecurityException) {
        null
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
            return
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = publish()
        }
        appContext.registerReceiver(receiver, IntentFilter(WifiManager.RSSI_CHANGED_ACTION))
        rssiReceiver = receiver
    }

    fun stop() {
        callback?.let { try { cm.unregisterNetworkCallback(it) } catch (_: IllegalArgumentException) { } }
        callback = null
        rssiReceiver?.let { try { appContext.unregisterReceiver(it) } catch (_: IllegalArgumentException) { } }
        rssiReceiver = null
        synchronized(active) { active.clear() }
        _state.value = NetworkState()
    }
}
