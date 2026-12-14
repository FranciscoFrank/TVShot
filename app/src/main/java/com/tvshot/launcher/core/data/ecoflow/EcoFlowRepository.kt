package com.tvshot.launcher.core.data.ecoflow

import android.util.Log
import androidx.compose.runtime.Immutable
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Подія станції, яку острівець показує розгорнутою (нове [seq] = нова подія). */
@Immutable
data class StationNotice(val seq: Int, val kind: Kind) {
    enum class Kind { BatteryLow, BatteryFull, GridLost, GridRestored, Unreachable, BackOnline }
}

enum class StationProblem { Auth, Network }

@Immutable
data class StationState(
    val snapshot: PowerSnapshot? = null,
    val link: LinkState = LinkState(),
    val notice: StationNotice? = null,
    val problem: StationProblem? = null,
)

sealed interface SignInResult {
    data object Ok : SignInResult
    data object BadCredentials : SignInResult
    data class Failed(val message: String) : SignInResult
}

/**
 * Станція EcoFlow (LN-25.3.2). [watch] тримає одне MQTT-з'єднання з брокером застосунку, доки його
 * корутина жива (острівець запускає її лише на STARTED головного екрана), і перепідключається
 * з паузою. Стан у пам'яті процесу; перше спостереження лише «засіває» детектор подій, тож
 * запуск лаунчера не показує «станцію заряджено» просто тому, що вона повна.
 */
class EcoFlowRepository(private val store: EcoFlowStore, private val secrets: EcoFlowSecrets) {
    private val _state = MutableStateFlow(StationState())
    val state: StateFlow<StationState> = _state.asStateFlow()

    private var detector = DetectorState()
    private var noticeSeq = 0

    @Volatile private var lastDataMs = 0L

    suspend fun signIn(email: String, password: String, serialNumber: String): SignInResult = withContext(Dispatchers.IO) {
        try {
            val session = EcoFlowApi.login(email, password)
            secrets.password = password
            secrets.session = session
            store.save(EcoFlowAccount(email, serialNumber))
            _state.value = StationState()
            detector = DetectorState()
            SignInResult.Ok
        } catch (e: CancellationException) {
            throw e
        } catch (e: EcoFlowAuthException) {
            SignInResult.BadCredentials
        } catch (e: Exception) {
            SignInResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    suspend fun signOut() {
        withContext(Dispatchers.IO) { secrets.clear() }
        store.save(null)
        _state.value = StationState()
        detector = DetectorState()
    }

    /**
     * Не повертається, доки корутину не скасують. Головний, заставка й плеєр можуть викликати його
     * одночасно: з'єднання одне (той самий clientId брокер інакше розриває), решта чекають черги.
     */
    suspend fun watch(account: EcoFlowAccount): Nothing = single.withLock { watchLocked(account) }

    private val single = Mutex()

    private suspend fun watchLocked(account: EcoFlowAccount): Nothing {
        var forceLogin = false
        var backoff = MIN_BACKOFF_MS
        while (true) {
            try {
                val session = withContext(Dispatchers.IO) { sessionFor(account, forceLogin) }
                forceLogin = false
                connectOnce(session, account.serialNumber) { backoff = MIN_BACKOFF_MS }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val auth = e is EcoFlowAuthException || e is MqttAuthException
                Log.w(TAG, "ecoflow: ${e.javaClass.simpleName}: ${e.message}")
                if (auth && !forceLogin) {
                    // Сесія застаріла: один повторний вхід з паролем, потім уже помилка.
                    forceLogin = true
                    continue
                }
                _state.update { it.copy(problem = if (auth) StationProblem.Auth else StationProblem.Network) }
                delay(if (auth) AUTH_RETRY_MS else backoff)
                backoff = (backoff * 2).coerceAtMost(MAX_BACKOFF_MS)
            }
        }
    }

    private fun sessionFor(account: EcoFlowAccount, force: Boolean): EcoFlowSession {
        val cached = secrets.session
        if (!force && cached != null && cached.isFresh(System.currentTimeMillis())) return cached
        val password = secrets.password ?: throw EcoFlowAuthException("no password")
        return EcoFlowApi.login(account.email, password).also { secrets.session = it }
    }

    private suspend fun connectOnce(session: EcoFlowSession, sn: String, onConnected: () -> Unit): Nothing = coroutineScope {
        val conn = MqttLiteConnection(session.mqttHost, session.mqttPort)
        withContext(Dispatchers.IO) {
            conn.connect(session.clientId(secrets.installId), session.mqttUser, session.mqttPassword, KEEP_ALIVE_S)
            conn.subscribe(listOf(session.propertyTopic(sn), session.getReplyTopic(sn)))
        }
        onConnected()
        _state.update { it.copy(problem = null) }
        val reader = async(Dispatchers.IO) {
            conn.readLoop { msg ->
                val values = runCatching { EcoFlowPayload.decode(msg.payload) }.getOrNull().orEmpty()
                if (values.isNotEmpty()) onValues(values)
            }
        }
        // Знімок одразу, далі раз на [PROBE_MS]: і дані, і перевірка, чи станція ще відповідає.
        launch(Dispatchers.IO) {
            while (true) {
                val asked = System.currentTimeMillis()
                runCatching { conn.publish(session.getTopic(sn), Delta3Codec.buildGetAllRequest()) }
                delay(PROBE_WAIT_MS)
                if (lastDataMs < asked) onSilent()
                delay(PING_MS)
                runCatching { conn.ping() }
                delay(PROBE_MS - PROBE_WAIT_MS - PING_MS)
            }
        }
        try {
            reader.await()
        } finally {
            withContext(Dispatchers.IO + kotlinx.coroutines.NonCancellable) { conn.close() }
        }
        throw IOException("MQTT closed")
    }

    @Synchronized
    private fun onValues(values: Map<String, Any?>) {
        val now = System.currentTimeMillis()
        lastDataMs = now
        val prev = _state.value
        val fresh = QuotaMapper.map(values, now).fillFrom(prev.snapshot)
        if (!fresh.hasAnyData) return
        val (nextDetector, events) = EventDetector.process(detector, fresh)
        detector = nextDetector
        val (link, linkEvent) = LinkDetector.process(prev.link, LinkCheck.Reached(now, fresh.socPercent))
        val kind = linkEvent?.let { StationNotice.Kind.BackOnline } ?: events.firstNotNullOfOrNull(::noticeKind)
        _state.value = prev.copy(
            snapshot = fresh,
            link = link,
            notice = kind?.let { StationNotice(++noticeSeq, it) } ?: prev.notice,
            problem = null,
        )
    }

    @Synchronized
    private fun onSilent() {
        val prev = _state.value
        val (link, event) = LinkDetector.process(prev.link, LinkCheck.Silent(System.currentTimeMillis()))
        _state.value = prev.copy(
            link = link,
            notice = if (event is LinkEvent.Unreachable) StationNotice(++noticeSeq, StationNotice.Kind.Unreachable) else prev.notice,
        )
    }

    private fun noticeKind(e: StationEvent): StationNotice.Kind? = when (e) {
        is StationEvent.BatteryLow -> StationNotice.Kind.BatteryLow
        is StationEvent.BatteryFull -> StationNotice.Kind.BatteryFull
        StationEvent.GridLost -> StationNotice.Kind.GridLost
        is StationEvent.GridRestored -> StationNotice.Kind.GridRestored
        // Почалась зарядка чи підключили пристрій — на телевізорі це шум.
        is StationEvent.ChargingStarted, is StationEvent.PortConnected -> null
    }

    private companion object {
        const val TAG = "TvShotEcoFlow"
        const val KEEP_ALIVE_S = 60
        const val PROBE_MS = 120_000L
        const val PROBE_WAIT_MS = 20_000L
        const val PING_MS = 40_000L
        const val MIN_BACKOFF_MS = 5_000L
        const val MAX_BACKOFF_MS = 120_000L
        const val AUTH_RETRY_MS = 30 * 60_000L
    }
}
