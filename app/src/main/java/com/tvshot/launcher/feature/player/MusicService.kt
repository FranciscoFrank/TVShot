package com.tvshot.launcher.feature.player

import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.tvshot.launcher.TvShotApp

/**
 * Сервіс MediaSession: тримає процес живим і показує системне керування, поки грає музика
 * поза екраном плеєра. Плеєр належить [AudioPlayback] і звільняється тут, коли сервіс гасне.
 */
class MusicService : MediaSessionService() {
    private var session: MediaSession? = null
    private val audio get() = (application as TvShotApp).graph.audio

    override fun onCreate() {
        super.onCreate()
        val player = audio.player
        if (player == null) {
            stopSelf()
            return
        }
        session = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.release()
        session = null
        audio.release()
        super.onDestroy()
    }
}
