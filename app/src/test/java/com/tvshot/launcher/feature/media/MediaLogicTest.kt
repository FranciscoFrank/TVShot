package com.tvshot.launcher.feature.media

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Test
import com.tvshot.launcher.core.i18n.UkText

class MediaLogicTest {
    private val gib = 1024L * 1024 * 1024
    private val mib = 1024L * 1024

    private fun item(id: String, kind: MediaKind) = MediaItem(id, id, UiText.Empty, kind)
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

    private val usb = UiText.Raw("USB")

    @Test fun breadcrumbsRoot() = assertEquals(listOf(usb), buildBreadcrumbs(usb, emptyList(), MediaFilter.All))
    @Test fun breadcrumbsFilter() =
        assertEquals(listOf(usb, UiText.res(R.string.media_filter_video)), buildBreadcrumbs(usb, emptyList(), MediaFilter.Video))
    @Test fun breadcrumbsFolders() =
        assertEquals(
            listOf(usb, UiText.Raw("Фільми"), UiText.Raw("2024"), UiText.res(R.string.media_filter_music)),
            buildBreadcrumbs(usb, listOf("Фільми", "2024"), MediaFilter.Music),
        )

    @Test fun summary() = assertEquals(
        UiText.res(R.string.media_summary, UiText.plural(R.plurals.media_item_count, 8), UiText.res(R.string.media_sort_date_desc)),
        itemsSummary(8, SortOrder.DateDesc),
    )

    private fun unit(id: Int) = UiText.res(id)
    @Test fun sizeWholeGb() = assertEquals(UiText.res(R.string.media_size_whole, 32, unit(R.string.media_unit_gb)), sizeText(32 * gib))
    @Test fun sizeTenthsGb() =
        assertEquals(UiText.res(R.string.media_size_tenths, 18, 7, unit(R.string.media_unit_gb)), sizeText((18.7 * gib).toLong()))
    @Test fun sizeMb() = assertEquals(UiText.res(R.string.media_size_whole, 412, unit(R.string.media_unit_mb)), sizeText(412 * mib))
    @Test fun sizeBytes() = assertEquals(UiText.res(R.string.media_size_whole, 12, unit(R.string.media_unit_b)), sizeText(12))
    @Test fun sizeKb() = assertEquals(UiText.res(R.string.media_size_whole, 3, unit(R.string.media_unit_kb)), sizeText(3 * 1024))
    @Test fun sizeLargeNoFraction() =
        assertEquals(UiText.res(R.string.media_size_whole, 120, unit(R.string.media_unit_gb)), sizeText((120.4 * gib).toLong()))
    @Test fun sizeNegative() = assertEquals(UiText.Raw("—"), sizeText(-1))
    @Test fun storage() = assertEquals(
        UiText.res(R.string.media_storage_meta, sizeText(32 * gib), sizeText((18.7 * gib).toLong())),
        storageMeta(32 * gib, (18.7 * gib).toLong()),
    )

    @Test fun sizeTextInBothLanguages() {
        assertEquals("18,7 ГБ", UkText.uk(sizeText((18.7 * gib).toLong())))
        assertEquals("18.7 GB", UkText.en(sizeText((18.7 * gib).toLong())))
        assertEquals("32 ГБ", UkText.uk(sizeText(32 * gib)))
        assertEquals("12 Б", UkText.uk(sizeText(12)))
        assertEquals("—", UkText.uk(sizeText(-1)))
        assertEquals("18,7", UkText.uk(sizeNumberText((18.7 * gib).toLong())))
        assertEquals(sizeUnitIndex(32 * gib), sizeUnitIndex((18.7 * gib).toLong()))
    }
    @Test fun usedShare() = assertEquals(0.5f, usedFraction(100, 50), 0.0001f)
    @Test fun usedUnknown() = assertEquals(0f, usedFraction(0, 0), 0f)
}
