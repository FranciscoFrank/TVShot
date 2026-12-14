package com.tvshot.launcher.core.system.cec

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Стан PS3 для UI: [power] `null` — PS3 не знайдено чи не відповідає (індикатор прихований). */
@Immutable
data class Ps3State(
    val power: Ps3Power? = null,
    val hdmiPort: Int = Ps3Logic.DEFAULT_HDMI_PORT,
)

/**
 * Власник стану PS3 (LN-26.4). Сам нічого не опитує: [refresh] викликає екран, що видимий (`STARTED`),
 * з інтервалом [Ps3Logic.POLL_INTERVAL_MS]. PS3 про зміну живлення не повідомляє, тож стан відомий
 * лише з опитування. Опитування й дії не перетинаються (м'ютекс): одна пара «кадр → дамп» за раз.
 */
class Ps3Monitor(private val client: CecClient) {
    private val _state = MutableStateFlow(Ps3State())
    val state: StateFlow<Ps3State> = _state.asStateFlow()
    private val lock = Mutex()

    /** Чи доступний CEC взагалі (збірка `system` з обома дозволами). */
    val available: Boolean get() = client.available

    /** Шукає PS3 (якщо ще не знайдено) й оновлює стан. Нічого не робить без [available]. */
    suspend fun refresh() {
        if (!available) return
        lock.withLock {
            var addr = client.ps3Address ?: client.findPs3()
            val fallback = addr == null
            if (addr == null) addr = Ps3Logic.FALLBACK_ADDRESS
            val power = client.queryPower(addr)
            if (power == null) {
                _state.update { it.copy(power = null) }
                return
            }
            if (fallback) client.confirmAddress(addr)
            val port = if (_state.value.power == null) client.queryHdmiPort(addr) else null
            _state.update { Ps3State(power, port ?: it.hdmiPort) }
        }
    }

    /**
     * Вмикає чи вимикає PS3 залежно від стану. Повертає виконану дію ([Ps3Power.Standby] — вмикали,
     * [Ps3Power.On] — вимикали) або `null`, якщо дії немає чи кадр не надіслано.
     */
    suspend fun toggle(): Ps3Power? = lock.withLock {
        val power = _state.value.power
        val addr = client.ps3Address ?: Ps3Logic.FALLBACK_ADDRESS
        val frames = Ps3Logic.toggleFrames(power, addr) ?: return null
        for (f in frames) if (!client.send(f)) return null
        power
    }
}
