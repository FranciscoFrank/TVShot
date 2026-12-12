package com.tvshot.launcher.feature.radio

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.feature.player.PlayerIcons
import com.tvshot.launcher.feature.player.RoundControl

@Immutable
class RadioActions(
    val onBack: () -> Unit = {},
    val onStation: (RadioStation) -> Unit = {},
    val onPlayPause: () -> Unit = {},
    val onPrevious: () -> Unit = {},
    val onNext: () -> Unit = {},
    /** ÐÐ¾Ð´Ð°ÑÐ¸ ÑÑÐ°Ð½ÑÑÑ Ð·Ð° ÐºÐ»ÑÑÐµÐ¼ (Ð¿ÑÑÐ»Ñ Ð¿ÐµÑÐµÐ²ÑÑÐºÐ¸ Ð² Ð´ÑÐ°Ð»Ð¾Ð·Ñ). */
    val onAddStation: (String) -> Unit = {},
    val onRemoveStation: (RadioStation) -> Unit = {},
)

private val CoverSize = 400.dp
/**
 * Поле навколо смуги станцій для кільця (3 + 6 dp), масштабу 1.06 (до 9 dp по ширині картки) і тіні
 * (20 dp elevation донизу). Смуга виходить за безпечну зону на ці значення (вони менші за 72/56 dp),
 * а розкладка лишається вирівняною за нею: див. [bleed].
 */
private val StripSide = 28.dp
private val StripTop = 20.dp
private val StripBottom = 44.dp

/** Розширює вміст на [side]/[top]/[bottom] за межі батька, не змінюючи розмір, який бачить розкладка. */
private fun Modifier.bleed(side: Dp, top: Dp, bottom: Dp): Modifier = layout { measurable, constraints ->
    val s = side.roundToPx()
    val tp = top.roundToPx()
    val bt = bottom.roundToPx()
    val placeable = measurable.measure(
        constraints.copy(minWidth = 0, maxWidth = constraints.maxWidth + 2 * s, minHeight = 0),
    )
    layout(constraints.maxWidth, placeable.height - tp - bt) { placeable.place(-s, -tp) }
}

/**
 * Ð Ð°Ð´ÑÐ¾ (Ð¼Ð°ÐºÐµÑ Radio): Ð·Ð²ÐµÑÑÑ Ð¿Ð°Ð½ÐµÐ»Ñ Â«Ð·Ð°ÑÐ°Ð· Ð² ÐµÑÑÑÑÂ» (Ð¾Ð±ÐºÐ»Ð°Ð´Ð¸Ð½ÐºÐ°-Ð·Ð°Ð³Ð»ÑÑÐºÐ°, Ð½Ð°Ð·Ð²Ð° ÑÑÐ°Ð½ÑÑÑ, Ð½Ð°Ð·Ð²Ð° Ð·
 * ICY, ÐºÐµÑÑÐ²Ð°Ð½Ð½Ñ), Ð·Ð½Ð¸Ð·Ñ ÑÐ¼ÑÐ³Ð° ÑÑÐ°Ð½ÑÑÐ¹. [snapshot] = `null`, Ð¿Ð¾ÐºÐ¸ Ð¶Ð¾Ð´Ð½Ñ ÑÑÐ°Ð½ÑÑÑ Ð½Ðµ Ð²Ð¼Ð¸ÐºÐ°Ð»Ð¸:
 * Ð¿Ð¾ÐºÐ°Ð·ÑÑÑÑÑÑ [selected]. Ð¡ÑÐ°ÑÑÐ¾Ð²Ð¸Ð¹ ÑÐ¾ÐºÑÑ: Ð³Ð¾Ð»Ð¾Ð²Ð½Ð° ÐºÐ½Ð¾Ð¿ÐºÐ°, ÑÐºÑÐ¾ Ð²Ð¶Ðµ Ð³ÑÐ°Ñ, ÑÐ½Ð°ÐºÑÐµ ÐºÐ°ÑÑÐºÐ° ÑÑÐ°Ð½ÑÑÑ.
 */
@Composable
fun RadioScreen(
    selected: RadioStation,
    snapshot: RadioSnapshot?,
    actions: RadioActions,
    modifier: Modifier = Modifier,
    stations: List<RadioStation> = RadioStations.all,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    val playRequester = remember { FocusRequester() }
    val stationRequester = remember { FocusRequester() }
    val startOnPlay = remember { snapshot != null }
    val addRequester = remember { FocusRequester() }
    var dialog by remember { mutableStateOf<RadioDialog?>(null) }
    var pendingFocus by remember { mutableStateOf<FocusRequester?>(null) }
    val closeDialog = { restore: FocusRequester ->
        dialog = null
        pendingFocus = restore
    }
    BackHandler(enabled = dialog == null, onBack = actions.onBack)
    RequestInitialFocus(if (startOnPlay) playRequester else stationRequester)
    Box(modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        Row(
            Modifier.height(72.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            IconButton(TvIcons.Back, "ÐÐ°Ð·Ð°Ð´", actions.onBack)
            TvText("Ð Ð°Ð´ÑÐ¾", style = t.display, maxLines = 1)
        }
        NowPlayingPanel(selected, snapshot, actions, playRequester, Modifier.weight(1f))
        StationStrip(
            stations, selected, snapshot, actions, stationRequester, addRequester,
            onAdd = { dialog = RadioDialog.Add },
            onMenu = { dialog = RadioDialog.Menu(it) },
        )
    }
    when (val d = dialog) {
        null -> Unit
        RadioDialog.Add -> AddStationDialog(
            existing = stations,
            onAdd = { key ->
                actions.onAddStation(key)
                closeDialog(addRequester)
            },
            onDismiss = { closeDialog(addRequester) },
        )
        is RadioDialog.Menu -> StationMenuDialog(
            station = d.station,
            onRemove = {
                actions.onRemoveStation(d.station)
                closeDialog(stationRequester)
            },
            onDismiss = { closeDialog(stationRequester) },
        )
    }
    }
    RestoreFocus(dialog == null, pendingFocus) { pendingFocus = null }
}

@Composable
private fun NowPlayingPanel(
    station: RadioStation,
    snapshot: RadioSnapshot?,
    actions: RadioActions,
    playRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val phase = snapshot?.phase
    val failed = phase == RadioPhase.Error
    val shape = RoundedCornerShape(Radii.cardLarge)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(TvShotTheme.spacing.xxl),
        horizontalArrangement = Arrangement.spacedBy(56.dp),
    ) {
        Column(Modifier.width(CoverSize), verticalArrangement = Arrangement.spacedBy(28.dp)) {
            CoverPlaceholder(station)
            Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGapLarge)) {
                TvText(station.name, style = t.displayL, maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvText("${station.genre} Â· Ð¢ÐÐÐ  ÐÐµÐ´ÑÐ°", style = t.metaS, color = c.textMuted, maxLines = 1)
            }
        }
        Box(Modifier.width(2.dp).fillMaxHeight().background(c.outline, RoundedCornerShape(1.dp)))
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvText(
                    radioBadge(phase),
                    style = t.label,
                    color = if (failed) c.error else c.onStrong,
                    modifier = Modifier
                        .background(if (failed) c.errorSoft else c.strong, RoundedCornerShape(Radii.chip))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    maxLines = 1,
                )
                TvText("MP3 Â· 128 ÐºÐ±ÑÑ/Ñ", style = t.metaS, color = c.textMuted, maxLines = 1)
            }
            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                if (phase == RadioPhase.Playing && snapshot.icyTitle != null) {
                    TvText("ÐÐÐ ÐÐ Ð ÐÐ¤ÐÐ Ð", style = t.label, color = c.textMuted, maxLines = 1)
                }
                TvText(
                    radioHeadline(phase, snapshot?.icyTitle),
                    style = t.displayL,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (failed && snapshot?.error != null) ErrorNote(snapshot.error)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                RoundControl(PlayerIcons.Previous, "ÐÐ¾Ð¿ÐµÑÐµÐ´Ð½Ñ ÑÑÐ°Ð½ÑÑÑ", actions.onPrevious)
                RoundControl(
                    icon = if (phase == RadioPhase.Playing || phase == RadioPhase.Loading) PlayerIcons.Pause else PlayerIcons.Play,
                    contentDescription = radioPlayLabel(phase),
                    onClick = actions.onPlayPause,
                    primary = true,
                    size = 76.dp,
                    iconSize = 34.dp,
                    focusRequester = playRequester,
                )
                RoundControl(PlayerIcons.Next, "ÐÐ°ÑÑÑÐ¿Ð½Ð° ÑÑÐ°Ð½ÑÑÑ", actions.onNext)
            }
        }
    }
}

/** ÐÐ¾Ð²ÑÐ´Ð¾Ð¼Ð»ÐµÐ½Ð½Ñ Ð¿ÑÐ¾ Ð¿Ð¾Ð¼Ð¸Ð»ÐºÑ: ÑÐ¾ÐºÐµÐ½ `error` Ð»Ð¸ÑÐµ ÑÑÑ, Ð½Ð° `errorSoft` (CLAUDE.md Â§4). */
@Composable
private fun ErrorNote(message: String) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(Radii.tileSmall)
    TvText(
        message,
        style = TvShotTheme.typography.bodyL,
        color = c.error,
        modifier = Modifier
            .fillMaxWidth()
            .background(c.errorSoft, shape)
            .border(2.dp, c.error, shape)
            .padding(horizontal = 28.dp, vertical = 20.dp)
            .semantics { contentDescription = "ÐÐ¾Ð¼Ð¸Ð»ÐºÐ°. $message" },
    )
}

@Composable
private fun CoverPlaceholder(station: RadioStation) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Box(
        Modifier
            .size(CoverSize)
            .background(c.surfaceMuted, RoundedCornerShape(30.dp))
            .semantics { contentDescription = "Ð¡ÑÐ°Ð½ÑÑÑ ${station.name}" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2, size.height / 2)
            val k = size.width / 400f
            drawCircle(c.mid, 168f * k, center)
            for (r in 70..150 step 20) {
                drawCircle(c.surfaceMuted.copy(alpha = 0.55f), r * k, center, style = Stroke(1.5f * k))
            }
            drawCircle(c.surface, 48f * k, center)
            drawCircle(c.strong, 7f * k, center)
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .size(76.dp)
                .background(c.strong, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            TvText(station.mono, style = t.metric, color = c.onStrong, maxLines = 1)
        }
    }
}

@Composable
private fun StationStrip(
    stations: List<RadioStation>,
    selected: RadioStation,
    snapshot: RadioSnapshot?,
    actions: RadioActions,
    startRequester: FocusRequester,
    addRequester: FocusRequester,
    onAdd: () -> Unit,
    onMenu: (RadioStation) -> Unit,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val selectedIndex = indexIn(stations, selected.slug)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 2).coerceAtLeast(0))
    Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TvText("СТАНЦІЇ ТАВР МЕДІА", style = t.label, color = c.textMuted, maxLines = 1)
            TvText("${selectedIndex + 1} / ${stations.size}", style = t.metaS, color = c.textMuted, maxLines = 1)
        }
        EdgeFocusScroll(margin = StripSide) {
            LazyRow(
                modifier = Modifier.bleed(StripSide, StripTop, StripBottom),
                state = listState,
                contentPadding = PaddingValues(start = StripSide, end = StripSide, top = StripTop, bottom = StripBottom),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(stations, key = { it.slug }) { station ->
                    val current = station.slug == selected.slug
                    StationCard(
                        station = station,
                        current = current,
                        subtitle = stationCardSubtitle(station, selected, snapshot?.phase),
                        onClick = { actions.onStation(station) },
                        onLongClick = if (station.custom) ({ onMenu(station) }) else null,
                        focusRequester = if (current) startRequester else null,
                    )
                }
                item(key = "add-station") { AddStationCard(onAdd, addRequester) }
            }
        }
    }
}

/** Завершальна картка «Додати станцію»: вигляд плитки «Закріпити» (прозора, рамка `soft`, плашка з плюсом). */
@Composable
private fun AddStationCard(onClick: () -> Unit, focusRequester: FocusRequester) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = "Додати станцію",
        modifier = Modifier.size(300.dp, 104.dp),
        radius = Radii.tileSmall,
        restColor = Color.Transparent,
        restBorder = c.soft,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        Row(
            Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(60.dp)
                    .background(if (focused) c.mid else c.surfaceMuted, RoundedCornerShape(Radii.plate)),
                contentAlignment = Alignment.Center,
            ) {
                TvIcon(TvIcons.Plus, if (focused) c.onStrong else c.text, size = 28.dp)
            }
            TvText(
                "Додати станцію",
                style = TvShotTheme.typography.bodyStrong,
                color = if (focused) c.onStrong else c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StationCard(
    station: RadioStation,
    current: Boolean,
    subtitle: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    focusRequester: FocusRequester?,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    TvFocusSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        contentDescription = "${station.name}, $subtitle",
        modifier = Modifier.size(300.dp, 104.dp),
        radius = Radii.tileSmall,
        restBorder = if (current) c.strong else c.outline,
        focusRequester = focusRequester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        Row(
            Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier
                    .size(60.dp)
                    .background(if (current || focused) c.mid else c.surfaceMuted, RoundedCornerShape(Radii.plate)),
                contentAlignment = Alignment.Center,
            ) {
                TvText(
                    station.mono,
                    style = t.metaStrong,
                    color = if (current || focused) c.onStrong else c.text,
                    maxLines = 1,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                TvText(
                    station.name,
                    style = t.bodyStrong,
                    color = if (focused) c.onStrong else c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TvText(subtitle, style = t.metaS, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1)
            }
        }
    }
}
