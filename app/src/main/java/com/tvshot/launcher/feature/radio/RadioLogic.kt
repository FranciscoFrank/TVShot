package com.tvshot.launcher.feature.radio

import androidx.compose.runtime.Immutable
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player

/** Станція ТАВР Медіа (LN-27.1): progressive MP3 за адресою `https://tavr.tvstitch.com/<slug>`. */
@Immutable
data class RadioStation(
    val slug: String,
    val name: String,
    /** Двоє-троє літер для підкладки в картці (макет Radio). */
    val mono: String,
    val genre: String,
    /** Додана користувачем (LN-27.5): її можна прибрати з меню дій. */
    val custom: Boolean = false,
    /** Канал API «зараз в ефірі» `o.tavr.media/<канал>` (LN-27.3); `null` — невідомий (власні станції). */
    val channel: String? = null,
) {
    val url: String get() = "$STREAM_BASE$slug"

    companion object {
        const val STREAM_BASE = "https://tavr.tvstitch.com/"
    }
}

/** Станції, що відповідають (LN-27.1); `RadioRoks` і `Melodia` віддають 400, тож їх немає. */
object RadioStations {
    val all: List<RadioStation> = listOf(
        RadioStation("HitFM", "Хіт FM", "Хіт", "хіти", channel = "hit"),
        RadioStation("KissFM", "Kiss FM", "KS", "денс", channel = "kiss"),
        RadioStation("RadioRelax", "Radio Relax", "Rx", "спокійна", channel = "relax"),
        RadioStation("MelodiaFM", "Мелодія FM", "Мл", "ретро", channel = "melodia"),
        RadioStation("NasheRadio", "Наше Радіо", "НР", "поп", channel = "nasheradio"),
        RadioStation("RadioJazz", "Radio Jazz", "Jz", "джаз", channel = "jazz"),
        RadioStation("RadioBayraktar", "Радіо Байрактар", "Бк", "українська", channel = "bayraktar"),
    )

    fun bySlug(slug: String?): RadioStation? = all.firstOrNull { it.slug == slug }

    /** Індекс станції за [slug]; невідома дає 0. */
    fun indexOf(slug: String?): Int = indexIn(all, slug)

    /** Наступна станція по колу. */
    fun next(slug: String?): RadioStation = nextIn(all, slug)

    /** Попередня станція по колу. */
    fun previous(slug: String?): RadioStation = previousIn(all, slug)
}

/** Індекс станції в [list] за [slug]; невідома дає 0. */
fun indexIn(list: List<RadioStation>, slug: String?): Int = list.indexOfFirst { it.slug == slug }.coerceAtLeast(0)

/** Наступна станція [list] по колу. */
fun nextIn(list: List<RadioStation>, slug: String?): RadioStation = list[(indexIn(list, slug) + 1) % list.size]

/** Попередня станція [list] по колу. */
fun previousIn(list: List<RadioStation>, slug: String?): RadioStation =
    list[(indexIn(list, slug) - 1 + list.size) % list.size]

/** Що показує сторінка радіо. */
enum class RadioPhase { Loading, Playing, Paused, Error }

/** Знімок радіо для сторінки: станція, фаза, назва з ICY (якщо є) і текст помилки. */
@Immutable
data class RadioSnapshot(
    val station: RadioStation,
    val phase: RadioPhase,
    val icyTitle: String?,
    val error: String?,
)

/**
 * Фаза за станом ExoPlayer. Помилка важливіша за все; потім пауза (`playWhenReady = false`);
 * готовий потік грає, решта (IDLE, BUFFERING) — підключення.
 */
fun radioPhase(hasError: Boolean, playbackState: Int, playWhenReady: Boolean): RadioPhase = when {
    hasError -> RadioPhase.Error
    !playWhenReady -> RadioPhase.Paused
    playbackState == Player.STATE_READY -> RadioPhase.Playing
    else -> RadioPhase.Loading
}

/**
 * Назва з ICY `StreamTitle`: обрізає пробіли й лапки; порожній рядок і службові заглушки (`-`, `null`)
 * дають `null`. Назву самої станції теж ховаємо, щоб не дублювати [stationName].
 */
fun cleanIcyTitle(raw: String?, stationName: String? = null): String? {
    val text = raw?.trim()?.trim('\'', '"', '`')?.trim().orEmpty()
    if (text.isEmpty()) return null
    if (text.all { it == '-' || it == '–' || it == '—' || it == ' ' }) return null
    if (text.equals("null", ignoreCase = true) || text.equals("unknown", ignoreCase = true)) return null
    if (stationName != null && text.equals(stationName, ignoreCase = true)) return null
    return text
}

/** Дружнє повідомлення про помилку потоку; мережеві коди відрізняються від збою станції. */
fun radioErrorMessage(errorCode: Int): String = when (errorCode) {
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
    PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ->
        "Немає зв'язку з мережею. Перевірте інтернет і спробуйте ще раз."
    PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
    PlaybackException.ERROR_CODE_IO_INVALID_HTTP_CONTENT_TYPE ->
        "Станція зараз не відповідає. Спробуйте іншу або повторіть пізніше."
    PlaybackException.ERROR_CODE_AUDIO_TRACK_INIT_FAILED,
    PlaybackException.ERROR_CODE_AUDIO_TRACK_WRITE_FAILED ->
        "Не вдалося запустити звук."
    else -> "Не вдалося увімкнути станцію. Спробуйте ще раз."
}

/** Підпис під назвою станції в картці: «в ефірі» для поточної, що грає, інакше жанр. */
fun stationCardSubtitle(station: RadioStation, current: RadioStation?, phase: RadioPhase?): String =
    if (station.slug == current?.slug && phase == RadioPhase.Playing) "в ефірі" else station.genre

/** Позначка-чип у панелі: `НАЖИВО` лише коли звук справді йде. */
fun radioBadge(phase: RadioPhase?): String = when (phase) {
    RadioPhase.Playing -> "НАЖИВО"
    RadioPhase.Loading -> "ПІДКЛЮЧЕННЯ"
    RadioPhase.Paused -> "ПАУЗА"
    RadioPhase.Error -> "ПОМИЛКА"
    null -> "СТАНЦІЯ"
}

/** Великий рядок панелі: назва з ICY, якщо є, інакше стан. */
fun radioHeadline(phase: RadioPhase?, icyTitle: String?): String = when (phase) {
    null -> "Натисніть OK, щоб слухати"
    RadioPhase.Loading -> "Підключення…"
    RadioPhase.Paused -> "Пауза"
    RadioPhase.Error -> "Немає звуку"
    RadioPhase.Playing -> icyTitle ?: "Пряма трансляція"
}

/** Підпис головної кнопки: пауза, повтор після помилки чи запуск. */
fun radioPlayLabel(phase: RadioPhase?): String = when (phase) {
    RadioPhase.Playing, RadioPhase.Loading -> "Пауза"
    RadioPhase.Error -> "Спробувати знову"
    RadioPhase.Paused, null -> "Слухати"
}
