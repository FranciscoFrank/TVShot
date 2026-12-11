package com.tvshot.launcher.feature.media

import android.provider.Settings

/**
 * «Безпечне вилучення» (LN-8.3). На Android 6 без системного підпису відмонтувати накопичувач
 * з коду не можна (CLAUDE.md §7), тож лаунчер пояснює це й відкриває системний екран сховища.
 */
internal object EjectHelp {
    const val TITLE = "Безпечне вилучення"

    /** Обробник дії перевіряє `resolveActivity` і має фолбек `ACTION_SETTINGS`. */
    fun settingsAction(usb: Boolean): String =
        if (usb) Settings.ACTION_INTERNAL_STORAGE_SETTINGS else Settings.ACTION_MEMORY_CARD_SETTINGS

    fun body(sourceName: String): String =
        "Лаунчер не може сам відключити «$sourceName»: Android 6 цього не дозволяє. " +
            "Відкрийте налаштування пам'яті, натисніть «Безпечно витягти» біля накопичувача " +
            "й лише тоді виймайте його."

    /** Том для вилучення: вибраний, якщо він знімний, інакше перший знімний; `null`, якщо знімних немає. */
    fun target(sources: List<MediaSource>, selectedId: String): MediaSource? =
        sources.firstOrNull { it.id == selectedId && it.removable } ?: sources.firstOrNull { it.removable }
}
