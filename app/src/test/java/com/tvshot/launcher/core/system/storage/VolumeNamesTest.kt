package com.tvshot.launcher.core.system.storage

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

class VolumeNamesTest {
    private fun vol(id: String, kind: VolumeKind) = StorageVolume(id, File("/storage/$id"), kind, null, 0, 0)

    @Test
    fun singleUsbHasNoUuid() =
        assertEquals(listOf("USB-накопичувач"), volumeDisplayNames(listOf(vol("E830D36D30D3416C", VolumeKind.Usb))))

    @Test
    fun sameKindVolumesAreNumbered() = assertEquals(
        listOf("USB-накопичувач 1", "SD-картка", "USB-накопичувач 2"),
        volumeDisplayNames(listOf(vol("A", VolumeKind.Usb), vol("B", VolumeKind.Sd), vol("C", VolumeKind.Usb))),
    )

    private val roots = mapOf("/storage/E830D36D30D3416C" to "USB-накопичувач")

    @Test
    fun rootIsReplacedByName() =
        assertEquals("USB-накопичувач", volumePathLabel("/storage/E830D36D30D3416C/", roots))

    @Test
    fun nestedPathKeepsFolders() =
        assertEquals("USB-накопичувач / Фото / Літо", volumePathLabel("/storage/E830D36D30D3416C/Фото/Літо", roots))

    @Test
    fun unknownPathStaysAsIs() = assertEquals("/mnt/other/x", volumePathLabel("/mnt/other/x", roots))
}
