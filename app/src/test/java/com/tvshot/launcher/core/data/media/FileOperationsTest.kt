package com.tvshot.launcher.core.data.media

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class FileOperationsTest {
    @get:Rule val tmp = TemporaryFolder()
    private val ops = JavaFileOperations()

    private fun file(dir: File, name: String, text: String = "data"): File =
        File(dir, name).apply { parentFile?.mkdirs(); writeText(text) }

    private fun reason(block: () -> Unit): FileOpError {
        try {
            block()
        } catch (e: FileOpException) {
            return e.reason
        }
        fail("Очікувалася FileOpException")
        throw IllegalStateException()
    }

    @Test fun uniqueNameKeepsFreeNameAndAddsCounterBeforeExtension() {
        assertEquals("a.mp4", FileNames.unique("a.mp4", false) { false })
        assertEquals("a (2).mp4", FileNames.unique("a.mp4", false) { it == "a.mp4" })
        assertEquals("a (3).mp4", FileNames.unique("a.mp4", false) { it == "a.mp4" || it == "a (2).mp4" })
        assertEquals("v1.2 (2)", FileNames.unique("v1.2", true) { it == "v1.2" })
        assertEquals(".hid (2)", FileNames.unique(".hid", false) { it == ".hid" })
    }

    @Test fun validatesNames() {
        assertNull(FileNames.validate("Фільм 2.mkv"))
        assertNotNull(FileNames.validate("  "))
        assertNotNull(FileNames.validate("a/b"))
        assertNotNull(FileNames.validate(".."))
        assertNotNull(FileNames.validate(".приховано"))
        assertNotNull(FileNames.validate("x".repeat(300)))
    }

    @Test fun copiesFileAndReportsProgress() {
        val src = file(tmp.root, "a.txt", "x".repeat(1000))
        val dst = tmp.newFolder("dst")
        var last = -1L
        val result = ops.copy(src, dst, FileOpControl(onProgress = { last = it.doneBytes }))
        assertEquals(File(dst, "a.txt"), result)
        assertEquals(1000L, result.length())
        assertEquals(1000L, last)
        assertTrue(src.exists())
    }

    @Test fun copyIntoSameFolderGetsNumberedName() {
        val src = file(tmp.root, "a.txt")
        assertEquals("a (2).txt", ops.copy(src, tmp.root).name)
        assertEquals("a (3).txt", ops.copy(src, tmp.root).name)
    }

    @Test fun copiesFolderRecursively() {
        val src = tmp.newFolder("album")
        file(src, "1.mp3", "11")
        file(src, "sub/2.mp3", "222")
        File(src, "empty").mkdirs()
        val dst = tmp.newFolder("dst")
        val result = ops.copy(src, dst)
        assertEquals("11", File(result, "1.mp3").readText())
        assertEquals("222", File(result, "sub/2.mp3").readText())
        assertTrue(File(result, "empty").isDirectory)
    }

    @Test fun folderCannotBeCopiedIntoItself() {
        val src = tmp.newFolder("a")
        val inner = File(src, "b").apply { mkdir() }
        assertEquals(FileOpError.IntoItself, reason { ops.copy(src, inner) })
        assertEquals(FileOpError.IntoItself, reason { ops.move(src, inner) })
    }

    @Test fun cancelledCopyRemovesPartialTarget() {
        val src = tmp.newFolder("a")
        file(src, "1.bin", "x".repeat(1000))
        val dst = tmp.newFolder("dst")
        assertEquals(FileOpError.Cancelled, reason { ops.copy(src, dst, FileOpControl(isCancelled = { true })) })
        assertEquals(0, dst.listFiles()!!.size)
        assertTrue(src.exists())
    }

    @Test fun moveRenamesAndKeepsContent() {
        val src = file(tmp.root, "a.txt", "hi")
        val dst = tmp.newFolder("dst")
        val result = ops.move(src, dst)
        assertFalse(src.exists())
        assertEquals("hi", result.readText())
    }

    @Test fun moveToSameFolderIsRejected() {
        val src = file(tmp.root, "a.txt")
        assertEquals(FileOpError.SameLocation, reason { ops.move(src, tmp.root) })
        assertTrue(src.exists())
    }

    @Test fun moveAvoidsOverwrite() {
        val src = file(tmp.root, "a.txt", "new")
        val dst = tmp.newFolder("dst")
        file(dst, "a.txt", "old")
        val result = ops.move(src, dst)
        assertEquals("a (2).txt", result.name)
        assertEquals("old", File(dst, "a.txt").readText())
    }

    @Test fun renameChecksNameAndConflict() {
        val a = file(tmp.root, "a.txt")
        file(tmp.root, "b.txt")
        assertEquals(FileOpError.Exists, reason { ops.rename(a, "b.txt") })
        assertEquals(FileOpError.InvalidName, reason { ops.rename(a, "x/y") })
        assertEquals(FileOpError.InvalidName, reason { ops.rename(a, " ") })
        val r = ops.rename(a, " c.txt ")
        assertEquals("c.txt", r.name)
        assertTrue(r.exists())
        assertFalse(a.exists())
    }

    @Test fun deletesFolderRecursively() {
        val dir = tmp.newFolder("d")
        file(dir, "x/y/z.txt")
        ops.delete(dir)
        assertFalse(dir.exists())
    }

    @Test fun deleteMissingFileReportsNotFound() {
        assertEquals(FileOpError.NotFound, reason { ops.delete(File(tmp.root, "none")) })
    }

    @Test fun createsFolderAndRejectsDuplicate() {
        val d = ops.createFolder(tmp.root, "Нова")
        assertTrue(d.isDirectory)
        assertEquals(FileOpError.Exists, reason { ops.createFolder(tmp.root, "Нова") })
        assertEquals(FileOpError.InvalidName, reason { ops.createFolder(tmp.root, "") })
    }

    @Test fun readOnlyTargetIsReportedAsNotWritable() {
        val src = file(tmp.root, "a.txt")
        val ro = tmp.newFolder("ro")
        if (!ro.setWritable(false) || ro.canWrite()) return // права не діють (root/Windows)
        try {
            assertEquals(FileOpError.NotWritable, reason { ops.copy(src, ro) })
        } finally {
            ro.setWritable(true)
        }
    }
}
