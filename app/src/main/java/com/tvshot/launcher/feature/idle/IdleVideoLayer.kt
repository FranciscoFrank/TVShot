package com.tvshot.launcher.feature.idle

import android.net.Uri
import android.view.SurfaceView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import java.io.File

/**
 * Відео «Моєї заставки» на весь екран (LN-12.17). Звукова доріжка вимкнена (не декодується й
 * не забирає аудіофокус, тож музика у фоні грає далі); декодування апаратне, як у плеєрі.
 * Плеєр живе, поки шар на екрані: [slide] змінився чи шар зник — плеєр звільняється.
 */
@Composable
internal fun IdleVideoLayer(slide: VideoSlide, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    var surface by remember { mutableStateOf<SurfaceView?>(null) }
    AndroidView(factory = { ctx -> SurfaceView(ctx).also { surface = it } }, modifier = modifier.fillMaxSize())
    val view = surface ?: return
    DisposableEffect(slide, view) {
        val player = ExoPlayer.Builder(context).build()
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        player.volume = 0f
        player.repeatMode = if (slide.loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) slide.finish(played = true)
            }

            override fun onPlayerError(error: PlaybackException) {
                slide.finish(played = false)
            }
        })
        player.setVideoSurfaceView(view)
        player.setMediaItem(MediaItem.fromUri(Uri.fromFile(File(slide.path))))
        player.playWhenReady = true
        player.prepare()
        onDispose {
            player.clearVideoSurfaceView(view)
            player.release()
        }
    }
}
