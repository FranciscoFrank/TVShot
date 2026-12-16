package com.tvshot.launcher.feature.settings.system.apps

import com.tvshot.launcher.core.i18n.UkText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.PackageSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppsLogicTest {
    private val own = "com.tvshot.launcher"

    private fun row(
        pkg: String,
        label: String = pkg,
        system: Boolean = false,
        enabled: Boolean = true,
        launcher: Boolean = true,
        stopped: Boolean = false,
    ) = AppRow(pkg, label, "1.0", system, enabled, launcher, stopped, apkBytes = 1_000_000)

    private val rows = listOf(
        row("a.netflix", "Netflix"),
        row("b.smarttube", "SmartTube"),
        row("c.gms", "Google Play", system = true),
        row("d.provider", "Провайдер", system = true, launcher = false),
        row("e.mbox", "MboxLauncher", system = true, enabled = false),
    )

    @Test
    fun `simple mode hides system packages without launcher`() {
        val simple = AppsLogic.visible(rows, AppFilter.All, advanced = false).map { it.packageName }
        assertFalse("d.provider" in simple)
        assertEquals(4, simple.size)
        assertEquals(5, AppsLogic.visible(rows, AppFilter.All, advanced = true).size)
    }

    @Test
    fun `filters pick installed system and disabled`() {
        assertEquals(listOf("a.netflix", "b.smarttube"), AppsLogic.visible(rows, AppFilter.Installed, true).map { it.packageName })
        assertEquals(3, AppsLogic.visible(rows, AppFilter.System, true).size)
        assertEquals(listOf("e.mbox"), AppsLogic.visible(rows, AppFilter.Disabled, true).map { it.packageName })
    }

    @Test
    fun `counts follow listed rows`() {
        val listed = rows.filter { AppsLogic.isListed(it, advanced = false) }
        val counts = AppsLogic.counts(listed)
        assertEquals(4, counts[AppFilter.All])
        assertEquals(2, counts[AppFilter.Installed])
        assertEquals(2, counts[AppFilter.System])
        assertEquals(1, counts[AppFilter.Disabled])
        assertEquals(
            UiText.res(R.string.system_apps_chip_label, UiText.res(R.string.system_apps_filter_all), 4),
            AppsLogic.chipLabel(AppFilter.All, counts),
        )
    }

    @Test
    fun `sorted by label ignoring case`() {
        val r = listOf(row("x", "beta"), row("y", "Alpha"), row("z", "Гамма"), row("w", "Бета"))
        assertEquals(listOf("Alpha", "beta", "Бета", "Гамма"), AppsLogic.visible(r, AppFilter.All, true).map { it.label })
    }

    @Test
    fun `initials use two words or two letters`() {
        assertEquals("Gp", AppsLogic.initials("Google Play"))
        assertEquals("Ne", AppsLogic.initials("NETFLIX"))
        assertEquals("S", AppsLogic.initials("s"))
        assertEquals("?", AppsLogic.initials("  "))
    }

    @Test
    fun `protected and own packages cannot be removed or disabled`() {
        assertFalse(AppsLogic.canUninstall(row(own), own))
        assertFalse(AppsLogic.canUninstall(row("a", system = true), own))
        assertTrue(AppsLogic.canUninstall(row("a"), own))
        assertFalse(AppsLogic.canToggleEnabled(row("com.android.launcher", system = true), own))
        assertFalse(AppsLogic.canToggleEnabled(row("com.droidlogic.mboxlauncher", system = true), own))
        assertFalse(AppsLogic.canToggleEnabled(row(own), own))
        assertTrue(AppsLogic.canToggleEnabled(row("com.android.music", system = true), own))
        assertFalse(AppsLogic.canClearData(row("com.android.vending", system = true), own))
        assertFalse(AppsLogic.canForceStop(row(own), own))
    }

    @Test
    fun `simple mode keeps only safe actions`() {
        val simple = AppsLogic.gridActions(row("a"), AppPermissions(), advanced = false, ownPackage = own).map { it.action }
        assertEquals(listOf(AppAction.Open, AppAction.ClearCache, AppAction.Permissions), simple)
        val adv = AppsLogic.gridActions(row("a"), AppPermissions(), advanced = true, ownPackage = own).map { it.action }
        assertEquals(
            listOf(AppAction.Open, AppAction.Stop, AppAction.ClearCache, AppAction.ClearData, AppAction.Permissions, AppAction.Disable),
            adv,
        )
    }

    @Test
    fun `disabled app offers enable and no open`() {
        val acts = AppsLogic.gridActions(row("e", system = true, enabled = false), AppPermissions(toggleEnabled = true), true, own)
        assertFalse(acts.any { it.action == AppAction.Open })
        assertEquals(true, acts.first { it.action == AppAction.Enable }.direct)
    }

    @Test
    fun `parental lock hides open`() {
        val acts = AppsLogic.gridActions(row("a"), AppPermissions(), true, own, launchBlocked = true)
        assertFalse(acts.any { it.action == AppAction.Open })
    }

    @Test
    fun `direct flag follows permissions`() {
        val none = AppsLogic.gridActions(row("a"), AppPermissions(), true, own)
        assertEquals(false, none.first { it.action == AppAction.Stop }.direct)
        assertNull(none.first { it.action == AppAction.Open }.direct)
        assertTrue(AppsLogic.hasRoutedActions(none))
        val all = AppsLogic.gridActions(row("a"), AppPermissions(true, true, true, true), true, own)
        assertFalse(AppsLogic.hasRoutedActions(all))
    }

    @Test
    fun `run state text`() {
        val r = row("a")
        val running = UiText.res(R.string.system_apps_state_running)
        assertEquals(running, AppsLogic.runState(r, running = true, canSeeAllProcesses = false))
        assertEquals(UiText.res(R.string.system_apps_state_not_running), AppsLogic.runState(r, running = false, canSeeAllProcesses = true))
        assertNull(AppsLogic.runState(r, running = false, canSeeAllProcesses = false))
        assertEquals(UiText.res(R.string.system_apps_state_stopped), AppsLogic.runState(row("a", stopped = true), false, false))
        assertEquals(UiText.res(R.string.system_apps_state_disabled), AppsLogic.runState(row("a", enabled = false), true, true))
        assertEquals(
            UiText.res(R.string.system_join_2, UiText.res(R.string.system_apps_version, "1.0"), running),
            AppsLogic.subtitle(r, running),
        )
        assertEquals(UiText.res(R.string.system_apps_version, "1.0"), AppsLogic.subtitle(r, null))
        assertEquals(UiText.res(R.string.system_apps_version_unknown), AppsLogic.subtitle(r.copy(versionName = null), null))
    }

    @Test
    fun `size text pending failed and loaded`() {
        val size = PackageSize(codeBytes = 86L * 1024 * 1024, dataBytes = 210L * 1024 * 1024, cacheBytes = 120L * 1024 * 1024)
        assertEquals("416 МБ", UkText.uk(AppsLogic.rowSize(size, false, 0)))
        assertEquals("…", UkText.uk(AppsLogic.rowSize(null, false, 0)))
        assertEquals("—", UkText.uk(AppsLogic.rowSize(null, true, 0)))
        assertEquals("≈ 1 МБ", UkText.uk(AppsLogic.rowSize(null, true, 1_048_576)))
        assertEquals(
            listOf(
                UiText.res(R.string.system_apps_size_app) to "86 МБ",
                UiText.res(R.string.system_apps_size_data) to "210 МБ",
                UiText.res(R.string.system_apps_size_cache) to "120 МБ",
            ),
            AppsLogic.sizeLines(size, false, 0).map { (k, v) -> k to UkText.uk(v) },
        )
        assertEquals("—", UkText.uk(AppsLogic.sizeLines(null, true, 0)[1].second))
    }

    @Test
    fun `tag prefers disabled over system`() {
        assertEquals(UiText.res(R.string.system_apps_state_disabled), AppsLogic.tag(row("a", system = true, enabled = false)))
        assertEquals(UiText.res(R.string.system_apps_tag_system), AppsLogic.tag(row("a", system = true)))
        assertNull(AppsLogic.tag(row("a")))
    }
}
