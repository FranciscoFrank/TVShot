package com.tvshot.launcher.core.data.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppListLogicTest {
    private fun app(pkg: String, label: String, leanback: Boolean = false, activity: String = "$pkg.Main") =
        AppEntry(pkg, activity, label, leanback, hasBanner = false)

    private val cmp: Comparator<String> = String.CASE_INSENSITIVE_ORDER

    @Test
    fun prefersLeanbackOverLauncherRegardlessOfOrder() {
        val a = app("p", "P", leanback = false, activity = "p.Phone")
        val b = app("p", "P", leanback = true, activity = "p.Tv")
        assertEquals("p.Tv", buildAppList(listOf(a, b), emptySet(), cmp).single().activityName)
        assertEquals("p.Tv", buildAppList(listOf(b, a), emptySet(), cmp).single().activityName)
    }

    @Test
    fun keepsFirstWhenSameKind() {
        val a = app("p", "P", activity = "p.A")
        val b = app("p", "P", activity = "p.B")
        assertEquals("p.A", buildAppList(listOf(a, b), emptySet(), cmp).single().activityName)
    }

    @Test
    fun excludesOwnPackages() {
        val list = listOf(app("com.tvshot.launcher", "TV"), app("com.tvshot.launcher.debug", "TV"), app("x", "X"))
        assertEquals(listOf("x"), buildAppList(list, OwnPackages, cmp).map { it.packageName })
    }

    @Test
    fun sortsByLabelThenPackage() {
        val list = listOf(app("c", "beta"), app("b", "Alpha"), app("a", "alpha"), app("d", "Zeta"))
        assertEquals(listOf("a", "b", "c", "d"), buildAppList(list, emptySet(), cmp).map { it.packageName })
    }

    @Test
    fun usesGivenComparator() {
        val list = listOf(app("a", "a"), app("b", "b"))
        val reversed = buildAppList(list, emptySet(), cmp.reversed())
        assertEquals(listOf("b", "a"), reversed.map { it.packageName })
    }

    @Test
    fun emptyInput() {
        assertEquals(emptyList<AppEntry>(), buildAppList(emptyList(), OwnPackages, cmp))
    }
}
