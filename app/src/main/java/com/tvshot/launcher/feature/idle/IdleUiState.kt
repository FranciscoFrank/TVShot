package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.i18n.UiText

@Immutable
data class IdleWeather(val temperature: String, val condition: String)

/**
 * Що грає на заставці: музика ([title], [details] — папка й формат, [positionMs] / [durationMs])
 * або радіо ([radio] не `null`; тривалості немає, потік живий).
 */
@Immutable
data class IdleNowPlaying(
    val title: String,
    val details: UiText,
    val radio: IdleRadio? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

/** Радіо на заставці: монограма станції, назва станції й назва з ICY (якщо є). */
@Immutable
data class IdleRadio(val mono: String, val station: String, val icyTitle: String?)

/**
 * Підпис кадру слайдшоу для чипа вгорі справа. Невідомі поля `null` і не показуються.
 * [author] — автор фото (колекції Unsplash), [title] — назва файлу чи сцени, [source] — звідки
 * кадр («Unsplash · Олива», папка флешки, «Моя заставка», «Ілюстрації»); [index] з 0.
 */
@Immutable
data class IdleAttribution(
    val author: String? = null,
    val title: String? = null,
    val source: UiText? = null,
    val index: Int = 0,
    val total: Int = 0,
)

/** Заставка «Годинник» (Idle.dc.html). Рядки форматує викликач. */
@Immutable
data class IdleUiState(
    val time: String,
    /** Наприклад «Четвер · 3 грудня»; на екрані ВЕРХНІМ регістром. Порожній = без дати. */
    val date: String,
    val weather: IdleWeather? = null,
    val nowPlaying: IdleNowPlaying? = null,
    val shift: ShiftOffset = ShiftOffset.Zero,
    /** `false` = «Без годинника»: лишається лише фон. */
    val showClock: Boolean = true,
)

/** Заставка «Фото» (IdlePhoto.dc.html): картки й чип зсуває [shift], фото ні. */
@Immutable
data class IdlePhotoUiState(
    val time: String,
    val date: String,
    val weather: IdleWeather? = null,
    /** Чип угорі справа: автор, джерело, «12 / 48»; `null` — кадру ще немає. */
    val attribution: IdleAttribution? = null,
    val shift: ShiftOffset = ShiftOffset.Zero,
    /** `false` = режим «Фото»: без картки годинника. */
    val showClock: Boolean = true,
    /** Що грає (музика чи радіо): картка справа внизу; `null` — нічого або вимкнено в налаштуваннях. */
    val nowPlaying: IdleNowPlaying? = null,
)

@Immutable
class IdleActions(
    /** Будь-яка кнопка пульта виходить із заставки. */
    val onDismiss: () -> Unit,
) {
    companion object {
        val Noop = IdleActions(onDismiss = {})
    }
}

fun fakeIdleState() = IdleUiState(
    time = "09:52",
    date = "Четвер · 3 грудня",
    weather = IdleWeather("+2 °C", "хмарно"),
    nowPlaying = IdleNowPlaying("Трек 04", UiText.Raw("USB › Музика · FLAC"), positionMs = 102_000L, durationMs = 245_000L),
    shift = BurnInShift.offsetFor(3),
)

fun fakeIdlePhotoState() = IdlePhotoUiState(
    time = "09:52",
    date = "Четвер · 3 грудня",
    weather = IdleWeather("+2 °C", "хмарно"),
    attribution = IdleAttribution(author = "Mathilde Ro", source = UiText.Raw("Unsplash · Олива"), index = 11, total = 48),
    shift = BurnInShift.offsetFor(3),
    nowPlaying = IdleNowPlaying(
        title = "Хіт FM",
        details = UiText.Raw("Радіо · MP3"),
        radio = IdleRadio("ХІТ", "Хіт FM", "Океан Ельзи — Обійми"),
    ),
)
