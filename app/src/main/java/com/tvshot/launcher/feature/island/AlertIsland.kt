package com.tvshot.launcher.feature.island

import com.tvshot.launcher.core.data.alerts.AlertFormat
import com.tvshot.launcher.core.data.alerts.AlertStatus
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Перетворює стан тривоги на елемент острівця (LN-25.2, район — LN-25.10). */
object AlertIsland {
    const val ID = "alert"
    const val ALERT_EXPAND_MS = 10_000L
    const val CLEAR_EXPAND_MS = 60_000L

    /** Подробиці спокою для фокуса на острівці (LN-25.6): та сама сирена, синя. */
    fun calm(place: String, placeFull: String = place): IslandItem = IslandItem(
        id = ID,
        glyph = IslandGlyph.Siren,
        tone = IslandTone.Calm,
        priority = 0,
        compactLabel = null,
        title = UiText.res(R.string.island_alert_none_title),
        subtitle = UiText.Raw(place),
        description = UiText.res(R.string.island_alert_none_description, placeFull),
        expandToken = 0,
        expandMillis = 0,
    )

    /**
     * [place] — короткий підпис місцевості («Ковельський р-н», «Волинська обл.»), [placeFull] —
     * повна назва для озвучення.
     */
    fun item(status: AlertStatus, place: String, placeFull: String = place): IslandItem? = when (status) {
        AlertStatus.Calm -> null
        is AlertStatus.Active -> {
            val elapsed = AlertFormat.long(status.elapsedMinutes)
            IslandItem(
                id = ID,
                glyph = IslandGlyph.Siren,
                tone = IslandTone.Alert,
                priority = 100,
                compactLabel = AlertFormat.compact(status.elapsedMinutes),
                title = UiText.res(R.string.island_alert_active_title),
                subtitle = UiText.res(R.string.island_alert_active_subtitle, place, elapsed),
                description = UiText.res(R.string.island_alert_active_description, placeFull, elapsed),
                expandToken = status.episode * 2,
                expandMillis = ALERT_EXPAND_MS,
            )
        }
        is AlertStatus.Cleared -> {
            val elapsed = AlertFormat.long(status.durationMinutes)
            IslandItem(
                id = ID,
                glyph = IslandGlyph.Check,
                tone = IslandTone.Accent,
                priority = 90,
                compactLabel = null,
                title = UiText.res(R.string.island_alert_clear_title),
                subtitle = UiText.res(R.string.island_alert_clear_subtitle, elapsed),
                description = UiText.res(R.string.island_alert_clear_description, placeFull, elapsed),
                expandToken = status.episode * 2 + 1,
                expandMillis = CLEAR_EXPAND_MS,
            )
        }
    }
}
