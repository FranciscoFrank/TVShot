package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.pins.BuiltinId
import com.tvshot.launcher.core.data.pins.PinRef
import com.tvshot.launcher.core.system.ClockText
import com.tvshot.launcher.core.system.NetworkKind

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
    /** Усі застосунки для сітки (закріплені теж). */
    val apps: List<AppEntry> = emptyList(),
    val loaded: Boolean = false,
    /** `true`, коли закріплені вже прочитано з DataStore (і за потреби створено набір за замовчуванням). */
    val pinsReady: Boolean = false,
)

@Immutable
data class TopBarState(
    val network: NetworkKind = NetworkKind.None,
    /** `null` = накопичувача немає, чип USB прихований. */
    val usb: UsbChipState? = null,
    val clock: ClockText = ClockText("--:--", ""),
)

@Immutable
data class UsbChipState(val sizeLabel: String?)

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
