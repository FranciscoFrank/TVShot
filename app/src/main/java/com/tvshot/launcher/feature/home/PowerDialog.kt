package com.tvshot.launcher.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.design.RequestInitialFocus
import com.tvshot.launcher.core.design.TvButton
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.PowerAction
import com.tvshot.launcher.core.system.PowerBlock
import com.tvshot.launcher.core.system.PowerControl
import com.tvshot.launcher.core.system.PowerLogic
import com.tvshot.launcher.core.system.SleepTimer
import com.tvshot.launcher.core.system.SleepTimerLogic
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.tvshot.launcher.core.i18n.asString

/**
 * Діалог живлення (LN-14.3, макет DlgPower): «Сон» і «Перезавантажити». Недоступна дія (немає
 * платформного дозволу) лишається в списку з поясненням, OK на ній нічого не робить. Перед
 * перезавантаженням другий крок із підтвердженням; фокус стартує на «Скасувати».
 * Третя картка «Таймер сну» (LN-14.7) відкриває крок із вибором 30 / 60 / 90 хв; на активному таймері
 * показує залишок і дає його вимкнути. Таймер працює й без дозволу на сон: тоді лише глушить звук і
 * вмикає заставку.
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun PowerDialog(power: PowerControl, sleepTimer: SleepTimer, onDismiss: () -> Unit) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val blocks = remember(power) { PowerAction.values().associateWith { power.availability(it) } }
    var confirm by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<PowerAction?>(null) }
    var timerStep by remember { mutableStateOf(false) }
    val timerLeft by sleepTimer.remaining.collectAsState()
    LaunchedEffect(Unit) { sleepTimer.trackWhileVisible() }
    val first = remember(confirm, timerStep) { FocusRequester() }
    RequestInitialFocus(first)
    BackHandler { if (confirm) confirm = false else if (timerStep) timerStep = false else onDismiss() }

    Box(Modifier.fillMaxSize().background(c.scrim), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(900.dp)
                .background(c.surface, RoundedCornerShape(32.dp))
                .border(2.dp, c.outline, RoundedCornerShape(32.dp))
                .padding(36.dp)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            if (timerStep) {
                TvText(stringResource(R.string.home_power_timer_title), style = t.headline)
                TvText(
                    timerLeft?.let { stringResource(R.string.home_power_timer_left, SleepTimerLogic.label(it)) }
                        ?: stringResource(R.string.home_power_timer_idle),
                    style = t.body,
                    color = c.textMuted,
                )
                if (blocks[PowerAction.Sleep] != null) {
                    TvText(stringResource(R.string.home_power_timer_no_system), style = t.meta, color = c.textMuted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    SleepTimerLogic.Choices.forEachIndexed { i, minutes ->
                        TvButton(
                            stringResource(R.string.home_power_minutes, minutes),
                            onClick = { sleepTimer.start(minutes); timerStep = false },
                            primary = i == 0,
                            contentDescription = stringResource(R.string.home_power_sleep_in_a11y, minutes),
                            focusRequester = if (i == 0) first else null,
                        )
                    }
                    if (timerLeft != null) {
                        TvButton(
                            stringResource(R.string.home_power_timer_cancel),
                            onClick = { sleepTimer.cancel(); timerStep = false },
                            contentDescription = stringResource(R.string.home_power_timer_cancel_a11y),
                        )
                    }
                }
                TvText(stringResource(R.string.home_power_back_to_power), style = t.meta, color = c.textMuted)
            } else if (confirm) {
                TvText(stringResource(R.string.home_power_restart_title), style = t.headline)
                TvText(
                    stringResource(R.string.home_power_restart_note),
                    style = t.body,
                    color = c.textMuted,
                )
                if (failed == PowerAction.Restart) {
                    TvText(PowerLogic.note(PowerBlock.Failed).asString(), style = t.meta, color = c.error)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TvButton(stringResource(R.string.home_power_cancel), onClick = { confirm = false }, primary = true, focusRequester = first)
                    TvButton(
                        stringResource(R.string.home_power_restart),
                        onClick = { if (!power.reboot()) failed = PowerAction.Restart },
                        contentDescription = stringResource(R.string.home_power_restart_now_a11y),
                    )
                }
            } else {
                TvText(stringResource(R.string.home_power_title), style = t.headline)
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    PowerCard(
                        icon = ShellIcons.Moon,
                        title = stringResource(R.string.home_power_sleep),
                        subtitle = noteOr(blocks[PowerAction.Sleep], failed == PowerAction.Sleep, stringResource(R.string.home_power_sleep_sub)),
                        enabled = blocks[PowerAction.Sleep] == null,
                        requester = first,
                        modifier = Modifier.weight(1f),
                    ) { if (power.sleep()) onDismiss() else failed = PowerAction.Sleep }
                    PowerCard(
                        icon = ShellIcons.Restart,
                        title = stringResource(R.string.home_power_restart),
                        subtitle = noteOr(blocks[PowerAction.Restart], false, stringResource(R.string.home_power_restart_sub)),
                        enabled = blocks[PowerAction.Restart] == null,
                        requester = null,
                        modifier = Modifier.weight(1f),
                    ) { confirm = true }
                    PowerCard(
                        icon = ShellIcons.Timer,
                        title = stringResource(R.string.home_power_timer_title),
                        subtitle = timerLeft?.let { SleepTimerLogic.label(it).asString() } ?: stringResource(R.string.home_power_timer_choices),
                        enabled = true,
                        requester = null,
                        modifier = Modifier.weight(1f),
                    ) { timerStep = true }
                }
                TvText(stringResource(R.string.home_power_back_cancel), style = t.meta, color = c.textMuted)
            }
        }
    }
}

@Composable
private fun noteOr(block: PowerBlock?, failed: Boolean, normal: String): String = when {
    block != null -> PowerLogic.note(block).asString()
    failed -> PowerLogic.note(PowerBlock.Failed).asString()
    else -> normal
}

@Composable
private fun PowerCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    requester: FocusRequester?,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = { if (enabled) onClick() },
        contentDescription = if (enabled) {
            stringResource(R.string.home_power_card_a11y, title, subtitle)
        } else {
            stringResource(R.string.home_power_card_unavailable_a11y, title, subtitle)
        },
        modifier = modifier,
        radius = 24.dp,
        scale = 1f,
        shadowElevation = 0.dp,
        focusRequester = requester,
    ) { focused ->
        val fg = if (focused) c.onStrong else if (enabled) c.text else c.textMuted
        Column(Modifier.padding(26.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            TvIcon(icon, fg, size = 40.dp)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TvText(title, style = TvShotTheme.typography.title, color = fg, maxLines = 1)
                TvText(
                    subtitle,
                    style = TvShotTheme.typography.metaS,
                    color = if (focused) c.onStrongMuted else c.textMuted,
                    maxLines = 2,
                )
            }
        }
    }
}
