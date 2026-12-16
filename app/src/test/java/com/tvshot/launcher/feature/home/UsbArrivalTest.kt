package com.tvshot.launcher.feature.home

import com.tvshot.launcher.core.system.storage.StorageVolume
import com.tvshot.launcher.core.system.storage.VolumeKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UsbArrivalTest {
    private fun vol(id: String) = StorageVolume(id, File("/storage/$id"), VolumeKind.Usb, null, 32L shl 30, 1L shl 30)

    @Test fun firstSnapshotIsSilent() =
        assertTrue(newlyMounted(null, listOf(vol("A"))).isEmpty())

    @Test fun newIdIsReported() =
        assertEquals(listOf("B"), newlyMounted(setOf("A"), listOf(vol("A"), vol("B"))).map { it.id })

    @Test fun unchangedAndRemovedAreSilent() {
        assertTrue(newlyMounted(setOf("A"), listOf(vol("A"))).isEmpty())
        assertTrue(newlyMounted(setOf("A", "B"), listOf(vol("A"))).isEmpty())
    }

    @Test fun usbFoundCarriesVolumeAndSkipsBlankSize() {
        val n = Notices.usbFound("", 0, 0, 0L, volumeId = "A")
        assertEquals("A", n.payload)
        assertEquals(com.tvshot.launcher.core.i18n.UiText.Raw("USB"), n.message)
    }
}
