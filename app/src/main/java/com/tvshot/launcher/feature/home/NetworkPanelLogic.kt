package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.net.InterfaceDetails
import com.tvshot.launcher.core.system.net.formatSignal

/** Рядок панелі: підпис і одне чи кілька значень (кожне з нового рядка). */
@Immutable
data class NetworkRow(val label: UiText, val values: List<UiText>)

private const val NONE = "—"

private fun raw(text: String) = UiText.Raw(text)

private fun raws(items: List<String>) = items.map(::raw)

/** Заголовок секції: `ETHERNET · eth0` / `Wi-Fi · wlan0` (регістр задає `SectionLabel`). */
fun interfaceTitle(d: InterfaceDetails): UiText {
    val type = when (d.kind) {
        NetworkKind.Ethernet -> raw("Ethernet")
        NetworkKind.WiFi -> raw("Wi-Fi")
        else -> UiText.res(R.string.home_netpanel_title)
    }
    return if (d.ifaceName.isNullOrBlank()) type else UiText.res(R.string.home_netpanel_iface, type, d.ifaceName)
}

/**
 * Рядки панелі для одного підключення. IPv6, швидкість, SSID і сигнал показуються лише коли дані
 * є; решта без значення дає «—».
 */
fun networkRows(d: InterfaceDetails): List<NetworkRow> = buildList {
    val internet = UiText.res(if (d.hasInternet) R.string.home_netpanel_internet_yes else R.string.home_netpanel_internet_no)
    add(NetworkRow(UiText.res(R.string.home_netpanel_row_internet), listOf(internet)))
    if (d.kind == NetworkKind.WiFi && d.ssid != null) add(NetworkRow(raw("SSID"), listOf(raw(d.ssid))))
    if (d.kind == NetworkKind.WiFi && d.rssi != null) {
        add(NetworkRow(UiText.res(R.string.home_netpanel_row_signal), listOf(raw(formatSignal(d.rssi, d.level)))))
    }
    add(NetworkRow(raw("IPv4"), raws(d.ipv4.ifEmpty { listOf(NONE) })))
    if (d.ipv6.isNotEmpty()) add(NetworkRow(raw("IPv6"), raws(d.ipv6)))
    add(NetworkRow(raw("MAC"), listOf(raw(d.mac ?: NONE))))
    add(NetworkRow(UiText.res(R.string.home_netpanel_row_gateway), listOf(raw(d.gateway ?: NONE))))
    add(NetworkRow(raw("DNS"), raws(d.dns.ifEmpty { listOf(NONE) })))
    if (d.linkSpeed != null) add(NetworkRow(UiText.res(R.string.home_netpanel_row_speed), listOf(raw(d.linkSpeed))))
}

/** Мінімальний інтервал між читаннями даних, поки панель відкрита. */
const val NETWORK_PANEL_REFRESH_MS = 2_000L
