package com.tvshot.launcher.feature.input

/** Режим вводу, за яким лаунчер перемикає вигляд фокуса, курсор і підказки (LN-19.2). */
enum class InputMode {
    /** Пульт / D-pad: фокус і кільце (типово). */
    Remote,

    /** Миша: наведення = фокус, є курсор. */
    Mouse,

    /** Алфавітна клавіатура: стрілки, Enter, Esc, друк у поля. */
    Keyboard;

    /** Курсор-цятка показується лише в режимі миші. */
    val showsCursor: Boolean get() = this == Mouse
}

/**
 * Бітові маски джерел `InputDevice.SOURCE_*` (значення збігаються з Android, це перевіряє
 * тест). Свої константи потрібні, щоб редуктор лишався чистим і працював на JVM.
 */
object InputSources {
    const val MOUSE = 0x2002
    const val KEYBOARD = 0x101
    const val DPAD = 0x201
}

private fun Int.has(mask: Int): Boolean = this and mask == mask

/**
 * Новий режим за подією з джерелом [source] (`InputEvent.source`).
 * [isAlphabeticKeyboard]: `InputDevice.keyboardType == KEYBOARD_TYPE_ALPHABETIC`.
 *
 * Порядок: миша, потім D-pad (пульт часто видає ще й `SOURCE_KEYBOARD`), потім алфавітна
 * клавіатура. Неалфавітна «клавіатура» це кнопки пульта. Невідоме джерело режим не змінює.
 */
fun reduceInputMode(current: InputMode, source: Int, isAlphabeticKeyboard: Boolean): InputMode = when {
    source.has(InputSources.MOUSE) -> InputMode.Mouse
    source.has(InputSources.DPAD) -> InputMode.Remote
    source.has(InputSources.KEYBOARD) ->
        if (isAlphabeticKeyboard) InputMode.Keyboard else InputMode.Remote
    else -> current
}

/** Чи показувати тост «Підключено мишу»: лише при вході в режим миші. */
fun shouldAnnounceMouse(old: InputMode, new: InputMode): Boolean =
    new == InputMode.Mouse && old != InputMode.Mouse
