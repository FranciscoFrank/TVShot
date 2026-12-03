package com.tvshot.launcher.core.data.image

import android.graphics.Bitmap
import android.graphics.PixelFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ImageMathTest {
    @Test
    fun sampleSizeIsPowerOfTwoNotBelowRequest() {
        assertEquals(1, calculateInSampleSize(320, 180, 320, 180))
        assertEquals(1, calculateInSampleSize(320, 180, 200, 120)) // 160x90 < 200x120
        assertEquals(2, calculateInSampleSize(1920, 1080, 960, 540))
        assertEquals(4, calculateInSampleSize(4000, 3000, 1000, 700))
        assertEquals(8, calculateInSampleSize(4000, 3000, 500, 375))
    }

    @Test
    fun sampleSizeRespectsBothAxes() {
        // Висота обмежує: 1000/2 = 500 < 600.
        assertEquals(1, calculateInSampleSize(4000, 1000, 100, 600))
    }

    @Test
    fun sampleSizeDegenerateInputs() {
        assertEquals(1, calculateInSampleSize(0, 100, 10, 10))
        assertEquals(1, calculateInSampleSize(100, 100, 0, 10))
    }

    @Test
    fun neverUpscales() {
        assertEquals(320 to 180, boundedSize(320, 180, 640, 360))
        assertEquals(48 to 48, boundedSize(48, 48, 200, 200))
    }

    @Test
    fun downscalesKeepingAspect() {
        assertEquals(200 to 113, boundedSize(320, 180, 200, 200))
        assertEquals(100 to 100, boundedSize(512, 512, 100, 200))
    }

    @Test
    fun upscaleAllowedForVectorsAndUnknownSize() {
        assertEquals(200 to 200, boundedSize(24, 24, 200, 200, allowUpscale = true))
        assertEquals(200 to 120, boundedSize(-1, -1, 200, 120))
    }

    @Test
    fun configByOpacity() {
        assertEquals(Bitmap.Config.RGB_565, configForOpacity(PixelFormat.OPAQUE))
        assertEquals(Bitmap.Config.ARGB_8888, configForOpacity(PixelFormat.TRANSLUCENT))
        assertEquals(Bitmap.Config.ARGB_8888, configForOpacity(PixelFormat.TRANSPARENT))
    }

    @Test
    fun keyDistinguishesKindAndSize() {
        val a = ImageKey("p", "p.A", ImageKind.Banner, 320, 180)
        assertEquals(a, ImageKey("p", "p.A", ImageKind.Banner, 320, 180))
        assertNotEquals(a, a.copy(kind = ImageKind.Icon))
        assertNotEquals(a, a.copy(width = 200))
        assertNotEquals(a, a.copy(packageName = "q"))
    }
}
