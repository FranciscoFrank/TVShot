package com.tvshot.launcher.feature.settings.system.display

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Режим виводу Amlogic (`/sys/class/display/mode`): `1080p60hz`, `720p50hz`, `4k2k30hz`… */
@Immutable
data class DisplayMode(
    val id: String,
    /** Рядки розгортки: 1080, 720, 2160. */
    val lines: Int,
    val interlaced: Boolean,
    val hz: Int,
) {
    /** `1080p`, `480i`. */
    val resolution: String get() = "$lines${if (interlaced) 'i' else 'p'}"

    /** `1080p · 60 Гц`. */
    val title: UiText get() = UiText.res(R.string.system_display_mode_title, resolution, hz)
}

/** Чиста логіка сторінки «Екран» (LN-23.4): розбір sysfs, без Android. */
object DisplayLogic {
    private val REGULAR = Regex("""^(\d{3,4})([pi])(\d{2,3})hz$""")
    private val UHD = Regex("""^4k2k(\d{2})hz$""")

    /** `null` для невідомих імен (`4k2ksmpte`, `custombuilt`…). */
    fun parseMode(raw: String?): DisplayMode? {
        val id = raw?.trim()?.removeSuffix("*")?.trim()?.lowercase() ?: return null
        REGULAR.matchEntire(id)?.let { m ->
            return DisplayMode(id, m.groupValues[1].toInt(), m.groupValues[2] == "i", m.groupValues[3].toInt())
        }
        UHD.matchEntire(id)?.let { m -> return DisplayMode(id, 2160, false, m.groupValues[1].toInt()) }
        return null
    }

    /** Режими, які підтримує телевізор (`disp_cap`: по режиму на рядок, поточний із `*`). */
    fun parseCapabilities(text: String?): List<DisplayMode> =
        text.orEmpty().lineSequence().mapNotNull { parseMode(it) }.distinctBy { it.id }.toList()

    /** Режими для вибору: лише прогресивні від 720p, найвищі першими. Інші (480i, 1080i) тут зайві. */
    fun selectable(all: List<DisplayMode>): List<DisplayMode> =
        all.filter { !it.interlaced && it.lines >= 720 }
            .sortedWith(compareByDescending<DisplayMode> { it.lines }.thenByDescending { it.hz })

    /** `до 1080p60`: найвищий режим, який підтримує телевізор (прогресивний, за рядками, потім за частотою). */
    fun maxSupported(all: List<DisplayMode>): String? {
        val best = all.filter { !it.interlaced }.maxWithOrNull(compareBy<DisplayMode> { it.lines }.thenBy { it.hz })
            ?: all.maxByOrNull { it.lines } ?: return null
        return "${best.resolution}${best.hz}"
    }

    /** Назва телевізора з EDID (`Rx Product Name: SAMSUNG`); `null`, якщо рядка немає. */
    fun parseTvName(edid: String?): String? =
        edid.orEmpty().lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("Rx Product Name:", ignoreCase = true) }
            ?.substringAfter(':')?.trim()?.takeIf { it.isNotEmpty() }

    /** Чи кабель HDMI підключено до телевізора (`hpd_state`: `1`). */
    fun hotplug(text: String?): Boolean = text?.trim() == "1"

    const val CONFIRM_SECONDS = 15

    /** Що показати в діалозі підтвердження після зміни режиму. */
    fun confirmText(secondsLeft: Int): UiText = UiText.res(R.string.system_display_confirm_text, secondsLeft)
}

/** Знімок стану екрана для сторінки. */
@Immutable
data class DisplayState(
    val current: DisplayMode? = null,
    val supported: List<DisplayMode> = emptyList(),
    val tvName: String? = null,
    val connected: Boolean = true,
    val cecEnabled: Boolean? = null,
) {
    /** Є що показати про режим: sysfs прочитався. */
    val hasModeInfo: Boolean get() = current != null || supported.isNotEmpty()
}
