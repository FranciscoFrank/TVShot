package com.tvshot.launcher.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.HintOverride
import com.tvshot.launcher.core.design.HintPlacement
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.SectionLabel
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.system.net.InterfaceDetails
import com.tvshot.launcher.core.system.net.NetworkDetailsReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val PanelWidth = 700.dp
private val LabelWidth = 150.dp

/**
 * Бічна панель мережі зліва («Розширений» режим, LN-5.4). Дані читаються на IO одразу після
 * відкриття й оновлюються не частіше за раз на 2 с, лише поки екран STARTED; закрита панель
 * нічого не опитує. Back закриває ([onClose]); фокус лишається на кнопці й не тікає на плитки.
 */
@Composable
internal fun NetworkPanelHost(
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reader = remember { NetworkDetailsReader(context) }
    var details by remember { mutableStateOf<List<InterfaceDetails>?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(reader, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                details = withContext(Dispatchers.IO) { reader.read() }
                delay(NETWORK_PANEL_REFRESH_MS)
            }
        }
    }
    NetworkPanel(details, onOpenSettings, onClose, modifier)
}

/** Сама панель; [details] = `null` поки дані ще не прочитано. */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
internal fun NetworkPanel(
    details: List<InterfaceDetails>?,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val sp = TvShotTheme.spacing
    val t = TvShotTheme.typography
    val button = remember { FocusRequester() }
    LaunchedEffect(Unit) { button.requestInitialFocus() }
    val settingsHint = stringResource(R.string.home_netpanel_hint_settings)
    val closeHint = stringResource(R.string.home_netpanel_hint_close)
    val hints = remember(settingsHint, closeHint) { listOf(KeyHint("OK", settingsHint), KeyHint("Back", closeHint)) }
    BackHandler(onBack = onClose)

    Box(modifier.fillMaxSize().background(c.scrim)) {
        val shape = RoundedCornerShape(Radii.cardLarge)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = sp.safeHorizontal, top = sp.safeVertical, bottom = sp.safeVertical)
                .width(PanelWidth)
                .fillMaxHeight()
                .shadow(30.dp, shape, clip = false)
                .background(c.surface, shape)
                .border(sp.divider, c.outline, shape)
                .padding(28.dp)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            TvText(stringResource(R.string.home_netpanel_title), style = t.heading, maxLines = 1)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                when {
                    details == null -> TvText(stringResource(R.string.home_netpanel_loading), style = t.bodyS, color = c.textMuted)
                    details.isEmpty() -> TvText(stringResource(R.string.home_netpanel_empty), style = t.bodyS, color = c.textMuted)
                    else -> details.forEachIndexed { index, d ->
                        if (index > 0) Box(Modifier.fillMaxWidth().height(sp.divider).background(c.outline))
                        InterfaceBlock(d)
                    }
                }
            }
            TvButton(
                text = stringResource(R.string.home_netpanel_settings_button),
                onClick = onOpenSettings,
                primary = true,
                leadingIcon = TvIcons.Gear,
                focusRequester = button,
                modifier = Modifier.fillMaxWidth(),
            )
            HintOverride(hints, HintPlacement(HintPlacement.Side.Start, PanelWidth))
        }
    }
}

@Composable
private fun InterfaceBlock(d: InterfaceDetails) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(interfaceTitle(d).asString())
        for (row in networkRows(d)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvText(row.label.asString(), Modifier.width(LabelWidth), style = t.metaS, color = c.textMuted, maxLines = 1)
                Column(Modifier.weight(1f)) {
                    for (v in row.values) TvText(v.asString(), style = t.metaL, maxLines = 1)
                }
            }
        }
    }
}
