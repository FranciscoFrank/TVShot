package com.tvshot.launcher.feature.idle

import androidx.compose.runtime.Immutable

@Immutable
data class IdleWeather(val temperature: String, val condition: String)

@Immutable
data class IdleNowPlaying(val title: String, val details: String, val radio: IdleRadio? = null)

/** Радіо на заставці: монограма станції, назва станції й назва з ICY (якщо є). */
@Immutable
data class IdleRadio(val mono: String, val station: String, val icyTitle: String?)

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

/** Заставка «Фото» (IdlePhoto.dc.html): картку годинника й підпис зсуває [shift], фото ні. */
@Immutable
data class IdlePhotoUiState(
    val time: String,
    val date: String,
    val weather: IdleWeather? = null,
    /** Підпис у правому нижньому куті, наприклад «Фото Карпати · USB · 12 / 48». */
    val caption: String,
    val shift: ShiftOffset = ShiftOffset.Zero,
    /** `false` = режим «Фото»: без картки годинника. */
    val showClock: Boolean = true,
    /** Що грає (музика чи радіо): пілюля над підписом; `null` — нічого або вимкнено в налаштуваннях. */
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
    nowPlaying = IdleNowPlaying("Трек 04", "USB › Музика · 01:42 / 04:05"),
    shift = BurnInShift.offsetFor(3),
)

fun fakeIdlePhotoState() = IdlePhotoUiState(
    time = "09:52",
    date = "Четвер · 3 грудня",
    weather = IdleWeather("+2 °C", "хмарно"),
    caption = "Фото Карпати · USB · 12 / 48",
    shift = BurnInShift.offsetFor(3),
)
