package com.tvshot.launcher.feature.alerts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.alerts.AlertRegions
import com.tvshot.launcher.core.data.alerts.AlertsLink
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.requestInitialFocus

/** Стан екрана «Повітряна тривога». [region] = `null` — вимкнено. */
data class AlertSettingsState(
    val region: String?,
    val calmDot: Boolean,
    val link: AlertsLink,
    val advanced: Boolean,
)

/**
 * «Головний екран › Повітряна тривога» (LN-25.2): вибір області для острівця. Без вибору
 * функція вимкнена й нічого не опитує. Рядок вибраної області отримує стартовий фокус.
 */
@Composable
fun AlertSettingsScreen(
    state: AlertSettingsState,
    clockText: String,
    onPick: (String?) -> Unit,
    onCalmDot: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    BackHandler(onBack = onBack)

    // Рядки: «Не показувати» + області; індекс у списку з урахуванням шапки й перемикача.
    val regions = AlertRegions.all
    val startRegionIndex = state.region?.let(regions::indexOf)?.takeIf { it >= 0 }
    val startItem = HEADER_ITEMS + (startRegionIndex?.plus(1) ?: 0)
    val listState = rememberLazyListState()
    val start = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        listState.scrollToItem((startItem - 2).coerceAtLeast(0))
        start.requestInitialFocus()
    }

    val sourceNote: @Composable ColumnScope.() -> Unit = {
        TvText("Джерело: ubilling.net.ua, раз на хвилину, без ключа.", style = t.metaS, color = c.onStrongMuted)
    }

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
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(sp.m),
            ) {
                item(key = "head") {
                    Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = sp.l), verticalArrangement = Arrangement.spacedBy(sp.m)) {
                        TvText("Головний екран ›", style = t.meta, color = c.textMuted)
                        TvText("Повітряна тривога", style = t.headline)
                        TvText(
                            "Область, за якою стежить острівець збоку екрана. Він показує тривогу й відбій; коли тихо, мовчить.",
                            style = t.bodyS,
                            color = c.textMuted,
                        )
                    }
                }
                item(key = "dot") {
                    SettingToggleRow(
                        title = "Крапка, коли тихо",
                        subtitle = if (state.region == null) "спершу виберіть область" else "маленький значок острівця у спокої",
                        checked = state.calmDot,
                        onCheckedChange = onCalmDot,
                    )
                }
                item(key = "off") {
                    RegionRow("Не показувати", selected = state.region == null, onClick = { onPick(null) },
                        modifier = if (state.region == null) Modifier.focusRequester(start) else Modifier)
                }
                items(regions.size, key = { regions[it] }) { i ->
                    val name = regions[i]
                    RegionRow(name, selected = name == state.region, onClick = { onPick(name) },
                        modifier = if (name == state.region) Modifier.focusRequester(start) else Modifier)
                }
            }
            Column(Modifier.width(400.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                HintCard(
                    title = "Як це працює",
                    paragraphs = buildList {
                        add("Під час тривоги збоку з'являється значок сирени з хвилинами, перші 10 секунд ще й підпис.")
                        add("Відбій показується хвилину й зникає. Без інтернету острівець просто мовчить.")
                        if (state.region != null && state.link == AlertsLink.Failed) {
                            add("Зараз немає зв'язку із сервісом тривог, дані оновляться самі.")
                        }
                    },
                    footer = if (state.advanced) sourceNote else null,
                )
            }
        }
    }
}

private const val HEADER_ITEMS = 2

@Composable
private fun RegionRow(title: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val c = TvShotTheme.colors
    SettingRow(
        title = title,
        contentDescription = if (selected) "$title, вибрано" else title,
        onClick = onClick,
        modifier = modifier,
        trailing = { _ -> if (selected) TvIcon(TvIcons.Check, c.mid, size = 28.dp) },
    )
}
