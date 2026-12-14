package com.tvshot.launcher.feature.settings.system.about

import java.util.Calendar
import java.util.TimeZone

/** Чиста логіка сторінки «Про пристрій» (LN-23.10). */
object AboutLogic {
    const val NAME_MAX = 32

    /** Назва в мережі: без крайніх пробілів, 1..[NAME_MAX] символів, без керівних. `null` = недопустима. */
    fun cleanName(raw: String): String? {
        val s = raw.trim()
        return if (s.isEmpty() || s.length > NAME_MAX || s.any { it.isISOControl() }) null else s
    }

    fun nameError(raw: String): String? = when {
        raw.isBlank() -> "Назва не може бути порожньою"
        raw.trim().length > NAME_MAX -> "Не довше $NAME_MAX символів"
        raw.any { it.isISOControl() } -> "Недопустимі символи"
        else -> null
    }

    /** Час збірки прошивки (`Build.TIME`, мс) як «24.08.2017». */
    fun buildDate(millis: Long, zone: TimeZone = TimeZone.getDefault()): String? {
        if (millis <= 0) return null
        val c = Calendar.getInstance(zone).apply { timeInMillis = millis }
        return "%02d.%02d.%d".format(c.get(Calendar.DAY_OF_MONTH), c.get(Calendar.MONTH) + 1, c.get(Calendar.YEAR))
    }

    /** Куди веде заводське скидання після PIN: напряму чи на системний екран. */
    enum class ResetRoute { Direct, ViaAndroidSettings }

    fun resetRoute(canMasterClear: Boolean) = if (canMasterClear) ResetRoute.Direct else ResetRoute.ViaAndroidSettings
}
