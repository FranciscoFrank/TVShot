package com.tvshot.launcher.core.data.backup

import org.junit.Assert.assertEquals
import org.junit.Test

class BackupPathsTest {
    @Test
    fun treeLabel_usbWithPath() = assertEquals("USB-накопичувач / TV-Shot/backups", treeLabel("1A2B-3C4D:TV-Shot/backups/"))

    @Test
    fun treeLabel_usbRoot() = assertEquals("USB-накопичувач", treeLabel("1A2B-3C4D:"))

    @Test
    fun treeLabel_internal() = assertEquals("Пам'ять приставки / Download", treeLabel("primary:Download"))
}
