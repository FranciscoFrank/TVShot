package com.tvshot.launcher.feature.radio

import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.R
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.tvshot.launcher.core.design.Segmented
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
    /** Додати станцію за ключем (після перевірки в діалозі). */
    val onAddStation: (String) -> Unit = {},
    val onRemoveStation: (RadioStation) -> Unit = {},
    val onTab: (RadioTab) -> Unit = {},
    /** Додати станцію в обране чи прибрати з нього. */
    val onToggleFavorite: (RadioStation) -> Unit = {},
    /** Таймер сну (LN-27.7): кожне OK — наступний варіант 30 / 60 / 90 хв, далі вимкнено. */
    val onSleepTimer: () -> Unit = {},
    /** «Кліп» (LN-31.3): відкрити відео треку в SmartTube. */
    val onClip: (TrackEntry) -> Unit = {},
)

private val CoverSize = 400.dp
/**
 * Поле навколо смуги станцій для кільця (3 + 6 dp), масштабу 1.06 (до 9 dp по ширині картки) і тіні
 * (20 dp elevation донизу, з боків розмивається ще на ~30 dp). Смуга виходить за безпечну зону на ці значення (вони менші за 72/56 dp),
 * а розкладка лишається вирівняною за нею: див. [bleed].
 */
private val StripSide = 64.dp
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
 * Радіо (макет Radio): зверху вкладки «Усі станції / Обране / Нещодавні» і панель «зараз в ефірі»
 * (обкладинка-заглушка, назва станції, трек з o.tavr.media або ICY, керування, «Нещодавно грало»),
 * знизу смуга станцій вибраної вкладки. [snapshot] = `null`, поки жодну станцію не вмикали:
 * показується [selected]. Стартовий фокус: головна кнопка, якщо вже грає, інакше картка станції.
 */
@Composable
fun RadioScreen(
    selected: RadioStation,
    snapshot: RadioSnapshot?,
    actions: RadioActions,
    modifier: Modifier = Modifier,
    stations: List<RadioStation> = RadioStations.all,
    tab: RadioTab = RadioTab.All,
    shown: List<RadioStation> = stations,
    favorites: Set<String> = emptySet(),
    onAir: OnAir? = null,
    elapsed: String? = null,
    /** «ще 42 хв», коли таймер сну активний; `null` — таймера немає. */
    sleepTimerText: String? = null,
    /** Трек, чий кліп можна відкрити; `null` ховає кнопку «Кліп». */
    clipTrack: TrackEntry? = null,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    val playRequester = remember { FocusRequester() }
    val stationRequester = remember { FocusRequester() }
    val tabRequester = remember { FocusRequester() }
    val startOnPlay = remember { snapshot != null }
    val addRequester = remember { FocusRequester() }
    var dialog by remember { mutableStateOf<RadioDialog?>(null) }
    var pendingFocus by remember { mutableStateOf<FocusRequester?>(null) }
    /** Станція, чиє меню відкривали: після закриття фокус повертається на її картку. */
    var menuSlug by remember { mutableStateOf<String?>(null) }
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
            Modifier.fillMaxWidth().height(72.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                IconButton(TvIcons.Back, stringResource(R.string.radio_back), actions.onBack)
                TvText(stringResource(R.string.radio_title), style = t.display, maxLines = 1)
            }
            Segmented(
                options = RadioTab.entries.map { stringResource(it.label) },
                selectedIndex = tab.ordinal,
                onSelect = { actions.onTab(RadioTab.entries[it]) },
                contentDescription = stringResource(R.string.radio_tabs_description),
                focusRequester = tabRequester,
            )
        }
        NowPlayingPanel(
            station = selected,
            snapshot = snapshot,
            actions = actions,
            playRequester = playRequester,
            favorite = selected.slug in favorites,
            onAir = onAir,
            elapsed = elapsed,
            sleepTimerText = sleepTimerText,
            clipTrack = clipTrack,
            modifier = Modifier.weight(1f),
        )
        StationStrip(
            tab = tab,
            stations = shown,
            selected = selected,
            snapshot = snapshot,
            favorites = favorites,
            actions = actions,
            startRequester = stationRequester,
            focusSlug = menuSlug ?: selected.slug,
            addRequester = addRequester,
            onAdd = { dialog = RadioDialog.Add },
            onMenu = {
                menuSlug = it.slug
                dialog = RadioDialog.Menu(it)
            },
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
        is RadioDialog.Menu -> {
            val isFavorite = d.station.slug in favorites
            StationMenuDialog(
                station = d.station,
                favorite = isFavorite,
                onToggleFavorite = {
                    actions.onToggleFavorite(d.station)
                    // У «Обраному» картка зникає, тож фокус іде на вкладки.
                    closeDialog(if (tab == RadioTab.Favorites && isFavorite) tabRequester else stationRequester)
                },
                onRemove = {
                    actions.onRemoveStation(d.station)
                    closeDialog(if (tab == RadioTab.All) stationRequester else tabRequester)
                },
                onDismiss = { closeDialog(stationRequester) },
            )
        }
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
    favorite: Boolean,
    onAir: OnAir?,
    elapsed: String?,
    sleepTimerText: String?,
    clipTrack: TrackEntry?,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val phase = snapshot?.phase
    val failed = phase == RadioPhase.Error
    val live = phase == RadioPhase.Playing
    val track = if (live) onAir?.current else null
    val stationBreak = live && onAir?.isStationBreak == true
    val recent = onAir?.recent.orEmpty()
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
                TvText(stringResource(R.string.radio_station_line, stationGenre(station).asString()), style = t.metaS, color = c.textMuted, maxLines = 1)
            }
        }
        Box(Modifier.width(2.dp).fillMaxHeight().background(c.outline, RoundedCornerShape(1.dp)))
        Row(Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(40.dp)) {
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                TvText(
                    radioBadge(phase).asString(),
                    style = t.label,
                    color = if (failed) c.error else c.onStrong,
                    modifier = Modifier
                        .background(if (failed) c.errorSoft else c.strong, RoundedCornerShape(Radii.chip))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    maxLines = 1,
                )
                TvText(stringResource(R.string.radio_stream_quality), style = t.metaS, color = c.textMuted, maxLines = 1)
            }
            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                if (live && (track != null || stationBreak || snapshot.icyTitle != null)) {
                    TvText(stringResource(R.string.radio_now_on_air), style = t.label, color = c.textMuted, maxLines = 1)
                }
                when {
                    track != null -> {
                        TvText(track.song, style = t.displayL, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        TvText(track.singer, style = t.bodyL, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (elapsed != null) ElapsedRow(elapsed)
                    }
                    stationBreak -> {
                        TvText(stringResource(R.string.radio_station_break, station.name), style = t.displayL, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        TvText(stringResource(R.string.radio_between_songs), style = t.bodyL, color = c.textMuted, maxLines = 1)
                    }
                    else -> TvText(
                        radioHeadline(phase, snapshot?.icyTitle).asString(),
                        style = t.displayL,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (failed && snapshot.error != null) ErrorNote(snapshot.error.asString())
            }
            Column(verticalArrangement = Arrangement.spacedBy(26.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RoundControl(PlayerIcons.Previous, stringResource(R.string.radio_previous_station), actions.onPrevious)
                    RoundControl(
                        icon = if (phase == RadioPhase.Playing || phase == RadioPhase.Loading) PlayerIcons.Pause else PlayerIcons.Play,
                        contentDescription = radioPlayLabel(phase).asString(),
                        onClick = actions.onPlayPause,
                        primary = true,
                        size = 76.dp,
                        iconSize = 34.dp,
                        focusRequester = playRequester,
                    )
                    RoundControl(PlayerIcons.Next, stringResource(R.string.radio_next_station), actions.onNext)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FavoritePill(favorite, station.name) { actions.onToggleFavorite(station) }
                    SleepTimerPill(sleepTimerText, actions.onSleepTimer)
                    if (clipTrack != null) ClipPill(clipTrack) { actions.onClip(clipTrack) }
                }
            }
        }
        if (recent.isNotEmpty()) RecentlyPlayed(recent)
        }
    }
}

/** Кнопка «В обране» / «В обраному» (макет Radio): залите серце й рамка `strong`, коли станція вже в обраному. */
@Composable
private fun FavoritePill(favorite: Boolean, stationName: String, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(
            if (favorite) R.string.radio_favorite_remove_description else R.string.radio_favorite_add_description,
            stationName,
        ),
        modifier = Modifier.height(60.dp),
        radius = 30.dp,
        scale = 1.04f,
        restColor = if (favorite) Color.Transparent else c.surfaceMuted,
        restBorder = if (favorite) c.strong else null,
        shadowElevation = 12.dp,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val tint = if (focused) c.onStrong else c.text
        Row(
            Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TvIcon(if (favorite) RadioIcons.HeartFilled else RadioIcons.Heart, tint, size = 26.dp)
            TvText(stringResource(if (favorite) R.string.radio_favorite_on else R.string.radio_favorite_off), style = TvShotTheme.typography.bodyS, color = tint, maxLines = 1)
        }
    }
}

/**
 * Кнопка «Таймер сну» (макет Radio, LN-27.7) поряд з «В обране». Активний таймер показує залишок
 * і рамку `strong`, як вибране обране. Сам таймер спільний з діалогом живлення (LN-14.7).
 */
@Composable
private fun SleepTimerPill(left: String?, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    val active = left != null
    val description = if (left != null) stringResource(R.string.radio_sleep_description_active, left) else stringResource(R.string.radio_sleep_description_idle)
    TvFocusSurface(
        onClick = onClick,
        contentDescription = description,
        modifier = Modifier.height(60.dp),
        radius = 30.dp,
        scale = 1.04f,
        restColor = if (active) Color.Transparent else c.surfaceMuted,
        restBorder = if (active) c.strong else null,
        shadowElevation = 12.dp,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val tint = if (focused) c.onStrong else c.text
        Row(
            Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TvIcon(com.tvshot.launcher.feature.home.ShellIcons.Timer, tint, size = 26.dp)
            TvText(left ?: stringResource(R.string.radio_sleep_label), style = TvShotTheme.typography.bodyS, color = tint, maxLines = 1)
        }
    }
}

/** Кнопка «Кліп» (макет Radio, LN-31.3): відкриває відео треку в SmartTube. Є лише коли знайдено обробник і id валідний. */
@Composable
private fun ClipPill(track: TrackEntry, onClick: () -> Unit) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.radio_clip_description, track.song, track.singer),
        modifier = Modifier.height(60.dp),
        radius = 30.dp,
        scale = 1.04f,
        restColor = c.surfaceMuted,
        shadowElevation = 12.dp,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val tint = if (focused) c.onStrong else c.text
        Row(
            Modifier.padding(horizontal = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TvIcon(RadioIcons.Clip, tint, size = 26.dp)
            TvText(stringResource(R.string.radio_clip), style = TvShotTheme.typography.bodyS, color = tint, maxLines = 1)
        }
    }
}

/** Лічильник «зіграно» зі смугою без заповнення: тривалість невідома (RadioStates, стан 2). */
@Composable
private fun ElapsedRow(elapsed: String) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val description = stringResource(R.string.radio_elapsed_description, elapsed)
    Row(
        Modifier.padding(top = 6.dp).semantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        TvText(elapsed, style = t.metricS, maxLines = 1)
        val bars = remember { intArrayOf(10, 18, 26, 14, 32, 22, 40, 28, 16, 34, 24, 12, 30, 38, 20, 26, 14, 36, 22, 30) }
        val muted = c.outline
        Canvas(Modifier.size(width = (bars.size * 11 - 5).dp, height = 44.dp)) {
            bars.forEachIndexed { i, h ->
                drawRoundRect(
                    color = muted,
                    topLeft = Offset(i * 11.dp.toPx(), (size.height - h.dp.toPx()) / 2),
                    size = androidx.compose.ui.geometry.Size(6.dp.toPx(), h.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                )
            }
        }
        TvText("—:—", style = t.metaL, color = c.textMuted, maxLines = 1)
    }
}

/** «Нещодавно грало» (макет Radio): до п'яти попередніх треків станції з часом початку. */
@Composable
private fun RecentlyPlayed(entries: List<TrackEntry>) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        Modifier
            .width(420.dp)
            .fillMaxHeight()
            .background(c.bg, RoundedCornerShape(26.dp))
            .padding(start = 28.dp, end = 28.dp, top = 28.dp, bottom = 12.dp),
    ) {
        TvText(stringResource(R.string.radio_recent_title), style = t.label, color = c.textMuted, maxLines = 1)
        Spacer(Modifier.height(14.dp))
        entries.forEach { e ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(c.outline))
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "${e.song}, ${e.singer}, ${e.time}" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.size(46.dp).background(c.surfaceMuted, RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TvText(e.song, style = t.titleS, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TvText(e.singer, style = t.bodyXS, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TvText(e.time, style = t.metaS, color = c.textMuted, maxLines = 1)
            }
        }
    }
}

/** Повідомлення про помилку: токен `error` лише тут, на `errorSoft` (CLAUDE.md §4). */
@Composable
private fun ErrorNote(message: String) {
    val c = TvShotTheme.colors
    val shape = RoundedCornerShape(Radii.tileSmall)
    val description = stringResource(R.string.radio_error_description, message)
    TvText(
        message,
        style = TvShotTheme.typography.bodyL,
        color = c.error,
        modifier = Modifier
            .fillMaxWidth()
            .background(c.errorSoft, shape)
            .border(2.dp, c.error, shape)
            .padding(horizontal = 28.dp, vertical = 20.dp)
            .semantics { contentDescription = description },
    )
}

@Composable
private fun CoverPlaceholder(station: RadioStation) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val description = stringResource(R.string.radio_station_description, station.name)
    Box(
        Modifier
            .size(CoverSize)
            .background(c.surfaceMuted, RoundedCornerShape(30.dp))
            .semantics { contentDescription = description },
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
    tab: RadioTab,
    stations: List<RadioStation>,
    selected: RadioStation,
    snapshot: RadioSnapshot?,
    favorites: Set<String>,
    actions: RadioActions,
    startRequester: FocusRequester,
    focusSlug: String,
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
            TvText(
                if (tab == RadioTab.All) stringResource(R.string.radio_strip_title) else stringResource(tab.label).uppercase(),
                style = t.label,
                color = c.textMuted,
                maxLines = 1,
            )
            if (stations.isNotEmpty()) {
                TvText(RadioLists.counter(stations, selected.slug), style = t.metaS, color = c.textMuted, maxLines = 1)
            }
        }
        if (stations.isEmpty() && tab != RadioTab.All) {
            EmptyTab(tab)
        } else {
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
                            favorite = station.slug in favorites,
                            subtitle = stationCardSubtitle(station, selected, snapshot?.phase).asString(),
                            onClick = { actions.onStation(station) },
                            onLongClick = { onMenu(station) },
                            focusRequester = if (station.slug == focusSlug) startRequester else null,
                        )
                    }
                    if (tab == RadioTab.All) item(key = "add-station") { AddStationCard(onAdd, addRequester) }
                }
            }
        }
    }
}

/** Порожня вкладка «Обране» чи «Нещодавні»: пояснення замість смуги (фокусних елементів немає). */
@Composable
private fun EmptyTab(tab: RadioTab) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(Radii.tileSmall)
    val title = RadioLists.emptyTitle(tab).asString()
    val hint = RadioLists.emptyHint(tab).asString()
    val description = stringResource(R.string.radio_empty_description, title, hint)
    Row(
        Modifier
            .fillMaxWidth()
            .height(104.dp)
            .border(2.dp, c.outline, shape)
            .padding(horizontal = 28.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = description
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        TvText(title, style = t.title, maxLines = 1)
        TvText(hint, style = t.body, color = c.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Завершальна картка «Додати станцію»: вигляд плитки «Закріпити» (прозора, рамка `soft`, плашка з плюсом). */
@Composable
private fun AddStationCard(onClick: () -> Unit, focusRequester: FocusRequester) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = stringResource(R.string.radio_add_station),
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
                stringResource(R.string.radio_add_station),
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
    favorite: Boolean,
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
        contentDescription = stringResource(
            if (favorite) R.string.radio_station_card_favorite else R.string.radio_station_card,
            station.name,
            subtitle,
        ),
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
            Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
                TvText(
                    station.name,
                    style = t.bodyStrong,
                    color = if (focused) c.onStrong else c.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TvText(subtitle, style = t.metaS, color = if (focused) c.onStrongMuted else c.textMuted, maxLines = 1)
            }
            if (favorite) TvIcon(RadioIcons.HeartFilled, if (focused) c.onStrong else c.mid, size = 20.dp)
        }
    }
}
