package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.system.NetworkKind
import com.tvshot.launcher.core.system.NetworkState
import com.tvshot.launcher.core.system.storage.StorageVolume
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest

enum class NoticeKind {
    /** Банер «Немає інтернету»: не бере фокус, живе, поки немає мережі. */
    NoInternet,

    /** Тост «Знайдено флешку»: дієвий, бере фокус, зникає за таймаутом. */
    UsbFound,

    /** Інформаційний банер про PS3 (LN-26.5): не бере фокус, зникає за таймаутом. */
    Ps3,
}

/**
 * Сповіщення. [timeoutMs] `null` означає «без таймауту» (банер, який знімає сам власник стану).
 * Час [shownAtMs] і `now` у функціях беруться з одного монотонного годинника
 * (`SystemClock.elapsedRealtime()`), тож ця модель чиста й тестується без Android.
 */
@Immutable
data class Notice(
    val id: String,
    val kind: NoticeKind,
    val title: String,
    val message: String,
    val shownAtMs: Long,
    val timeoutMs: Long? = null,
    /** Дані дії (для тоста флешки: id тому, який відкрити в Медіа). */
    val payload: String? = null,
) {
    /** Скільки лишилося, мс (0 після спливу); `null` без таймауту. */
    fun remainingMs(nowMs: Long): Long? =
        timeoutMs?.let { (it - (nowMs - shownAtMs)).coerceIn(0L, it) }

    /** Частка часу, що лишилася, 1 → 0 (для смужки таймаута); 1 без таймауту. */
    fun fractionLeft(nowMs: Long): Float {
        val total = timeoutMs ?: return 1f
        if (total <= 0L) return 0f
        return (remainingMs(nowMs)!!.toFloat() / total).coerceIn(0f, 1f)
    }

    fun isExpired(nowMs: Long): Boolean = timeoutMs != null && remainingMs(nowMs) == 0L
}

/** Чисті операції над списком активних сповіщень. */
object Notices {
    const val USB_TIMEOUT_MS = 12_000L
    const val ID_NO_INTERNET = "no-internet"
    const val ID_USB = "usb-found"
    const val ID_PS3 = "ps3"
    const val PS3_TIMEOUT_MS = 10_000L

    /** Додає [notice]; сповіщення з тим самим `id` замінюється (таймер стартує заново). */
    fun post(list: List<Notice>, notice: Notice): List<Notice> =
        list.filterNot { it.id == notice.id } + notice

    fun dismiss(list: List<Notice>, id: String): List<Notice> = list.filterNot { it.id == id }

    /** Прибирає ті, чий таймаут сплив. */
    fun prune(list: List<Notice>, nowMs: Long): List<Notice> = list.filterNot { it.isExpired(nowMs) }

    /** Скільки мс до наступного спливу (для `delay`); `null`, якщо таймаутів немає. */
    fun nextExpiryInMs(list: List<Notice>, nowMs: Long): Long? =
        list.mapNotNull { it.remainingMs(nowMs) }.minOrNull()

    /** Скільки мережа має бути без інтернету, перш ніж показати банер (коротким збоям не дзвонимо). */
    const val NO_INTERNET_GRACE_MS = 5_000L

    /** Підказка залежить від того, що в нас є: нічого, кабель чи Wi-Fi без виходу в інтернет. */
    fun noInternetHint(state: NetworkState): String = when (state.kind) {
        NetworkKind.None -> "Перевірте кабель Ethernet або Wi-Fi."
        NetworkKind.Ethernet -> "Кабель підключено, але інтернету немає. Перевірте роутер."
        NetworkKind.WiFi -> "Wi-Fi підключено, але інтернету немає. Перевірте роутер."
        NetworkKind.Other -> "Мережу підключено, але інтернету немає. Перевірте роутер."
    }

    fun noInternet(state: NetworkState, nowMs: Long) = Notice(
        id = ID_NO_INTERNET,
        kind = NoticeKind.NoInternet,
        title = "Немає інтернету",
        message = noInternetHint(state) + " YouTube і Netflix не працюватимуть.",
        shownAtMs = nowMs,
    )

    /** Банер про дію з PS3 (LN-26.5); [message] — готовий текст з [com.tvshot.launcher.core.system.cec.Ps3Logic]. */
    fun ps3(message: String, nowMs: Long) = Notice(
        id = ID_PS3,
        kind = NoticeKind.Ps3,
        title = "PS3",
        message = message,
        shownAtMs = nowMs,
        timeoutMs = PS3_TIMEOUT_MS,
    )

    fun usbFound(sizeText: String, videos: Int, tracks: Int, nowMs: Long, volumeId: String? = null) = Notice(
        id = ID_USB,
        kind = NoticeKind.UsbFound,
        title = "Знайдено флешку",
        message = usbSummary(sizeText, videos, tracks),
        shownAtMs = nowMs,
        timeoutMs = USB_TIMEOUT_MS,
        payload = volumeId,
    )

    /** `USB · 32 ГБ · 214 відео, 1 380 треків`; нульові лічильники пропускаються. */
    fun usbSummary(sizeText: String, videos: Int, tracks: Int): String {
        val parts = buildList {
            add("USB")
            if (sizeText.isNotBlank()) add(sizeText)
            val counts = buildList {
                if (videos > 0) add("${grouped(videos)} відео")
                if (tracks > 0) add("${grouped(tracks)} ${pluralTracks(tracks)}")
            }
            if (counts.isNotEmpty()) add(counts.joinToString(", "))
        }
        return parts.joinToString(" · ")
    }

    /** Українська множина слова «трек» (1 трек, 2 треки, 5 треків, 11 треків, 21 трек). */
    fun pluralTracks(n: Int): String {
        val m100 = n % 100
        val m10 = n % 10
        return when {
            m100 in 11..14 -> "треків"
            m10 == 1 -> "трек"
            m10 in 2..4 -> "треки"
            else -> "треків"
        }
    }

    /** Розряди через нерозривний пробіл: `1 380`. */
    fun grouped(n: Int): String {
        val s = n.toString()
        if (s.length <= 3) return s
        return s.reversed().chunked(3).joinToString(" ").reversed()
    }
}

/**
 * Стан мережі, що лишається без інтернету довше за [graceMs]; `null`, поки інтернет є або ще йде
 * пільговий час. Будь-яка зміна типу мережі чи її стану перезапускає відлік.
 */
@OptIn(ExperimentalCoroutinesApi::class)
fun Flow<NetworkState>.noInternetAfterGrace(graceMs: Long = Notices.NO_INTERNET_GRACE_MS): Flow<NetworkState?> =
    map { it.copy(wifiLevel = null) }
        .distinctUntilChanged()
        .transformLatest { state ->
            if (state.hasInternet) {
                emit(null)
            } else {
                emit(null)
                delay(graceMs)
                emit(state)
            }
        }
        .distinctUntilChanged()

/**
 * Томи, що з'явилися відносно [previousIds]. `null` = перший знімок після початку спостереження:
 * те, що вже було вставлено, нічого не сповіщає (тост лише на нову подію монтування).
 */
fun newlyMounted(previousIds: Set<String>?, current: List<StorageVolume>): List<StorageVolume> =
    if (previousIds == null) emptyList() else current.filter { it.id !in previousIds }
