package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderLabelTest {
    @Test
    fun usbRootShowsReadableName() =
        assertEquals(UiText.res(R.string.player_folder_usb), folderLabelOf("/storage/E830D36D30D3416C/Relaxing (Part 2).mp4"))

    @Test
    fun internalRootShowsReadableName() =
        assertEquals(UiText.res(R.string.player_folder_internal), folderLabelOf("/storage/emulated/0/a.mp3"))

    @Test
    fun nestedFolderKeepsItsName() =
        assertEquals(UiText.Raw("Музика"), folderLabelOf("/storage/E830D36D30D3416C/Музика/a.mp3"))

    @Test
    fun emptyPathGivesEmptyLabel() = assertEquals(UiText.Empty, folderLabel(null as String?))

    @Test
    fun legacyLabelKeepsUkrainianText() {
        assertEquals("USB-накопичувач", legacyFolderLabel("/storage/E830D36D30D3416C"))
        assertEquals("Внутрішня пам'ять", legacyFolderLabel("/storage/emulated/0"))
        assertEquals("Музика", legacyFolderLabel("/storage/E830D36D30D3416C/Музика"))
        assertEquals("", legacyFolderLabel(null))
    }
}
