package com.tvshot.launcher.feature.island

import com.tvshot.launcher.core.data.alerts.AlertFormat
import com.tvshot.launcher.core.data.ecoflow.ChargeState
import com.tvshot.launcher.core.data.ecoflow.PowerSnapshot
import com.tvshot.launcher.core.data.ecoflow.StationNotice
import com.tvshot.launcher.core.data.ecoflow.StationState
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.joinedDot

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
                compactLabel = UiText.Raw("?"),
                title = UiText.res(R.string.island_eco_down_title),
                subtitle = state.link.lastSoc?.let { UiText.res(R.string.island_eco_last_soc, it) } ?: UiText.res(R.string.island_eco_offline),
                description = UiText.res(R.string.island_eco_down_description),
                expandToken = notice?.seq ?: 0, expandMillis = NOTICE_EXPAND_MS,
            )
        }
        val soc = snap?.socPercent ?: return null
        val low = soc <= LOW_PERCENT && !snap.isCharging
        val gridLost = snap.gridConnected == false && notice?.kind == StationNotice.Kind.GridLost
        val title = when {
            notice?.kind == StationNotice.Kind.GridLost && snap.gridConnected == false -> UiText.res(R.string.island_eco_grid_lost)
            notice?.kind == StationNotice.Kind.GridRestored && snap.gridConnected == true -> UiText.res(R.string.island_eco_grid_restored)
            low -> UiText.res(R.string.island_eco_low)
            notice?.kind == StationNotice.Kind.BatteryFull -> UiText.res(R.string.island_eco_full)
            else -> UiText.res(R.string.island_eco_default)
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
            compactLabel = UiText.res(R.string.island_eco_compact, soc),
            title = UiText.res(R.string.island_eco_title_soc, title, soc),
            subtitle = subtitle(snap),
            description = UiText.res(R.string.island_eco_description, soc, subtitle(snap)),
            expandToken = notice?.seq ?: 0,
            expandMillis = if (notice?.kind == StationNotice.Kind.GridLost || notice?.kind == StationNotice.Kind.GridRestored) {
                GRID_EXPAND_MS
            } else {
                NOTICE_EXPAND_MS
            },
        )
    }

    /** «заряджається · до повної 1 год 20 хв», «120 Вт · ще 5 год», «очікування». */
    fun subtitle(s: PowerSnapshot): UiText {
        val outW = s.totalOutW ?: listOfNotNull(s.acOutW, s.dcOutW).takeIf { it.isNotEmpty() }?.sum()
        return when {
            s.isCharging -> listOfNotNull(
                UiText.res(R.string.island_eco_charging),
                s.chargeRemainMin?.takeIf { it > 0 }?.let { UiText.res(R.string.island_eco_until_full, AlertFormat.long(it.toLong())) },
            ).joinedDot()!!
            s.chargeState == ChargeState.DISCHARGING || (outW ?: 0) > 0 -> listOfNotNull(
                outW?.let { UiText.res(R.string.island_eco_watts, it) },
                s.dischargeRemainMin?.takeIf { it > 0 }?.let { UiText.res(R.string.island_eco_remaining, AlertFormat.long(it.toLong())) },
            ).joinedDot() ?: UiText.res(R.string.island_eco_discharging)
            else -> UiText.res(R.string.island_eco_idle)
        }
    }
}
