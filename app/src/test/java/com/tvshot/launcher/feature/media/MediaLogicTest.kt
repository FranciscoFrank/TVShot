package com.tvshot.launcher.feature.media

import org.junit.Assert.assertEquals
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText
import com.tvshot.launcher.core.i18n.UiText

class MediaLogicTest {
    private val gib = 1024L * 1024 * 1024
    private val mib = 1024L * 1024

    private fun item(id: String, kind: MediaKind) = MediaItem(id, id, "", kind)
    private val sample = listOf(
        item("dir", MediaKind.Folder), item("v", MediaKind.Video),
        item("a", MediaKind.Audio), item("p", MediaKind.Photo),
    )

    @Test fun allKeepsEverything() = assertEquals(4, filterItems(sample, MediaFilter.All).size)
    @Test fun videoKeepsFoldersAndVideo() =
        assertEquals(listOf("dir", "v"), filterItems(sample, MediaFilter.Video).map { it.id })
    @Test fun musicKeepsFoldersAndAudio() =
        assertEquals(listOf("dir", "a"), filterItems(sample, MediaFilter.Music).map { it.id })
    @Test fun photoKeepsFoldersAndPhoto() =
        assertEquals(listOf("dir", "p"), filterItems(sample, MediaFilter.Photo).map { it.id })

    @Test fun breadcrumbsRoot() = assertEquals(listOf("USB"), buildBreadcrumbs(UiText.Raw("USB"), emptyList(), MediaFilter.All).map { UkText.uk(it) })
    @Test fun breadcrumbsFilter() =
        assertEquals(listOf("USB", "Відео"), buildBreadcrumbs(UiText.Raw("USB"), emptyList(), MediaFilter.Video).map { UkText.uk(it) })
    @Test fun breadcrumbsFolders() =
        assertEquals(listOf("USB", "Фільми", "2024", "Музика"), buildBreadcrumbs(UiText.Raw("USB"), listOf("Фільми", "2024"), MediaFilter.Music).map { UkText.uk(it) })

    @Test fun plural() {
        assertEquals("елемент", pluralUk(1, "елемент", "елементи", "елементів"))
        assertEquals("елементи", pluralUk(3, "елемент", "елементи", "елементів"))
        assertEquals("елементів", pluralUk(8, "елемент", "елементи", "елементів"))
        assertEquals("елементів", pluralUk(11, "елемент", "елементи", "елементів"))
        assertEquals("елементів", pluralUk(14, "елемент", "елементи", "елементів"))
        assertEquals("елемент", pluralUk(21, "елемент", "елементи", "елементів"))
        assertEquals("елементів", pluralUk(0, "елемент", "елементи", "елементів"))
    }
    @Test fun summary() = assertEquals("8 елементів · за датою ↓", itemsSummary(8, SortOrder.DateDesc))

    @Test fun sizeWholeGb() = assertEquals("32 ГБ", formatSize(32 * gib))
    @Test fun sizeTenthsGb() = assertEquals("18,7 ГБ", formatSize((18.7 * gib).toLong()))
    @Test fun sizeMb() = assertEquals("412 МБ", formatSize(412 * mib))
    @Test fun sizeBytes() = assertEquals("12 Б", formatSize(12))
    @Test fun sizeKb() = assertEquals("3 КБ", formatSize(3 * 1024))
    @Test fun sizeLargeNoFraction() = assertEquals("120 ГБ", formatSize((120.4 * gib).toLong()))
    @Test fun sizeNegative() = assertEquals("—", formatSize(-1))
    @Test fun storage() = assertEquals("32 ГБ · 18,7 ГБ вільно", storageMeta(32 * gib, (18.7 * gib).toLong()))
    @Test fun usedShare() = assertEquals(0.5f, usedFraction(100, 50), 0.0001f)
    @Test fun usedUnknown() = assertEquals(0f, usedFraction(0, 0), 0f)
}
