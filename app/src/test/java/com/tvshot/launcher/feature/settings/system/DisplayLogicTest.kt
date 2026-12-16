package com.tvshot.launcher.feature.settings.system

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.settings.system.display.DisplayLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayLogicTest {
    private val cap = """
        480i60hz
        480p60hz
        576i50hz
        576p50hz
        720p60hz
        1080i60hz
        1080p60hz*
        720p50hz
        1080i50hz
        1080p30hz
        1080p50hz
        1080p25hz
        1080p24hz
    """.trimIndent()

    @Test
    fun parseMode() {
        val m = DisplayLogic.parseMode("1080p60hz\n")!!
        assertEquals("1080p", m.resolution)
        assertEquals(UiText.res(R.string.system_display_mode_title, "1080p", 60), m.title)
        assertEquals("1080i", DisplayLogic.parseMode("1080i50hz")!!.resolution)
        assertEquals(UiText.res(R.string.system_display_mode_title, "2160p", 30), DisplayLogic.parseMode("4k2k30hz")!!.title)
        assertNull(DisplayLogic.parseMode("4k2ksmpte"))
        assertNull(DisplayLogic.parseMode(""))
        assertNull(DisplayLogic.parseMode(null))
    }

    @Test
    fun capabilities_starMarkerStripped() {
        val all = DisplayLogic.parseCapabilities(cap)
        assertEquals(13, all.size)
        assertTrue(all.any { it.id == "1080p60hz" })
    }

    @Test
    fun selectable_progressiveFrom720_sorted() {
        val ids = DisplayLogic.selectable(DisplayLogic.parseCapabilities(cap)).map { it.id }
        assertEquals(
            listOf("1080p60hz", "1080p50hz", "1080p30hz", "1080p25hz", "1080p24hz", "720p60hz", "720p50hz"),
            ids,
        )
    }

    @Test
    fun maxSupported() {
        assertEquals("1080p60", DisplayLogic.maxSupported(DisplayLogic.parseCapabilities(cap)))
        assertNull(DisplayLogic.maxSupported(emptyList()))
        assertEquals("2160p30", DisplayLogic.maxSupported(DisplayLogic.parseCapabilities("1080p60hz\n4k2k30hz")))
    }

    @Test
    fun tvNameAndHotplug() {
        val edid = "Rx Brand Name: SAM\nRx Product Name: SAMSUNG\nManufacture Week: 46"
        assertEquals("SAMSUNG", DisplayLogic.parseTvName(edid))
        assertNull(DisplayLogic.parseTvName("nothing"))
        assertNull(DisplayLogic.parseTvName(null))
        assertTrue(DisplayLogic.hotplug("1\n"))
        assertFalse(DisplayLogic.hotplug("0"))
        assertFalse(DisplayLogic.hotplug(null))
    }
}
