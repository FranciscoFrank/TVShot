package com.tvshot.launcher.feature.input

import android.view.KeyEvent

/** Роль клавіші для вгадування, хто її натиснув: пульт чи USB-клавіатура (LN-19.6). */
enum class KeyClass {
    /** `DPAD_CENTER`: OK пульта. Клавіатура видає Enter, а не цей код. */
    Ok,

    /** Esc: є лише на клавіатурі. */
    Esc,

    /** Enter / NumPad Enter. */
    Enter,

    /** Літера чи пробіл без Ctrl/Alt/Meta: так друкує лише клавіатура. */
    Typing,

    /** Стрілки, Back, Menu тощо: однакові на пульті й на клавіатурі. */
    Other,
}

/**
 * Клас клавіші. Цифри й розділові знаки навмисно не `Typing`: у частини пультів вони є, і
 * не мають перемикати режим. У полі вводу вони все одно друкуються.
 */
fun classifyKey(keyCode: Int, unicodeChar: Int, ctrl: Boolean, alt: Boolean, meta: Boolean): KeyClass = when {
    keyCode == KeyEvent.KEYCODE_DPAD_CENTER -> KeyClass.Ok
    keyCode == KeyEvent.KEYCODE_ESCAPE -> KeyClass.Esc
    keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER -> KeyClass.Enter
    (keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z || keyCode == KeyEvent.KEYCODE_SPACE) &&
        unicodeChar >= 0x20 && !ctrl && !alt && !meta -> KeyClass.Typing
    else -> KeyClass.Other
}

private fun Int.has(mask: Int): Boolean = this and mask == mask

/**
 * Режим після натискання клавіші. І пульт `aml_keypad`, і USB-клавіатура мають джерело
 * `KEYBOARD | DPAD`, а пульт ще й «алфавітний», тож за джерелом їх не відрізнити (LN-19.6):
 * - OK пульта (`DPAD_CENTER`) повертає пульт;
 * - друк, Esc чи Enter означають клавіатуру (якщо пристрій алфавітний);
 * - стрілки й Back режим не міняють, лише виводять із режиму миші в [lastKeyMode], тобто
 *   туди, де користувач був до миші;
 * - пристрій без алфавітної клавіатури це завжди пульт.
 */
fun reduceKeyMode(
    current: InputMode,
    lastKeyMode: InputMode,
    source: Int,
    isAlphabeticKeyboard: Boolean,
    key: KeyClass,
): InputMode = when {
    source.has(InputSources.MOUSE) -> current
    !source.has(InputSources.KEYBOARD) && !source.has(InputSources.DPAD) -> current
    !isAlphabeticKeyboard -> InputMode.Remote
    key == KeyClass.Ok -> InputMode.Remote
    key == KeyClass.Esc || key == KeyClass.Enter || key == KeyClass.Typing -> InputMode.Keyboard
    current == InputMode.Mouse -> lastKeyMode
    else -> current
}
