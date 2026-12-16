package com.tvshot.launcher.feature.settings

import org.junit.Assert.assertEquals
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import org.junit.Assert.assertNull
import org.junit.Test

class FtpModelTest {
    @Test fun formatsDuration() {
        assertEquals(UiText.res(R.string.settings_ftp_duration_now), ftpDuration(30_000))
        assertEquals(UiText.res(R.string.settings_ftp_duration_minutes, 5L), ftpDuration(5 * 60_000L))
        assertEquals(UiText.res(R.string.settings_ftp_duration_hours, 1L, 5L), ftpDuration(65 * 60_000L))
    }

    @Test fun formatsFreeSpace() {
        assertEquals(UiText.Raw("—"), ftpFreeSpace(null))
        assertEquals(UiText.res(R.string.settings_ftp_free_mb, 850L), ftpFreeSpace(850L shl 20))
        assertEquals(UiText.res(R.string.settings_ftp_free_gb, 2.0), ftpFreeSpace(2L shl 30))
    }

    @Test fun explainsRootProblems() {
        assertNull(ftpRootNote(FtpRoot.Media, available = true, writable = true))
        assertEquals(UiText.res(R.string.settings_ftp_root_note_usb_missing), ftpRootNote(FtpRoot.Usb, available = false, writable = false))
        assertEquals(UiText.res(R.string.settings_ftp_root_note_unavailable), ftpRootNote(FtpRoot.Media, available = false, writable = false))
        assertEquals(UiText.res(R.string.settings_ftp_root_note_usb_read_only), ftpRootNote(FtpRoot.Usb, available = true, writable = false))
        assertEquals(UiText.res(R.string.settings_ftp_root_note_read_only), ftpRootNote(FtpRoot.Media, available = true, writable = false))
    }

    @Test fun splitsFingerprintIntoFourLines() {
        val fp = (0 until 32).joinToString(":") { "%02X".format(it) }
        val lines = fingerprintLines(fp)
        assertEquals(4, lines.size)
        assertEquals("00:01:02:03:04:05:06:07", lines[0])
        assertEquals(fp, lines.joinToString(":"))
    }
}
