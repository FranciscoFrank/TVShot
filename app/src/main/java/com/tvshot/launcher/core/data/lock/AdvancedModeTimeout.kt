package com.tvshot.launcher.core.data.lock

/**
 * Автоповернення з «Розширеного» в «Простий» після [timeoutMs] без вводу (LN-3.4).
 * Чистий автомат: власник викликає [onAdvancedEntered], [onInput] на кожну кнопку і періодично
 * [shouldReturnToSimple] (напр. раз на хвилину на `Lifecycle.STARTED`). Годинник монотонний.
 */
class AdvancedModeTimeout(
    private val timeoutMs: Long = 5 * 60_000L,
    private val now: () -> Long,
) {
    private var lastInputMs: Long? = null

    val isActive: Boolean get() = lastInputMs != null

    fun onAdvancedEntered() { lastInputMs = now() }

    fun onInput() { if (lastInputMs != null) lastInputMs = now() }

    fun onSimpleEntered() { lastInputMs = null }

    /** `true` один раз, коли час вийшов; після цього автомат неактивний. */
    fun shouldReturnToSimple(): Boolean {
        val last = lastInputMs ?: return false
        if (now() - last < timeoutMs) return false
        lastInputMs = null
        return true
    }

    /** Мс до повернення (для планування таймера); `null`, якщо неактивно. */
    fun remainingMs(): Long? = lastInputMs?.let { (timeoutMs - (now() - it)).coerceAtLeast(0L) }
}
