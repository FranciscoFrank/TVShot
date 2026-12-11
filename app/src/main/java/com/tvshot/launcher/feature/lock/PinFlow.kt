package com.tvshot.launcher.feature.lock

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.data.lock.PinCheck

/** Навіщо відкрито екран PIN. */
enum class PinPurpose {
    /** Увімкнути «Розширений» режим: перевірити PIN або, якщо його немає, створити. */
    EnterAdvanced,

    /** Змінити PIN: спершу старий (якщо є), потім новий із підтвердженням. */
    Change,

    /** Відкрити заблокований застосунок (LN-15.1): лише перевірка PIN. */
    UnlockApp,
}

enum class PinStep { Verify, New, Confirm }

@Immutable
data class PinFlowState(
    val purpose: PinPurpose,
    val step: PinStep,
    /** Перший ввід нового PIN, що чекає підтвердження. */
    val firstEntry: String? = null,
    /** Підтвердження не збіглося з першим уведенням. */
    val mismatch: Boolean = false,
    /** Підпис замість типового (напр. «Недоступно зараз, доступ з 16:00»). */
    val note: String? = null,
)

/** Що робити після введення всіх цифр. */
sealed interface PinFlowAction {
    data class Next(val state: PinFlowState) : PinFlowAction
    data class Verify(val pin: String) : PinFlowAction
    data class Save(val pin: String) : PinFlowAction
}

/** Чиста логіка послідовності «перевірити → новий → підтвердити». */
object PinFlowLogic {
    fun initial(purpose: PinPurpose, pinIsSet: Boolean, note: String? = null) =
        PinFlowState(purpose, if (pinIsSet) PinStep.Verify else PinStep.New, note = note)

    fun onSubmitted(state: PinFlowState, digits: String): PinFlowAction = when (state.step) {
        PinStep.Verify -> PinFlowAction.Verify(digits)
        PinStep.New -> PinFlowAction.Next(state.copy(step = PinStep.Confirm, firstEntry = digits, mismatch = false))
        PinStep.Confirm ->
            if (digits == state.firstEntry) PinFlowAction.Save(digits)
            else PinFlowAction.Next(state.copy(step = PinStep.New, firstEntry = null, mismatch = true))
    }

    /** Після успішної перевірки старого PIN: вхід завершено або перехід до нового. */
    fun afterVerified(state: PinFlowState): PinFlowState? =
        if (state.purpose == PinPurpose.Change) state.copy(step = PinStep.New) else null

    fun title(state: PinFlowState): String = when (state.step) {
        PinStep.Verify -> "Введіть PIN"
        PinStep.New -> "Придумайте PIN"
        PinStep.Confirm -> "Повторіть PIN"
    }

    fun subtitle(state: PinFlowState): String = when (state.step) {
        PinStep.Verify -> when (state.purpose) {
            PinPurpose.Change -> "поточний PIN"
            PinPurpose.UnlockApp -> state.note ?: "щоб відкрити застосунок"
            PinPurpose.EnterAdvanced -> "щоб увімкнути «Розширений» режим"
        }
        PinStep.New ->
            if (state.purpose == PinPurpose.Change) "новий PIN із 4 цифр" else "PIN із 4 цифр для «Розширеного» режиму"
        PinStep.Confirm -> "ще раз, для підтвердження"
    }

    /** Повідомлення про помилку, яке не належить до лічильника спроб. */
    fun notice(state: PinFlowState): String? =
        if (state.mismatch) "PIN не збігається. Спробуйте ще раз" else null

    /** Переносить відповідь [PinStore.verify][com.tvshot.launcher.core.data.lock.PinStore.verify] у стан введення. */
    fun applyCheck(entry: PinEntryState, check: PinCheck): PinEntryState = when (check) {
        PinCheck.Ok, PinCheck.NotSet -> entry.copy(phase = PinPhase.Accepted, wrongPin = false)
        is PinCheck.Wrong -> entry.copy(
            digits = "",
            phase = PinPhase.Entering,
            wrongPin = true,
            failedAttempts = (entry.maxAttempts - check.attemptsLeft).coerceIn(0, entry.maxAttempts),
        )
        is PinCheck.Locked -> entry.copy(
            digits = "",
            phase = PinPhase.LockedOut,
            wrongPin = true,
            failedAttempts = entry.maxAttempts,
            lockoutSeconds = lockoutSeconds(check.remainingMs),
        )
    }

    /** Секунди до кінця блокування, округлені вгору (мінімум 1 поки блокування триває). */
    fun lockoutSeconds(remainingMs: Long): Int = ((remainingMs + 999) / 1000).toInt().coerceAtLeast(1)
}
