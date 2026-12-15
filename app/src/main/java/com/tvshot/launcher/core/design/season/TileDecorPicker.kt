package com.tvshot.launcher.core.design.season

import java.time.LocalDate
import java.time.temporal.IsoFields
import kotlin.random.Random

/**
 * Які головні плитки сезон прикрашає ([SeasonDecor.drawTileTop]). Рішення власника (2026-12-15):
 * випадково від 1 до N−1 плиток (одна завжди лишається без прикраси), вибір міняється раз на
 * тиждень. Зерно — ISO-тиждень, тож протягом тижня вибір не стрибає між перемальовуваннями й
 * запусками.
 */
object TileDecorPicker {
    /** Зерно тижня [date]: рік ISO-тижня × 100 + номер тижня (наприклад, 202651). */
    fun weekSeed(date: LocalDate): Long =
        date.get(IsoFields.WEEK_BASED_YEAR) * 100L + date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    /**
     * Позиції (0 until [count]) прикрашених плиток для тижня [seed]. Кількість від 1 до
     * `count − 1`; одна плитка — прикрашена вона.
     */
    fun pick(count: Int, seed: Long): Set<Int> {
        if (count <= 0) return emptySet()
        if (count == 1) return setOf(0)
        val rnd = Random(seed * 31 + count)
        val k = 1 + rnd.nextInt(count - 1)
        return (0 until count).shuffled(rnd).take(k).toSet()
    }
}
