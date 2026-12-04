package com.tvshot.launcher.core.system

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onEach

/**
 * Час останнього натискання пульта, щоб відкладати фонові оновлення UI на час навігації.
 *
 * У спокої на приставці працює одне ядро на 100–250 МГц, а governor `hotplug` перевіряє
 * навантаження раз на 100 мс. Оновлення рядка стану, яке на повній частоті займає кілька
 * мілісекунд, тоді триває 40–60 мс і, збігшись із рухом фокуса, дає пропущені кадри.
 */
class InputActivity(private val now: () -> Long = SystemClock::uptimeMillis) {
    @Volatile
    private var lastInputAt: Long? = null

    /** Викликати на кожну подію вводу (кнопки пульта, клавіатура). */
    fun onInput() {
        lastInputAt = now()
    }

    /** Скільки мілісекунд лишилося до тиші тривалістю [quietMs]; 0, якщо вже тихо. */
    fun remainingQuiet(quietMs: Long): Long {
        val last = lastInputAt ?: return 0L
        return (last + quietMs - now()).coerceAtLeast(0L)
    }
}

/**
 * Відкладає значення, поки користувач натискає кнопки: значення виходить лише після [quietMs]
 * тиші. Проміжні значення відкидаються (`conflate`), лишається найновіше.
 */
fun <T> Flow<T>.deferWhileActive(activity: InputActivity, quietMs: Long = 1_500L): Flow<T> =
    conflate().onEach {
        while (true) {
            val wait = activity.remainingQuiet(quietMs)
            if (wait == 0L) break
            delay(wait)
        }
    }
