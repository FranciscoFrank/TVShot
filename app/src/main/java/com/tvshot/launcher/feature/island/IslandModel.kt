package com.tvshot.launcher.feature.island

import androidx.compose.runtime.Immutable
import com.tvshot.launcher.core.i18n.UiText

/** Колірний тон плашки: сигнальний (тривога), акцентний (відбій, у майбутньому заряд) чи спокій (синій). */
enum class IslandTone { Alert, Accent, Calm }

/** Значок плашки; малюнки в [IslandIcons]. */
enum class IslandGlyph { Siren, Check, Battery, Bolt, PlugOff }

/**
 * Один короткий статус на острівці. Джерела (тривоги зараз, EcoFlow і відключення світла пізніше,
 * LN-25.3/25.4) лише віддають список таких елементів: хост про них нічого не знає.
 */
@Immutable
data class IslandItem(
    /** Стабільний ідентифікатор джерела («alert»): один елемент на джерело. */
    val id: String,
    val glyph: IslandGlyph,
    val tone: IslandTone,
    /** Більше = важливіше: у розгорнутому вигляді показується лише найважливіший. */
    val priority: Int,
    /** Підпис під значком у згорнутому вигляді («12′»), `null` = лише значок. */
    val compactLabel: UiText?,
    val title: UiText,
    val subtitle: UiText,
    /** Опис для озвучення (`contentDescription`). */
    val description: UiText,
    /** Нове значення = нова подія: плашка розгортається знову. */
    val expandToken: Int,
    /** Скільки мс плашка лишається розгорнутою після події. */
    val expandMillis: Long,
)

@Immutable
data class IslandUiState(
    val items: List<IslandItem> = emptyList(),
    /** Крапка «спокій», коли елементів немає (сховати можна в налаштуваннях). */
    val showDot: Boolean = false,
    /** Що показати в подробицях у спокої (фокус на острівці, LN-25.6); `null` = лише значок. */
    val calm: IslandItem? = null,
) {
    val visible: Boolean get() = items.isNotEmpty() || showDot

    companion object {
        val Empty = IslandUiState()
    }
}

/** Чиста логіка хоста. */
object IslandLogic {
    /** Найважливіший елемент (за однакового пріоритету перший). */
    fun lead(items: List<IslandItem>): IslandItem? = items.maxByOrNull { it.priority }

    /** Згорнута плашка показує елементи від важливіших до менш важливих. */
    fun collapsedOrder(items: List<IslandItem>): List<IslandItem> = items.sortedByDescending { it.priority }

    /**
     * Усі стани для головного (LN-25.17), у капсулі через роздільник. Зверху завжди місце тривоги:
     * сама тривога (чи відбій) або синя сирена спокою, якщо її не вимкнули. Далі решта джерел від
     * важливіших (станція, пізніше світло).
     */
    fun segments(state: IslandUiState): List<IslandItem> {
        val alert = state.items.firstOrNull { it.id == AlertIsland.ID }
            ?: state.calm?.takeIf { state.showDot }
        val rest = collapsedOrder(state.items.filter { it.id != AlertIsland.ID })
        return listOfNotNull(alert) + rest
    }

    /** Поза головним (заставка, плеєр, LN-25.5/25.17) — лише сама повітряна тривога. */
    fun badgeItems(state: IslandUiState): List<IslandItem> =
        state.items.filter { it.id == AlertIsland.ID && it.tone == IslandTone.Alert }
}

/**
 * Пам'ять розгортань, що переживає вихід з головного екрана: повернувшись, користувач не бачить
 * ту саму подію розгорнутою знову. Лише з головного потоку.
 */
class IslandMemory {
    private val seen = HashMap<String, Int>()

    /** `true`, якщо [item] ще не розгортали з цим [IslandItem.expandToken]; одразу запам'ятовує. */
    fun claimExpansion(item: IslandItem): Boolean {
        if (seen[item.id] == item.expandToken) return false
        seen[item.id] = item.expandToken
        return true
    }
}
