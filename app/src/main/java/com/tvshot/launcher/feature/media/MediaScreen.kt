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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.tvshot.launcher.core.data.media.MediaThumbnails
import androidx.compose.runtime.setValue
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.system.storage.StoragePermissionState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvshot.launcher.core.design.ScreenHeader
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.EdgeFocusScroll
import com.tvshot.launcher.core.design.Segmented
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.VerticalDivider
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.i18n.rememberDateNames
import com.tvshot.launcher.feature.player.MiniPlayer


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
    val targetItem = remember { FocusRequester() }
    val selectedSource = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val ejectButton = remember { FocusRequester() }
    var ejectOpen by remember { mutableStateOf(false) }
    val ejectTarget = EjectHelp.target(state.sources, state.selectedSourceId)
    var handledTick by remember { mutableIntStateOf(-1) }
    val thumbnails = rememberMediaThumbnails()
    val filterLabels = MediaFilter.entries.map { stringResource(it.label) }

    BackHandler(onBack = actions.onBack)
    // Стартовий фокус і фокус після переходу між папками: картка (папка, з якої піднялися, чи перша),
    // а на рівні «Накопичувачі» чи без дозволу — вибране джерело.
    LaunchedEffect(state.focusTick, state.content) {
        if (state.content == MediaContent.Loading || state.content == MediaContent.NeedsPermission || handledTick == state.focusTick) return@LaunchedEffect
        handledTick = state.focusTick
        if (state.content == MediaContent.Items) {
            gridState.scrollToItem(focusGridIndex(state))
            targetItem.requestInitialFocus()
        } else {
            selectedSource.requestInitialFocus()
        }
    }

    Box(modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .padding(horizontal = sp.safeHorizontal, vertical = sp.safeVertical),
        verticalArrangement = Arrangement.spacedBy(sp.xxl),
    ) {
        ScreenHeader(title = stringResource(R.string.media_title), onBack = actions.onBack) {
            Segmented(
                options = filterLabels,
                selectedIndex = state.filter.ordinal,
                onSelect = { actions.onFilter(MediaFilter.entries[it]) },
                contentDescription = stringResource(R.string.media_filter_description),
            )
        }
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(sp.xxl)) {
            Sidebar(state, actions, selectedSource, ejectButton, onEject = { ejectOpen = true })
            VerticalDivider()
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(sp.xl)) {
                Row(
                    Modifier.fillMaxWidth().height(46.dp).padding(horizontal = GridMargin),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Breadcrumbs(state.breadcrumbs, Modifier.weight(1f))
                    if (state.content == MediaContent.Items || state.fileOps.canCreateFolder) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(sp.m)) {
                            if (state.content == MediaContent.Items) {
                                TvText(state.summary.asString(), style = t.meta, color = c.textMuted, maxLines = 1)
                                Chip(
                                    text = stringResource(R.string.media_sort_chip),
                                    selected = false,
                                    onClick = actions.onSort,
                                    contentDescription = stringResource(R.string.media_sort_description, stringResource(state.sort.label)),
                                )
                            }
                            if (state.fileOps.canCreateFolder) {
                                Chip(
                                    text = stringResource(R.string.media_new_folder_chip),
                                    selected = false,
                                    onClick = actions.onNewFolder,
                                    contentDescription = stringResource(R.string.media_new_folder_description),
                                )
                            }
                        }
                    }
                }
                state.fileOps.clip?.let { clip ->
                    ClipboardBar(clip, state.fileOps.canPaste, actions.onPaste, actions.onCancelClip, Modifier.padding(horizontal = GridMargin))
                }
                state.warning?.let { WarningBanner(it, Modifier.padding(horizontal = GridMargin)) }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (state.content) {
                        MediaContent.Items -> ItemGrid(state, actions, targetItem, gridState, thumbnails)
                        MediaContent.NeedsPermission -> PermissionPanel(state.permission, actions.onPermission, Modifier.align(Alignment.Center))
                        MediaContent.Loading -> TvText(stringResource(R.string.media_loading), Modifier.align(Alignment.Center), style = t.title, color = c.textMuted)
                        MediaContent.Error -> TvText(stringResource(R.string.media_error_read_folder), Modifier.align(Alignment.Center), style = t.title, color = c.error)
                        MediaContent.Empty, MediaContent.NoSource ->
                            TvText(state.emptyText.asString(), Modifier.align(Alignment.Center), style = t.title, color = c.textMuted)
                    }
                }
                if (state.miniPlayer != null) {
                    MiniPlayer(state.miniPlayer, actions.onMiniPlayPause, actions.onMiniNext)
                }
            }
        }
    }
    if (ejectOpen && ejectTarget != null) {
        EjectDialog(
            sourceName = ejectTarget.name.asString(),
            onOpenSettings = {
                ejectOpen = false
                actions.onOpenSystemStorage(EjectHelp.settingsAction(ejectTarget.usb))
            },
            onDismiss = { ejectOpen = false },
        )
    }
    FileOpsDialogs(state.fileOps, actions)
    }
    // Після закриття пояснення фокус повертається на кнопку.
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(ejectOpen) {
        if (wasOpen && !ejectOpen) ejectButton.requestInitialFocus()
        wasOpen = ejectOpen
    }
}

@Composable
private fun Sidebar(
    state: MediaUiState,
    actions: MediaActions,
    selectedSource: FocusRequester,
    ejectButton: FocusRequester,
    onEject: () -> Unit,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(
        Modifier.width(400.dp).focusRestorer(selectedSource),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        TvText(
            stringResource(R.string.media_sidebar_sources),
            Modifier.padding(start = 4.dp, bottom = 6.dp),
            style = t.label,
            color = c.textMuted,
            uppercase = true,
        )
        val focusSourceId = state.selectedSourceId.ifEmpty { state.sources.firstOrNull()?.id }
        state.sources.forEach { source ->
            val selected = source.id == state.selectedSourceId
            SourceCard(
                source = source,
                selected = selected,
                onClick = { actions.onSource(source.id) },
                focusRequester = if (source.id == focusSourceId) selectedSource else null,
            )
        }
        if (state.sources.any { it.removable }) EjectButton(onEject, focusRequester = ejectButton)
        Spacer(Modifier.weight(1f))
        if (state.network.isNotEmpty()) Column(
            Modifier
                .fillMaxWidth()
                .background(c.panel, RoundedCornerShape(Radii.panel))
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel(stringResource(R.string.media_sidebar_network), color = c.text)
                TvText(NetworkSources.protocols(state.network), style = t.meta, color = c.textMuted)
            }
            state.network.forEach { n ->
                NetworkRow(n, onClick = { actions.onNetworkSource(n.id) })
            }
            if (state.canAddNetwork) AddNetworkButton(actions.onAddNetwork)
        }
    }
}

@Composable
private fun ItemGrid(
    state: MediaUiState,
    actions: MediaActions,
    targetItem: FocusRequester,
    gridState: LazyGridState,
    thumbnails: MediaThumbnails?,
) {
    val target = continueFocusTarget(state)
    val targetId = state.items.firstOrNull { it.id == state.focusItemId }?.id ?: state.items.first().id
    val continueItems = state.continueItems
    val dateNames = rememberDateNames()
    EdgeFocusScroll(margin = GridMargin) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(GridColumns),
            state = gridState,
            modifier = Modifier.fillMaxSize().focusRestorer(targetItem),
            contentPadding = PaddingValues(GridMargin),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            if (continueItems.isNotEmpty()) {
                item(key = "h:continue", span = { GridItemSpan(maxLineSpan) }) { GridSectionLabel(stringResource(R.string.media_section_continue)) }
                items(continueItems, key = { "continue:${it.id}" }) { item ->
                    MediaCard(
                        item = item,
                        onClick = { actions.onContinue(item.id) },
                        onLongClick = {},
                        focusRequester = if (target == ContinueTarget.Continue && item.id == continueFocusId(state)) targetItem else null,
                        thumbnails = thumbnails,
                    )
                }
                item(key = "h:files", span = { GridItemSpan(maxLineSpan) }) { GridSectionLabel(stringResource(R.string.media_section_files)) }
            }
            val fileCard: @Composable (MediaItem) -> Unit = { item ->
                MediaCard(
                    item = item,
                    onClick = { actions.onItem(item.id) },
                    onLongClick = { actions.onItemMenu(item.id) },
                    focusRequester = if (target == ContinueTarget.Files && item.id == targetId) targetItem else null,
                    thumbnails = thumbnails,
                )
            }
            if (state.gallerySections.isNotEmpty()) {
                // Галерея: заголовок місяця на всю ширину, далі його фото (LN-28.2).
                state.gallerySections.forEachIndexed { i, section ->
                    item(key = "g:$i", span = { GridItemSpan(maxLineSpan) }) { GridSectionLabel(dateNames.monthYear(section.month, section.year)) }
                    items(section.items, key = { it.id }) { fileCard(it) }
                }
            } else {
                items(state.items, key = { it.id }) { fileCard(it) }
            }
        }
    }
}

@Composable
private fun WarningBanner(text: UiText, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    TvText(
        text.asString(),
        modifier.fillMaxWidth().background(c.errorSoft, RoundedCornerShape(Radii.chip)).padding(horizontal = 18.dp, vertical = 12.dp),
        style = TvShotTheme.typography.body,
        color = c.error,
    )
}

/** Пояснення, навіщо потрібен доступ до файлів, і кнопка дії залежно від стану дозволу. */
@Composable
private fun PermissionPanel(permission: StoragePermissionState, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val first = remember { FocusRequester() }
    RequestInitialFocus(first)
    val (title, body, button) = when (permission) {
        StoragePermissionState.DeniedCanAsk -> Triple(
            stringResource(R.string.media_permission_denied_title),
            stringResource(R.string.media_permission_denied_body),
            stringResource(R.string.media_permission_denied_button),
        )
        StoragePermissionState.DeniedPermanently -> Triple(
            stringResource(R.string.media_permission_blocked_title),
            stringResource(R.string.media_permission_blocked_body),
            stringResource(R.string.media_permission_blocked_button),
        )
        else -> Triple(
            stringResource(R.string.media_permission_needed_title),
            stringResource(R.string.media_permission_needed_body),
            stringResource(R.string.media_permission_needed_button),
        )
    }
    Column(modifier.width(720.dp), verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.xl), horizontalAlignment = Alignment.CenterHorizontally) {
        TvText(title, style = t.title, color = c.text)
        TvText(body, style = t.body, color = c.textMuted)
        TvButton(text = button, onClick = onAction, primary = true, focusRequester = first)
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

/** Де стартовий фокус сітки: на першій картці «Продовжити» чи серед файлів (LN-10.4). */
internal enum class ContinueTarget { Continue, Files }

/** Позначка у `focusItemId`: відео відкрили з рядка «Продовжити», туди й повертається фокус. */
internal const val CONTINUE_FOCUS_PREFIX = "continue:"

/** Повернення з папки чи з плеєра веде до файлу; свіжий вхід у корінь і повернення з «Продовжити» — до рядка. */
internal fun continueFocusTarget(state: MediaUiState): ContinueTarget =
    if (state.continueItems.isNotEmpty() && state.items.none { it.id == state.focusItemId }) ContinueTarget.Continue
    else ContinueTarget.Files

/** Картка «Продовжити» під стартовим фокусом: та, з якої відкрили відео, інакше перша. */
internal fun continueFocusId(state: MediaUiState): String? {
    val wanted = state.focusItemId?.removePrefix(CONTINUE_FOCUS_PREFIX)
    return state.continueItems.firstOrNull { it.id == wanted }?.id ?: state.continueItems.firstOrNull()?.id
}

private const val GridColumns = 4

/** Індекс у сітці для стартового фокуса: заголовки й рядок «Продовжити» стоять перед файлами. */
internal fun focusGridIndex(state: MediaUiState): Int {
    if (continueFocusTarget(state) == ContinueTarget.Continue) return 0
    if (state.gallerySections.isNotEmpty()) {
        // Перед кожною групою стоїть заголовок.
        var index = 0
        for (section in state.gallerySections) {
            index++
            val at = section.items.indexOfFirst { it.id == state.focusItemId }
            // Перший ряд групи: гортаємо до заголовка, щоб назва місяця лишалася видимою.
            if (at >= 0) return if (at < GridColumns) index - 1 else index + at
            index += section.items.size
        }
        return 0
    }
    val offset = if (state.continueItems.isEmpty()) 0 else state.continueItems.size + 2
    return offset + state.items.indexOfFirst { it.id == state.focusItemId }.coerceAtLeast(0)
}

@Composable
private fun GridSectionLabel(text: String) {
    SectionLabel(text, Modifier.padding(start = 4.dp, top = 4.dp))
}
