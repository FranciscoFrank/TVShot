package com.tvshot.launcher.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.PillRadius
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.weather.WeatherFormat
import com.tvshot.launcher.feature.weather.WeatherIcons
import com.tvshot.launcher.feature.weather.WeatherNow
import com.tvshot.launcher.feature.weather.fakeWeatherNow
import com.tvshot.launcher.core.i18n.asString

/**
 * Віджет погоди біля годинника (LN-6.3): значок стану + температура. Не фокусується (як рядок
 * стану). Без мережі ([WeatherNow.stale]) показує останні дані, приглушені, з часом оновлення.
 * Висота 56 dp, пілюля `surfaceMuted`, як чип USB верхньої панелі макета.
 */
@Composable
fun WeatherWidget(now: WeatherNow, fahrenheit: Boolean, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val temp = WeatherFormat.temperature(now.tempC, fahrenheit)
    val updated = WeatherFormat.updated(now.updatedHour, now.updatedMinute).asString()
    val description = if (now.stale) {
        stringResource(R.string.home_weather_a11y_stale, now.city, temp, now.condition.label, updated)
    } else {
        stringResource(R.string.home_weather_a11y, now.city, temp, now.condition.label)
    }
    val fg = if (now.stale) c.textMuted else c.text
    Row(
        modifier = modifier
            .height(56.dp)
            .background(c.surfaceMuted, RoundedCornerShape(PillRadius))
            .padding(start = 16.dp, end = 22.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TvIcon(WeatherIcons.vector(now.condition.icon), fg, size = 26.dp)
        TvText(temp, style = t.title, color = fg, maxLines = 1)
        if (now.stale) {
            TvText(updated, style = t.meta, color = c.textMuted, maxLines = 1)
        }
    }
}

@Preview(name = "WeatherWidget light", widthDp = 1920, heightDp = 1080)
@Composable
private fun WeatherWidgetLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { WeatherWidgetPreviewBody() }
}

@Preview(name = "WeatherWidget dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun WeatherWidgetDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { WeatherWidgetPreviewBody() }
}

@Composable
private fun WeatherWidgetPreviewBody() {
    Column(
        Modifier.background(TvShotTheme.colors.bg).padding(72.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        WeatherWidget(fakeWeatherNow(), fahrenheit = false)
        WeatherWidget(fakeWeatherNow(stale = true, code = 61), fahrenheit = false)
        WeatherWidget(fakeWeatherNow(code = 95), fahrenheit = true)
    }
}
