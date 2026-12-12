package com.tvshot.launcher.feature.settings.system.network

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.SupplicantState
import android.net.wifi.WifiConfiguration
import android.net.wifi.WifiManager
import android.os.SystemClock
import com.tvshot.launcher.core.system.net.cleanSsid
import com.tvshot.launcher.core.system.net.levelFromRssi
import java.net.InetSocketAddress
import java.net.Socket

/** Вимірює зв'язок: час TCP-з'єднання з 1.1.1.1:53 (без процесу `ping`). Блокує: лише з IO. */
object PingProbe {
    private const val TIMEOUT_MS = 2000

    fun measure(attempts: Int = 3): Diagnostics {
        val samples = List(attempts) { connectOnce() }
        val best = NetworkLogic.bestLatency(samples)
        return Diagnostics(checked = true, internet = best != null, latencyMs = best)
    }

    private fun connectOnce(): Long? = try {
        Socket().use { s ->
            val start = SystemClock.elapsedRealtime()
            s.connect(InetSocketAddress(NetworkLogic.PING_HOST, 53), TIMEOUT_MS)
            SystemClock.elapsedRealtime() - start
        }
    } catch (_: Exception) {
        null
    }
}

enum class ConnectOutcome { Connected, Failed, Unavailable }

/**
 * Wi-Fi через [WifiManager]: скан, збережені мережі, підключення. `CHANGE_WIFI_STATE` — звичайний
 * дозвіл; результати скану на API 23 потребують `ACCESS_COARSE_LOCATION` (рантайм).
 * Усі виклики блокують: з IO-диспетчера.
 */
@Suppress("DEPRECATION")
@SuppressLint("MissingPermission")
class WifiController(context: Context) {
    private val app = context.applicationContext
    private val wifi = app.getSystemService(Context.WIFI_SERVICE) as WifiManager

    val hasScanPermission: Boolean
        get() = app.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    val enabled: Boolean get() = runCatching { wifi.isWifiEnabled }.getOrDefault(false)

    fun setEnabled(on: Boolean): Boolean = runCatching { wifi.setWifiEnabled(on) }.getOrDefault(false)

    fun startScan(): Boolean = runCatching { wifi.startScan() }.getOrDefault(false)

    fun connectedSsid(): String? = runCatching {
        val info = wifi.connectionInfo
        if (info?.supplicantState == SupplicantState.COMPLETED) cleanSsid(info.ssid) else null
    }.getOrNull()

    @SuppressLint("MissingPermission")
    fun networks(): List<WifiNetwork> {
        val scan: List<ScanResult> = if (hasScanPermission) runCatching { wifi.scanResults.orEmpty() }.getOrDefault(emptyList()) else emptyList()
        val saved = runCatching { wifi.configuredNetworks.orEmpty() }.getOrDefault(emptyList())
            .mapNotNull { cleanSsid(it.SSID) }.toSet()
        val entries = scan.map { NetworkLogic.ScanEntry(it.SSID, levelFromRssi(it.level) ?: 0, it.capabilities) }
        return NetworkLogic.buildWifiList(entries, saved, connectedSsid())
    }

    /**
     * Підключає [network]: збережену вмикає за id, нову додає з [password]. Чекає до [waitMs]
     * на завершення рукостискання; `Failed` здебільшого означає хибний пароль.
     */
    fun connect(network: WifiNetwork, password: String, waitMs: Long = 20_000): ConnectOutcome {
        val id = runCatching {
            val existing = wifi.configuredNetworks.orEmpty().firstOrNull { cleanSsid(it.SSID) == network.ssid }
            if (existing != null && password.isEmpty()) existing.networkId else addNetwork(network, password)
        }.getOrDefault(-1)
        if (id < 0) return ConnectOutcome.Unavailable
        if (!wifi.enableNetwork(id, true)) return ConnectOutcome.Unavailable
        wifi.reconnect()
        val deadline = SystemClock.elapsedRealtime() + waitMs
        while (SystemClock.elapsedRealtime() < deadline) {
            if (connectedSsid() == network.ssid) return ConnectOutcome.Connected
            Thread.sleep(500)
        }
        // Нова мережа з поганим паролем лишила б запис: прибираємо, щоб не плодити помилкові.
        if (password.isNotEmpty()) runCatching { wifi.removeNetwork(id); wifi.saveConfiguration() }
        return ConnectOutcome.Failed
    }

    private fun addNetwork(n: WifiNetwork, password: String): Int {
        val cfg = WifiConfiguration().apply {
            SSID = "\"${n.ssid}\""
            when (n.security) {
                WifiSecurity.Open -> allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
                WifiSecurity.Wep -> {
                    allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE)
                    allowedGroupCiphers.set(WifiConfiguration.GroupCipher.WEP40)
                    allowedGroupCiphers.set(WifiConfiguration.GroupCipher.WEP104)
                    wepKeys[0] = "\"$password\""
                    wepTxKeyIndex = 0
                }
                else -> {
                    allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK)
                    preSharedKey = "\"$password\""
                }
            }
        }
        val id = wifi.addNetwork(cfg)
        if (id >= 0) wifi.saveConfiguration()
        return id
    }
}
