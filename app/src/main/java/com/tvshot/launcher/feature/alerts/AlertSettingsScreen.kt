package com.tvshot.launcher.feature.alerts

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.alerts.AlertSelection
import com.tvshot.launcher.core.data.alerts.AlertState
import com.tvshot.launcher.core.data.alerts.AlertsLink
import com.tvshot.launcher.core.design.scrollShade
import com.tvshot.launcher.core.design.scrollShadeColor
import com.tvshot.launcher.core.design.MoreBelowReserve
import com.tvshot.launcher.core.design.MoreAboveReserve
import com.tvshot.launcher.core.design.MoreBelowCue
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.SettingRow
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString

/** Стан екрана «Повітряна тривога». [selection] = `null` — вимкнено. */
data class AlertSettingsState(
    val states: List<AlertState>,
    val selection: AlertSelection?,
    val calmDot: Boolean,
    val link: AlertsLink,
    val advanced: Boolean,
)

/** Чисті підписи екрана (тестуються без Compose). */
object AlertSettingsText {
    val WHOLE_STATE: UiText = UiText.res(R.string.alerts_whole_state)

    /** «Волинська область · Ковельський район», «Волинська область · уся область», «м. Київ». */
    fun selectionLabel(states: List<AlertState>, selection: AlertSelection?): UiText? {
        selection ?: return null
        val state = states.firstOrNull { it.id == selection.stateId } ?: return null
        if (state.districts.isEmpty()) return UiText.Raw(state.name)
        val district = selection.districtId?.let { id -> state.districts.firstOrNull { it.id == id } }
        return UiText.res(R.string.alerts_selection_label, state.name, district?.name?.let { UiText.Raw(it) } ?: UiText.res(R.string.alerts_whole_area))
    }

    /** Підпис під вибраною областю у списку областей: район чи «уся область». */
    fun stateSubtitle(state: AlertState, selection: AlertSelection?): UiText? {
        if (selection?.stateId != state.id || state.districts.isEmpty()) return null
        val district = selection.districtId?.let { id -> state.districts.firstOrNull { it.id == id } }
        return district?.name?.let { UiText.Raw(it) } ?: UiText.res(R.string.alerts_whole_area)
    }
}

/**
 * «Головний екран › Повітряна тривога» (LN-25.2, LN-25.10): вибір місцевості для острівця у два
 * кроки. Крок 1 — області («Не показувати» зверху, типово). OK на області з районами відкриває
 * крок 2 — її райони з «Уся область» зверху; OK на районі зберігає вибір і повертає до кроку 1 з
 * фокусом на цій області (там видно галочку й район). Області без районів (м. Київ, міста-громади)
 * зберігаються одразу. Back на кроці 2 — назад до кроку 1 на ту саму область.
 */
@Composable
fun AlertSettingsScreen(
    state: AlertSettingsState,
    clockText: String,
    onPick: (AlertSelection?) -> Unit,
    onCalmDot: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing

    // Відкрита область (крок 2) і область, на яку повернути фокус на кроці 1.
    var openedId by rememberSaveable { mutableStateOf<String?>(null) }
    var returnId by rememberSaveable { mutableStateOf<String?>(null) }
    val opened = openedId?.let { id -> state.states.firstOrNull { it.id == id } }
    val goBack: () -> Unit = {
        if (opened != null) {
            returnId = opened.id
            openedId = null
        } else {
            onBack()
        }
    }
    BackHandler(onBack = goBack)

    val sourceNote: @Composable ColumnScope.() -> Unit = {
        TvText(stringResource(R.string.alerts_source_note), style = t.metaS, color = c.onStrongMuted)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        ScreenHeader(title = stringResource(R.string.alerts_header_settings), onBack = goBack) {
            TvText(clockText, style = t.clockM)
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(sp.xxl)) {
            // key: свій стан списку й стартовий фокус на кожному кроці.
            key(opened?.id) {
                if (opened == null) {
                    StateList(
                        state = state,
                        focusId = returnId ?: state.selection?.stateId,
                        onOpen = { s ->
                            if (s.districts.isEmpty()) {
                                returnId = s.id
                                onPick(AlertSelection(s.id))
                            } else {
                                openedId = s.id
                            }
                        },
                        onOff = {
                            returnId = null
                            onPick(null)
                        },
                        onCalmDot = onCalmDot,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    DistrictList(
                        state = opened,
                        selection = state.selection,
                        onPick = { districtId ->
                            onPick(AlertSelection(opened.id, districtId))
                            returnId = opened.id
                            openedId = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Column(Modifier.width(400.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                HintCard(
                    title = stringResource(R.string.alerts_hint_title),
                    paragraphs = buildList {
                        add(stringResource(R.string.alerts_hint_choose))
                        add(stringResource(R.string.alerts_hint_siren))
                        add(stringResource(R.string.alerts_hint_clear))
                        if (state.selection != null && state.link == AlertsLink.Failed) {
                            add(stringResource(R.string.alerts_hint_link_failed))
                        }
                    },
                    footer = if (state.advanced) sourceNote else null,
                )
            }
        }
    }
}

/** Крок 1: шапка, перемикач крапки, «Не показувати» й області. */
@Composable
private fun StateList(
    state: AlertSettingsState,
    focusId: String?,
    onOpen: (AlertState) -> Unit,
    onOff: () -> Unit,
    onCalmDot: (Boolean) -> Unit,
    modifier: Modifier,
) {
    val states = state.states
    val focusIndex = focusId?.let { id -> states.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
    val startItem = STATE_HEADER_ITEMS + (focusIndex?.plus(1) ?: 0)
    val start = remember { FocusRequester() }
    val current = AlertSettingsText.selectionLabel(states, state.selection)
    OptionList(startItem, start, modifier) {
        item(key = "head") {
            ListHead(
                crumb = stringResource(R.string.alerts_crumb_home),
                title = stringResource(R.string.alerts_title),
                text = stringResource(R.string.alerts_area_text),
                note = if (current != null) stringResource(R.string.alerts_current, current.asString()) else null,
            )
        }
        item(key = "dot") {
            SettingToggleRow(
                title = stringResource(R.string.alerts_dot_title),
                subtitle = stringResource(if (state.selection == null) R.string.alerts_dot_choose_first else R.string.alerts_dot_subtitle),
                checked = state.calmDot,
                onCheckedChange = onCalmDot,
            )
        }
        item(key = "off") {
            OptionRow(
                title = stringResource(R.string.alerts_off),
                subtitle = null,
                selected = state.selection == null,
                hasChildren = false,
                onClick = onOff,
                modifier = if (focusIndex == null) Modifier.focusRequester(start) else Modifier,
            )
        }
        items(states.size, key = { "s" + states[it].id }) { i ->
            val s = states[i]
            OptionRow(
                title = s.name,
                subtitle = AlertSettingsText.stateSubtitle(s, state.selection)?.asString(),
                selected = state.selection?.stateId == s.id,
                hasChildren = s.districts.isNotEmpty(),
                onClick = { onOpen(s) },
                modifier = if (i == focusIndex) Modifier.focusRequester(start) else Modifier,
            )
        }
    }
}

/** Крок 2: райони області, «Уся область» зверху. */
@Composable
private fun DistrictList(
    state: AlertState,
    selection: AlertSelection?,
    onPick: (districtId: String?) -> Unit,
    modifier: Modifier,
) {
    val districts = state.districts
    val savedHere = selection?.stateId == state.id
    val focusIndex = if (savedHere) {
        selection?.districtId?.let { id -> districts.indexOfFirst { it.id == id } }?.takeIf { it >= 0 }
    } else {
        null
    }
    val startItem = DISTRICT_HEADER_ITEMS + (focusIndex?.plus(1) ?: 0)
    val start = remember { FocusRequester() }
    OptionList(startItem, start, modifier) {
        item(key = "head") {
            ListHead(
                crumb = stringResource(R.string.alerts_crumb_alert),
                title = state.name,
                text = stringResource(R.string.alerts_district_text),
                note = null,
            )
        }
        item(key = "all") {
            OptionRow(
                title = AlertSettingsText.WHOLE_STATE.asString(),
                subtitle = null,
                selected = savedHere && selection?.districtId == null,
                hasChildren = false,
                onClick = { onPick(null) },
                modifier = if (focusIndex == null) Modifier.focusRequester(start) else Modifier,
            )
        }
        items(districts.size, key = { "d" + districts[it].id }) { i ->
            val d = districts[i]
            OptionRow(
                title = d.name,
                subtitle = null,
                selected = savedHere && selection?.districtId == d.id,
                hasChildren = false,
                onClick = { onPick(d.id) },
                modifier = if (i == focusIndex) Modifier.focusRequester(start) else Modifier,
            )
        }
    }
}

/** Список кроку: прокрутка до стартового рядка й початковий фокус на ньому. */
@Composable
private fun OptionList(
    startItem: Int,
    start: FocusRequester,
    modifier: Modifier,
    content: LazyListScope.() -> Unit,
) {
    val sp = TvShotTheme.spacing
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        listState.scrollToItem((startItem - 2).coerceAtLeast(0))
        start.requestInitialFocus()
    }
    val shade = scrollShadeColor()
    // Поле знизу під чип «ще N нижче» (LN-25.18), щоб рядок у фокусі не ховався під ним.
    EdgeFocusScroll(margin = MoreAboveReserve, endMargin = MoreBelowReserve) {
        Box(modifier) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize().scrollShade(shade, { listState.canScrollBackward }, { listState.canScrollForward }),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(sp.m),
                content = content,
            )
            MoreBelowCue(listState)
        }
    }
}

@Composable
private fun ListHead(crumb: String, title: String, text: String, note: String?) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    Column(Modifier.padding(start = 4.dp, end = 4.dp, bottom = sp.l), verticalArrangement = Arrangement.spacedBy(sp.m)) {
        TvText(crumb, style = t.meta, color = c.textMuted)
        TvText(title, style = t.headline)
        TvText(text, style = t.bodyS, color = c.textMuted)
        if (note != null) TvText(note, style = t.meta, color = c.text)
    }
}

/** Шапка й перемикач перед «Не показувати» на кроці 1; шапка перед «Уся область» на кроці 2. */
private const val STATE_HEADER_ITEMS = 2
private const val DISTRICT_HEADER_ITEMS = 1

@Composable
private fun OptionRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    hasChildren: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val c = TvShotTheme.colors
    val described = listOfNotNull(title, subtitle, if (selected) stringResource(R.string.alerts_selected) else null).joinToString(", ")
    SettingRow(
        title = title,
        subtitle = subtitle,
        contentDescription = described,
        onClick = onClick,
        modifier = modifier,
        trailing = { _ ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s)) {
                if (selected) TvIcon(TvIcons.Check, c.mid, size = 28.dp)
                if (hasChildren) TvIcon(TvIcons.Chevron, c.textMuted, size = 24.dp)
            }
        },
    )
}
