package com.tvshot.launcher.feature.player

import android.content.Context
import android.net.Uri
import android.view.SurfaceView
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.text.CueGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.data.media.PlaybackPositionStore
import com.tvshot.launcher.core.data.media.PlaybackRecord
import com.tvshot.launcher.core.data.media.PositionPolicy
import com.tvshot.launcher.core.data.media.siblingsOfType
import com.tvshot.launcher.core.data.settings.AudioLanguage
import com.tvshot.launcher.core.data.settings.MediaSettings
import com.tvshot.launcher.core.data.settings.MediaSettingsState
import com.tvshot.launcher.core.data.settings.NextVideoMode
import com.tvshot.launcher.core.data.settings.ResumeMode
import com.tvshot.launcher.core.data.settings.SubtitleDefault
import java.io.File
import java.time.LocalTime
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Скільки показується підказка «Продовжено з…» після автопродовження. */
private const val ResumeChipMs = 8_000L
private const val UiTickMs = 500L
private const val VideoBufferBytes = 24 * 1024 * 1024

/**
 * Відеоплеєр на ExoPlayer для одного екрана. Плеєр існує лише між [start] і [stop]
 * (екран STARTED): на STOP позиція зберігається, декодер звільняється. Апаратні декодери
 * обирає стандартний `MediaCodecSelector`; сусідні відео в папці дають «Попередній/Наступний».
 *
 * Усі методи викликаються з головного потоку.
 */
@Stable
internal class VideoPlayback(
    private val context: Context,
    private val store: PlaybackPositionStore,
    private val browser: MediaBrowser,
    private val settings: MediaSettings,
    private val scope: CoroutineScope,
    initialPath: String,
    private val sort: EntrySort = EntrySort.NameAsc,
) {
    var ui by mutableStateOf(initialState(initialPath))
        private set
    /** Готове повідомлення про помилку (для панелі з `error`), `null` = усе гаразд. */
    var error: UiText? by mutableStateOf(null)
        private set
    /** Поточний рядок субтитрів, `null` = немає. */
    var cue: String? by mutableStateOf(null)
        private set

    private var path = initialPath
    private var siblings: List<MediaEntry>? = null
    private var index = 0
    private var player: ExoPlayer? = null
    private var surface: SurfaceView? = null
    private var startJob: Job? = null
    private var tickJob: Job? = null
    private var chipJob: Job? = null
    private var fileSize = 0L
    private var fileMtime = 0L
    private var resumeOverrideMs: Long? = null
    private var audioGroups: List<Tracks.Group> = emptyList()
    private var textGroups: List<Tracks.Group> = emptyList()
    private var videoHeight = 0
    private var videoMime: String? = null
    private var audioChannels = 0
    private var speed = 1f
    private var lastSaveAt = 0L
    /** Налаштування, прочитані під час останнього відкриття файлу (LN-33.6). */
    private var prefs = MediaSettingsState()
    /** Субтитри «вмикати, якщо є», а мовою не підійшла жодна доріжка: один раз беремо першу. */
    private var pickAnySubtitle = false
    /** Область для збереження, що переживає екран (запис у DataStore швидкий). */
    private val saveScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun attachSurface(view: SurfaceView?) {
        val old = surface
        surface = view
        player?.let { p -> if (view != null) p.setVideoSurfaceView(view) else p.clearVideoSurfaceView(old) }
    }

    fun start() {
        if (player != null || startJob?.isActive == true) return
        error = null
        startJob = scope.launch { load(resumeOverrideMs) }
    }

    /** Зберігає позицію й звільняє плеєр. Безпечно викликати повторно. */
    fun stop() {
        startJob?.cancel()
        tickJob?.cancel()
        chipJob?.cancel()
        val p = player ?: return
        player = null
        val pos = p.currentPosition
        val dur = p.duration
        resumeOverrideMs = if (p.playbackState == Player.STATE_ENDED) null else pos
        saveRecord(pos, dur)
        p.release()
        cue = null
    }

    private suspend fun load(resumeMs: Long?) {
        // Зовнішній `VIEW` (LN-10.8): content:// і http(s):// без папки, черги й збереження позиції.
        val remote = isUriSource(path)
        val file = File(path)
        val (size, mtime) = if (remote) 0L to 0L else withContext(Dispatchers.IO) { file.length() to file.lastModified() }
        fileSize = size
        fileMtime = mtime
        if (siblings == null) {
            if (remote) {
                siblings = emptyList()
                index = 0
            } else {
                val list = listSiblings(file)
                siblings = list.entries
                index = list.index
            }
        }
        prefs = settings.current()
        pickAnySubtitle = prefs.subtitles == SubtitleDefault.WhenAvailable
        // [resumeMs] — позиція з цього ж сеансу (екран ховали й показали): її тримаємо завжди.
        val resume = when {
            remote -> null
            resumeMs != null -> resumeMs
            prefs.resume == ResumeMode.FromStart -> null
            else -> store.current().resumeFor(path, size, mtime)
        }
        val sub = if (remote) null else withContext(Dispatchers.IO) {
            File(file.parentFile, titleFromFileName(file.name) + ".srt").takeIf { it.isFile }
        }
        val item = MediaItem.Builder()
            .setUri(if (remote) Uri.parse(path) else Uri.fromFile(file))
            .apply {
                if (sub != null) {
                    setSubtitleConfigurations(
                        listOf(
                            MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(sub))
                                .setMimeType(MimeTypes.APPLICATION_SUBRIP)
                                .setLanguage("und")
                                .build(),
                        ),
                    )
                }
            }
            .build()
        val p = buildPlayer()
        player = p
        surface?.let { p.setVideoSurfaceView(it) }
        p.addListener(listener)
        p.setMediaItem(item, resume ?: 0L)
        p.setPlaybackSpeed(speed)
        p.prepare()
        p.playWhenReady = true
        ui = initialState(path).copy(
            title = titleFromFileName(sourceName(path)),
            meta = if (remote) sourceFolderLabel(path) else folderLabel(file.parentFile),
            positionMs = resume ?: 0L,
            resumeFromMs = resume,
            speedValue = formatSpeed(speed),
            controlsVisible = ui.controlsVisible,
            seekStepMs = prefs.seekStep.ms,
        )
        lastSaveAt = System.currentTimeMillis()
        startTicker()
        if (resume != null) {
            chipJob?.cancel()
            chipJob = scope.launch {
                delay(ResumeChipMs)
                ui = ui.copy(resumeFromMs = null)
            }
        }
    }

    private suspend fun listSiblings(file: File) =
        siblingsOfType(file.parentFile?.let { browser.list(it) }.orEmpty(), MediaType.Video, file.path, sort)

    @androidx.annotation.OptIn(UnstableApi::class)
    private fun buildPlayer(): ExoPlayer =
        ExoPlayer.Builder(context)
            .setRenderersFactory(DefaultRenderersFactory(context).setEnableDecoderFallback(true))
            .setLoadControl(
                DefaultLoadControl.Builder()
                    .setTargetBufferBytes(VideoBufferBytes)
                    .setPrioritizeTimeOverSizeThresholds(false)
                    .build(),
            )
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .setSeekParameters(SeekParameters.CLOSEST_SYNC)
            .build()
            .also { p ->
                // Субтитри й мова звуку з налаштувань (LN-33.6); далі вибір іде з пігулок плеєра.
                val b = p.trackSelectionParameters.buildUpon()
                if (prefs.subtitles == SubtitleDefault.Off) {
                    b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                } else {
                    // Зовнішній `.srt` має мову `und`: його теж беремо.
                    b.setPreferredTextLanguages(*prefs.subtitleLanguage.codes.toTypedArray())
                        .setSelectUndeterminedTextLanguage(true)
                }
                if (prefs.audioLanguage == AudioLanguage.UkrainianFirst) b.setPreferredAudioLanguages("uk")
                p.trackSelectionParameters = b.build()
            }

    private fun startTicker() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (true) {
                delay(UiTickMs)
                val p = player ?: break
                if (ui.controlsVisible) refresh(p)
                val now = System.currentTimeMillis()
                if (p.isPlaying && now - lastSaveAt >= PositionPolicy.SAVE_INTERVAL_MS) {
                    lastSaveAt = now
                    saveRecord(p.currentPosition, p.duration)
                }
            }
        }
    }

    private fun refresh(p: ExoPlayer) {
        val dur = p.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        val pos = p.currentPosition.coerceAtLeast(0L)
        val ends = if (dur > 0 && p.playWhenReady) {
            val now = LocalTime.now()
            UiText.res(R.string.player_ends_at, formatEndTime(now.hour * 60 + now.minute, ((dur - pos) / speed).toLong()))
        } else null
        ui = ui.copy(
            positionMs = pos,
            durationMs = dur,
            playing = p.playWhenReady && p.playbackState != Player.STATE_ENDED,
            endsAtLabel = ends,
        )
    }

    private fun saveRecord(positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L || fileSize <= 0L) return
        val record = PlaybackRecord(path, fileSize, fileMtime, positionMs.coerceIn(0L, durationMs), durationMs, System.currentTimeMillis())
        saveScope.launch { store.save(record) }
    }

    // -- керування ---------------------------------------------------------------------------

    fun showControls() {
        ui = ui.copy(controlsVisible = true)
        player?.let(::refresh)
    }

    fun hideControls() {
        ui = ui.copy(controlsVisible = false)
    }

    fun playPause() {
        val p = player ?: return
        if (p.playbackState == Player.STATE_ENDED) {
            p.seekTo(0L)
            p.playWhenReady = true
        } else {
            p.playWhenReady = !p.playWhenReady
        }
        if (!p.playWhenReady) saveRecord(p.currentPosition, p.duration)
        refresh(p)
    }

    fun play() {
        val p = player ?: return
        p.playWhenReady = true
        refresh(p)
    }

    fun pause() {
        val p = player ?: return
        p.playWhenReady = false
        saveRecord(p.currentPosition, p.duration)
        refresh(p)
    }

    fun seekTo(ms: Long) {
        val p = player ?: return
        p.seekTo(ms.coerceAtLeast(0L))
        ui = ui.copy(positionMs = ms.coerceAtLeast(0L), resumeFromMs = null)
    }

    fun skip(deltaMs: Long) {
        val p = player ?: return
        val dur = p.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        seekTo(seekBy(p.currentPosition, deltaMs, dur))
    }

    /** До початку, якщо вже пройшло більше за поріг, інакше до попереднього відео в папці. */
    fun previous() {
        val p = player ?: return
        if (p.currentPosition > RESTART_THRESHOLD_MS || index <= 0) seekTo(0L) else open(index - 1)
    }

    fun next() {
        if (index < (siblings?.size ?: 0) - 1) open(index + 1)
    }

    private fun open(newIndex: Int) {
        val list = siblings ?: return
        val p = player ?: return
        saveRecord(p.currentPosition, p.duration)
        tickJob?.cancel()
        p.release()
        player = null
        cue = null
        error = null
        index = newIndex
        path = list[newIndex].path
        resumeOverrideMs = null
        startJob = scope.launch { load(null) }
    }

    fun cycleAudio() {
        val p = player ?: return
        if (audioGroups.size < 2) return
        val current = audioGroups.indexOfFirst { it.isSelected }.coerceAtLeast(0)
        val group = audioGroups[cycleIndex(current, audioGroups.size)]
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
            .build()
    }

    /** Вимк. → перша доріжка → … → вимк. */
    fun cycleSubtitles() {
        val p = player ?: return
        if (textGroups.isEmpty()) return
        val current = if (p.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)) {
            0
        } else {
            textGroups.indexOfFirst { it.isSelected } + 1
        }
        val next = cycleIndex(current, textGroups.size + 1)
        val b = p.trackSelectionParameters.buildUpon()
        if (next == 0) {
            b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).clearOverridesOfType(C.TRACK_TYPE_TEXT)
        } else {
            b.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                .setOverrideForType(TrackSelectionOverride(textGroups[next - 1].mediaTrackGroup, 0))
        }
        p.trackSelectionParameters = b.build()
    }

    fun cycleSpeed() {
        val p = player ?: return
        speed = nextSpeed(speed)
        p.setPlaybackSpeed(speed)
        ui = ui.copy(speedValue = formatSpeed(speed))
    }

    // -- події плеєра ------------------------------------------------------------------------

    private val listener = object : Player.Listener {
        override fun onPlayerError(e: PlaybackException) {
            error = playbackErrorMessage(e.errorCode)
            ui = ui.copy(playing = false, controlsVisible = true)
        }

        override fun onPlaybackStateChanged(state: Int) {
            val p = player ?: return
            if (state == Player.STATE_ENDED) {
                saveRecord(p.duration, p.duration)
                val autoNext = prefs.nextVideo == NextVideoMode.Auto && index < (siblings?.size ?: 0) - 1
                if (autoNext) scope.launch { open(index + 1) } else {
                    ui = ui.copy(controlsVisible = true, playing = false)
                    refresh(p)
                }
            } else {
                refresh(p)
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            player?.let(::refresh)
        }

        override fun onCues(cueGroup: CueGroup) {
            cue = cueGroup.cues.mapNotNull { it.text?.toString() }.joinToString("\n").ifBlank { null }
        }

        override fun onTracksChanged(tracks: Tracks) {
            audioGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO && it.isSupported }
            textGroups = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
            if (pickAnySubtitle && textGroups.isNotEmpty() && textGroups.none { it.isSelected }) {
                // «Вмикати, якщо є»: бажаної мови немає — показуємо першу доріжку (LN-33.6).
                pickAnySubtitle = false
                player?.let { p ->
                    p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
                        .setOverrideForType(TrackSelectionOverride(textGroups[0].mediaTrackGroup, 0))
                        .build()
                }
                return
            }
            if (textGroups.any { it.isSelected }) pickAnySubtitle = false
            val video = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }?.getTrackFormat(0)
            videoHeight = video?.height?.takeIf { it > 0 } ?: 0
            videoMime = video?.sampleMimeType
            val audioIdx = audioGroups.indexOfFirst { it.isSelected }
            val audio = audioGroups.getOrNull(audioIdx)?.getTrackFormat(0)
            audioChannels = audio?.channelCount?.takeIf { it > 0 } ?: 0
            val textIdx = textGroups.indexOfFirst { it.isSelected }
            val folder = sourceFolderLabel(path)
            ui = ui.copy(
                meta = videoMeta(folder, videoHeight, videoMime, audioChannels),
                audioValue = if (audio == null) UiText.Raw("—") else audioValue(trackLabel(audio.language, audioIdx + 1, uiLocale()), audioChannels),
                subtitlesValue = if (textIdx < 0) UiText.res(R.string.player_subtitles_off) else {
                    trackLabel(textGroups[textIdx].getTrackFormat(0).language, textIdx + 1, uiLocale())
                },
            )
        }
    }

    private fun initialState(p: String) = VideoPlayerUiState(
        title = titleFromFileName(sourceName(p)),
        meta = UiText.Empty,
        positionMs = 0L,
        durationMs = 0L,
        playing = true,
        audioValue = UiText.Raw("—"),
        subtitlesValue = UiText.res(R.string.player_subtitles_off),
        speedValue = formatSpeed(1f),
    )

    /** Мова інтерфейсу для назв мов доріжок. */
    @Suppress("DEPRECATION") // Configuration.locales is API 24+.
    private fun uiLocale(): Locale = context.resources.configuration.locale ?: Locale.getDefault()
}
