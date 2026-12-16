package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.net.InterfaceDetails
import com.tvshot.launcher.core.system.net.formatSignal
import com.tvshot.launcher.core.i18n.UiText

/** Рядок панелі: підпис і одне чи кілька значень (кожне з нового рядка). */
@Immutable
data class NetworkRow(val label: String, val values: List<UiText>)

private fun raw(values: List<String>): List<UiText> = values.map { UiText.Raw(it) }

private const val NONE = "—"

/** Заголовок секції: `ETHERNET · eth0` / `Wi-Fi · wlan0` (регістр задає `SectionLabel`). */
fun interfaceTitle(d: InterfaceDetails): String {
    val type = when (d.kind) {
        NetworkKind.Ethernet -> "Ethernet"
        NetworkKind.WiFi -> "Wi-Fi"
        else -> "Мережа"
    }
    return if (d.ifaceName.isNullOrBlank()) type else "$type · ${d.ifaceName}"
}

/**
 * Рядки панелі для одного підключення. IPv6, швидкість, SSID і сигнал показуються лише коли дані
 * є; решта без значення дає «—».
 */
fun networkRows(d: InterfaceDetails): List<NetworkRow> = buildList {
    add(NetworkRow("Інтернет", raw(listOf(if (d.hasInternet) "є" else "немає"))))
    if (d.kind == NetworkKind.WiFi && d.ssid != null) add(NetworkRow("SSID", raw(listOf(d.ssid))))
    if (d.kind == NetworkKind.WiFi && d.rssi != null) add(NetworkRow("Сигнал", listOf(formatSignal(d.rssi, d.level))))
    add(NetworkRow("IPv4", raw(d.ipv4.ifEmpty { listOf(NONE) })))
    if (d.ipv6.isNotEmpty()) add(NetworkRow("IPv6", raw(d.ipv6)))
    add(NetworkRow("MAC", raw(listOf(d.mac ?: NONE))))
    add(NetworkRow("Шлюз", raw(listOf(d.gateway ?: NONE))))
    add(NetworkRow("DNS", raw(d.dns.ifEmpty { listOf(NONE) })))
    if (d.linkSpeed != null) add(NetworkRow("Швидкість", listOf(d.linkSpeed)))
}

/** Мінімальний інтервал між читаннями даних, поки панель відкрита. */
const val NETWORK_PANEL_REFRESH_MS = 2_000L
