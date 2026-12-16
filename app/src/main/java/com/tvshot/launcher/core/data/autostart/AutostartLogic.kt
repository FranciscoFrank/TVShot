package com.tvshot.launcher.core.data.autostart

import androidx.compose.runtime.Immutable
import androidx.annotation.StringRes
import com.tvshot.launcher.R

/** Затримка перед запуском застосунку після завантаження (LN-13.2). */
enum class AutostartDelay(val seconds: Int, @StringRes val label: Int) {
    None(0, R.string.core_autostart_delay_now),
    Short(5, R.string.core_autostart_delay_5s),
    Medium(10, R.string.core_autostart_delay_10s),
    Long(30, R.string.core_autostart_delay_30s);

    val millis: Long get() = seconds * 1000L

    companion object {
        /** Невідоме значення дає [Short]: даємо системі встигнути піднятися. */
        fun fromSeconds(seconds: Int?): AutostartDelay =
            values().firstOrNull { it.seconds == seconds } ?: Short
    }
}

/** Налаштований автозапуск: [packageName] `null` = вимкнено (лише лаунчер). */
@Immutable
data class AutostartConfig(
    val packageName: String? = null,
    val delay: AutostartDelay = AutostartDelay.Short,
)

/** Що робити після `BOOT_COMPLETED`. */
sealed interface AutostartPlan {
    data object Skip : AutostartPlan
    data class LaunchNow(val packageName: String) : AutostartPlan
    data class LaunchAfter(val packageName: String, val delayMillis: Long) : AutostartPlan
}

object AutostartLogic {
    /**
     * Чиста логіка рішення. [isInstalled] — чи є ще запускний застосунок (видалений пропускаємо);
     * сам лаунчер ([ownPackage]) не запускаємо, бо це нічого не дає. Застосунок під PIN
     * батьківського контролю ([isLocked]) теж пропускаємо: автозапуск не має обходити PIN (LN-15).
     */
    fun plan(
        config: AutostartConfig,
        ownPackage: String,
        isInstalled: (String) -> Boolean,
        isLocked: (String) -> Boolean = { false },
    ): AutostartPlan {
        val pkg = config.packageName?.takeIf { it.isNotBlank() } ?: return AutostartPlan.Skip
        if (pkg == ownPackage || !isInstalled(pkg) || isLocked(pkg)) return AutostartPlan.Skip
        return if (config.delay.seconds <= 0) AutostartPlan.LaunchNow(pkg)
        else AutostartPlan.LaunchAfter(pkg, config.delay.millis)
    }
}
