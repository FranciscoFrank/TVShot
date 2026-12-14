package com.tvshot.launcher.feature.idle

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.tvshot.launcher.feature.settings.IdleClockContent
import com.tvshot.launcher.feature.settings.IdleMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IdleSettingsCodecTest {
    @Test
    fun emptyPrefsGiveDefaults() {
        val s = IdleSettingsCodec.decode(mutablePreferencesOf())
        assertEquals(IdleSettingsState(), s)
        assertEquals(IdleMode.Clock, s.mode)
        assertNull(s.photoFolder)
    }

    @Test
    fun roundTrip() {
        val state = IdleSettingsState(
            mode = IdleMode.PhotoClock,
            clockContent = IdleClockContent.TimeOnly,
            seconds = true,
            weather = false,
            music = false,
            photoInterval = IdlePhotoInterval.Seconds30,
            photoSource = IdlePhotoSource.Usb,
            photoFolder = "/storage/AB12-CD34/Photos",
            tint = true,
            blur = false,
            blurStrength = 4,
        )
        val prefs = mutablePreferencesOf()
        IdleSettingsCodec.encode(state, prefs)
        assertEquals(state, IdleSettingsCodec.decode(prefs))
    }

    @Test
    fun unknownValuesFallBackToDefaults() {
        val prefs = mutablePreferencesOf(
            IdleSettingsCodec.ModeKey to "Disco",
            IdleSettingsCodec.IntervalKey to "",
            IdleSettingsCodec.FolderKey to " ",
        )
        assertEquals(IdleSettingsState(), IdleSettingsCodec.decode(prefs))
    }

    @Test
    fun blurStrengthIsClamped() {
        val prefs = mutablePreferencesOf(IdleSettingsCodec.BlurStrengthKey to 42)
        assertEquals(5, IdleSettingsCodec.decode(prefs).blurStrength)
    }

    @Test
    fun clearingFolderRemovesKey() {
        val prefs = mutablePreferencesOf()
        IdleSettingsCodec.encode(IdleSettingsState(photoFolder = "/a"), prefs)
        IdleSettingsCodec.encode(IdleSettingsState(photoFolder = null), prefs)
        assertNull(IdleSettingsCodec.decode(prefs).photoFolder)
    }
}
