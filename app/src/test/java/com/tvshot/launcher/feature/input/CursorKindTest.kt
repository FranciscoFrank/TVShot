package com.tvshot.launcher.feature.input

import com.tvshot.launcher.core.design.HintKind
import org.junit.Assert.assertEquals
import org.junit.Test

class CursorKindTest {
    @Test
    fun busyOverridesElementKind() {
        assertEquals(CursorKind.Waiting, cursorKindFor(null, busy = true))
        assertEquals(CursorKind.Waiting, cursorKindFor(HintKind.Tile, busy = true))
    }

    @Test
    fun cursorFollowsElementUnderPointer() {
        assertEquals(CursorKind.Normal, cursorKindFor(null))
        assertEquals(CursorKind.OverText, cursorKindFor(HintKind.TextField))
        assertEquals(CursorKind.OverButton, cursorKindFor(HintKind.Tile))
        assertEquals(CursorKind.OverButton, cursorKindFor(HintKind.Toggle))
    }
}
