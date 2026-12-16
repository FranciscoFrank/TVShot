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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.ProgressTrack
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.NetworkState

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
    /** Інформаційний банер про PS3 (LN-26.5): під банером мережі, не фокусується. */
    info: Notice? = null,
) {
    Box(modifier.fillMaxSize()) {
        if (banner != null) {
            NoConnectionBanner(
                banner,
                Modifier.align(Alignment.TopCenter).padding(top = 160.dp),
            )
        }
        if (info != null) {
            NoticeBanner(
                info,
                ShellIcons.Gamepad,
                hint = null,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (banner != null) 280.dp else 160.dp),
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
fun NoConnectionBanner(notice: Notice, modifier: Modifier = Modifier) =
    NoticeBanner(notice, TvIcons.WiFiOff, hint = stringResource(R.string.home_notice_banner_hint), modifier = modifier)

/** Спільна розкладка банера: [hint] — необовʼязкова пілюля-вказівник праворуч (сама не інтерактивна). */
@Composable
fun NoticeBanner(notice: Notice, icon: ImageVector, hint: String?, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.panel)
    val title = notice.title.asString()
    val message = notice.message.asString()
    val a11y = stringResource(R.string.home_notice_a11y, title, message)
    Row(
        modifier = modifier
            .width(880.dp)
            .shadow(16.dp, shape, clip = false)
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(start = 26.dp, top = 18.dp, end = 18.dp, bottom = 18.dp)
            .semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
                contentDescription = a11y
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Box(
            Modifier.size(52.dp).background(c.surfaceMuted, RoundedCornerShape(Radii.plate)),
            contentAlignment = Alignment.Center,
        ) { TvIcon(icon, c.text, size = 26.dp) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            TvText(title, style = t.titleM, maxLines = 1)
            TvText(message, style = t.bodyS, color = c.textMuted)
        }
        // Підказка-вказівник на чип мережі; сама не інтерактивна, тому не фокусується.
        if (hint != null) Row(
            modifier = Modifier
                .height(52.dp)
                .border(2.dp, c.soft, RoundedCornerShape(Radii.plate))
                .padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TvText(hint, style = t.titleS, maxLines = 1)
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
                TvText(notice.title.asString(), style = t.heading, maxLines = 1)
                TvText(notice.message.asString(), style = t.metaS, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvFocusSurface(
                onClick = onOpenMedia,
                contentDescription = stringResource(R.string.home_notice_open_media),
                modifier = Modifier.weight(1f).height(60.dp),
                radius = Radii.tileSmall - 4.dp,
                scale = 1f,
                restColor = c.strong,
                restBorder = null,
                shadowElevation = 0.dp,
                focusRequester = first,
                contentAlignment = Alignment.Center,
            ) { _ -> TvText(stringResource(R.string.home_notice_open_media), style = t.titleM, color = c.onStrong, maxLines = 1) }
            TvFocusSurface(
                onClick = onLater,
                contentDescription = stringResource(R.string.home_notice_later),
                modifier = Modifier.height(60.dp),
                radius = Radii.tileSmall - 4.dp,
                scale = 1f,
                restColor = Color.Transparent,
                restBorder = c.outline,
                shadowElevation = 0.dp,
                contentAlignment = Alignment.Center,
            ) { focused ->
                TvText(
                    stringResource(R.string.home_notice_later),
                    modifier = Modifier.padding(horizontal = 28.dp),
                    style = t.body,
                    color = if (focused) c.onStrong else c.text,
                    maxLines = 1,
                )
            }
        }
        ProgressTrack(fraction = fraction, fillColor = c.soft, height = 4.dp)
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

fun fakeNoInternet() = Notices.noInternet(NetworkState(), nowMs = 0L)
fun fakeUsbFound() = Notices.usbFound("32 GB", videos = 214, tracks = 1380, nowMs = 0L)
