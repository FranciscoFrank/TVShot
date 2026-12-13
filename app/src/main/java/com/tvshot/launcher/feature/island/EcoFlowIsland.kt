package com.tvshot.launcher.feature.island

import com.tvshot.launcher.core.data.alerts.AlertFormat
import com.tvshot.launcher.core.data.ecoflow.ChargeState
import com.tvshot.launcher.core.data.ecoflow.PowerSnapshot
import com.tvshot.launcher.core.data.ecoflow.StationNotice
import com.tvshot.launcher.core.data.ecoflow.StationState

/**
 * Станція EcoFlow на острівці (LN-25.3.3). У капсулі — значок і відсоток заряду; на подію
 * («мало заряду», «світло зникло / повернулося», «станція не відповідає») плашка розгортається.
 * Тривога (100) важливіша за будь-що від станції, проблема станції (95) — за звичайний стан (40).
 */
object EcoFlowIsland {
    const val ID = "ecoflow"
    const val LOW_PERCENT = 15
    const val NOTICE_EXPAND_MS = 15_000L
    const val GRID_EXPAND_MS = 60_000L

    fun item(state: StationState): IslandItem? {
        val snap = state.snapshot
        val notice = state.notice
        if (state.link.down) {
            return IslandItem(
                id = ID, glyph = IslandGlyph.Battery, tone = IslandTone.Alert, priority = 95,
                compactLabel = "?",
                title = "Станція не відповідає",
                subtitle = state.link.lastSoc?.let { "востаннє $it %" } ?: "вимкнена чи без Wi-Fi",
                description = "Зарядна станція не відповідає",
                expandToken = notice?.seq ?: 0, expandMillis = NOTICE_EXPAND_MS,
            )
        }
        val soc = snap?.socPercent ?: return null
        val low = soc <= LOW_PERCENT && !snap.isCharging
        val gridLost = snap.gridConnected == false && notice?.kind == StationNotice.Kind.GridLost
        val title = when {
            notice?.kind == StationNotice.Kind.GridLost && snap.gridConnected == false -> "Світло зникло"
            notice?.kind == StationNotice.Kind.GridRestored && snap.gridConnected == true -> "Світло є"
            low -> "Мало заряду"
            notice?.kind == StationNotice.Kind.BatteryFull -> "Станцію заряджено"
            else -> "Станція"
        }
        return IslandItem(
            id = ID,
            glyph = when {
                gridLost -> IslandGlyph.PlugOff
                snap.isCharging -> IslandGlyph.Bolt
                else -> IslandGlyph.Battery
            },
            tone = if (low || gridLost) IslandTone.Alert else IslandTone.Accent,
            priority = if (low || gridLost) 95 else 40,
            compactLabel = "$soc%",
            title = "$title · $soc %",
            subtitle = subtitle(snap),
            description = "Зарядна станція, $soc відсотків, ${subtitle(snap)}",
            expandToken = notice?.seq ?: 0,
            expandMillis = if (notice?.kind == StationNotice.Kind.GridLost || notice?.kind == StationNotice.Kind.GridRestored) {
                GRID_EXPAND_MS
            } else {
                NOTICE_EXPAND_MS
            },
        )
    }

    /** «заряджається · до повної 1 год 20 хв», «120 Вт · ще 5 год», «очікування». */
    fun subtitle(s: PowerSnapshot): String {
        val outW = s.totalOutW ?: listOfNotNull(s.acOutW, s.dcOutW).takeIf { it.isNotEmpty() }?.sum()
        return when {
            s.isCharging -> listOfNotNull(
                "заряджається",
                s.chargeRemainMin?.takeIf { it > 0 }?.let { "до повної ${AlertFormat.long(it.toLong())}" },
            ).joinToString(" · ")
            s.chargeState == ChargeState.DISCHARGING || (outW ?: 0) > 0 -> listOfNotNull(
                outW?.let { "$it Вт" },
                s.dischargeRemainMin?.takeIf { it > 0 }?.let { "ще ${AlertFormat.long(it.toLong())}" },
            ).joinToString(" · ").ifEmpty { "розряджається" }
            else -> "очікування"
        }
    }
}
