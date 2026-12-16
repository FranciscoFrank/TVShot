package com.tvshot.launcher.core.system

import com.tvshot.launcher.feature.settings.StockAppRow
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import com.tvshot.launcher.feature.settings.stockSubtitle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StockAppsTest {
    @Test
    fun fallbackLauncherAndSettingsAreProtected() {
        assertTrue(StockApps.isProtected("com.android.launcher"))
        assertTrue(StockApps.isProtected("com.android.tv.settings"))
        assertTrue(StockApps.isProtected("com.tvshot.launcher"))
    }

    @Test
    fun catalogNeverListsProtectedPackages() {
        assertTrue(StockApps.catalog.none { StockApps.isProtected(it.pkg) })
        assertEquals(StockApps.catalog.size, StockApps.catalog.map { it.pkg }.toSet().size)
    }

    @Test
    fun toggleNeedsPermissionAndInstalledPackage() {
        assertTrue(StockApps.canToggle("com.android.music", StockAppState.Enabled, permitted = true))
        assertFalse(StockApps.canToggle("com.android.music", StockAppState.Enabled, permitted = false))
        assertFalse(StockApps.canToggle("com.android.music", StockAppState.Missing, permitted = true))
        assertFalse(StockApps.canToggle("com.android.launcher", StockAppState.Enabled, permitted = true))
    }

    @Test
    fun subtitleShowsState() {
        val app = StockApps.catalog.first()
        assertEquals(UiText.res(R.string.settings_stock_missing), stockSubtitle(StockAppRow(app, StockAppState.Missing, false)))
        assertEquals(
            UiText.res(R.string.settings_stock_disabled_replaced_by, app.replacement),
            stockSubtitle(StockAppRow(app, StockAppState.Disabled, true)),
        )
    }
}
