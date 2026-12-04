package com.tvshot.launcher.core.data.lock

import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Результат перевірки PIN. */
sealed interface PinCheck {
    data object Ok : PinCheck
    data class Wrong(val attemptsLeft: Int) : PinCheck
    data class Locked(val remainingMs: Long) : PinCheck
    /** PIN не встановлено: вхід без перевірки. */
    data object NotSet : PinCheck
}

/**
 * PIN у DataStore: сіль + хеш + ітерації (Base64). Лічильник помилок і блокування живуть у
 * пам'яті: перезапуск процесу скидає їх (на DataStore їх класти не варто: час `elapsedRealtime`
 * не переживає перезавантаження). Усі важкі операції виконуються на `Dispatchers.Default`.
 */
class PinStore(
    private val dataStore: DataStore<Preferences>,
    private val throttle: PinThrottle,
    private val maxAttempts: Int = 5,
) {
    private val saltKey = stringPreferencesKey("pin_salt")
    private val hashKey = stringPreferencesKey("pin_hash")
    private val iterKey = intPreferencesKey("pin_iterations")

    private var throttleState = ThrottleState()

    val isSet: Flow<Boolean> = dataStore.data.map { it[hashKey] != null }

    suspend fun set(pin: String) {
        val record = withContext(Dispatchers.Default) { PinHasher.hash(pin) }
        dataStore.edit {
            it[saltKey] = record.salt.b64()
            it[hashKey] = record.hash.b64()
            it[iterKey] = record.iterations
        }
        throttleState = throttle.onSuccess()
    }

    suspend fun clear() {
        dataStore.edit {
            it.remove(saltKey)
            it.remove(hashKey)
            it.remove(iterKey)
        }
        throttleState = throttle.onSuccess()
    }

    suspend fun verify(pin: String): PinCheck {
        val prefs = dataStore.data.first()
        val record = decode(prefs[saltKey], prefs[hashKey], prefs[iterKey]) ?: return PinCheck.NotSet
        if (throttle.isLocked(throttleState)) return PinCheck.Locked(throttle.remainingMs(throttleState))
        val ok = withContext(Dispatchers.Default) { PinHasher.verify(pin, record) }
        if (ok) {
            throttleState = throttle.onSuccess()
            return PinCheck.Ok
        }
        throttleState = throttle.onFailure(throttleState)
        return if (throttle.isLocked(throttleState)) PinCheck.Locked(throttle.remainingMs(throttleState))
        else PinCheck.Wrong(maxAttempts - throttleState.failures)
    }

    internal companion object {
        fun decode(salt: String?, hash: String?, iterations: Int?): PinRecord? {
            if (salt == null || hash == null || iterations == null || iterations <= 0) return null
            return try {
                PinRecord(Base64.decode(salt, Base64.NO_WRAP), Base64.decode(hash, Base64.NO_WRAP), iterations)
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }

    private fun ByteArray.b64(): String = Base64.encodeToString(this, Base64.NO_WRAP)
}
