package com.tvshot.launcher.feature.media

import org.junit.Assert.assertEquals
import org.junit.Test

class ContinueFocusTest {
    private fun item(id: String) = MediaItem(id, id, com.tvshot.launcher.core.i18n.UiText.Empty, MediaKind.Video)

    private fun state(continueIds: List<String>, ids: List<String>, focus: String?) =
        fakeMediaState().copy(continueItems = continueIds.map(::item), items = ids.map(::item), focusItemId = focus)

    @Test
    fun freshRootFocusesContinueRow() {
        val s = state(listOf("c1", "c2"), listOf("a", "b"), focus = null)
        assertEquals(ContinueTarget.Continue, continueFocusTarget(s))
        assertEquals(0, focusGridIndex(s))
    }

    @Test
    fun returningToAFileSkipsHeadersAndContinueRow() {
        val s = state(listOf("c1", "c2"), listOf("a", "b", "c"), focus = "c")
        assertEquals(ContinueTarget.Files, continueFocusTarget(s))
        // заголовок + 2 картки + заголовок «Файли» + індекс 2
        assertEquals(6, focusGridIndex(s))
    }

    @Test
    fun returnFromContinueCardFocusesThatCard() {
        val s = state(listOf("c1", "c2"), listOf("c2", "a"), focus = CONTINUE_FOCUS_PREFIX + "c2")
        assertEquals(ContinueTarget.Continue, continueFocusTarget(s))
        assertEquals("c2", continueFocusId(s))
        assertEquals("c1", continueFocusId(state(listOf("c1"), listOf("a"), focus = null)))
    }

    @Test
    fun withoutContinueRowIndexIsPlain() {
        val s = state(emptyList(), listOf("a", "b"), focus = "b")
        assertEquals(ContinueTarget.Files, continueFocusTarget(s))
        assertEquals(1, focusGridIndex(s))
    }

    @Test
    fun galleryIndexCountsMonthHeaders() {
        val june = GalleryUiSection(2026, 6, listOf("j1", "j2").map(::item))
        val may = GalleryUiSection(2026, 5, (1..6).map { item("m$it") })
        val base = fakeMediaState().copy(gallerySections = listOf(june, may))
        // Перший ряд групи: гортаємо до заголовка місяця.
        assertEquals(0, focusGridIndex(base.copy(focusItemId = "j2")))
        assertEquals(3, focusGridIndex(base.copy(focusItemId = "m1")))
        // Заголовок + 2 + заголовок + індекс 4 у травні.
        assertEquals(8, focusGridIndex(base.copy(focusItemId = "m5")))
    }
}
