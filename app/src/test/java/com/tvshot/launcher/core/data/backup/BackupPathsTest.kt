package com.tvshot.launcher.core.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class BackupPathsTest {
    @Test
    fun treeLabel_usbWithPath() = assertEquals("USB-накопичувач / TV-Shot/backups", UkText.of(treeLabel("1A2B-3C4D:TV-Shot/backups/")))

    @Test
    fun treeLabel_usbRoot() = assertEquals("USB-накопичувач", UkText.of(treeLabel("1A2B-3C4D:")))

    @Test
    fun treeLabel_internal() = assertEquals("Пам'ять приставки / Download", UkText.of(treeLabel("primary:Download")))

    @Test
    fun mergeBackupRefs_dropsSameFileSeenViaSafAndPath() {
        val saf = BackupFileRef("content://x/1729", "tvshot-backup-20261211-1729.json", 1_000L, uri = "content://x/1729")
        val file = BackupFileRef("file:/storage/E8/a", "tvshot-backup-20261211-1729.json", 1_500L, path = "/storage/E8/a")
        val older = BackupFileRef("file:/storage/E8/b", "tvshot-backup-20261120-1015.json", 500L, path = "/storage/E8/b")
        assertEquals(listOf(saf, older), mergeBackupRefs(listOf(saf), listOf(file, older), limit = 10))
    }
}
