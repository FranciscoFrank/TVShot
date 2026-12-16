package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.cec.Ps3Power

enum class QuickAction { FreeMemory, Sleep, Power, Settings, ToggleMode, Ps3 }

/**
 * Стан швидкого меню (LN-14.1). Числа лише для показу: справжні заміри й закриття застосунків
 * робить власник стану. [freedMb] `null` до першої дії «Звільнити памʼять».
 */
@Immutable
data class QuickMenuState(
    val memUsedMb: Int,
    val memTotalMb: Int,
    /** `null`: список ще не відомий (справжній збір фонових застосунків — LN-14.1), рядок не показується. */
    val backgroundApps: List<String>?,
    val estimatedFreeMb: Int,
    val freedMb: Int? = null,
    /** «Розширений» режим: лише в ньому є пункт «Живлення» (LN-14.3). */
    val advancedMode: Boolean = false,
    /** Залишок таймера сну («ще 42 хв») або `null`; підказка в пункті «Живлення» (LN-14.7). */
    val sleepTimerText: String? = null,
    /** Стан PS3 для пункту «Увімкнути/Вимкнути PS3» (LN-26.5); `null` = CEC недоступний чи PS3 не відповідає, пункту немає. */
    val ps3Power: Ps3Power? = null,
)

object QuickMenuLogic {
    /** Підпис пункту PS3: у режимі очікування вмикаємо, увімкнену вимикаємо; `null` — пункт прихований. Однаковий у обох режимах. */
    fun ps3Label(power: Ps3Power?): UiText? = when (power) {
        Ps3Power.Standby -> UiText.res(R.string.home_quick_ps3_on)
        Ps3Power.On -> UiText.res(R.string.home_quick_ps3_off)
        else -> null
    }

    /** Памʼять після «звільнення»: не менше нуля, [freedMb] до 0 приводиться без мінуса. */
    fun usedAfterFree(state: QuickMenuState): Int =
        (state.memUsedMb - (state.freedMb ?: 0).coerceAtLeast(0)).coerceAtLeast(0)

    fun memoryText(usedMb: Int, totalMb: Int): UiText = UiText.res(R.string.home_quick_memory, usedMb, totalMb)

    fun memoryFraction(usedMb: Int, totalMb: Int): Float =
        if (totalMb <= 0) 0f else (usedMb.toFloat() / totalMb).coerceIn(0f, 1f)

    /** `У фоні: YouTube, Chrome, Netflix`; понад [limit] скорочується до «і ще N». */
    fun backgroundText(apps: List<String>, limit: Int = 3): UiText = when {
        apps.isEmpty() -> UiText.res(R.string.home_quick_bg_none)
        apps.size <= limit -> UiText.res(R.string.home_quick_bg_list, apps.joinToString(", "))
        else -> UiText.res(R.string.home_quick_bg_more, apps.take(limit).joinToString(", "), apps.size - limit)
    }

    fun estimateText(mb: Int): UiText = UiText.res(R.string.home_quick_estimate, mb)

    fun freedText(mb: Int): UiText = UiText.res(R.string.home_quick_freed, mb)

    /** «PIN» лише на вході в «Розширений»: повернення в «Простий» PIN не потребує. */
    fun modeTag(advanced: Boolean): String? = if (advanced) null else "PIN"

    fun modeLabel(advanced: Boolean): UiText =
        UiText.res(if (advanced) R.string.home_quick_mode_advanced else R.string.home_quick_mode_simple)

    /** Після успіху друга дія не потрібна: повторне звільнення без змін памʼяті безглузде. */
    fun freeMemoryDone(state: QuickMenuState): Boolean = state.freedMb != null

    /** Чи закривати меню після [action]: «Звільнити памʼять» лишає його відкритим, щоб показати результат. */
    fun closesMenu(action: QuickAction): Boolean = action != QuickAction.FreeMemory
}

/**
 * Закриття меню кнопкою Menu. Меню відкривається на KeyDown, тож KeyUp того самого натискання
 * приходить уже в меню і закривав би його одразу. Закриваємо лише на KeyUp після власного
 * першого KeyDown (повтори утримання, `repeatCount > 0`, не рахуються).
 */
class MenuKeyToggle {
    private var armed = false

    /** Повертає `true`, якщо меню треба закрити. */
    fun onMenuKey(down: Boolean, repeatCount: Int): Boolean {
        if (down) {
            if (repeatCount == 0) armed = true
            return false
        }
        val close = armed
        armed = false
        return close
    }
}
