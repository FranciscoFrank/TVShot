package com.tvshot.launcher.feature.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged

/**
 * Поля вводу екрана, у які потрапляє друк з клавіатури (LN-19.4). Екран реєструє поля через
 * [typeTarget]; якщо жодне з них не у фокусі, перший символ переводить фокус на поле, що було у
 * фокусі останнім, або на перше зареєстроване. Полів може бути кілька (LN-25.13: e-mail, пароль,
 * серійний номер), і друк лишається в тому, де стоїть фокус.
 */
class TypeTargets {
    private val requesters = mutableListOf<FocusRequester>()
    private var focused: FocusRequester? = null
    private var last: FocusRequester? = null

    internal fun register(r: FocusRequester) {
        if (requesters.none { it === r }) requesters += r
    }

    internal fun unregister(r: FocusRequester) {
        requesters.removeAll { it === r }
        if (focused === r) focused = null
        if (last === r) last = null
    }

    internal fun setFocused(r: FocusRequester, value: Boolean) {
        if (requesters.none { it === r }) return
        if (value) {
            focused = r
            last = r
        } else if (focused === r) {
            focused = null
        }
    }

    /** Чи треба переводити фокус на поле: поля є, але жодне не у фокусі. */
    fun needsRedirect(): Boolean = requesters.isNotEmpty() && focused == null

    /** Переводить фокус на поле; `true`, якщо було куди. */
    fun redirect(): Boolean {
        if (focused != null) return false
        val r = last ?: requesters.firstOrNull() ?: return false
        return try {
            r.requestFocus()
            true
        } catch (_: IllegalStateException) {
            false
        }
    }
}

val LocalTypeTargets = staticCompositionLocalOf<TypeTargets?> { null }

/** Позначає поле вводу екрана як ціль друку з клавіатури. Ставити перед `focusRequester` поля. */
@Composable
fun Modifier.typeTarget(requester: FocusRequester): Modifier {
    val targets = LocalTypeTargets.current ?: return this
    DisposableEffect(targets, requester) {
        targets.register(requester)
        onDispose { targets.unregister(requester) }
    }
    return this.onFocusChanged { targets.setFocused(requester, it.isFocused) }
}
