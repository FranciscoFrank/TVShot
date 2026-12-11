package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable

/** Зсув вмісту заставки в dp (макет 1 px = 1 dp). */
@Immutable
data class ShiftOffset(val dx: Int, val dy: Int) {
    companion object {
        val Zero = ShiftOffset(0, 0)
    }
}

/**
 * Захист від вигорання (LN-12.1): вміст заставки статично зсувається на крок сітки й
 * лишається там [INTERVAL_MILLIS]. Жодної безперервної анімації: нове положення з'являється
 * раз на кілька хвилин, коли екран і так майже не змінюється.
 *
 * Шлях — дві трикутні хвилі з різними періодами (X: 4·[AMPLITUDE_X] кроків, Y: 4·[AMPLITUDE_Y]),
 * тож за довгий час вміст обходить усю область [-AX·UNIT, AX·UNIT] × [-AY·UNIT, AY·UNIT],
 * а сусідні кроки різняться не більш ніж на [UNIT_DP] по кожній осі. Крок 0 = без зсуву.
 */
object BurnInShift {
    const val UNIT_DP = 8
    const val AMPLITUDE_X = 6
    const val AMPLITUDE_Y = 5

    /** Як довго вміст стоїть на одному місці. */
    const val INTERVAL_MILLIS = 120_000L

    /** Номер кроку за часом, що минув від початку заставки. Від'ємний час = крок 0. */
    fun stepFor(elapsedMillis: Long, intervalMillis: Long = INTERVAL_MILLIS): Long {
        require(intervalMillis > 0) { "intervalMillis must be positive" }
        return if (elapsedMillis <= 0) 0 else elapsedMillis / intervalMillis
    }

    /** Зсув для кроку [step]; чиста функція, визначена для будь-якого (і від'ємного) кроку. */
    fun offsetFor(
        step: Long,
        amplitudeX: Int = AMPLITUDE_X,
        amplitudeY: Int = AMPLITUDE_Y,
        unitDp: Int = UNIT_DP,
    ): ShiftOffset = ShiftOffset(
        dx = triangle(step, amplitudeX) * unitDp,
        dy = triangle(step, amplitudeY) * unitDp,
    )

    /** Трикутна хвиля в [-amplitude, amplitude] зі стартом з 0 і кроком ±1. */
    internal fun triangle(step: Long, amplitude: Int): Int {
        if (amplitude <= 0) return 0
        val period = 4L * amplitude
        val m = Math.floorMod(step + amplitude, period).toInt()
        val up = if (m <= 2 * amplitude) m else 4 * amplitude - m
        return up - amplitude
    }
}
