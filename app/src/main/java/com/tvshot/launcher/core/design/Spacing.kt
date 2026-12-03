package com.tvshot.launcher.core.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Відступи, безпечна зона й розміри (CLAUDE.md §4). */
@Immutable
class TvShotSpacing(
    // Шкала відступів.
    val xs: Dp = 4.dp,
    val s: Dp = 8.dp,
    val m: Dp = 14.dp,
    val l: Dp = 18.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 40.dp,
    /** Безпечна зона зверху й знизу. */
    val safeVertical: Dp = 56.dp,
    /** Безпечна зона з боків. */
    val safeHorizontal: Dp = 72.dp,
    /** Відстань «назва + підпис» на великих плитках. */
    val stackGapLarge: Dp = 14.dp,
    /** Відстань «назва + підпис» в інших місцях. */
    val stackGap: Dp = 10.dp,
    /** Товщина роздільників (колір `outline`). */
    val divider: Dp = 2.dp,
)

/** Константи стану фокуса (CLAUDE.md §4, §5); споживає LN-1.5. */
object Focus {
    val ringWidth: Dp = 3.dp
    val ringGap: Dp = 6.dp
    const val TILE_SCALE: Float = 1.06f
    const val MEDIA_CARD_SCALE: Float = 1.05f
    const val ANIMATION_MILLIS: Int = 150
}
