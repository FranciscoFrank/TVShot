package com.tvshot.launcher.core.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class UiTextTest {
    @Test
    fun resKeepsArgumentsInOrder() {
        assertEquals(UiText.Res(7, listOf("a", 2)), UiText.res(7, "a", 2))
        assertEquals(UiText.Res(7), UiText.res(7))
    }

    @Test
    fun pluralUsesCountAsTheOnlyArgumentByDefault() {
        assertEquals(listOf(5), (UiText.plural(3, 5) as UiText.Plural).args)
        assertEquals(listOf("USB", 5), (UiText.plural(3, 5, "USB", 5) as UiText.Plural).args)
    }

    @Test
    fun equalityLetsComposeSkipUnchangedText() {
        assertEquals(UiText.res(1, "x"), UiText.res(1, "x"))
        assertNotEquals(UiText.res(1, "x"), UiText.res(1, "y"))
        assertEquals(UiText.Raw(""), UiText.Empty)
    }
}
