package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.i18n.TestDateNames
import com.tvshot.launcher.core.data.backup.AlertsSection
import com.tvshot.launcher.core.data.backup.AppearanceSection
import com.tvshot.launcher.core.data.backup.BackupDocument
import com.tvshot.launcher.core.data.backup.CitySection
import com.tvshot.launcher.core.data.backup.WeatherSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPreviewTest {
    private val current = BackupDocument(
        schemaVersion = 1,
        appearance = AppearanceSection("Light", "Olive", "Light", true, "Simple"),
        pinned = listOf("a", "b"),
        hiddenApps = listOf("h1", "h2"),
        weather = WeatherSection(CitySection("Київ", "", 50.0, 30.0), true, false),
    )

    @Test
    fun identical_noChanges() {
        assertTrue(BackupPreview.build(current, current).isEmpty())
    }

    @Test
    fun alerts_turnOnAndCalmDot() {
        val cur = current.copy(alerts = AlertsSection(false, null, null, true))
        val c = BackupPreview.build(cur, cur.copy(alerts = AlertsSection(true, "12", null, false))).associate { it.title to it.value }
        assertEquals("вимкнено → увімкнено", c["Тривоги"])
        assertEquals("увімкнено → вимкнено", c["Сирена в спокої"])
    }

    @Test
    fun alerts_otherRegion() {
        val cur = current.copy(alerts = AlertsSection(true, "12", null, true))
        val c = BackupPreview.build(cur, cur.copy(alerts = AlertsSection(true, "7", null, true))).associate { it.title to it.value }
        assertEquals("інший", c["Регіон тривог"])
        assertEquals(1, c.size)
    }

    @Test
    fun missingSections_noChanges() {
        assertTrue(BackupPreview.build(current, BackupDocument(1)).isEmpty())
    }

    @Test
    fun themeAndPinsAndHidden() {
        val incoming = current.copy(
            appearance = AppearanceSection(theme = "Dark"),
            pinned = listOf("a", "b", "c", "d", "e"),
            hiddenApps = listOf("h1", "h2", "h3", "h4", "h5"),
        )
        val c = BackupPreview.build(current, incoming).associate { it.title to it.value }
        assertEquals("Світла → Темна", c["Тема"])
        assertEquals("+3 застосунки", c["«Головне»"])
        assertEquals("2 → 5", c["Приховані застосунки"])
        assertEquals(3, c.size)
    }

    @Test
    fun reorderedPins_reported() {
        val c = BackupPreview.build(current, current.copy(pinned = listOf("b", "a")))
        assertEquals("інший склад чи порядок", c.single().value)
    }

    @Test
    fun swappedHidden_reported() {
        val c = BackupPreview.build(current, current.copy(hiddenApps = listOf("h1", "zz")))
        assertEquals("інший склад", c.single().value)
    }

    @Test
    fun weatherAndUnknownEnumsIgnored() {
        val incoming = current.copy(
            appearance = AppearanceSection(theme = "Neon"),
            weather = WeatherSection(CitySection("Львів", "", 1.0, 2.0), enabled = null, fahrenheit = true),
        )
        val c = BackupPreview.build(current, incoming).associate { it.title to it.value }
        assertEquals("Київ → Львів", c["Місто погоди"])
        assertEquals("°C → °F", c["Градуси"])
        assertEquals(2, c.size)
    }

    @Test
    fun dateLabel_usesGenitiveMonth() {
        val millis = java.time.LocalDateTime.of(2026, 12, 5, 9, 7).atZone(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals("5 грудня, 09:07", backupDateLabel(millis, TestDateNames.uk, java.time.ZoneOffset.UTC))
    }
}
