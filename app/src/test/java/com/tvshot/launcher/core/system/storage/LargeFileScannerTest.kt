package com.tvshot.launcher.core.system.storage

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LargeFileScannerTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun file(path: String, size: Int): File =
        File(tmp.root, path).also { it.parentFile?.mkdirs(); it.writeBytes(ByteArray(size)) }

    @Test
    fun `sums files and keeps largest sorted`() {
        file("DCIM/a.jpg", 10)
        file("Movies/big.mkv", 500)
        file("Movies/sub/mid.mkv", 200)
        file("small.txt", 1)
        val r = LargeFileScanner.scan(tmp.root, minLargeBytes = 100, topN = 2)
        assertEquals(711L, r.totalBytes)
        assertEquals(listOf("big.mkv", "mid.mkv"), r.largest.map { it.name })
        assertEquals(4, r.filesSeen)
        assertTrue(r.complete && r.readable)
    }

    @Test
    fun `android folder at top level is skipped`() {
        file("Android/data/x/cache.bin", 1000)
        file("Android/inner/other.bin", 5)
        file("Music/song.mp3", 20)
        val r = LargeFileScanner.scan(tmp.root, minLargeBytes = 1)
        assertEquals(20L, r.totalBytes)
        // Така сама папка глибше не пропускається.
        file("Music/Android/keep.bin", 7)
        assertEquals(27L, LargeFileScanner.scan(tmp.root, minLargeBytes = 1).totalBytes)
    }

    @Test
    fun `file limit marks result incomplete`() {
        repeat(5) { i -> file("d$i/f.bin", 1) }
        val r = LargeFileScanner.scan(tmp.root, maxFiles = 2)
        assertFalse(r.complete)
        assertTrue(r.filesSeen >= 2 && r.filesSeen < 5)
    }

    @Test
    fun `deadline marks result incomplete`() {
        repeat(3) { i -> file("d$i/f.bin", 1) }
        var t = 0L
        val r = LargeFileScanner.scan(tmp.root, deadlineMillis = 5, nowMillis = { t += 10; t })
        assertFalse(r.complete)
    }

    @Test
    fun `unreadable root is reported`() {
        val r = LargeFileScanner.scan(File(tmp.root, "missing"))
        assertFalse(r.readable)
        assertFalse(r.complete)
        assertEquals(0L, r.totalBytes)
    }

    @Test
    fun `insertLargest keeps limit`() {
        val list = ArrayList<LargeFile>()
        listOf(5L, 9L, 1L, 7L).forEach { LargeFileScanner.insertLargest(list, LargeFile("/$it", "$it", it), 3) }
        assertEquals(listOf(9L, 7L, 5L), list.map { it.bytes })
    }
}
