package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.neutralColors
import com.tvshot.launcher.core.design.tvShotColors

private val idleModeOptions = IdleMode.entries.map { it.label }
private val idleClockOptions = IdleClockContent.entries.map { it.label }

/** «Годинник і заставка → Заставка» (макет IdleSettings, LN-12.4). */
@Composable
fun IdleSettingsScreen(
    state: IdleUiState,
    actions: IdleSettingsActions,
    modifier: Modifier = Modifier,
) {
    val photo = IdlePreviewLogic.photoSettingsVisible(state.mode)
    val clock = IdlePreviewLogic.clockSettingsVisible(state.mode)
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.CLOCK,
        nav = actions.nav,
        modifier = modifier,
        aside = {
            PreviewCard { IdlePreviewPanel(state) }
            HintCard(
                title = "«Тонувати» = під акцент",
                paragraphs = listOf("Будь-яке фото, і з флешки теж, злегка підфарбовується в кольори теми."),
                footer = {
                    HintLink("Коли вмикається заставка — системне налаштування ↗", actions.onSystemScreensaver)
                },
            )
        },
    ) { first ->
        ClockTabs(selectedIndex = 1, onOpenHome = actions.onOpenHomeTab)
        SegmentedSettingRow(
            title = "Що показувати",
            options = idleModeOptions,
            selectedIndex = state.mode.ordinal,
            onSelect = { actions.onMode(IdleMode.entries[it]) },
            focusRequester = first,
        )
        if (photo) {
            PhotoSourceCard(state.photoSource, state.photoInterval, state.accent, actions.onPhotoSource)
        }
        if (clock) {
            SegmentedSettingRow(
                title = "Годинник",
                options = idleClockOptions,
                selectedIndex = state.clockContent.ordinal,
                onSelect = { actions.onClockContent(IdleClockContent.entries[it]) },
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (clock) CompactToggleCard("Секунди", state.seconds, actions.onSeconds, Modifier.weight(1f))
            CompactToggleCard("Погода", state.weather, actions.onWeather, Modifier.weight(1f))
            CompactToggleCard("Музика", state.music, actions.onMusic, Modifier.weight(1f))
            if (photo) CompactToggleCard("Тонувати", state.tint, actions.onTint, Modifier.weight(1f))
        }
    }
}

/** Картка «Фото»: інтервал змін і ряд джерел (колекції під акцент та «З флешки»). */
@Composable
private fun PhotoSourceCard(
    selected: IdlePhotoSource,
    interval: String,
    themeAccent: Accent,
    onSelect: (IdlePhotoSource) -> Unit,
) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(Radii.tileSmall)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(horizontal = 26.dp, vertical = TvShotTheme.spacing.l),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            TvText("Фото", style = TvShotTheme.typography.titleM)
            TvText(
                "змінювати кожну $interval",
                style = TvShotTheme.typography.metaS,
                color = c.textMuted,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            for (source in IdlePhotoSource.entries) {
                PhotoOption(
                    source = source,
                    selected = source == selected,
                    themeAccent = themeAccent,
                    onClick = { onSelect(source) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun PhotoOption(
    source: IdlePhotoSource,
    selected: Boolean,
    themeAccent: Accent,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "${source.label}${if (selected) ", вибрано" else ""}",
        modifier = modifier,
        radius = Radii.plate,
        scale = 1f,
        restColor = if (selected) c.surfaceMuted else Color.Transparent,
        restBorder = if (selected) c.strong else null,
        focusedColor = c.surfaceMuted,
        focusedBorder = if (selected) c.strong else null,
        ringGap = 2.dp,
        shadowElevation = 0.dp,
        role = Role.RadioButton,
    ) { _ ->
        Column(
            modifier = Modifier.padding(TvShotTheme.spacing.s),
            verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        ) {
            if (source == IdlePhotoSource.Usb) {
                UsbThumb()
            } else {
                PhotoThumb(source.accent ?: themeAccent, Modifier.size(128.dp, 72.dp).clip(RoundedCornerShape(12.dp)))
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (selected) TvIcon(TvIcons.Check, c.text, size = 16.dp)
                TvText(
                    source.label,
                    style = TvShotTheme.typography.bodyXS,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun UsbThumb() {
    val c = TvShotTheme.colors
    Box(
        modifier = Modifier
            .size(128.dp, 72.dp)
            .drawBehind {
                drawRoundRect(
                    color = c.outline,
                    cornerRadius = CornerRadius(12.dp.toPx()),
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        TvIcon(TvIcons.Usb, c.text, size = 24.dp)
    }
}

/**
 * Умовна мініатюра фото: пагорби в кольорах акцента (світла палітра, незалежно від теми:
 * це зображення, а не елемент інтерфейсу). Реальні колекції зʼявляться в LN-12.5.
 */
@Composable
internal fun PhotoThumb(accent: Accent, modifier: Modifier = Modifier) {
    val sky = neutralColors(ThemeMode.Light).surfaceMuted
    val sun = neutralColors(ThemeMode.Light).surface
    val colors = remember(accent) { tvShotColors(ThemeMode.Light, accent) }
    Canvas(modifier) {
        drawRect(sky)
        drawCircle(sun, radius = size.height * 0.1f, center = Offset(size.width * 0.29f, size.height * 0.28f))
        hills(colors.soft, 0f to 0.6f, 0.2f to 0.31f, 0.34f to 0.5f, 0.53f to 0.15f, 0.75f to 0.52f, 0.9f to 0.35f, 1f to 0.47f)
        hills(colors.mid, 0f to 0.76f, 0.26f to 0.57f, 0.48f to 0.72f, 0.75f to 0.48f, 1f to 0.7f)
        hills(colors.strong, 0f to 0.89f, 0.36f to 0.78f, 0.69f to 0.86f, 1f to 0.76f)
    }
}

private fun DrawScope.hills(color: Color, vararg points: Pair<Float, Float>) {
    val path = Path().apply {
        moveTo(points.first().first * size.width, points.first().second * size.height)
        for (p in points.drop(1)) lineTo(p.first * size.width, p.second * size.height)
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color)
}

/** Перегляд заставки 352×198: фон залежить від режиму, годинник на картці `idleBg`. */
@Composable
private fun IdlePreviewPanel(state: IdleUiState) {
    val c = TvShotTheme.colors
    val light = neutralColors(ThemeMode.Light)
    val idleAccent = tvShotColors(ThemeMode.Light, state.accent)
    val showPhoto = IdlePreviewLogic.showsPhoto(state.mode)
    val showClock = IdlePreviewLogic.showsClock(state.mode, state.clockContent)
    val time = ClockPreviewFormatter.time(state.sample, hour24 = true, seconds = state.seconds)
    val caption = ClockPreviewFormatter.idleCaption(
        state.sample,
        showDate = IdlePreviewLogic.showsDate(state.clockContent),
        temperature = state.sampleTemperature.takeIf { state.weather },
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(198.dp)
            .clip(RoundedCornerShape(Radii.plate))
            .background(c.idleBg),
    ) {
        if (showPhoto) {
            PhotoThumb(state.photoSource.accent ?: state.accent, Modifier.fillMaxSize())
        }
        if (showClock) {
            val cardModifier = if (showPhoto) {
                Modifier.align(Alignment.BottomStart).padding(14.dp)
            } else {
                Modifier.align(Alignment.Center)
            }
            Column(
                modifier = cardModifier
                    .background(c.idleBg, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s),
            ) {
                TvText(time, style = TvShotTheme.typography.clockS, color = light.bg)
                if (caption.isNotEmpty()) {
                    TvText(
                        caption,
                        // 11 sp: мініатюрна мітка в мініатюрі заставки (масштабована копія макета).
                        style = TvShotTheme.typography.meta.copy(fontSize = 11.sp, letterSpacing = 1.sp),
                        color = idleAccent.soft,
                    )
                }
            }
        }
    }
}

@Preview(name = "IdleSettings light", widthDp = 1920, heightDp = 1080)
@Composable
private fun IdleSettingsLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { IdleSettingsDemo() }
}

@Preview(name = "IdleSettings dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun IdleSettingsDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { IdleSettingsDemo() }
}
