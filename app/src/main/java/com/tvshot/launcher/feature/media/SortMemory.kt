package com.tvshot.launcher.feature.media

import com.tvshot.launcher.core.data.settings.MediaSettings
import com.tvshot.launcher.core.data.settings.MediaSettingsState
import com.tvshot.launcher.core.data.settings.MediaSortDefault

/** Порядок у «Медіа» при відкритті й запам'ятовування останнього вибраного (LN-33.6). */
interface SortMemory {
    /** Порядок для нового входу в «Медіа»; `null` = лишити типовий. */
    suspend fun initial(): SortOrder?

    suspend fun remember(order: SortOrder)

    object None : SortMemory {
        override suspend fun initial(): SortOrder? = null
        override suspend fun remember(order: SortOrder) = Unit
    }
}

/** Чиста логіка: який порядок показати за налаштуваннями. */
internal fun initialSort(state: MediaSettingsState): SortOrder = when (state.sortDefault) {
    MediaSortDefault.ByName -> SortOrder.NameAsc
    MediaSortDefault.Newest -> SortOrder.DateDesc
    MediaSortDefault.RememberLast -> SortOrder.entries.firstOrNull { it.name == state.lastSort } ?: SortOrder.DateDesc
}

internal class SettingsSortMemory(private val settings: MediaSettings) : SortMemory {
    override suspend fun initial(): SortOrder = initialSort(settings.current())

    override suspend fun remember(order: SortOrder) = settings.update { it.copy(lastSort = order.name) }
}
