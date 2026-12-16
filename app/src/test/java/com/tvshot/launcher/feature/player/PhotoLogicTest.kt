package com.tvshot.launcher.feature.player

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoLogicTest {
    @Test fun sampleSizeKeepsAtLeastTargetSize() {
        assertEquals(1, sampleSizeFor(1920, 1080))
        assertEquals(1, sampleSizeFor(3000, 2000))
        assertEquals(2, sampleSizeFor(4032, 3024))
        assertEquals(4, sampleSizeFor(8000, 4500))
        assertEquals(1, sampleSizeFor(0, 0))
    }

    @Test fun fitKeepsAspectAndNeverUpscales() {
        assertEquals(1440 to 1080, fitWithin(2016, 1512))
        assertEquals(640 to 480, fitWithin(640, 480))
        assertEquals(1080 to 1080, fitWithin(1080, 1080))
        assertEquals(1920 to 1080, fitWithin(3840, 2160))
    }

    @Test fun fitResultWithinLimits() {
        val (w, h) = fitWithin(5000, 100)
        assertTrue(w <= PhotoMaxWidth && h <= PhotoMaxHeight)
    }

    @Test fun exifRotation() {
        assertEquals(0, exifRotationDegrees(1))
        assertEquals(90, exifRotationDegrees(6))
        assertEquals(180, exifRotationDegrees(3))
        assertEquals(270, exifRotationDegrees(8))
        assertEquals(0, exifRotationDegrees(0))
    }

    @Test fun rgb565OnlyWithoutAlphaFormats() {
        assertTrue(prefersRgb565("JPG"))
        assertTrue(prefersRgb565("jpeg"))
        assertFalse(prefersRgb565("png"))
        assertFalse(prefersRgb565("webp"))
    }

    @Test fun rotatedScale() {
        assertEquals(1f, rotatedFitScale(1920f, 1080f, 1920, 1080, 0), 0f)
        assertEquals(1f, rotatedFitScale(1920f, 1080f, 1920, 1080, 2), 0f)
        // 16:9 кадр у 16:9 вікні, повернутий на 90°, має зменшитися до 1080/1920.
        assertEquals(1080f / 1920f, rotatedFitScale(1920f, 1080f, 1920, 1080, 1), 0.0001f)
        assertEquals(1920f / 1080f, rotatedFitScale(1080f, 1920f, 1920, 1080, 1), 0.0001f)
    }

    @Test fun errorMessageMentionsHeic() {
        assertEquals(UiText.res(R.string.player_photo_error_heic), photoErrorMessage("HEIC"))
        assertEquals(UiText.res(R.string.player_photo_error_generic), photoErrorMessage("jpg"))
    }

    @Test fun metaOmitsUnknownResolution() {
        assertEquals("12 / 48", photoMeta(11, 48, 0, 0))
        assertEquals("12 / 48 · 4032×3024", photoMeta(11, 48, 4032, 3024))
    }
}
