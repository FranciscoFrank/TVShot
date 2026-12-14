package com.tvshot.launcher.feature.idle

import com.tvshot.launcher.core.design.Accent
import org.junit.Assert.assertEquals
import org.junit.Test

class IdleAccentPickTest {
    @Test
    fun yellowishGreenIsOlive() = assertEquals(Accent.Olive, IdleAccentPick.nearest(0x7A9040, Accent.Moss))

    @Test
    fun coolGreenIsMoss() = assertEquals(Accent.Moss, IdleAccentPick.nearest(0x4C9A55, Accent.Olive))

    @Test
    fun sandAndOrangeIsKhaki() {
        assertEquals(Accent.Khaki, IdleAccentPick.nearest(0xB59B3C, Accent.Olive))
        assertEquals(Accent.Khaki, IdleAccentPick.nearest(0xC0501E, Accent.Olive))
    }

    @Test
    fun blueAndRedStayInsideTheFamily() {
        // Синє фото не дає синього акценту: лише найближчий із трьох (Мох за відтінком).
        assertEquals(Accent.Moss, IdleAccentPick.nearest(0x2040C0, Accent.Olive))
        assertEquals(Accent.Khaki, IdleAccentPick.nearest(0xC02030, Accent.Olive))
    }

    @Test
    fun greyBlackAndWhiteKeepFallback() {
        assertEquals(Accent.Khaki, IdleAccentPick.nearest(0x808080, Accent.Khaki))
        assertEquals(Accent.Moss, IdleAccentPick.nearest(0x050505, Accent.Moss))
        assertEquals(Accent.Olive, IdleAccentPick.nearest(0xFFFFFF, Accent.Olive))
    }

    @Test
    fun alphaIsIgnored() = assertEquals(Accent.Olive, IdleAccentPick.nearest(0xFF7A9040.toInt(), Accent.Moss))
}
