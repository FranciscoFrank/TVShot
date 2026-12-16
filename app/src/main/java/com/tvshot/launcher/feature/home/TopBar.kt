package com.tvshot.launcher.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.ClockText
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.NetworkKind

/** Як у макеті: погода починається за 130 dp від центру панелі. */
private val WeatherFromCenter = 130.dp

/**
 * Годинник рівно по центру, погода праворуч: з макетного місця ([WeatherFromCenter]), але не
 * ближче ніж `spacing.xl` до правого краю годинника. Із секундами годинник ширший, і без цієї
 * межі чіп погоди наїжджав на нього.
 */
@Composable
private fun ClockWithWeather(
    weather: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
    clock: @Composable () -> Unit,
) {
    val gap = TvShotTheme.spacing.xl
    Layout(
        content = {
            clock()
            weather?.invoke()
        },
        modifier = modifier,
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val clockPlaceable = measurables[0].measure(loose)
        val weatherPlaceable = measurables.getOrNull(1)?.measure(loose)
        layout(constraints.maxWidth, constraints.maxHeight) {
            val centerX = constraints.maxWidth / 2
            val clockX = centerX - clockPlaceable.width / 2
            clockPlaceable.place(clockX, (constraints.maxHeight - clockPlaceable.height) / 2)
            weatherPlaceable?.let {
                val x = maxOf(centerX + WeatherFromCenter.roundToPx(), clockX + clockPlaceable.width + gap.roundToPx())
                it.place(x, (constraints.maxHeight - it.height) / 2)
            }
        }
    }
}

/** Ключі фокуса верхньої панелі. */
internal object TopBarKeys {
    const val NETWORK = "top:network"
    const val USB = "top:usb"
    const val SETTINGS = "top:settings"
}

/**
 * Верхня панель (макет Main): ліворуч мережа, по центру годинник і дата, праворуч USB (лише коли
 * накопичувач підключений) і налаштування. Порядок фокуса: мережа, USB, налаштування. Годинник не
 * фокусується.
 */
@Composable
internal fun TopBar(
    state: TopBarState,
    /** Текст годинника; читається лише в його блоці, щоб тік секунд не чіпав решти екрана (LN-17.5). */
    clock: () -> com.tvshot.launcher.core.system.ClockText,
    networkRequester: FocusRequester,
    settingsRequester: FocusRequester,
    onFocusKey: (String) -> Unit,
    onNetwork: () -> Unit,
    onUsb: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** Віджет погоди праворуч від годинника (LN-6.3); `null` = нічого. */
    weather: (@Composable () -> Unit)? = null,
) {
    val c = TvShotTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .focusRestorer(networkRequester),
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(520.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val chip = remember(state.network) { networkChipSpec(state.network) }
            StatusChip(
                icon = when (chip.icon) {
                    NetworkChipIcon.Ethernet -> TvIcons.Ethernet
                    NetworkChipIcon.WiFi -> TvIcons.wifiAtLevel(chip.wifiLevel)
                    NetworkChipIcon.Off -> TvIcons.WiFiOff
                },
                text = chip.label.asString(),
                secondary = chip.secondary?.asString(),
                filled = state.network.kind != NetworkKind.None && !chip.warn,
                warn = chip.warn,
                onClick = onNetwork,
                contentDescription = chip.description.asString(),
                modifier = Modifier
                    .focusRequester(networkRequester)
                    .onFocusChanged { if (it.hasFocus) onFocusKey(TopBarKeys.NETWORK) },
            )
        }
        ClockWithWeather(weather, Modifier.fillMaxSize()) {
            // Власний шар: щосекундна зміна тексту перезаписує лише його, а не всю панель із фоном.
            Column(
                modifier = Modifier.graphicsLayer {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val text = clock()
                // Порожній рядок = цю частину вимкнено в налаштуваннях годинника.
                if (text.time.isNotEmpty()) ClockText(text.time, style = TvShotTheme.typography.clock)
                if (text.date.isNotEmpty()) {
                    TvText(
                        text.date,
                        style = TvShotTheme.typography.meta,
                        color = c.textMuted,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(520.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.ps3?.let { Ps3Indicator(it) }
            if (state.usb != null) {
                StatusChip(
                    icon = TvIcons.Usb,
                    text = "USB",
                    secondary = state.usb.sizeLabel?.asString(),
                    filled = false,
                    onClick = onUsb,
                    contentDescription = stringResource(R.string.home_top_usb_a11y),
                    modifier = Modifier.onFocusChanged { if (it.hasFocus) onFocusKey(TopBarKeys.USB) },
                )
            }
            IconButton(
                icon = TvIcons.Gear,
                contentDescription = stringResource(R.string.home_top_settings_a11y),
                onClick = onSettings,
                focusRequester = settingsRequester,
                modifier = Modifier.onFocusChanged { if (it.hasFocus) onFocusKey(TopBarKeys.SETTINGS) },
            )
        }
    }
}

internal fun networkLabel(kind: NetworkKind): UiText = when (kind) {
    NetworkKind.Ethernet -> UiText.Raw("Ethernet")
    NetworkKind.WiFi -> UiText.Raw("Wi-Fi")
    NetworkKind.Other -> UiText.res(R.string.home_network_other)
    NetworkKind.None -> UiText.res(R.string.home_network_none)
}

/**
 * Чип-пілюля 56 dp (макет): [filled] = strong з onStrong, [warn] = errorSoft з error, інакше surfaceMuted. Фокусується,
 * OK відкриває відповідний екран налаштувань Android.
 */
@Composable
private fun StatusChip(
    icon: ImageVector,
    text: String,
    filled: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    secondary: String? = null,
    /** З'єднання є, інтернету немає: тло `errorSoft`, значок і текст `error` (поки немає фокуса). */
    warn: Boolean = false,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier.height(56.dp),
        radius = PillRadius,
        restColor = if (warn) c.errorSoft else if (filled) c.strong else c.surfaceMuted,
        restBorder = null,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val fg = if (focused) c.onStrong else if (warn) c.error else if (filled) c.onStrong else c.text
        Row(
            modifier = Modifier.padding(start = 16.dp, end = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TvIcon(icon, fg, size = 26.dp)
            TvText(text, style = TvShotTheme.typography.title, color = fg, maxLines = 1)
            if (secondary != null) {
                TvText(secondary, style = TvShotTheme.typography.meta, color = fg, maxLines = 1)
            }
        }
    }
}

/**
 * Індикатор PS3 (LN-26.4): «PS3» і короткий стан. Лише показує, не фокусується (як рядок стану);
 * дія живе в швидкому меню. Увімкнена PS3 — `strong`, у режимі очікування — `surfaceMuted`.
 */
@Composable
private fun Ps3Indicator(chip: Ps3ChipState, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val fg = if (chip.on) c.onStrong else c.text
    val stateText = chip.stateText.asString()
    Row(
        modifier = modifier
            .height(56.dp)
            .background(if (chip.on) c.strong else c.surfaceMuted, RoundedCornerShape(PillRadius))
            .padding(start = 16.dp, end = 22.dp)
            .semantics(mergeDescendants = true) { contentDescription = "PS3: $stateText" },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TvIcon(ShellIcons.Gamepad, fg, size = 26.dp)
        TvText("PS3", style = TvShotTheme.typography.title, color = fg, maxLines = 1)
        TvText(stateText, style = TvShotTheme.typography.meta, color = fg, maxLines = 1)
    }
}
