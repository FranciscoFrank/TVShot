package com.tvshot.launcher.core.ftp

import android.app.Notification
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.content.ContextCompat
import com.tvshot.launcher.TvShotApp
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.feature.settings.FtpRoot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.IOException

/** Запуск і зупинка сервера з екрана налаштувань. */
class FtpController(private val context: Context) {
    fun start() = ContextCompat.startForegroundService(context, Intent(context, FtpService::class.java))
    fun stop() {
        context.stopService(Intent(context, FtpService::class.java))
    }
}

/**
 * Foreground-сервіс FTP (LN-18.2): тримає сервер, сповіщення з адресою й кнопкою «Вимкнути»,
 * partial wake lock (передача не переривається, коли приставка засинає), автовимкнення за
 * [com.tvshot.launcher.feature.settings.FtpAutoOff].
 */
class FtpService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var scope: CoroutineScope? = null
    private var server: FtpServer? = null
    private var wakeLock: PowerManager.WakeLock? = null

    @Volatile private var settings = FtpSettings()
    @Volatile private var tlsFactory: javax.net.ssl.SSLSocketFactory? = null
    private var tlsCert: FtpCertificate? = null
    private val rootLock = Any()
    private var cachedRoot: Triple<FtpRoot, Long, FtpRootInfo>? = null
    private val offRunnable = Runnable { stopSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification(getString(R.string.core_ftp_notification_starting)))
        if (server != null) return START_NOT_STICKY
        val graph = (application as TvShotApp).graph
        val sc = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scope = sc
        sc.launch { run(graph) }
        return START_NOT_STICKY
    }

    private suspend fun run(graph: AppGraph) {
        val store = graph.ftpStore
        store.ensurePassword()
        settings = store.read()
        updateTls(settings)
        val srv = FtpServer(::currentConfig, graph.ftpRuntime)
        try {
            srv.start()
        } catch (e: IOException) {
            graph.ftpRuntime.failed(UiText.res(R.string.core_ftp_port_busy, FtpServer.DEFAULT_PORT))
            stopSelf()
            return
        }
        server = srv
        acquireWakeLock()
        graph.ftpRuntime.started()
        val ip = FtpAddress.current()
        notify(ip?.let { getString(R.string.core_ftp_notification_running, FtpAddress.url(it)) } ?: getString(R.string.core_ftp_notification_no_network))
        store.settings.collect { s ->
            settings = s
            updateTls(s)
            scheduleAutoOff(graph.ftpRuntime.state.value.startedAt, s.autoOff.hours)
        }
    }

    /** Фабрику сокетів TLS будуємо лише коли змінився сертифікат; `null`, якщо FTPS вимкнено. */
    private fun updateTls(s: FtpSettings) {
        val cert = s.cert.takeIf { s.tls }
        if (cert == tlsCert) return
        tlsCert = cert
        tlsFactory = cert?.let { runCatching { it.socketFactory() }.getOrNull() }
    }

    private fun scheduleAutoOff(startedAt: Long, hours: Int?) {
        handler.removeCallbacks(offRunnable)
        if (hours == null) return
        val delay = startedAt + hours * 3_600_000L - System.currentTimeMillis()
        handler.postDelayed(offRunnable, delay.coerceAtLeast(0))
    }

    private fun currentConfig(): FtpServerConfig {
        val s = settings
        val info = synchronized(rootLock) {
            val now = System.currentTimeMillis()
            val c = cachedRoot
            if (c != null && c.first == s.root && now - c.second < ROOT_CACHE_MS) c.third
            else (application as TvShotApp).graph.ftpRoots.resolve(s.root).also { cachedRoot = Triple(s.root, now, it) }
        }
        // FTPS увімкнено, а TLS не вдалося підняти: краще нікого не пускати, ніж пустити відкритим текстом.
        val password = if (s.tls && tlsFactory == null) "" else s.password
        return FtpServerConfig(FtpServer.USER, password, info.dir, effectiveReadOnly(s.readOnly, info), tlsFactory)
    }

    @Suppress("DEPRECATION")
    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "tvshot:ftp").apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun notify(text: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, notification(text))
    }

    private fun notification(text: String): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val b = if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, getString(R.string.core_ftp_channel_name), NotificationManager.IMPORTANCE_LOW))
            Notification.Builder(this, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        val stop = PendingIntent.getService(
            this, 0, Intent(this, FtpService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        b.setSmallIcon(android.R.drawable.stat_sys_upload)
            .setContentTitle(getString(R.string.core_ftp_notification_title))
            .setContentText(text)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), getString(R.string.core_ftp_notification_stop), stop).build())
        return b.build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(offRunnable)
        scope?.cancel()
        scope = null
        server?.stop()
        server = null
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        val graph = (application as TvShotApp).graph
        // Помилку запуску ("порт зайнятий") не стираємо.
        if (graph.ftpRuntime.state.value.error == null) graph.ftpRuntime.stopped()
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.tvshot.launcher.ftp.STOP"
        private const val CHANNEL = "ftp"
        private const val NOTIFICATION_ID = 2121
        private const val ROOT_CACHE_MS = 3_000L
    }
}
