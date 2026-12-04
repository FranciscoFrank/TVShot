package com.tvshot.launcher.feature.media

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.IconButton
import com.tvshot.launcher.core.design.Segmented
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.VerticalDivider
import com.tvshot.launcher.feature.player.MiniPlayer
import com.tvshot.launcher.core.design.RequestInitialFocus

private val FilterLabels: List<String> = MediaFilter.entries.map { it.label }

/** Поле під кільце фокуса, масштаб 1.05 і тінь: сітка обрізає вміст за своїми межами. */
private val GridMargin = 28.dp

/**
 * Браузер медіа (макет Media): шапка з фільтрами, сайдбар «Накопичувачі / Мережа»,
 * хлібні крихти й сітка карток 4 колонки, знизу міні-плеєр.
 *
 * Фокус: стартово перша картка (інакше вибране джерело). Сайдбар і сітка мають `focusRestorer`,
 * тож ←/→ між ними повертає в останній елемент групи. ↑ з першого ряду веде до фільтрів.
 */
@Composable
fun MediaScreen(
    state: MediaUiState,
    actions: MediaActions,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val sp = TvShotTheme.spacing
    val firstItem = remember { FocusRequester() }
    val selectedSource = remember { FocusRequester() }
    val titleStyle = remember(t) { t.titleL.copy(fontSize = 44.sp, lineHeight = 52.sp) }

    BackHandler(onBack = actions.onBack)
    RequestInitialFocus(if (state.items.isNotEmpty()) firstItem else selectedSource)

    Column(
        modifier = modifier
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                IconButton(TvIcons.Back, "Назад", actions.onBack)
                TvText("Медіа", style = titleStyle)
            }
            Segmented(
                options = FilterLabels,
                selectedIndex = state.filter.ordinal,
                onSelect = { actions.onFilter(MediaFilter.entries[it]) },
                contentDescription = "Фільтр медіа",
            )
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sp.xxl)) {
            Sidebar(state, actions, selectedSource)
            VerticalDivider()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(sp.xl)) {
                Row(
                    Modifier.fillMaxWidth().height(40.dp).padding(horizontal = GridMargin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Breadcrumbs(state.breadcrumbs, Modifier.weight(1f))
                    TvText(state.summary, style = t.meta, color = c.textMuted, maxLines = 1)
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (state.items.isEmpty()) {
                        TvText(state.emptyText, Modifier.align(Alignment.Center), style = t.title, color = c.textMuted)
                    } else {
                        ItemGrid(state, actions, firstItem)
                    }
                }
                if (state.miniPlayer != null) {
                    MiniPlayer(state.miniPlayer, actions.onMiniPlayPause, actions.onMiniNext)
                }
            }
        }
    }
}

@Composable
private fun Sidebar(state: MediaUiState, actions: MediaActions, selectedSource: FocusRequester) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        Modifier.width(400.dp).focusRestorer(selectedSource),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        TvText(
            "Накопичувачі",
            Modifier.padding(start = 4.dp, bottom = 6.dp),
            style = t.label,
            color = c.textMuted,
            uppercase = true,
        )
        state.sources.forEach { source ->
            val selected = source.id == state.selectedSourceId
            SourceCard(
                source = source,
                selected = selected,
                onClick = { actions.onSource(source.id) },
                focusRequester = if (selected) selectedSource else null,
            )
        }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.panel, RoundedCornerShape(24.dp))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TvText("Мережа", style = t.label, color = c.text, uppercase = true)
                TvText("DLNA · SMB", style = t.meta, color = c.textMuted)
            }
            state.network.forEach { n ->
                NetworkRow(n, onClick = { actions.onNetworkSource(n.id) })
            }
            AddNetworkButton(actions.onAddNetwork)
        }
    }
}

@Composable
private fun ItemGrid(state: MediaUiState, actions: MediaActions, firstItem: FocusRequester) {
    val firstId = state.items.first().id
    EdgeFocusScroll(margin = GridMargin) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            modifier = Modifier.fillMaxSize().focusRestorer(firstItem),
            contentPadding = PaddingValues(GridMargin),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            items(state.items, key = { it.id }) { item ->
                MediaCard(
                    item = item,
                    onClick = { actions.onItem(item.id) },
                    onLongClick = { actions.onItemMenu(item.id) },
                    focusRequester = if (item.id == firstId) firstItem else null,
                )
            }
        }
    }
}

@Composable
private fun MediaDemo(mode: ThemeMode, filter: MediaFilter = MediaFilter.Video) {
    TvShotTheme(mode = mode) {
        MediaScreen(fakeMediaState(filter), MediaActions.Noop)
    }
}

@Preview(name = "Media light", widthDp = 1920, heightDp = 1080)
@Composable
private fun MediaLightPreview() = MediaDemo(ThemeMode.Light)

@Preview(name = "Media dark", widthDp = 1920, heightDp = 1080)
@Composable
private fun MediaDarkPreview() = MediaDemo(ThemeMode.Dark, MediaFilter.All)
