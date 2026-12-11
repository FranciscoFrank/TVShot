package com.tvshot.launcher.feature.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.tvshot.launcher.core.data.media.EntrySort
import com.tvshot.launcher.core.data.media.MediaBrowser
import com.tvshot.launcher.core.data.media.MediaEntry
import com.tvshot.launcher.core.data.media.MediaType
import com.tvshot.launcher.core.data.media.siblingsOfType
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
    val artist: String,
    val techMeta: String,
    val folder: String,
    val positionMs: Long,
    val durationMs: Long,
    val playing: Boolean,
    val shuffle: Boolean,
    val repeat: RepeatMode,
    /** Готове повідомлення про помилку відтворення, `null` = усе гаразд. */
    val error: String?,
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
    private var error: String? = null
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
            error = playbackErrorMessage(e.errorCode)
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
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun snapshot(): AudioSnapshot? {
        val p = player ?: return null
        if (queue.isEmpty()) return null
        val index = p.currentMediaItemIndex.coerceIn(0, queue.size - 1)
        val meta = p.mediaMetadata
        val fileTitle = queue[index].title
        val dur = p.duration.takeIf { it != C.TIME_UNSET } ?: 0L
        val format = p.audioFormat
        return AudioSnapshot(
            queue = queue,
            currentIndex = index,
            title = meta.title?.toString()?.takeIf { it.isNotBlank() } ?: fileTitle,
            artist = (meta.artist ?: meta.albumArtist)?.toString()?.takeIf { it.isNotBlank() } ?: "Невідомий виконавець",
            techMeta = audioTechMeta(
                codecLabel(format?.sampleMimeType) ?: sourceName(queuePaths[index]).substringAfterLast('.', "").uppercase(),
                format?.sampleRate ?: 0,
                index + 1,
                queue.size,
            ),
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

    /** Міні-плеєр екрана Медіа: `null`, поки нічого не грає; опитує раз на секунду, поки збирають. */
    val miniState: Flow<MiniPlayerState?> = flow {
        while (true) {
            emit(snapshot()?.let { MiniPlayerState(it.title, miniSubtitle(it.folder, it.techMeta), it.positionMs, it.durationMs, it.playing) })
            delay(MiniPollMs)
        }
    }.distinctUntilChanged()

    // -- керування ---------------------------------------------------------------------------

    fun toggle() {
        val p = player ?: return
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
