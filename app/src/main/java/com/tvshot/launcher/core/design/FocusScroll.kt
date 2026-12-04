package com.tvshot.launcher.core.design

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp

/**
 * Скільки прокрутити, щоб елемент [offset]..[offset]+[size] став видимим разом із полем [margin]
 * з обох боків. Якщо елемент уже видимий з полем, прокрутки немає. Якщо елемент із полями
 * більший за контейнер, вирівнюється його початок.
 */
internal fun edgeScrollDistance(offset: Float, size: Float, containerSize: Float, margin: Float): Float {
    val start = offset - margin
    val end = offset + size + margin
    return when {
        start < 0f -> start
        end > containerSize -> if (end - start > containerSize) start else end - containerSize
        else -> 0f
    }
}

/**
 * Мінімальна прокрутка списків до сфокусованого елемента з полем [margin] під кільце й масштаб.
 *
 * На пристроях з `FEATURE_LEANBACK` Compose типово ставить фокус на 30 % висоти списку
 * (`PivotBringIntoViewSpec`). Тоді сітка зсувається навіть до першого ряду, і кільце фокуса
 * обрізається краєм списку. Тут список прокручується лише тоді, коли елемент справді виходить
 * за межі.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EdgeFocusScroll(margin: Dp, content: @Composable () -> Unit) {
    val marginPx = with(LocalDensity.current) { margin.toPx() }
    val spec = remember(marginPx) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float =
                edgeScrollDistance(offset, size, containerSize, marginPx)
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec, content = content)
}
