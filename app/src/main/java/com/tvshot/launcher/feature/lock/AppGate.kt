package com.tvshot.launcher.feature.lock

import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.lock.ParentalConfig
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.settings.AccessSchedule
import com.tvshot.launcher.feature.settings.Weekday
import java.time.LocalDateTime

/** Що робити, коли користувач запускає застосунок з лаунчера (LN-15). */
sealed interface GateDecision {
    /** Запускати одразу. */
    data object Allow : GateDecision

    /** Спершу PIN. */
    data object NeedPin : GateDecision

    /** Поза розкладом: запуск закрито, PIN може дозволити. [message] — текст для екрана PIN. */
    data class Unavailable(val message: UiText) : GateDecision
}

/** Чиста логіка воріт запуску. Зручність, а не захист: див. LN-15.3. */
object AppGate {
    fun decide(
        config: ParentalConfig,
        pinSet: Boolean,
        packageName: String,
        now: LocalDateTime,
        graceActive: Boolean,
    ): GateDecision {
        if (!config.isLocked(packageName) || !pinSet || graceActive) return GateDecision.Allow
        if (!config.scheduleEnabled) return GateDecision.NeedPin
        val schedule = AccessSchedule(config.dayMask, config.startMinutes, config.endMinutes)
        if (schedule.allows(now)) return GateDecision.Allow
        return GateDecision.Unavailable(unavailableMessage(schedule.nextStart(now), now))
    }

    /** «Недоступно зараз, доступ з 16:00»; на інший день додається день тижня. */
    fun unavailableMessage(next: LocalDateTime?, now: LocalDateTime): UiText {
        if (next == null) return UiText.res(R.string.lock_gate_unavailable)
        val time = AccessSchedule.formatMinutes(next.hour * 60 + next.minute)
        if (next.toLocalDate() == now.toLocalDate()) return UiText.res(R.string.lock_gate_unavailable_from_time, time)
        // Weekday.short is a settings type (Ukrainian text until the settings migration).
        return UiText.res(R.string.lock_gate_unavailable_from_day, UiText.Raw(Weekday.of(next.dayOfWeek).short), time)
    }
}
