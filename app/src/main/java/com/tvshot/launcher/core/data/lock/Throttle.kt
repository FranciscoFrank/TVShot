package com.tvshot.launcher.core.data.lock

/** Стан тротлінгу: невдалі спроби поспіль і момент (мс за [PinThrottle.now]), до якого вхід заблоковано. */
data class ThrottleState(val failures: Int = 0, val lockedUntilMs: Long = 0L)

/**
 * Чиста логіка обмеження спроб: після [maxAttempts] помилок поспіль вхід блокується на [lockMs].
 * Годинник інжектується (монотонний, напр. `SystemClock.elapsedRealtime`).
 */
class PinThrottle(
    private val maxAttempts: Int = 5,
    private val lockMs: Long = 30_000L,
    private val now: () -> Long,
) {
    /** Скільки мс лишилося блокування (0 = можна пробувати). */
    fun remainingMs(state: ThrottleState): Long = (state.lockedUntilMs - now()).coerceAtLeast(0L)

    fun isLocked(state: ThrottleState): Boolean = remainingMs(state) > 0L

    fun onFailure(state: ThrottleState): ThrottleState {
        val failures = state.failures + 1
        return if (failures >= maxAttempts) ThrottleState(0, now() + lockMs)
        else state.copy(failures = failures)
    }

    fun onSuccess(): ThrottleState = ThrottleState()
}
