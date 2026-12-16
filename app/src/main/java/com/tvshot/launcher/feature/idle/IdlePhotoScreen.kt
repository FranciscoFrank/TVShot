package com.tvshot.launcher.feature.idle

import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.ClockText
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText


/**
 * Заставка «Фото» (IdlePhoto.dc.html, LN-12.18): фото на весь екран; унизу ліворуч картка з
 * годинником, праворуч у парі з нею картка «зараз грає» (лише коли щось грає), угорі праворуч
 * чип фото (автор, джерело, «12 / 48»). Усе, крім фото, зсуває [IdlePhotoUiState.shift].
 * [photo] — слот для зображення; за замовчуванням [PhotoPlaceholder].
 */
@Composable
fun IdlePhotoScreen(
    state: IdlePhotoUiState,
    actions: IdleActions,
    modifier: Modifier = Modifier,
    photo: @Composable BoxScope.() -> Unit = { PhotoPlaceholder() },
) {
    val p = rememberIdlePalette()
    val t = TvShotTheme.typography
    // Розміри заставки з фото унікальні для цього екрана (див. IdleScreen): не токени.
    val timeStyle = remember(t) { t.clock.copy(fontSize = 120.sp, lineHeight = 120.sp, letterSpacing = (-3).sp) }
    val dateStyle = remember(t) { t.label.copy(fontSize = 20.sp, lineHeight = 26.sp, letterSpacing = 2.sp) }
    val tempStyle = remember(t) { t.bodyL }

    IdleSurface(actions.onDismiss, stringResource(R.string.idle_photo_description), modifier) {
        photo()
        state.attribution?.let {
            AttributionChip(
                it,
                p,
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = EDGE_V, end = EDGE_H)
                    .burnInShift(state.shift),
            )
        }
        // Обидві картки в одному ряду з висотою вищої: низ і верх збігаються.
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = EDGE_H, end = EDGE_H, bottom = EDGE_V)
                .burnInShift(state.shift)
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.Bottom,
        ) {
            if (state.showClock) Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .background(p.bg, RoundedCornerShape(Radii.circleButton))
                    .padding(horizontal = IdleCardPaddingH, vertical = IdleCardPaddingV),
                verticalArrangement = Arrangement.spacedBy(IdleCardGap, Alignment.Bottom),
            ) {
                ClockText(state.time, style = timeStyle, color = p.primary)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    if (state.date.isNotEmpty()) {
                        TvText(state.date, style = dateStyle, color = p.accent, uppercase = true, maxLines = 1)
                    }
                    if (state.weather != null) {
                        if (state.date.isNotEmpty()) Box(Modifier.width(2.dp).height(22.dp).background(p.separator))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TvIcon(TvIcons.Cloud, p.secondary, size = 26.dp)
                            TvText(state.weather.temperature, style = tempStyle, color = p.secondary, maxLines = 1)
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f).widthIn(min = 40.dp))
            if (state.nowPlaying != null) {
                NowPlayingCard(state.nowPlaying, p, background = p.bg, labelStyle = dateStyle, modifier = Modifier.fillMaxHeight())
            }
        }
    }
}

/** Відступ карток і чипа від країв екрана (у межах безпечної зони навіть зі зсувом проти вигорання). */
private val EDGE_H = 112.dp
private val EDGE_V = 96.dp

/**
 * Заглушка фото: пейзаж із макета (небо, сонце, три шари гір, кущі), барви з токенів теми.
 * Малюється раз за зміни розміру.
 */
@Composable
internal fun BoxScope.PhotoPlaceholder() {
    val c = TvShotTheme.colors
    Spacer(
        Modifier
            .fillMaxSize()
            .drawWithCache {
                val s = size.width / 1920f
                fun poly(vararg pts: Float): Path = Path().apply {
                    moveTo(pts[0] * s, pts[1] * s)
                    var i = 2
                    while (i < pts.size) {
                        lineTo(pts[i] * s, pts[i + 1] * s)
                        i += 2
                    }
                    close()
                }
                val far = poly(0f, 640f, 380f, 340f, 660f, 540f, 1020f, 160f, 1440f, 560f, 1740f, 380f, 1920f, 520f, 1920f, 1080f, 0f, 1080f)
                val mid = poly(0f, 820f, 500f, 620f, 920f, 780f, 1440f, 520f, 1920f, 760f, 1920f, 1080f, 0f, 1080f)
                val near = poly(0f, 960f, 700f, 840f, 1320f, 930f, 1920f, 820f, 1920f, 1080f, 0f, 1080f)
                val bushes = floatArrayOf(240f, 760f, 38f, 330f, 742f, 30f, 1180f, 700f, 42f, 1270f, 690f, 34f, 1500f, 720f, 36f, 1610f, 736f, 28f)
                onDrawBehind {
                    drawRect(c.surfaceMuted)
                    drawCircle(c.surface, 110f * s, Offset(560f * s, 300f * s))
                    drawPath(far, c.soft)
                    drawPath(mid, c.mid)
                    drawPath(near, c.strong)
                    var i = 0
                    while (i < bushes.size) {
                        drawCircle(c.mid, bushes[i + 2] * s, Offset(bushes[i] * s, bushes[i + 1] * s))
                        i += 3
                    }
                }
            },
    )
}

@Preview(name = "IdlePhoto light", widthDp = 1920, heightDp = 1080)
@Composable
private fun IdlePhotoLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { IdlePhotoScreen(fakeIdlePhotoState(), IdleActions.Noop) }
}

@Preview(name = "IdlePhoto dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun IdlePhotoDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { IdlePhotoScreen(fakeIdlePhotoState(), IdleActions.Noop) }
}
