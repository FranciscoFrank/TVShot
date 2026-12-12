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
)

private val CoverSize = 400.dp
private val StripInset = 12.dp

/**
 * Радіо (макет Radio): зверху панель «зараз в ефірі» (обкладинка-заглушка, назва станції, назва з
 * ICY, керування), знизу смуга станцій. [snapshot] = `null`, поки жодну станцію не вмикали:
 * показується [selected]. Стартовий фокус: головна кнопка, якщо вже грає, інакше картка станції.
 */
@Composable
fun RadioScreen(
    selected: RadioStation,
    snapshot: RadioSnapshot?,
    actions: RadioActions,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    val playRequester = remember { FocusRequester() }
    val stationRequester = remember { FocusRequester() }
    val startOnPlay = remember { snapshot != null }
    BackHandler(onBack = actions.onBack)
    RequestInitialFocus(if (startOnPlay) playRequester else stationRequester)
    Column(
        modifier = modifier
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
            IconButton(TvIcons.Back, "Назад", actions.onBack)
            TvText("Радіо", style = t.display, maxLines = 1)
        }
        NowPlayingPanel(selected, snapshot, actions, playRequester, Modifier.weight(1f))
        StationStrip(selected, snapshot, actions, stationRequester)
    }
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
                TvText("${station.genre} · ТАВР Медіа", style = t.metaS, color = c.textMuted, maxLines = 1)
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
                TvText("MP3 · 128 кбіт/с", style = t.metaS, color = c.textMuted, maxLines = 1)
            }
            Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                if (phase == RadioPhase.Playing && snapshot.icyTitle != null) {
                    TvText("ЗАРАЗ В ЕФІРІ", style = t.label, color = c.textMuted, maxLines = 1)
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
                RoundControl(PlayerIcons.Previous, "Попередня станція", actions.onPrevious)
                RoundControl(
                    icon = if (phase == RadioPhase.Playing || phase == RadioPhase.Loading) PlayerIcons.Pause else PlayerIcons.Play,
                    contentDescription = radioPlayLabel(phase),
                    onClick = actions.onPlayPause,
                    primary = true,
                    size = 76.dp,
                    iconSize = 34.dp,
                    focusRequester = playRequester,
                )
                RoundControl(PlayerIcons.Next, "Наступна станція", actions.onNext)
            }
        }
    }
}

/** Повідомлення про помилку: токен `error` лише тут, на `errorSoft` (CLAUDE.md §4). */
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
            .semantics { contentDescription = "Помилка. $message" },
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
            .semantics { contentDescription = "Станція ${station.name}" },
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
    selected: RadioStation,
    snapshot: RadioSnapshot?,
    actions: RadioActions,
    startRequester: FocusRequester,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val stations = RadioStations.all
    val selectedIndex = RadioStations.indexOf(selected.slug)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 2).coerceAtLeast(0))
    Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.l)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TvText("СТАНЦІЇ ТАВР МЕДІА", style = t.label, color = c.textMuted, maxLines = 1)
            TvText("${selectedIndex + 1} / ${stations.size}", style = t.metaS, color = c.textMuted, maxLines = 1)
        }
        EdgeFocusScroll(margin = StripInset) {
            LazyRow(
                state = listState,
                contentPadding = PaddingValues(StripInset),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(stations, key = { it.slug }) { station ->
                    val current = station.slug == selected.slug
                    StationCard(
                        station = station,
                        current = current,
                        subtitle = stationCardSubtitle(station, selected, snapshot?.phase),
                        onClick = { actions.onStation(station) },
                        focusRequester = if (current) startRequester else null,
                    )
                }
            }
        }
    }
}

@Composable
private fun StationCard(
    station: RadioStation,
    current: Boolean,
    subtitle: String,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    TvFocusSurface(
        onClick = onClick,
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
