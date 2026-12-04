package com.tvshot.launcher.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import kotlinx.coroutines.launch

/** Дії головного екрана (лямбди стабільні: не захоплюють змінного стану). */
internal class HomeActions(
    val onTile: (HomeTile) -> Unit,
    val onApp: (AppEntry) -> Unit,
    val onGridFocused: (AppEntry) -> Unit,
    val onPinLast: () -> Unit,
    val onNetwork: () -> Unit,
    val onUsb: () -> Unit,
    val onSettings: () -> Unit,
    val onFocusKey: (String) -> Unit,
)

private val SidePadding = 72.dp

/** Поле під кільце фокуса, масштаб і тінь: списки обрізають вміст за своїми межами. */
private val FocusMargin = 28.dp

/**
 * Головний екран (LN-2.3–2.5): верхня панель, рядок «Головне», сітка «Усі застосунки».
 * Знизу зарезервовано місце під рядок стану (LN-2.9, 76 dp + відступ).
 *
 * Фокус детермінований: кожна група (панель, рядок, сітка) має `focusRestorer`, тож перехід
 * ↑/↓ між групами завжди веде в останній сфокусований елемент групи (або в її перший).
 */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    topBar: TopBarState,
    loader: AppImageLoader,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    /** Точка монтування LN-2.8 (HomeBackground): повноекранний шар під усім вмістом. */
    background: @Composable BoxScope.() -> Unit = {},
    /** Точка монтування LN-2.9 (StatusBar): рядок стану 76 dp, по центру, не фокусується. */
    statusRow: @Composable BoxScope.() -> Unit = {},
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    val networkRequester = remember { FocusRequester() }
    val firstPinned = remember { FocusRequester() }
    val firstGrid = remember { FocusRequester() }
    var initialDone by rememberSaveable { mutableStateOf(false) }

    // Стартовий фокус: перша закріплена плитка, інакше перший застосунок сітки (CLAUDE.md §5).
    val target = when {
        state.pinned.isNotEmpty() -> firstPinned
        state.apps.isNotEmpty() -> firstGrid
        else -> null
    }
    val ready = state.loaded && state.pinsReady
    LaunchedEffect(ready, target != null) {
        if (ready && !initialDone && target != null) {
            repeat(5) {
                if (runCatching { target.requestFocus() }.getOrDefault(false)) {
                    initialDone = true
                    return@LaunchedEffect
                }
                withFrameNanos { }
            }
        }
    }

    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    // Коли фокус повертається в «Головне», сітка показується з першого ряду.
    val onPinnedFocused = remember(gridState, scope) {
        { scope.launch { gridState.scrollToItem(0) }; Unit }
    }

    EdgeFocusScroll(margin = FocusMargin) {
        Box(modifier = modifier.fillMaxSize().background(c.bg)) {
            background()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = sp.safeVertical),
            ) {
                Box(Modifier.padding(horizontal = SidePadding)) {
                    TopBar(
                        state = topBar,
                        networkRequester = networkRequester,
                        onFocusKey = actions.onFocusKey,
                        onNetwork = actions.onNetwork,
                        onUsb = actions.onUsb,
                        onSettings = actions.onSettings,
                    )
                }
                Spacer(Modifier.height(12.dp))
                SectionLabel("Головне")
                Spacer(Modifier.height(18.dp))
                PinnedRow(state.pinned, loader, firstPinned, actions, onPinnedFocused)
                Spacer(Modifier.height(12.dp))
                SectionLabel("Усі застосунки")
                AppGrid(state.apps, loader, firstGrid, gridState, actions, Modifier.weight(1f))
                Spacer(Modifier.height(sp.m))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(76.dp)
                        .padding(horizontal = SidePadding),
                    content = statusRow,
                )
                Spacer(Modifier.height(sp.safeVertical))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    TvText(
        text,
        modifier = Modifier.padding(horizontal = SidePadding),
        style = TvShotTheme.typography.label,
        color = TvShotTheme.colors.textMuted,
        uppercase = true,
    )
}

@Composable
private fun PinnedRow(
    pinned: List<HomeTile>,
    loader: AppImageLoader,
    first: FocusRequester,
    actions: HomeActions,
    onFocused: () -> Unit,
) {
    // Вертикальний відступ дає місце кільцю, scale і тіні (список обрізає вміст за межами).
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .focusRestorer(first)
            .onFocusChanged { if (it.hasFocus) onFocused() },
        contentPadding = PaddingValues(horizontal = SidePadding, vertical = FocusMargin),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        items(pinned, key = { it.key }) { tile ->
            val requester = if (tile === pinned.first()) first else null
            val focusMod = Modifier.onFocusChanged { if (it.hasFocus) actions.onFocusKey(tile.key) }
            when (tile) {
                is HomeTile.App -> AppTile(
                    entryIn = tile.entry,
                    large = true,
                    loader = loader,
                    onClick = { actions.onTile(tile) },
                    modifier = focusMod,
                    focusRequester = requester,
                )
                is HomeTile.Builtin -> BuiltinTile(
                    id = tile.id,
                    onClick = { actions.onTile(tile) },
                    modifier = focusMod,
                    focusRequester = requester,
                )
            }
        }
    }
}

/**
 * Сітка 8 колонок. Ледача: застосунків десятки, а видно ~2 ряди; ледача сітка компонує й
 * вантажить зображення лише для видимих рядків (ключі за пакетом).
 */
@Composable
private fun AppGrid(
    apps: List<AppEntry>,
    loader: AppImageLoader,
    first: FocusRequester,
    state: LazyGridState,
    actions: HomeActions,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(8),
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .focusRestorer(first),
        contentPadding = PaddingValues(horizontal = SidePadding, vertical = FocusMargin),
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        items(apps, key = { it.packageName }) { app ->
            AppTile(
                entryIn = app,
                large = false,
                loader = loader,
                onClick = { actions.onApp(app) },
                modifier = Modifier.onFocusChanged {
                    if (it.hasFocus) {
                        actions.onFocusKey("grid:${app.packageName}")
                        actions.onGridFocused(app)
                    }
                },
                focusRequester = if (app === apps.first()) first else null,
            )
        }
        item(key = "pin-tile", span = { GridItemSpan(1) }) {
            PinTile(
                onClick = actions.onPinLast,
                modifier = Modifier.onFocusChanged { if (it.hasFocus) actions.onFocusKey("grid:pin") },
            )
        }
    }
}
