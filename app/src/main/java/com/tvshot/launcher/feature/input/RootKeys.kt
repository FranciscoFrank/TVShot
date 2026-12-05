package com.tvshot.launcher.feature.input

import android.view.KeyEvent

/** Що робить кореневий обробник клавіші до того, як її побачить екран. */
enum class RootKeyAction {
    /** Не втручається. */
    Pass,

    /** Esc клавіатури працює як Back (LN-19.4). */
    Back,

    /** Поглинає: Back, синтезований правою кнопкою миші (ПКМ має відкривати меню дій). */
    Swallow,
}

object RootKeys {
    /**
     * [source] і [keyCode] події. Стрілки й Enter окремого мапінгу не потребують: Android уже
     * видає їм коди D-pad і Enter, які знає фокус.
     */
    fun action(keyCode: Int, source: Int): RootKeyAction = when {
        keyCode == KeyEvent.KEYCODE_ESCAPE -> RootKeyAction.Back
        keyCode == KeyEvent.KEYCODE_BACK && source and InputSources.MOUSE == InputSources.MOUSE ->
            RootKeyAction.Swallow
        else -> RootKeyAction.Pass
    }

    /** Чи це символ для друку: є юнікод-символ і не затиснуті Ctrl/Alt/Meta. */
    fun isTypingKey(unicodeChar: Int, ctrl: Boolean, alt: Boolean, meta: Boolean): Boolean =
        unicodeChar >= 0x20 && !ctrl && !alt && !meta
}
