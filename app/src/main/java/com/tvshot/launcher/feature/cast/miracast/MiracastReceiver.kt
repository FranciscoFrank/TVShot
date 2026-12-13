package com.tvshot.launcher.feature.cast.miracast

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.NetworkInfo
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pGroup
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import com.tvshot.launcher.core.system.systemProperty
import android.util.Log
import com.droidlogic.miracast.SinkActivity
import com.tvshot.launcher.core.system.cpu.SystemControl
import java.io.File

/**
 * Прототип власного Miracast-приймача (LN-11.6, лише збірка `system`).
 *
 * Повторює стоковий `com.droidlogic.miracast`: оголошує приставку WFD-приймачем через Wi-Fi Direct,
 * чекає підключення джерела, знаходить його IP і порт RTSP і віддає їх системній `libwfd_jni.so`
 * через [SinkActivity]. Відео й звук відтворює нативний приймач Amlogic апаратним шаром.
 * Приховані API (`setWFDInfo`, `WifiP2pWfdInfo`) — через рефлексію: на API 23 обмежень немає.
 */
class MiracastReceiver(
    private val context: Context,
    private val onStatus: (String) -> Unit,
) {
    private val manager = context.getSystemService(Context.WIFI_P2P_SERVICE) as WifiP2pManager
    private val main = Handler(Looper.getMainLooper())
    private val sinkThread = HandlerThread("wfd-sink").apply { start() }
    private val sinkHandler = Handler(sinkThread.looper)
    private var channel: WifiP2pManager.Channel? = null
    private var sink: SinkActivity? = null
    private var saved: List<String>? = null
    private var sessionActive = false
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> onConnectionChanged(intent)
                WifiP2pManager.WIFI_P2P_DISCOVERY_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_DISCOVERY_STATE, 0)
                    // Пошук сам зупиняється (~2 хв); без нього телефон приставку не бачить.
                    if (state == WifiP2pManager.WIFI_P2P_DISCOVERY_STOPPED && !sessionActive) {
                        main.removeCallbacksAndMessages(DISCOVER_TOKEN)
                        main.postAtTime({ discover() }, DISCOVER_TOKEN, android.os.SystemClock.uptimeMillis() + RESTART_DISCOVERY_MS)
                    }
                }
                WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                    val me = intent.getParcelableExtra<WifiP2pDevice>(WifiP2pManager.EXTRA_WIFI_P2P_DEVICE)
                    if (me != null && !sessionActive) status("Очікування · «${me.deviceName}»")
                }
            }
        }
    }

    fun start() {
        if (!SinkActivity.load()) {
            status("libwfd_jni.so не завантажилась: ця прошивка не підтримується")
            return
        }
        val ch = manager.initialize(context, Looper.getMainLooper(), null)
        channel = ch
        context.registerReceiver(
            receiver,
            IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_DISCOVERY_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
            },
        )
        registered = true
        setWfdInfo(ch, enabled = true)
        discover()
    }

    fun stop() {
        main.removeCallbacksAndMessages(null)
        if (registered) context.unregisterReceiver(receiver)
        registered = false
        stopSink()
        channel?.let { ch ->
            manager.stopPeerDiscovery(ch, null)
            manager.removeGroup(ch, null)
            setWfdInfo(ch, enabled = false)
        }
        channel = null
        sinkThread.quitSafely()
    }

    /**
     * Пошук лише без групи: discoverPeers під час її утворення переводить радіо на інші канали,
     * телефон не встигає приєднатися (P2P-GROUP-FORMATION-FAILURE за 15 с).
     */
    @SuppressLint("MissingPermission") // NEARBY_WIFI_DEVICES — API 33; на API 23 досить ACCESS_WIFI_STATE
    private fun discover() {
        val ch = channel ?: return
        if (sessionActive) return
        manager.requestGroupInfo(ch) { group ->
            if (group == null && !sessionActive && channel != null) {
                manager.discoverPeers(ch, listener("discoverPeers"))
            } else {
                Log.i(TAG, "discoverPeers пропущено: група вже є")
            }
        }
    }

    private fun setWfdInfo(ch: WifiP2pManager.Channel, enabled: Boolean) {
        runCatching {
            val cls = Class.forName("android.net.wifi.p2p.WifiP2pWfdInfo")
            val info = cls.getDeclaredConstructor().newInstance()
            cls.getMethod("setWfdEnabled", Boolean::class.javaPrimitiveType).invoke(info, enabled)
            if (enabled) {
                cls.getMethod("setDeviceType", Int::class.javaPrimitiveType).invoke(info, MiracastLogic.WFD_PRIMARY_SINK)
                cls.getMethod("setSessionAvailable", Boolean::class.javaPrimitiveType).invoke(info, true)
                cls.getMethod("setControlPort", Int::class.javaPrimitiveType).invoke(info, MiracastLogic.DEFAULT_RTSP_PORT)
                cls.getMethod("setMaxThroughput", Int::class.javaPrimitiveType).invoke(info, MiracastLogic.WFD_MAX_THROUGHPUT)
            }
            WifiP2pManager::class.java
                .getMethod("setWFDInfo", WifiP2pManager.Channel::class.java, cls, WifiP2pManager.ActionListener::class.java)
                .invoke(manager, ch, info, listener("setWFDInfo($enabled)"))
        }.onFailure { status("setWFDInfo недоступний: ${it.cause ?: it}") }
    }

    private fun onConnectionChanged(intent: Intent) {
        val net = intent.getParcelableExtra<NetworkInfo>(WifiP2pManager.EXTRA_NETWORK_INFO)
        val info = intent.getParcelableExtra<WifiP2pInfo>(WifiP2pManager.EXTRA_WIFI_P2P_INFO)
        val group = intent.getParcelableExtra<WifiP2pGroup>(WifiP2pManager.EXTRA_WIFI_P2P_GROUP)
        Log.i(TAG, "connection: connected=${net?.isConnected} info=$info group=$group")
        if (net?.isConnected == true && group != null && info != null) {
            if (sessionActive) return
            sessionActive = true
            if (group.isGroupOwner) {
                val client = group.clientList.firstOrNull()
                val port = MiracastLogic.rtspPort(client?.let(::wfdPort))
                status("«${client?.deviceName ?: "джерело"}» підключається… (ми власник групи)")
                // Адресу телефон отримує від нашого DHCP за мить після з'єднання: чекаємо її в ARP.
                sinkHandler.post { waitForArpIp()?.let { startSink(it, port) } ?: failed("телефон не отримав IP") }
            } else {
                val owner = group.owner
                val ip = info.groupOwnerAddress?.hostAddress
                val port = MiracastLogic.rtspPort(owner?.let(::wfdPort))
                status("«${owner?.deviceName ?: "джерело"}» підключається… (телефон — власник групи)")
                if (ip != null) sinkHandler.post { startSink(ip, port) } else failed("немає адреси власника групи")
            }
        } else if (net?.isConnected != true) {
            if (sessionActive) {
                sessionActive = false
                stopSink()
                status("Зв'язок завершено, знову очікування")
            }
            // І після обірваної сесії, і після невдалого утворення групи пошук треба повернути.
            main.removeCallbacksAndMessages(DISCOVER_TOKEN)
            main.postAtTime({ discover() }, DISCOVER_TOKEN, android.os.SystemClock.uptimeMillis() + RESTART_DISCOVERY_MS)
        }
    }

    private fun wfdPort(device: WifiP2pDevice): Int? = runCatching {
        val wfd = WifiP2pDevice::class.java.getField("wfdInfo").get(device) ?: return null
        wfd.javaClass.getMethod("getControlPort").invoke(wfd) as Int
    }.getOrNull()

    private fun waitForArpIp(): String? {
        repeat(ARP_ATTEMPTS) {
            val ip = runCatching { MiracastLogic.sourceIpFromArp(File("/proc/net/arp").readText()) }.getOrNull()
            if (ip != null) return ip
            Thread.sleep(ARP_STEP_MS)
        }
        return null
    }

    /** Потік [sinkThread]: має `Looper`, як `MiracastThread` у стоковому приймачі. */
    private fun startSink(ip: String, port: Int) {
        saved = listOf(MiracastLogic.DI_CUE, MiracastLogic.DI_BYPASS_DYNAMIC, MiracastLogic.DI_BYPASS_PROG)
            .map { runCatching { File(it).readText().trim() }.getOrDefault("0") }
        MiracastLogic.sinkOn().forEach { SystemControl.writeSysFs(it.path, it.value) }
        val s = SinkActivity.create { main.post { failed("RTSP обірвався (notifyWfdError)") } }
        sink = s
        status("Трансляція: $ip:$port")
        // connect блокує цей потік на всю сесію (нативний цикл повідомлень), тож після нього нічого
        // не викликаємо: setResolution до connect падає з SIGSEGV, а після — не потрібен (1080p типово).
        runCatching { s.connect(ip, port) }.onFailure { failed("nativeConnectWifiSource: $it") }
    }

    /**
     * Потік [sinkThread] зайнятий сесією, тож відключаємо з потоку, що викликав (як стоковий
     * `stopMiracast` з головного): це розблоковує connect. Відновлення sysfs — у фоні (binder).
     */
    private fun stopSink() {
        val s = sink ?: return
        sink = null
        runCatching { s.disconnect() }.onFailure { Log.w(TAG, "disconnect", it) }
        val (cue, dyn, prog) = saved ?: listOf("0", "0", "0")
        Thread {
            MiracastLogic.sinkOff(cue, dyn, prog, systemProperty("media.decoder.vfm.defmap"))
                .forEach { SystemControl.writeSysFs(it.path, it.value) }
        }.start()
    }

    private fun failed(reason: String) {
        status("Помилка: $reason")
        channel?.let { manager.removeGroup(it, null) }
    }

    private fun listener(what: String) = object : WifiP2pManager.ActionListener {
        override fun onSuccess() {
            Log.i(TAG, "$what: ok")
        }
        override fun onFailure(reason: Int) = status("$what: відмова $reason")
    }

    private fun status(text: String) {
        Log.i(TAG, text)
        main.post { onStatus(text) }
    }

    private companion object {
        const val TAG = "TvShotWfd"
        const val RESTART_DISCOVERY_MS = 3_000L
        private val DISCOVER_TOKEN = Any()
        const val ARP_ATTEMPTS = 30
        const val ARP_STEP_MS = 500L
    }
}
