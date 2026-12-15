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

    /** Приблизна смуга малих плиток «Усі застосунки» (перший ряд). Лише довідка, як [bigTileRow]. */
    val smallTileRow = Rect(safeSide, 600f, width - safeSide, 770f)

    /**
     * Місця, де на фоні є текст чи елементи керування, що не ховають фон під собою: чип мережі,
     * годинник із датою, погода, чипи праворуч, підписи секцій, підказка кнопок, рядок стану
     * «Розширеного» режиму й острівець праворуч (розгорнутий теж). Прикраси можна ставити будь-де на
     * екрані (під плитками вони просто сховаються), окрім цих прямокутників (з відступом [keepOutMargin]).
     */
    val keepOut: List<Rect> = listOf(
        Rect(72f, 72f, 200f, 128f),
        Rect(820f, 56f, 1100f, 150f),
        Rect(1120f, 72f, 1250f, 128f),
        Rect(1400f, 68f, 1850f, 132f),
        Rect(72f, 155f, 170f, 178f),
        Rect(72f, 560f, 245f, 585f),
        Rect(725f, 1025f, 1195f, 1078f),
        Rect(295f, 945f, 1625f, 1025f),
        Rect(1590f, 460f, 1920f, 640f),
    )

    /** Чи вільна точка [p] з радіусом [r] (px макета) від усіх [keepOut] з відступом [keepOutMargin]. */
    fun isFree(p: Offset, r: Float = 0f): Boolean {
        val m = keepOutMargin + r
        return keepOut.none { p.x > it.left - m && p.x < it.right + m && p.y > it.top - m && p.y < it.bottom + m }
    }

    companion object {
        /** Відступ від [keepOut], px макета. */
        const val keepOutMargin = 8f
    }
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

    /**
     * Векторний шар без бітмапа: [block] (координати канви, множ на [scale]) записується в список
     * малювання фону раз на кеш, але GPU (Mali-450) відтворює його на **кожному кадрі** руху фокуса.
     * Лише для кількох дрібних простих фігур (цятки, сніжинки, тонкі лінії, птахи) на всю площу екрана,
     * де бітмап вийшов би завеликим; великі шляхи й десятки кіл — через [layer] (LN-17.5: зимова сцена
     * векторами давала 65–81 % пропущених кадрів). Пам'яті не займає, на відміну від [layer]. Шляхи будуй заздалегідь у [SeasonDecor.paintBackground]
     * (він викликається раз на кеш) і лише малюй їх тут; без `Path()` чи списків усередині [block].
     */
    fun vector(block: DrawScope.() -> Unit)
}

/** Оформлення одного сезону. */
interface SeasonDecor {
    val season: Season

    /** Малює фон у порожніх [zones] через [layers]; викликається під час побудови кешу. */
    fun paintBackground(layers: DecorLayers, zones: DecorZones, colors: SeasonColors)

    /** `true`, якщо сезон малює щось на верхньому краї великих плиток ([drawTileTop]). */
    val drawsTileTop: Boolean get() = false

    /**
     * Прикраса великої плитки (напр. «шапка» снігу вгорі, іній у кутах). Назва історична: `DrawScope`
     * має розмір усієї плитки, тож малювати можна по всій її площі, поверх вмісту, всередині шару
     * плитки (масштабується разом із фокусом). [corner] — радіус кутів у пікселях: обрізай малюнок
     * формою плитки (`clipPath` з `RoundRect` радіусом [corner]), щоб він ішов по заокругленнях, а не
     * обривався перед ними. Поза кільцем фокуса, без змін розкладки, не закривай іконку й підписи.
     * За замовчуванням нічого.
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

/** Фігура для [layerGroups]: межі в px макета й малювання в координатах канви. */
internal class DecorFigure(val bounds: Rect, val draw: DrawScope.() -> Unit)

/**
 * Растеризує [figures], об'єднуючи сусідні в спільні бітмапи ([groupBoxes]): кожен бітмап — окремий
 * виклик малювання на GPU на кожному кадрі, тож 40 дрібних текстур повільніші за кільканадцять
 * більших (LN-17.6). Фігури в групі малюються в порядку списку.
 */
internal fun DecorLayers.layerGroups(figures: List<DecorFigure>, waste: Float = 1.6f) {
    for (group in groupBoxes(figures.map { it.bounds }, waste)) {
        var box = figures[group[0]].bounds
        for (i in group) box = union(box, figures[i].bounds)
        layer(box.left, box.top, box.right, box.bottom) { for (i in group) figures[i].draw(this) }
    }
}

/**
 * Жадібно групує прямокутники: кожен додається до групи, чия спільна рамка росте найменше, якщо площа
 * рамки не перевищує [waste] × суми площ її прямокутників; інакше починає нову групу. Повертає
 * індекси [boxes] у групах (за зростанням).
 */
internal fun groupBoxes(boxes: List<Rect>, waste: Float = 1.6f): List<List<Int>> {
    val groups = ArrayList<MutableList<Int>>()
    val frames = ArrayList<Rect>()
    val filled = ArrayList<Float>()
    for ((i, b) in boxes.withIndex()) {
        var best = -1
        var bestArea = Float.MAX_VALUE
        for (g in groups.indices) {
            val u = union(frames[g], b)
            val area = u.width * u.height
            if (area <= waste * (filled[g] + b.width * b.height) && area < bestArea) {
                best = g
                bestArea = area
            }
        }
        if (best < 0) {
            groups += mutableListOf(i)
            frames += b
            filled += b.width * b.height
        } else {
            groups[best] += i
            frames[best] = union(frames[best], b)
            filled[best] = filled[best] + b.width * b.height
        }
    }
    return groups
}

private fun union(a: Rect, b: Rect) =
    Rect(minOf(a.left, b.left), minOf(a.top, b.top), maxOf(a.right, b.right), maxOf(a.bottom, b.bottom))
