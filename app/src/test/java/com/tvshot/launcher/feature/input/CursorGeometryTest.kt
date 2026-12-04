package com.tvshot.launcher.feature.input

import org.junit.Assert.assertEquals
import org.junit.Test

class CursorGeometryTest {
    @Test
    fun hotspotIsCenterOfBox() {
        assertEquals(28f, CursorGeometry.BOX / 2f, 0f)
        assertEquals(-28f, CursorGeometry.topLeft(0f, 56f), 0f)
        assertEquals(272f, CursorGeometry.topLeft(300f, 56f), 0f)
    }

    @Test
    fun specSizesFitInBox() {
        assertEquals(true, CursorGeometry.RING_DIAMETER + CursorGeometry.RING_STROKE <= CursorGeometry.BOX)
        assertEquals(true, CursorGeometry.BAR_HEIGHT + 2 * CursorGeometry.BAR_BORDER <= CursorGeometry.BOX)
        assertEquals(true, CursorGeometry.ARC_DIAMETER + CursorGeometry.ARC_STROKE <= CursorGeometry.BOX)
    }
}
