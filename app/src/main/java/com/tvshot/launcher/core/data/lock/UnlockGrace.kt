package com.tvshot.launcher.core.data.lock

/**
 * Пільговий час після правильного PIN (LN-15.1): поки він триває, заблоковані застосунки
 * відкриваються без повторного запиту. Лише в пам'яті: перезапуск процесу скидає його.
 * [now] — монотонний годинник у мс (`SystemClock.elapsedRealtime`), у тестах підставний.
 */
class UnlockGrace(private val durationMs: Long, private val now: () -> Long) {
    private var until: Long? = null

    fun grant() {
        until = now() + durationMs
    }

    fun isActive(): Boolean = until?.let { now() < it } ?: false

    fun revoke() {
        until = null
    }
}
