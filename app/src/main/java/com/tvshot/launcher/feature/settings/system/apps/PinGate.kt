package com.tvshot.launcher.feature.settings.system.apps

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.feature.lock.PinActions
import com.tvshot.launcher.feature.lock.PinEntryLogic
import com.tvshot.launcher.feature.lock.PinEntryState
import com.tvshot.launcher.feature.lock.PinEvent
import com.tvshot.launcher.feature.lock.PinFlowLogic
import com.tvshot.launcher.feature.lock.PinPhase
import com.tvshot.launcher.feature.lock.PinScreen
import com.tvshot.launcher.feature.lock.PinUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Запит PIN поверх сторінки для незворотних дій (LN-23): та сама клавіатура й перевірка, що й у
 * [PinScreen] (`PinStore.verify` з лічильником спроб і блокуванням), але без окремого екрана
 * в стеку. [onGranted] викликається один раз, коли PIN підійшов. Викликати лише якщо PIN
 * встановлено (`pinStore.isSet`), інакше перевірка пройде без введення.
 * Заголовок екрана PIN фіксований («Застосунок під PIN»), змінити його без правки спільного
 * [PinScreen] не можна: пояснення про дію йде в [subtitle].
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun PinGate(
    graph: AppGraph,
    subtitle: String,
    onGranted: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var entry by remember { mutableStateOf(PinEntryState()) }
    val scope = rememberCoroutineScope()
    val granted by rememberUpdatedState(onGranted)
    BackHandler(onBack = onCancel)

    // Відлік блокування після забагатьох помилок.
    LaunchedEffect(entry.phase, entry.lockoutSeconds) {
        if (entry.phase != PinPhase.LockedOut) return@LaunchedEffect
        delay(1_000)
        entry = if (entry.lockoutSeconds <= 1) {
            PinEntryLogic.reduce(entry, PinEvent.LockoutElapsed).state
        } else {
            entry.copy(lockoutSeconds = entry.lockoutSeconds - 1)
        }
    }

    fun reduce(event: PinEvent) {
        val t = PinEntryLogic.reduce(entry, event, autoSubmit = true)
        entry = t.state
        val pin = t.submit ?: return
        scope.launch {
            val next = PinFlowLogic.applyCheck(entry, graph.pinStore.verify(pin))
            entry = next
            if (next.phase == PinPhase.Accepted) granted()
        }
    }

    val actions = remember {
        PinActions(
            onDigit = { reduce(PinEvent.Digit(it)) },
            onBackspace = { reduce(PinEvent.Backspace) },
            onConfirm = { reduce(PinEvent.Confirm) },
            onBack = onCancel,
        )
    }
    Box(
        modifier
            .fillMaxSize()
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup(),
    ) {
        PinScreen(PinUiState(entry = entry, title = UiText.res(R.string.system_apps_pin_title), subtitle = UiText.Raw(subtitle), showModes = false), actions)
    }
}
