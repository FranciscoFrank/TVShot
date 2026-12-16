package com.tvshot.launcher.core.data.settings

import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Субтитри при відкритті відео (LN-33.6). */
enum class SubtitleDefault { Off, WhenAvailable }

/** Бажана мова субтитрів; якщо такої доріжки немає, береться будь-яка. */
enum class SubtitleLanguage(val codes: List<String>) {
    Ukrainian(listOf("uk", "en")),
    English(listOf("en", "uk")),
}

/** Мова звуку, коли у файлі кілька доріжок. */
enum class AudioLanguage { UkrainianFirst, AsInFile }

/** З якого місця відкривати відео, яке вже дивилися. */
enum class ResumeMode { FromStop, FromStart }

/** Що робити, коли відео закінчилося, а в папці є наступне. */
enum class NextVideoMode { Auto, Stop }

/** Крок ◀/▶ і кнопок перемотування. */
enum class SeekStep(val ms: Long) { S10(10_000L), S15(15_000L), S30(30_000L) }

/** Інтервал слайд-шоу переглядача фото (у заставки свій). */
enum class SlideshowInterval(val seconds: Int) { S3(3), S5(5), S10(10), S20(20) }

/** Порядок у «Медіа» при відкритті: фіксований чи той, що вибрали востаннє. */
enum class MediaSortDefault { ByName, Newest, RememberLast }

/** Розмір субтитрів у px макета 1920×1080 (LN-33.7). */
enum class SubtitleSize(val px: Int) { Small(32), Medium(40), Large(52) }

enum class SubtitleBackground { Plate, Translucent, Outline }

enum class SubtitleColor { Light, Warm }

@Immutable
data class MediaSettingsState(
    val subtitles: SubtitleDefault = SubtitleDefault.WhenAvailable,
    val subtitleLanguage: SubtitleLanguage = SubtitleLanguage.Ukrainian,
    val audioLanguage: AudioLanguage = AudioLanguage.UkrainianFirst,
    val resume: ResumeMode = ResumeMode.FromStop,
    val nextVideo: NextVideoMode = NextVideoMode.Auto,
    val seekStep: SeekStep = SeekStep.S10,
    val slideshow: SlideshowInterval = SlideshowInterval.S5,
    val sortDefault: MediaSortDefault = MediaSortDefault.Newest,
    /** Останній вибраний порядок (назва `SortOrder`), для [MediaSortDefault.RememberLast]. */
    val lastSort: String? = null,
    val subtitleSize: SubtitleSize = SubtitleSize.Medium,
    val subtitleBackground: SubtitleBackground = SubtitleBackground.Plate,
    val subtitleColor: SubtitleColor = SubtitleColor.Light,
)

/** Чисте відображення Preferences ↔ модель; невідомі значення дають типові. */
object MediaSettingsCodec {
    val SubtitlesKey = stringPreferencesKey("media_subtitles")
    val SubtitleLanguageKey = stringPreferencesKey("media_subtitle_language")
    val AudioLanguageKey = stringPreferencesKey("media_audio_language")
    val ResumeKey = stringPreferencesKey("media_resume")
    val NextVideoKey = stringPreferencesKey("media_next_video")
    val SeekStepKey = stringPreferencesKey("media_seek_step")
    val SlideshowKey = stringPreferencesKey("media_slideshow")
    val SortDefaultKey = stringPreferencesKey("media_sort_default")
    val LastSortKey = stringPreferencesKey("media_last_sort")
    val SubtitleSizeKey = stringPreferencesKey("media_subtitle_size")
    val SubtitleBackgroundKey = stringPreferencesKey("media_subtitle_background")
    val SubtitleColorKey = stringPreferencesKey("media_subtitle_color")

    val allKeys: List<Preferences.Key<*>> = listOf(
        SubtitlesKey, SubtitleLanguageKey, AudioLanguageKey, ResumeKey, NextVideoKey, SeekStepKey,
        SlideshowKey, SortDefaultKey, LastSortKey, SubtitleSizeKey, SubtitleBackgroundKey, SubtitleColorKey,
    )

    fun decode(prefs: Preferences): MediaSettingsState {
        val d = MediaSettingsState()
        return MediaSettingsState(
            subtitles = enumOr(prefs[SubtitlesKey], d.subtitles),
            subtitleLanguage = enumOr(prefs[SubtitleLanguageKey], d.subtitleLanguage),
            audioLanguage = enumOr(prefs[AudioLanguageKey], d.audioLanguage),
            resume = enumOr(prefs[ResumeKey], d.resume),
            nextVideo = enumOr(prefs[NextVideoKey], d.nextVideo),
            seekStep = enumOr(prefs[SeekStepKey], d.seekStep),
            slideshow = enumOr(prefs[SlideshowKey], d.slideshow),
            sortDefault = enumOr(prefs[SortDefaultKey], d.sortDefault),
            lastSort = prefs[LastSortKey],
            subtitleSize = enumOr(prefs[SubtitleSizeKey], d.subtitleSize),
            subtitleBackground = enumOr(prefs[SubtitleBackgroundKey], d.subtitleBackground),
            subtitleColor = enumOr(prefs[SubtitleColorKey], d.subtitleColor),
        )
    }

    fun encode(state: MediaSettingsState, prefs: MutablePreferences) {
        prefs[SubtitlesKey] = state.subtitles.name
        prefs[SubtitleLanguageKey] = state.subtitleLanguage.name
        prefs[AudioLanguageKey] = state.audioLanguage.name
        prefs[ResumeKey] = state.resume.name
        prefs[NextVideoKey] = state.nextVideo.name
        prefs[SeekStepKey] = state.seekStep.name
        prefs[SlideshowKey] = state.slideshow.name
        prefs[SortDefaultKey] = state.sortDefault.name
        if (state.lastSort != null) prefs[LastSortKey] = state.lastSort else prefs.remove(LastSortKey)
        prefs[SubtitleSizeKey] = state.subtitleSize.name
        prefs[SubtitleBackgroundKey] = state.subtitleBackground.name
        prefs[SubtitleColorKey] = state.subtitleColor.name
    }

    private inline fun <reified E : Enum<E>> enumOr(raw: String?, default: E): E =
        enumValues<E>().firstOrNull { it.name == raw } ?: default
}

/** Налаштування медіа й плеєра (LN-33) у тому ж DataStore, що й налаштування лаунчера. */
class MediaSettings(private val dataStore: DataStore<Preferences>) {
    val settings: Flow<MediaSettingsState> =
        dataStore.data.map(MediaSettingsCodec::decode).distinctUntilChanged()

    suspend fun current(): MediaSettingsState = settings.first()

    suspend fun update(transform: (MediaSettingsState) -> MediaSettingsState) {
        dataStore.edit { prefs ->
            MediaSettingsCodec.encode(transform(MediaSettingsCodec.decode(prefs)), prefs)
        }
    }
}
