package com.tvshot.launcher.feature.weather

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.Segmented
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.feature.input.CursorBusyEffect
import com.tvshot.launcher.feature.input.typeTarget
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.feature.home.ShellIcons

/**
 * Налаштування погоди (LN-6.2, макет Weather): пошук міста, результати, популярні, одиниці й
 * картка «Зараз на головному». Лівий сайдбар налаштувань (розділи, «Android») тут не малюється:
 * його додає каркас налаштувань. Стартовий фокус на полі пошуку.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun WeatherSettingsScreen(
    state: WeatherSettingsState,
    clockText: String,
    onQueryChange: (String) -> Unit,
    onPickCity: (CityOption) -> Unit,
    onPickPopular: (String) -> Unit,
    onUnitsChange: (fahrenheit: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onEnabledChange: (Boolean) -> Unit = {},
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    val search = remember { FocusRequester() }
    LaunchedEffect(Unit) { search.requestInitialFocus() }
    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        ScreenHeader(title = "Налаштування", onBack = onBack) {
            TvText(clockText, style = t.clockM)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(sp.xxl)) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(sp.m),
            ) {
                Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = sp.l), verticalArrangement = Arrangement.spacedBy(sp.m)) {
                    TvText("Головний екран ›", style = t.meta, color = c.textMuted)
                    TvText("Погода", style = t.headline)
                    TvText(
                        "Місто для віджета біля годинника. Дані: Open-Meteo, без реєстрації.",
                        style = t.bodyS,
                        color = c.textMuted,
                    )
                }
                SettingToggleRow(
                    title = "Показувати погоду",
                    subtitle = "біля годинника на головному екрані",
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange,
                )
                CursorBusyEffect(state.status == SearchStatus.Loading)
                CitySearchField(state.query, onQueryChange, search)
                SearchStatusLine(state.status)
                state.results.forEach { city ->
                    SettingRow(
                        title = city.name,
                        contentDescription = "${city.name}, ${city.region}",
                        onClick = { onPickCity(city) },
                        trailing = { _ -> TvText(city.region, style = t.meta, color = c.textMuted, maxLines = 1) },
                    )
                }
                Box(Modifier.padding(start = 4.dp, top = sp.m)) {
                    SectionLabel("Популярні", color = c.textMuted)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    state.popular.forEach { name ->
                        Chip(text = name, selected = false, onClick = { onPickPopular(name) })
                    }
                }
                Box(Modifier.height(sp.s))
                // Рядок не фокусується сам: фокусні тут сегменти (←/→ між °C і °F, OK вибирає).
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .background(c.surface, RoundedCornerShape(Radii.settingRow))
                        .border(2.dp, c.outline, RoundedCornerShape(Radii.settingRow))
                        .padding(horizontal = 26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    TvText("Одиниці", style = t.title)
                    Segmented(
                        options = listOf("°C", "°F"),
                        selectedIndex = if (state.fahrenheit) 1 else 0,
                        onSelect = { onUnitsChange(it == 1) },
                        contentDescription = "Одиниці температури",
                    )
                }
            }
            Column(Modifier.width(400.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                NowCard(state.now, state.fahrenheit)
                HintCard(
                    title = "Пульт і пошук",
                    paragraphs = listOf("Друкувати пультом довго, тому зверху популярні міста.", "Достатньо 2–3 літер."),
                )
            }
        }
    }
}

/** Поле пошуку (72 dp, радіус 22): у фокусі рамка `strong` і кільце, як у макеті. */
@Composable
private fun CitySearchField(query: String, onQueryChange: (String) -> Unit, requester: FocusRequester) {
    val c = TvShotTheme.colors
    var focused by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val shape = RoundedCornerShape(Radii.settingRow)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .drawBehind {
                if (focused) {
                    val out = 4.dp.toPx() + 1.5.dp.toPx()
                    drawRoundRect(
                        color = c.soft,
                        topLeft = Offset(-out, -out),
                        size = Size(size.width + 2 * out, size.height + 2 * out),
                        cornerRadius = CornerRadius(Radii.settingRow.toPx() + out),
                        style = Stroke(3.dp.toPx()),
                    )
                }
            }
            .background(c.surface, shape)
            .border(2.dp, if (focused) c.strong else c.outline, shape)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TvIcon(ShellIcons.Search, c.text, size = 26.dp)
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TvShotTheme.typography.title.copy(color = c.text),
            cursorBrush = SolidColor(c.text),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            modifier = Modifier
                .weight(1f)
                .onPreviewKeyEvent {
                    // OK на полі відкриває системну клавіатуру (пульт сам її не викликає).
                    val ok = it.key == Key.DirectionCenter || it.key == Key.Enter || it.key == Key.NumPadEnter
                    if (ok && it.type == KeyEventType.KeyUp) keyboard?.show()
                    ok
                }
                .typeTarget(requester)
                .focusRequester(requester)
                .onFocusChanged { focused = it.isFocused }
                .semantics { contentDescription = "Пошук міста" },
        )
    }
}

/** Підказка під полем: пошук, нічого не знайдено, помилка мережі. */
@Composable
private fun SearchStatusLine(status: SearchStatus) {
    val c = TvShotTheme.colors
    val (text, color) = when (status) {
        SearchStatus.Loading -> "Шукаю…" to c.textMuted
        SearchStatus.Empty -> "Нічого не знайдено" to c.textMuted
        SearchStatus.Error -> "Не вдалося виконати пошук. Перевірте мережу." to c.error
        else -> return
    }
    TvText(text, style = TvShotTheme.typography.bodyS, color = color, modifier = Modifier.padding(start = 4.dp))
}

@Composable
private fun NowCard(now: WeatherNow?, fahrenheit: Boolean) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.card)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TvText("Зараз на головному", style = t.meta, color = c.textMuted, uppercase = true)
        if (now == null) {
            TvText("Погоду ще не завантажено", style = t.body, color = c.textMuted)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvIcon(WeatherIcons.vector(now.condition.icon), c.text, size = 40.dp)
                TvText(
                    WeatherFormat.temperature(now.tempC, fahrenheit),
                    // 52 sp: єдина велика температура в картці «Зараз».
                    style = t.clock.copy(fontSize = 52.sp, lineHeight = 60.sp, letterSpacing = 0.sp),
                    maxLines = 1,
                )
            }
            TvText(
                "${now.city}, ${now.condition.label} · ${WeatherFormat.updated(now.updatedHour, now.updatedMinute)}",
                style = t.bodyM,
                color = c.textMuted,
            )
        }
    }
}


@Preview(name = "WeatherSettings light", widthDp = 1920, heightDp = 1080)
@Composable
private fun WeatherSettingsLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { WeatherSettingsPreviewBody() }
}

@Preview(name = "WeatherSettings dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun WeatherSettingsDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { WeatherSettingsPreviewBody() }
}

@Composable
private fun WeatherSettingsPreviewBody() {
    WeatherSettingsScreen(fakeWeatherSettings(), "09:52", {}, {}, {}, {}, {})
}
