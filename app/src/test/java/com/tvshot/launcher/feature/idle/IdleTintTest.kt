package com.tvshot.launcher.feature.idle

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class IdleTintTest {
    private fun apply(m: FloatArray, r: Float, g: Float, b: Float): FloatArray = FloatArray(3) { row ->
        m[row * 5] * r + m[row * 5 + 1] * g + m[row * 5 + 2] * b
    }

    @Test
    fun zeroStrengthIsIdentity() {
        val m = IdleTint.matrix(0.4f, 0.5f, 0.3f, strength = 0f)
        val expected = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        assertArrayEquals(expected, m, 1e-6f)
    }

    @Test
    fun fullStrengthTurnsWhiteIntoNormalisedTint() {
        val out = apply(IdleTint.matrix(0.5f, 0.25f, 0.125f, strength = 1f), 1f, 1f, 1f)
        assertArrayEquals(floatArrayOf(1f, 0.5f, 0.25f), out, 1e-4f)
    }

    @Test
    fun grayStaysBrightAtDefaultStrength() {
        val out = apply(IdleTint.matrix(0.39f, 0.46f, 0.27f), 0.5f, 0.5f, 0.5f)
        // Найяскравіший канал акценту (G) не змінює яскравості сірого.
        assertEquals(0.5f, out[1], 1e-4f)
        assertEquals(true, out[0] < out[1] && out[2] < out[1])
    }

    @Test
    fun alphaRowKeepsOpacity() {
        val m = IdleTint.matrix(1f, 1f, 1f)
        assertArrayEquals(floatArrayOf(0f, 0f, 0f, 1f, 0f), m.copyOfRange(15, 20), 0f)
        assertEquals(20, m.size)
    }

    @Test
    fun blackTintFallsBackToNeutral() {
        val out = apply(IdleTint.matrix(0f, 0f, 0f, strength = 1f), 0.6f, 0.6f, 0.6f)
        assertArrayEquals(floatArrayOf(0.6f, 0.6f, 0.6f), out, 1e-4f)
    }
}
