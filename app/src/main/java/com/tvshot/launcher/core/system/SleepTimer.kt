package com.tvshot.launcher.core.system

import android.annotation.SuppressLint
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.R
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.edit
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.asStateFlow

/** Чиста логіка таймера сну (LN-14.7): усі часи в мілісекундах монотонного годинника. */
object SleepTimerLogic {
    const val MinuteMs = 60_000L

    /** Варіанти з макета DlgPower, хвилини. */
    val Choices: List<Int> = listOf(30, 60, 90)

    /** Extra для `MainActivity`: показати заставку (запасний шлях, коли сон недоступний). */
    const val ExtraShowIdle = "com.tvshot.launcher.SHOW_IDLE"

    fun deadline(now: Long, minutes: Int): Long = now + minutes.coerceAtLeast(1) * MinuteMs

    /** Скільки лишилось до [deadline]; `null`, якщо таймера немає. Не менше нуля. */
    fun remainingMs(deadline: Long?, now: Long): Long? = deadline?.let { (it - now).coerceAtLeast(0L) }

    /** Цілі хвилини з округленням угору: «0:00:30» показується як 1 хв, а не 0. */
    fun wholeMinutes(ms: Long): Long = (ms.coerceAtLeast(0L) + MinuteMs - 1) / MinuteMs

    /** Залишок, округлений до цілої хвилини вгору: саме він іде в [SleepTimer.remaining]. */
    fun displayMs(deadline: Long?, now: Long): Long? =
        remainingMs(deadline, now)?.let { wholeMinutes(it) * MinuteMs }

    /** Через скільки наступне оновлення (мить, коли [wholeMinutes] зменшиться), не менше секунди. */
    fun nextTickDelayMs(remainingMs: Long): Long =
        (remainingMs - (wholeMinutes(remainingMs) - 1) * MinuteMs).coerceAtLeast(1_000L)

    /** «ще 42 хв»; для нуля й менше «менше хвилини». */
    fun label(displayMs: Long): UiText {
        val m = wholeMinutes(displayMs)
        return if (m <= 0L) UiText.res(R.string.core_sleep_less_than_minute) else UiText.res(R.string.core_sleep_minutes_left, m)
    }

    /**
     * Кнопка «Таймер сну» на сторінці радіо (LN-27.7): кожне OK бере наступний варіант з [Choices],
     * більший за залишок, а після найбільшого вимикає таймер (`null`). Без таймера — перший варіант.
     */
    fun cycle(remainingMs: Long?): Int? {
        if (remainingMs == null) return Choices.first()
        val left = wholeMinutes(remainingMs)
        return Choices.firstOrNull { it > left }
    }

    /** Чи прийшов час спрацювати (допуск 1 с на неточність будильника). */
    fun isDue(deadline: Long, now: Long): Boolean = now >= deadline - 1_000L
}

/** Збереження кінця таймера між процесами (будильник може розбудити вже новий процес). */
interface SleepTimerStore {
    fun load(): Long?
    fun save(deadline: Long?)
}

/** Планувальник будильника: один активний на раз. */
interface SleepTimerScheduler {
    fun schedule(atMs: Long)
    fun cancel()
}

/**
 * Таймер сну, спільний для діалогу живлення й радіо. Один активний таймер: [start] замінює
 * попередній, [cancel] вимикає. Відлік іде за монотонним годинником ([now]), а спрацювання
 * доставляє будильник (переживає згортання Activity і навіть смерть процесу). Коли час вийшов,
 * викликається [onFire] (пауза звуку + сон), рівно один раз.
 *
 * [remaining] — залишок у **мілісекундах, округлений угору до цілої хвилини**, `null` = таймера
 * немає. Сам по собі він не тікає: поки UI видимий, його оновлює [trackWhileVisible] раз на хвилину
 * (у фоні жодної роботи). Форматувати через [SleepTimerLogic.label].
 */
class SleepTimer(
    private val now: () -> Long,
    private val store: SleepTimerStore,
    private val scheduler: SleepTimerScheduler,
    private val onFire: () -> Unit,
) {
    private val deadline = MutableStateFlow<Long?>(null)
    private val _remaining = MutableStateFlow<Long?>(null)
    val remaining: StateFlow<Long?> = _remaining.asStateFlow()

    init {
        // Після смерті процесу: відновити, якщо ще не минув; прострочений (пропущений) спрацює в onAlarm.
        deadline.value = store.load()
        _remaining.value = SleepTimerLogic.displayMs(deadline.value, now())
    }

    val isActive: Boolean get() = deadline.value != null

    /** Запускає таймер на [minutes] хвилин (замінює діючий). */
    fun start(minutes: Int) {
        val d = SleepTimerLogic.deadline(now(), minutes)
        store.save(d)
        deadline.value = d
        scheduler.schedule(d)
        refresh()
    }

    /** Вимикає таймер; без нього нічого не робить. */
    fun cancel() {
        scheduler.cancel()
        store.save(null)
        deadline.value = null
        refresh()
    }

    /** Перераховує [remaining]; якщо час уже вийшов (будильник запізнився), спрацьовує. */
    fun refresh() {
        val d = deadline.value
        if (d != null && SleepTimerLogic.isDue(d, now())) {
            fire()
            return
        }
        _remaining.value = SleepTimerLogic.displayMs(d, now())
    }

    /** Виклик з ресивера будильника. Застарілий (вже скасований) будильник ігнорується. */
    fun onAlarm() {
        val d = deadline.value ?: return
        if (SleepTimerLogic.isDue(d, now())) fire()
    }

    private fun fire() {
        scheduler.cancel()
        store.save(null)
        deadline.value = null
        _remaining.value = null
        onFire()
    }

    /** Оновлює [remaining] раз на хвилину, поки корутину не скасують (UI зник). */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun trackWhileVisible() {
        deadline.collectLatest { d ->
            while (true) {
                refresh()
                val left = SleepTimerLogic.remainingMs(d, now()) ?: break
                if (deadline.value == null) break
                delay(SleepTimerLogic.nextTickDelayMs(left))
            }
        }
    }

    companion object {
        /** Реальна збірка: [AlarmManager] + SharedPreferences. [onFire] іде в головному потоці. */
        fun create(context: Context, onFire: () -> Unit): SleepTimer {
            val app = context.applicationContext
            return SleepTimer(
                now = SystemClock::elapsedRealtime,
                store = PrefsSleepTimerStore(app),
                scheduler = AlarmSleepTimerScheduler(app),
                onFire = onFire,
            )
        }
    }
}

/**
 * Кінець таймера в SharedPreferences разом з ідентифікатором завантаження: після перезавантаження
 * `elapsedRealtime` починається з нуля, і старе значення було б хибним.
 */
private class PrefsSleepTimerStore(context: Context) : SleepTimerStore {
    private val prefs = context.getSharedPreferences("sleep_timer", Context.MODE_PRIVATE)

    override fun load(): Long? {
        if (!prefs.contains(KEY_DEADLINE)) return null
        if (prefs.getString(KEY_BOOT, null) != bootId()) return null
        return prefs.getLong(KEY_DEADLINE, 0L)
    }

    override fun save(deadline: Long?) {
        prefs.edit {
            if (deadline == null) remove(KEY_DEADLINE).remove(KEY_BOOT)
            else putLong(KEY_DEADLINE, deadline).putString(KEY_BOOT, bootId())
        }
    }

    private fun bootId(): String =
        runCatching { File("/proc/sys/kernel/random/boot_id").readText().trim() }.getOrDefault("")

    private companion object {
        const val KEY_DEADLINE = "deadline"
        const val KEY_BOOT = "boot"
    }
}

/** `setExactAndAllowWhileIdle` (API 23): спрацьовує навіть у Doze й будить пристрій. */
private class AlarmSleepTimerScheduler(private val context: Context) : SleepTimerScheduler {
    private val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun intent(flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        context, 0, Intent(context, SleepTimerReceiver::class.java), flags,
    )

    // SCHEDULE_EXACT_ALARM існує лише з API 31; на API 23 точні будильники дозволені без нього.
    @SuppressLint("MissingPermission")
    override fun schedule(atMs: Long) {
        val pi = intent(PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, atMs, pi)
    }

    override fun cancel() {
        intent(PendingIntent.FLAG_NO_CREATE)?.let {
            alarms.cancel(it)
            it.cancel()
        }
    }
}

/** Доставляє спрацювання будильника в [SleepTimer] (процес міг бути вбитий і піднятися заново). */
class SleepTimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as com.tvshot.launcher.TvShotApp
        app.graph.sleepTimer.onAlarm()
    }
}
