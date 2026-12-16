package com.tvshot.launcher.feature.input

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.HintKind
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString

/** Підказка «клавіша — дія» до перекладу: [KeyHint] зі строками збирається в [toKeyHints] на екрані. */
@Immutable
data class HintSpec(val key: UiText, val label: UiText)

/** Підказки в тексті для [KeyHintsBar][com.tvshot.launcher.core.design.KeyHintsBar]; читає ресурси мови системи. */
@Composable
fun List<HintSpec>.toKeyHints(): List<KeyHint> = map { KeyHint(it.key.asString(), it.label.asString()) }

private fun hint(key: String, @StringRes label: Int) = HintSpec(UiText.Raw(key), UiText.res(label))

private fun hint(@StringRes key: Int, @StringRes label: Int) = HintSpec(UiText.res(key), UiText.res(label))

/**
 * Які підказки показати внизу (LN-4.1/4.2, LN-19.4): за типом елемента у фокусі й режимом вводу.
 * Чиста логіка без UI.
 */
object HintMapping {
    private const val OK = "OK"
    private const val BACK = "Back"
    private const val ESC = "Esc"
    private const val ENTER = "Enter"

    private val back = hint(BACK, R.string.input_hint_back)

    fun hints(kind: HintKind, mode: InputMode): List<HintSpec> = when (mode) {
        InputMode.Remote -> remote(kind)
        InputMode.Mouse -> mouse(kind)
        InputMode.Keyboard -> keyboard(kind)
    }

    private fun remote(kind: HintKind): List<HintSpec> = when (kind) {
        HintKind.Tile, HintKind.AppGrid -> listOf(
            hint(OK, if (kind == HintKind.AppGrid) R.string.input_hint_launch else R.string.input_hint_open),
            hint(R.string.input_key_ok_hold, R.string.input_hint_actions),
            hint("☰", R.string.input_hint_menu),
        )
        HintKind.Toggle -> listOf(hint(OK, R.string.input_hint_toggle), back)
        HintKind.Choice -> listOf(hint("◀ ▶", R.string.input_hint_choose), hint(OK, R.string.input_hint_apply), back)
        HintKind.MediaCard -> listOf(hint(OK, R.string.input_hint_open), back)
        HintKind.Player -> listOf(
            hint("◀ ▶", R.string.input_hint_buttons),
            hint(OK, R.string.input_hint_press),
            hint(BACK, R.string.input_hint_close),
        )
        HintKind.TextField -> listOf(hint(OK, R.string.input_hint_enter_text), back)
        HintKind.SettingsRow, HintKind.Generic -> listOf(hint(OK, R.string.input_hint_select), back)
    }

    private fun mouse(kind: HintKind): List<HintSpec> = when (kind) {
        HintKind.Tile, HintKind.AppGrid -> listOf(
            hint(R.string.input_key_mouse_left, R.string.input_hint_open),
            hint(R.string.input_key_mouse_right, R.string.input_hint_action_menu),
            hint("⇕", R.string.input_hint_scroll),
        )
        HintKind.Toggle -> listOf(hint(R.string.input_key_mouse_left, R.string.input_hint_toggle))
        HintKind.TextField -> listOf(hint(R.string.input_key_mouse_left, R.string.input_hint_enter_text))
        HintKind.Player -> listOf(hint(R.string.input_key_mouse_left, R.string.input_hint_press))
        HintKind.MediaCard -> listOf(
            hint(R.string.input_key_mouse_left, R.string.input_hint_open),
            hint("⇕", R.string.input_hint_scroll),
        )
        HintKind.Choice, HintKind.SettingsRow, HintKind.Generic ->
            listOf(hint(R.string.input_key_mouse_left, R.string.input_hint_select))
    }

    private fun keyboard(kind: HintKind): List<HintSpec> {
        val nav = hint("← ↑ → ↓", R.string.input_hint_navigate)
        val esc = hint(ESC, R.string.input_hint_back)
        return when (kind) {
            HintKind.Tile, HintKind.AppGrid -> listOf(
                nav,
                hint(ENTER, R.string.input_hint_open),
                hint(R.string.input_key_enter_hold, R.string.input_hint_actions),
                esc,
            )
            HintKind.Toggle -> listOf(nav, hint(ENTER, R.string.input_hint_toggle), esc)
            HintKind.TextField -> listOf(
                hint(R.string.input_key_type, R.string.input_hint_types_text),
                hint(ENTER, R.string.input_hint_done),
                esc,
            )
            HintKind.Player -> listOf(nav, hint(ENTER, R.string.input_hint_press), hint(ESC, R.string.input_hint_close))
            HintKind.MediaCard -> listOf(nav, hint(ENTER, R.string.input_hint_open), esc)
            HintKind.Choice -> listOf(
                hint("← →", R.string.input_hint_choose),
                hint(ENTER, R.string.input_hint_apply),
                esc,
            )
            HintKind.SettingsRow, HintKind.Generic -> listOf(nav, hint(ENTER, R.string.input_hint_select), esc)
        }
    }

    /**
     * Підказки, які екран задав сам мовою пульта («OK», «Back»), у назви клавіш режиму [mode].
     * Для миші підказки «Back» зникають (кнопки «назад» немає), «OK» стає «ЛКМ».
     */
    fun adapt(hints: List<KeyHint>, mode: InputMode): List<HintSpec> = when (mode) {
        InputMode.Remote -> hints.map(::raw)
        InputMode.Keyboard -> hints.map {
            when (it.key) {
                OK -> HintSpec(UiText.Raw(ENTER), UiText.Raw(it.label))
                BACK -> HintSpec(UiText.Raw(ESC), UiText.Raw(it.label))
                else -> raw(it)
            }
        }
        InputMode.Mouse -> hints.mapNotNull {
            when (it.key) {
                OK -> HintSpec(UiText.res(R.string.input_key_mouse_left), UiText.Raw(it.label))
                BACK -> null
                else -> raw(it)
            }
        }
    }

    /** Підказка екрана вже розв'язана в його мові: показується як є. */
    private fun raw(h: KeyHint) = HintSpec(UiText.Raw(h.key), UiText.Raw(h.label))

    /**
     * На кореневому екрані (Home) Back нічого не робить: це HOME (CLAUDE.md §5), тож підказку
     * «назад» прибираємо. Підказки, які задав сам екран (меню, панель), не чіпаємо: там Back закриває.
     */
    fun withoutBack(hints: List<HintSpec>): List<HintSpec> =
        hints.filterNot { it.key == UiText.Raw(BACK) || it.key == UiText.Raw(ESC) }

    /** Чи показувати панель: у «Простому» режимі завжди, у «Розширеному» за налаштуванням (LN-4.3). */
    fun visible(uiMode: UiMode, showHintsSetting: Boolean): Boolean =
        uiMode == UiMode.Simple || showHintsSetting
}
