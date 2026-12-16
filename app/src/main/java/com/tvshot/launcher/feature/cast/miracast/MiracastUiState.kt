package com.tvshot.launcher.feature.cast.miracast

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.i18n.UiText

/** Чи питати дозволу в незнайомого пристрою (макет Miracast: «Підтвердження»). */
enum class MiracastConfirm { Ask, Never }

/** Куди повернутися після трансляції: на екран Miracast чи на головний. */
enum class MiracastAfter { Here, Home }

/** Довірений пристрій: підключається без запиту. [address] — MAC Wi-Fi Direct, ключ. */
@Immutable
data class TrustedDevice(val address: String, val name: String)

/** Збережені налаштування власного приймача (окремий DataStore процесу `:miracast`). */
@Immutable
data class MiracastPrefs(
    val confirm: MiracastConfirm = MiracastConfirm.Ask,
    val trusted: List<TrustedDevice> = emptyList(),
    val after: MiracastAfter = MiracastAfter.Here,
    val keepScreenOn: Boolean = true,
    /** Чи приймати трансляцію (LN-11.11): типово вимкнено, Wi-Fi Direct не чіпаємо, поки не ввімкнуть. */
    val receive: Boolean = false,
)

/** Стан приймача для пігулки на екрані очікування. */
enum class MiracastReadiness {
    /** Прийом вимкнено перемикачем (LN-11.11): приставку не видно. */
    Off,

    /** Wi-Fi Direct піднімається (перші ~1–2 с). */
    Starting,

    /** Приставку видно телефонам. */
    Ready,

    /** Wi-Fi вимкнено: без нього немає Wi-Fi Direct (LN-11.5). */
    WifiOff,

    /** Прошивка не дає власного приймача (немає `libwfd_jni.so` чи дозволів). */
    Unsupported,
}

/**
 * Екран очікування (LN-11.7, макет `Miracast`). [deviceName] — назва Wi-Fi Direct, під якою
 * приставку бачать телефони; [network] — підпис другої пігулки в заголовку («Ethernet · онлайн»).
 */
@Immutable
data class MiracastWaitingState(
    val readiness: MiracastReadiness,
    val deviceName: String,
    val network: UiText,
    val prefs: MiracastPrefs,
    /** Чи встановлено AirScreen: тоді в картці iPhone є кнопка «Відкрити AirScreen». */
    val airScreenInstalled: Boolean,
    /** Остання подія приймача («Зв'язок завершено…»), показується під статистикою; `null` — нічого. */
    val note: UiText? = null,
)

/** Дії екрана очікування. */
@Immutable
class MiracastWaitingActions(
    val onBack: () -> Unit,
    /** Нова назва вже перевірена [MiracastNames.validate]. */
    val onRename: (String) -> Unit,
    val onToggleConfirm: () -> Unit,
    val onRemoveTrusted: (TrustedDevice) -> Unit,
    val onToggleAfter: () -> Unit,
    val onToggleKeepScreenOn: () -> Unit,
    val onEnableWifi: () -> Unit,
    val onToggleReceive: () -> Unit,
    val onOpenAirScreen: () -> Unit,
)

/** Перевірка назви Wi-Fi Direct: WPS дозволяє до 32 байтів UTF-8 (кирилиця — 2 байти на літеру). */
object MiracastNames {
    const val MAX_BYTES = 32

    sealed interface Result {
        data class Ok(val name: String) : Result
        data object Empty : Result
        data object TooLong : Result
    }

    fun validate(raw: String): Result {
        val name = raw.trim().replace(Regex("\\s+"), " ")
        return when {
            name.isEmpty() -> Result.Empty
            name.toByteArray(Charsets.UTF_8).size > MAX_BYTES -> Result.TooLong
            else -> Result.Ok(name)
        }
    }

    /** Скільки байтів лишилось (для підказки «ще N»): може бути від'ємним. */
    fun bytesLeft(raw: String): Int = MAX_BYTES - raw.trim().toByteArray(Charsets.UTF_8).size
}
