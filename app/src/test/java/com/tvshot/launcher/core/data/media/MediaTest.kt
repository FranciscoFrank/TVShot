package com.tvshot.launcher.core.data.media

import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MediaTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun e(name: String, dir: Boolean = false, size: Long = 0, mod: Long = 0) =
        MediaEntry(name, "/r/$name", dir, size, mod, if (dir) MediaType.Other else MediaClassifier.classify(name))

    @Test fun classifiesByExtension() {
        assertEquals(MediaType.Video, MediaClassifier.classify("A.MKV"))
        assertEquals(MediaType.Music, MediaClassifier.classify("t.flac"))
        assertEquals(MediaType.Photo, MediaClassifier.classify("p.JPG"))
        assertEquals(MediaType.Other, MediaClassifier.classify("readme"))
        assertTrue(MediaClassifier.isUnsupported("x.HEIC"))
        assertFalse(MediaClassifier.isUnsupported("x.jpg"))
    }

    @Test fun browserSkipsHiddenAndSystemDirsAndFlagsHeic() = runBlocking {
        val root = tmp.newFolder("vol")
        File(root, ".hidden.mp4").writeText("x")
        File(root, "Android").mkdir()
        File(root, "LOST.DIR").mkdir()
        File(root, "Фільми").mkdir()
        File(root, "a.mp4").writeText("12345")
        File(root, "b.heic").writeText("1")
        val list = MediaBrowser(Dispatchers.Unconfined).list(root)
        assertEquals(setOf("Фільми", "a.mp4", "b.heic"), list.map { it.name }.toSet())
        assertEquals(5L, list.first { it.name == "a.mp4" }.sizeBytes)
        assertTrue(list.first { it.name == "b.heic" }.unsupported)
        assertTrue(list.first { it.name == "Фільми" }.isDirectory)
    }

    @Test fun cacheHitsUntilMtimeChangesAndInvalidates() {
        val root = tmp.newFolder("v2")
        File(root, "a.mp3").writeText("x")
        root.setLastModified(1_000_000L)
        val b = MediaBrowser(Dispatchers.Unconfined)
        assertEquals(1, b.listBlocking(root).size)
        File(root, "b.mp3").writeText("x")
        root.setLastModified(1_000_000L)
        assertEquals(1, b.listBlocking(root).size)
        root.setLastModified(2_000_000L)
        assertEquals(2, b.listBlocking(root).size)
        File(root, "c.mp3").writeText("x")
        root.setLastModified(2_000_000L)
        b.invalidateUnder(root)
        assertEquals(3, b.listBlocking(root).size)
        File(root, "d.mp3").writeText("x")
        root.setLastModified(2_000_000L)
        b.retainRoots(emptyList())
        assertEquals(4, b.listBlocking(root).size)
    }

    @Test fun missingFolderIsEmpty() {
        assertTrue(MediaBrowser(Dispatchers.Unconfined).listBlocking(File(tmp.root, "nope")).isEmpty())
    }

    @Test fun filterKeepsFolders() {
        val all = listOf(e("d", true), e("a.mp4"), e("b.mp3"), e("c.jpg"), e("z.txt"))
        assertEquals(listOf("d", "a.mp4"), filterEntries(all, TypeFilter.Video).map { it.name })
        assertEquals(listOf("d", "b.mp3"), filterEntries(all, TypeFilter.Music).map { it.name })
        assertEquals(listOf("d", "c.jpg"), filterEntries(all, TypeFilter.Photo).map { it.name })
        assertEquals(5, filterEntries(all, TypeFilter.All).size)
    }

    @Test fun naturalOrder() {
        val names = listOf("Серія 10", "серія 2", "Серія 1", "Серія 02a")
        assertEquals(listOf("Серія 1", "серія 2", "Серія 02a", "Серія 10"), names.sortedWith(NaturalOrder))
    }

    @Test fun foldersFirstThenSort() {
        val list = listOf(e("b.mp4", size = 5, mod = 1), e("zdir", true, mod = 0), e("a.mp4", size = 9, mod = 2), e("adir", true))
        assertEquals(listOf("adir", "zdir", "a.mp4", "b.mp4"), sortEntries(list, EntrySort.NameAsc).map { it.name })
        assertEquals(listOf("zdir", "adir", "b.mp4", "a.mp4"), sortEntries(list, EntrySort.NameDesc).map { it.name })
        assertEquals(listOf("adir", "zdir", "a.mp4", "b.mp4"), sortEntries(list, EntrySort.DateDesc).map { it.name })
        assertEquals(listOf("adir", "zdir", "b.mp4", "a.mp4"), sortEntries(list, EntrySort.SizeAsc).map { it.name })
    }

    @Test fun breadcrumbsAndParent() {
        assertEquals(listOf("USB"), breadcrumbsFor("USB", "/storage/X", "/storage/X"))
        assertEquals(listOf("USB", "Фільми", "2025"), breadcrumbsFor("USB", "/storage/X/", "/storage/X/Фільми/2025"))
        assertEquals("/storage/X/Фільми", parentWithinRoot("/storage/X", "/storage/X/Фільми/2025"))
        assertEquals("/storage/X", parentWithinRoot("/storage/X", "/storage/X/Фільми"))
        assertNull(parentWithinRoot("/storage/X", "/storage/X"))
        assertTrue(relativeSegments("/storage/X", "/other/Y").isEmpty())
    }
}
