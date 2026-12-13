package com.tvshot.launcher.feature.settings

import com.tvshot.launcher.core.system.ClockContent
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

private val contentOptions = ClockContent.entries.map { it.label }
private val hourOptions = listOf("24 год", "12 год")
private val dateOptions = DateFormatChoice.entries.map { it.label }
internal val clockTabs = listOf("Головний екран", "Заставка")

/** «Годинник і заставка → Головний екран» (макет ClockSettings, LN-7.6). */
@Composable
fun ClockSettingsScreen(
    state: ClockUiState,
    actions: ClockSettingsActions,
    modifier: Modifier = Modifier,
) {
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
                title = "Без секунд — спокійніше",
                paragraphs = listOf(
                    "Годинник оновлюється раз на хвилину. Секунди корисні хіба для кухонного таймера.",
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
                    title = "Що показувати",
                    options = contentOptions,
                    selectedIndex = state.content.ordinal,
                    onSelect = { actions.onContent(ClockContent.entries[it]) },
                    focusRequester = first,
                )
            }
            item(key = "hour") {
                SegmentedSettingRow(
                    title = "Формат часу",
                    options = hourOptions,
                    selectedIndex = if (state.hour24) 0 else 1,
                    onSelect = { actions.onHour24(it == 0) },
                )
            }
            item(key = "seconds") {
                SettingToggleRow(
                    title = "Секунди",
                    subtitle = "оновлення щосекунди — трохи більше роботи",
                    checked = state.seconds,
                    onCheckedChange = actions.onSeconds,
                )
            }
            item(key = "date") {
                SegmentedSettingRow(
                    title = "Формат дати",
                    options = dateOptions,
                    selectedIndex = state.dateFormat.ordinal,
                    onSelect = { actions.onDateFormat(DateFormatChoice.entries[it]) },
                )
            }
            item(key = "weather") {
                SettingToggleRow(
                    title = "Погода біля годинника",
                    subtitle = "місто: Головний екран › Погода",
                    checked = state.weather,
                    onCheckedChange = actions.onWeather,
                )
            }
            item(key = "city") {
                SettingRow(
                    title = "Місто для погоди",
                    subtitle = "вибір зі списку або пошук",
                    onClick = actions.onOpenWeather,
                )
            }
            item(key = "alerts") {
                SettingRow(
                    title = "Повітряна тривога",
                    subtitle = "область для острівця збоку",
                    onClick = actions.onOpenAlerts,
                )
            }
            item(key = "ecoflow") {
                SettingRow(
                    title = "Зарядна станція EcoFlow",
                    subtitle = "заряд і світло на острівці",
                    onClick = actions.onOpenEcoFlow,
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
            options = clockTabs,
            selectedIndex = selectedIndex,
            onSelect = { if (it != selectedIndex) if (it == 1) onOpenIdle() else onOpenHome() },
            contentDescription = "Годинник і заставка",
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
    val caption = ClockPreviewFormatter.date(state.sample, state.dateFormat).uppercase()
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
