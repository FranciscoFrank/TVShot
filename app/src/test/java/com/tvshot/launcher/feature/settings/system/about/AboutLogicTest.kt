package com.tvshot.launcher.feature.settings.system.about

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AboutLogicTest {
    @Test fun cleanName() {
        assertEquals("MXQ Pro · вітальня", AboutLogic.cleanName("  MXQ Pro · вітальня "))
        assertNull(AboutLogic.cleanName("   "))
        assertNull(AboutLogic.cleanName("a".repeat(33)))
        assertEquals("a".repeat(32), AboutLogic.cleanName("a".repeat(32)))
        assertNull(AboutLogic.cleanName("a\nb"))
    }

    @Test fun nameErrors() {
        assertEquals(UiText.res(R.string.system_about_name_error_empty), AboutLogic.nameError(" "))
        assertEquals(UiText.res(R.string.system_about_name_error_long, 32), AboutLogic.nameError("a".repeat(40)))
        assertEquals(UiText.res(R.string.system_about_name_error_chars), AboutLogic.nameError("a\u0001b"))
        assertNull(AboutLogic.nameError("Вітальня"))
    }

    @Test fun buildDate() {
        assertEquals("24.08.2017", AboutLogic.buildDate(1503506851000L, java.util.TimeZone.getTimeZone("Asia/Shanghai")))
        assertNull(AboutLogic.buildDate(0))
    }

    @Test fun route() {
        assertEquals(AboutLogic.ResetRoute.Direct, AboutLogic.resetRoute(true))
        assertEquals(AboutLogic.ResetRoute.ViaAndroidSettings, AboutLogic.resetRoute(false))
    }
}
