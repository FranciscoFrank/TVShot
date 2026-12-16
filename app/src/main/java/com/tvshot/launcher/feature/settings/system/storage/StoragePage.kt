package com.tvshot.launcher.feature.settings.system.storage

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tvshot.launcher.R
import com.tvshot.launcher.core.data.AppGraph
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.data.settings.UiMode
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.PackageControl
import com.tvshot.launcher.core.system.PackageSizeReader
import com.tvshot.launcher.core.system.StorageStats
import com.tvshot.launcher.core.system.storage.LOW_SPACE_BYTES
import com.tvshot.launcher.core.system.storage.ScanResult
import com.tvshot.launcher.core.system.storage.StorageVolume
import com.tvshot.launcher.core.system.storage.VolumeKind
import com.tvshot.launcher.core.system.storage.volumeDisplayNames
import com.tvshot.launcher.feature.media.DialogPanel
import com.tvshot.launcher.feature.media.EjectDialog
import com.tvshot.launcher.feature.media.EjectHelp
import com.tvshot.launcher.feature.media.sizeText
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.OutlinedCard
import com.tvshot.launcher.feature.settings.SectionList
import com.tvshot.launcher.feature.settings.SelectableRow
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.SettingsSectionLabel
import com.tvshot.launcher.feature.settings.system.SysOpenInAndroidRow
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import com.tvshot.launcher.feature.settings.system.apps.AppActionButton
import com.tvshot.launcher.feature.settings.system.apps.PackageSizeCache
import com.tvshot.launcher.feature.settings.system.apps.PinGate
import com.tvshot.launcher.feature.settings.system.apps.openAppDetails
import com.tvshot.launcher.feature.settings.system.apps.requestFocusWhenReady
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface StorageDialog {
    data class Eject(val name: String, val usb: Boolean) : StorageDialog
    data class ConfirmFormat(val name: String, val usb: Boolean) : StorageDialog
    data class Pin(val name: String, val usb: Boolean) : StorageDialog
}

/**
 * Сторінка «Сховище» блоку Android (LN-23.7, макет SysStorage): пам'ять приставки за категоріями,
 * USB/SD, «найбільше місця». Усе читається лише поки сторінка відкрита й звільняється при виході.
 *
 * Дії: «Вилучити безпечно» й «Форматувати» завжди ведуть у системний екран сховища (CLAUDE.md §7:
 * відмонтувати чи форматувати знімний носій без системного підпису не можна), форматування ще й
 * за підтвердженням і PIN. «Очистити» кеш напряму лише з `DELETE_CACHE_FILES` (збірка `system`).
 * Кнопки «Відкрити в Медіа» немає: сторінка не має доступу до навігації за підписом Entry, а
 * з Головного екрана Медіа відкривається однією кнопкою.
 */
@Composable
internal fun StoragePage(
    graph: AppGraph,
    nav: SettingsNavActions,
    clockText: String,
    uiMode: UiMode,
    openAndroidSetting: (action: String) -> Unit,
) {
    val appContext = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val control = remember { PackageControl(appContext) }
    val sizeScope = remember { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
    DisposableEffect(Unit) { onDispose { sizeScope.cancel() } }
    val sizeCache = remember { PackageSizeCache(PackageSizeReader(appContext), sizeScope) }
    val sizes by sizeCache.sizes.collectAsStateWithLifecycle()
    val failed by sizeCache.failed.collectAsStateWithLifecycle()

    val volumes by graph.storageMonitor.volumes().collectAsStateWithLifecycle(initialValue = null as List<StorageVolume>?)
    var internal by remember { mutableStateOf<StorageStats?>(null) }
    var packages by remember { mutableStateOf<List<StoragePackage>?>(null) }
    var scan by remember { mutableStateOf<ScanResult?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var dialog by remember { mutableStateOf<StorageDialog?>(null) }

    LaunchedEffect(tick) {
        internal = withContext(Dispatchers.IO) { StorageLoader.internalStats() }
        if (packages == null) {
            val list = withContext(Dispatchers.IO) { StorageLoader.packages(appContext) }
            packages = list
            sizeCache.requestAll(list.map { it.packageName })
        }
        scan = withContext(Dispatchers.IO) { StorageLoader.scanMedia() }
    }

    val pkgs = packages.orEmpty()
    val breakdown = remember(internal, pkgs, sizes, scan) {
        internal?.let {
            StorageLogic.breakdown(
                totalBytes = it.totalBytes,
                freeBytes = it.freeBytes,
                apps = StorageLogic.appsBytes(pkgs, sizes),
                cache = StorageLogic.cacheBytes(pkgs, sizes),
                media = scan?.totalBytes ?: 0L,
            )
        }
    }
    val done = sizes.size + failed.size
    val allFailed = pkgs.isNotEmpty() && failed.size == pkgs.size
    val counting = pkgs.isNotEmpty() && done < pkgs.size
    val largest = remember(pkgs, sizes, scan) {
        StorageLogic.largest(pkgs, sizes, scan?.largest.orEmpty(), excludePackages = setOf(appContext.packageName))
    }
    val ready = volumes != null && internal != null

    val resources = LocalResources.current
    fun toast(text: UiText) = Toast.makeText(appContext, text.asString(resources), Toast.LENGTH_SHORT).show()

    fun openSystem(usb: Boolean) = openAndroidSetting(EjectHelp.settingsAction(usb))

    Box {
    SysPageScaffold(
        androidId = AndroidSettingsLinks.STORAGE,
        clockText = clockText,
        nav = nav,
        aside = {
            val free = breakdown?.freeBytes ?: Long.MAX_VALUE
            HintCard(
                title = StorageLogic.hintTitle(free, LOW_SPACE_BYTES).asString(),
                paragraphs = listOf(stringResource(R.string.system_storage_hint_body)),
            )
        },
    ) { first ->
        LaunchedEffect(ready) { if (ready) first.requestFocusWhenReady() }
        if (!ready) {
            TvText(stringResource(R.string.system_storage_loading), style = TvShotTheme.typography.body, color = TvShotTheme.colors.textMuted)
            return@SysPageScaffold
        }
        val vols = volumes.orEmpty()
        val names = volumeDisplayNames(vols).map { it.asString() }
        SectionList(Modifier.weight(1f)) {
            item(key = "memory") {
                breakdown?.let { MemoryCard(it, counting, done, pkgs.size, allFailed, scan, first) }
            }
            vols.forEachIndexed { i, v ->
                item(key = "volume-${v.id}") {
                    VolumeCard(
                        name = names[i],
                        volume = v,
                        onEject = { dialog = StorageDialog.Eject(names[i], v.kind == VolumeKind.Usb) },
                        onFormat = { dialog = StorageDialog.ConfirmFormat(names[i], v.kind == VolumeKind.Usb) },
                        ejectFocus = null,
                    )
                }
            }
            if (largest.isNotEmpty()) {
                item(key = "largest-label") { SettingsSectionLabel(stringResource(R.string.system_storage_largest_label)) }
                items(largest, key = { "${it.kind}-${it.packageName ?: it.title.toString()}" }) { item ->
                    LargestRow(
                        item = item,
                        onClick = {
                            val pkg = item.packageName ?: return@LargestRow
                            if (item.kind == LargestKind.Cache && control.canClearCache) {
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) { control.clearCache(pkg) }
                                    toast(UiText.res(if (ok) R.string.system_storage_toast_cache_cleared else R.string.system_storage_toast_cache_failed))
                                    delay(1_500)
                                    sizeCache.refresh(pkg)
                                    tick++
                                }
                            } else {
                                openAppDetails(appContext, pkg)
                            }
                        },
                    )
                }
            }
            item(key = "android") {
                SysOpenInAndroidRow(
                    AndroidSettingsLinks.STORAGE,
                    openAndroidSetting,
                    focusRequester = null,
                )
            }
        }
    }

        when (val d = dialog) {
            null -> Unit
            is StorageDialog.Eject -> EjectDialog(
                sourceName = d.name,
                onOpenSettings = { dialog = null; openSystem(d.usb) },
                onDismiss = { dialog = null },
            )
            is StorageDialog.ConfirmFormat -> ConfirmFormatDialog(
                name = d.name,
                onConfirm = {
                    scope.launch {
                        if (graph.pinStore.isSet.first()) {
                            dialog = StorageDialog.Pin(d.name, d.usb)
                        } else {
                            dialog = null
                            openSystem(d.usb)
                        }
                    }
                },
                onDismiss = { dialog = null },
            )
            is StorageDialog.Pin -> PinGate(
                graph = graph,
                subtitle = stringResource(R.string.system_storage_pin_subtitle, d.name),
                onGranted = { dialog = null; openSystem(d.usb) },
                onCancel = { dialog = null },
            )
        }
    }
}

@Composable
private fun categoryColor(category: StorageCategory): Color {
    val c = TvShotTheme.colors
    return when (category) {
        StorageCategory.Apps -> c.strong
        StorageCategory.Cache -> c.mid
        StorageCategory.Media -> c.soft
        StorageCategory.System -> c.textMuted.copy(alpha = 0.45f)
        StorageCategory.Free -> c.surfaceMuted
    }
}

/** «Памʼять приставки»: заголовок, смужка за категоріями й легенда (макет SysStorage). */
@Composable
private fun MemoryCard(
    b: StorageBreakdown,
    counting: Boolean,
    done: Int,
    total: Int,
    sizesUnavailable: Boolean,
    scan: ScanResult?,
    focusRequester: FocusRequester,
) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val fractions = remember(b) { StorageLogic.fractions(b) }
    val colors = StorageCategory.entries.map { categoryColor(it) }
    // Картка лише інформаційна, але фокусована: старт не має потрапляти на «Вилучити безпечно».
    TvFocusSurface(
        onClick = {},
        contentDescription = stringResource(R.string.system_storage_memory_desc, StorageLogic.freeSummary(b.totalBytes, b.freeBytes).asString()),
        modifier = Modifier.fillMaxWidth(),
        radius = 22.dp,
        scale = 1f,
        focusedColor = c.surface,
        focusedBorder = c.strong,
        shadowElevation = 0.dp,
        focusRequester = focusRequester,
    ) { _ ->
        Column(Modifier.padding(horizontal = 26.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                TvText(stringResource(R.string.system_storage_memory_title), style = t.title)
                TvText(StorageLogic.freeSummary(b.totalBytes, b.freeBytes).asString(), style = t.meta)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(c.surfaceMuted)
                    .drawBehind {
                        var x = 0f
                        // Остання категорія («Вільно») лишається фоном смужки.
                        fractions.dropLast(1).forEachIndexed { i, (_, f) ->
                            val w = size.width * f
                            if (w > 0f) drawRect(colors[i], topLeft = Offset(x, 0f), size = Size(w, size.height))
                            x += w
                        }
                    },
            )
            val cats = StorageCategory.entries
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { cats.take(3).forEach { Legend(it, b, colors[it.ordinal]) } }
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) { cats.drop(3).forEach { Legend(it, b, colors[it.ordinal]) } }
            val note = when {
                counting -> stringResource(R.string.system_storage_note_counting, done, total)
                sizesUnavailable -> stringResource(R.string.system_storage_note_sizes_unavailable)
                scan != null && !scan.readable -> stringResource(R.string.system_storage_note_unreadable)
                scan != null && !scan.complete -> stringResource(R.string.system_storage_note_incomplete)
                else -> stringResource(R.string.system_storage_note_approx)
            }
            TvText(note, style = t.metaS, color = c.textMuted)
        }
    }
}

@Composable
private fun Legend(category: StorageCategory, b: StorageBreakdown, color: Color) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .size(12.dp)
                .background(color, CircleShape)
                .then(if (category == StorageCategory.Free) Modifier.border(1.dp, c.outline, CircleShape) else Modifier),
        )
        TvText(stringResource(category.label), style = t.bodyXS, maxLines = 1)
        TvText(sizeText(b.bytes(category)).asString(), style = t.metaS, color = c.textMuted, maxLines = 1)
    }
}

/** Картка USB/SD: назва, вільне місце й кнопки. */
@Composable
private fun VolumeCard(
    name: String,
    volume: StorageVolume,
    onEject: () -> Unit,
    onFormat: () -> Unit,
    ejectFocus: FocusRequester?,
) {
    val t = TvShotTheme.typography
    OutlinedCard(radius = 22) {
        Column(Modifier.padding(horizontal = 26.dp, vertical = 22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    TvIcon(TvIcons.Usb, TvShotTheme.colors.text, size = 26.dp)
                    TvText(name, style = t.title, maxLines = 1)
                }
                TvText(StorageLogic.freeSummary(volume.totalBytes, volume.freeBytes).asString(), style = t.meta)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppActionButton(
                    text = stringResource(R.string.system_storage_eject),
                    onClick = onEject,
                    primary = true,
                    contentDescription = stringResource(R.string.system_storage_eject_desc, name),
                    focusRequester = ejectFocus,
                )
                AppActionButton(
                    text = stringResource(R.string.system_storage_format),
                    onClick = onFormat,
                    outlined = true,
                    contentDescription = stringResource(R.string.system_storage_format_desc, name),
                )
            }
        }
    }
}

/** Рядок «Найбільше місця»: з дією (кеш, дані) фокусований, файл лише показується. */
@Composable
private fun LargestRow(item: LargestItem, onClick: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val action = StorageLogic.actionLabel(item)?.asString()
    if (action == null) {
        OutlinedCard(radius = 22) {
            Row(
                Modifier.fillMaxWidth().height(68.dp).padding(horizontal = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TvText(item.title.asString(), style = t.body, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                TvText(sizeText(item.bytes).asString(), style = t.metaS)
            }
        }
        return
    }
    SelectableRow(
        onClick = onClick,
        contentDescription = stringResource(R.string.system_storage_largest_desc, item.title.asString(), sizeText(item.bytes).asString(), action),
        minHeight = 68,
    ) { _ ->
        TvText(item.title.asString(), style = t.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            TvText(sizeText(item.bytes).asString(), style = t.metaS)
            TvText(action, style = t.bodyStrong, color = c.textMuted)
        }
    }
}

/** Форматування стирає все: підтвердження, далі PIN (якщо є) і системний екран, де його й виконують. */
@Composable
private fun ConfirmFormatDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    val cancel = remember { FocusRequester() }
    RequestInitialFocus(cancel)
    BackHandler(onBack = onDismiss)
    DialogPanel {
        TvText(stringResource(R.string.system_storage_format_title, name), style = t.title, maxLines = 2)
        TvText(
            stringResource(R.string.system_storage_format_text),
            style = t.body,
            color = c.textMuted,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = stringResource(R.string.system_storage_cancel), onClick = onDismiss, primary = true, focusRequester = cancel)
            TvButton(
                text = stringResource(R.string.system_storage_continue),
                onClick = onConfirm,
                contentDescription = stringResource(R.string.system_storage_continue_desc, name),
            )
        }
    }
}
