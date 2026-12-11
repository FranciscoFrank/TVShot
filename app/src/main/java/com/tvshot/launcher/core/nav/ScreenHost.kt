package com.tvshot.launcher.core.nav

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder

/**
 * Показує лише верхній екран стека; решта не компонується. Стан кожного запису
 * (`rememberSaveable`, позиції списків) зберігається під його [NavEntry.id] і повертається,
 * коли екран знову відкривається. Стан знятих записів відкидається.
 *
 * Back знімає верхній екран; на Home нічого не робить. Екрани можуть мати власний
 * `BackHandler`: він зареєстрований пізніше, тож має пріоритет.
 */
@Composable
fun ScreenHost(navigator: Navigator, content: @Composable (Screen) -> Unit) {
    val stack = navigator.stack
    val holder = rememberSaveableStateHolder()
    val known = remember { HashSet<Int>() }
    BackHandler(enabled = true) { navigator.pop() }

    val top = stack.top
    known.add(top.id)
    holder.SaveableStateProvider(top.id) { content(top.screen) }

    LaunchedEffect(stack) {
        val alive = stack.toList().mapTo(HashSet()) { it.id }
        val gone = known.filter { it !in alive }
        gone.forEach { holder.removeState(it) }
        known.removeAll(gone.toSet())
    }
}
