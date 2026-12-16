package com.tvshot.launcher.feature.player

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

/** Накладка відеоплеєра (макет Video). Часи в мілісекундах, підписи готує ViewModel. */
@Immutable
data class VideoPlayerUiState(
    val title: String,
    /** `USB › Відео · 1080p · HEVC · 5.1`. */
    val meta: UiText,
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
    /** Позиція, з якої продовжено перегляд; `null` = підказки немає. */
    val resumeFromMs: Long? = null,
    /** Готовий підпис `закінчиться о 10:31`, `null` = приховано. */
    val endsAtLabel: UiText? = null,
    val audioValue: UiText,
    val subtitlesValue: UiText,
    val speedValue: UiText,
    val controlsVisible: Boolean = true,
    /** Крок ◀/▶ і кнопок перемотування з налаштувань (LN-33.6). */
    val seekStepMs: Long = 10_000L,
)

@Immutable
class VideoPlayerActions(
    val onBack: () -> Unit = {},
    val onPlayPause: () -> Unit = {},
    val onSeekTo: (Long) -> Unit = {},
    val onSkipBack: () -> Unit = {},
    val onSkipForward: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onAudio: () -> Unit = {},
    val onSubtitles: () -> Unit = {},
    val onSpeed: () -> Unit = {},
    /** Будь-яка клавіша, поки накладка схована. */
    val onShowControls: () -> Unit = {},
) {
    companion object {
        val Noop = VideoPlayerActions()
    }
}

// Демо-дані для превʼю: на справжній екран не потрапляють.
fun fakeVideoPlayerState() = VideoPlayerUiState(
    title = "Відпустка 2025",
    meta = UiText.Raw("USB › Відео · 1080p · HEVC · 5.1"),
    positionMs = (34 * 60 + 12) * 1000L,
    durationMs = (3600 + 12 * 60 + 40) * 1000L,
    playing = true,
    resumeFromMs = (34 * 60 + 12) * 1000L,
    endsAtLabel = UiText.res(R.string.player_ends_at, "10:31"),
    audioValue = UiText.Raw("Українська · 5.1"),
    subtitlesValue = UiText.res(R.string.player_subtitles_off),
    speedValue = UiText.Raw("1×"),
)

enum class RepeatMode { Off, All, One }

@Immutable
data class QueueTrack(
    val id: String,
    /** Номер у черзі, `03`; для поточного треку замість нього показується значок. */
    val number: String,
    val title: String,
    val durationMs: Long,
)

/** Екран аудіоплеєра (макет Music). */
@Immutable
data class MusicPlayerUiState(
    /** Хлібна крихта: `USB › Музика`. */
    val pathLabel: UiText,
    val title: String,
    val artist: UiText,
    /** `FLAC · 44,1 кГц · 4 з 12`. */
    val techMeta: UiText,
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
    val shuffle: Boolean = false,
    val repeat: RepeatMode = RepeatMode.Off,
    val queue: List<QueueTrack>,
    val currentIndex: Int,
    /** Підпис на заглушці обкладинки; `null` = без підпису. */
    val coverLabel: UiText? = UiText.res(R.string.player_cover_none),
)

@Immutable
class MusicPlayerActions(
    val onBack: () -> Unit = {},
    val onPlayPause: () -> Unit = {},
    val onSeekTo: (Long) -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onShuffle: () -> Unit = {},
    val onRepeat: () -> Unit = {},
    val onTrack: (String) -> Unit = {},
) {
    companion object {
        val Noop = MusicPlayerActions()
    }
}

fun fakeMusicPlayerState(): MusicPlayerUiState {
    val lengths = listOf(228, 241, 245, 312, 211, 284, 199, 263)
    val queue = lengths.mapIndexed { i, s ->
        val n = i + 1
        QueueTrack("t$n", if (n < 10) "0$n" else "$n", "Трек " + if (n < 10) "0$n" else "$n", s * 1000L)
    }
    return MusicPlayerUiState(
        pathLabel = UiText.Raw("USB › Музика"),
        title = "Трек 04",
        artist = UiText.res(R.string.player_unknown_artist),
        techMeta = UiText.Raw("FLAC · 44,1 кГц · 4 з 12"),
        positionMs = (60 + 42) * 1000L,
        durationMs = (4 * 60 + 5) * 1000L,
        playing = true,
        queue = queue,
        currentIndex = 3,
    )
}

/** Фото з рядка мініатюр. [tone] 0..4 вибирає колір заглушки, доки немає справжніх мініатюр. */
@Immutable
data class PhotoThumb(val id: String, val tone: Int)

/** Перегляд фото (макет Photo). */
@Immutable
data class PhotoViewerUiState(
    val albumTitle: UiText,
    val thumbs: List<PhotoThumb>,
    val index: Int,
    val width: Int,
    val height: Int,
    val slideshowSeconds: Int = 5,
    val slideshowRunning: Boolean = false,
    val chromeVisible: Boolean = true,
)

@Immutable
class PhotoViewerActions(
    val onBack: () -> Unit = {},
    val onSelect: (Int) -> Unit = {},
    val onSlideshow: () -> Unit = {},
    val onRotate: () -> Unit = {},
    val onInfo: () -> Unit = {},
    val onShowChrome: () -> Unit = {},
) {
    companion object {
        val Noop = PhotoViewerActions()
    }
}

fun fakePhotoViewerState() = PhotoViewerUiState(
    albumTitle = UiText.Raw("Фото Карпати"),
    thumbs = List(48) { PhotoThumb("p${it + 1}", it % 5) },
    index = 11,
    width = 4032,
    height = 3024,
)

/** Стан міні-плеєра на екрані Медіа (макет Media, нижня смуга). */
@Immutable
data class MiniPlayerState(
    val title: String,
    /** `USB › Музика · FLAC`. */
    val subtitle: UiText,
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
    /** Заповнено, коли грає радіо: екран заставки показує станцію й «наживо» замість прогресу. */
    val radio: RadioNow? = null,
)

/** Радіостанція в міні-плеєрі: монограма, назва й назва з ICY (якщо є). */
@Immutable
data class RadioNow(val mono: String, val station: String, val icyTitle: String?)

fun fakeMiniPlayerState() = MiniPlayerState(
    title = "Трек 04",
    subtitle = UiText.Raw("USB › Музика · FLAC"),
    positionMs = (60 + 42) * 1000L,
    durationMs = (4 * 60 + 5) * 1000L,
    playing = true,
)
