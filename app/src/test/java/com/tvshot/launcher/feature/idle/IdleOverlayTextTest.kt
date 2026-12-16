package com.tvshot.launcher.feature.idle

import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleOverlayTextTest {
    private val radio = IdleNowPlaying(
        title = "Обійми",
        details = UiText.Raw("Радіо · MP3"),
        radio = IdleRadio("ХІТ", "Хіт FM", "Океан Ельзи — Обійми"),
    )
    private val music = IdleNowPlaying("Трек 04", UiText.Raw("USB › Музика · FLAC"), positionMs = 102_000L, durationMs = 245_000L)

    @Test
    fun radioShowsStationIcyAndLiveWithoutProgress() {
        assertEquals("Хіт FM", IdleOverlayText.title(radio))
        assertEquals(UiText.Raw("Океан Ельзи — Обійми"), IdleOverlayText.secondary(radio))
        assertEquals(PlayingStatus.Live, IdleOverlayText.status(radio))
        // Тривалість у радіо ігнорується: жодного «00:00 — 00:00».
        assertEquals(PlayingStatus.Live, IdleOverlayText.status(radio.copy(durationMs = 1_000L)))
        assertEquals(
            join(UiText.res(R.string.idle_description_radio, "Хіт FM"), UiText.Raw("Океан Ельзи — Обійми"), UiText.res(R.string.idle_description_live)),
            IdleOverlayText.description(radio),
        )
    }

    @Test
    fun radioWithoutIcyHasNoSecondLine() {
        val r = radio.copy(radio = IdleRadio("ХІТ", "Хіт FM", null))
        assertNull(IdleOverlayText.secondary(r))
        assertNull(IdleOverlayText.secondary(radio.copy(radio = IdleRadio("ХІТ", "Хіт FM", "  "))))
        assertNull(IdleOverlayText.secondary(radio.copy(radio = IdleRadio("ХІТ", "Хіт FM", "Хіт FM"))))
        assertEquals(
            join(UiText.res(R.string.idle_description_radio, "Хіт FM"), UiText.res(R.string.idle_description_live)),
            IdleOverlayText.description(r),
        )
    }

    @Test
    fun musicShowsProgress() {
        assertEquals("Трек 04", IdleOverlayText.title(music))
        assertEquals(UiText.Raw("USB › Музика · FLAC"), IdleOverlayText.secondary(music))
        val s = IdleOverlayText.status(music) as PlayingStatus.Progress
        assertEquals("01:42 / 04:05", s.text)
        assertEquals("01:42", s.position)
        assertEquals(102f / 245f, s.fraction, 1e-4f)
        assertEquals(
            join(
                UiText.res(R.string.idle_description_music, "Трек 04"),
                UiText.Raw("USB › Музика · FLAC"),
                UiText.res(R.string.idle_description_progress, "01:42", "04:05"),
            ),
            IdleOverlayText.description(music),
        )
    }

    @Test
    fun musicProgressIsClamped() {
        val s = IdleOverlayText.status(music.copy(positionMs = 999_000L)) as PlayingStatus.Progress
        assertEquals(1f, s.fraction, 0f)
        assertEquals("04:05 / 04:05", s.text)
    }

    @Test
    fun musicWithoutDurationHasNoBar() {
        val m = music.copy(durationMs = 0L, details = UiText.Empty)
        assertEquals(PlayingStatus.Playing, IdleOverlayText.status(m))
        assertNull(IdleOverlayText.secondary(m))
        assertEquals(UiText.res(R.string.idle_description_music, "Трек 04"), IdleOverlayText.description(m))
    }

    @Test
    fun counterIsOneBasedAndOmittedWhenUnknown() {
        assertEquals("12 / 48", IdleOverlayText.counter(IdleAttribution(index = 11, total = 48)))
        assertNull(IdleOverlayText.counter(IdleAttribution(index = 0, total = 0)))
        assertNull(IdleOverlayText.counter(IdleAttribution(index = 5, total = 3)))
    }

    @Test
    fun collectionUsesAuthorNotFileId() {
        val a = IdleOverlayText.attribution("abc123.jpg", 11, 48, UiText.Raw("Unsplash · Олива"), collection = true, author = "Mathilde Ro")
        assertEquals(IdleAttribution(author = "Mathilde Ro", source = UiText.Raw("Unsplash · Олива"), index = 11, total = 48), a)
        assertEquals(
            join(
                UiText.res(R.string.idle_description_photo_by, "Mathilde Ro"),
                UiText.Raw("Unsplash · Олива"),
                UiText.res(R.string.idle_description_counter, 12, 48),
            ),
            IdleOverlayText.description(a),
        )
        // Без credits.tsv автора немає, а ідентифікатор файлу не показується.
        val noAuthor = IdleOverlayText.attribution("abc123.jpg", 0, 48, UiText.Raw("Unsplash · Олива"), collection = true, author = null)
        assertNull(noAuthor.author)
        assertNull(noAuthor.title)
    }

    @Test
    fun folderUsesFileNameWithoutExtension() {
        val a = IdleOverlayText.attribution("Карпати.jpg", 1, 3, UiText.Raw("Відпустка"))
        assertEquals(IdleAttribution(title = "Карпати", source = UiText.Raw("Відпустка"), index = 1, total = 3), a)
        assertEquals(
            join(
                UiText.Raw("Карпати"),
                UiText.Raw("Відпустка"),
                UiText.res(R.string.idle_description_counter, 2, 3),
            ),
            IdleOverlayText.description(a),
        )
        // Автор для папок не береться, навіть якщо переданий; порожнє джерело пропускається.
        val b = IdleOverlayText.attribution("noext", 0, 1, UiText.Raw(" "), author = "X")
        assertEquals(IdleAttribution(title = "noext", index = 0, total = 1), b)
    }

    @Test
    fun chipNeedsAtLeastOneField() {
        assertFalse(IdleOverlayText.hasContent(IdleAttribution()))
        assertTrue(IdleOverlayText.hasContent(IdleAttribution(index = 0, total = 1)))
        assertTrue(IdleOverlayText.hasContent(IdleAttribution(source = UiText.res(R.string.idle_source_own))))
    }

    @Test
    fun sourceLabels() {
        assertEquals(UiText.res(R.string.idle_source_unsplash, "Мох"), IdleOverlayText.sourceLabel(IdlePhotoSource.Accent, "Мох", "/x/collections/moss"))
        assertEquals(UiText.res(R.string.idle_source_own), IdleOverlayText.sourceLabel(IdlePhotoSource.Own, "Мох", "/sdcard/TVShot/Заставка"))
        assertEquals(UiText.res(R.string.idle_source_scenes), IdleOverlayText.sourceLabel(IdlePhotoSource.Scenes, "Мох", null))
        assertEquals(UiText.res(R.string.player_folder_usb), IdleOverlayText.sourceLabel(IdlePhotoSource.Usb, "Мох", "/storage/E830D36D30D3416C"))
        assertEquals(UiText.Raw("Карпати"), IdleOverlayText.sourceLabel(IdlePhotoSource.Usb, "Мох", "/storage/E830/Карпати"))
        assertNull(IdleOverlayText.sourceLabel(IdlePhotoSource.Usb, "Мох", null))
    }

    private fun join(vararg parts: UiText): UiText =
        parts.reduce { acc, next -> UiText.res(R.string.idle_description_join, acc, next) }
}
