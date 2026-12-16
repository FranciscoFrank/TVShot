package com.tvshot.launcher.feature.radio

import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioListsTest {
    private val all = RadioStations.all

    @Test
    fun codecDropsBlankAndDuplicates() {
        assertEquals(listOf("A", "B"), RadioLists.decode("A\n\n B \nA"))
        assertEquals(emptyList<String>(), RadioLists.decode(null))
        assertEquals("A\nB", RadioLists.encode(listOf("A", "B")))
    }

    @Test
    fun toggleFavoriteAddsAndRemoves() {
        val added = RadioLists.toggleFavorite(listOf("A"), "B")
        assertEquals(listOf("A", "B"), added)
        assertEquals(listOf("A"), RadioLists.toggleFavorite(added, "B"))
    }

    @Test
    fun recentMovesRepeatToFrontWithoutDuplicates() {
        val list = RadioLists.pushRecent(listOf("A", "B", "C"), "C")
        assertEquals(listOf("C", "A", "B"), list)
    }

    @Test
    fun recentIsCappedAtMax() {
        var list = emptyList<String>()
        for (i in 1..15) list = RadioLists.pushRecent(list, "S$i")
        assertEquals(RadioLists.MAX_RECENT, list.size)
        assertEquals("S15", list.first())
        assertEquals("S6", list.last())
    }

    @Test
    fun resolveKeepsOrderAndSkipsUnknown() {
        val result = RadioLists.resolve(listOf("RadioJazz", "Gone", "HitFM"), all)
        assertEquals(listOf("RadioJazz", "HitFM"), result.map { it.slug })
    }

    @Test
    fun forTabPicksTheRightList() {
        val fav = listOf("KissFM")
        val rec = listOf("HitFM", "KissFM")
        assertEquals(all, RadioLists.forTab(RadioTab.All, all, fav, rec))
        assertEquals(listOf("KissFM"), RadioLists.forTab(RadioTab.Favorites, all, fav, rec).map { it.slug })
        assertEquals(listOf("HitFM", "KissFM"), RadioLists.forTab(RadioTab.Recent, all, fav, rec).map { it.slug })
        assertTrue(RadioLists.forTab(RadioTab.Favorites, all, emptyList(), rec).isEmpty())
    }

    @Test
    fun counterShowsPositionOnlyForCurrentStation() {
        assertEquals("2 / 7", RadioLists.counter(all, all[1].slug))
        assertEquals("7", RadioLists.counter(all, "Nope"))
    }

    @Test
    fun emptyStatesHaveTexts() {
        RadioTab.entries.forEach {
            assertTrue(RadioLists.emptyTitle(it) != UiText.Empty)
            assertTrue(RadioLists.emptyHint(it) != UiText.Empty)
        }
    }
}
