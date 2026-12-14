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
 *
 * Дерево регіонів ([regionsText], вбудований asset) читається лише при зміні вибору: з нього
 * лишається тільки [AlertArea] (id області, району й громад), саме дерево не тримається.
 */
class AlertsRepository(
    private val fetcher: HttpFetcher,
    private val regionsText: () -> String,
    private val clock: () -> Long,
    private val wallClock: () -> Long = System::currentTimeMillis,
    private val io: CoroutineDispatcher = Dispatchers.IO,
    private val tracker: AlertTracker = AlertTracker(),
) {
    private var bound: AlertSelection? = null
    private var area: AlertArea? = null
    private val _link = MutableStateFlow(AlertsLink.Unknown)
    val link: StateFlow<AlertsLink> = _link.asStateFlow()

    /** Запит у мережу й новий стан для [selection]. Помилки мережі не кидає: `null` у автомат. */
    suspend fun poll(selection: AlertSelection): AlertStatus {
        if (selection != bound) {
            tracker.reset()
            bound = selection
            area = null
        }
        val target = area ?: resolve(selection)?.also { area = it } ?: return tracker.current(clock())
        val obs = try {
            withContext(io) { AirAlertsApi.observe(AirAlertsApi.parseAir(fetcher.get(AirAlertsApi.URL)), target, wallClock()) }
                .also { _link.value = AlertsLink.Ok }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) { // мережа, TLS, хибний JSON
            _link.value = AlertsLink.Failed
            null
        }
        return tracker.update(obs, clock())
    }

    /** Місцевість останнього [poll] (для підпису на острівці); `null`, поки не визначена. */
    fun area(): AlertArea? = area

    fun current(): AlertStatus = tracker.current(clock())

    fun msUntilExpiry(): Long? = tracker.msUntilExpiry(clock())

    /** Тривоги вимкнули: стару тривогу забуваємо. */
    fun forget() {
        tracker.reset()
        bound = null
        area = null
        _link.value = AlertsLink.Unknown
    }

    private suspend fun resolve(selection: AlertSelection): AlertArea? = try {
        withContext(io) { AlertArea.of(AlertRegionTree.parse(regionsText()), selection) }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) { // asset недоступний: мовчимо, як і на збій мережі
        null
    }

    companion object {
        /** Раз на 30 с: у ubilling кеш сирих даних 3 с, ліміт 2 запити/с з хоста (LN-25.16). */
        const val POLL_MILLIS = 30_000L
    }
}
