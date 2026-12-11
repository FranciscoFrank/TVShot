package com.tvshot.launcher.feature.lock

import com.tvshot.launcher.core.data.lock.ParentalConfig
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
    data class Unavailable(val message: String) : GateDecision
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
    fun unavailableMessage(next: LocalDateTime?, now: LocalDateTime): String {
        if (next == null) return "Недоступно зараз"
        val time = AccessSchedule.formatMinutes(next.hour * 60 + next.minute)
        val prefix = if (next.toLocalDate() == now.toLocalDate()) "" else "${Weekday.of(next.dayOfWeek).short}, "
        return "Недоступно зараз, доступ з $prefix$time"
    }
}
