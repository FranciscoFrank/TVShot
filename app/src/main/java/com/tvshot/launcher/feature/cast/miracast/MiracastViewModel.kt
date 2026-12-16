package com.tvshot.launcher.feature.cast.miracast

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.apps.installedOf
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.cast.CastLogic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Що показує [MiracastActivity]: екран очікування чи трансляцію поверх апаратного шару. */
sealed interface MiracastPhase {
    data object Waiting : MiracastPhase

    /** [step] — крок, що триває зараз (макет MiracastStates, стан 2). */
    @Immutable
    data class Connecting(val source: TrustedDevice, val step: MiracastStep) : MiracastPhase

    @Immutable
    data class Casting(val source: TrustedDevice) : MiracastPhase

    /** Обрив, тайм-аут чи відмова (стан 4): за 10 с назад в очікування. */
    @Immutable
    data class Lost(val source: TrustedDevice?, val reason: MiracastEnd) : MiracastPhase
}

/**
 * Стан екрана Miracast (LN-11.7) у процесі `:miracast`: приймач живе, поки живе ця модель
 * (тобто поки відкрито екран, як у стоковому приймачі).
 */
internal class MiracastViewModel(app: Application) : AndroidViewModel(app) {
    private val context: Context get() = getApplication()
    private val store = MiracastPrefsStore(app)
    private val wifi = app.getSystemService(Context.WIFI_SERVICE) as WifiManager

    private val readiness = MutableStateFlow(MiracastReadiness.Off)
    private val deviceName = MutableStateFlow(storedP2pName(app) ?: "")
    private val network = MutableStateFlow(networkLabel(app))
    private val note = MutableStateFlow<UiText?>(null)
    private val airScreen = MutableStateFlow(false)
    private val _phase = MutableStateFlow<MiracastPhase>(MiracastPhase.Waiting)
    val phase: StateFlow<MiracastPhase> = _phase.asStateFlow()

    /** Остання подія завершення: Activity вирішує, куди повернутися ([MiracastAfter]). */
    private val _ended = MutableStateFlow<MiracastEvent.Ended?>(null)
    val ended: StateFlow<MiracastEvent.Ended?> = _ended.asStateFlow()

    val prefs: StateFlow<MiracastPrefs> = store.prefs.stateIn(viewModelScope, SharingStarted.Eagerly, MiracastPrefs())

    val waiting: StateFlow<MiracastWaitingState> = combine(
        combine(readiness, deviceName, network, ::Triple),
        prefs,
        airScreen,
        note,
    ) { (r, name, net), p, air, n ->
        MiracastWaitingState(r, name, net, p, air, n)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        MiracastWaitingState(MiracastReadiness.Starting, deviceName.value, network.value, MiracastPrefs(), false),
    )

    private var receiver: MiracastReceiver? = null

    private val systemEvents = object : BroadcastReceiver() {
        override fun onReceive(c: Context, intent: Intent) {
            network.value = networkLabel(c)
            if (intent.action == WifiManager.WIFI_STATE_CHANGED_ACTION) onWifiState()
        }
    }

    init {
        @Suppress("DEPRECATION") // CONNECTIVITY_ACTION: на API 23 інших способів без колбеків мережі немає
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
        }
        app.registerReceiver(systemEvents, filter)
        viewModelScope.launch {
            airScreen.value = withContext(Dispatchers.IO) {
                CastLogic.AIRSCREEN in context.packageManager.installedOf(CastLogic.AIRSCREEN)
            }
        }
        // Справжнє значення перемикача з DataStore, а не типове з `prefs`: до першого читання приймач
        // не стартує й не зупиняється даремно.
        viewModelScope.launch {
            store.prefs.map { it.receive }.distinctUntilChanged().collect { on ->
                receiveOn = on
                onWifiState()
            }
        }
    }

    /** `null` — перемикач ще не прочитано. */
    private var receiveOn: Boolean? = null

    private fun onWifiState() {
        val on = receiveOn ?: return
        when {
            !on -> {
                stopReceiver()
                readiness.value = MiracastReadiness.Off
            }
            wifi.isWifiEnabled -> if (receiver == null) startReceiver()
            else -> {
                stopReceiver()
                readiness.value = MiracastReadiness.WifiOff
            }
        }
    }

    private fun startReceiver() {
        readiness.value = MiracastReadiness.Starting
        receiver = MiracastReceiver(context, ::onEvent).also { it.start() }
    }

    private fun stopReceiver() {
        receiver?.stop()
        receiver = null
        _phase.value = MiracastPhase.Waiting
    }

    private fun onEvent(event: MiracastEvent) {
        when (event) {
            is MiracastEvent.Ready -> {
                deviceName.value = event.deviceName
                if (readiness.value != MiracastReadiness.Unsupported) readiness.value = MiracastReadiness.Ready
            }
            is MiracastEvent.Connecting -> {
                note.value = null
                _ended.value = null
                _phase.value = MiracastPhase.Connecting(event.source, MiracastStep.Rtsp)
            }
            is MiracastEvent.AwaitingFrame -> _phase.value = MiracastPhase.Connecting(event.source, MiracastStep.FirstFrame)
            is MiracastEvent.Casting -> _phase.value = MiracastPhase.Casting(event.source)
            is MiracastEvent.Ended -> {
                val byUs = stoppedByUser
                stoppedByUser = false
                note.value = if (byUs) UiText.res(R.string.cast_note_ended) else MiracastLogic.endNote(event)
                // Обрив, тайм-аут чи відмова — окремий стан із причиною; звичайне завершення — одразу очікування.
                if (!byUs && event.reason != MiracastEnd.Stopped) {
                    _phase.value = MiracastPhase.Lost(event.source, event.reason)
                } else {
                    _phase.value = MiracastPhase.Waiting
                    _ended.value = event
                }
            }
            is MiracastEvent.Unavailable -> {
                readiness.value = MiracastReadiness.Unsupported
                note.value = event.detail
            }
        }
    }

    fun rename(name: String) {
        val r = receiver ?: return
        r.rename(name) { ok -> if (!ok) note.value = UiText.res(R.string.cast_note_rename_failed) }
    }

    fun toggleConfirm() = edit {
        it.copy(confirm = if (it.confirm == MiracastConfirm.Ask) MiracastConfirm.Never else MiracastConfirm.Ask)
    }

    fun toggleAfter() = edit {
        it.copy(after = if (it.after == MiracastAfter.Here) MiracastAfter.Home else MiracastAfter.Here)
    }

    fun toggleKeepScreenOn() = edit { it.copy(keepScreenOn = !it.keepScreenOn) }

    /** Увімкнути чи вимкнути прийом (LN-11.11); сам приймач перезапускає підписка на налаштування. */
    fun toggleReceive() = edit { it.copy(receive = !it.receive) }

    fun removeTrusted(device: TrustedDevice) = edit { it.copy(trusted = MiracastTrust.remove(it.trusted, device)) }

    /** `setWifiEnabled` — звичайний дозвіл `CHANGE_WIFI_STATE` (LN-11.5). */
    fun enableWifi() {
        viewModelScope.launch(Dispatchers.IO) {
            @Suppress("DEPRECATION")
            wifi.isWifiEnabled = true
        }
    }

    /** Завершити трансляцію з приставки. */
    fun disconnect() {
        stoppedByUser = true
        receiver?.disconnect()
        // Якщо група вже зникла й подія не прийде, не лишаємо людину перед чорним екраном.
        viewModelScope.launch {
            delay(FORCE_END_MS)
            val p = _phase.value
            if (p is MiracastPhase.Connecting || p is MiracastPhase.Casting) {
                stoppedByUser = false
                _phase.value = MiracastPhase.Waiting
                note.value = UiText.res(R.string.cast_note_ended)
            }
        }
    }

    /** Завершення попросили з приставки (Back): це не обрив, стан «Зв'язок втрачено» не потрібен. */
    private var stoppedByUser = false

    /** «Чекати знову» чи 10 с без дії на стані «Зв'язок втрачено». */
    fun dismissLost() {
        if (_phase.value is MiracastPhase.Lost) _phase.value = MiracastPhase.Waiting
    }

    fun consumeEnded() {
        _ended.value = null
    }

    private fun edit(transform: (MiracastPrefs) -> MiracastPrefs) {
        viewModelScope.launch { store.update(transform) }
    }

    override fun onCleared() {
        runCatching { context.unregisterReceiver(systemEvents) }
        stopReceiver()
    }

    private companion object {
        const val P2P_NAME = "wifi_p2p_device_name"
        const val FORCE_END_MS = 5_000L

        fun storedP2pName(context: Context): String? =
            Settings.Global.getString(context.contentResolver, P2P_NAME)?.takeIf { it.isNotBlank() }

        @Suppress("DEPRECATION") // activeNetworkInfo: на API 23 простішого способу немає
        fun networkLabel(context: Context): UiText {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val info = cm.activeNetworkInfo
            return when {
                info == null || !info.isConnected -> UiText.res(R.string.cast_network_none)
                info.type == ConnectivityManager.TYPE_ETHERNET -> UiText.res(R.string.cast_network_ethernet)
                info.type == ConnectivityManager.TYPE_WIFI -> UiText.res(R.string.cast_network_wifi)
                else -> UiText.res(R.string.cast_network_other)
            }
        }
    }
}
