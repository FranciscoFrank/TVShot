package com.tvshot.launcher.feature.settings.system.network

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.settings.system.dotJoin

/** Захист Wi-Fi за рядком `ScanResult.capabilities`. */
enum class WifiSecurity { Open, Wep, Wpa, Enterprise }

/** Чиста логіка сторінки «Мережа» (LN-23.3): без Android, тестується на JVM. */
object NetworkLogic {
    const val PING_HOST = "1.1.1.1"

    fun parseSecurity(capabilities: String?): WifiSecurity {
        val c = capabilities.orEmpty().uppercase()
        return when {
            "EAP" in c -> WifiSecurity.Enterprise
            "WPA" in c || "PSK" in c || "SAE" in c -> WifiSecurity.Wpa
            "WEP" in c -> WifiSecurity.Wep
            else -> WifiSecurity.Open
        }
    }

    /** Коротка назва захисту для підпису: `WPA2`, `WPA`, `WEP`, `відкрита`. */
    fun securityLabel(capabilities: String?): UiText {
        val c = capabilities.orEmpty().uppercase()
        return when (parseSecurity(capabilities)) {
            WifiSecurity.Open -> UiText.res(R.string.system_network_security_open)
            WifiSecurity.Wep -> UiText.Raw("WEP")
            WifiSecurity.Enterprise -> UiText.Raw("WPA Enterprise")
            WifiSecurity.Wpa -> UiText.Raw(if ("WPA2" in c || "RSN" in c) "WPA2" else "WPA")
        }
    }

    @StringRes
    fun signalWordRes(level: Int): Int = when {
        level >= 3 -> R.string.system_network_signal_excellent
        level == 2 -> R.string.system_network_signal_good
        level == 1 -> R.string.system_network_signal_weak
        else -> R.string.system_network_signal_very_weak
    }

    fun signalWord(level: Int): UiText = UiText.res(signalWordRes(level))

    /** Мінімальна довжина пароля: WPA від 8 символів, WEP від 5, відкрита мережа без пароля. */
    fun passwordValid(security: WifiSecurity, password: String): Boolean = when (security) {
        WifiSecurity.Open -> true
        WifiSecurity.Wep -> password.length >= 5
        WifiSecurity.Wpa -> password.length in 8..63
        WifiSecurity.Enterprise -> false
    }

    /** Один запис скану до групування. */
    data class ScanEntry(val ssid: String?, val rssiLevel: Int, val capabilities: String?)

    /**
     * Зводить скан у список: без порожніх імен, одна мережа на SSID (найсильніший сигнал), перша
     * підключена, далі за рівнем сигналу й назвою.
     */
    fun buildWifiList(scan: List<ScanEntry>, savedSsids: Set<String>, connectedSsid: String?): List<WifiNetwork> =
        scan.filter { !it.ssid.isNullOrBlank() }
            .groupBy { it.ssid!! }
            .map { (ssid, entries) ->
                val best = entries.maxBy { it.rssiLevel }
                WifiNetwork(
                    ssid = ssid,
                    level = best.rssiLevel.coerceIn(0, 3),
                    security = parseSecurity(best.capabilities),
                    securityText = securityLabel(best.capabilities),
                    saved = ssid in savedSsids,
                    connected = ssid == connectedSsid,
                )
            }
            .sortedWith(compareByDescending<WifiNetwork> { it.connected }.thenByDescending { it.level }.thenBy { it.ssid.lowercase() })

    fun wifiSubtitle(n: WifiNetwork): UiText = when {
        n.connected -> UiText.res(R.string.system_network_wifi_connected_security, n.securityText)
        n.saved -> UiText.res(R.string.system_network_wifi_saved)
        else -> n.securityText
    }

    /** `18 мс`, `—` для невідомого. */
    fun formatLatency(ms: Long?): UiText = if (ms == null) UiText.Raw("—") else UiText.res(R.string.system_network_latency_ms, ms)

    /** Найменший із вимірів; `null`, якщо жоден не вдався. */
    fun bestLatency(samples: List<Long?>): Long? = samples.filterNotNull().minOrNull()

    fun dnsText(servers: List<String>, automatic: Boolean = true): UiText = when {
        servers.isEmpty() -> UiText.Raw("—")
        automatic && servers.size == 1 -> UiText.res(R.string.system_network_dns_auto, servers[0])
        automatic -> UiText.res(R.string.system_network_dns_auto_more, servers[0], servers.size - 1)
        else -> UiText.Raw(servers.joinToString(", "))
    }

    /** `00:15:18:…:7A`, як на макеті: видно виробника й останній байт. */
    fun maskMac(mac: String?): String {
        val p = mac?.split(':') ?: return "—"
        return if (p.size == 6) "${p[0]}:${p[1]}:${p[2]}:…:${p[5]}" else "—"
    }

    fun ethernetTitle(connected: Boolean): UiText =
        UiText.res(if (connected) R.string.system_network_ethernet_connected else R.string.system_network_ethernet_disconnected)

    /** `192.168.0.111 · 100 Мбіт/с`; без IP — підказка про кабель. */
    fun ethernetSubtitle(ip: String?, speed: String?): UiText =
        dotJoin(listOfNotNull(ip, speed).map { UiText.Raw(it) }).orNoAddress()

    /** «Підключено до MyNet» чи «Підключено до Wi-Fi», якщо система не віддала SSID. */
    fun wifiStatusTitle(ssid: String?): UiText =
        if (ssid.isNullOrBlank()) UiText.res(R.string.system_network_status_wifi) else UiText.res(R.string.system_network_status_wifi_named, ssid)

    /** `192.168.0.111 · сигнал добрий · 72 Мбіт/с`; пропускає невідоме. */
    fun wifiStatusSubtitle(ip: String?, level: Int?, speed: String?): UiText =
        dotJoin(listOfNotNull(ip?.let { UiText.Raw(it) }, level?.let { signalWord(it) }, speed?.let { UiText.Raw(it) })).orNoAddress()

    private fun UiText.orNoAddress(): UiText =
        if (this == UiText.Empty) UiText.res(R.string.system_network_no_address) else this
}

@Immutable
data class WifiNetwork(
    val ssid: String,
    val level: Int,
    val security: WifiSecurity,
    val securityText: UiText,
    val saved: Boolean,
    val connected: Boolean,
)

/** Результат перевірки зв'язку для картки «Діагностика». */
@Immutable
data class Diagnostics(
    val checked: Boolean = false,
    val internet: Boolean = false,
    val latencyMs: Long? = null,
)
