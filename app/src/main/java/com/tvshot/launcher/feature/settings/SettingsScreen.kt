package com.tvshot.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.data.apps.AppIconStyle
import com.tvshot.launcher.core.design.labelRes
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.AnimationMode
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.ToggleSwitch
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText

/** «Вигляд і анімації» (макет Settings): налаштування посередині, «Про пристрій» і ADB праворуч. */
@Composable
fun SettingsScreen(
    state: AppearanceUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
) {
    val technical = ModeVisibility.showTechnicalCards(LocalUiMode.current)
    val animationOptions = AnimationMode.entries.map { stringResource(it.labelRes()) }
    val themeOptions = ThemeChoice.entries.map { stringResource(it.label) }
    val tileOptions = TileSize.entries.map { stringResource(it.label) }
    val iconStyleOptions = AppIconStyle.entries.map { it.label().asString() }
    // Майстер підміняє екран; після повернення список прокручено донизу, тож фокус ставимо
    // на рядок, з якого його відкрили (§5), а не на перший (LN-7.9).
    var fromWizard by rememberSaveable { mutableStateOf(false) }
    val wizardRequester = remember { FocusRequester() }
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.APPEARANCE,
        nav = actions.nav,
        modifier = modifier,
        initialFocus = if (fromWizard) wizardRequester else null,
        aside = {
            if (technical) {
                DeviceCard(state.device)
                AdbCard(state.device, actions.onAdb)
            }
        },
    ) { first ->
        // У «Розширеному» режимі рядків більше, ніж уміщається: без прокрутки нижні були
        // недосяжні, а ↓ з «Акцентного кольору» повертав фокус угору.
        SectionList(Modifier.weight(1f)) {
            item(key = "animation") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_appearance_animations),
                    subtitle = state.animation.hint().asString(),
                    options = animationOptions,
                    selectedIndex = state.animation.ordinal,
                    onSelect = { actions.onAnimation(AnimationMode.entries[it]) },
                    focusRequester = first,
                )
            }
            item(key = "accent") { AccentSettingRow(stringResource(R.string.settings_appearance_accent), state.accent, actions.onAccent) }
            item(key = "theme") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_appearance_theme),
                    subtitle = stringResource(R.string.settings_appearance_theme_hint),
                    options = themeOptions,
                    selectedIndex = state.theme.ordinal,
                    onSelect = { actions.onTheme(ThemeChoice.entries[it]) },
                )
            }
            item(key = "tiles") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_appearance_tiles),
                    subtitle = stringResource(state.tileSize.hint),
                    options = tileOptions,
                    selectedIndex = state.tileSize.ordinal,
                    onSelect = { actions.onTileSize(TileSize.entries[it]) },
                )
            }
            item(key = "iconStyle") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_appearance_icons),
                    subtitle = state.iconStyle.hint().asString(),
                    options = iconStyleOptions,
                    selectedIndex = state.iconStyle.ordinal,
                    onSelect = { actions.onIconStyle(AppIconStyle.entries[it]) },
                )
            }
            if (state.iconStyle == AppIconStyle.TvShot) {
                item(key = "monograms") {
                    SettingToggleRow(
                        title = stringResource(R.string.settings_appearance_monograms),
                        subtitle = stringResource(R.string.settings_appearance_monograms_hint),
                        checked = state.monograms,
                        onCheckedChange = actions.onMonograms,
                    )
                }
            }
            item(key = "clock24") {
                SettingToggleRow(
                    title = stringResource(R.string.settings_appearance_clock24),
                    subtitle = stringResource(R.string.settings_appearance_clock24_hint),
                    checked = state.clock24,
                    onCheckedChange = actions.onClock24,
                )
            }
            item(key = "patterns") {
                SettingToggleRow(
                    title = stringResource(R.string.settings_appearance_patterns),
                    subtitle = stringResource(R.string.settings_appearance_patterns_hint),
                    checked = state.patterns,
                    onCheckedChange = actions.onPatterns,
                )
            }
            item(key = "seasonal") {
                SettingToggleRow(
                    title = stringResource(R.string.settings_appearance_seasonal),
                    subtitle = stringResource(R.string.settings_appearance_seasonal_hint),
                    checked = state.seasonal,
                    onCheckedChange = actions.onSeasonal,
                )
            }
            if (technical) {
                item(key = "hints") {
                    SettingToggleRow(
                        title = stringResource(R.string.settings_appearance_hints),
                        subtitle = stringResource(R.string.settings_appearance_hints_hint),
                        checked = state.showHints,
                        onCheckedChange = actions.onShowHints,
                    )
                }
                item(key = "statusBar") {
                    SettingToggleRow(
                        title = stringResource(R.string.settings_appearance_statusbar),
                        subtitle = stringResource(R.string.settings_appearance_statusbar_hint),
                        checked = state.statusBar,
                        onCheckedChange = actions.onStatusBar,
                    )
                }
                if (state.cpuTunable) {
                    item(key = "fastCpu") {
                        SettingToggleRow(
                            title = stringResource(R.string.settings_appearance_fastcpu),
                            subtitle = stringResource(R.string.settings_appearance_fastcpu_hint),
                            checked = state.fastCpu,
                            onCheckedChange = actions.onFastCpu,
                        )
                    }
                }
            }
            item(key = "onboarding") {
                SelectableRow(
                    onClick = {
                        fromWizard = true
                        actions.onOnboarding()
                    },
                    contentDescription = stringResource(R.string.settings_appearance_wizard_description),
                    focusRequester = wizardRequester,
                ) {
                    TvText(stringResource(R.string.settings_appearance_wizard), style = TvShotTheme.typography.title)
                    TvText(stringResource(R.string.settings_appearance_wizard_hint), style = TvShotTheme.typography.meta, color = TvShotTheme.colors.textMuted)
                }
            }
        }
    }
}

/** Картка «Про пристрій» на `strong` з рядками «ключ — значення». Не фокусується. */
@Composable
internal fun DeviceCard(info: DeviceInfoUiState, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(c.strong, RoundedCornerShape(Radii.card))
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l),
    ) {
        SectionLabel(stringResource(R.string.settings_device_title), color = c.onStrongMuted)
        TvText(
            info.model,
            modifier = Modifier.padding(bottom = 4.dp),
            style = t.heading,
            color = c.onStrong,
        )
        for (row in info.specs) {
            Column {
                Box(Modifier.fillMaxWidth().height(1.dp).background(c.mid))
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TvText(
                        row.key,
                        style = t.bodyS,
                        color = c.onStrongMuted,
                        maxLines = 1,
                    )
                    TvText(
                        row.value,
                        modifier = Modifier.padding(start = 16.dp),
                        style = t.meta,
                        color = c.onStrong,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Мережевий ADB. Лише читання: `Settings.Global` без `WRITE_SECURE_SETTINGS` не змінити,
 * тож OK відкриває параметри розробника (CLAUDE.md §7), а перемикач показує поточний стан.
 */
@Composable
internal fun AdbCard(info: DeviceInfoUiState, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    TvFocusSurface(
        onClick = onOpen,
        contentDescription = stringResource(if (info.adbEnabled) R.string.settings_adb_description_on else R.string.settings_adb_description_off),
        modifier = modifier.fillMaxWidth(),
        radius = Radii.settingRow,
        scale = 1f,
        focusedColor = c.surface,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
    ) { _ ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = TvShotTheme.spacing.xl),
            verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TvText(stringResource(R.string.settings_adb_title), style = t.titleM)
                ToggleSwitch(info.adbEnabled)
            }
            TvText(info.adbHint, style = t.metaS, color = c.textMuted)
        }
    }
}

@Preview(name = "Settings light", widthDp = 1920, heightDp = 1080)
@Composable
private fun SettingsLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { SettingsDemo() }
}

@Preview(name = "Settings dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun SettingsDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { SettingsDemo() }
}
