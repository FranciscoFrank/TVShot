package com.tvshot.launcher.feature.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged

/**
 * Поле вводу екрана, у яке потрапляє друк з клавіатури (LN-19.4). Екран реєструє одне поле
 * через [typeTarget]; якщо воно ще не у фокусі, перший символ переводить фокус на нього.
 */
class TypeTargets {
    private var requester: FocusRequester? = null
    private var focused = false

    internal fun register(r: FocusRequester) {
        requester = r
        focused = false
    }

    internal fun unregister(r: FocusRequester) {
        if (requester === r) {
            requester = null
            focused = false
        }
    }

    internal fun setFocused(r: FocusRequester, value: Boolean) {
        if (requester === r) focused = value
    }

    /** Чи треба переводити фокус на поле: воно є й ще не у фокусі. */
    fun needsRedirect(): Boolean = requester != null && !focused

    /** Переводить фокус на поле; `true`, якщо було куди. */
    fun redirect(): Boolean {
        val r = requester ?: return false
        if (focused) return false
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
