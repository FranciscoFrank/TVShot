package com.tvshot.launcher.feature.settings.system.storage

import com.tvshot.launcher.core.i18n.UkText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.PackageSize
import com.tvshot.launcher.core.system.storage.LargeFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StorageLogicTest {
    private val mb = 1024L * 1024
    private val gb = 1024L * mb

    @Test
    fun `system is the remainder of used space`() {
        val b = StorageLogic.breakdown(totalBytes = 10 * gb, freeBytes = 4 * gb, apps = 2 * gb, cache = gb, media = gb)
        assertEquals(2 * gb, b.systemBytes)
        assertEquals(10 * gb, b.appsBytes + b.cacheBytes + b.mediaBytes + b.systemBytes + b.freeBytes)
    }

    @Test
    fun `oversized categories are scaled into used space`() {
        val b = StorageLogic.breakdown(totalBytes = 10 * gb, freeBytes = 6 * gb, apps = 4 * gb, cache = 2 * gb, media = 2 * gb)
        assertEquals(0L, b.systemBytes)
        val used = b.appsBytes + b.cacheBytes + b.mediaBytes
        assertTrue(used <= 4 * gb)
        assertTrue(used >= 4 * gb - 3)
        assertEquals(2 * b.cacheBytes, b.appsBytes)
    }

    @Test
    fun `negative and impossible inputs are clamped`() {
        val b = StorageLogic.breakdown(totalBytes = 5 * gb, freeBytes = 9 * gb, apps = -1, cache = 0, media = 0)
        assertEquals(5 * gb, b.freeBytes)
        assertEquals(0L, b.appsBytes)
        assertEquals(0L, b.systemBytes)
    }

    @Test
    fun `fractions never exceed one and follow order`() {
        val b = StorageLogic.breakdown(10 * gb, 5 * gb, 2 * gb, gb, gb)
        val f = StorageLogic.fractions(b)
        assertEquals(StorageCategory.entries, f.map { it.first })
        assertEquals(1.0, f.sumOf { it.second.toDouble() }, 0.001)
        assertEquals(0.2f, f[0].second, 0.001f)
        assertTrue(StorageLogic.fractions(StorageLogic.breakdown(0, 0, 0, 0, 0)).all { it.second == 0f })
    }

    @Test
    fun `free summary uses decimal comma`() {
        // Decimal comma in Ukrainian; the unit is dropped from the free part when both share it.
        assertEquals("2,3 з 4,6 ГБ вільно", UkText.uk(StorageLogic.freeSummary((4.6 * gb).toLong(), (2.3 * gb).toLong())))
        assertEquals("2.3 of 4.6 GB free", UkText.en(StorageLogic.freeSummary((4.6 * gb).toLong(), (2.3 * gb).toLong())))
        assertEquals("512 МБ з 4,6 ГБ вільно", UkText.uk(StorageLogic.freeSummary((4.6 * gb).toLong(), 512L shl 20)))
    }

    private val pkgs = listOf(
        StoragePackage("a.data", "Data", codeOnData = true),
        StoragePackage("b.sys", "Sys", codeOnData = false),
        StoragePackage("c.none", "None", codeOnData = true),
    )
    private val sizes = mapOf(
        "a.data" to PackageSize(codeBytes = 100 * mb, dataBytes = 300 * mb, cacheBytes = 50 * mb),
        "b.sys" to PackageSize(codeBytes = 500 * mb, dataBytes = 10 * mb, cacheBytes = 5 * mb),
    )

    @Test
    fun `system apk code does not count towards data partition`() {
        assertEquals(410 * mb, StorageLogic.appsBytes(pkgs, sizes))
        assertEquals(55 * mb, StorageLogic.cacheBytes(pkgs, sizes))
    }

    @Test
    fun `largest merges caches data and files by size`() {
        val files = listOf(LargeFile("/s/Відпустка.mkv", "Відпустка.mkv", 1100 * mb))
        val items = StorageLogic.largest(pkgs, sizes, files)
        assertEquals(
            listOf(UiText.Raw("Відпустка.mkv"), UiText.res(R.string.system_storage_largest_data, "Data"), UiText.res(R.string.system_storage_largest_cache, "Data")),
            items.map { it.title },
        )
        assertEquals(LargestKind.File, items[0].kind)
        assertEquals("a.data", items[1].packageName)
    }

    @Test
    fun `largest skips small entries respects limit and exclusions`() {
        val many = (1..10).map { LargeFile("/f$it", "f$it", (100L + it) * mb) }
        assertEquals(3, StorageLogic.largest(emptyList(), emptyMap(), many, limit = 3).size)
        assertTrue(StorageLogic.largest(pkgs, sizes, emptyList(), excludePackages = setOf("a.data")).isEmpty())
        assertEquals(UiText.Raw("f10"), StorageLogic.largest(emptyList(), emptyMap(), many).first().title)
    }

    @Test
    fun `action labels`() {
        val x = UiText.Raw("x")
        assertEquals(UiText.res(R.string.system_storage_action_clear), StorageLogic.actionLabel(LargestItem(LargestKind.Cache, x, 1, "p")))
        assertEquals(UiText.res(R.string.system_storage_action_open), StorageLogic.actionLabel(LargestItem(LargestKind.Data, x, 1, "p")))
        assertNull(StorageLogic.actionLabel(LargestItem(LargestKind.File, x, 1)))
    }

    @Test
    fun `hint warns only when space is low`() {
        assertEquals(UiText.res(R.string.system_storage_hint_title), StorageLogic.hintTitle(2 * gb, 500 * mb))
        assertEquals("Місця мало: 120 МБ", UkText.of(StorageLogic.hintTitle(120 * mb, 500 * mb)))
    }
}
