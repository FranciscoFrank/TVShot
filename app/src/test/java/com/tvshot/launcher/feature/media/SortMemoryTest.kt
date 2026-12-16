package com.tvshot.launcher.feature.media

import com.tvshot.launcher.core.data.settings.MediaSettingsState
import com.tvshot.launcher.core.data.settings.MediaSortDefault
import org.junit.Assert.assertEquals
import org.junit.Test

class SortMemoryTest {
    @Test
    fun fixedDefaults() {
        assertEquals(SortOrder.NameAsc, initialSort(MediaSettingsState(sortDefault = MediaSortDefault.ByName, lastSort = "SizeAsc")))
        assertEquals(SortOrder.DateDesc, initialSort(MediaSettingsState(sortDefault = MediaSortDefault.Newest, lastSort = "SizeAsc")))
    }

    @Test
    fun rememberLastUsesStoredOrder() {
        assertEquals(SortOrder.SizeAsc, initialSort(MediaSettingsState(sortDefault = MediaSortDefault.RememberLast, lastSort = "SizeAsc")))
    }

    @Test
    fun rememberLastWithoutValidValueIsNewest() {
        assertEquals(SortOrder.DateDesc, initialSort(MediaSettingsState(sortDefault = MediaSortDefault.RememberLast, lastSort = null)))
        assertEquals(SortOrder.DateDesc, initialSort(MediaSettingsState(sortDefault = MediaSortDefault.RememberLast, lastSort = "Bogus")))
    }
}
