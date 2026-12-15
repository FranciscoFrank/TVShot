package com.tvshot.launcher.core.design.season

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.tvshot.launcher.core.design.SeasonColors

/**
 * Растрові копії прикрас великих плиток ([SeasonDecor.drawTileTop], LN-17.5).
 *
 * Плитка перемальовується на кожному кадрі анімації фокуса (кільце читає прогрес), і разом із нею
 * виконувалися `clipPath` і з пів десятка шляхів прикраси: на Mali-450 це пропущені кадри. Тепер
 * прикраса малюється один раз у бітмап розміру плитки, а кадр лише кладе текстуру. Плитки одного
 * розміру ділять один бітмап; кеш тримає кілька останніх розмірів (звичайні, компактні, тема).
 * Лише головний потік (виклик із фази малювання Compose).
 */
object TileDecorCache {
    private const val MAX_ENTRIES = 4

    private data class Key(
        val decor: SeasonDecor,
        val colors: SeasonColors,
        val width: Int,
        val height: Int,
        val corner: Float,
    )

    private val entries = object : LinkedHashMap<Key, ImageBitmap>(MAX_ENTRIES + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Key, ImageBitmap>?) = size > MAX_ENTRIES
    }

    /** Бітмап прикраси [decor] для плитки [size] з радіусом кутів [corner] (пікселі); `null`, якщо плитка порожня. */
    fun get(
        decor: SeasonDecor,
        colors: SeasonColors,
        size: Size,
        corner: Float,
        density: Density,
        layoutDirection: LayoutDirection,
    ): ImageBitmap? {
        val w = size.width.toInt()
        val h = size.height.toInt()
        if (w <= 0 || h <= 0) return null
        val key = Key(decor, colors, w, h, corner)
        return entries.getOrPut(key) {
            val bitmap = ImageBitmap(w, h)
            CanvasDrawScope().draw(density, layoutDirection, Canvas(bitmap), Size(w.toFloat(), h.toFloat())) {
                with(decor) { drawTileTop(colors, corner) }
            }
            bitmap
        }
    }
}
