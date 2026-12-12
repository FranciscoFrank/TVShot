package com.tvshot.launcher.feature.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FileOpsLogicTest {
    @Test fun simpleModeOnlyAllowsCopy() {
        assertEquals(listOf(FileAction.Copy), FileOpsLogic.menuActions(advanced = false))
        assertEquals(FileAction.entries, FileOpsLogic.menuActions(advanced = true))
    }

    @Test fun percentIsClamped() {
        assertEquals(0, FileOpsLogic.percent(FileProgress("c", "a")))
        assertEquals(50, FileOpsLogic.percent(FileProgress("c", "a", 50, 100)))
        assertEquals(100, FileOpsLogic.percent(FileProgress("c", "a", 300, 100)))
    }

    @Test fun neighborPrefersNextThenPrevious() {
        val ids = listOf("a", "b", "c")
        assertEquals("c", FileOpsLogic.neighbor(ids, "b"))
        assertEquals("b", FileOpsLogic.neighbor(ids, "c"))
        assertNull(FileOpsLogic.neighbor(listOf("a"), "a"))
        assertNull(FileOpsLogic.neighbor(ids, "z"))
    }

    @Test fun clipTitleNamesTheAction() {
        assertEquals("Копіювання «x»", FileOpsLogic.clipTitle(FileClip("/p/x", "x", move = false)))
        assertEquals("Переміщення «x»", FileOpsLogic.clipTitle(FileClip("/p/x", "x", move = true)))
    }
}
