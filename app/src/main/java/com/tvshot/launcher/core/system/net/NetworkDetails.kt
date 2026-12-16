package com.tvshot.launcher.core.system.net

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.system.NetworkKind
import java.io.File
import java.net.NetworkInterface
import com.tvshot.launcher.core.i18n.UiText

/** Дані одного підключення (Ethernet або Wi-Fi) для панелі «Розширеного» режиму. */
@Immutable
data class InterfaceDetails(
    val kind: NetworkKind,
    /** Системне ім'я інтерфейсу (`eth0`, `wlan0`). */
    val ifaceName: String?,
    val ipv4: List<String>,
    val ipv6: List<String>,
    val mac: String?,
    val gateway: String?,
    val dns: List<String>,
    /** Готовий рядок швидкості лінку або `null`. */
    val linkSpeed: UiText?,
    val hasInternet: Boolean,
    /** Лише Wi-Fi. */
    val ssid: String? = null,
    val rssi: Int? = null,
    val level: Int? = null,
)

/**
 * Читає підключення через `ConnectivityManager.getLinkProperties` (API 21+). MAC береться з
 * `NetworkInterface`, потім із `/sys/class/net/<iface>/address`, бо на API 23 `WifiInfo` віддає
 * `02:00:00:00:00:00`. Блокує (читає файли): викликати з IO-диспетчера й лише поки панель відкрита.
 */
class NetworkDetailsReader(context: Context) {
    private val appContext = context.applicationContext
    private val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    @Suppress("DEPRECATION")
    fun read(): List<InterfaceDetails> {
        val result = ArrayList<InterfaceDetails>()
        val networks = try { cm.allNetworks } catch (_: SecurityException) { return emptyList() }
        for (network in networks) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) continue
            val kind = when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.Ethernet
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WiFi
                else -> continue
            }
            val lp = cm.getLinkProperties(network) ?: continue
            val iface = lp.interfaceName
            val addresses = orderAddresses(lp.linkAddresses.mapNotNull { it.address.hostAddress })
            val gateways = lp.routes.filter { it.isDefaultRoute }.mapNotNull { it.gateway?.hostAddress }
            var details = InterfaceDetails(
                kind = kind,
                ifaceName = iface,
                ipv4 = addresses.v4,
                ipv6 = addresses.v6,
                mac = readMac(iface),
                gateway = pickGateway(gateways),
                dns = lp.dnsServers.mapNotNull { it.hostAddress?.substringBefore('%') }.distinct(),
                linkSpeed = null,
                hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            )
            details = when (kind) {
                NetworkKind.WiFi -> withWifi(details)
                else -> details.copy(linkSpeed = formatSpeed(readSysfsInt(iface, "speed")))
            }
            result += details
        }
        // Ethernet над Wi-Fi: так само, як у чипі.
        return result.sortedBy { if (it.kind == NetworkKind.Ethernet) 0 else 1 }
    }

    @SuppressLint("HardwareIds")
    private fun withWifi(base: InterfaceDetails): InterfaceDetails = try {
        val info = wifi.connectionInfo
        val rssi = info?.rssi?.takeIf { levelFromRssi(it) != null }
        base.copy(
            ssid = cleanSsid(info?.ssid),
            rssi = rssi,
            level = levelFromRssi(rssi),
            linkSpeed = formatSpeed(info?.linkSpeed),
        )
    } catch (_: SecurityException) {
        base
    }

    private fun readMac(iface: String?): String? {
        if (iface == null) return null
        val viaInterface = try {
            formatMac(NetworkInterface.getByName(iface)?.hardwareAddress)
        } catch (_: Exception) {
            null
        }
        return viaInterface ?: normalizeMac(readSysfs(iface, "address"))
    }

    private fun readSysfsInt(iface: String?, name: String): Int? = readSysfs(iface, name)?.trim()?.toIntOrNull()

    private fun readSysfs(iface: String?, name: String): String? {
        if (iface == null || '/' in iface) return null
        return try {
            File("/sys/class/net/$iface/$name").readText()
        } catch (_: Exception) {
            // Файлу немає чи лінк опущений (speed тоді дає EINVAL).
            null
        }
    }
}
