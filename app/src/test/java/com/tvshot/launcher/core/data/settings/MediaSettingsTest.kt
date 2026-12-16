package com.tvshot.launcher.core.data.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaSettingsTest {
    @Test
    fun emptyPrefsGiveDefaults() {
        val s = MediaSettingsCodec.decode(mutablePreferencesOf())
        assertEquals(MediaSettingsState(), s)
        // Поточна поведінка плеєра лишається типовою; нове лише в субтитрах (LN-33.5).
        assertEquals(ResumeMode.FromStop, s.resume)
        assertEquals(NextVideoMode.Auto, s.nextVideo)
        assertEquals(SeekStep.S10, s.seekStep)
        assertEquals(SlideshowInterval.S5, s.slideshow)
        assertEquals(MediaSortDefault.Newest, s.sortDefault)
        assertEquals(SubtitleDefault.WhenAvailable, s.subtitles)
        assertEquals(SubtitleSize.Medium, s.subtitleSize)
    }

    @Test
    fun roundTrip() {
        val state = MediaSettingsState(
            subtitles = SubtitleDefault.Off,
            subtitleLanguage = SubtitleLanguage.English,
            audioLanguage = AudioLanguage.AsInFile,
            resume = ResumeMode.FromStart,
            nextVideo = NextVideoMode.Stop,
            seekStep = SeekStep.S30,
            slideshow = SlideshowInterval.S20,
            sortDefault = MediaSortDefault.RememberLast,
            lastSort = "NameDesc",
            subtitleSize = SubtitleSize.Large,
            subtitleBackground = SubtitleBackground.Outline,
            subtitleColor = SubtitleColor.Warm,
        )
        val prefs = mutablePreferencesOf()
        MediaSettingsCodec.encode(state, prefs)
        assertEquals(state, MediaSettingsCodec.decode(prefs))
    }

    @Test
    fun unknownValuesFallBackToDefaults() {
        val prefs = mutablePreferencesOf()
        prefs[MediaSettingsCodec.SeekStepKey] = "S45"
        prefs[MediaSettingsCodec.SubtitleSizeKey] = "Huge"
        val s = MediaSettingsCodec.decode(prefs)
        assertEquals(SeekStep.S10, s.seekStep)
        assertEquals(SubtitleSize.Medium, s.subtitleSize)
    }

    @Test
    fun clearingLastSortRemovesKey() {
        val prefs = mutablePreferencesOf()
        MediaSettingsCodec.encode(MediaSettingsState(lastSort = "NameAsc"), prefs)
        MediaSettingsCodec.encode(MediaSettingsState(lastSort = null), prefs)
        assertNull(prefs[MediaSettingsCodec.LastSortKey])
    }

    @Test
    fun subtitleLanguagesKeepTheOtherAsFallback() {
        assertEquals(listOf("uk", "en"), SubtitleLanguage.Ukrainian.codes)
        assertEquals(listOf("en", "uk"), SubtitleLanguage.English.codes)
    }
}
