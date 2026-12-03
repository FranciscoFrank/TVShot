package com.tvshot.launcher.core.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThermalParserTest {

    /** Рядки формату `zoneN type temp`, знятого з приставки. */
    private fun zonesFromFixture(): List<ThermalZone> =
        SystemTestData.fixtureText("thermal.txt").lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { line ->
                val (_, type, temp) = line.split(' ')
                ThermalZone(type = type, rawTemp = temp.toLong())
            }
            .toList()

    @Test
    fun deviceZoneIsMillidegrees() {
        // На приставці: soc_thermal 59000 → 59 °C.
        assertEquals(59f, ThermalParser.cpuTempC(zonesFromFixture())!!, 0.001f)
    }

    @Test
    fun plainDegreesAreNotDivided() {
        assertEquals(47f, ThermalParser.toCelsius(47)!!, 0.001f)
    }

    @Test
    fun millidegreesAreDivided() {
        assertEquals(61.5f, ThermalParser.toCelsius(61_500)!!, 0.001f)
    }

    @Test
    fun implausibleValueGivesNull() {
        assertNull(ThermalParser.toCelsius(500_000))
    }

    @Test
    fun cpuZonePreferredOverSocAndThermal() {
        val zones = listOf(
            ThermalZone("thermal-fan", 30_000),
            ThermalZone("soc_thermal", 59_000),
            ThermalZone("cpu-thermal", 61_000),
        )
        assertEquals(61f, ThermalParser.cpuTempC(zones)!!, 0.001f)
    }

    @Test
    fun noMatchingZoneGivesNull() {
        assertNull(ThermalParser.cpuTempC(listOf(ThermalZone("battery", 30_000))))
        assertNull(ThermalParser.cpuTempC(emptyList()))
    }
}
