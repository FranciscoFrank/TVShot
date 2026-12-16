package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.i18n.TestDateNames
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.backup.AlertsSection
import com.tvshot.launcher.core.data.backup.AppearanceSection
import com.tvshot.launcher.core.data.backup.BackupDocument
import com.tvshot.launcher.core.data.backup.CitySection
import com.tvshot.launcher.core.data.backup.WeatherSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPreviewTest {
    private fun text(id: Int) = UiText.res(id)
    private fun transition(from: Int, to: Int) = UiText.res(R.string.settings_backup_transition, text(from), text(to))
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
        assertEquals(transition(R.string.settings_backup_off, R.string.settings_backup_on), c[text(R.string.settings_backup_change_alerts)])
        assertEquals(transition(R.string.settings_backup_on, R.string.settings_backup_off), c[text(R.string.settings_backup_change_calm_siren)])
    }

    @Test
    fun alerts_otherRegion() {
        val cur = current.copy(alerts = AlertsSection(true, "12", null, true))
        val c = BackupPreview.build(cur, cur.copy(alerts = AlertsSection(true, "7", null, true))).associate { it.title to it.value }
        assertEquals(text(R.string.settings_backup_alert_region_other), c[text(R.string.settings_backup_change_alert_region)])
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
        assertEquals(transition(R.string.settings_theme_light, R.string.settings_theme_dark), c[text(R.string.settings_backup_change_theme)])
        assertEquals(UiText.plural(R.plurals.settings_backup_apps_added, 3), c[text(R.string.settings_backup_change_pinned)])
        assertEquals(UiText.res(R.string.settings_backup_transition, 2, 5), c[text(R.string.settings_backup_change_hidden)])
        assertEquals(3, c.size)
    }

    @Test
    fun reorderedPins_reported() {
        val c = BackupPreview.build(current, current.copy(pinned = listOf("b", "a")))
        assertEquals(text(R.string.settings_backup_list_other_order), c.single().value)
    }

    @Test
    fun swappedHidden_reported() {
        val c = BackupPreview.build(current, current.copy(hiddenApps = listOf("h1", "zz")))
        assertEquals(text(R.string.settings_backup_list_other), c.single().value)
    }

    @Test
    fun weatherAndUnknownEnumsIgnored() {
        val incoming = current.copy(
            appearance = AppearanceSection(theme = "Neon"),
            weather = WeatherSection(CitySection("Львів", "", 1.0, 2.0), enabled = null, fahrenheit = true),
        )
        val c = BackupPreview.build(current, incoming).associate { it.title to it.value }
        assertEquals(UiText.res(R.string.settings_backup_transition, UiText.Raw("Київ"), UiText.Raw("Львів")), c[text(R.string.settings_backup_change_city)])
        assertEquals(UiText.res(R.string.settings_backup_transition, UiText.Raw("°C"), UiText.Raw("°F")), c[text(R.string.settings_backup_change_degrees)])
        assertEquals(2, c.size)
    }

    @Test
    fun dateLabel_usesGenitiveMonth() {
        val millis = java.time.LocalDateTime.of(2026, 12, 5, 9, 7).atZone(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals("5 грудня, 09:07", backupDateLabel(millis, TestDateNames.uk, java.time.ZoneOffset.UTC))
    }
}
