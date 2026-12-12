package com.tvshot.launcher.core.nav

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

/** Запис стека: [id] унікальний, на ньому тримається збережений стан екрана. */
@Immutable
data class NavEntry(val id: Int, val screen: Screen)

/**
 * Власник стека екранів як стан Compose. Головний екран завжди внизу; повторний [push] того
 * самого екрана зверху ігнорується (подвійне OK).
 */
class Navigator(root: Screen = Screen.Home) {
    private var nextId = 1
    var stack: NavStack<NavEntry> by mutableStateOf(NavStack(NavEntry(0, root)))
        private set

    val top: NavEntry get() = stack.top
    val canPop: Boolean get() = stack.canPop

    fun push(screen: Screen) {
        if (stack.top.screen == screen) return
        stack = stack.push(NavEntry(nextId++, screen))
    }

    /** Закриває верхній екран. `false` на Home (HOME нікуди не повертається). */
    fun pop(): Boolean {
        if (!stack.canPop) return false
        stack = stack.pop()
        return true
    }

    /** Кнопка HOME: закриває всі екрани над головним. */
    fun popToRoot() {
        while (stack.canPop) stack = stack.pop()
    }

    /** Підміна верхнього екрана: перемикання розділів налаштувань, Back веде на Home. */
    fun replace(screen: Screen) {
        if (stack.top.screen == screen) return
        stack = stack.replaceTop(NavEntry(nextId++, screen))
    }
}

/** Переживає перестворення Activity. */
class NavViewModel : ViewModel() {
    val navigator = Navigator()
}
