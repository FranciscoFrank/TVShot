package com.tvshot.launcher.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tvshot.launcher.R
import com.tvshot.launcher.core.i18n.asString
import com.tvshot.launcher.core.design.ProgressTrack
import com.tvshot.launcher.core.design.KeyHint
import com.tvshot.launcher.core.design.HintOverride
import com.tvshot.launcher.core.design.HintPlacement
import com.tvshot.launcher.core.design.requestInitialFocus
import com.tvshot.launcher.core.design.FocusPolicy
import com.tvshot.launcher.core.design.LocalAnimationMode
import com.tvshot.launcher.core.design.Radii
import com.tvshot.launcher.core.design.ThemeMode
import com.tvshot.launcher.core.design.TvFocusSurface
import com.tvshot.launcher.core.design.TvIcon
import com.tvshot.launcher.core.design.TvIcons
import com.tvshot.launcher.core.design.TvShotTheme
import com.tvshot.launcher.core.design.TvText
import com.tvshot.launcher.core.system.PowerLogic

private const val KEYCODE_MENU = android.view.KeyEvent.KEYCODE_MENU

private val QuickHintPlacement = HintPlacement(HintPlacement.Side.End, 600.dp)


/**
 * Швидке меню по кнопці Menu (LN-14.1, макет Quick): `scrim` на весь екран і права панель
 * 600 dp: картка памʼяті, п'ять пунктів, підказка кнопок. Стартовий фокус на «Звільнити памʼять»;
 * фокус не виходить за панель (як у [ActionMenu]). Menu і Back закривають ([onDismiss]);
 * повернення фокуса на попередній елемент робить власник стану, як у [HomeScreen].
 *
 * «Звільнити памʼять» не закриває меню: стан [QuickMenuState.freedMb] показує результат
 * («Звільнено 120 МБ», картка памʼяті оновлюється). Решта дій закривають меню на боці власника
 * ([QuickMenuLogic.closesMenu]). Панель з'являється через `graphicsLayer` (alpha + зсув).
 */
@Composable
@OptIn(ExperimentalComposeUiApi::class)
fun QuickMenu(
    state: QuickMenuState,
    onAction: (QuickAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = TvShotTheme.colors
    val first = remember { FocusRequester() }
    val menuKey = remember { MenuKeyToggle() }
    val mode = LocalAnimationMode.current
    val spec = remember(mode) { FocusPolicy.animationSpec(mode) }
    val enter = remember { Animatable(if (spec == null) 1f else 0f) }
    LaunchedEffect(Unit) { spec?.let { enter.animateTo(1f, it) } }
    LaunchedEffect(Unit) { first.requestInitialFocus() }
    BackHandler(onBack = onDismiss)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c.scrim)
            .onPreviewKeyEvent { e ->
                if (e.nativeKeyEvent.keyCode != KEYCODE_MENU) return@onPreviewKeyEvent false
                val down = e.type == KeyEventType.KeyDown
                if (menuKey.onMenuKey(down, e.nativeKeyEvent.repeatCount)) onDismiss()
                true
            },
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(600.dp)
                .fillMaxHeight()
                .graphicsLayer {
                    alpha = enter.value
                    translationX = (1f - enter.value) * 48.dp.toPx()
                }
                .shadow(30.dp, clip = false)
                .background(c.surface)
                .border(TvShotTheme.spacing.divider, c.outline)
                .padding(horizontal = 48.dp, vertical = TvShotTheme.spacing.safeVertical)
                .focusProperties { onExit = { cancelFocusChange() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            val modeLabel = QuickMenuLogic.modeLabel(state.advancedMode).asString()
            TvText(stringResource(R.string.home_quick_title), style = TvShotTheme.typography.headline)
            MemoryCard(state)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val done = QuickMenuLogic.freeMemoryDone(state)
                val freedLabel = if (done) QuickMenuLogic.freedText(state.freedMb ?: 0).asString() else ""
                QuickRow(
                    icon = if (done) TvIcons.Check else ShellIcons.FreeMemory,
                    label = if (done) freedLabel else stringResource(R.string.home_quick_free_memory),
                    hint = if (done) null else QuickMenuLogic.estimateText(state.estimatedFreeMb).asString(),
                    description = if (done) freedLabel else stringResource(R.string.home_quick_free_memory_a11y, state.estimatedFreeMb),
                    requester = first,
                    onClick = { onAction(QuickAction.FreeMemory) },
                )
                QuickRow(ShellIcons.Moon, stringResource(R.string.home_quick_sleep), null, stringResource(R.string.home_quick_sleep), null) { onAction(QuickAction.Sleep) }
                QuickMenuLogic.ps3Label(state.ps3Power)?.asString()?.let { label ->
                    QuickRow(ShellIcons.Gamepad, label, null, label, null) { onAction(QuickAction.Ps3) }
                }
                if (PowerLogic.entryVisible(state.advancedMode)) {
                    QuickRow(
                        ShellIcons.Restart, stringResource(R.string.home_quick_power), state.sleepTimerText,
                        state.sleepTimerText?.let { stringResource(R.string.home_quick_power_a11y_timer, it) }
                            ?: stringResource(R.string.home_quick_power_a11y),
                        null,
                    ) { onAction(QuickAction.Power) }
                }
                QuickRow(TvIcons.Gear, stringResource(R.string.home_quick_settings), null, stringResource(R.string.home_quick_settings), null) { onAction(QuickAction.Settings) }
                QuickRow(
                    TvIcons.Home, modeLabel, QuickMenuLogic.modeTag(state.advancedMode),
                    stringResource(
                        if (state.advancedMode) R.string.home_quick_mode_a11y_to_simple else R.string.home_quick_mode_a11y_to_advanced,
                        modeLabel,
                    ),
                    null,
                ) { onAction(QuickAction.ToggleMode) }
            }
            Box(Modifier.weight(1f))
            val close = stringResource(R.string.home_quick_hint_close)
            val select = stringResource(R.string.home_quick_hint_select)
            val hints = remember(close, select) { listOf(KeyHint("☰", close), KeyHint("OK", select)) }
            HintOverride(hints, QuickHintPlacement)
        }
    }
}

@Composable
private fun MemoryCard(state: QuickMenuState) {
    val c = TvShotTheme.colors
    val t = TvShotTheme.typography
    val used = QuickMenuLogic.usedAfterFree(state)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(c.panel, RoundedCornerShape(Radii.tileSmall))
            .padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TvText(stringResource(R.string.home_quick_memory_title), style = t.metaS, color = c.textMuted, uppercase = true)
            TvText(
                QuickMenuLogic.memoryText(used, state.memTotalMb).asString(),
                style = t.metaS,
                maxLines = 1,
            )
        }
        ProgressTrack(fraction = { QuickMenuLogic.memoryFraction(used, state.memTotalMb) }, height = 10.dp)
        state.backgroundApps?.let { apps ->
            TvText(
                QuickMenuLogic.backgroundText(apps).asString(),
                style = t.bodyXS,
                color = c.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuickRow(
    icon: ImageVector,
    label: String,
    hint: String?,
    description: String,
    requester: FocusRequester?,
    onClick: () -> Unit,
) {
    val c = TvShotTheme.colors
    TvFocusSurface(
        onClick = onClick,
        contentDescription = description,
        modifier = Modifier.fillMaxWidth().height(64.dp),
        radius = 18.dp,
        scale = 1f,
        restColor = Color.Transparent,
        restBorder = null,
        shadowElevation = 0.dp,
        showRing = false,
        focusRequester = requester,
        contentAlignment = Alignment.CenterStart,
    ) { focused ->
        val fg = if (focused) c.onStrong else c.text
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TvIcon(icon, fg, size = 24.dp)
            TvText(
                label,
                modifier = Modifier.weight(1f),
                style = TvShotTheme.typography.titleM,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (hint != null) {
                TvText(
                    hint,
                    style = TvShotTheme.typography.metaS,
                    color = if (focused) c.onStrongMuted else c.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

fun fakeQuickMenuState(freed: Boolean = false) = QuickMenuState(
    memUsedMb = 528,
    memTotalMb = 818,
    backgroundApps = listOf("YouTube", "Chrome", "Netflix"),
    estimatedFreeMb = 120,
    freedMb = if (freed) 120 else null,
)

@Preview(name = "QuickMenu light", widthDp = 1920, heightDp = 1080)
@Composable
private fun QuickMenuLightPreview() {
    TvShotTheme(mode = ThemeMode.Light) { QuickMenu(fakeQuickMenuState(), {}, {}) }
}

@Preview(name = "QuickMenu dark freed", widthDp = 1920, heightDp = 1080)
@Composable
private fun QuickMenuDarkPreview() {
    TvShotTheme(mode = ThemeMode.Dark) { QuickMenu(fakeQuickMenuState(freed = true), {}, {}) }
}
