package com.tvshot.launcher.feature.input

import androidx.compose.ui.focus.FocusRequester
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TypeTargetsTest {
    @Test
    fun noFieldsNeedsNoRedirect() {
        assertFalse(TypeTargets().needsRedirect())
    }

    @Test
    fun anyFocusedFieldKeepsTyping() {
        val t = TypeTargets()
        val email = FocusRequester()
        val password = FocusRequester()
        val serial = FocusRequester()
        t.register(email)
        t.register(password)
        t.register(serial)
        assertTrue(t.needsRedirect())

        // Регресія LN-25.13: фокус на паролі, а останнім зареєстровано номер.
        t.setFocused(password, true)
        assertFalse(t.needsRedirect())

        t.setFocused(password, false)
        assertTrue(t.needsRedirect())
    }

    @Test
    fun unregisteredFieldIsIgnored() {
        val t = TypeTargets()
        val field = FocusRequester()
        t.register(field)
        t.setFocused(FocusRequester(), true)
        assertTrue(t.needsRedirect())
        t.unregister(field)
        assertFalse(t.needsRedirect())
    }
}
