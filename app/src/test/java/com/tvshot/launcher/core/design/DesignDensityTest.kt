package com.tvshot.launcher.core.design

import org.junit.Assert.assertEquals
import org.junit.Test

class DesignDensityTest {
    @Test
    fun fullHdScreenMapsOneDpToOnePixel() {
        assertEquals(1f, designDensity(1920, 1080, 1f).density, 0.0001f)
    }

    @Test
    fun hdScreenScalesDownProportionally() {
        assertEquals(1280f / 1920f, designDensity(1280, 720, 1f).density, 0.0001f)
    }

    @Test
    fun orientationDoesNotMatter() {
        assertEquals(1f, designDensity(1080, 1920, 1f).density, 0.0001f)
    }

    @Test
    fun systemFontScaleIsKept() {
        assertEquals(1.15f, designDensity(1920, 1080, 1.15f).fontScale, 0.0001f)
    }
}
