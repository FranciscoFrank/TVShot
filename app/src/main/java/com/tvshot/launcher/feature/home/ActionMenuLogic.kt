package com.tvshot.launcher.feature.home

import androidx.compose.runtime.Immutable

/** Пункти меню дій (LN-2.6), у порядку показу. */
enum class TileAction { Open, Pin, Unpin, Move, Hide, Info, Uninstall }

/** Звідки відкрито меню: рядок «Головне» чи сітка «Усі застосунки». */
enum class TileOrigin { PinnedRow, Grid }

/**
 * Для якої плитки відкрито меню. [tile] для сітки завжди [HomeTile.App]; [focusKey] — ключ плитки,
 * якій після закриття меню повертається фокус.
 */
@Immutable
data class MenuTarget(val origin: TileOrigin, val tile: HomeTile) {
    val focusKey: String
        get() = when (origin) {
            TileOrigin.PinnedRow -> tile.key
            TileOrigin.Grid -> gridKey((tile as HomeTile.App).entry.packageName)
        }
}

internal fun gridKey(packageName: String) = "grid:$packageName"

/**
 * Які пункти показати.
 *  - Відкрити: завжди перший (стартовий фокус меню).
 *  - Закріпити / Відкріпити за станом [isPinned].
 *  - Перемістити: лише з рядка «Головне» і лише коли є з чим міняти місцями ([pinnedCount] > 1).
 *  - Приховати, Про застосунок: лише для застосунків; Видалити: ще й не для системних.
 * Вбудовані плитки (Трансляція, Медіа) отримують тільки Відкрити / Відкріпити / Перемістити.
 */
fun availableActions(
    origin: TileOrigin,
    isBuiltin: Boolean,
    isPinned: Boolean,
    isSystem: Boolean,
    pinnedCount: Int,
    advanced: Boolean = true,
): List<TileAction> = buildList {
    // «Простий» режим (LN-3.2): лише «Про застосунок», вбудовані плитки меню не мають.
    if (!advanced) {
        if (!isBuiltin) add(TileAction.Info)
        return@buildList
    }
    add(TileAction.Open)
    add(if (isPinned) TileAction.Unpin else TileAction.Pin)
    if (origin == TileOrigin.PinnedRow && pinnedCount > 1) add(TileAction.Move)
    if (!isBuiltin) {
        add(TileAction.Hide)
        add(TileAction.Info)
        if (!isSystem) add(TileAction.Uninstall)
    }
}

/** Дії меню для [target] за поточним списком закріплених. */
fun actionsFor(target: MenuTarget, pinned: List<HomeTile>, advanced: Boolean = true): List<TileAction> {
    val tile = target.tile
    return availableActions(
        origin = target.origin,
        isBuiltin = tile is HomeTile.Builtin,
        isPinned = pinned.any { it.key == tile.key },
        isSystem = tile is HomeTile.App && tile.entry.isSystem,
        pinnedCount = pinned.size,
        advanced = advanced,
    )
}
