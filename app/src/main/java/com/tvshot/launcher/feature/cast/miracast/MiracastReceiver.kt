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
import android.os.SystemClock
import android.util.Log
import com.droidlogic.miracast.SinkActivity
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.system.cpu.SystemControl
import com.tvshot.launcher.core.system.systemProperty
import java.io.File

/** Чому сесія завершилась. */
enum class MiracastEnd {
    /** Джерело саме зупинило трансляцію (RTSP обірвався, поки Wi-Fi Direct ще був). */
    Stopped,

    /** Wi-Fi Direct зник посеред трансляції: слабкий сигнал чи телефон пішов. */
    LinkLost,

    /** Телефон не отримав адреси, або нативний приймач не стартував. */
    Failed,

    /** Не вклалися у 20 с від Wi-Fi Direct до запуску приймача (макет MiracastStates, стан 4). */
    Timeout,
}

/** Події приймача; усі приходять у головний потік. */
sealed interface MiracastEvent {
    /** Приставку видно під назвою [deviceName]. */
    data class Ready(val deviceName: String) : MiracastEvent

    /** Wi-Fi Direct з'єднано, шукаємо адресу джерела. */
    data class Connecting(val source: TrustedDevice) : MiracastEvent

    /** Нативний приймач запущено (RTSP домовлено), чекаємо першого кадру. */
    data class AwaitingFrame(val source: TrustedDevice) : MiracastEvent

    /** Перший кадр уже на апаратному шарі: показуємо трансляцію. */
    data class Casting(val source: TrustedDevice) : MiracastEvent

    data class Ended(val source: TrustedDevice?, val reason: MiracastEnd, val detail: String) : MiracastEvent

    /** Прошивка чи дозволи не дають власного приймача. [detail] — для «Розширеного» режиму. */
    data class Unavailable(val detail: UiText) : MiracastEvent
}

/**
 * Власний Miracast-приймач (LN-11.6, лише збірка `system`).
 *
 * Повторює стоковий `com.droidlogic.miracast`: оголошує приставку WFD-приймачем через Wi-Fi Direct,
 * чекає підключення джерела, знаходить його IP і порт RTSP і віддає їх системній `libwfd_jni.so`
 * через [SinkActivity]. Відео й звук відтворює нативний приймач Amlogic апаратним шаром.
 * Приховані API (`setWFDInfo`, `setDeviceName`, `WifiP2pWfdInfo`) — через рефлексію: на API 23
 * обмежень немає.
 */
class MiracastReceiver(
    private val context: Context,
    private val onEvent: (MiracastEvent) -> Unit,
) {
    private val manager = context.getSystemService(Context.WIFI_P2P_SERVICE) as WifiP2pManager
    private val main = Handler(Looper.getMainLooper())
    private var sessionNo = 0

    /**
     * Новий потік на кожну сесію: nativeConnectWifiSource крутить `ALooper::start(runOnCallingThread)`,
     * а nativeDisconnectSink зупиняє приймач, але не цей цикл. Старий потік лишається спати в
     * `pthread_cond_wait` (без навантаження), інакше наступна сесія не стартує.
     */
    private fun sessionHandler(): Handler =
        Handler(HandlerThread("wfd-sink-${++sessionNo}").apply { start() }.looper)
    private var channel: WifiP2pManager.Channel? = null
    private var sink: SinkActivity? = null
    private var saved: List<String>? = null
    private var source: TrustedDevice? = null
    private var sessionActive = false
    private var registered = false

    /** Назва з останнього `THIS_DEVICE_CHANGED`. */
    var deviceName: String? = null
        private set

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> onConnectionChanged(intent)
                WifiP2pManager.WIFI_P2P_DISCOVERY_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_DISCOVERY_STATE, 0)
                    // Пошук сам зупиняється (~2 хв); без нього телефон приставку не бачить.
                    if (state == WifiP2pManager.WIFI_P2P_DISCOVERY_STOPPED && !sessionActive) scheduleDiscover()
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    // Хто зараз проситься (статус INVITED): запит на підключення перевіряє довірених за MAC.
                    val list = intent.getParcelableExtra<android.net.wifi.p2p.WifiP2pDeviceList>(WifiP2pManager.EXTRA_P2P_DEVICE_LIST)
                    val invited = list?.deviceList?.firstOrNull { it.status == WifiP2pDevice.INVITED }
                    MiracastSession.invited = invited?.let { TrustedDevice(it.deviceAddress, it.deviceName.orEmpty()) }
                }
                WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                    val me = intent.getParcelableExtra<WifiP2pDevice>(WifiP2pManager.EXTRA_WIFI_P2P_DEVICE)
                    if (me != null) {
                        deviceName = me.deviceName
                        if (!sessionActive) emit(MiracastEvent.Ready(me.deviceName))
                    }
                }
            }
        }
    }

    fun start() {
        if (!SinkActivity.load()) {
            emit(MiracastEvent.Unavailable(UiText.res(R.string.cast_unavailable_lib)))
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
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
            },
        )
        registered = true
        CertMode.disable(context)
        MiracastAccess.enable(context)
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
        CertMode.restore(context)
        MiracastAccess.restore(context)
        MiracastSession.invited = null
    }

    /** Завершити поточну трансляцію з боку приставки (утримання Back, LN-11.8). */
    fun disconnect() {
        channel?.let { manager.removeGroup(it, null) }
    }

    /**
     * Нова назва Wi-Fi Direct (прихований `setDeviceName`): система зберігає її в
     * `Settings.Global.wifi_p2p_device_name` і розсилає `THIS_DEVICE_CHANGED`.
     */
    fun rename(name: String, done: (Boolean) -> Unit) {
        val ch = channel ?: return done(false)
        runCatching {
            WifiP2pManager::class.java
                .getMethod("setDeviceName", WifiP2pManager.Channel::class.java, String::class.java, WifiP2pManager.ActionListener::class.java)
                .invoke(manager, ch, name, object : WifiP2pManager.ActionListener {
                    override fun onSuccess() = done(true)
                    override fun onFailure(reason: Int) {
                        Log.w(TAG, "setDeviceName: відмова $reason")
                        done(false)
                    }
                })
        }.onFailure {
            Log.w(TAG, "setDeviceName недоступний", it)
            done(false)
        }
    }

    private fun scheduleDiscover(delayMs: Long = RESTART_DISCOVERY_MS) {
        main.removeCallbacksAndMessages(DISCOVER_TOKEN)
        main.postAtTime({ discover() }, DISCOVER_TOKEN, SystemClock.uptimeMillis() + delayMs)
    }

    /**
     * Без власної групи: група з приставкою-власником роздає через dnsmasq шлюз 192.168.49.1, і
     * Windows (метрика Wi-Fi Direct 25 < 35) жене туди весь інтернет — у ноутбука лягає мережа.
     * Тож власника обирають переговори (Windows з go_intent 14 стає власником сам).
     * Пошук не запускаємо, поки йдуть переговори (є пір у стані INVITED) чи існує група:
     * discoverPeers під час утворення групи збиває канал, і приставка не встигає під’єднатися.
     */
    @SuppressLint("MissingPermission") // NEARBY_WIFI_DEVICES — API 33; на API 23 досить ACCESS_WIFI_STATE
    private fun discover() {
        val ch = channel ?: return
        if (sessionActive) return
        manager.requestGroupInfo(ch) { group ->
            if (sessionActive || channel == null) return@requestGroupInfo
            if (group != null) {
                Log.i(TAG, "discoverPeers пропущено: група вже є")
                return@requestGroupInfo
            }
            manager.requestPeers(ch) { peers ->
                if (peers.deviceList.any { it.status == WifiP2pDevice.INVITED }) {
                    Log.i(TAG, "discoverPeers відкладено: йдуть переговори")
                    scheduleDiscover(NEGOTIATION_WAIT_MS)
                } else if (!sessionActive && channel != null) {
                    manager.discoverPeers(ch, listener("discoverPeers"))
                }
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
        }.onFailure { if (enabled) emit(MiracastEvent.Unavailable(UiText.Raw("setWFDInfo: ${it.cause ?: it}"))) }
    }

    private fun onConnectionChanged(intent: Intent) {
        val net = intent.getParcelableExtra<NetworkInfo>(WifiP2pManager.EXTRA_NETWORK_INFO)
        val info = intent.getParcelableExtra<WifiP2pInfo>(WifiP2pManager.EXTRA_WIFI_P2P_INFO)
        val group = intent.getParcelableExtra<WifiP2pGroup>(WifiP2pManager.EXTRA_WIFI_P2P_GROUP)
        Log.i(TAG, "connection: connected=${net?.isConnected} go=${group?.isGroupOwner}")
        Log.i(TAG, " clients=${group?.clientList?.size}")
        // Автономна група «з'єднана» й без гостей: сесія — лише коли в ній є джерело.
        val peer = net?.isConnected == true && group != null && info != null &&
            (!group.isGroupOwner || group.clientList.isNotEmpty())
        if (peer && group != null && info != null) {
            if (sessionActive) return
            sessionActive = true
            MiracastSession.invited = null
            // Від Wi-Fi Direct до запуску приймача — не довше за 20 с (стан «Зв'язок втрачено»).
            main.postAtTime(
                { if (sessionActive && sink == null) ended(MiracastEnd.Timeout, "приймач не стартував за 20 с") },
                CONNECT_TIMEOUT_TOKEN,
                SystemClock.uptimeMillis() + MiracastRequestLogic.CONNECT_TIMEOUT_MS,
            )
            if (group.isGroupOwner) {
                val client = group.clientList.firstOrNull()
                val src = client.toSource()
                source = src
                val port = MiracastLogic.rtspPort(client?.let(::wfdPort))
                emit(MiracastEvent.Connecting(src))
                // Адресу телефон отримує від нашого DHCP за мить після з'єднання: чекаємо її в ARP.
                val address = client?.deviceAddress
                sessionHandler().post { waitForArpIp(address)?.let { startSink(it, port) } ?: failed("телефон не отримав IP") }
            } else {
                val owner = group.owner
                val src = owner.toSource()
                source = src
                val ip = info.groupOwnerAddress?.hostAddress
                val port = MiracastLogic.rtspPort(owner?.let(::wfdPort))
                emit(MiracastEvent.Connecting(src))
                if (ip != null) sessionHandler().post { startSink(ip, port) } else failed("немає адреси власника групи")
            }
        } else {
            if (sessionActive) {
                sessionActive = false
                main.removeCallbacksAndMessages(CONNECT_TIMEOUT_TOKEN)
                main.removeCallbacksAndMessages(FRAME_TOKEN)
                val wasCasting = sink != null
                stopSink()
                emit(
                    MiracastEvent.Ended(
                        source,
                        pendingEnd ?: if (wasCasting) MiracastEnd.LinkLost else MiracastEnd.Failed,
                        pendingDetail ?: "Wi-Fi Direct роз'єднано",
                    ),
                )
                pendingEnd = null
                pendingDetail = null
                source = null
                deviceName?.let { emit(MiracastEvent.Ready(it)) }
            }
            // І після обірваної сесії, і після невдалого утворення групи пошук треба повернути.
            scheduleDiscover()
        }
    }

    private var pendingEnd: MiracastEnd? = null
    private var pendingDetail: String? = null

    private fun WifiP2pDevice?.toSource() = TrustedDevice(
        address = this?.deviceAddress.orEmpty(),
        name = this?.deviceName?.takeIf { it.isNotBlank() } ?: context.getString(R.string.cast_device_unknown),
    )

    private fun wfdPort(device: WifiP2pDevice): Int? = runCatching {
        val wfd = WifiP2pDevice::class.java.getField("wfdInfo").get(device) ?: return null
        wfd.javaClass.getMethod("getControlPort").invoke(wfd) as Int
    }.getOrNull()

    /** Перші 2/3 спроб — лише запис саме цього пристрою, далі будь-який єдиний (див. [MiracastLogic.sourceIpFromArp]). */
    private fun waitForArpIp(deviceAddress: String?): String? {
        repeat(ARP_ATTEMPTS) { attempt ->
            val strict = attempt < ARP_ATTEMPTS * 2 / 3
            val ip = runCatching {
                MiracastLogic.sourceIpFromArp(File("/proc/net/arp").readText(), deviceAddress, strict)
            }.getOrNull()
            Log.i(TAG, "arp[$attempt] $deviceAddress → $ip")
            if (ip != null) return ip
            Thread.sleep(ARP_STEP_MS)
        }
        return null
    }

    /** Потік сесії: має `Looper`, як `MiracastThread` у стоковому приймачі. */
    private fun startSink(ip: String, port: Int) {
        saved = listOf(MiracastLogic.DI_CUE, MiracastLogic.DI_BYPASS_DYNAMIC, MiracastLogic.DI_BYPASS_PROG)
            .map { runCatching { File(it).readText().trim() }.getOrDefault("0") }
        MiracastLogic.sinkOn().forEach { SystemControl.writeSysFs(it.path, it.value) }
        // notifyWfdError приходить і на TEARDOWN від джерела, і на тишу RTP 12 с: поки Wi-Fi Direct
        // ще є, вважаємо, що джерело зупинило трансляцію саме.
        val s = SinkActivity.create { main.post { ended(MiracastEnd.Stopped, "RTSP завершено (notifyWfdError)") } }
        sink = s
        val baseline = readFrameCount()
        main.post {
            main.removeCallbacksAndMessages(CONNECT_TIMEOUT_TOKEN)
            source?.let { emit(MiracastEvent.AwaitingFrame(it)) }
            watchFirstFrame(baseline, SystemClock.uptimeMillis())
        }
        Log.i(TAG, "sink → $ip:$port")
        // connect блокує цей потік на всю сесію (нативний цикл повідомлень), тож після нього нічого
        // не викликаємо: setResolution до connect падає з SIGSEGV, а після — не потрібен (1080p типово).
        runCatching { s.connect(ip, port) }.onFailure { main.post { failed("nativeConnectWifiSource: $it") } }
    }

    /**
     * Перший кадр: лічильник `amvideo` (`new_frame_count`) зрушив із місця. Якщо прошивка його не
     * рахує, через [FIRST_FRAME_FALLBACK_MS] однаково показуємо трансляцію: краще чорний екран на мить,
     * ніж кроки поверх відео.
     */
    private fun watchFirstFrame(baseline: Long?, startedAt: Long) {
        if (!sessionActive || sink == null) return
        val now = readFrameCount()
        val moved = now != null && baseline != null && now != baseline
        if (moved || SystemClock.uptimeMillis() - startedAt >= FIRST_FRAME_FALLBACK_MS) {
            Log.i(TAG, "first frame: $baseline → $now")
            source?.let { emit(MiracastEvent.Casting(it)) }
            return
        }
        main.postAtTime({ watchFirstFrame(baseline, startedAt) }, FRAME_TOKEN, SystemClock.uptimeMillis() + FRAME_POLL_MS)
    }

    private fun readFrameCount(): Long? = runCatching { File(FRAME_COUNT).readText().trim().toLong() }.getOrNull()

    /**
     * Потік сесії зайнятий сесією, тож відключаємо з потоку, що викликав (як стоковий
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

    private fun failed(detail: String) = ended(MiracastEnd.Failed, detail)

    /** Причину запам'ятовуємо до `CONNECTION_CHANGED`: подію [MiracastEvent.Ended] шле лише він. */
    private fun ended(reason: MiracastEnd, detail: String) {
        if (pendingEnd == null) {
            pendingEnd = reason
            pendingDetail = detail
        }
        Log.i(TAG, "ended: $reason ($detail)")
        channel?.let { manager.removeGroup(it, null) }
    }

    private fun listener(what: String) = object : WifiP2pManager.ActionListener {
        override fun onSuccess() {
            Log.i(TAG, "$what: ok")
        }
        override fun onFailure(reason: Int) {
            Log.w(TAG, "$what: відмова $reason")
        }
    }

    private fun emit(event: MiracastEvent) {
        Log.i(TAG, event.toString())
        if (Looper.myLooper() == Looper.getMainLooper()) onEvent(event) else main.post { onEvent(event) }
    }

    private companion object {
        const val TAG = "TvShotWfd"
        const val RESTART_DISCOVERY_MS = 3_000L
        const val NEGOTIATION_WAIT_MS = 10_000L
        val DISCOVER_TOKEN = Any()
        val CONNECT_TIMEOUT_TOKEN = Any()
        val FRAME_TOKEN = Any()
        const val FRAME_COUNT = "/sys/module/amvideo/parameters/new_frame_count"
        const val FRAME_POLL_MS = 250L
        const val FIRST_FRAME_FALLBACK_MS = 8_000L
        const val ARP_ATTEMPTS = 30
        const val ARP_STEP_MS = 500L
    }
}
