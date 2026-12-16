package com.tvshot.launcher.feature.media

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/**
 * Мережеві джерела, перший етап LN-9.1: власного клієнта DLNA/SMB ще немає, тож блок «Мережа»
 * відкриває системний Медіацентр (`com.droidlogic.mediacenter`, вміє DLNA), якщо він є.
 */
internal object NetworkSources {
    const val MEDIA_CENTER = "com.droidlogic.mediacenter"
    private const val APP_PREFIX = "app:"

    fun list(installed: Set<String>): List<NetworkSource> = buildList {
        if (MEDIA_CENTER in installed) add(NetworkSource(APP_PREFIX + MEDIA_CENTER, UiText.res(R.string.media_network_media_center), "DLNA"))
    }

    /** Пакет застосунку, який відкриває джерело, або `null`, якщо це не застосунок. */
    fun packageOf(id: String): String? = if (id.startsWith(APP_PREFIX)) id.removePrefix(APP_PREFIX) else null

    /** Підпис блоку: лише протоколи, які справді є (без обіцянки SMB). */
    fun protocols(sources: List<NetworkSource>): String = sources.map { it.protocol }.distinct().joinToString(" · ")
}
