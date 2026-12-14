package com.tvshot.launcher.feature.player

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderLabelTest {
    @Test
    fun usbRootShowsReadableName() =
        assertEquals("USB-накопичувач", folderLabelOf("/storage/E830D36D30D3416C/Relaxing (Part 2).mp4"))

    @Test
    fun internalRootShowsReadableName() =
        assertEquals("Внутрішня пам'ять", folderLabelOf("/storage/emulated/0/a.mp3"))

    @Test
    fun nestedFolderKeepsItsName() =
        assertEquals("Музика", folderLabelOf("/storage/E830D36D30D3416C/Музика/a.mp3"))

    @Test
    fun emptyPathGivesEmptyLabel() = assertEquals("", folderLabel(null as String?))
}
