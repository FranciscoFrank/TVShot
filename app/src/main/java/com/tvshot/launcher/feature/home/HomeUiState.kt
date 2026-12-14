package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.data.pins.PinRef
import com.tvshot.launcher.core.system.ClockText
import com.tvshot.launcher.core.system.NetworkState
import com.tvshot.launcher.core.system.cec.Ps3Logic
import com.tvshot.launcher.core.system.cec.Ps3Power

/** Плитка рядка «Головне»: застосунок або вбудована. [key] стабільний для списків і фокуса. */
@Immutable
sealed interface HomeTile {
    val key: String

    @Immutable
    data class App(val entry: AppEntry) : HomeTile {
        override val key: String get() = "app:${entry.packageName}"
    }

    @Immutable
    data class Builtin(val id: BuiltinId) : HomeTile {
        override val key: String get() = "builtin:${id.id}"
    }
}

@Immutable
data class HomeUiState(
    val pinned: List<HomeTile> = emptyList(),
    /** Застосунки для сітки (закріплені теж, приховані ні). */
    val apps: List<AppEntry> = emptyList(),
    /** Встановлені застосунки, приховані користувачем (екран «Приховані застосунки»). */
    val hiddenApps: List<AppEntry> = emptyList(),
    /** Скільки всього застосунків встановлено (з прихованими). */
    val totalApps: Int = 0,
    val loaded: Boolean = false,
    /** `true`, коли закріплені вже прочитано з DataStore (і за потреби створено набір за замовчуванням). */
    val pinsReady: Boolean = false,
    /** Плитка «Продовжити» в кінці рядка «Головне» (LN-10.4); `null` = нічого продовжувати. */
    val continueTile: ContinueTile? = null,
)

/** Останнє недодивлене відео: шлях для плеєра й підпис плитки. Не закріплюється, з'являється сама. */
@Immutable
data class ContinueTile(val path: String, val title: String) {
    val key: String get() = KEY

    companion object {
        const val KEY = "continue"
    }
}

@Immutable
data class TopBarState(
    val network: NetworkState = NetworkState(),
    /** `null` = накопичувача немає, чип USB прихований. */
    val usb: UsbChipState? = null,
    val clock: ClockText = ClockText("--:--", ""),
    /** `null` = CEC недоступний або PS3 не відповідає, індикатор прихований. */
    val ps3: Ps3ChipState? = null,
)

@Immutable
data class UsbChipState(val sizeLabel: String?)

/** Індикатор PS3 у верхній панелі (LN-26.4): [on] — увімкнена, [stateText] — короткий підпис стану. */
@Immutable
data class Ps3ChipState(val on: Boolean, val stateText: String)

/** Закріплені посилання → плитки лише для встановлених застосунків (чужі лишаються у сховищі). */
fun resolveTiles(pins: List<PinRef>, apps: List<AppEntry>): List<HomeTile> {
    val byPackage = apps.associateBy { it.packageName }
    return pins.mapNotNull { pin ->
        when (pin) {
            is PinRef.Builtin -> HomeTile.Builtin(pin.id)
            is PinRef.Package -> byPackage[pin.packageName]?.let { HomeTile.App(it) }
        }
    }
}

/** Посилання для збереження закріпленого. */
fun HomeTile.toRef(): PinRef = when (this) {
    is HomeTile.App -> PinRef.Package(entry.packageName)
    is HomeTile.Builtin -> PinRef.Builtin(id)
}

/** Чип PS3 для верхньої панелі: лише коли CEC [available] і PS3 відповів ([Ps3Logic.indicatorVisible]). */
fun ps3Chip(available: Boolean, power: Ps3Power?): Ps3ChipState? {
    if (!Ps3Logic.indicatorVisible(available, power)) return null
    val text = Ps3Logic.stateText(power) ?: return null
    return Ps3ChipState(on = power == Ps3Power.On, stateText = text)
}
