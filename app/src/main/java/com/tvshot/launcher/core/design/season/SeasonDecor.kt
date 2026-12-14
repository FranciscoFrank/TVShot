package com.tvshot.launcher.core.design.season

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.tvshot.launcher.core.design.SeasonColors
import com.tvshot.launcher.core.system.Season

/*
 * Як додати сезон (LN-29)
 *
 * 1. Додай значення в `Season` і правило дат у `seasonFor` (`core/system/Season.kt`), тест у `SeasonTest`.
 * 2. Додай групу барв сезону в `SeasonColors` (`core/design/Color.kt`) для світлої й темної тем.
 * 3. Створи `<Сезон>Decor.kt` (і за потреби `<Сезон>Shapes.kt`) у цьому пакеті: об'єкт, що
 *    реалізує [SeasonDecor]. Він залежить лише від цього контракту, своєї групи барв і власних
 *    фігур, не рахує розкладку сам (місця беруться з [DecorZones]) і не чіпає файлів інших сезонів.
 * 4. Додай один рядок у [SeasonDecors.of]. Більше ніде сезони не перелічуються.
 *
 * Правила: лише статичний малюнок (без анімацій), лише в порожніх зонах [DecorZones], лише
 * кольори з токенів, прості фігури (Mali-450). Джерела малюнків запиши в `docs/ASSETS.md`.
 */

/**
 * Порожні зони головного екрана в координатах макета 1920×1080 (px макета). Сезон не вираховує
 * розкладку сам: смуги безпечної зони (56 зверху й знизу, 72 з боків) не містять плиток чи тексту,
 * а якорі стоять над годинником і погодою верхньої панелі (її вміст починається з y = 56).
 */
class DecorZones(
    val width: Float = 1920f,
    val height: Float = 1080f,
    val safeVertical: Float = 56f,
    val safeSide: Float = 72f,
    /** Точка в верхній смузі над лівою половиною годинника (кажанчик). */
    val nearClock: Offset = Offset(820f, 28f),
    /** Точка в верхній смузі над віджетом погоди (сонечко). */
    val nearWeather: Offset = Offset(1210f, 28f),
) {
    /** Верхня смуга на всю ширину. */
    val top = Rect(0f, 0f, width, safeVertical)

    /** Нижня смуга на всю ширину. */
    val bottom = Rect(0f, height - safeVertical, width, height)

    /** Ліва смуга між верхньою й нижньою. */
    val left = Rect(0f, safeVertical, safeSide, height - safeVertical)

    /** Права смуга між верхньою й нижньою. */
    val right = Rect(width - safeSide, safeVertical, width, height - safeVertical)

    /** Кути: квадрати safeSide × safeVertical на перетині смуг (там нічого немає). */
    val cornerTopLeft = Rect(0f, 0f, safeSide, safeVertical)
    val cornerTopRight = Rect(width - safeSide, 0f, width, safeVertical)
    val cornerBottomLeft = Rect(0f, height - safeVertical, safeSide, height)
    val cornerBottomRight = Rect(width - safeSide, height - safeVertical, width, height)

    /**
     * Приблизна смуга великих плиток рядка «Головне» (звичайний розмір). Лише довідка: прикрашати
     * самі плитки треба через [SeasonDecor.drawTileTop], а не малювати поверх цієї смуги.
     */
    val bigTileRow = Rect(safeSide, 228f, width - safeSide, 528f)
}

/**
 * Приймач шарів фону. Кожна фігура растеризується один раз у власний маленький бітмап за своїми
 * межами (так само, як візерунок фону), а кадр лише малює текстури.
 */
interface DecorLayers {
    /** Коефіцієнт макет → пікселі канви: блок малює в пікселях канви, координати множить на нього. */
    val scale: Float

    /** Додає шар за межами прямокутника макета; [block] малює в координатах канви. */
    fun layer(left: Float, top: Float, right: Float, bottom: Float, block: DrawScope.() -> Unit)
}

/** Оформлення одного сезону. */
interface SeasonDecor {
    val season: Season

    /** Малює фон у порожніх [zones] через [layers]; викликається під час побудови кешу. */
    fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors)

    /** `true`, якщо сезон малює щось на верхньому краї великих плиток ([drawTileTop]). */
    val drawsTileTop: Boolean get() = false

    /**
     * Прикраса верхнього краю великої плитки (напр. «шапка» снігу). `DrawScope` має розмір плитки,
     * малюється поверх її вмісту всередині шару плитки (масштабується разом із фокусом). [corner] —
     * радіус кутів у пікселях: тримай малюнок усередині форми плитки (між прямими ділянками краю),
     * поза кільцем фокуса й без змін розкладки. За замовчуванням нічого.
     */
    fun DrawScope.drawTileTop(colors: SeasonColors, corner: Float) {}
}

/** Реєстр сезонів: єдине місце, де вони перелічені. */
object SeasonDecors {
    /** Оформлення сезону [season]; `null` — без прикрас. */
    fun of(season: Season): SeasonDecor? = when (season) {
        Season.None -> null
        Season.Winter -> WinterDecor
        Season.Halloween -> HalloweenDecor
        Season.Summer -> SummerDecor
    }
}

/** Активне оформлення для плиток (`null` — немає чи вимкнено); надає головний екран. */
val LocalSeasonDecor = staticCompositionLocalOf<SeasonDecor?> { null }
