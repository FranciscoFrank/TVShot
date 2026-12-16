package com.tvshot.launcher.feature.idle

import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.feature.settings.collectionLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleCollectionsTest {
    @Test
    fun accentFoldersMatchPushScript() {
        // scripts/push-collections.sh заливає саме в ці теки.
        assertEquals("olive", IdleCollections.dirName(Accent.Olive))
        assertEquals("moss", IdleCollections.dirName(Accent.Moss))
        assertEquals("khaki", IdleCollections.dirName(Accent.Khaki))
    }

    @Test
    fun onlyPhotoFilesCount() {
        assertTrue(IdleCollections.isPhoto("8oIOmiRpv48.jpg"))
        assertTrue(IdleCollections.isPhoto("a.WEBP"))
        assertFalse(IdleCollections.isPhoto("manifest.tsv"))
        assertFalse(IdleCollections.isPhoto("jpg"))
    }

    @Test
    fun creditsParseIdAndAuthor() {
        val text = "CWwYdFYKIw0\tMathilde Ro\n\nbad-line\n21Os74crDh0\tMax\r\nempty\t \n"
        assertEquals(
            mapOf("CWwYdFYKIw0" to "Mathilde Ro", "21Os74crDh0" to "Max"),
            IdleCollections.parseCredits(text),
        )
    }

    @Test
    fun defaultSourceIsAccentCollection() {
        assertEquals(IdlePhotoSource.Accent, IdleSettingsState().photoSource)
    }

    @Test
    fun collectionLabelShowsCountOrMissingPhotos() {
        assertEquals("Хакі · 16 фото", collectionLabel(Accent.Khaki, 16, "Хакі"))
        assertEquals("Мох · фото не завантажено", collectionLabel(Accent.Moss, 0, "Мох"))
        assertEquals("Олива", collectionLabel(Accent.Olive, null, "Олива"))
    }
}
