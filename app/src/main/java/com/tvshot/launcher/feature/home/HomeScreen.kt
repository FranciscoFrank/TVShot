package com.tvshot.launcher.feature.home

import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.apps.AppEntry
import com.tvshot.launcher.feature.media.MediaIcons
import com.tvshot.launcher.core.data.image.AppImageLoader
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.HintOverride
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.isOkKeyCode
import com.tvshot.launcher.core.design.season.TileDecorPicker
import com.tvshot.launcher.core.system.ClockText
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Дії головного екрана (лямбди стабільні: не захоплюють змінного стану). */
internal data class HomeActions(
    val onTile: (HomeTile) -> Unit,
    val onApp: (AppEntry) -> Unit,
    /** OK на плитці «Закріпити» в сітці: лише підказка, як закріпити (див. [HomeScreen]). */
    val onPinHint: () -> Unit,
    val onPin: (HomeTile) -> Unit,
    val onUnpin: (HomeTile) -> Unit,
    /** Зсув плитки рядка «Головне»: -1 вліво, +1 вправо. */
    val onMove: (HomeTile, Int) -> Unit,
    val onHide: (AppEntry) -> Unit,
    val onInfo: (String) -> Unit,
    val onUninstall: (String) -> Unit,
    val onNetwork: () -> Unit,
    val onUsb: () -> Unit,
    val onSettings: () -> Unit,
    val onFocusKey: (String) -> Unit,
    /** Плитка «Продовжити»: шлях відео для плеєра (LN-10.4). */
    val onContinue: (String) -> Unit = {},
)

private val SidePadding = 72.dp

/** Поле під кільце фокуса, масштаб і тінь: списки обрізають вміст за своїми межами. */
private val FocusMargin = 28.dp

/** Висота рядка стану (LN-2.9). */
private val StatusRowHeight = 76.dp

/** Запас під тінь фокусованої плитки нижнього ряду (тінь 20 dp з відступом униз). */
private val ShadowAllowance = 48.dp

/**
 * `FocusRequester`-и плиток за ключем. Перші плитки рядка й сітки мають постійні [firstPinned] і
 * [firstGrid] (стартовий фокус, `focusRestorer`); решта отримують свій запитувач на вимогу. Так
 * фокус можна повернути на плитку, з якої відкрито меню.
 */
@Stable
internal class TileRequesters(val firstPinned: FocusRequester, val firstGrid: FocusRequester) {
    var firstPinnedKey: String? = null
    var firstGridKey: String? = null
    /** Плитка, на яку повертаємо фокус після іншого екрана (див. [restorerFallback]). */
    var restoreKey: String? = null
    private val others = HashMap<String, FocusRequester>()

    /**
     * Запасна ціль `focusRestorer` групи з ключами [keys]. Щойно скомпонована група ще не має
     * збереженого елемента, тож `requestFocus` на будь-якій її плитці `focusRestorer`
     * перенаправляє на запасну ціль. Тому, поки повертаємо фокус на плитку цієї групи, запасною
     * ціллю є саме вона, а не перша плитка.
     */
    fun restorerFallback(default: FocusRequester, keys: Sequence<String>): FocusRequester =
        restoreKey?.takeIf { it in keys }?.let(::forKey) ?: default

    fun forKey(key: String): FocusRequester = when (key) {
        firstPinnedKey -> firstPinned
        firstGridKey -> firstGrid
        else -> others.getOrPut(key) { FocusRequester() }
    }
}

/** Плитка, що зникла після дії меню (відкріплення, приховування): куди перевести фокус. */
private class Removal(val key: String, val index: Int, val fromGrid: Boolean)

/**
 * Головний екран (LN-2.3–2.7): верхня панель, рядок «Головне», сітка «Усі застосунки», меню дій
 * на довге OK й режим переміщення плиток. Знизу зарезервовано місце під рядок стану (LN-2.9).
 *
 * Фокус детермінований: кожна група (панель, рядок, сітка) має `focusRestorer`. Меню дій
 * запам'ятовує плитку-джерело й після закриття повертає на неї фокус; якщо плитка зникла
 * (відкріплено, приховано), фокус переходить на сусідню.
 */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    topBar: TopBarState,
    /** Текст годинника; читається лише всередині верхньої панелі (LN-17.5). */
    clock: () -> ClockText,
    loader: AppImageLoader,
    actions: HomeActions,
    modifier: Modifier = Modifier,
    /** `true` після повернення з екрана, відкритого кнопкою налаштувань: фокус на шестерні. */
    focusSettingsFirst: Boolean = false,
    /** Ключ елемента, на який повернути фокус після закритого екрана чи меню (див. [TopBarKeys]). */
    restoreFocusKey: String? = null,
    /** Кожна зміна повторно повертає фокус на [restoreFocusKey] (закриття швидкого меню). */
    restoreFocusTick: Int = 0,
    /** Точка монтування LN-2.8 (HomeBackground): повноекранний шар під усім вмістом. */
    background: @Composable BoxScope.() -> Unit = {},
    /** Точка монтування LN-2.9 (StatusBar): рядок стану 76 dp, по центру, не фокусується. */
    statusRow: @Composable BoxScope.() -> Unit = {},
    /** Віджет погоди біля годинника (LN-6.3); `null` = прихований. */
    weather: (@Composable () -> Unit)? = null,
    /** Бічний острівець сповіщень (LN-25.1): малюється поверх усього, не фокусується. */
    island: @Composable BoxScope.() -> Unit = {},

    /** `false` у «Простому» режимі: меню дій скорочене до «Про застосунок» (LN-3.2). */
    advanced: Boolean = true,
    /** Розміри плиток: звичайні чи компактні (LN-7.5). */
    layout: HomeLayoutSpec = HomeLayoutSpec.Normal,
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    val networkRequester = remember { FocusRequester() }
    val settingsRequester = remember { FocusRequester() }
    val requesters = remember { TileRequesters(FocusRequester(), FocusRequester()) }
    requesters.firstPinnedKey = state.pinned.firstOrNull()?.key
    requesters.firstGridKey = state.apps.firstOrNull()?.let { gridKey(it.packageName) }
    requesters.restoreKey = restoreFocusKey
    var doneTick by remember { mutableIntStateOf(-1) }

    // Стартовий фокус: шестерня після повернення з її екрана; інакше перша закріплена плитка,
    // інакше перший застосунок сітки (CLAUDE.md §5).
    val target = when {
        focusSettingsFirst -> settingsRequester
        state.pinned.isNotEmpty() -> requesters.firstPinned
        state.apps.isNotEmpty() -> requesters.firstGrid
        else -> null
    }
    val ready = state.loaded && state.pinsReady
    LaunchedEffect(ready, target != null, restoreFocusTick) {
        if (ready && doneTick != restoreFocusTick && target != null) {
            val restore = when (restoreFocusKey) {
                null -> null
                TopBarKeys.SETTINGS -> settingsRequester
                TopBarKeys.NETWORK -> networkRequester
                TopBarKeys.USB -> null
                else -> requesters.forKey(restoreFocusKey)
            }
            // Спершу кілька кадрів чекаємо саме на збережену плитку: одразу після повернення з
            // іншого екрана її ряд ще не скомпонований, і requestFocus відмовляє. Лише потім
            // стартовий фокус, інакше він перехоплює повернення (CLAUDE.md §5).
            for (r in listOfNotNull(restore, target)) {
                repeat(5) {
                    if (runCatching { r.requestFocus() }.getOrDefault(false)) {
                        doneTick = restoreFocusTick
                        return@LaunchedEffect
                    }
                    withFrameNanos { }
                }
            }
        }
    }

    val gridState = rememberLazyGridState()
    val pinnedState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // Коли фокус повертається в «Головне», сітка показується з першого ряду.
    val onPinnedFocused = remember(gridState, scope) {
        { scope.launch { gridState.scrollToItem(0) }; Unit }
    }

    // --- Меню дій і режим переміщення ---
    var menu by remember { mutableStateOf<MenuTarget?>(null) }
    var movingKey by remember { mutableStateOf<String?>(null) }
    var removal by remember { mutableStateOf<Removal?>(null) }

    fun focusKey(key: String) {
        scope.launch {
            repeat(3) {
                if (runCatching { requesters.forKey(key).requestFocus() }.getOrDefault(false)) return@launch
                withFrameNanos { }
            }
        }
    }

    val advancedNow by rememberUpdatedState(advanced)
    val pinnedNow by rememberUpdatedState(state.pinned)
    val openMenu = remember {
        { target: MenuTarget ->
            if (actionsFor(target, pinnedNow, advancedNow).isNotEmpty()) menu = target
        }
    }
    val closeMenu: () -> Unit = {
        menu?.let { focusKey(it.focusKey) }
        menu = null
    }
    val runAction: (TileAction) -> Unit = { action ->
        val target = menu
        if (target != null) {
            val tile = target.tile
            val entry = (tile as? HomeTile.App)?.entry
            val pinnedIndex = state.pinned.indexOfFirst { it.key == tile.key }
            when (action) {
                TileAction.Open -> { closeMenu(); actions.onTile(tile) }
                TileAction.Pin -> { closeMenu(); actions.onPin(tile) }
                TileAction.Move -> { closeMenu(); movingKey = tile.key }
                TileAction.Info -> { closeMenu(); entry?.let { actions.onInfo(it.packageName) } }
                TileAction.Uninstall -> { closeMenu(); entry?.let { actions.onUninstall(it.packageName) } }
                TileAction.Unpin -> {
                    // Плитка рядка зникне: фокус піде на сусідню. З сітки плитка лишається.
                    if (target.origin == TileOrigin.PinnedRow) {
                        removal = Removal(tile.key, pinnedIndex.coerceAtLeast(0), fromGrid = false)
                        menu = null
                    } else {
                        closeMenu()
                    }
                    actions.onUnpin(tile)
                }
                TileAction.Hide -> {
                    val index = state.apps.indexOfFirst { it.packageName == entry?.packageName }
                    removal = Removal(
                        key = gridKey(entry?.packageName.orEmpty()),
                        index = index.coerceAtLeast(0),
                        fromGrid = true,
                    )
                    menu = null
                    entry?.let { actions.onHide(it) }
                }
            }
        }
    }
    // Після зникнення плитки переводимо фокус на сусідню (або в сітку, якщо рядок порожній).
    LaunchedEffect(state.pinned, state.apps) {
        val r = removal ?: return@LaunchedEffect
        val gone = if (r.fromGrid) state.apps.none { gridKey(it.packageName) == r.key }
        else state.pinned.none { it.key == r.key }
        if (!gone) return@LaunchedEffect
        removal = null
        val nextKey = if (r.fromGrid) {
            state.apps.getOrNull(r.index.coerceAtMost(state.apps.lastIndex))?.let { gridKey(it.packageName) }
        } else {
            state.pinned.getOrNull(r.index.coerceAtMost(state.pinned.lastIndex))?.key
        } ?: state.pinned.firstOrNull()?.key ?: state.apps.firstOrNull()?.let { gridKey(it.packageName) }
        if (nextKey != null) focusKey(nextKey)
    }

    BackHandler(enabled = menu != null) { closeMenu() }
    BackHandler(enabled = movingKey != null) { movingKey = null }

    // Тримаємо зсунуту плитку в полі зору.
    val moving = movingKey
    LaunchedEffect(moving, state.pinned) {
        if (moving == null) return@LaunchedEffect
        val index = state.pinned.indexOfFirst { it.key == moving }
        if (index >= 0 && pinnedState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            pinnedState.animateScrollToItem(index)
        }
    }

    EdgeFocusScroll(margin = FocusMargin) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(c.bg)
                .onPreviewKeyEvent { e -> handleMoveKey(e, movingKey, state.pinned, actions) { movingKey = null } },
        ) {
            background()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = sp.safeVertical),
            ) {
                Box(Modifier.padding(horizontal = SidePadding)) {
                    TopBar(
                        state = topBar,
                        clock = clock,
                        networkRequester = networkRequester,
                        settingsRequester = settingsRequester,
                        onFocusKey = actions.onFocusKey,
                        onNetwork = actions.onNetwork,
                        onUsb = actions.onUsb,
                        onSettings = actions.onSettings,
                        weather = weather,
                    )
                }
                Spacer(Modifier.height(12.dp))
                SectionLabel(stringResource(R.string.home_section_main), Modifier.padding(horizontal = SidePadding))
                Spacer(Modifier.height(18.dp))
                PinnedRow(state.pinned, state.continueTile, loader, requesters, pinnedState, actions, openMenu, onPinnedFocused, layout)
                Spacer(Modifier.height(12.dp))
                SectionLabel(stringResource(R.string.home_section_all_apps), Modifier.padding(horizontal = SidePadding))
                // Сітка заходить під рядок стану на ShadowAllowance: інакше межа прокрутки
                // обрізає тінь фокусованої плитки нижнього ряду рівною лінією. Рядок стану
                // малюється поверх сітки, тож у спокої вигляд той самий.
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    EdgeFocusScroll(margin = FocusMargin, endMargin = FocusMargin + ShadowAllowance) {
                        AppGrid(
                            state.apps, loader, requesters, gridState, actions, openMenu, layout,
                            Modifier.fillMaxSize().padding(bottom = StatusRowHeight + sp.m - ShadowAllowance),
                            bottomExtra = ShadowAllowance,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(StatusRowHeight)
                            .padding(horizontal = SidePadding),
                        content = statusRow,
                    )
                }
                Spacer(Modifier.height(sp.safeVertical))
            }
            if (movingKey != null) {
                val move = stringResource(R.string.home_moving_hint_move)
                val done = stringResource(R.string.home_moving_hint_done)
                HintOverride(remember(move, done) { listOf(KeyHint("◀ ▶", move), KeyHint("OK", done)) })
            }
            menu?.let { target ->
                ActionMenu(
                    target = target,
                    actions = actionsFor(target, state.pinned, advanced),
                    isPinned = state.pinned.any { it.key == target.tile.key },
                    loader = loader,
                    onSelect = runAction,
                )
            }
            island()
        }
    }
}

/**
 * Клавіші в режимі переміщення: ◀/▶ зсувають плитку, OK завершує (на відпусканні, щоб плитка не
 * отримала клік), ▲/▼ ігноруються. Повертає `true`, якщо подію спожито. Back обробляє `BackHandler`.
 */
private fun handleMoveKey(
    event: androidx.compose.ui.input.key.KeyEvent,
    movingKey: String?,
    pinned: List<HomeTile>,
    actions: HomeActions,
    finish: () -> Unit,
): Boolean {
    if (movingKey == null) return false
    val code = event.nativeKeyEvent.keyCode
    return when {
        code == AndroidKeyEvent.KEYCODE_DPAD_LEFT || code == AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> {
            if (event.type == KeyEventType.KeyDown) {
                val delta = if (code == AndroidKeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                pinned.firstOrNull { it.key == movingKey }?.let { actions.onMove(it, delta) }
            }
            true
        }
        code == AndroidKeyEvent.KEYCODE_DPAD_UP || code == AndroidKeyEvent.KEYCODE_DPAD_DOWN -> true
        isOkKeyCode(code) -> {
            if (event.type == KeyEventType.KeyUp) finish()
            true
        }
        else -> false
    }
}

@Composable
private fun PinnedRow(
    pinned: List<HomeTile>,
    continueTile: ContinueTile?,
    loader: AppImageLoader,
    requesters: TileRequesters,
    state: LazyListState,
    actions: HomeActions,
    onMenu: (MenuTarget) -> Unit,
    onFocused: () -> Unit,
    layout: HomeLayoutSpec,
) {
    val compact = layout !== HomeLayoutSpec.Normal
    // Сезонна прикраса лише на частині плиток: від 1 до N−1, вибір міняється раз на тиждень (LN-29).
    val tileCount = pinned.size + if (continueTile != null) 1 else 0
    val week = TileDecorPicker.weekSeed(LocalDate.now())
    val decorated = remember(tileCount, week) { TileDecorPicker.pick(tileCount, week) }
    // Вертикальний відступ дає місце кільцю, scale і тіні (список обрізає вміст за межами).
    LazyRow(
        state = state,
        modifier = Modifier
            .fillMaxWidth()
            .focusRestorer(
                requesters.restorerFallback(
                    requesters.firstPinned,
                    pinned.asSequence().map { it.key } + listOfNotNull(continueTile?.let { ContinueTile.KEY }),
                ),
            )
            .onFocusChanged { if (it.hasFocus) onFocused() },
        contentPadding = PaddingValues(horizontal = SidePadding, vertical = FocusMargin),
        horizontalArrangement = Arrangement.spacedBy(layout.pinnedGap.dp),
    ) {
        itemsIndexed(pinned, key = { _, it -> it.key }) { index, tile ->
            val decor = index in decorated
            val requester = requesters.forKey(tile.key)
            val focusMod = Modifier.onFocusChanged { if (it.hasFocus) actions.onFocusKey(tile.key) }
            val openMenu = { onMenu(MenuTarget(TileOrigin.PinnedRow, tile)) }
            when {
                tile is HomeTile.App && compact -> CompactAppTile(
                    entryIn = tile.entry,
                    pinned = true,
                    spec = layout,
                    loader = loader,
                    onClick = { actions.onTile(tile) },
                    onLongClick = openMenu,
                    modifier = focusMod,
                    focusRequester = requester,
                    seasonTop = decor,
                )
                tile is HomeTile.Builtin && compact -> CompactBuiltinTile(
                    id = tile.id,
                    spec = layout,
                    onClick = { actions.onTile(tile) },
                    onLongClick = openMenu,
                    modifier = focusMod,
                    focusRequester = requester,
                    seasonTop = decor,
                )
                tile is HomeTile.App -> AppTile(
                    entryIn = tile.entry,
                    large = true,
                    loader = loader,
                    onClick = { actions.onTile(tile) },
                    onLongClick = openMenu,
                    modifier = focusMod,
                    focusRequester = requester,
                    seasonTop = decor,
                )
                tile is HomeTile.Builtin -> BuiltinTile(
                    id = tile.id,
                    onClick = { actions.onTile(tile) },
                    onLongClick = openMenu,
                    modifier = focusMod,
                    focusRequester = requester,
                    seasonTop = decor,
                )
            }
        }
        // Не закріплюється й не має меню: з'являється, лише коли є що продовжити.
        if (continueTile != null) {
            item(key = ContinueTile.KEY) {
                val focusMod = Modifier.onFocusChanged { if (it.hasFocus) actions.onFocusKey(ContinueTile.KEY) }
                val open = { actions.onContinue(continueTile.path) }
                val decor = pinned.size in decorated
                if (compact) {
                    CompactPinnedTile(stringResource(R.string.home_tile_continue), continueTile.title, MediaIcons.PlayOutline, layout, open, focusMod, null, requesters.forKey(ContinueTile.KEY), decor)
                } else {
                    LargeTextTile(stringResource(R.string.home_tile_continue), continueTile.title, MediaIcons.PlayOutline, open, focusMod, null, requesters.forKey(ContinueTile.KEY), decor)
                }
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
    requesters: TileRequesters,
    state: LazyGridState,
    actions: HomeActions,
    onMenu: (MenuTarget) -> Unit,
    layout: HomeLayoutSpec,
    modifier: Modifier = Modifier,
    bottomExtra: Dp = 0.dp,
) {
    val compact = layout !== HomeLayoutSpec.Normal
    LazyVerticalGrid(
        columns = GridCells.Fixed(layout.gridColumns),
        state = state,
        modifier = modifier
            .fillMaxWidth()
            .focusRestorer(
                requesters.restorerFallback(requesters.firstGrid, apps.asSequence().map { gridKey(it.packageName) }),
            ),
        contentPadding = PaddingValues(
            start = SidePadding, end = SidePadding, top = FocusMargin, bottom = FocusMargin + bottomExtra,
        ),
        horizontalArrangement = Arrangement.spacedBy(layout.gridGap.dp),
        verticalArrangement = Arrangement.spacedBy(layout.gridGap.dp),
    ) {
        items(apps, key = { it.packageName }) { app ->
            val key = gridKey(app.packageName)
            val focusMod = Modifier.onFocusChanged { if (it.hasFocus) actions.onFocusKey(key) }
            if (compact) {
                CompactAppTile(
                    entryIn = app,
                    pinned = false,
                    spec = layout,
                    loader = loader,
                    onClick = { actions.onApp(app) },
                    onLongClick = { onMenu(MenuTarget(TileOrigin.Grid, HomeTile.App(app))) },
                    modifier = focusMod,
                    focusRequester = requesters.forKey(key),
                )
            } else {
                AppTile(
                    entryIn = app,
                    large = false,
                    loader = loader,
                    onClick = { actions.onApp(app) },
                    onLongClick = { onMenu(MenuTarget(TileOrigin.Grid, HomeTile.App(app))) },
                    modifier = focusMod,
                    focusRequester = requesters.forKey(key),
                )
            }
        }
        item(key = "pin-tile", span = { GridItemSpan(1) }) {
            val focusMod = Modifier.onFocusChanged { if (it.hasFocus) actions.onFocusKey("grid:pin") }
            if (compact) CompactPinTile(layout, actions.onPinHint, focusMod)
            else PinTile(onClick = actions.onPinHint, modifier = focusMod)
        }
    }
}
