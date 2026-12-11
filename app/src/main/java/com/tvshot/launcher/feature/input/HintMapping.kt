package com.tvshot.launcher.feature.input

import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.HintKind
import com.tvshot.launcher.core.design.KeyHint

/**
 * Які підказки показати внизу (LN-4.1/4.2, LN-19.4): за типом елемента у фокусі й режимом вводу.
 * Чиста логіка без UI.
 */
object HintMapping {
    private val back = KeyHint("Back", "назад")

    fun hints(kind: HintKind, mode: InputMode): List<KeyHint> = when (mode) {
        InputMode.Remote -> remote(kind)
        InputMode.Mouse -> mouse(kind)
        InputMode.Keyboard -> keyboard(kind)
    }

    private fun remote(kind: HintKind): List<KeyHint> = when (kind) {
        HintKind.Tile, HintKind.AppGrid -> listOf(
            KeyHint("OK", if (kind == HintKind.AppGrid) "запустити" else "відкрити"),
            KeyHint("OK утрим.", "дії"),
            KeyHint("☰", "меню"),
        )
        HintKind.Toggle -> listOf(KeyHint("OK", "перемкнути"), back)
        HintKind.Choice -> listOf(KeyHint("◀ ▶", "вибір"), KeyHint("OK", "застосувати"), back)
        HintKind.MediaCard -> listOf(KeyHint("OK", "відкрити"), back)
        HintKind.Player -> listOf(KeyHint("◀ ▶", "кнопки"), KeyHint("OK", "натиснути"), KeyHint("Back", "закрити"))
        HintKind.TextField -> listOf(KeyHint("OK", "ввести"), back)
        HintKind.SettingsRow, HintKind.Generic -> listOf(KeyHint("OK", "вибрати"), back)
    }

    private fun mouse(kind: HintKind): List<KeyHint> = when (kind) {
        HintKind.Tile, HintKind.AppGrid -> listOf(
            KeyHint("ЛКМ", "відкрити"),
            KeyHint("ПКМ", "меню дій"),
            KeyHint("⇕", "гортати"),
        )
        HintKind.Toggle -> listOf(KeyHint("ЛКМ", "перемкнути"))
        HintKind.TextField -> listOf(KeyHint("ЛКМ", "ввести"))
        HintKind.Player -> listOf(KeyHint("ЛКМ", "натиснути"))
        HintKind.MediaCard -> listOf(KeyHint("ЛКМ", "відкрити"), KeyHint("⇕", "гортати"))
        HintKind.Choice, HintKind.SettingsRow, HintKind.Generic -> listOf(KeyHint("ЛКМ", "вибрати"))
    }

    private fun keyboard(kind: HintKind): List<KeyHint> {
        val nav = KeyHint("← ↑ → ↓", "навігація")
        val esc = KeyHint("Esc", "назад")
        return when (kind) {
            HintKind.Tile, HintKind.AppGrid -> listOf(nav, KeyHint("Enter", "відкрити"), KeyHint("Enter утрим.", "дії"), esc)
            HintKind.Toggle -> listOf(nav, KeyHint("Enter", "перемкнути"), esc)
            HintKind.TextField -> listOf(KeyHint("Друк", "вводить текст"), KeyHint("Enter", "готово"), esc)
            HintKind.Player -> listOf(nav, KeyHint("Enter", "натиснути"), KeyHint("Esc", "закрити"))
            HintKind.MediaCard -> listOf(nav, KeyHint("Enter", "відкрити"), esc)
            HintKind.Choice -> listOf(KeyHint("← →", "вибір"), KeyHint("Enter", "застосувати"), esc)
            HintKind.SettingsRow, HintKind.Generic -> listOf(nav, KeyHint("Enter", "вибрати"), esc)
        }
    }

    /**
     * Підказки, які екран задав сам мовою пульта («OK», «Back»), у назви клавіш режиму [mode].
     * Для миші підказки «Back» зникають (кнопки «назад» немає), «OK» стає «ЛКМ».
     */
    fun adapt(hints: List<KeyHint>, mode: InputMode): List<KeyHint> = when (mode) {
        InputMode.Remote -> hints
        InputMode.Keyboard -> hints.map {
            when (it.key) {
                "OK" -> it.copy(key = "Enter")
                "Back" -> it.copy(key = "Esc")
                else -> it
            }
        }
        InputMode.Mouse -> hints.mapNotNull {
            when (it.key) {
                "OK" -> it.copy(key = "ЛКМ")
                "Back" -> null
                else -> it
            }
        }
    }

    /**
     * На кореневому екрані (Home) Back нічого не робить: це HOME (CLAUDE.md §5), тож підказку
     * «назад» прибираємо. Підказки, які задав сам екран (меню, панель), не чіпаємо: там Back закриває.
     */
    fun withoutBack(hints: List<KeyHint>): List<KeyHint> = hints.filterNot { it.key == "Back" || it.key == "Esc" }

    /** Чи показувати панель: у «Простому» режимі завжди, у «Розширеному» за налаштуванням (LN-4.3). */
    fun visible(uiMode: UiMode, showHintsSetting: Boolean): Boolean =
        uiMode == UiMode.Simple || showHintsSetting
}
