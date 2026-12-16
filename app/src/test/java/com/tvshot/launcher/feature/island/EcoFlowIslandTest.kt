package com.tvshot.launcher.feature.island

import com.tvshot.launcher.core.data.ecoflow.ChargeState
import com.tvshot.launcher.core.data.ecoflow.LinkState
import com.tvshot.launcher.core.data.ecoflow.PowerSnapshot
import com.tvshot.launcher.core.data.ecoflow.StationNotice
import com.tvshot.launcher.core.data.ecoflow.StationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class EcoFlowIslandTest {
    private fun snap(
        soc: Int? = 80,
        out: Int? = 0,
        state: ChargeState? = ChargeState.IDLE,
        grid: Boolean? = true,
        dsg: Int? = null,
        chg: Int? = null,
        input: Int? = 0,
    ) = PowerSnapshot(
        socPercent = soc, acOutW = out, dcOutW = 0, totalInW = input, totalOutW = out,
        dischargeRemainMin = dsg, chargeRemainMin = chg, fetchedAtMs = 0, gridConnected = grid, chargeState = state,
    )

    @Test
    fun noDataNoItem() {
        assertNull(EcoFlowIsland.item(StationState()))
    }

    @Test
    fun idleStationIsQuietAccent() {
        val item = EcoFlowIsland.item(StationState(snapshot = snap()))!!
        assertEquals("80%", UkText.of(item.compactLabel))
        assertEquals(IslandTone.Accent, item.tone)
        assertEquals(IslandGlyph.Battery, item.glyph)
        assertEquals("очікування", UkText.of(item.subtitle))
        assertEquals(40, item.priority)
    }

    @Test
    fun dischargingShowsWattsAndTimeLeft() {
        val s = snap(out = 120, state = ChargeState.DISCHARGING, grid = false, dsg = 300)
        assertEquals("120 Вт · ще 5 год", UkText.of(EcoFlowIsland.subtitle(s)))
    }

    @Test
    fun chargingShowsBoltAndTimeToFull() {
        val s = snap(state = ChargeState.CHARGING, chg = 80, input = 400)
        val item = EcoFlowIsland.item(StationState(snapshot = s))!!
        assertEquals(IslandGlyph.Bolt, item.glyph)
        assertEquals("заряджається · до повної 1 год 20 хв", UkText.of(item.subtitle))
    }

    @Test
    fun gridLostIsAlertWithPlugIcon() {
        val s = snap(out = 90, state = ChargeState.DISCHARGING, grid = false)
        val item = EcoFlowIsland.item(StationState(snapshot = s, notice = StationNotice(3, StationNotice.Kind.GridLost)))!!
        assertEquals(IslandTone.Alert, item.tone)
        assertEquals(IslandGlyph.PlugOff, item.glyph)
        assertEquals("Світло зникло · 80 %", UkText.of(item.title))
        assertEquals(3, item.expandToken)
        assertEquals(EcoFlowIsland.GRID_EXPAND_MS, item.expandMillis)
    }

    @Test
    fun lowBatteryIsAlertUnlessCharging() {
        assertEquals(IslandTone.Alert, EcoFlowIsland.item(StationState(snapshot = snap(soc = 12, state = ChargeState.DISCHARGING, out = 50)))!!.tone)
        assertEquals(IslandTone.Accent, EcoFlowIsland.item(StationState(snapshot = snap(soc = 12, state = ChargeState.CHARGING, input = 300)))!!.tone)
    }

    @Test
    fun unreachableShowsLastCharge() {
        val item = EcoFlowIsland.item(StationState(link = LinkState(down = true, lastSoc = 64)))!!
        assertEquals("Станція не відповідає", UkText.of(item.title))
        assertEquals("востаннє 64 %", UkText.of(item.subtitle))
        assertEquals("?", UkText.of(item.compactLabel))
    }
}
