package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.NetworkState

/** Який значок малювати на чипі мережі. */
enum class NetworkChipIcon { Ethernet, WiFi, Off }

/**
 * Вигляд чипа мережі за станом: значок, підпис, другий рядок і ознака «з'єднання є, інтернету немає»
 * ([warn]: чип у кольорі помилки). Чисте відображення, без Android.
 */
@Immutable
data class NetworkChipSpec(
    val icon: NetworkChipIcon,
    val label: UiText,
    val secondary: UiText?,
    val warn: Boolean,
    val wifiLevel: Int?,
    val description: UiText,
)

fun networkChipSpec(state: NetworkState): NetworkChipSpec {
    val kind = state.kind
    val label = networkLabel(kind)
    val icon = when (kind) {
        NetworkKind.Ethernet -> NetworkChipIcon.Ethernet
        NetworkKind.WiFi, NetworkKind.Other -> NetworkChipIcon.WiFi
        NetworkKind.None -> NetworkChipIcon.Off
    }
    val warn = state.connectedWithoutInternet
    val secondary = if (warn) UiText.res(R.string.home_network_no_internet) else null
    val level = if (kind == NetworkKind.WiFi) state.wifiLevel else null
    val description = when {
        warn && level != null -> UiText.res(R.string.home_network_a11y_no_internet_signal, label, level)
        warn -> UiText.res(R.string.home_network_a11y_no_internet, label)
        level != null -> UiText.res(R.string.home_network_a11y_signal, label, level)
        else -> UiText.res(R.string.home_network_a11y, label)
    }
    return NetworkChipSpec(icon, label, secondary, warn, level, description)
}
