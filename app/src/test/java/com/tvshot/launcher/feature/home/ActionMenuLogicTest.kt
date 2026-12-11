package com.tvshot.launcher.feature.home

import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.pins.BuiltinId
import org.junit.Assert.assertEquals
import org.junit.Test

class ActionMenuLogicTest {
    private fun app(p: String, system: Boolean = false) =
        AppEntry(p, "$p.Main", p, isLeanback = true, hasBanner = false, isSystem = system)

    private fun actions(
        origin: TileOrigin,
        builtin: Boolean = false,
        pinned: Boolean = false,
        system: Boolean = false,
        count: Int = 3,
    ) = availableActions(origin, builtin, pinned, system, count)

    @Test
    fun gridAppCanBePinnedHiddenInspectedAndUninstalled() {
        assertEquals(
            listOf(TileAction.Open, TileAction.Pin, TileAction.Hide, TileAction.Info, TileAction.Uninstall),
            actions(TileOrigin.Grid),
        )
    }

    @Test
    fun gridAppAlreadyPinnedOffersUnpinButNoMove() {
        assertEquals(
            listOf(TileAction.Open, TileAction.Unpin, TileAction.Hide, TileAction.Info, TileAction.Uninstall),
            actions(TileOrigin.Grid, pinned = true),
        )
    }

    @Test
    fun pinnedRowAppHasMoveWhenThereIsSomethingToSwapWith() {
        assertEquals(
            listOf(
                TileAction.Open, TileAction.Unpin, TileAction.Move,
                TileAction.Hide, TileAction.Info, TileAction.Uninstall,
            ),
            actions(TileOrigin.PinnedRow, pinned = true),
        )
        assertEquals(
            false,
            TileAction.Move in actions(TileOrigin.PinnedRow, pinned = true, count = 1),
        )
    }

    @Test
    fun systemAppsCannotBeUninstalled() {
        assertEquals(false, TileAction.Uninstall in actions(TileOrigin.Grid, system = true))
        assertEquals(true, TileAction.Info in actions(TileOrigin.Grid, system = true))
    }

    @Test
    fun builtinTilesOnlyOpenUnpinAndMove() {
        assertEquals(
            listOf(TileAction.Open, TileAction.Unpin, TileAction.Move),
            actions(TileOrigin.PinnedRow, builtin = true, pinned = true),
        )
    }

    @Test
    fun actionsForUsesPinnedListAndSystemFlag() {
        val sys = app("sys", system = true)
        val pinned = listOf<HomeTile>(HomeTile.App(sys), HomeTile.Builtin(BuiltinId.Cast))
        assertEquals(
            listOf(TileAction.Open, TileAction.Unpin, TileAction.Move, TileAction.Hide, TileAction.Info),
            actionsFor(MenuTarget(TileOrigin.PinnedRow, HomeTile.App(sys)), pinned),
        )
        assertEquals(
            listOf(TileAction.Open, TileAction.Pin, TileAction.Hide, TileAction.Info, TileAction.Uninstall),
            actionsFor(MenuTarget(TileOrigin.Grid, HomeTile.App(app("x"))), pinned),
        )
    }

    @Test
    fun focusKeyMatchesTileKeys() {
        val tile = HomeTile.App(app("x"))
        assertEquals("app:x", MenuTarget(TileOrigin.PinnedRow, tile).focusKey)
        assertEquals("grid:x", MenuTarget(TileOrigin.Grid, tile).focusKey)
    }
}

class SimpleModeActionMenuTest {
    @Test
    fun simpleModeKeepsOnlyInfoForApps() {
        assertEquals(
            listOf(TileAction.Info),
            availableActions(TileOrigin.Grid, false, false, false, 3, advanced = false),
        )
    }

    @Test
    fun simpleModeHasNoActionsForBuiltins() {
        assertEquals(
            emptyList<TileAction>(),
            availableActions(TileOrigin.PinnedRow, true, true, false, 3, advanced = false),
        )
    }
}
