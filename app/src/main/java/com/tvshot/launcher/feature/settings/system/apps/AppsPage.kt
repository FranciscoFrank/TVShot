package com.tvshot.launcher.feature.settings.system.apps

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.AppPlateContent
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.PackageControl
import com.tvshot.launcher.core.system.PackageSizeReader
import com.tvshot.launcher.core.system.StockAppsControl
import com.tvshot.launcher.core.system.SystemCapabilities
import com.tvshot.launcher.feature.media.DialogPanel
import com.tvshot.launcher.feature.media.sizeText
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SectionList
import com.tvshot.launcher.feature.settings.SelectableRow
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.system.SysKeyValue
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import com.tvshot.launcher.feature.settings.system.SystemSignatureChip
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Діалог поверх сторінки «Застосунки». */
private sealed interface AppsDialog {
    data class ConfirmUninstall(val row: AppRow) : AppsDialog
    data class ConfirmClearData(val row: AppRow) : AppsDialog
    data class Pin(val row: AppRow) : AppsDialog
}

/**
 * Сторінка «Застосунки» блоку Android (LN-23.6, макети SysApps/DlgUninstall): список із фільтрами,
 * розмір, праворуч деталі вибраного й дії. Дані читаються лише поки сторінка відкрита; розміри
 * рахуються лениво ([PackageSizeCache]), список не чекає на них.
 *
 * Дозволи (збірка `system`): зупинка, кеш, дані, вимкнення виконуються напряму, без дозволу
 * кнопка веде на системний екран «Про застосунок». Видалення завжди через системний діалог
 * (`ACTION_DELETE`). Очищення даних (незворотне) лише після підтвердження і PIN (якщо він є).
 */
@Composable
internal fun AppsPage(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val advanced = uiMode == UiMode.Advanced
    val ownPackage = appContext.packageName

    val control = remember { PackageControl(appContext) }
    val stockControl = remember { StockAppsControl(appContext) }
    val caps = remember { SystemCapabilities(appContext) }
    val sizeScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
    DisposableEffect(Unit) { onDispose { sizeScope.cancel() } }
    // Значки рядків потрібні лише цій сторінці: при виході звільняємо їх із спільного кешу.
    val plateIconPx = with(LocalDensity.current) { PLATE_ICON_DP.dp.roundToPx() }
    DisposableEffect(Unit) { onDispose { graph.imageLoader.evictSmallIcons(plateIconPx) } }
    val sizeCache = remember { PackageSizeCache(PackageSizeReader(appContext), sizeScope) }
    val sizes by sizeCache.sizes.collectAsStateWithLifecycle()
    val failed by sizeCache.failed.collectAsStateWithLifecycle()

    var rows by remember { mutableStateOf<List<AppRow>?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(AppFilter.All) }
    var selectedPackage by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<AppsDialog?>(null) }
    var running by remember { mutableStateOf(emptySet<String>()) }
    val parental by graph.parentalStore.config.collectAsStateWithLifecycle(
        initialValue = com.tvshot.launcher.core.data.lock.ParentalConfig(),
    )
    val launcherApps by graph.appRepository.apps.collectAsStateWithLifecycle()
    val entries = remember(launcherApps) { launcherApps.associateBy { it.packageName } }

    // Повернення з системного екрана (видалення, «Про застосунок») перечитує список.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && rows != null) reloadTick++
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(reloadTick) {
        rows = withContext(Dispatchers.IO) { AppsLoader.load(appContext) }
        running = withContext(Dispatchers.IO) { control.runningPackages() }
    }

    val perms = remember(reloadTick) {
        AppPermissions(
            forceStop = control.canForceStop,
            clearCache = control.canClearCache,
            clearData = control.canClearData,
            toggleEnabled = stockControl.canChange(),
        )
    }
    val all = rows
    val listed = remember(all, advanced) { all.orEmpty().filter { AppsLogic.isListed(it, advanced) } }
    val counts = remember(listed) { AppsLogic.counts(listed) }
    val visible = remember(all, filter, advanced) { AppsLogic.visible(all.orEmpty(), filter, advanced) }
    val selected = visible.firstOrNull { it.packageName == selectedPackage } ?: visible.firstOrNull()

    LaunchedEffect(selected?.packageName) {
        val row = selected ?: return@LaunchedEffect
        sizeCache.request(row.packageName)
        running = withContext(Dispatchers.IO) { control.runningPackages() }
    }

    val resources = LocalResources.current
    fun toast(text: UiText) = Toast.makeText(appContext, text.asString(resources), Toast.LENGTH_SHORT).show()

    fun runPrivileged(row: AppRow, block: () -> Boolean, done: UiText, refreshSize: Boolean) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { block() }
            toast(if (ok) done else UiText.res(R.string.system_apps_toast_failed, row.label))
            if (refreshSize) {
                delay(1_500)
                sizeCache.refresh(row.packageName)
            }
            running = withContext(Dispatchers.IO) { control.runningPackages() }
            reloadTick++
        }
    }

    fun perform(row: AppRow, action: AppAction) {
        when (action) {
            AppAction.Open -> openApp(appContext, row.packageName)
            AppAction.Stop ->
                if (perms.forceStop) runPrivileged(row, { control.forceStop(row.packageName) }, UiText.res(R.string.system_apps_toast_stopped, row.label), false)
                else openAppDetails(appContext, row.packageName)
            AppAction.ClearCache ->
                if (perms.clearCache) runPrivileged(row, { control.clearCache(row.packageName) }, UiText.res(R.string.system_apps_toast_cache_cleared, row.label), true)
                else openAppDetails(appContext, row.packageName)
            AppAction.ClearData ->
                if (perms.clearData) dialog = AppsDialog.ConfirmClearData(row) else openAppDetails(appContext, row.packageName)
            AppAction.Permissions -> openAppDetails(appContext, row.packageName)
            AppAction.Disable, AppAction.Enable ->
                if (perms.toggleEnabled) {
                    val enable = action == AppAction.Enable
                    runPrivileged(
                        row,
                        { stockControl.setEnabled(row.packageName, enable) },
                        UiText.res(if (enable) R.string.system_apps_toast_enabled else R.string.system_apps_toast_disabled, row.label),
                        false,
                    )
                } else {
                    openAppDetails(appContext, row.packageName)
                }
            AppAction.Uninstall -> dialog = AppsDialog.ConfirmUninstall(row)
        }
    }

    Box {
        SysPageScaffold(
            androidId = AndroidSettingsLinks.APPS,
            clockText = clockText,
            nav = nav,
            aside = {
                if (selected != null) {
                    AppDetailsCard(
                        row = selected,
                        entry = entries[selected.packageName],
                        graph = graph,
                        size = sizes[selected.packageName],
                        sizeFailed = selected.packageName in failed,
                        running = selected.packageName in running || selected.packageName == ownPackage,
                        canSeeAllProcesses = control.canSeeAllProcesses,
                        actions = AppsLogic.gridActions(
                            selected, perms, advanced, ownPackage,
                            launchBlocked = parental.isLocked(selected.packageName),
                        ),
                        canUninstall = AppsLogic.canUninstall(selected, ownPackage),
                        onAction = { perform(selected, it) },
                    )
                }
            },
        ) { first ->
            // Список з'являється після читання з IO: стартовий фокус ставимо на перший рядок один раз.
            val ready = all != null && visible.isNotEmpty()
            LaunchedEffect(ready) { if (ready) first.requestFocusWhenReady() }
            if (all == null) {
                TvText(stringResource(R.string.system_apps_loading), style = TvShotTheme.typography.body, color = TvShotTheme.colors.textMuted)
                return@SysPageScaffold
            }
            SectionList(Modifier.weight(1f)) {
                item(key = "filters") {
                    Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.s)) {
                        AppFilter.entries.forEach { f ->
                            Chip(
                                text = AppsLogic.chipLabel(f, counts).asString(),
                                selected = f == filter,
                                onClick = { filter = f },
                                contentDescription = stringResource(R.string.system_apps_filter_desc, stringResource(f.label), counts[f] ?: 0),
                            )
                        }
                    }
                }
                if (visible.isEmpty()) {
                    item(key = "empty") {
                        TvText(
                            stringResource(R.string.system_apps_empty),
                            style = TvShotTheme.typography.body,
                            color = TvShotTheme.colors.textMuted,
                            modifier = Modifier.padding(TvShotTheme.spacing.m),
                        )
                    }
                }
                itemsIndexed(visible, key = { _, r -> r.packageName }) { index, row ->
                    LaunchedEffect(row.packageName) { sizeCache.request(row.packageName) }
                    AppListRow(
                        row = row,
                        entry = entries[row.packageName],
                        graph = graph,
                        sizeText = AppsLogic.rowSize(sizes[row.packageName], row.packageName in failed, row.apkBytes).asString(),
                        onFocused = { selectedPackage = row.packageName },
                        onClick = { perform(row, if (row.hasLauncher && row.enabled && !parental.isLocked(row.packageName)) AppAction.Open else AppAction.Permissions) },
                        focusRequester = if (index == 0) first else null,
                    )
                }
            }
        }
        when (val d = dialog) {
            null -> Unit
            is AppsDialog.ConfirmUninstall -> ConfirmUninstallDialog(
                row = d.row,
                sizeBytes = sizes[d.row.packageName]?.totalBytes,
                onConfirm = { dialog = null; uninstall(appContext, d.row.packageName) },
                onDismiss = { dialog = null },
            )
            is AppsDialog.ConfirmClearData -> ConfirmClearDataDialog(
                row = d.row,
                onConfirm = {
                    scope.launch {
                        if (graph.pinStore.isSet.first()) {
                            dialog = AppsDialog.Pin(d.row)
                        } else {
                            dialog = null
                            runPrivileged(d.row, { control.clearData(d.row.packageName) }, UiText.res(R.string.system_apps_toast_data_cleared, d.row.label), true)
                        }
                    }
                },
                onDismiss = { dialog = null },
            )
            is AppsDialog.Pin -> PinGate(
                graph = graph,
                subtitle = stringResource(R.string.system_apps_pin_subtitle, d.row.label),
                onGranted = {
                    dialog = null
                    runPrivileged(d.row, { control.clearData(d.row.packageName) }, UiText.res(R.string.system_apps_toast_data_cleared, d.row.label), true)
                },
                onCancel = { dialog = null },
            )
        }
    }
}

/** Фокус із повтором: рядки з'являються на наступному кадрі після читання списку. */
internal suspend fun FocusRequester.requestFocusWhenReady() {
    repeat(8) {
        if (runCatching { requestFocus() }.getOrDefault(false)) return
        delay(50)
    }
}

/** Рядок списку (макет SysApps): значок 44, назва, мітка («системний» / «вимкнено») і розмір. */
@Composable
private fun AppListRow(
    row: AppRow,
    entry: com.tvshot.launcher.core.data.apps.AppEntry?,
    graph: AppGraph,
    sizeText: String,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    focusRequester: FocusRequester?,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val tag = AppsLogic.tag(row)?.asString()
    SelectableRow(
        onClick = onClick,
        contentDescription = if (tag == null) {
            stringResource(R.string.system_apps_row_desc, row.label, sizeText)
        } else {
            stringResource(R.string.system_apps_row_desc_tag, row.label, sizeText, tag)
        },
        modifier = Modifier.onFocusChanged { if (it.hasFocus) onFocused() },
        minHeight = 68,
        focusRequester = focusRequester,
    ) { _ ->
        Row(
            modifier = Modifier.widthIn(max = 520.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppPlate(row, entry, graph, side = 44)
            TvText(row.label, style = t.bodyStrong.copy(fontWeight = FontWeight.Medium), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            if (tag != null) TvText(tag, style = t.metaS, color = c.textMuted, maxLines = 1)
            TvText(sizeText, style = t.metaS.copy(fontSize = t.metaS.fontSize), maxLines = 1)
        }
    }
}

/** Значок застосунку на підкладці `surfaceMuted`; без запису в списку запуску — ініціали, як у макеті. */
@Composable
private fun AppPlate(
    row: AppRow,
    entry: com.tvshot.launcher.core.data.apps.AppEntry?,
    graph: AppGraph,
    side: Int,
) {
    val c = TvShotTheme.colors
    Box(
        Modifier.size(side.dp).background(c.surfaceMuted, RoundedCornerShape((side * 0.3f).dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (entry != null) {
            AppPlateContent(entry, graph.imageLoader, side.dp, c.text)
        } else {
            TvText(AppsLogic.initials(row.label), style = TvShotTheme.typography.metaS.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

/** Права колонка: деталі вибраного, розміри, сітка дій і «Видалити» (макет SysApps). */
@Composable
private fun AppDetailsCard(
    row: AppRow,
    entry: com.tvshot.launcher.core.data.apps.AppEntry?,
    graph: AppGraph,
    size: com.tvshot.launcher.core.system.PackageSize?,
    sizeFailed: Boolean,
    running: Boolean,
    canSeeAllProcesses: Boolean,
    actions: List<AppActionSpec>,
    canUninstall: Boolean,
    onAction: (AppAction) -> Unit,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val shape = RoundedCornerShape(26.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .background(c.surface, shape)
            .border(2.dp, c.outline, shape)
            .padding(horizontal = 26.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            AppPlate(row, entry, graph, side = 44)
            Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap), modifier = Modifier.weight(1f)) {
                TvText(row.label, style = t.heading.copy(fontSize = 26.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                TvText(
                    AppsLogic.subtitle(row, AppsLogic.runState(row, running, canSeeAllProcesses)).asString(),
                    style = t.metaS,
                    color = c.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AppsLogic.sizeLines(size, sizeFailed, row.apkBytes).forEach { (k, v) -> SysKeyValue(k.asString(), v.asString(), divider = false) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            actions.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { spec ->
                        AppActionButton(
                            text = stringResource(spec.action.label),
                            onClick = { onAction(spec.action) },
                            primary = spec.action == AppAction.Open,
                            modifier = Modifier.weight(1f),
                            contentDescription = actionDescription(spec, row),
                        )
                    }
                    if (pair.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
        if (AppsLogic.hasRoutedActions(actions)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SystemSignatureChip()
                TvText(
                    stringResource(R.string.system_apps_routed_note),
                    style = t.metaS,
                    color = c.textMuted,
                )
            }
        }
        if (canUninstall) {
            AppActionButton(
                text = stringResource(AppAction.Uninstall.label),
                onClick = { onAction(AppAction.Uninstall) },
                danger = true,
                modifier = Modifier.fillMaxWidth(),
                contentDescription = stringResource(R.string.system_apps_uninstall_desc, row.label),
            )
        }
    }
}

@Composable
private fun actionDescription(spec: AppActionSpec, row: AppRow): String =
    stringResource(
        if (spec.direct == false) R.string.system_apps_action_desc_routed else R.string.system_apps_action_desc,
        stringResource(spec.action.label),
        row.label,
    )

/** Кнопка 58 dp, радіус 18 (макет SysApps); `primary` = strong, `danger` = контур `error`, `outlined` = контур `outline`. */
@Composable
internal fun AppActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
    outlined: Boolean = false,
    contentDescription: String = text,
    focusRequester: FocusRequester? = null,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = contentDescription,
        modifier = modifier.height(58.dp),
        radius = 18.dp,
        restColor = when {
            primary -> c.strong
            danger || outlined -> Color.Transparent
            else -> c.surfaceMuted
        },
        restBorder = when {
            danger -> c.error
            outlined -> c.outline
            else -> null
        },
        shadowElevation = 12.dp,
        focusRequester = focusRequester,
        contentAlignment = Alignment.Center,
    ) { focused ->
        val fg = when {
            focused || primary -> c.onStrong
            danger -> c.error
            else -> c.text
        }
        TvText(
            text,
            style = TvShotTheme.typography.titleS,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

/** «Видалити X?» (макет DlgUninstall): фокус стартує на «Скасувати», потім системний діалог `ACTION_DELETE`. */
@Composable
private fun ConfirmUninstallDialog(row: AppRow, sizeBytes: Long?, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val cancel = remember { FocusRequester() }
    RequestInitialFocus(cancel)
    BackHandler(onBack = onDismiss)
    DialogPanel {
        Column(verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.stackGap)) {
            TvText(stringResource(R.string.system_apps_uninstall_title, row.label), style = t.title, maxLines = 2)
            if (sizeBytes != null) TvText(stringResource(R.string.system_apps_uninstall_size, sizeText(sizeBytes).asString()), style = t.meta, color = c.textMuted)
        }
        TvText(
            stringResource(R.string.system_apps_uninstall_text),
            style = t.body,
            color = c.textMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = stringResource(R.string.system_apps_cancel), onClick = onDismiss, primary = true, focusRequester = cancel)
            TvButton(
                text = stringResource(R.string.system_apps_action_uninstall),
                onClick = onConfirm,
                contentDescription = stringResource(R.string.system_apps_uninstall_desc, row.label),
            )
        }
    }
}

/** Підтвердження незворотного очищення даних; далі PIN, якщо він встановлений. */
@Composable
private fun ConfirmClearDataDialog(row: AppRow, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val cancel = remember { FocusRequester() }
    RequestInitialFocus(cancel)
    BackHandler(onBack = onDismiss)
    DialogPanel {
        TvText(stringResource(R.string.system_apps_clear_title, row.label), style = t.title, maxLines = 2)
        TvText(
            stringResource(R.string.system_apps_clear_text),
            style = t.body,
            color = c.textMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = stringResource(R.string.system_apps_cancel), onClick = onDismiss, primary = true, focusRequester = cancel)
            TvButton(
                text = stringResource(R.string.system_apps_action_clear_data),
                onClick = onConfirm,
                contentDescription = stringResource(R.string.system_apps_clear_desc, row.label),
            )
        }
    }
}

private fun openApp(context: Context, packageName: String) {
    val pm = context.packageManager
    val intent = pm.getLeanbackLaunchIntentForPackage(packageName) ?: pm.getLaunchIntentForPackage(packageName) ?: return
    runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Системний екран «Про застосунок»; фолбек — загальні налаштування (CLAUDE.md §7). */
internal fun openAppDetails(context: Context, packageName: String) {
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri())
    val target = if (details.resolveActivity(context.packageManager) != null) details else Intent(Settings.ACTION_SETTINGS)
    runCatching { context.startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

/** Системний діалог видалення: підтвердження вже було, а сам пакет видаляє лише система. */
private fun uninstall(context: Context, packageName: String) {
    val intent = Intent(Intent.ACTION_DELETE, "package:$packageName".toUri())
    if (intent.resolveActivity(context.packageManager) != null) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    } else {
        openAppDetails(context, packageName)
    }
}

private const val PLATE_ICON_DP = 33
