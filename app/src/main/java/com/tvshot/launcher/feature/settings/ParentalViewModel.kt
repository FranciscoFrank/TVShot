package com.tvshot.launcher.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.tvshot.launcher.BuildConfig
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.data.lock.ParentalConfig
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Вміст екрана «Батьківський контроль» (LN-15): налаштування й список застосунків. */
data class ParentalContent(
    val enabled: Boolean = false,
    val scheduleEnabled: Boolean = false,
    val schedule: AccessSchedule = AccessSchedule.Default,
    val apps: List<AppLockItem> = emptyList(),
)

class ParentalViewModel(graph: AppGraph) : ViewModel() {
    private val store = graph.parentalStore
    private val pinStore = graph.pinStore

    /** Користувач увімкнув контроль без PIN і створює його; вмикається після повернення з екрана PIN. */
    private var pendingEnable = false

    val content: StateFlow<ParentalContent> = combine(store.config, graph.appRepository.apps) { c, apps ->
        c.toContent(apps)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ParentalContent())

    /** Без PIN спершу створюється він ([needPin] відкриває екран PIN), далі контроль вмикається в [onShown]. */
    fun onEnabled(on: Boolean, needPin: () -> Unit) {
        viewModelScope.launch {
            if (on && !pinStore.isSet.first()) {
                pendingEnable = true
                needPin()
            } else {
                store.setEnabled(on)
            }
        }
    }

    /** Екран показано (і після повернення з PIN): завершує відкладене ввімкнення, якщо PIN створено. */
    fun onShown() {
        if (!pendingEnable) return
        pendingEnable = false
        viewModelScope.launch { if (pinStore.isSet.first()) store.setEnabled(true) }
    }

    fun onToggleApp(packageName: String) {
        viewModelScope.launch {
            val locked = packageName in store.config.first().locked
            store.setLocked(packageName, !locked)
        }
    }

    fun onScheduleEnabled(on: Boolean) {
        viewModelScope.launch { store.setScheduleEnabled(on) }
    }

    fun editSchedule(transform: (AccessSchedule) -> AccessSchedule) {
        viewModelScope.launch {
            val c = store.config.first()
            val s = transform(AccessSchedule(c.dayMask, c.startMinutes, c.endMinutes))
            store.setSchedule(s.dayMask, s.startMinutes, s.endMinutes)
        }
    }

    private fun ParentalConfig.toContent(apps: List<com.tvshot.launcher.core.data.apps.AppEntry>) = ParentalContent(
        enabled = enabled,
        scheduleEnabled = scheduleEnabled,
        schedule = AccessSchedule(dayMask, startMinutes, endMinutes),
        apps = lockItems(apps, locked, excluded = setOf(BuildConfig.APPLICATION_ID)),
    )

    companion object {
        fun factory(graph: AppGraph): ViewModelProvider.Factory = viewModelFactory {
            initializer { ParentalViewModel(graph) }
        }
    }
}
