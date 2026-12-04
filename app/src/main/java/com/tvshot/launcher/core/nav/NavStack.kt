package com.tvshot.launcher.core.nav

/**
 * Незмінний стек: перший елемент — корінь, його не можна зняти (на Home Back нічого не робить).
 * Чиста логіка без Compose, тестується в JVM.
 */
class NavStack<T> private constructor(private val items: List<T>) {
    constructor(root: T) : this(listOf(root))

    val top: T get() = items.last()
    val root: T get() = items.first()
    val size: Int get() = items.size
    val canPop: Boolean get() = items.size > 1
    fun toList(): List<T> = items

    fun push(item: T): NavStack<T> = NavStack(items + item)

    /** Знімає верхній елемент; на корені повертає той самий стек. */
    fun pop(): NavStack<T> = if (canPop) NavStack(items.dropLast(1)) else this

    /** Замінює верхній елемент; на корені додає новий, щоб не втратити корінь. */
    fun replaceTop(item: T): NavStack<T> = if (canPop) NavStack(items.dropLast(1) + item) else push(item)
}
