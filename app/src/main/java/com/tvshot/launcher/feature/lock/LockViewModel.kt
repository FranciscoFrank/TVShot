package com.tvshot.launcher.feature.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.lock.PinCheck
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.i18n.UiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Стан екрана PIN: послідовність, введення й ознака завершення. */
data class LockUiState(
    val flow: PinFlowState? = null,
    val entry: PinEntryState = PinEntryState(),
    /** `true`, коли потік завершено і екран можна закрити. */
    val finished: Boolean = false,
    /** Пакет, який PIN дозволив відкрити ([PinPurpose.UnlockApp]); запускає той, хто показав екран. */
    val unlockedPackage: String? = null,
)

/**
 * Керує екраном PIN (LN-3.3/3.4). Хешування й перевірка виконуються в [PinStore] поза головним
 * потоком; тут лише послідовність кроків, відлік блокування й перемикання режиму.
 */
class LockViewModel(private val graph: AppGraph) : ViewModel() {
    private val pinStore = graph.pinStore
    private val settings = graph.launcherSettings

    private val _state = MutableStateFlow(LockUiState())
    val state: StateFlow<LockUiState> = _state.asStateFlow()

    private var countdown: Job? = null
    private var pendingPackage: String? = null

    /** Починає потік; викликати перед відкриттям екрана PIN. */
    fun begin(purpose: PinPurpose, note: UiText? = null) {
        countdown?.cancel()
        _state.value = LockUiState()
        viewModelScope.launch {
            val set = pinStore.isSet.first()
            _state.value = LockUiState(flow = PinFlowLogic.initial(purpose, set, note))
        }
    }

    /** PIN для запуску [packageName] (LN-15.1); [note] — чому запуск закрито (розклад). */
    fun beginUnlock(packageName: String, note: UiText? = null) {
        pendingPackage = packageName
        begin(PinPurpose.UnlockApp, note)
    }

    /** Повернення в «Простий» не потребує PIN. */
    fun leaveAdvanced() {
        viewModelScope.launch {
            settings.setUiMode(UiMode.Simple)
            graph.advancedTimeout.onSimpleEntered()
        }
    }

    fun onDigit(digit: Int) = reduce(PinEvent.Digit(digit))
    fun onBackspace() = reduce(PinEvent.Backspace)
    fun onConfirm() = reduce(PinEvent.Confirm)

    private fun reduce(event: PinEvent) {
        val current = _state.value
        val flow = current.flow ?: return
        val t = PinEntryLogic.reduce(current.entry, event, autoSubmit = true)
        _state.update { it.copy(entry = t.state) }
        val digits = t.submit ?: return
        when (val action = PinFlowLogic.onSubmitted(flow, digits)) {
            is PinFlowAction.Next ->
                _state.update { it.copy(flow = action.state, entry = fresh(it.entry)) }
            is PinFlowAction.Verify -> viewModelScope.launch { verify(flow, action.pin) }
            is PinFlowAction.Save -> viewModelScope.launch { save(flow, action.pin) }
        }
    }

    private fun fresh(old: PinEntryState) = PinEntryState(length = old.length, maxAttempts = old.maxAttempts)

    private suspend fun verify(flow: PinFlowState, pin: String) {
        val check = pinStore.verify(pin)
        val entry = PinFlowLogic.applyCheck(_state.value.entry, check)
        if (check is PinCheck.Locked) startCountdown(check.remainingMs)
        if (entry.phase != PinPhase.Accepted) {
            _state.update { it.copy(entry = entry) }
            return
        }
        val next = PinFlowLogic.afterVerified(flow)
        when {
            next != null -> _state.update { it.copy(flow = next, entry = fresh(it.entry)) }
            flow.purpose == PinPurpose.UnlockApp -> {
                graph.unlockGrace.grant()
                _state.update { it.copy(finished = true, unlockedPackage = pendingPackage) }
            }
            else -> finish(enterAdvanced = true)
        }
    }

    private suspend fun save(flow: PinFlowState, pin: String) {
        pinStore.set(pin)
        finish(enterAdvanced = flow.purpose == PinPurpose.EnterAdvanced)
    }

    private suspend fun finish(enterAdvanced: Boolean) {
        if (enterAdvanced) {
            settings.setUiMode(UiMode.Advanced)
            graph.advancedTimeout.onAdvancedEntered()
        }
        _state.update { it.copy(finished = true) }
    }

    private fun startCountdown(remainingMs: Long) {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            var seconds = PinFlowLogic.lockoutSeconds(remainingMs)
            while (seconds > 0) {
                _state.update { it.copy(entry = it.entry.copy(lockoutSeconds = seconds)) }
                delay(1_000)
                seconds--
            }
            _state.update { it.copy(entry = PinEntryLogic.reduce(it.entry, PinEvent.LockoutElapsed).state) }
        }
    }

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { LockViewModel(graph) }
        }
    }
}
