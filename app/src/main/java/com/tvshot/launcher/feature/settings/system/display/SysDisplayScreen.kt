package com.tvshot.launcher.feature.settings.system.display

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.UiText
import com.tvshot.launcher.core.i18n.asString
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.design.Chip
import com.tvshot.launcher.core.design.HintCard
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.SettingToggleRow
import com.tvshot.launcher.core.design.SettingValueRow
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.ChangeMode
import com.tvshot.launcher.core.system.DisplayControl
import com.tvshot.launcher.feature.media.DialogPanel
import com.tvshot.launcher.feature.settings.AndroidSettingsLinks
import com.tvshot.launcher.feature.settings.SectionList
import com.tvshot.launcher.feature.settings.SettingsNavActions
import com.tvshot.launcher.feature.settings.SettingsSectionLabel
import com.tvshot.launcher.feature.settings.system.SysInfoCard
import com.tvshot.launcher.feature.settings.system.SysOpenInAndroidRow
import com.tvshot.launcher.feature.settings.system.SysPageScaffold
import com.tvshot.launcher.feature.settings.system.apps.requestFocusWhenReady
import com.tvshot.launcher.feature.settings.system.SystemSignatureChip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val POLL_MS = 5_000L

/** Режим, який щойно застосували й чекаємо підтвердження; [previous] повертаємо, якщо не підтвердять. */
private data class PendingMode(val previous: DisplayMode, val applied: DisplayMode)

/**
 * Сторінка «Екран» (LN-23.4): поточний режим і режими, які підтримує телевізор (sysfs Amlogic),
 * HDMI-CEC. Режим перемикається напряму лише коли надано `SYSTEM_CONTROL` (збірка `system`), із
 * 15 с на підтвердження й поверненням; CEC напряму лише з `WRITE_SECURE_SETTINGS`. Інакше значення
 * лише показані, а зміна веде в TvSettings. HDR, глибину кольору й масштаб не малюємо: цей телевізор
 * і прошивка їх не віддають (`hdr_cap` порожній, глибини кольору поточної немає, `window_axis` лише через root).
 */
@Composable
internal fun SysDisplayScreen(
    nav: SettingsNavActions,
    clockText: String,
    openAndroidSetting: (action: String) -> Unit,
) {
    val context = LocalContext.current
    val control = remember { DisplayControl(context) }
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val resolutionDirect = remember { control.resolutionMode == ChangeMode.Direct }
    val cecDirect = remember { control.cecMode == ChangeMode.Direct }

    var state by remember { mutableStateOf(DisplayState()) }
    var refresh by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<PendingMode?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }

    LaunchedEffect(lifecycle, refresh) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                state = withContext(Dispatchers.IO) { readState(control) }
                loaded = true
                delay(POLL_MS)
            }
        }
    }

    val androidAction = AndroidSettingsLinks.find(AndroidSettingsLinks.DISPLAY).action
    val open = { openAndroidSetting(androidAction) }

    Box(Modifier.fillMaxSize()) {
        SysPageScaffold(
            androidId = AndroidSettingsLinks.DISPLAY,
            clockText = clockText,
            nav = nav,
            aside = {
                val lines = buildList {
                    state.current?.let { add(stringResource(R.string.system_display_info_mode) to it.title.asString()) }
                    if (!state.connected) add("HDMI" to stringResource(R.string.system_display_info_tv_disconnected))
                    state.tvName?.let { add(stringResource(R.string.system_display_info_tv) to it) }
                    DisplayLogic.maxSupported(state.supported)?.let {
                        add(stringResource(R.string.system_display_info_supports) to stringResource(R.string.system_display_info_up_to, it))
                    }
                }
                if (lines.isNotEmpty()) SysInfoCard(label = stringResource(R.string.system_display_info_label), lines = lines)
                if (resolutionDirect) {
                    HintCard(
                        title = stringResource(R.string.system_display_safe_title),
                        paragraphs = listOf(stringResource(R.string.system_display_safe_body, DisplayLogic.CONFIRM_SECONDS)),
                    )
                }
            },
        ) { first ->
            // Стан читається асинхронно: стартовий фокус ставимо, коли перший елемент уже є.
            LaunchedEffect(loaded) { if (loaded) first.requestFocusWhenReady() }
            val modes = remember(state.supported) { DisplayLogic.selectable(state.supported) }
            SectionList {
                if (state.hasModeInfo) {
                    item(key = "res-label") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            SettingsSectionLabel(stringResource(R.string.system_display_res_label))
                            if (!resolutionDirect) SystemSignatureChip()
                        }
                    }
                    if (resolutionDirect && modes.isNotEmpty()) {
                        item(key = "res-modes") {
                            ModeChips(modes, state.current, first) { picked ->
                                val previous = state.current
                                if (previous != null && picked.id != previous.id) {
                                    error = null
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) { control.setMode(picked.id) }
                                        if (ok) pending = PendingMode(previous, picked) else error = UiText.res(R.string.system_display_error_rejected, picked.title)
                                        refresh++
                                    }
                                }
                            }
                        }
                        error?.let { msg ->
                            item(key = "res-error") {
                                TvText(msg.asString(), modifier = Modifier.padding(horizontal = 4.dp), style = TvShotTheme.typography.bodyS, color = TvShotTheme.colors.error)
                            }
                        }
                    } else {
                        item(key = "res-row") {
                            SettingValueRow(
                                title = stringResource(R.string.system_display_res_title),
                                value = state.current?.title?.asString() ?: "—",
                                subtitle = stringResource(R.string.system_display_res_hint),
                                onClick = open,
                                focusRequester = first,
                            )
                        }
                    }
                }
                state.cecEnabled?.let { cec ->
                    item(key = "cec") {
                        val title = stringResource(R.string.system_display_cec_title)
                        if (cecDirect) {
                            SettingToggleRow(
                                title = title,
                                subtitle = "HDMI-CEC",
                                checked = cec,
                                onCheckedChange = { on ->
                                    scope.launch {
                                        withContext(Dispatchers.IO) { control.setCec(on) }
                                        refresh++
                                    }
                                },
                                focusRequester = if (state.hasModeInfo) null else first,
                            )
                        } else {
                            SettingValueRow(
                                title = title,
                                value = stringResource(if (cec) R.string.system_display_cec_on else R.string.system_display_cec_off),
                                subtitle = stringResource(R.string.system_display_cec_hint),
                                onClick = open,
                                focusRequester = if (state.hasModeInfo) null else first,
                            )
                        }
                    }
                }
                item(key = "android") {
                    SysOpenInAndroidRow(
                        AndroidSettingsLinks.DISPLAY,
                        openAndroidSetting,
                        focusRequester = if (loaded && !state.hasModeInfo && state.cecEnabled == null) first else null,
                    )
                }
            }
        }
        pending?.let { p ->
            ConfirmModeDialog(
                change = p,
                onKeep = { pending = null },
                onRevert = {
                    pending = null
                    scope.launch {
                        withContext(Dispatchers.IO) { control.setMode(p.previous.id) }
                        refresh++
                    }
                },
                revertNow = { control.setMode(p.previous.id) },
            )
        }
    }
}

private fun readState(control: DisplayControl): DisplayState {
    val supported = DisplayLogic.parseCapabilities(control.readCapabilities())
    return DisplayState(
        current = DisplayLogic.parseMode(control.readMode()),
        supported = supported,
        tvName = DisplayLogic.parseTvName(control.readEdid()),
        connected = control.readHotplug()?.let { DisplayLogic.hotplug(it) } ?: true,
        cecEnabled = control.cecEnabled(),
    )
}

@Composable
private fun ModeChips(
    modes: List<DisplayMode>,
    current: DisplayMode?,
    first: FocusRequester,
    onPick: (DisplayMode) -> Unit,
) {
    val startId = current?.id?.takeIf { id -> modes.any { it.id == id } } ?: modes.first().id
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
        verticalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m),
    ) {
        modes.forEach { m ->
            val title = m.title.asString()
            Chip(
                text = title,
                selected = m.id == current?.id,
                onClick = { onPick(m) },
                contentDescription = stringResource(R.string.system_display_chip_desc, title),
                focusRequester = if (m.id == startId) first else null,
            )
        }
    }
}

/**
 * «Залишити цей режим?» з відліком. Без підтвердження (або Back, або вихід зі сторінки) повертаємо
 * попередній режим: якщо картинки немає, користувач нічого не натиснув. [revertNow] синхронний,
 * для виходу зі сторінки.
 */
@Composable
private fun ConfirmModeDialog(
    change: PendingMode,
    onKeep: () -> Unit,
    onRevert: () -> Unit,
    revertNow: () -> Boolean,
) {
    val t = TvShotTheme.typography
    val c = TvShotTheme.colors
    var left by remember { mutableIntStateOf(DisplayLogic.CONFIRM_SECONDS) }
    var resolved by remember { mutableStateOf(false) }
    val keep = remember { FocusRequester() }
    RequestInitialFocus(keep)
    BackHandler { resolved = true; onRevert() }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000)
            left--
        }
        if (!resolved) {
            resolved = true
            onRevert()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            if (!resolved) Thread { revertNow() }.start()
        }
    }
    DialogPanel {
        TvText(stringResource(R.string.system_display_confirm_title, change.applied.title.asString()), style = t.title, maxLines = 2)
        TvText(DisplayLogic.confirmText(left).asString(), style = t.body, color = c.textMuted)
        Row(horizontalArrangement = Arrangement.spacedBy(TvShotTheme.spacing.m)) {
            TvButton(text = stringResource(R.string.system_display_confirm_keep), onClick = { resolved = true; onKeep() }, primary = true, focusRequester = keep)
            TvButton(text = stringResource(R.string.system_display_confirm_revert), onClick = { resolved = true; onRevert() })
        }
    }
}
