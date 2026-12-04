package com.tvshot.launcher.feature.cast

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.home.ScreenHeader
import com.tvshot.launcher.feature.home.ShellIcons
import com.tvshot.launcher.core.design.requestInitialFocus

/** Один спосіб трансляції: картка з трьома кроками (макет Cast). */
@Immutable
class CastPlatform(
    val title: String,
    val protocol: String,
    val icon: ImageVector,
    val steps: List<String>,
)

@Immutable
class CastUiState(
    /** Назва приставки в мережі: її користувач шукає на телефоні чи ПК. */
    val deviceName: String,
    val platforms: List<CastPlatform>,
    /** `true`: чекаємо підключення; `false`: сеанс трансляції триває. */
    val waiting: Boolean = true,
    val footnote: String = "Телефон і приставка мають бути в одній домашній мережі.",
)

/**
 * Екран-інструкція «Трансляція» (LN-11.2, макет Cast). Три картки показано одразу, як у макеті:
 * D-pad-перемикання між ними не потрібне, бо вміст статичний. Фокусних елементів два: «Назад» і
 * «Відкрити AirScreen» (стартовий фокус). QR-коду в макеті немає, тому заглушки немає.
 * Back закриває екран ([onBack]).
 */
@Composable
fun CastScreen(
    state: CastUiState,
    onBack: () -> Unit,
    onOpenAirScreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    val start = remember { FocusRequester() }
    LaunchedEffect(Unit) { start.requestInitialFocus() }
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        ScreenHeader(title = "Трансляція", onBack = onBack) {
            StatusPill(if (state.waiting) "Чекаю на підключення" else "Транслюється")
        }
        DeviceBanner(state.deviceName, onOpenAirScreen, start)
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), modifier = Modifier.fillMaxWidth()) {
            state.platforms.forEach { PlatformCard(it, Modifier.weight(1f)) }
        }
        TvText(state.footnote, style = t.body.copy(fontSize = 18.sp), color = c.textMuted)
    }
}

@Composable
private fun StatusPill(text: String) {
    val c = TvShotTheme.colors
    Row(
        modifier = Modifier
            .height(52.dp)
            .background(c.surfaceMuted, RoundedCornerShape(PillRadius))
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(12.dp).background(c.mid, CircleShape))
        TvText(text, style = TvShotTheme.typography.body.copy(fontSize = 18.sp), maxLines = 1)
    }
}

@Composable
private fun DeviceBanner(deviceName: String, onOpenAirScreen: () -> Unit, requester: FocusRequester) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.strong, RoundedCornerShape(30.dp))
            .padding(horizontal = 40.dp, vertical = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.weight(1f)) {
            TvText("Назва приставки в мережі", style = t.label, color = c.onStrongMuted, uppercase = true)
            TvText(
                deviceName,
                style = t.titleL.copy(fontSize = 56.sp, lineHeight = 64.sp),
                color = c.onStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // Інвертована кнопка: фон onStrong, текст strong (видно в обох темах).
        TvFocusSurface(
            onClick = onOpenAirScreen,
            contentDescription = "Відкрити AirScreen",
            modifier = Modifier.height(68.dp),
            radius = PillRadius,
            restColor = c.onStrong,
            restBorder = null,
            focusedColor = c.onStrong,
            shadowElevation = 0.dp,
            focusRequester = requester,
            contentAlignment = Alignment.Center,
        ) { _ ->
            Row(
                modifier = Modifier.padding(horizontal = 30.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TvIcon(TvIcons.Cast, c.strong, size = 26.dp)
                TvText("Відкрити AirScreen", style = t.title.copy(fontSize = 21.sp), color = c.strong, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlatformCard(platform: CastPlatform, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = modifier
            .background(c.surface, shape)
            .border(TvShotTheme.spacing.divider, c.outline, shape)
            .padding(30.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier.size(56.dp).background(c.surfaceMuted, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) { TvIcon(platform.icon, c.text, size = 28.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                TvText(platform.title, style = t.titleL.copy(fontSize = 26.sp, lineHeight = 32.sp), maxLines = 1)
                TvText(platform.protocol, style = t.meta, color = c.textMuted, maxLines = 1)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            platform.steps.forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(34.dp).background(c.surfaceMuted, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { TvText("${i + 1}", style = t.meta.copy(fontWeight = FontWeight.SemiBold)) }
                    TvText(
                        step,
                        modifier = Modifier.weight(1f).padding(top = 3.dp),
                        style = t.body.copy(fontSize = 19.sp, lineHeight = 28.sp),
                    )
                }
            }
        }
    }
}

/** Зразок даних із макета для превʼю й тестових екранів. */
fun fakeCastState(deviceName: String = "MXQ Pro · вітальня"): CastUiState {
    val pick = "Оберіть «$deviceName»"
    return CastUiState(
        deviceName = deviceName,
        platforms = listOf(
            CastPlatform(
                "iPhone / iPad", "AirPlay", ShellIcons.Smartphone,
                listOf("Відкрийте Пункт керування", "Натисніть «Повтор екрана»", pick),
            ),
            CastPlatform(
                "Android", "Cast · Miracast", ShellIcons.Smartphone,
                listOf("Відкрийте шторку швидких налаштувань", "Натисніть «Трансляція» або Smart View", pick),
            ),
            CastPlatform(
                "Ноутбук", "Windows · Chrome", TvIcons.Laptop,
                listOf("Windows: натисніть Win + K", "Chrome: меню ⋮ → «Транслювати»", pick),
            ),
        ),
    )
}

@Preview(name = "Cast light", widthDp = 1920, heightDp = 1080)
@Composable
private fun CastLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { CastScreen(fakeCastState(), {}, {}) }
}

@Preview(name = "Cast dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun CastDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { CastScreen(fakeCastState(), {}, {}) }
}
