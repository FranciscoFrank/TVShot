package com.tvshot.launcher.feature.home

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/**
 * Шар сповіщень поверх головного (макет Notify). Банер «Немає інтернету» зверху по центру
 * (не фокусується); тост флешки внизу праворуч (дієвий, бере фокус). Розкладка за макетом:
 * банер 880 dp завширшки, на 160 dp від верху; тост 620 dp, відступ 72 dp справа й 168 dp знизу.
 *
 * Рішення щодо фокуса: банер лише інформує, дію «Мережа ↗» користувач виконує через чип мережі
 * у верхній панелі (↑ з першого ряду). Тост має дві кнопки з макета, тому на появі забирає фокус
 * на «Відкрити Медіа», тримає його в собі (D-pad не виходить на плитки), Back = «Пізніше».
 * Повернення фокуса на попередній елемент, закриття за таймаутом і зняття банера робить
 * власник стану, так само як [ActionMenu] у [HomeScreen].
 */
@Composable
fun NoticeLayer(
    banner: Notice?,
    toast: Notice?,
    onOpenMedia: () -> Unit,
    onLater: () -> Unit,
    onToastExpired: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize()) {
        if (banner != null) {
            NoConnectionBanner(
                banner,
                Modifier.align(Alignment.TopCenter).padding(top = 160.dp),
            )
        }
        if (toast != null) {
            UsbFoundToast(
                toast,
                onOpenMedia = onOpenMedia,
                onLater = onLater,
                onExpired = onToastExpired,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 72.dp, bottom = 168.dp),
            )
        }
    }
}

/** Банер «Немає інтернету» (880 dp, значок, заголовок, підказка, «Мережа ↗»). Не фокусується. */
@Composable
fun NoConnectionBanner(notice: Notice, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(24.dp)
    Row(
        modifier = modifier
            .width(880.dp)
            .shadow(16.dp, shape, clip = false)
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(start = 26.dp, top = 18.dp, end = 18.dp, bottom = 18.dp)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "${notice.title}. ${notice.message}"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            Modifier.size(52.dp).background(c.surfaceMuted, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) { TvIcon(TvIcons.WiFiOff, c.text, size = 26.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            TvText(notice.title, style = t.title.copy(fontSize = 21.sp), maxLines = 1)
            TvText(notice.message, style = t.body.copy(fontSize = 17.sp, lineHeight = 24.sp), color = c.textMuted)
        }
        // Підказка-вказівник на чип мережі; сама не інтерактивна, тому не фокусується.
        Row(
            modifier = Modifier
                .height(52.dp)
                .border(2.dp, c.soft, RoundedCornerShape(16.dp))
                .padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TvText("Мережа", style = t.title.copy(fontSize = 17.sp), maxLines = 1)
            TvIcon(TvIcons.ArrowUpRight, c.text, size = 18.dp)
        }
    }
}

/**
 * Тост «Знайдено флешку» (620 dp): значок, заголовок, підсумок, «Відкрити Медіа» / «Пізніше» і
 * смужка таймаута. Стартовий фокус на «Відкрити Медіа»; фокус тримається в тості; Back = «Пізніше».
 * Смужка рухається лише через `graphicsLayer` (scaleX), таймер веде [rememberNoticeCountdown].
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun UsbFoundToast(
    notice: Notice,
    onOpenMedia: () -> Unit,
    onLater: () -> Unit,
    onExpired: () -> Unit,
    modifier: Modifier = Modifier,
    /** Фіксована частка смужки для превʼю; `null` = реальний відлік. */
    previewFraction: Float? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.tileLarge)
    val first = remember { FocusRequester() }
    val fraction = if (previewFraction != null) ({ previewFraction }) else rememberNoticeCountdown(notice, onExpired)
    LaunchedEffect(notice.id) { first.requestInitialFocus() }
    BackHandler(onBack = onLater)

    Column(
        modifier = modifier
            .width(620.dp)
            .shadow(26.dp, shape, clip = false)
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(28.dp)
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(
                Modifier.size(60.dp).background(c.strong, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) { TvIcon(TvIcons.Usb, c.onStrong, size = 30.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TvText(notice.title, style = t.titleL.copy(fontSize = 28.sp, lineHeight = 36.sp), maxLines = 1)
                TvText(notice.message, style = t.meta.copy(fontSize = 15.sp), color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvFocusSurface(
                onClick = onOpenMedia,
                contentDescription = "Відкрити Медіа",
                modifier = Modifier.weight(1f).height(60.dp),
                radius = Radii.tileSmall - 4.dp,
                scale = 1f,
                restColor = c.strong,
                restBorder = null,
                shadowElevation = 0.dp,
                focusRequester = first,
                contentAlignment = Alignment.Center,
            ) { _ -> TvText("Відкрити Медіа", style = t.title.copy(fontSize = 20.sp), color = c.onStrong, maxLines = 1) }
            TvFocusSurface(
                onClick = onLater,
                contentDescription = "Пізніше",
                modifier = Modifier.height(60.dp),
                radius = Radii.tileSmall - 4.dp,
                scale = 1f,
                restColor = Color.Transparent,
                restBorder = c.outline,
                shadowElevation = 0.dp,
                contentAlignment = Alignment.Center,
            ) { focused ->
                TvText(
                    "Пізніше",
                    modifier = Modifier.padding(horizontal = 28.dp),
                    style = t.body.copy(fontSize = 20.sp),
                    color = if (focused) c.onStrong else c.text,
                    maxLines = 1,
                )
            }
        }
        Box(Modifier.fillMaxWidth().height(4.dp).background(c.outline, RoundedCornerShape(2.dp))) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .graphicsLayer {
                        scaleX = fraction()
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .background(c.soft, RoundedCornerShape(2.dp)),
            )
        }
    }
}

/**
 * Відлік тоста: лінійно 1 → 0 за залишок [Notice.remainingMs], після чого викликає [onExpired].
 * Повертає лямбду, яку читає `graphicsLayer` (без рекомпозиції на кожен кадр). Без таймауту
 * повертає 1.
 */
@Composable
fun rememberNoticeCountdown(notice: Notice, onExpired: () -> Unit): () -> Float {
    val expired by rememberUpdatedState(onExpired)
    val progress = remember(notice.id, notice.shownAtMs) {
        Animatable(notice.fractionLeft(SystemClock.elapsedRealtime()))
    }
    LaunchedEffect(notice.id, notice.shownAtMs) {
        val left = notice.remainingMs(SystemClock.elapsedRealtime()) ?: return@LaunchedEffect
        if (left > 0) progress.animateTo(0f, tween(left.toInt(), easing = LinearEasing))
        expired()
    }
    return { progress.value }
}

@Preview(name = "Notices light", widthDp = 1920, heightDp = 1080)
@Composable
private fun NoticesLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { NoticesPreviewBody() }
}

@Preview(name = "Notices dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun NoticesDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { NoticesPreviewBody() }
}

@Composable
private fun NoticesPreviewBody() {
    Box(Modifier.fillMaxSize().background(TvShotTheme.colors.bg)) {
        NoConnectionBanner(
            fakeNoInternet(),
            Modifier.align(Alignment.TopCenter).padding(top = 160.dp),
        )
        UsbFoundToast(
            fakeUsbFound(), {}, {}, {},
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 72.dp, bottom = 168.dp),
            previewFraction = 0.6f,
        )
    }
}

fun fakeNoInternet() = Notices.noInternet(viaWifi = false, nowMs = 0L)
fun fakeUsbFound() = Notices.usbFound("32 ГБ", videos = 214, tracks = 1380, nowMs = 0L)
