package com.tvshot.launcher.feature.settings.system.network

import androidx.compose.runtime.Immutable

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
    fun securityLabel(capabilities: String?): String {
        val c = capabilities.orEmpty().uppercase()
        return when (parseSecurity(capabilities)) {
            WifiSecurity.Open -> "відкрита"
            WifiSecurity.Wep -> "WEP"
            WifiSecurity.Enterprise -> "WPA Enterprise"
            WifiSecurity.Wpa -> if ("WPA2" in c || "RSN" in c) "WPA2" else "WPA"
        }
    }

    fun signalWord(level: Int): String = when {
        level >= 3 -> "сигнал відмінний"
        level == 2 -> "сигнал добрий"
        level == 1 -> "сигнал слабкий"
        else -> "сигнал дуже слабкий"
    }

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

    fun wifiSubtitle(n: WifiNetwork): String = when {
        n.connected -> "підключено · ${n.securityText}"
        n.saved -> "збережена"
        else -> n.securityText
    }

    /** `18 мс`, `—` для невідомого. */
    fun formatLatency(ms: Long?): String = if (ms == null) "—" else "$ms мс"

    /** Найменший із вимірів; `null`, якщо жоден не вдався. */
    fun bestLatency(samples: List<Long?>): Long? = samples.filterNotNull().minOrNull()

    fun dnsText(servers: List<String>, automatic: Boolean = true): String = when {
        servers.isEmpty() -> "—"
        automatic && servers.size == 1 -> "автоматично · ${servers[0]}"
        automatic -> "автоматично · ${servers[0]} +${servers.size - 1}"
        else -> servers.joinToString(", ")
    }

    /** `00:15:18:…:7A`, як на макеті: видно виробника й останній байт. */
    fun maskMac(mac: String?): String {
        val p = mac?.split(':') ?: return "—"
        return if (p.size == 6) "${p[0]}:${p[1]}:${p[2]}:…:${p[5]}" else "—"
    }

    fun ethernetTitle(connected: Boolean) = if (connected) "Ethernet · підключено" else "Ethernet · кабель не підключено"

    /** `192.168.0.111 · 100 Мбіт/с`; без IP — підказка про кабель. */
    fun ethernetSubtitle(ip: String?, speed: String?): String =
        listOfNotNull(ip, speed).joinToString(" · ").ifEmpty { "немає адреси" }

    /** «Підключено до MyNet» чи «Підключено до Wi-Fi», якщо система не віддала SSID. */
    fun wifiStatusTitle(ssid: String?): String = if (ssid.isNullOrBlank()) "Підключено до Wi-Fi" else "Підключено до $ssid"

    /** `192.168.0.111 · сигнал добрий · 72 Мбіт/с`; пропускає невідоме. */
    fun wifiStatusSubtitle(ip: String?, level: Int?, speed: String?): String =
        listOfNotNull(ip, level?.let { signalWord(it) }, speed).joinToString(" · ").ifEmpty { "немає адреси" }
}

@Immutable
data class WifiNetwork(
    val ssid: String,
    val level: Int,
    val security: WifiSecurity,
    val securityText: String,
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
