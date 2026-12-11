package com.tvshot.launcher.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp

/** Тип фокусованого елемента: від нього залежить, які підказки показати внизу (LN-4.2). */
enum class HintKind {
    /** Будь-яка кнопка без особливостей. */
    Generic,

    /** Плитка головного екрана: OK відкриває, довге OK відкриває меню дій. */
    Tile,

    /** Застосунок у сітці «Усі застосунки». */
    AppGrid,

    /** Рядок налаштувань. */
    SettingsRow,

    /** Перемикач «увімк./вимк.». */
    Toggle,

    /** Сегмент чи інший вибір з кількох варіантів. */
    Choice,

    /** Картка файла, папки чи джерела в медіа. */
    MediaCard,

    /** Кнопка керування плеєром. */
    Player,

    /** Поле вводу. */
    TextField,
}

/**
 * Який тип підказки показувати для поверхні фокуса. Явний [explicit] має пріоритет; інакше за роллю:
 * перемикач, вибір, а поверхня з довгим OK (меню дій) є плиткою.
 */
internal fun resolveHintKind(
    explicit: HintKind?,
    role: Role,
    hasLongClick: Boolean,
): HintKind = when {
    explicit != null -> explicit
    role == Role.Switch -> HintKind.Toggle
    role == Role.RadioButton || role == Role.Tab -> HintKind.Choice
    hasLongClick -> HintKind.Tile
    else -> HintKind.Generic
}

/**
 * Де малювати підказки, які задав екран: унизу по центру екрана або внизу бічної панелі
 * шириною [width] (швидке меню справа, панель мережі зліва), як на макеті.
 */
@Immutable
data class HintPlacement(val side: Side = Side.Screen, val width: Dp = Dp.Unspecified) {
    enum class Side { Screen, Start, End }

    companion object {
        val Screen = HintPlacement()
    }
}

/**
 * Хто зараз має фокус: найновіший власник. Зняття фокуса діє лише від поточного власника,
 * тож порядок «новий отримав, старий втратив» не стирає свіже значення. Чиста логіка.
 */
class OwnerTracker<K : Any> {
    private var owner: Any? = null

    /** Новий власник; повертає значення для показу. */
    fun acquire(who: Any, kind: K): K {
        owner = who
        return kind
    }

    /** `true`, якщо [who] був поточним власником і значення треба скинути. */
    fun release(who: Any): Boolean {
        if (owner !== who) return false
        owner = null
        return true
    }
}

/**
 * Приймач підказок. Елементи в фокусі публікують сюди свій [HintKind] лише при зміні фокуса,
 * а читає його єдиний споживач (панель підказок), тож рекомпозиції обмежені однією панеллю.
 */
@Stable
class HintSink {
    private val focusTracker = OwnerTracker<HintKind>()
    private val hoverTracker = OwnerTracker<HintKind>()

    /** Тип елемента у фокусі; `null`, коли фокусу немає. */
    var focused: HintKind? by mutableStateOf(null)
        private set

    /** Тип елемента під курсором миші; `null` над порожнім місцем. */
    var hovered: HintKind? by mutableStateOf(null)
        private set

    /** Підказки, які екран задає сам (режим переміщення, меню) і які мають пріоритет. */
    var override: List<KeyHint>? by mutableStateOf(null)
        internal set

    /** Де малювати [override]. */
    var overridePlacement: HintPlacement by mutableStateOf(HintPlacement.Screen)
        internal set

    /** Скільки екранів показують власну панель підказок; доки більше 0, загальна мовчить. */
    var suppressed: Int by mutableIntStateOf(0)
        internal set

    fun focus(owner: Any, kind: HintKind) {
        focused = focusTracker.acquire(owner, kind)
    }

    fun blur(owner: Any) {
        if (focusTracker.release(owner)) focused = null
    }

    fun hover(owner: Any, kind: HintKind) {
        hovered = hoverTracker.acquire(owner, kind)
    }

    fun unhover(owner: Any) {
        if (hoverTracker.release(owner)) hovered = null
    }
}

/** Приймач підказок вікна; `null` у превʼю й тестах (публікувати нікуди). */
val LocalHintSink = staticCompositionLocalOf<HintSink?> { null }

/** Поки в композиції, замінює підказки елемента фокуса своїми [hints] (режим переміщення, меню). */
@Composable
fun HintOverride(hints: List<KeyHint>, placement: HintPlacement = HintPlacement.Screen) {
    val sink = LocalHintSink.current ?: return
    DisposableEffect(sink, hints, placement) {
        sink.override = hints
        sink.overridePlacement = placement
        onDispose {
            if (sink.override === hints) {
                sink.override = null
                sink.overridePlacement = HintPlacement.Screen
            }
        }
    }
}

/** Поки в композиції, ховає загальну панель: екран малює власну (майстер першого запуску). */
@Composable
fun HintSuppress() {
    val sink = LocalHintSink.current ?: return
    DisposableEffect(sink) {
        sink.suppressed += 1
        onDispose { sink.suppressed -= 1 }
    }
}
