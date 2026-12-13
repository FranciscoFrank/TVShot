package com.tvshot.launcher.feature.player

import java.util.Locale

/** Чиста логіка показу PDF (LN-32): розмір кадру, крок сторінок, які файли — презентації. */
internal object PdfLogic {

    /** Формати презентацій, які приставка показати не може: їх треба зберегти як PDF. */
    private val presentationExtensions = setOf("pptx", "ppt", "pps", "ppsx", "odp", "key")

    fun isPdf(name: String): Boolean = extensionOf(name) == "pdf"

    fun isPresentation(name: String): Boolean = extensionOf(name) in presentationExtensions

    /**
     * Розмір растра для сторінки [pageW]×[pageH] (пункти PDF), вписаний у [maxW]×[maxH] зі
     * збереженням пропорцій. Не менше 1 px за кожною стороною.
     */
    fun fitSize(pageW: Int, pageH: Int, maxW: Int, maxH: Int): Pair<Int, Int> {
        if (pageW <= 0 || pageH <= 0 || maxW <= 0 || maxH <= 0) return 1 to 1
        val scale = minOf(maxW.toDouble() / pageW, maxH.toDouble() / pageH)
        val w = (pageW * scale).toInt().coerceIn(1, maxW)
        val h = (pageH * scale).toInt().coerceIn(1, maxH)
        return w to h
    }

    /** Сторінка після кроку [delta] з [index]; за межами документа лишається на краю. */
    fun step(index: Int, delta: Int, count: Int): Int =
        if (count <= 0) 0 else (index + delta).coerceIn(0, count - 1)

    /** Підпис «3 / 25». */
    fun pageLabel(index: Int, count: Int): String = "${index + 1} / $count"

    private fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
}
