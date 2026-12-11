package com.tvshot.launcher.feature.idle

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleBlurTest {
    private fun gray(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
    private fun channel(p: Int) = p and 0xFF

    @Test
    fun flatImageStaysTheSame() {
        val pixels = IntArray(6 * 4) { gray(120) }
        IdleBlur.blur(pixels, 6, 4, 2)
        assertArrayEquals(IntArray(6 * 4) { gray(120) }, pixels)
    }

    @Test
    fun hardEdgeBecomesSoftAndKeepsAlpha() {
        val w = 12
        val h = 3
        val pixels = IntArray(w * h) { i -> if (i % w < w / 2) gray(0) else gray(240) }
        IdleBlur.blur(pixels, w, h, 2)
        val row = (0 until w).map { channel(pixels[w + it]) }
        // Краї лишаються крайніми, а на межі значення плавно ростуть.
        assertEquals(0, row.first())
        assertEquals(240, row.last())
        assertTrue(row[w / 2 - 1] in 1..239)
        assertTrue(row[w / 2] in 1..239)
        assertTrue(row.zipWithNext().all { (a, b) -> a <= b })
        assertTrue(pixels.all { (it ushr 24) == 0xFF })
    }

    @Test
    fun zeroRadiusIsNoOp() {
        val pixels = intArrayOf(gray(0), gray(255))
        IdleBlur.blur(pixels, 2, 1, 0)
        assertArrayEquals(intArrayOf(gray(0), gray(255)), pixels)
    }

    @Test
    fun blurIsOnByDefault() {
        assertTrue(IdleSettingsState().blur)
    }
}
