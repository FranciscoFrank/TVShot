package com.tvshot.launcher.core.data.apps

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText
import com.tvshot.launcher.core.i18n.UiText

class AppVisualTest {
    @Test fun exactMatches() {
        assertEquals(AppGlyph.Settings, AppIconTable.glyphFor("com.android.tv.settings"))
        assertEquals(AppGlyph.ScreenMirror, AppIconTable.glyphFor("com.droidlogic.miracast"))
        assertEquals(AppGlyph.VideoStream, AppIconTable.glyphFor("org.smarttube.stable"))
        assertEquals(AppGlyph.Files, AppIconTable.glyphFor("com.lonelycatgames.Xplore"))
    }

    @Test fun prefixRules() {
        assertEquals(AppGlyph.VideoStream, AppIconTable.glyphFor("org.smarttube.nightly"))
        assertEquals(AppGlyph.VideoPlayer, AppIconTable.glyphFor("org.videolan.vlc.debug"))
        assertEquals(AppGlyph.VideoPlayer, AppIconTable.glyphFor("org.xbmc.kodi"))
    }

    @Test fun unknownIsNull() {
        assertNull(AppIconTable.glyphFor("com.example.unknown"))
        assertNull(AppIconTable.glyphFor(""))
    }

    @Test fun monogramCases() {
        assertEquals("ST", monogram("Smart Tube"))
        assertEquals("ST", monogram("SmartTube"))
        assertEquals("S", monogram("Settings"))
        assertEquals("Ф", monogram("файли"))
        assertEquals("МЦ", monogram("Медіа Центр"))
        assertEquals("AB", monogram("a b c"))
        assertEquals("A", monogram("1 App"))
        assertEquals("", monogram("123 !!!"))
        assertEquals("", monogram(""))
    }

    @Test fun resolverOriginalStyle() {
        assertEquals(AppVisual.Original, AppVisualResolver.resolve("com.android.tv.settings", "Settings", AppIconStyle.Original, true))
    }

    @Test fun resolverTvShot() {
        assertEquals(
            AppVisual.Glyph(AppGlyph.Settings),
            AppVisualResolver.resolve("com.android.tv.settings", "Settings", AppIconStyle.TvShot, false),
        )
        assertEquals(AppVisual.Original, AppVisualResolver.resolve("x.y", "Foo", AppIconStyle.TvShot, false))
        assertEquals(AppVisual.Monogram("FB"), AppVisualResolver.resolve("x.y", "Foo Bar", AppIconStyle.TvShot, true))
        assertEquals(AppVisual.Original, AppVisualResolver.resolve("x.y", "123", AppIconStyle.TvShot, true))
    }

    @Test fun subtitles() {
        assertEquals("відео онлайн", UkText.of(AppVisual.Glyph(AppGlyph.VideoStream).subtitle()))
        assertEquals("застосунок", UkText.of(AppVisual.Monogram("ST").subtitle()))
        assertNull(AppVisual.Original.subtitle())
        AppGlyph.entries.forEach { assert(UkText.uk(UiText.res(it.subtitle)).isNotBlank()) { "$it has no subtitle" } }
    }
}
