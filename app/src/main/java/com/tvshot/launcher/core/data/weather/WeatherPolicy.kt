package com.tvshot.launcher.core.data.weather

/** Правила кешу й повторів (чисті, годинник передається ззовні). */
object WeatherPolicy {
    const val CACHE_TTL_MILLIS = 30 * 60 * 1000L
    const val BACKOFF_BASE_MILLIS = 60 * 1000L
    const val BACKOFF_MAX_MILLIS = CACHE_TTL_MILLIS

    fun isFresh(fetchedAtMillis: Long, nowMillis: Long): Boolean =
        nowMillis - fetchedAtMillis in 0 until CACHE_TTL_MILLIS

    /** Пауза після [failures] поспіль невдач: 1, 2, 4… хв, не більше 30 хв. */
    fun backoffMillis(failures: Int): Long {
        if (failures <= 0) return 0
        val shift = (failures - 1).coerceAtMost(16)
        return (BACKOFF_BASE_MILLIS shl shift).coerceAtMost(BACKOFF_MAX_MILLIS)
    }
}
