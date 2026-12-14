package com.tvshot.launcher.feature.idle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleOverlayTextTest {
    private val radio = IdleNowPlaying(
        title = "Обійми",
        details = "Радіо · MP3",
        radio = IdleRadio("ХІТ", "Хіт FM", "Океан Ельзи — Обійми"),
    )
    private val music = IdleNowPlaying("Трек 04", "USB › Музика · FLAC", positionMs = 102_000L, durationMs = 245_000L)

    @Test
    fun radioShowsStationIcyAndLiveWithoutProgress() {
        assertEquals("Хіт FM", IdleOverlayText.title(radio))
        assertEquals("Океан Ельзи — Обійми", IdleOverlayText.secondary(radio))
        assertEquals(PlayingStatus.Live, IdleOverlayText.status(radio))
        // Тривалість у радіо ігнорується: жодного «00:00 — 00:00».
        assertEquals(PlayingStatus.Live, IdleOverlayText.status(radio.copy(durationMs = 1_000L)))
        assertEquals("Радіо: Хіт FM, Океан Ельзи — Обійми, наживо", IdleOverlayText.description(radio))
    }

    @Test
    fun radioWithoutIcyHasNoSecondLine() {
        val r = radio.copy(radio = IdleRadio("ХІТ", "Хіт FM", null))
        assertNull(IdleOverlayText.secondary(r))
        assertNull(IdleOverlayText.secondary(radio.copy(radio = IdleRadio("ХІТ", "Хіт FM", "  "))))
        assertNull(IdleOverlayText.secondary(radio.copy(radio = IdleRadio("ХІТ", "Хіт FM", "Хіт FM"))))
        assertEquals("Радіо: Хіт FM, наживо", IdleOverlayText.description(r))
    }

    @Test
    fun musicShowsProgress() {
        assertEquals("Трек 04", IdleOverlayText.title(music))
        assertEquals("USB › Музика · FLAC", IdleOverlayText.secondary(music))
        val s = IdleOverlayText.status(music) as PlayingStatus.Progress
        assertEquals("01:42 / 04:05", s.text)
        assertEquals(102f / 245f, s.fraction, 1e-4f)
        assertEquals("Грає: Трек 04, USB › Музика · FLAC, 01:42 з 04:05", IdleOverlayText.description(music))
    }

    @Test
    fun musicProgressIsClamped() {
        val s = IdleOverlayText.status(music.copy(positionMs = 999_000L)) as PlayingStatus.Progress
        assertEquals(1f, s.fraction, 0f)
        assertEquals("04:05 / 04:05", s.text)
    }

    @Test
    fun musicWithoutDurationHasNoBar() {
        val m = music.copy(durationMs = 0L, details = "")
        assertEquals(PlayingStatus.Playing, IdleOverlayText.status(m))
        assertNull(IdleOverlayText.secondary(m))
        assertEquals("Грає: Трек 04", IdleOverlayText.description(m))
    }

    @Test
    fun counterIsOneBasedAndOmittedWhenUnknown() {
        assertEquals("12 / 48", IdleOverlayText.counter(IdleAttribution(index = 11, total = 48)))
        assertNull(IdleOverlayText.counter(IdleAttribution(index = 0, total = 0)))
        assertNull(IdleOverlayText.counter(IdleAttribution(index = 5, total = 3)))
    }

    @Test
    fun collectionUsesAuthorNotFileId() {
        val a = IdleOverlayText.attribution("abc123.jpg", 11, 48, "Unsplash · Олива", collection = true, author = "Mathilde Ro")
        assertEquals(IdleAttribution(author = "Mathilde Ro", source = "Unsplash · Олива", index = 11, total = 48), a)
        assertEquals("Фото: Mathilde Ro, Unsplash · Олива, 12 з 48", IdleOverlayText.description(a))
        // Без credits.tsv автора немає, а ідентифікатор файлу не показується.
        val noAuthor = IdleOverlayText.attribution("abc123.jpg", 0, 48, "Unsplash · Олива", collection = true, author = null)
        assertNull(noAuthor.author)
        assertNull(noAuthor.title)
    }

    @Test
    fun folderUsesFileNameWithoutExtension() {
        val a = IdleOverlayText.attribution("Карпати.jpg", 1, 3, "Відпустка")
        assertEquals(IdleAttribution(title = "Карпати", source = "Відпустка", index = 1, total = 3), a)
        assertEquals("Карпати, Відпустка, 2 з 3", IdleOverlayText.description(a))
        // Автор для папок не береться, навіть якщо переданий; порожнє джерело пропускається.
        val b = IdleOverlayText.attribution("noext", 0, 1, " ", author = "X")
        assertEquals(IdleAttribution(title = "noext", index = 0, total = 1), b)
    }

    @Test
    fun chipNeedsAtLeastOneField() {
        assertFalse(IdleOverlayText.hasContent(IdleAttribution()))
        assertTrue(IdleOverlayText.hasContent(IdleAttribution(index = 0, total = 1)))
        assertTrue(IdleOverlayText.hasContent(IdleAttribution(source = "Моя заставка")))
    }

    @Test
    fun sourceLabels() {
        assertEquals("Unsplash · Мох", IdleOverlayText.sourceLabel(IdlePhotoSource.Accent, "Мох", "/x/collections/moss"))
        assertEquals("Моя заставка", IdleOverlayText.sourceLabel(IdlePhotoSource.Own, "Мох", "/sdcard/TVShot/Заставка"))
        assertEquals("Ілюстрації", IdleOverlayText.sourceLabel(IdlePhotoSource.Scenes, "Мох", null))
        assertEquals("USB-накопичувач", IdleOverlayText.sourceLabel(IdlePhotoSource.Usb, "Мох", "/storage/E830D36D30D3416C"))
        assertEquals("Карпати", IdleOverlayText.sourceLabel(IdlePhotoSource.Usb, "Мох", "/storage/E830/Карпати"))
        assertNull(IdleOverlayText.sourceLabel(IdlePhotoSource.Usb, "Мох", null))
    }
}
