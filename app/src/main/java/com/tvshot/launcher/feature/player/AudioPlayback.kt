package com.tvshot.launcher.feature.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.extractor.metadata.icy.IcyInfo
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.data.media.siblingsOfType
import com.tvshot.launcher.feature.radio.RadioSnapshot
import com.tvshot.launcher.feature.radio.RadioStation
import com.tvshot.launcher.feature.radio.cleanIcyTitle
import com.tvshot.launcher.feature.radio.radioErrorMessage
import com.tvshot.launcher.feature.radio.radioPhase
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

/** Скільки пауза може тривати, перш ніж сервіс і плеєр звільняються. */
private const val IdleReleaseMs = 10 * 60_000L
private const val MiniPollMs = 1_000L

/** Знімок аудіосесії для екрана плеєра й міні-плеєра. */
data class AudioSnapshot(
    val queue: List<QueueTrack>,
    val currentIndex: Int,
    val title: String,
    val artist: UiText,
    val techMeta: UiText,
    /** Кодек для підпису міні-плеєра (перша частина [techMeta]). */
    val codec: String,
    val folder: UiText,
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
    val shuffle: Boolean,
    val repeat: RepeatMode,
    /** Готове повідомлення про помилку відтворення, `null` = усе гаразд. */
    val error: UiText?,
)

/**
 * Аудіоплеєр на ExoPlayer, спільний для екрана плеєра й міні-плеєра. Плеєр належить
 * [MusicService] (MediaSession) і живе, доки грає музика чи не минув тайм-аут паузи, тож звук
 * продовжується поза екраном. Усе викликається з головного потоку.
 */
class AudioPlayback(
    context: Context,
    private val browser: MediaBrowser,
) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private var queuePaths: List<String> = emptyList()
    private var queue: List<QueueTrack> = emptyList()
    private var error: UiText? = null

    /** Станція, що грає зараз (LN-27); `null` = звичайна музична черга. Той самий плеєр і сесія. */
    private var radioStation: RadioStation? = null
    private var icyTitle: String? = null
    private val releaseOnIdle = Runnable { stopSession() }

    /** Плеєр для MediaSession; `null`, коли сесії немає. */
    var player: ExoPlayer? = null
        private set

    /**
     * Відкриває [path] з усіма піснями цієї папки в черзі (порядок [sort], як у сітці). Якщо цей файл уже грає, нічого не
     * змінює. Читання папки йде з IO-пулу браузера.
     */
    suspend fun open(path: String, sort: EntrySort = EntrySort.NameAsc) {
        val current = player
        if (current != null && queuePaths.getOrNull(current.currentMediaItemIndex) == path && current.mediaItemCount > 0) return
        // Зовнішній `VIEW` (LN-10.8): content:// чи http(s):// дають чергу з одного елемента.
        val file = File(path)
        val list = if (isUriSource(path)) null else {
            siblingsOfType(file.parentFile?.let { browser.list(it) }.orEmpty(), MediaType.Music, path, sort)
        }
        val entries = list?.entries.orEmpty()
            .ifEmpty { listOf(MediaEntry(sourceName(path), path, false, 0, 0, MediaType.Music)) }
        error = null
        radioStation = null
        icyTitle = null
        queuePaths = entries.map { it.path }
        queue = entries.mapIndexed { i, e ->
            QueueTrack(e.path, if (i < 9) "0${i + 1}" else "${i + 1}", titleFromFileName(e.name), 0L)
        }
        val p = player ?: createPlayer().also { player = it }
        p.setMediaItems(
            entries.map { e ->
                MediaItem.Builder()
                    .setUri(if (isUriSource(e.path)) Uri.parse(e.path) else Uri.fromFile(File(e.path)))
                    .setMediaMetadata(MediaMetadata.Builder().setTitle(titleFromFileName(e.name)).build())
                    .build()
            },
            (list?.index ?: 0).coerceAtMost(entries.size - 1),
            0L,
        )
        p.prepare()
        p.playWhenReady = true
        appContext.startService(Intent(appContext, MusicService::class.java))
    }

    /**
     * Вмикає потік станції в тому самому плеєрі (один плеєр за раз): черга з одного елемента.
     * Якщо ця станція вже грає без помилки, нічого не змінює; після помилки пробує знову.
     */
    fun openRadio(station: RadioStation) {
        val current = player
        if (current != null && radioStation?.slug == station.slug && error == null &&
            current.playbackState != Player.STATE_IDLE && current.playbackState != Player.STATE_ENDED
        ) {
            current.playWhenReady = true
            return
        }
        error = null
        icyTitle = null
        radioStation = station
        queuePaths = listOf(station.url)
        queue = listOf(QueueTrack(station.url, "01", station.name, 0L))
        val p = player ?: createPlayer().also { player = it }
        p.setMediaItem(
            MediaItem.Builder()
                .setUri(station.url.toUri())
                .setMediaMetadata(MediaMetadata.Builder().setTitle(station.name).setArtist(appContext.getString(R.string.player_radio)).build())
                .build(),
        )
        p.prepare()
        p.playWhenReady = true
        appContext.startService(Intent(appContext, MusicService::class.java))
    }

    /** Знімок радіо; `null`, поки станцію не вмикали (або грає музика). */
    fun radioSnapshot(): RadioSnapshot? {
        val station = radioStation ?: return null
        val p = player ?: return null
        return RadioSnapshot(
            station = station,
            phase = radioPhase(error != null, p.playbackState, p.playWhenReady),
            icyTitle = icyTitle,
            error = error,
        )
    }

    private fun createPlayer(): ExoPlayer =
        ExoPlayer.Builder(appContext)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
            .also { it.addListener(listener) }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            handler.removeCallbacks(releaseOnIdle)
            if (!isPlaying && player?.playbackState != Player.STATE_ENDED) {
                handler.postDelayed(releaseOnIdle, IdleReleaseMs)
            }
        }

        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) stopSession()
        }

        override fun onPlayerError(e: PlaybackException) {
            error = if (radioStation != null) radioErrorMessage(e.errorCode) else playbackErrorMessage(e.errorCode)
        }

        @androidx.annotation.OptIn(UnstableApi::class)
        override fun onMetadata(metadata: Metadata) {
            val station = radioStation ?: return
            for (i in 0 until metadata.length()) {
                val icy = metadata[i] as? IcyInfo ?: continue
                icyTitle = cleanIcyTitle(icy.title, station.name)
            }
        }
    }

    /** Зупиняє сервіс; [MusicService.onDestroy] викличе [release]. */
    private fun stopSession() {
        if (player == null) return
        // Якщо сервіс не працює, плеєр звільняється одразу; інакше це зробить MusicService.onDestroy.
        if (!appContext.stopService(Intent(appContext, MusicService::class.java))) release()
    }

    fun release() {
        handler.removeCallbacks(releaseOnIdle)
        player?.release()
        player = null
        queuePaths = emptyList()
        queue = emptyList()
        radioStation = null
        icyTitle = null
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun snapshot(): AudioSnapshot? {
        val p = player ?: return null
        if (queue.isEmpty()) return null
        radioStation?.let { return radioAudioSnapshot(it, p) }
        val index = p.currentMediaItemIndex.coerceIn(0, queue.size - 1)
        val meta = p.mediaMetadata
        val fileTitle = queue[index].title
        val dur = p.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        val format = p.audioFormat
        val codec = codecLabel(format?.sampleMimeType) ?: sourceName(queuePaths[index]).substringAfterLast('.', "").uppercase()
        return AudioSnapshot(
            queue = queue,
            currentIndex = index,
            title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: fileTitle,
            artist = (meta.artist ?: meta.albumArtist)?.toString()?.takeIf { it.isNotBlank() } ?.let(UiText::Raw) ?: UiText.res(R.string.player_unknown_artist),
            techMeta = audioTechMeta(codec, format?.sampleRate ?: 0, index + 1, queue.size),
            codec = codec,
            folder = sourceFolderLabel(queuePaths[index]),
            positionMs = p.currentPosition.coerceAtLeast(0L),
            durationMs = dur,
            playing = p.playWhenReady && p.playbackState != Player.STATE_ENDED,
            shuffle = p.shuffleModeEnabled,
            repeat = when (p.repeatMode) {
                Player.REPEAT_MODE_ALL -> RepeatMode.All
                Player.REPEAT_MODE_ONE -> RepeatMode.One
                else -> RepeatMode.Off
            },
            error = error,
        )
    }

    /** Радіо в міні-плеєрі: назва станції (або трек з ICY), без прогресу, бо потік живий. */
    private fun radioAudioSnapshot(station: RadioStation, p: ExoPlayer) = AudioSnapshot(
        queue = queue,
        currentIndex = 0,
        title = icyTitle ?: station.name,
        artist = UiText.Raw(station.name),
        techMeta = UiText.Raw("MP3"),
        codec = "MP3",
        folder = UiText.res(R.string.player_radio),
        positionMs = 0L,
        durationMs = 0L,
        playing = error == null && p.playWhenReady,
        shuffle = false,
        repeat = RepeatMode.Off,
        error = error,
    )

    /** Міні-плеєр екрана Медіа: `null`, поки нічого не грає; опитує раз на секунду, поки збирають. */
    val miniState: Flow<MiniPlayerState?> = flow {
        while (true) {
            emit(
                snapshot()?.let {
                    val radio = radioStation?.let { st -> RadioNow(st.mono, st.name, icyTitle) }
                    MiniPlayerState(it.title, miniSubtitle(it.folder, it.codec), it.positionMs, it.durationMs, it.playing, radio)
                },
            )
            delay(MiniPollMs)
        }
    }.distinctUntilChanged()

    // -- керування ---------------------------------------------------------------------------

    fun toggle() {
        val p = player ?: return
        if (radioStation != null) {
            // Живий потік: після паузи чи помилки вертаємось в ефір, а не в старий буфер.
            if (error != null || !p.playWhenReady) {
                error = null
                p.seekToDefaultPosition()
                if (p.playbackState == Player.STATE_IDLE) p.prepare()
                p.playWhenReady = true
            } else {
                p.playWhenReady = false
            }
            return
        }
        error = null
        if (p.playbackState == Player.STATE_ENDED) p.seekTo(0L)
        p.playWhenReady = !p.playWhenReady
    }

    fun next() {
        error = null
        player?.seekToNextMediaItem()
    }

    /** Після порога перемотує на початок треку, інакше стрибає до попереднього. */
    fun previous() {
        val p = player ?: return
        error = null
        if (p.currentPosition > RESTART_THRESHOLD_MS) p.seekTo(0L) else p.seekToPreviousMediaItem()
    }

    fun seekTo(ms: Long) {
        player?.seekTo(ms.coerceAtLeast(0L))
    }

    fun select(path: String) {
        val i = queuePaths.indexOf(path)
        if (i < 0) return
        error = null
        player?.run {
            seekTo(i, 0L)
            playWhenReady = true
        }
    }

    fun toggleShuffle() {
        player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeat() {
        val p = player ?: return
        p.repeatMode = when (p.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }
}
