package com.tvshot.launcher.feature.island

import com.tvshot.launcher.core.data.alerts.AlertFormat
import com.tvshot.launcher.core.data.alerts.AlertRegions
import com.tvshot.launcher.core.data.alerts.AlertStatus

/** Перетворює стан тривоги на елемент острівця (LN-25.2). */
object AlertIsland {
    const val ID = "alert"
    const val ALERT_EXPAND_MS = 10_000L
    const val CLEAR_EXPAND_MS = 60_000L

    fun item(status: AlertStatus, region: String): IslandItem? = when (status) {
        AlertStatus.Calm -> null
        is AlertStatus.Active -> {
            val elapsed = AlertFormat.long(status.elapsedMinutes)
            IslandItem(
                id = ID,
                glyph = IslandGlyph.Siren,
                tone = IslandTone.Alert,
                priority = 100,
                compactLabel = AlertFormat.compact(status.elapsedMinutes),
                title = "Повітряна тривога",
                subtitle = "${AlertRegions.shortName(region)} · $elapsed",
                description = "Повітряна тривога, $region, $elapsed",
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
                title = "Відбій тривоги",
                subtitle = "тривала $elapsed",
                description = "Відбій тривоги, $region, тривала $elapsed",
                expandToken = status.episode * 2 + 1,
                expandMillis = CLEAR_EXPAND_MS,
            )
        }
    }
}
