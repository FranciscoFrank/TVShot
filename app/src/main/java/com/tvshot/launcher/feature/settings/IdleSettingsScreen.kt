package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.Canvas
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.ClockText
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.Accent
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.SettingValueRow
import com.tvshot.launcher.feature.idle.IdlePhotoInterval
import com.tvshot.launcher.feature.idle.IdlePhotoSource
import com.tvshot.launcher.feature.idle.OwnScreensaver
import com.tvshot.launcher.feature.idle.IdleBlur
import com.tvshot.launcher.core.system.IdleTimeout
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.neutralColors
import com.tvshot.launcher.core.design.tvShotColors
import com.tvshot.launcher.core.i18n.rememberDateNames

/** «Годинник і заставка → Заставка» (макет IdleSettings, LN-12.4). */
@Composable
fun IdleSettingsScreen(
    state: IdleUiState,
    actions: IdleSettingsActions,
    modifier: Modifier = Modifier,
    /** `true` після виходу з вибору папки: фокус повертається на «Папка з фото», а не на перший рядок. */
    focusFolderRow: Boolean = false,
    /** `true` після виходу зі сторінки «Колекція»: фокус повертається на рядок «Колекція». */
    focusCollectionRow: Boolean = false,
) {
    val idleModeOptions = IdleMode.entries.map { stringResource(it.label) }
    val idleClockOptions = IdleClockContent.entries.map { stringResource(it.label) }
    val idleSourceOptions = IdlePhotoSource.entries.map { stringResource(it.labelRes) }
    val idleTimeoutOptions = IdleTimeout.entries.map { it.label }
    val idleIntervalOptions = IdlePhotoInterval.entries.map { stringResource(it.labelRes) }
    val folderRequester = remember { FocusRequester() }
    val collectionRequester = remember { FocusRequester() }
    val photo = IdlePreviewLogic.photoSettingsVisible(state.mode)
    val clock = IdlePreviewLogic.clockSettingsVisible(state.mode)
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.CLOCK,
        nav = actions.nav,
        modifier = modifier,
        initialFocus = when {
            focusFolderRow -> folderRequester
            focusCollectionRow -> collectionRequester
            else -> null
        },
        aside = {
            PreviewCard { IdlePreviewPanel(state) }
            HintCard(
                title = stringResource(
                    when (state.photoSource) {
                        IdlePhotoSource.Accent -> R.string.settings_idle_hint_accent_title
                        IdlePhotoSource.Usb -> R.string.settings_idle_hint_usb_title
                        IdlePhotoSource.Own -> R.string.settings_idle_hint_own_title
                        IdlePhotoSource.Scenes -> R.string.settings_idle_hint_scenes_title
                    },
                ),
                paragraphs = when (state.photoSource) {
                    IdlePhotoSource.Accent -> listOf(stringResource(R.string.settings_idle_hint_accent_body))
                    IdlePhotoSource.Usb -> listOf(stringResource(R.string.settings_idle_hint_usb_body))
                    IdlePhotoSource.Scenes -> listOf(stringResource(R.string.settings_idle_hint_scenes_body))
                    IdlePhotoSource.Own -> listOf(
                        stringResource(R.string.settings_idle_hint_own_body_folder, OwnScreensaver.RELATIVE_PATH),
                        stringResource(R.string.settings_idle_hint_own_body_playback),
                    )
                },
                footer = {
                    HintLink(stringResource(R.string.settings_idle_system_link), actions.onSystemScreensaver)
                },
            )
        },
    ) { first ->
        ClockTabs(selectedIndex = 1, onOpenHome = actions.onOpenHomeTab)
        SectionList(Modifier.weight(1f)) {
            item(key = "mode") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_idle_mode),
                    options = idleModeOptions,
                    selectedIndex = state.mode.ordinal,
                    onSelect = { actions.onMode(IdleMode.entries[it]) },
                    focusRequester = first,
                )
            }
            item(key = "timeout") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_idle_timeout),
                    options = idleTimeoutOptions.map { stringResource(it) },
                    selectedIndex = state.timeout?.ordinal ?: -1,
                    onSelect = { actions.onTimeout(IdleTimeout.entries[it]) },
                    subtitle = stringResource(if (state.timeoutWritable) R.string.settings_idle_timeout_hint else R.string.settings_idle_timeout_system),
                )
            }
            if (photo) {
                item(key = "interval") {
                    SegmentedSettingRow(
                        title = stringResource(R.string.settings_idle_interval),
                        options = idleIntervalOptions,
                        selectedIndex = state.photoInterval.ordinal,
                        onSelect = { actions.onInterval(IdlePhotoInterval.entries[it]) },
                    )
                }
                item(key = "source") {
                    SegmentedSettingRow(
                        title = stringResource(R.string.settings_idle_source),
                        options = idleSourceOptions,
                        selectedIndex = state.photoSource.ordinal,
                        onSelect = { actions.onPhotoSource(IdlePhotoSource.entries[it]) },
                    )
                }
                if (state.photoSource == IdlePhotoSource.Accent) {
                    // Лише колекція поточного акценту (LN-12.5): змінити її можна тільки разом з акцентом.
                    item(key = "collection") {
                        SettingValueRow(
                            title = stringResource(R.string.settings_idle_collection),
                            value = state.collectionLabel.asString(),
                            subtitle = stringResource(R.string.settings_idle_collection_hint),
                            onClick = actions.onOpenCollection,
                            focusRequester = collectionRequester,
                        )
                    }
                } else if (state.photoSource == IdlePhotoSource.Own) {
                    item(key = "own") {
                        SettingValueRow(
                            title = stringResource(R.string.settings_idle_own_folder),
                            value = state.ownFolderLabel?.asString() ?: "…",
                            subtitle = stringResource(R.string.settings_idle_own_folder_hint, OwnScreensaver.RELATIVE_PATH),
                            onClick = actions.onRefreshOwn,
                        )
                    }
                } else if (state.photoSource == IdlePhotoSource.Usb) {
                    item(key = "folder") {
                        SettingValueRow(
                            title = stringResource(R.string.settings_idle_usb_folder),
                            value = state.folderLabel?.asString() ?: stringResource(R.string.settings_idle_usb_folder_none),
                            subtitle = stringResource(R.string.settings_idle_usb_folder_hint),
                            onClick = actions.onPickFolder,
                            focusRequester = folderRequester,
                        )
                    }
                }
            }
            if (clock) {
                item(key = "clock") {
                    SegmentedSettingRow(
                        title = stringResource(R.string.settings_idle_clock),
                        options = idleClockOptions,
                        selectedIndex = state.clockContent.ordinal,
                        onSelect = { actions.onClockContent(IdleClockContent.entries[it]) },
                    )
                }
            }
            item(key = "toggles") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (clock) CompactToggleCard(stringResource(R.string.settings_idle_seconds), state.seconds, actions.onSeconds, Modifier.weight(1f))
                    CompactToggleCard(stringResource(R.string.settings_idle_weather), state.weather, actions.onWeather, Modifier.weight(1f))
                    CompactToggleCard(stringResource(R.string.settings_idle_music), state.music, actions.onMusic, Modifier.weight(1f))
                    // Колекції вже під акцент, тож «Тонувати» лише для власних фото: з флешки чи «Моєї заставки» (LN-12.15).
                    if (photo && state.photoSource != IdlePhotoSource.Accent && state.photoSource != IdlePhotoSource.Scenes) {
                        CompactToggleCard(stringResource(R.string.settings_idle_tint), state.tint, actions.onTint, Modifier.weight(1f))
                    }
                }
            }
            if (photo && state.photoSource != IdlePhotoSource.Scenes) {
                // Один рядок замість перемикача й повзунка: крайнє ліве положення = вимкнено (LN-12.14).
                item(key = "blur") {
                    val level = if (state.blur) state.blurStrength else 0
                    SliderSettingRow(
                        title = stringResource(R.string.settings_idle_blur),
                        value = level,
                        range = 0..IdleBlur.STRENGTH_RANGE.last,
                        valueLabel = if (level == 0) stringResource(R.string.settings_idle_blur_off) else "$level",
                        onChange = { v ->
                            if (v == 0) actions.onBlur(false) else { actions.onBlurStrength(v); actions.onBlur(true) }
                        },
                        subtitle = stringResource(R.string.settings_idle_blur_hint),
                    )
                }
            }
        }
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
        names = rememberDateNames(),
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(198.dp)
            .clip(RoundedCornerShape(Radii.plate))
            .background(c.idleBg),
    ) {
        if (showPhoto) {
            PhotoThumb(state.accent, Modifier.fillMaxSize())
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
                ClockText(time, style = TvShotTheme.typography.clockS, color = light.bg)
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
