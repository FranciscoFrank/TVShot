package com.tvshot.launcher.core.data.alerts

import com.tvshot.launcher.core.data.weather.HttpFetcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Результат останнього запиту, для тихої примітки в налаштуваннях. */
enum class AlertsLink { Unknown, Ok, Failed }

/**
 * Тривоги для острівця. Сам нічого не опитує: викликач на `Lifecycle.STARTED` раз на
 * [POLL_MILLIS] викликає [poll]. Тримається в [com.tvshot.launcher.core.data.AppGraph], щоб
 * автомат стану [AlertTracker] переживав паузи опитування (повернення на головний не
 * розкриває ту саму тривогу знову).
 */
class AlertsRepository(
    private val fetcher: HttpFetcher,
    private val clock: () -> Long,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val tracker: AlertTracker = AlertTracker(),
) {
    private var bound: String? = null
    private val _link = MutableStateFlow(AlertsLink.Unknown)
    val link: StateFlow<AlertsLink> = _link.asStateFlow()

    /** Запит у мережу й новий стан для [region]. Помилки мережі не кидає: `null` у автомат. */
    suspend fun poll(region: String): AlertStatus {
        if (region != bound) {
            tracker.reset()
            bound = region
        }
        val obs = try {
            withContext(io) { AlertsApi.parse(fetcher.get(AlertsApi.URL), region) }
                .also { _link.value = AlertsLink.Ok }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) { // мережа, TLS, хибний JSON
            _link.value = AlertsLink.Failed
            null
        }
        return tracker.update(obs, clock())
    }

    fun current(): AlertStatus = tracker.current(clock())

    fun msUntilExpiry(): Long? = tracker.msUntilExpiry(clock())

    /** Область вимкнули: стару тривогу забуваємо. */
    fun forget() {
        tracker.reset()
        bound = null
        _link.value = AlertsLink.Unknown
    }

    companion object {
        /** Джерело кешує відповідь 60 с і віддає 429 на частіші запити. */
        const val POLL_MILLIS = 60_000L
    }
}
