package com.tvshot.launcher.feature.home

import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.data.pins.PinRef
import org.junit.Assert.assertEquals
import org.junit.Test

class ResolveTilesTest {
    private fun app(p: String) = AppEntry(p, "$p.Main", p, isLeanback = true, hasBanner = false)

    @Test
    fun dropsUninstalledKeepsOrderAndBuiltins() {
        val apps = listOf(app("a"), app("b"))
        val tiles = resolveTiles(
            listOf(PinRef.Package("b"), PinRef.Builtin(BuiltinId.Cast), PinRef.Package("gone"), PinRef.Package("a")),
            apps,
        )
        assertEquals(
            listOf("app:b", "builtin:cast", "app:a"),
            tiles.map { it.key },
        )
    }
}
