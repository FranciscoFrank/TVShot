package com.tvshot.launcher.feature.lock

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText

enum class LauncherModeUi { Simple, Advanced }

/**
 * Екран «Режим лаунчера» з введенням PIN (Pin.dc.html). [mode] — поточний режим (картка з
 * позначкою «зараз»); [entry] — стан введення, див. [PinEntryLogic].
 */
@Immutable
data class PinUiState(
    val entry: PinEntryState = PinEntryState(),
    val mode: LauncherModeUi = LauncherModeUi.Simple,
    val title: UiText = UiText.res(R.string.lock_pin_title_verify),
    val subtitle: UiText = UiText.res(R.string.lock_pin_sub_enter_advanced),
    /** Помилка поза лічильником спроб (напр. PIN не збігається); показується кольором `error`. */
    val notice: UiText? = null,
    /** `false` для запиту PIN на застосунок (LN-15): без карток режимів, лише клавіатура. */
    val showModes: Boolean = true,
)

/** Дії екрана: цифри з D-pad і з кнопок пульта приходять в одні й ті самі [onDigit]. */
@Immutable
class PinActions(
    val onDigit: (Int) -> Unit,
    val onBackspace: () -> Unit,
    val onConfirm: () -> Unit,
    val onBack: () -> Unit,
) {
    companion object {
        val Noop = PinActions({}, {}, {}, {})
    }
}

fun fakePinState() = PinUiState(entry = PinEntryState(digits = "12"))

fun fakePinErrorState() = PinUiState(
    entry = PinEntryState(wrongPin = true, failedAttempts = 2),
)

fun fakePinLockedState() = PinUiState(
    entry = PinEntryState(phase = PinPhase.LockedOut, failedAttempts = 5, wrongPin = true),
)
