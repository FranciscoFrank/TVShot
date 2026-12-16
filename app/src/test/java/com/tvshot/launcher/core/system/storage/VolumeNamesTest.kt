package com.tvshot.launcher.core.system.storage

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText
import com.tvshot.launcher.core.i18n.UiText

class VolumeNamesTest {
    private fun vol(id: String, kind: VolumeKind) = StorageVolume(id, File("/storage/$id"), kind, null, 0, 0)

    @Test
    fun singleUsbHasNoUuid() =
        assertEquals(listOf("USB-накопичувач"), volumeDisplayNames(listOf(vol("E830D36D30D3416C", VolumeKind.Usb))).map { UkText.uk(it) })

    @Test
    fun sameKindVolumesAreNumbered() = assertEquals(
        listOf("USB-накопичувач 1", "SD-картка", "USB-накопичувач 2"),
        volumeDisplayNames(listOf(vol("A", VolumeKind.Usb), vol("B", VolumeKind.Sd), vol("C", VolumeKind.Usb))).map { UkText.uk(it) },
    )

    private val roots = mapOf("/storage/E830D36D30D3416C" to UiText.Raw("USB-накопичувач"))

    @Test
    fun rootIsReplacedByName() =
        assertEquals("USB-накопичувач", UkText.uk(volumePathLabel("/storage/E830D36D30D3416C/", roots)))

    @Test
    fun nestedPathKeepsFolders() =
        assertEquals("USB-накопичувач / Фото / Літо", UkText.uk(volumePathLabel("/storage/E830D36D30D3416C/Фото/Літо", roots)))

    @Test
    fun unknownPathStaysAsIs() = assertEquals("/mnt/other/x", UkText.uk(volumePathLabel("/mnt/other/x", roots)))
}
