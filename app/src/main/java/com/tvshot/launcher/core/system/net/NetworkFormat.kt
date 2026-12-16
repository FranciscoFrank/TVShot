package com.tvshot.launcher.core.system.net

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Чисті функції форматування мережевих даних (без Android, тестуються на JVM). */

private const val RSSI_MIN = -100
private const val RSSI_MAX = -55
private const val RSSI_INVALID = -127

/** Скільки рівнів сигналу показуємо (0..[WIFI_MAX_LEVEL]). */
const val WIFI_MAX_LEVEL = 3

/** Рівень сигналу 0..[WIFI_MAX_LEVEL] за RSSI (та сама шкала, що в `WifiManager.calculateSignalLevel`). */
fun levelFromRssi(rssi: Int?): Int? {
    if (rssi == null || rssi == RSSI_INVALID || rssi > 0) return null
    return when {
        rssi <= RSSI_MIN -> 0
        rssi >= RSSI_MAX -> WIFI_MAX_LEVEL
        else -> (rssi - RSSI_MIN) * WIFI_MAX_LEVEL / (RSSI_MAX - RSSI_MIN)
    }
}

/** `-58 dBm · 3 з 3`; без рівня лише dBm. */
fun formatSignal(rssi: Int, level: Int?): UiText =
    if (level == null) UiText.res(R.string.core_signal_dbm, rssi) else UiText.res(R.string.core_signal_dbm_level, rssi, level, WIFI_MAX_LEVEL)

/** MAC з байтів: `AA:BB:CC:DD:EE:FF`. `null` для порожнього, нульового й «замаскованого» значення. */
fun formatMac(bytes: ByteArray?): String? {
    if (bytes == null || bytes.size != 6) return null
    return normalizeMac(bytes.joinToString(":") { "%02X".format(it.toInt() and 0xFF) })
}

/** Приводить текст MAC (`aa-bb-…`, `aa:bb:…`) до `AA:BB:…`; `null`, якщо це не валідна адреса. */
fun normalizeMac(raw: String?): String? {
    val parts = raw?.trim()?.uppercase()?.split(':', '-') ?: return null
    if (parts.size != 6 || parts.any { it.length != 2 || !it.all { ch -> ch in "0123456789ABCDEF" } }) return null
    val mac = parts.joinToString(":")
    // API 23 віддає 02:00:00:00:00:00 замість справжнього MAC у WifiInfo.
    return if (mac == "00:00:00:00:00:00" || mac == "02:00:00:00:00:00") null else mac
}

/** SSID без лапок; `null` для порожнього й `<unknown ssid>`. */
fun cleanSsid(raw: String?): String? {
    val s = raw?.trim()?.removeSurrounding("\"")?.trim() ?: return null
    return if (s.isEmpty() || s.equals("<unknown ssid>", ignoreCase = true) || s == "0x") null else s
}

/** `1000 Мбіт/с`; `null`, якщо швидкість невідома. */
fun formatSpeed(mbps: Int?): UiText? = if (mbps == null || mbps <= 0) null else UiText.res(R.string.core_speed_mbps, mbps)

/** IPv4 і IPv6 окремо. */
data class AddressLists(val v4: List<String>, val v6: List<String>)

/**
 * Розкладає адреси: IPv4 першими (у вхідному порядку), потім IPv6: глобальні перед
 * link-local (`fe80::`), без зони (`%wlan0`) і дублікатів.
 */
fun orderAddresses(raw: List<String>): AddressLists {
    val cleaned = raw.map { it.substringBefore('%').trim() }.filter { it.isNotEmpty() }.distinct()
    val v4 = cleaned.filter { ':' !in it }
    val v6 = cleaned.filter { ':' in it }.sortedBy { if (it.startsWith("fe80", ignoreCase = true)) 1 else 0 }
    return AddressLists(v4, v6)
}

/** Типовий шлюз: IPv4 має перевагу над IPv6; `null`, якщо шлюзів немає. */
fun pickGateway(candidates: List<String>): String? {
    val cleaned = candidates.map { it.substringBefore('%').trim() }.filter { it.isNotEmpty() && it != "0.0.0.0" && it != "::" }
    return cleaned.firstOrNull { ':' !in it } ?: cleaned.firstOrNull()
}
