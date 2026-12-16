package com.tvshot.launcher.feature.media

import android.provider.Settings
import androidx.annotation.StringRes
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/**
 * «Безпечне вилучення» (LN-8.3). На Android 6 без системного підпису відмонтувати накопичувач
 * з коду не можна (CLAUDE.md §7), тож лаунчер пояснює це й відкриває системний екран сховища.
 */
internal object EjectHelp {
    // Not `const`: R8 in release builds folded the copied id to 0 and the eject dialog crashed.
    @StringRes val TITLE = R.string.media_eject_title

    /** Обробник дії перевіряє `resolveActivity` і має фолбек `ACTION_SETTINGS`. */
    fun settingsAction(usb: Boolean): String =
        if (usb) Settings.ACTION_INTERNAL_STORAGE_SETTINGS else Settings.ACTION_MEMORY_CARD_SETTINGS

    fun body(sourceName: UiText): UiText = UiText.res(R.string.media_eject_body, sourceName)

    /** Том для вилучення: вибраний, якщо він знімний, інакше перший знімний; `null`, якщо знімних немає. */
    fun target(sources: List<MediaSource>, selectedId: String): MediaSource? =
        sources.firstOrNull { it.id == selectedId && it.removable } ?: sources.firstOrNull { it.removable }
}
