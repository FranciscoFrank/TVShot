package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import kotlin.math.abs

/** Чиста логіка плеєрів: формат часу, математика перемотування, швидкість (без UI). */

private fun pad2(n: Long): String = if (n < 10) "0$n" else n.toString()

/** Годинник плеєра: `34:12`, `01:42`, а від години `1:12:40`. Від'ємні значення дають `00:00`. */
internal fun formatClock(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "$h:${pad2(m)}:${pad2(s)}" else "${pad2(m)}:${pad2(s)}"
}

/** Тривалість у черзі треків: `3:48`, а від години `1:02:03`. */
internal fun formatTrackLength(ms: Long): String {
    val total = ms.coerceAtLeast(0L) / 1000
    val h = total / 3600
    val m = total % 3600 / 60
    val s = total % 60
    return if (h > 0) "$h:${pad2(m)}:${pad2(s)}" else "$m:${pad2(s)}"
}

/** Час закінчення: [nowMinuteOfDay] (0..1439) + залишок, округлений угору до хвилини, по колу доби. */
internal fun formatEndTime(nowMinuteOfDay: Int, remainingMs: Long): String {
    val extra = ((remainingMs.coerceAtLeast(0L) + 59_999L) / 60_000L).toInt()
    val end = ((nowMinuteOfDay + extra) % 1440 + 1440) % 1440
    return "${pad2((end / 60).toLong())}:${pad2((end % 60).toLong())}"
}

/** Частка 0..1 позиції в тривалості; невідома тривалість дає 0. */
internal fun fractionOf(positionMs: Long, durationMs: Long): Float =
    if (durationMs <= 0L) 0f else (positionMs.toDouble() / durationMs).toFloat().coerceIn(0f, 1f)

/**
 * Крок перемотування ◀/▶ за кількістю повторів утримання: [baseMs] (налаштування, 10 с типово),
 * далі щонайменше 30 с, далі щонайменше 60 с.
 */
internal fun seekStepMs(repeatCount: Int, baseMs: Long = 10_000L): Long = when {
    repeatCount < 5 -> baseMs
    repeatCount < 15 -> maxOf(30_000L, baseMs)
    else -> maxOf(60_000L, baseMs * 2)
}

/** Нова позиція після зсуву на [deltaMs], обмежена `0..durationMs`. */
internal fun seekBy(positionMs: Long, deltaMs: Long, durationMs: Long): Long =
    (positionMs + deltaMs).coerceIn(0L, durationMs.coerceAtLeast(0L))

internal val PlaybackSpeeds: List<Float> = listOf(0.5f, 1f, 1.25f, 1.5f, 2f)

/** Наступна швидкість по колу; невідому швидкість скидає на `1×` → наступну. */
internal fun nextSpeed(current: Float): Float {
    val i = PlaybackSpeeds.indexOfFirst { abs(it - current) < 0.001f }
    val base = if (i < 0) PlaybackSpeeds.indexOf(1f) else i
    return PlaybackSpeeds[(base + 1) % PlaybackSpeeds.size]
}

/** `1×`, `1,25×`, `0,5×`. */
internal fun formatSpeed(speed: Float): UiText {
    val raw = speed.toString().removeSuffix(".0")
    val whole = raw.substringBefore('.').toInt()
    val fraction = raw.substringAfter('.', "")
    return if (fraction.isEmpty()) UiText.res(R.string.player_speed_whole, whole)
    else UiText.res(R.string.player_speed_decimal, whole, fraction)
}

/** `12 / 48`. */
internal fun formatPhotoCounter(index: Int, total: Int): String = "${index + 1} / $total"

/** `4032×3024`. */
internal fun formatResolution(width: Int, height: Int): String = "${width}×${height}"

/** `5 с`. */
internal fun formatSlideshowInterval(seconds: Int): UiText = UiText.res(R.string.player_seconds, seconds)

/** Індекс сусіднього фото з переходом по колу (слайдшоу). */
internal fun wrapIndex(index: Int, delta: Int, size: Int): Int =
    if (size <= 0) 0 else ((index + delta) % size + size) % size
