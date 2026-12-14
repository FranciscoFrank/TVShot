package com.tvshot.launcher.feature.idle

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleScenesTest {
    @Test
    fun hasThreeToFiveScenes() {
        assertTrue(IdleScenes.all.size in 3..5)
    }

    @Test
    fun nextNeverRepeatsAndStaysInRange() {
        val random = Random(42)
        var prev: Int? = null
        repeat(500) {
            val n = IdleScenes.next(prev, random)
            assertTrue(n in IdleScenes.all.indices)
            assertNotEquals(prev, n)
            prev = n
        }
    }

    @Test
    fun nextCoversEveryScene() {
        val random = Random(7)
        val seen = HashSet<Int>()
        var prev: Int? = null
        repeat(200) { prev = IdleScenes.next(prev, random).also { seen += it } }
        assertEquals(IdleScenes.all.size, seen.size)
    }

    @Test
    fun hillsStayOnScreen() {
        for (scene in IdleScenes.all) for (layer in scene.hills) {
            for (i in 0..100) assertTrue(layer.y(i / 100f) in 0f..1f)
        }
    }

    @Test
    fun nearerHillsAreLowerThanFarOnes() {
        for (scene in IdleScenes.all) {
            val bases = scene.hills.map { it.base }
            assertEquals(bases.sorted(), bases)
        }
    }

    @Test
    fun blendEndpointsAndOpacity() {
        assertEquals(0xFF102030.toInt(), ScenePalette.blend(0xFF102030.toInt(), 0xFFF0E0D0.toInt(), 0f))
        assertEquals(0xFFF0E0D0.toInt(), ScenePalette.blend(0xFF102030.toInt(), 0xFFF0E0D0.toInt(), 1f))
        assertEquals(0xFF, ScenePalette.blend(0x00000000, 0x00FFFFFF, 0.5f) ushr 24)
    }

    @Test
    fun lightPaletteUsesAccentTonesDarkPaletteDerivesFromBackground() {
        val light = ScenePalette.of(false, 0xFF2E3820.toInt(), 0xFFEBEBD8.toInt(), 0xFFF3F3E6.toInt(), 0xFFDCE0C6.toInt(), 0xFF9BA685.toInt(), 0xFF637545.toInt(), 0xFF455230.toInt())
        assertEquals(0xFF9BA685.toInt(), light.far)
        assertEquals(0xFF637545.toInt(), light.mid)
        assertEquals(0xFF455230.toInt(), light.near)
        val dark = ScenePalette.of(true, 0xFF12160F.toInt(), 0xFF1C2318.toInt(), 0xFF252D20.toInt(), 0xFF313B29.toInt(), 0xFFC4CCA9.toInt(), 0xFF6F7E52.toInt(), 0xFF8E9A74.toInt())
        assertEquals(0xFF12160F.toInt(), dark.sky)
        assertEquals(0xFFC4CCA9.toInt(), dark.celestial)
        assertNotEquals(dark.far, dark.mid)
        for (role in SceneRole.entries) assertEquals(0xFF, dark.of(role) ushr 24)
    }
}
