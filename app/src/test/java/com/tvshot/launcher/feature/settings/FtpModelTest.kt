package com.tvshot.launcher.feature.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FtpModelTest {
    @Test fun formatsDuration() {
        assertEquals("щойно", ftpDuration(30_000))
        assertEquals("5 хв", ftpDuration(5 * 60_000L))
        assertEquals("1 год 5 хв", ftpDuration(65 * 60_000L))
    }

    @Test fun formatsFreeSpace() {
        assertEquals("—", ftpFreeSpace(null))
        assertEquals("850 МБ", ftpFreeSpace(850L shl 20))
        assertEquals("2,0 ГБ", ftpFreeSpace(2L shl 30))
    }

    @Test fun explainsRootProblems() {
        assertNull(ftpRootNote(FtpRoot.Media, available = true, writable = true))
        assertEquals("флешку не знайдено", ftpRootNote(FtpRoot.Usb, available = false, writable = false))
        assertEquals("на флешку запис недоступний: лише читання", ftpRootNote(FtpRoot.Usb, available = true, writable = false))
    }

    @Test fun splitsFingerprintIntoFourLines() {
        val fp = (0 until 32).joinToString(":") { "%02X".format(it) }
        val lines = fingerprintLines(fp)
        assertEquals(4, lines.size)
        assertEquals("00:01:02:03:04:05:06:07", lines[0])
        assertEquals(fp, lines.joinToString(":"))
    }
}
