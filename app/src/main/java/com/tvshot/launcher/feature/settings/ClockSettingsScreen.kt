package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.system.ClockContent
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.core.system.DateFormatChoice
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.Segmented
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.i18n.rememberDateNames
import com.tvshot.launcher.core.system.ClockFormat

/** «Годинник і заставка → Головний екран» (макет ClockSettings, LN-7.6). */
@Composable
fun ClockSettingsScreen(
    state: ClockUiState,
    actions: ClockSettingsActions,
    modifier: Modifier = Modifier,
) {
    val contentOptions = ClockContent.entries.map { it.label }
    val hourOptions = listOf(stringResource(R.string.settings_clock_hour24), stringResource(R.string.settings_clock_hour12))
    val names = rememberDateNames()
    val dateOptions = remember(names) { DateFormatChoice.entries.map { ClockFormat.sample(it, names) } }
    SettingsScaffold(
        header = state.header,
        selectedSectionId = SettingsSections.CLOCK,
        nav = actions.nav,
        modifier = modifier,
        aside = {
            PreviewCard {
                ClockPreviewPanel(state)
            }
            HintCard(
                title = stringResource(R.string.settings_clock_hint_title),
                paragraphs = listOf(
                    stringResource(R.string.settings_clock_hint_body),
                ),
            )
        },
    ) { first ->
        ClockTabs(selectedIndex = 0, onOpenIdle = actions.onOpenIdleTab)
        // Рядки в LazyColumn, як в інших розділах: у звичайному Column ↓ з «Секунд»
        // повертав фокус на перший рядок замість «Формату дати».
        SectionList(Modifier.weight(1f)) {
            item(key = "content") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_clock_content),
                    options = contentOptions.map { stringResource(it) },
                    selectedIndex = state.content.ordinal,
                    onSelect = { actions.onContent(ClockContent.entries[it]) },
                    focusRequester = first,
                )
            }
            item(key = "hour") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_clock_hour_format),
                    options = hourOptions,
                    selectedIndex = if (state.hour24) 0 else 1,
                    onSelect = { actions.onHour24(it == 0) },
                )
            }
            item(key = "seconds") {
                SettingToggleRow(
                    title = stringResource(R.string.settings_clock_seconds),
                    subtitle = stringResource(R.string.settings_clock_seconds_hint),
                    checked = state.seconds,
                    onCheckedChange = actions.onSeconds,
                )
            }
            item(key = "date") {
                SegmentedSettingRow(
                    title = stringResource(R.string.settings_clock_date_format),
                    options = dateOptions,
                    selectedIndex = state.dateFormat.ordinal,
                    onSelect = { actions.onDateFormat(DateFormatChoice.entries[it]) },
                )
            }
            item(key = "weather") {
                SettingToggleRow(
                    title = stringResource(R.string.settings_clock_weather),
                    subtitle = stringResource(R.string.settings_clock_weather_hint),
                    checked = state.weather,
                    onCheckedChange = actions.onWeather,
                )
            }
            item(key = "city") {
                SettingRow(
                    title = stringResource(R.string.settings_clock_city),
                    subtitle = stringResource(R.string.settings_clock_city_hint),
                    onClick = actions.onOpenWeather,
                )
            }
        }
    }
}

/** Вкладки «Головний екран / Заставка» над рядками розділу «Годинник і заставка». */
@Composable
internal fun ClockTabs(selectedIndex: Int, onOpenIdle: () -> Unit = {}, onOpenHome: () -> Unit = {}) {
    Row(Modifier.padding(bottom = TvShotTheme.spacing.xs)) {
        Segmented(
            options = listOf(stringResource(R.string.settings_clock_tab_home), stringResource(R.string.settings_clock_tab_idle)),
            selectedIndex = selectedIndex,
            onSelect = { if (it != selectedIndex) if (it == 1) onOpenIdle() else onOpenHome() },
            contentDescription = stringResource(R.string.settings_section_clock_title),
        )
    }
}

/** Статичний «живий» перегляд: годинник, дата й погода на фоні `bg`, за вибраними параметрами. */
@Composable
private fun ClockPreviewPanel(state: ClockUiState) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val showTime = ClockPreviewFormatter.showsTime(state.content)
    val showDate = ClockPreviewFormatter.showsDate(state.content)
    val names = rememberDateNames()
    val caption = names.upper(ClockPreviewFormatter.date(state.sample, state.dateFormat, names))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.bg, RoundedCornerShape(18.dp))
            .padding(vertical = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        if (showTime) {
            TvText(ClockPreviewFormatter.time(state.sample, state.hour24, state.seconds), style = t.clock)
        }
        if (showDate || state.weather) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
            ) {
                if (showDate) {
                    TvText(caption, style = t.metaS.copy(letterSpacing = 0.5.sp), color = c.textMuted)
                }
                if (showDate && state.weather) {
                    Box(Modifier.width(2.dp).height(16.dp).background(c.outline))
                }
                if (state.weather) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TvIcon(TvIcons.Cloud, c.text, size = 20.dp)
                        TvText(state.sampleTemperature, style = t.bodyS)
                    }
                }
            }
        }
    }
}

@Preview(name = "ClockSettings light", widthDp = 1920, heightDp = 1080)
@Composable
private fun ClockSettingsLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { ClockSettingsDemo() }
}

@Preview(name = "ClockSettings dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun ClockSettingsDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { ClockSettingsDemo() }
}
