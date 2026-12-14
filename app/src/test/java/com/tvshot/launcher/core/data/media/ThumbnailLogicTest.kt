package com.tvshot.launcher.core.data.media

import com.tvshot.launcher.core.data.media.ThumbnailLogic.CachedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThumbnailLogicTest {
    @Test
    fun keyChangesWithFile() {
        val k = ThumbnailLogic.key("/storage/usb/a.mp4", 100, 1)
        assertEquals(32, k.length)
        assertEquals(k, ThumbnailLogic.key("/storage/usb/a.mp4", 100, 1))
        assertNotEquals(k, ThumbnailLogic.key("/storage/usb/a.mp4", 100, 2))
        assertNotEquals(k, ThumbnailLogic.key("/storage/usb/a.mp4", 101, 1))
        assertNotEquals(k, ThumbnailLogic.key("/storage/usb/b.mp4", 100, 1))
    }

    @Test
    fun frameAtTenPercentCappedAtMinute() {
        assertEquals(6_000_000L, ThumbnailLogic.frameTimeUs(60_000))
        assertEquals(60_000_000L, ThumbnailLogic.frameTimeUs(2 * 3600_000L))
        assertEquals(3_000_000L, ThumbnailLogic.frameTimeUs(0))
    }

    @Test
    fun evictsOldestUntilUnderCap() {
        val files = listOf(
            CachedFile("new", 40, lastUsedMs = 30),
            CachedFile("old", 40, lastUsedMs = 10),
            CachedFile("mid", 40, lastUsedMs = 20),
        )
        assertEquals(listOf("old"), ThumbnailLogic.toEvict(files, capBytes = 80))
        assertEquals(listOf("old", "mid"), ThumbnailLogic.toEvict(files, capBytes = 50))
        assertTrue(ThumbnailLogic.toEvict(files, capBytes = 120).isEmpty())
    }
}
