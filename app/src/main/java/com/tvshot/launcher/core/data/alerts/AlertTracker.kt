package com.tvshot.launcher.core.data.alerts

/** Що показувати на острівці щодо тривоги. [episode] росте з кожною новою тривогою. */
sealed interface AlertStatus {
    data object Calm : AlertStatus
    data class Active(val elapsedMinutes: Long, val episode: Int) : AlertStatus
    data class Cleared(val durationMinutes: Long, val episode: Int) : AlertStatus
}

/**
 * Автомат станів тривоги: спокій -> тривога -> відбій (на [clearShowMs]) -> спокій.
 * Помилки мережі (`null`) стан не міняють, але тривога без свіжих даних довше за [staleMs]
 * тихо гасне (не вигадуємо відбій). Час [nowMs] монотонний, його дає викликач.
 */
class AlertTracker(
    private val clearShowMs: Long = 60_000L,
    private val staleMs: Long = 10 * 60_000L,
) {
    private var status: AlertStatus = AlertStatus.Calm
    private var episode = 0
    private var lastObservedAt = 0L
    private var clearedAt = 0L

    fun current(nowMs: Long): AlertStatus {
        when (val s = status) {
            is AlertStatus.Active -> if (nowMs - lastObservedAt > staleMs) status = AlertStatus.Calm
            is AlertStatus.Cleared -> if (nowMs - clearedAt >= clearShowMs) status = AlertStatus.Calm
            AlertStatus.Calm -> Unit
        }
        return status
    }

    /** Дані з джерела ([obs] = `null` — збій або області немає у відповіді). */
    fun update(obs: AlertObservation?, nowMs: Long): AlertStatus {
        val prev = current(nowMs)
        if (obs == null) return prev
        if (obs.active) {
            if (prev !is AlertStatus.Active) episode++
            status = AlertStatus.Active(obs.elapsedMinutes, episode)
        } else if (prev is AlertStatus.Active) {
            val extra = (nowMs - lastObservedAt) / 60_000L
            status = AlertStatus.Cleared(prev.elapsedMinutes + extra, prev.episode)
            clearedAt = nowMs
        }
        lastObservedAt = nowMs
        return current(nowMs)
    }

    fun reset() {
        status = AlertStatus.Calm
    }

    /** Через скільки мс стан зміниться сам (кінець показу «Відбій»); `null`, якщо не зміниться. */
    fun msUntilExpiry(nowMs: Long): Long? =
        if (current(nowMs) is AlertStatus.Cleared) (clearedAt + clearShowMs - nowMs).coerceAtLeast(0) else null
}

/** Формати тривалості: довгий для підпису, короткий для вузької плашки. */
object AlertFormat {
    fun long(minutes: Long): String = when {
        minutes < 60 -> "$minutes хв"
        minutes < 24 * 60 -> {
            val rest = minutes % 60
            if (rest == 0L) "${minutes / 60} год" else "${minutes / 60} год $rest хв"
        }
        else -> {
            val hours = minutes % (24 * 60) / 60
            if (hours == 0L) "${minutes / (24 * 60)} д" else "${minutes / (24 * 60)} д $hours год"
        }
    }

    fun compact(minutes: Long): String = when {
        minutes < 60 -> "$minutes′"
        minutes < 24 * 60 -> "${minutes / 60}г"
        else -> "${minutes / (24 * 60)}д"
    }
}
