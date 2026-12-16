package com.tvshot.launcher.feature.idle

import com.tvshot.launcher.core.i18n.UkText
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.TestDateNames
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.feature.settings.IdleClockContent
import com.tvshot.launcher.feature.settings.IdleMode
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleSceneLogicTest {
    private fun entry(name: String, type: MediaType = MediaType.Photo, dir: Boolean = false, unsupported: Boolean = false) =
        MediaEntry(name, "/s/$name", dir, 1, 0, type, unsupported)

    @Test
    fun clockModeFollowsContent() {
        val p = IdleSceneLogic.plan(IdleMode.Clock, IdleClockContent.TimeOnly, hasPhoto = true)
        assertEquals(IdleScenePlan(IdleSceneKind.Clock, showClock = true, showDate = false), p)
        assertFalse(IdleSceneLogic.plan(IdleMode.Clock, IdleClockContent.None, true).showClock)
    }

    @Test
    fun photoModesNeedAPhoto() {
        val photoOnly = IdleSceneLogic.plan(IdleMode.Photo, IdleClockContent.TimeAndDate, hasPhoto = true)
        assertEquals(IdleSceneKind.Photo, photoOnly.kind)
        assertFalse(photoOnly.showClock)
        val both = IdleSceneLogic.plan(IdleMode.PhotoClock, IdleClockContent.TimeAndDate, hasPhoto = true)
        assertTrue(both.showClock && both.showDate)
        assertFalse(IdleSceneLogic.plan(IdleMode.PhotoClock, IdleClockContent.None, true).showClock)
    }

    @Test
    fun missingPhotosFallBackToClock() {
        for (mode in listOf(IdleMode.Photo, IdleMode.PhotoClock)) {
            val p = IdleSceneLogic.plan(mode, IdleClockContent.None, hasPhoto = false)
            assertEquals(IdleSceneKind.Clock, p.kind)
            assertTrue(p.showClock)
        }
    }

    @Test
    fun timeFormat() {
        val t = LocalDateTime.of(2026, 12, 3, 9, 5, 7)
        assertEquals("09:05", IdleSceneLogic.time(t, seconds = false))
        assertEquals("09:05:07", IdleSceneLogic.time(t, seconds = true))
        assertEquals("ЧЕТВЕР · 3 ГРУДНЯ", IdleSceneLogic.date(t, TestDateNames.uk))
    }

    @Test
    fun photosFilterAndSort() {
        val list = listOf(
            entry("b.JPG"), entry("a.png"), entry("clip.mp4", MediaType.Video),
            entry("sub", MediaType.Other, dir = true), entry("c.heic", unsupported = true),
        )
        assertEquals(listOf("a.png", "b.JPG"), IdleSceneLogic.photos(list).map { it.name })
    }

    @Test
    fun nextIndexWraps() {
        assertEquals(1, IdleSceneLogic.nextIndex(0, 3))
        assertEquals(0, IdleSceneLogic.nextIndex(2, 3))
        assertEquals(0, IdleSceneLogic.nextIndex(5, 0))
    }

    @Test
    fun cropOnlyWideFrames() {
        assertTrue(IdleSceneLogic.cropsToFill(1920, 1080))
        assertFalse(IdleSceneLogic.cropsToFill(1440, 1080))
        assertFalse(IdleSceneLogic.cropsToFill(1080, 1920))
        assertFalse(IdleSceneLogic.cropsToFill(0, 0))
    }

    @Test
    fun folderLabel() {
        assertEquals("Photos", UkText.of(IdleSceneLogic.folderText("/storage/AB12/Photos/")))
        assertEquals("USB-накопичувач", UkText.of(IdleSceneLogic.folderText("/storage/E830D36D30D3416C")))
        assertNull(IdleSceneLogic.folderText(null))
        assertNull(IdleSceneLogic.folderText("/"))
    }

    @Test
    fun ownSlidesKeepPhotosAndVideosByName() {
        val entries = listOf(
            entry("b.mp4", MediaType.Video),
            entry("song.mp3", MediaType.Music),
            entry("A.jpg"),
            entry("sub", dir = true),
            entry("x.heic", unsupported = true),
            entry("notes.txt", MediaType.Other),
        )
        assertEquals(listOf("A.jpg", "b.mp4"), IdleSceneLogic.slides(entries).map { it.name })
        assertEquals(listOf("A.jpg"), IdleSceneLogic.photos(entries).map { it.name })
    }

    @Test
    fun legacyFilesLabelUsesUkrainianPlurals() {
        assertEquals("порожньо", UkText.uk(IdleSceneLogic.filesText(0)))
        assertEquals("1 файл", UkText.uk(IdleSceneLogic.filesText(1)))
        assertEquals("3 файли", UkText.uk(IdleSceneLogic.filesText(3)))
        assertEquals("5 файлів", UkText.uk(IdleSceneLogic.filesText(5)))
        assertEquals("11 файлів", UkText.uk(IdleSceneLogic.filesText(11)))
        assertEquals("21 файл", UkText.uk(IdleSceneLogic.filesText(21)))
        assertEquals("22 файли", UkText.uk(IdleSceneLogic.filesText(22)))
        assertEquals("112 файлів", UkText.uk(IdleSceneLogic.filesText(112)))
    }

    @Test
    fun filesTextUsesPlurals() {
        assertEquals(UiText.res(R.string.idle_files_empty), IdleSceneLogic.filesText(0))
        assertEquals(UiText.plural(R.plurals.idle_files_count, 3, 3), IdleSceneLogic.filesText(3))
    }

    @Test
    fun folderText() {
        assertEquals(UiText.Raw("Photos"), IdleSceneLogic.folderText("/storage/AB12/Photos/"))
        assertEquals(UiText.res(R.string.player_folder_usb), IdleSceneLogic.folderText("/storage/E830D36D30D3416C"))
        assertNull(IdleSceneLogic.folderText(null))
        assertNull(IdleSceneLogic.folderText("/"))
    }
}
