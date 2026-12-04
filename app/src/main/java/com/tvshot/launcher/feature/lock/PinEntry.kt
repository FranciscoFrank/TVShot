package com.tvshot.launcher.feature.lock

import android.view.KeyEvent
import androidx.compose.runtime.Immutable

enum class PinPhase {
    /** Користувач вводить цифри. */
    Entering,

    /** PIN відправлено на перевірку; ввід заблоковано до [PinEvent.Verified]. */
    Checking,

    /** PIN підійшов. */
    Accepted,

    /** Забагато невдалих спроб; ввід заблоковано до [PinEvent.LockoutElapsed]. */
    LockedOut,
}

/**
 * Стан введення PIN. Без хешу й зберігання: перевірку виконує викликач (LN-3.3, хеш із сіллю окремо).
 * [wrongPin] = остання перевірка не пройшла і користувач ще не почав вводити заново.
 */
@Immutable
data class PinEntryState(
    val length: Int = 4,
    val digits: String = "",
    val phase: PinPhase = PinPhase.Entering,
    val failedAttempts: Int = 0,
    val wrongPin: Boolean = false,
    val maxAttempts: Int = 5,
    val lockoutSeconds: Int = 30,
) {
    init {
        require(length in 1..12) { "length must be 1..12" }
        require(digits.length <= length && digits.all { it in '0'..'9' }) { "invalid digits" }
    }

    val isFull: Boolean get() = digits.length == length
    val remainingAttempts: Int get() = (maxAttempts - failedAttempts).coerceAtLeast(0)
}

sealed interface PinEvent {
    data class Digit(val value: Int) : PinEvent
    data object Backspace : PinEvent
    data object Clear : PinEvent

    /** Кнопка «Підтвердити»: працює лише коли введено всі цифри. */
    data object Confirm : PinEvent

    /** Результат перевірки, яку викликач виконав після [PinTransition.submit]. */
    data class Verified(val ok: Boolean) : PinEvent

    /** Минув час блокування. */
    data object LockoutElapsed : PinEvent
}

/** Новий стан і, якщо потрібно перевірити PIN, сам PIN у [submit]. */
@Immutable
data class PinTransition(val state: PinEntryState, val submit: String? = null)

object PinEntryLogic {
    /**
     * @param autoSubmit `true` — перевірка стартує, щойно введено останню цифру;
     * `false` — лише по [PinEvent.Confirm].
     */
    fun reduce(state: PinEntryState, event: PinEvent, autoSubmit: Boolean = false): PinTransition =
        when (event) {
            is PinEvent.Digit -> {
                if (state.phase != PinPhase.Entering || event.value !in 0..9 || state.isFull) {
                    PinTransition(state)
                } else {
                    val next = state.copy(digits = state.digits + event.value, wrongPin = false)
                    if (autoSubmit && next.isFull) submit(next) else PinTransition(next)
                }
            }
            PinEvent.Backspace ->
                if (state.phase != PinPhase.Entering) PinTransition(state)
                else PinTransition(state.copy(digits = state.digits.dropLast(1), wrongPin = false))
            PinEvent.Clear ->
                if (state.phase != PinPhase.Entering) PinTransition(state)
                else PinTransition(state.copy(digits = "", wrongPin = false))
            PinEvent.Confirm ->
                if (state.phase == PinPhase.Entering && state.isFull) submit(state) else PinTransition(state)
            is PinEvent.Verified -> when {
                state.phase != PinPhase.Checking -> PinTransition(state)
                event.ok -> PinTransition(state.copy(phase = PinPhase.Accepted, wrongPin = false))
                else -> {
                    val failed = state.failedAttempts + 1
                    val locked = failed >= state.maxAttempts
                    PinTransition(
                        state.copy(
                            digits = "",
                            failedAttempts = failed,
                            wrongPin = true,
                            phase = if (locked) PinPhase.LockedOut else PinPhase.Entering,
                        ),
                    )
                }
            }
            PinEvent.LockoutElapsed ->
                if (state.phase != PinPhase.LockedOut) PinTransition(state)
                else PinTransition(state.copy(phase = PinPhase.Entering, failedAttempts = 0, wrongPin = false))
        }

    private fun submit(state: PinEntryState) =
        PinTransition(state.copy(phase = PinPhase.Checking), submit = state.digits)
}

/** Відповідність клавіш пульта/клавіатури діям PIN. */
object PinKeys {
    /** Цифра 0..9 для `KEYCODE_0..9` і цифрового блока, інакше `null`. */
    fun digitOf(keyCode: Int): Int? = when (keyCode) {
        in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> keyCode - KeyEvent.KEYCODE_0
        in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> keyCode - KeyEvent.KEYCODE_NUMPAD_0
        else -> null
    }

    fun isBackspace(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_DEL || keyCode == KeyEvent.KEYCODE_FORWARD_DEL
}
