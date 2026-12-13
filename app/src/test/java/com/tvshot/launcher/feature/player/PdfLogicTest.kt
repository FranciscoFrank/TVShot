package com.tvshot.launcher.feature.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfLogicTest {

    @Test
    fun recognisesPdfAndPresentations() {
        assertTrue(PdfLogic.isPdf("Курсова.PDF"))
        assertFalse(PdfLogic.isPdf("slides.pptx"))
        assertTrue(PdfLogic.isPresentation("slides.pptx"))
        assertTrue(PdfLogic.isPresentation("old.PPT"))
        assertTrue(PdfLogic.isPresentation("talk.odp"))
        assertFalse(PdfLogic.isPresentation("doc.pdf"))
        assertFalse(PdfLogic.isPresentation("pptx"))
    }

    @Test
    fun fitsWideSlideToScreen() {
        // 16:9 слайд у PDF-пунктах (720×405) на весь екран 1920×1080.
        assertEquals(1920 to 1080, PdfLogic.fitSize(720, 405, 1920, 1080))
    }

    @Test
    fun fitsPortraitPageByHeight() {
        // A4 вертикально: обмежує висота.
        assertEquals(763 to 1080, PdfLogic.fitSize(595, 842, 1920, 1080))
    }

    @Test
    fun fitSizeGuardsAgainstZero() {
        assertEquals(1 to 1, PdfLogic.fitSize(0, 100, 1920, 1080))
    }

    @Test
    fun stepClampsAtEdges() {
        assertEquals(1, PdfLogic.step(0, 1, 25))
        assertEquals(0, PdfLogic.step(0, -1, 25))
        assertEquals(24, PdfLogic.step(24, 1, 25))
        assertEquals(0, PdfLogic.step(3, 1, 0))
        assertEquals("3 / 25", PdfLogic.pageLabel(2, 25))
    }
}
