package com.tvshot.launcher.feature.cast

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.ScreenHeader

/** Один спосіб трансляції: картка з трьома кроками (макет Cast). */
@Immutable
class CastPlatform(
    val title: UiText,
    val protocol: UiText,
    val icon: ImageVector,
    val steps: List<UiText>,
)

@Immutable
class CastUiState(
    val receiver: CastReceiver,
    /** Назва приставки в мережі: її користувач шукає на телефоні чи ПК. */
    val deviceName: String,
    val platforms: List<CastPlatform>,
    val footnote: UiText,
)

/** Підпис у пігулці: який приймач працює (стан сеансу система не повідомляє). */
@StringRes
internal fun CastReceiver.statusLabel(): Int = when (this) {
    CastReceiver.AirScreen -> R.string.cast_status_airscreen
    CastReceiver.Miracast -> R.string.cast_status_miracast
    CastReceiver.None -> R.string.cast_status_none
}

/** Головна кнопка: запустити приймач або відкрити «Медіа», щоб встановити APK приймача. */
@StringRes
internal fun CastReceiver.actionLabel(): Int = when (this) {
    CastReceiver.AirScreen -> R.string.cast_action_open_airscreen
    CastReceiver.Miracast -> R.string.cast_action_enable_miracast
    CastReceiver.None -> R.string.cast_action_open_media
}

/**
 * Екран-інструкція «Трансляція» (LN-11.2, макет Cast). Три картки показано одразу, як у макеті:
 * D-pad-перемикання між ними не потрібне, бо вміст статичний. Фокусних елементів два: «Назад» і
 * кнопка приймача (стартовий фокус: «Відкрити AirScreen», «Увімкнути Miracast» або «Відкрити «Медіа»»). QR-коду в макеті немає, тому заглушки немає.
 * Back закриває екран ([onBack]).
 */
@Composable
fun CastScreen(
    state: CastUiState,
    onBack: () -> Unit,
    onOpenReceiver: () -> Unit,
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
        ScreenHeader(title = stringResource(R.string.cast_screen_title), onBack = onBack) {
            StatusPill(stringResource(state.receiver.statusLabel()))
        }
        DeviceBanner(state.deviceName, stringResource(state.receiver.actionLabel()), onOpenReceiver, start)
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp), modifier = Modifier.fillMaxWidth()) {
            state.platforms.forEach { PlatformCard(it, Modifier.weight(1f)) }
        }
        TvText(state.footnote.asString(), style = t.bodyS, color = c.textMuted)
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
        TvText(text, style = TvShotTheme.typography.bodyS, maxLines = 1)
    }
}

@Composable
private fun DeviceBanner(
    deviceName: String,
    actionLabel: String,
    onAction: () -> Unit,
    requester: FocusRequester,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.strong, RoundedCornerShape(Radii.cardLarge))
            .padding(horizontal = 40.dp, vertical = 34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.weight(1f)) {
            SectionLabel(stringResource(R.string.cast_banner_label), color = c.onStrongMuted)
            TvText(
                deviceName,
                style = t.displayL,
                color = c.onStrong,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // Інвертована кнопка: фон onStrong, текст strong (видно в обох темах).
        TvFocusSurface(
            onClick = onAction,
            contentDescription = actionLabel,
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
                TvText(actionLabel, style = t.titleM, color = c.strong, maxLines = 1)
            }
        }
    }
}

@Composable
private fun PlatformCard(platform: CastPlatform, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.card)
    Column(
        modifier = modifier
            .background(c.surface, shape)
            .border(TvShotTheme.spacing.divider, c.outline, shape)
            .padding(30.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(
                Modifier.size(56.dp).background(c.surfaceMuted, RoundedCornerShape(Radii.plate)),
                contentAlignment = Alignment.Center,
            ) { TvIcon(platform.icon, c.text, size = 28.dp) }
            Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                TvText(platform.title.asString(), style = t.heading, maxLines = 1)
                TvText(platform.protocol.asString(), style = t.meta, color = c.textMuted, maxLines = 1)
            }
        }
        // Один пункт — це примітка («Потрібен AirScreen»), а не крок: без номера.
        if (platform.steps.size == 1) {
            TvText(platform.steps[0].asString(), style = t.bodyM, color = c.textMuted)
            return@Column
        }
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            platform.steps.forEachIndexed { i, step ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.size(34.dp).background(c.surfaceMuted, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { TvText("${i + 1}", style = t.metaStrong) }
                    TvText(
                        step.asString(),
                        modifier = Modifier.weight(1f).padding(top = 3.dp),
                        style = t.bodyM,
                    )
                }
            }
        }
    }
}

/** Зразок даних для превʼю. */
fun fakeCastState(receiver: CastReceiver = CastReceiver.Miracast): CastUiState =
    CastLogic.state(receiver, "MXQ Pro", "SamsungDisplay[Miracast]")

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
