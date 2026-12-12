package com.tvshot.launcher.feature.radio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipLogicTest {
    private fun entry(video: String, song: String = "s") = TrackEntry("21:00:00", "a", song, video)

    @Test fun validIds() {
        assertTrue(ClipLogic.isValidId("dQw4w9WgXcQ"))
        assertTrue(ClipLogic.isValidId("a-b_c-d_e-f"))
    }

    @Test fun invalidIds() {
        assertFalse(ClipLogic.isValidId(null))
        assertFalse(ClipLogic.isValidId(""))
        assertFalse(ClipLogic.isValidId("short"))
        assertFalse(ClipLogic.isValidId("dQw4w9WgXcQ1"))
        assertFalse(ClipLogic.isValidId("dQw4w9WgXc "))
        assertFalse(ClipLogic.isValidId("dQw4w9Wg&c="))
    }

    @Test fun urlIsWatchLink() {
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", ClipLogic.url("dQw4w9WgXcQ"))
    }

    @Test fun stablePreferredOverBetaAndOthers() {
        val handlers = listOf("com.other", ClipLogic.SMARTTUBE_BETA, ClipLogic.SMARTTUBE_STABLE)
        assertEquals(ClipLogic.SMARTTUBE_STABLE, ClipLogic.choosePackage(handlers, "own"))
    }

    @Test fun betaWhenNoStable() {
        assertEquals(ClipLogic.SMARTTUBE_BETA, ClipLogic.choosePackage(listOf("com.other", ClipLogic.SMARTTUBE_BETA), "own"))
    }

    @Test fun anyOtherHandlerButNotOwn() {
        assertEquals("com.other", ClipLogic.choosePackage(listOf("own", "com.other"), "own"))
        assertNull(ClipLogic.choosePackage(listOf("own"), "own"))
        assertNull(ClipLogic.choosePackage(emptyList(), "own"))
    }

    @Test fun pickUsesCurrentTrack() {
        val onAir = OnAir(entry("dQw4w9WgXcQ"), listOf(entry("aaaaaaaaaaa")))
        assertEquals("dQw4w9WgXcQ", ClipLogic.pick(onAir)?.video)
    }

    @Test fun pickHidesWhenCurrentHasNoVideo() {
        assertNull(ClipLogic.pick(OnAir(entry(""), listOf(entry("aaaaaaaaaaa")))))
    }

    @Test fun pickFallsBackToLastPlayedInStationBreak() {
        assertEquals("aaaaaaaaaaa", ClipLogic.pick(OnAir(null, listOf(entry("aaaaaaaaaaa"))))?.video)
        assertNull(ClipLogic.pick(OnAir(null, emptyList())))
        assertNull(ClipLogic.pick(null))
    }
}
