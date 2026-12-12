package com.tvshot.launcher.core.ftp

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FtpProtocolTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun parsesVerbAndKeepsArgumentWithSpaces() {
        assertEquals(FtpCommand("RETR", "Мій фільм 2025.mkv"), FtpCommand.parse("retr Мій фільм 2025.mkv\r\n"))
        assertEquals(FtpCommand("QUIT", ""), FtpCommand.parse("QUIT"))
        assertNull(FtpCommand.parse("\r\n"))
    }

    @Test fun resolvesRelativeAndAbsolutePaths() {
        assertEquals("/a/b", FtpPaths.resolve("/a", "b"))
        assertEquals("/b", FtpPaths.resolve("/a", "/b"))
        assertEquals("/a", FtpPaths.resolve("/a/b", ".."))
        assertEquals("/", FtpPaths.resolve("/a", ".."))
        assertEquals("/a/c", FtpPaths.resolve("/", "a/./b/../c"))
        assertEquals("/", FtpPaths.resolve("/a", "/"))
    }

    @Test fun rejectsEscapesAboveRoot() {
        assertNull(FtpPaths.resolve("/", ".."))
        assertNull(FtpPaths.resolve("/a", "../.."))
        assertNull(FtpPaths.resolve("/", "/../etc/passwd"))
        assertNull(FtpPaths.resolve("/a", "b/../../.."))
        assertNull(FtpPaths.resolve("/", "a\u0000b"))
    }

    @Test fun mapsToFilesInsideRootOnly() {
        val root = tmp.newFolder("root")
        File(root, "Фото").mkdir()
        assertEquals(File(root, "Фото"), FtpPaths.toFile(root, "/Фото"))
        assertEquals(root, FtpPaths.toFile(root, "/"))
        assertNotNull(FtpPaths.toFile(root, "/нове.txt"))
        // сусідня папка з тим самим префіксом імені не є «всередині»
        val sibling = tmp.newFolder("root2")
        assertNull(FtpPaths.resolve("/", "../root2"))
        assertTrue(sibling.exists())
    }

    @Test fun stripsListOptions() {
        assertEquals("", FtpPaths.stripListOptions("-la"))
        assertEquals("dir", FtpPaths.stripListOptions("-a -l dir"))
        assertEquals("a b", FtpPaths.stripListOptions("a b"))
    }

    @Test fun formatsListLines() {
        val now = 1_750_000_000_000L
        val recent = now - 3_600_000L
        assertEquals("-rw-r--r-- 1 tvshot tvshot 123 Jun 15 14:06 a.txt", FtpListing.unixLine("a.txt", false, 123, recent, now))
        assertTrue(FtpListing.unixLine("d", true, 0, recent, now).startsWith("drwxr-xr-x 1 tvshot tvshot 4096 "))
        val old = 1_500_000_000_000L
        assertEquals("-rw-r--r-- 1 tvshot tvshot 5 Jul 14  2017 old", FtpListing.unixLine("old", false, 5, old, now))
    }

    @Test fun formatsMlsdAndTimestamps() {
        assertEquals("20250615150640", FtpListing.timestamp(1_750_000_000_000L))
        assertEquals("type=file;size=7;modify=19700101000000; Звіт.pdf", FtpListing.mlsdLine("Звіт.pdf", false, 7, 0))
        assertEquals("type=dir;modify=19700101000000; Фото", FtpListing.mlsdLine("Фото", true, 0, 0))
    }

    @Test fun formatsReplies() {
        assertEquals("200 OK\r\n", FtpReplies.single(200, "OK"))
        assertEquals("257 \"/a\"\"b\" is current directory\r\n", FtpReplies.pwd("/a\"b"))
        assertEquals("227 Entering Passive Mode (192,168,0,241,8,66)\r\n", FtpReplies.pasv(byteArrayOf(192.toByte(), 168.toByte(), 0, 241.toByte()), 2114))
        assertEquals("229 Entering Extended Passive Mode (|||2122|)\r\n", FtpReplies.epsv(2122))
        assertEquals("211-Features:\r\n UTF8\r\n211 End\r\n", FtpReplies.multi(211, "Features:", listOf("UTF8"), "End"))
        assertEquals("550 a b\r\n", FtpReplies.single(550, "a\nb"))
    }

    @Test fun picksEthernetBeforeWifiAndSkipsLoopback() {
        val ifaces = listOf(
            "wlan0" to listOf("192.168.0.111"),
            "lo" to listOf("127.0.0.1"),
            "eth0" to listOf("169.254.1.2", "192.168.0.241"),
        )
        assertEquals("192.168.0.241", FtpAddress.pick(ifaces))
        assertNull(FtpAddress.pick(listOf("lo" to listOf("127.0.0.1"))))
    }
}
